package com.readtome.app.audio

import com.readtome.app.data.UserPreferencesRepository
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import org.json.JSONObject
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal data class HttpSpeechRequest(val url: URL, val headers: Map<String, String>, val body: JSONObject)

internal enum class HttpSpeechProvider(val label: String) {
    ELEVEN_LABS("ElevenLabs"),
    OPENAI_COMPATIBLE("OpenAI-compatible");

    fun configure(prefs: UserPreferencesRepository): (String) -> HttpSpeechRequest = when (this) {
        ELEVEN_LABS -> {
            val key = prefs.elevenLabsApiKey
            require(key.isNotBlank()) { "Add an ElevenLabs API key to use this provider." }
            val voice = prefs.elevenLabsVoiceId.ifBlank { UserPreferencesRepository.DEFAULT_ELEVEN_VOICE_ID }
            val model = prefs.elevenLabsModel
            require(model.isNotBlank()) { "Enter an ElevenLabs model ID." }
            val stability = prefs.elevenLabsStability.toDoubleOrNull()
            val similarity = prefs.elevenLabsSimilarity.toDoubleOrNull()
            require(stability != null && stability in 0.0..1.0 && similarity != null && similarity in 0.0..1.0) {
                "ElevenLabs stability and similarity must be between 0 and 1."
            }
            val url = elevenLabsUrl(prefs.elevenLabsBaseUrl, voice)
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

    fun source(prefs: UserPreferencesRepository): SpeechSource {
        val request = configure(prefs)
        return SpeechSource("mp3", 400,
            render = { text, file ->
                val coroutine = currentCoroutineContext()
                downloadAudio(request(text), file) { coroutine.ensureActive() }
            },
            describeFailure = { error ->
                val status = (error as? SpeechHttpError)?.status
                val reason = when (status) {
                    401, 403 -> "Check the API key and account permissions."
                    402, 429 -> "Check the provider quota or rate limit."
                    in 300..399 -> "Use the final API URL. Redirects are disabled."
                    null -> "Could not generate or play audio. Check the endpoint and voice settings."
                    else -> "The speech endpoint returned HTTP $status."
                }
                "$label: $reason"
            },
            canFallback = { (it as? SpeechHttpError)?.status in listOf(401, 402, 429) }
        )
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

    companion object {
        private val VOICE_ID = Regex("[a-zA-Z0-9_-]+")

        private fun apiBase(base: String, allowLoopback: Boolean): URI {
            val uri = runCatching { URI(base.trim()) }.getOrNull()
            val local = allowLoopback && uri?.host in setOf("127.0.0.1", "localhost")
            require(uri != null && uri.host != null && uri.rawUserInfo == null && uri.rawQuery == null && uri.rawFragment == null &&
                (uri.scheme.equals("https", ignoreCase = true) || (local && uri.scheme == "http"))) {
                if (allowLoopback) "Enter an HTTPS API base URL, or a loopback HTTP URL for a local provider."
                else "Enter an HTTPS API base URL without user information, a query, or a fragment."
            }
            return uri
        }

        internal fun elevenLabsUrl(base: String, voice: String): URL {
            require(VOICE_ID.matches(voice)) { "Enter a valid ElevenLabs voice ID." }
            val prefix = apiBase(base, allowLoopback = false).toASCIIString().trimEnd('/')
            return URI("$prefix/text-to-speech/$voice?output_format=mp3_44100_128").toURL()
        }

        internal fun speechUrl(base: String): URL {
            val uri = apiBase(base, allowLoopback = true)
            val prefix = uri.toASCIIString().trimEnd('/')
            return URI(if (uri.path.trimEnd('/').endsWith("/audio/speech")) prefix else "$prefix/audio/speech").toURL()
        }
    }
}
