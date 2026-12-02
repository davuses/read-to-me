package com.readtome.app.audio

import android.content.Context
import com.readtome.app.data.UserPreferencesRepository
import com.readtome.app.data.VoiceEngineType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Routes playback to the selected provider. Automatic mode alone allows fallback. */
class SpeechManager(
    private val context: Context,
    private val preferences: UserPreferencesRepository
) : TtsEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val nativeEngine = AndroidNativeTtsEngine(context, preferences)
    private val elevenLabsEngine = BufferedTtsEngine(context, preferences) { HttpSpeechProvider.ELEVEN_LABS.source(preferences) }
    private val openAiEngine = BufferedTtsEngine(context, preferences) { HttpSpeechProvider.OPENAI_COMPATIBLE.source(preferences) }
    val kokoroEngine = KokoroTtsEngine(context, preferences)
    val miniMaxEngine = MiniMaxTtsEngine(context, preferences)

    private val _playbackState = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    override val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    override val currentSpeed: Float
        get() = activeEngine.currentSpeed
    override val supportsSentenceNavigation: Boolean get() = activeEngine.supportsSentenceNavigation
    override fun previousSentence() = activeEngine.previousSentence()
    override fun nextSentence() = activeEngine.nextSentence()

    private var activeEngine: TtsEngine = nativeEngine

    private var automatic = false

    init {
        for (engine in listOf(nativeEngine, elevenLabsEngine, kokoroEngine, miniMaxEngine, openAiEngine)) {
            scope.launch {
                engine.playbackState.collect { state ->
                    if (activeEngine === engine) _playbackState.value = state
                }
            }
        }
    }

    override fun speak(text: String, speed: Float) {
        val selected = preferences.voiceEngine
        automatic = selected == VoiceEngineType.AUTO_CASCADE
        kokoroEngine.onErrorFallback = if (automatic) { remaining, rate ->
            fallbackFrom(kokoroEngine, cloudFallback(), remaining, rate)
        } else null
        elevenLabsEngine.onFallback = if (automatic) { remaining, rate ->
            fallbackFrom(elevenLabsEngine, miniMaxOrNative(), remaining, rate)
        } else null
        miniMaxEngine.onQuotaExceeded = if (automatic) { remaining, rate ->
            fallbackFrom(miniMaxEngine, nativeEngine, remaining, rate)
        } else null

        val target = when (selected) {
            VoiceEngineType.AUTO_CASCADE -> if (kokoroEngine.isModelInstalled()) kokoroEngine else cloudFallback()
            VoiceEngineType.ELEVEN_LABS -> elevenLabsEngine
            VoiceEngineType.OPENAI_COMPATIBLE -> openAiEngine
            VoiceEngineType.KOKORO -> kokoroEngine
            VoiceEngineType.MINIMAX -> miniMaxEngine
            VoiceEngineType.NATIVE -> nativeEngine
        }
        selectEngine(target)
        if (target === kokoroEngine) kokoroEngine.speakLocal(text, speed, kokoroOnly = !automatic)
        else target.speak(text, speed)
        _playbackState.value = activeEngine.playbackState.value
    }

    private fun selectEngine(target: TtsEngine) {
        if (activeEngine !== target) {
            val previous = activeEngine
            activeEngine = target
            previous.stop()
        }
    }

    private fun fallbackFrom(source: TtsEngine, target: TtsEngine, text: String, speed: Float) {
        if (!automatic || activeEngine !== source) return
        selectEngine(target)
        val label = when (target) {
            elevenLabsEngine -> "ElevenLabs"
            miniMaxEngine -> "MiniMax"
            else -> "Android Native"
        }
        android.widget.Toast.makeText(context, "Automatic speech switched to $label.", android.widget.Toast.LENGTH_SHORT).show()
        target.speak(text, speed)
        _playbackState.value = target.playbackState.value
    }

    private fun cloudFallback(): TtsEngine =
        if (preferences.elevenLabsApiKey.isNotBlank()) elevenLabsEngine else miniMaxOrNative()

    private fun miniMaxOrNative(): TtsEngine =
        if (preferences.minimaxApiKey.isNotBlank()) miniMaxEngine else nativeEngine

    override fun pause() {
        activeEngine.pause()
    }

    override fun resume() {
        activeEngine.resume()
    }

    override fun stop() {
        automatic = false
        kokoroEngine.stop()
        nativeEngine.stop()
        elevenLabsEngine.stop()
        openAiEngine.stop()
        miniMaxEngine.stop()
        _playbackState.value = PlaybackState.Idle
    }

    override fun setPlaybackSpeed(speed: Float) {
        kokoroEngine.setPlaybackSpeed(speed)
        nativeEngine.setPlaybackSpeed(speed)
        elevenLabsEngine.setPlaybackSpeed(speed)
        openAiEngine.setPlaybackSpeed(speed)
        miniMaxEngine.setPlaybackSpeed(speed)
    }

    override fun release() {
        automatic = false
        scope.cancel()
        kokoroEngine.release()
        nativeEngine.release()
        elevenLabsEngine.release()
        openAiEngine.release()
        miniMaxEngine.release()
    }
}
