package com.readtome.app.data

import android.content.Context
import android.content.SharedPreferences

enum class VoiceEngineType {
    AUTO_CASCADE, // ReadToMe Neural (Offline) -> ElevenLabs -> MiniMax -> Nativo (Fallback Final)
    ELEVEN_LABS,
    OPENAI_COMPATIBLE,
    KOKORO,       // ReadToMe Neural (Kokoro-82M Offline)
    MINIMAX,
    NATIVE
}

class UserPreferencesRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("read_to_me_prefs", Context.MODE_PRIVATE)
    private val credentials = ProviderCredentials(context, prefs)

    companion object {
        private const val KEY_GEMINI_API_KEY = "gemini_api_key"
        private const val KEY_ELEVEN_LABS_API_KEY = "eleven_labs_api_key"
        private const val KEY_ELEVEN_LABS_VOICE_ID = "eleven_labs_voice_id"
        private const val KEY_OPENAI_API_KEY = "openai_compatible_api_key"
        private const val KEY_MINIMAX_API_KEY = "minimax_api_key"
        private const val KEY_MINIMAX_VOICE_ID = "minimax_voice_id"
        private const val KEY_MINIMAX_MODEL = "minimax_model"
        private const val KEY_KOKORO_SPEAKER_ID = "kokoro_speaker_id"
        private const val KEY_EXPLICIT_KOKORO_SPEAKER_ID = "explicit_kokoro_speaker_id"
        private const val KEY_VOICE_ENGINE = "voice_engine_type"
        private const val KEY_CLEAN_OCR_WITH_AI = "clean_ocr_with_ai"
        private const val KEY_PLAYBACK_SPEED = "playback_speed"
        private const val KEY_SHOW_FLOATING_BUBBLE = "show_floating_bubble"
        private const val KEY_SPEECH_LANGUAGE = "speech_language"
        private const val KEY_NATIVE_VOICE_MALE = "native_voice_male"
        
        // Padrões
        const val DEFAULT_ELEVEN_VOICE_ID = "JBFqnCBsd6RMkjVDRZzb" // George (Premade - Grátis e Pago)
        const val DEFAULT_MINIMAX_VOICE_ID = "Portuguese_CaptivatingStoryteller"
        const val DEFAULT_MINIMAX_MODEL = "speech-2.8-hd"
        private const val DEFAULT_AUTOMATIC_SPEAKER_ID = 6
    }

    init {
        for (key in listOf(KEY_GEMINI_API_KEY, KEY_ELEVEN_LABS_API_KEY, KEY_MINIMAX_API_KEY)) {
            if (prefs.contains(key)) credentials.read(key)
        }
    }

    var kokoroSpeakerId: Int
        get() = prefs.getInt(KEY_EXPLICIT_KOKORO_SPEAKER_ID, prefs.getInt(KEY_KOKORO_SPEAKER_ID, 0)).coerceAtLeast(0)
        set(value) = prefs.edit().putInt(KEY_EXPLICIT_KOKORO_SPEAKER_ID, value.coerceAtLeast(0)).apply()

    internal val automaticLocalSpeakerId: Int
        get() = prefs.getInt(KEY_KOKORO_SPEAKER_ID, DEFAULT_AUTOMATIC_SPEAKER_ID).coerceAtLeast(0)

    internal var kokoroModelId: String
        get() = prefs.getString("kokoro_model_id", "").orEmpty()
        set(value) { check(prefs.edit().putString("kokoro_model_id", value).commit()) { "Could not save the model selection." } }

    var geminiApiKey: String
        get() = credentials.read(KEY_GEMINI_API_KEY)
        set(value) { credentials.write(KEY_GEMINI_API_KEY, value) }

    var elevenLabsApiKey: String
        get() = credentials.read(KEY_ELEVEN_LABS_API_KEY)
        set(value) { credentials.write(KEY_ELEVEN_LABS_API_KEY, value) }

    var elevenLabsVoiceId: String
        get() = prefs.getString(KEY_ELEVEN_LABS_VOICE_ID, DEFAULT_ELEVEN_VOICE_ID) ?: DEFAULT_ELEVEN_VOICE_ID
        set(value) = prefs.edit().putString(KEY_ELEVEN_LABS_VOICE_ID, value.trim()).apply()

    var minimaxApiKey: String
        get() = credentials.read(KEY_MINIMAX_API_KEY)
        set(value) { credentials.write(KEY_MINIMAX_API_KEY, value) }

    var openAiApiKey: String
        get() = credentials.read(KEY_OPENAI_API_KEY)
        set(value) { credentials.write(KEY_OPENAI_API_KEY, value) }

    var openAiBaseUrl: String
        get() = providerSetting("openai_base_url", "https://api.openai.com/v1")
        set(value) = saveProviderSetting("openai_base_url", value)

    var openAiModel: String
        get() = providerSetting("openai_model")
        set(value) = saveProviderSetting("openai_model", value)

    var openAiVoice: String
        get() = providerSetting("openai_voice", "alloy")
        set(value) = saveProviderSetting("openai_voice", value)

    var openAiInstructions: String
        get() = providerSetting("openai_instructions")
        set(value) = saveProviderSetting("openai_instructions", value)

    var elevenLabsBaseUrl: String
        get() = providerSetting("eleven_labs_base_url", "https://api.elevenlabs.io/v1")
        set(value) = saveProviderSetting("eleven_labs_base_url", value)

    var elevenLabsModel: String
        get() = providerSetting("eleven_labs_model", "eleven_multilingual_v2")
        set(value) = saveProviderSetting("eleven_labs_model", value)

    var elevenLabsStability: String
        get() = providerSetting("eleven_labs_stability", "0.5")
        set(value) = saveProviderSetting("eleven_labs_stability", value)

    var elevenLabsSimilarity: String
        get() = providerSetting("eleven_labs_similarity", "0.75")
        set(value) = saveProviderSetting("eleven_labs_similarity", value)

    var speechPrefetch: Int
        get() = prefs.getInt("speech_prefetch", 1).coerceIn(0, 3)
        set(value) = prefs.edit().putInt("speech_prefetch", value.coerceIn(0, 3)).apply()

    private fun providerSetting(key: String, default: String = ""): String = prefs.getString(key, default) ?: default

    private fun saveProviderSetting(key: String, value: String) = prefs.edit().putString(key, value.trim()).apply()

    var minimaxVoiceId: String
        get() = prefs.getString(KEY_MINIMAX_VOICE_ID, DEFAULT_MINIMAX_VOICE_ID) ?: DEFAULT_MINIMAX_VOICE_ID
        set(value) = prefs.edit().putString(KEY_MINIMAX_VOICE_ID, value.trim()).apply()

    var minimaxModel: String
        get() = prefs.getString(KEY_MINIMAX_MODEL, DEFAULT_MINIMAX_MODEL) ?: DEFAULT_MINIMAX_MODEL
        set(value) = prefs.edit().putString(KEY_MINIMAX_MODEL, value.trim()).apply()

    var voiceEngine: VoiceEngineType
        get() {
            val name = prefs.getString(KEY_VOICE_ENGINE, VoiceEngineType.AUTO_CASCADE.name)
            return try {
                VoiceEngineType.valueOf(name ?: VoiceEngineType.AUTO_CASCADE.name)
            } catch (e: Exception) {
                VoiceEngineType.AUTO_CASCADE
            }
        }
        set(value) = prefs.edit().putString(KEY_VOICE_ENGINE, value.name).apply()

    var isAiCleaningEnabled: Boolean
        get() = prefs.getBoolean(KEY_CLEAN_OCR_WITH_AI, false)
        set(value) = prefs.edit().putBoolean(KEY_CLEAN_OCR_WITH_AI, value).apply()

    var isFloatingBubbleEnabled: Boolean
        get() = prefs.getBoolean(KEY_SHOW_FLOATING_BUBBLE, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_FLOATING_BUBBLE, value).apply()

    var playbackSpeed: Float
        get() = prefs.getFloat(KEY_PLAYBACK_SPEED, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_PLAYBACK_SPEED, value).apply()

    var speechLanguage: String
        get() = prefs.getString(KEY_SPEECH_LANGUAGE, "en-US") ?: "en-US"
        set(value) = prefs.edit().putString(KEY_SPEECH_LANGUAGE, value).apply()

    var nativeVoiceMale: Boolean
        get() = prefs.getBoolean(KEY_NATIVE_VOICE_MALE, true)
        set(value) = prefs.edit().putBoolean(KEY_NATIVE_VOICE_MALE, value).apply()
}
