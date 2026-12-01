package com.readtome.app.audio

import com.readtome.app.data.UserPreferencesRepository
import java.net.URI
import java.net.URL
import org.json.JSONObject

internal data class HttpSpeechRequest(val url: URL, val headers: Map<String, String>, val body: JSONObject)

internal enum class HttpSpeechProvider(val label: String) {
    ELEVEN_LABS("ElevenLabs"),
    OPENAI_COMPATIBLE("OpenAI-compatible");

    fun configure(prefs: UserPreferencesRepository): (String) -> HttpSpeechRequest = when (this) {
        ELEVEN_LABS -> {
            val key = prefs.elevenLabsApiKey
            require(key.isNotBlank()) { "Add an ElevenLabs API key to use this provider." }
            val voice = prefs.elevenLabsVoiceId.ifBlank { UserPreferencesRepository.DEFAULT_ELEVEN_VOICE_ID }
            require(VOICE_ID.matches(voice)) { "Enter a valid ElevenLabs voice ID." }
            val model = prefs.elevenLabsModel
            require(model.isNotBlank()) { "Enter an ElevenLabs model ID." }
            val stability = prefs.elevenLabsStability.toDoubleOrNull()
            val similarity = prefs.elevenLabsSimilarity.toDoubleOrNull()
            require(stability != null && stability in 0.0..1.0 && similarity != null && similarity in 0.0..1.0) {
                "ElevenLabs stability and similarity must be between 0 and 1."
            }
            val url = URI("https://api.elevenlabs.io/v1/text-to-speech/$voice?output_format=mp3_44100_128").toURL()
            val makeRequest: (String) -> HttpSpeechRequest = { text ->
                HttpSpeechRequest(url, mapOf("xi-api-key" to key), JSONObject().apply {
                    put("text", text)
                    put("model_id", model)
                    put("voice_settings", JSONObject().put("stability", stability).put("similarity_boost", similarity))
                })
            }
            makeRequest
        }
        OPENAI_COMPATIBLE -> {
            val url = speechUrl(prefs.openAiBaseUrl)
            val key = prefs.openAiApiKey
            require(!url.host.equals("api.openai.com", ignoreCase = true) || key.isNotBlank()) { "Add an OpenAI API key." }
            require(url.protocol != "http" || key.isBlank()) { "Use HTTPS to send an API key." }
            val model = prefs.openAiModel
            val voice = prefs.openAiVoice
            val instructions = prefs.openAiInstructions
            require(model.isNotBlank() && voice.isNotBlank()) { "Enter a model and voice for the OpenAI-compatible provider." }
            val headers = if (key.isBlank()) emptyMap() else mapOf("Authorization" to "Bearer $key")
            val makeRequest: (String) -> HttpSpeechRequest = { text ->
                HttpSpeechRequest(url, headers, JSONObject().apply {
                    put("input", text)
                    put("model", model)
                    put("voice", voice)
                    put("response_format", "mp3")
                    if (instructions.isNotBlank()) put("instructions", instructions)
                })
            }
            makeRequest
        }
    }

    companion object {
        private val VOICE_ID = Regex("[a-zA-Z0-9_-]+")

        internal fun speechUrl(base: String): URL {
            val uri = runCatching { URI(base.trim()) }.getOrNull()
            val local = uri?.host in setOf("127.0.0.1", "localhost")
            require(uri != null && uri.host != null && uri.rawUserInfo == null && uri.rawQuery == null && uri.rawFragment == null &&
                (uri.scheme.equals("https", ignoreCase = true) || (local && uri.scheme == "http"))) {
                "Enter an HTTPS API base URL, or a loopback HTTP URL for a local provider."
            }
            val prefix = uri.toASCIIString().trimEnd('/')
            return URI(if (uri.path.trimEnd('/').endsWith("/audio/speech")) prefix else "$prefix/audio/speech").toURL()
        }
    }
}
