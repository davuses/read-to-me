package com.readtome.app.audio

import android.content.Context
import android.media.MediaPlayer
import com.readtome.app.data.UserPreferencesRepository
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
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
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.suspendCancellableCoroutine

internal class HttpTtsEngine(
    private val context: Context,
    private val preferences: UserPreferencesRepository,
    private val provider: HttpSpeechProvider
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
    private var request: ((String) -> HttpSpeechRequest)? = null

    var onQuotaExceeded: ((String, Float) -> Unit)? = null

    private val focus = AudioFocusController(context, onFocusLost = { transient ->
        if (!paused.value && job?.isActive == true) {
            pause()
            pausedForFocus = transient
        }
    }, onFocusGained = {
        if (pausedForFocus) resume()
    })

    override fun speak(text: String, speed: Float) {
        stop()
        currentSpeed = speed
        val configured = try {
            provider.configure(preferences)
        } catch (error: IllegalArgumentException) {
            state.value = PlaybackState.Error(error.message ?: "Check the speech provider settings.")
            return
        }
        val sentences = TextChunker.sentenceChunks(text, maxChunkLength = 400)
        chunks = sentences.flatMapIndexed { sentence, pieces -> pieces.map { Chunk(it, sentence) } }
        sentenceCount = sentences.size
        if (chunks.isEmpty()) return
        request = configured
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
        val makeRequest = request ?: return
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
                        async(Dispatchers.IO) {
                            val file = File(directory, "$number.mp3")
                            downloadAudio(makeRequest(parts[number].text), file) { ensureActive() }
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
                val status = (error as? SpeechHttpError)?.status
                val fallback = onQuotaExceeded
                if (status in listOf(401, 402, 429) && fallback != null) {
                    focus.abandonFocus()
                    fallback(parts.drop(index).joinToString(" ") { it.text }, currentSpeed)
                } else {
                    val reason = when (status) {
                        401, 403 -> "Check the API key and account permissions."
                        402, 429 -> "Check the provider quota or rate limit."
                        in 300..399 -> "Use the final API URL. Redirects are disabled."
                        null -> "Could not generate or play audio. Check the endpoint and voice settings."
                        else -> "The speech endpoint returned HTTP $status."
                    }
                    state.value = PlaybackState.Error("${provider.label}: $reason")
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
                    prepared = true
                    if (!paused.value) {
                        if (focus.requestFocus()) startPlayer(current)
                        else {
                            pausedForFocus = true
                            paused.value = true
                        }
                    }
                    updateState()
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
        request = null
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

    private fun downloadAudio(request: HttpSpeechRequest, file: File, checkActive: () -> Unit) {
        val connection = request.url.openConnection() as HttpURLConnection
        try {
            connection.instanceFollowRedirects = false
            connection.requestMethod = "POST"
            connection.connectTimeout = 15_000
            connection.readTimeout = 25_000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Accept", "audio/mpeg")
            request.headers.forEach(connection::setRequestProperty)
            connection.outputStream.use { it.write(request.body.toString().encodeToByteArray()) }
            val status = connection.responseCode
            if (status !in 200..299) throw SpeechHttpError(status)
            connection.inputStream.use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    var total = 0
                    while (true) {
                        checkActive()
                        val count = input.read(buffer)
                        if (count == -1) break
                        total += count
                        if (total > 16_000_000) throw IOException("Speech response exceeded the audio buffer limit.")
                        output.write(buffer, 0, count)
                    }
                    if (total == 0) throw IOException("Empty speech response.")
                }
            }
        } finally {
            connection.disconnect()
        }
    }

    private class SpeechHttpError(val status: Int) : IOException()
}
