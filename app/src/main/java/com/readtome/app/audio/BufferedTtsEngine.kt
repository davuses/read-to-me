package com.readtome.app.audio

import android.content.Context
import android.media.MediaPlayer
import com.readtome.app.data.UserPreferencesRepository
import java.io.File
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.suspendCancellableCoroutine

internal class SpeechSource(
    val extension: String,
    val maxChunkLength: Int,
    val render: suspend (String, File) -> Unit,
    val describeFailure: (Exception) -> String,
    val canFallback: (Exception) -> Boolean = { false },
    val orderedRendering: Boolean = false,
    val shortenOpening: Boolean = false
)

internal class BufferedTtsEngine(
    private val context: Context,
    private val preferences: UserPreferencesRepository,
    private val configure: () -> SpeechSource
) : TtsEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val state = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    override val playbackState: StateFlow<PlaybackState> = state.asStateFlow()
    override var currentSpeed = 1f
        private set
    override val supportsSentenceNavigation = true

    private val paused = MutableStateFlow(false)
    private var pausedForFocus = false
    private var player: MediaPlayer? = null
    private var prepared = false
    private var job: Job? = null
    private var generation = 0
    private data class Chunk(val text: String, val sentence: Int)
    private var chunks: List<Chunk> = emptyList()
    private var sentenceCount = 0
    private var index = 0
    private var source: SpeechSource? = null

    var onFallback: ((String, Float) -> Unit)? = null

    private val focus = AudioFocusController(context, onFocusLost = { transient ->
        if (!paused.value && job?.isActive == true) {
            pause()
            pausedForFocus = transient
        }
    }, onFocusGained = {
        if (pausedForFocus) resume()
    })

    override fun speak(text: String, speed: Float) = speakWith(text, speed, configure)

    fun speakWith(text: String, speed: Float, configureSpeech: () -> SpeechSource) {
        stop()
        currentSpeed = speed
        val configured = try {
            configureSpeech()
        } catch (error: IllegalArgumentException) {
            state.value = PlaybackState.Error(error.message ?: "Check the speech provider settings.")
            return
        }
        val sentences = TextChunker.sentenceChunks(text, configured.maxChunkLength, configured.shortenOpening)
        chunks = sentences.flatMapIndexed { sentence, pieces -> pieces.map { Chunk(it, sentence) } }
        sentenceCount = sentences.size
        if (chunks.isEmpty()) return
        source = configured
        startAt(0)
    }

    override fun previousSentence() = seekSentence(-1)
    override fun nextSentence() = seekSentence(1)

    private fun seekSentence(offset: Int) {
        val sentence = chunks.getOrNull(index)?.sentence ?: return
        val target = chunks.indexOfFirst { it.sentence == sentence + offset }
        if (target >= 0 && job?.isActive == true) startAt(target)
    }

    private fun startAt(from: Int) {
        val synthesis = source ?: return
        val parts = chunks
        val lookahead = preferences.speechPrefetch
        val run = ++generation
        job?.cancel()
        index = from
        job = scope.launch {
            val directory = File(context.cacheDir, "speech-${java.util.UUID.randomUUID()}")
            if (!directory.mkdir()) {
                state.value = PlaybackState.Error("Could not create a temporary audio buffer.")
                focus.abandonFocus()
                return@launch
            }
            try {
                supervisorScope {
                    val pending = mutableMapOf<Int, Deferred<File>>()
                    fun fetch(number: Int) = pending.getOrPut(number) {
                        val predecessor = pending[number - 1].takeIf { synthesis.orderedRendering }
                        async(Dispatchers.IO) {
                            predecessor?.join()
                            val file = File(directory, "$number.${synthesis.extension}")
                            synthesis.render(parts[number].text, file)
                            file
                        }
                    }
                    for (number in from until parts.size) {
                        index = number
                        updateState()
                        val audio = fetch(number).await()
                        pending.remove(number)
                        for (upcoming in (number + 1)..minOf(parts.lastIndex, number + lookahead)) fetch(upcoming)
                        paused.first { !it }
                        play(audio)
                        audio.delete()
                    }
                }
                state.value = PlaybackState.Idle
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (generation != run) return@launch
                val fallback = onFallback
                if (fallback != null && synthesis.canFallback(error)) {
                    focus.abandonFocus()
                    fallback(parts.drop(index).joinToString(" ") { it.text }, currentSpeed)
                } else {
                    state.value = PlaybackState.Error(synthesis.describeFailure(error))
                }
            } finally {
                directory.listFiles()?.forEach(File::delete)
                directory.delete()
                if (generation == run) focus.abandonFocus()
            }
        }
    }

    private fun updateState() {
        val current = chunks.getOrNull(index) ?: return
        state.value = when {
            paused.value -> PlaybackState.Paused(current.text, current.sentence, sentenceCount)
            prepared -> PlaybackState.Playing(current.text, current.sentence, sentenceCount, currentSpeed)
            else -> PlaybackState.Buffering()
        }
    }

    private suspend fun play(file: File) {
        val current = MediaPlayer()
        player = current
        try {
            suspendCancellableCoroutine { waiting ->
                current.setOnPreparedListener {
                    if (!waiting.isActive) return@setOnPreparedListener
                    prepared = true
                    try {
                        if (!paused.value) {
                            if (focus.requestFocus()) startPlayer(current)
                            else {
                                pausedForFocus = true
                                paused.value = true
                            }
                        }
                        updateState()
                    } catch (error: IllegalStateException) {
                        waiting.resumeWithException(error)
                    }
                }
                current.setOnCompletionListener { if (waiting.isActive) waiting.resume(Unit) }
                current.setOnErrorListener { _, _, _ ->
                    if (waiting.isActive) waiting.resumeWithException(IOException("Audio decoding failed."))
                    true
                }
                current.setDataSource(file.absolutePath)
                current.prepareAsync()
            }
        } finally {
            if (player === current) {
                player = null
                prepared = false
            }
            current.release()
        }
    }

    private fun startPlayer(current: MediaPlayer) {
        runCatching { current.playbackParams = current.playbackParams.setSpeed(currentSpeed) }
        current.start()
    }

    override fun pause() {
        if (job?.isActive != true || paused.value) return
        paused.value = true
        pausedForFocus = false
        if (prepared) player?.pause()
        updateState()
    }

    override fun resume() {
        if (job?.isActive != true || !paused.value || !focus.requestFocus()) return
        pausedForFocus = false
        paused.value = false
        if (prepared) player?.let(::startPlayer)
        updateState()
    }

    override fun stop() {
        generation++
        job?.cancel()
        job = null
        paused.value = false
        pausedForFocus = false
        focus.abandonFocus()
        source = null
        chunks = emptyList()
        sentenceCount = 0
        index = 0
        state.value = PlaybackState.Idle
    }

    override fun setPlaybackSpeed(speed: Float) {
        currentSpeed = speed
        if (prepared && !paused.value) player?.let { current ->
            runCatching { current.playbackParams = current.playbackParams.setSpeed(speed) }
            updateState()
        }
    }

    override fun release() {
        stop()
        scope.cancel()
    }

}
