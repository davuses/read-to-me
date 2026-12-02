package com.readtome.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.readtome.app.audio.HttpSpeechProvider
import com.readtome.app.data.UserPreferencesRepository
import com.readtome.app.data.VoiceEngineType
import kotlin.math.roundToInt

@Composable
internal fun HttpSpeechSettings(
    preferences: UserPreferencesRepository,
    selected: VoiceEngineType,
    select: (VoiceEngineType) -> Unit
) {
    var base by remember { mutableStateOf(preferences.openAiBaseUrl) }
    var key by remember { mutableStateOf(preferences.openAiApiKey) }
    var model by remember { mutableStateOf(preferences.openAiModel) }
    var voice by remember { mutableStateOf(preferences.openAiVoice) }
    var instructions by remember { mutableStateOf(preferences.openAiInstructions) }
    var status by remember { mutableStateOf("") }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("OpenAI-compatible speech")
            ProviderField("API base URL", base, { base = it })
            ProviderField("Model ID", model, { model = it })
            ProviderField("Voice ID", voice, { voice = it })
            ProviderField("API key", key, { key = it }, secret = true)
            ProviderField("Voice instructions (optional)", instructions, { instructions = it })
            Button(onClick = {
                status = runCatching {
                    HttpSpeechProvider.speechUrl(base)
                    require(model.isNotBlank() && voice.isNotBlank()) { "Enter a model and voice." }
                    preferences.openAiApiKey = key
                    check(preferences.openAiApiKey == key.trim()) { "Could not save the API key securely." }
                    preferences.openAiBaseUrl = base
                    preferences.openAiModel = model
                    preferences.openAiVoice = voice
                    preferences.openAiInstructions = instructions
                    select(VoiceEngineType.OPENAI_COMPATIBLE)
                    "Settings saved. OpenAI-compatible speech is selected."
                }.getOrElse { it.message ?: "Could not save provider settings." }
            }) { Text(if (selected == VoiceEngineType.OPENAI_COMPATIBLE) "Save settings" else "Save and select") }
            if (status.isNotBlank()) Text(status)
        }
    }
}

@Composable
internal fun PlaybackBufferSettings(preferences: UserPreferencesRepository) {
    var depth by remember { mutableStateOf(preferences.speechPrefetch.toFloat()) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Upcoming audio buffers · ${depth.roundToInt()}")
            Slider(value = depth,
                onValueChange = { depth = it },
                onValueChangeFinished = { preferences.speechPrefetch = depth.roundToInt() },
                valueRange = 0f..3f,
                steps = 2)
        }
    }
}

@Composable
internal fun ElevenLabsAudioSettings(preferences: UserPreferencesRepository, onVoiceSelected: (String) -> Unit) {
    var base by remember { mutableStateOf(preferences.elevenLabsBaseUrl) }
    var model by remember { mutableStateOf(preferences.elevenLabsModel) }
    var voice by remember { mutableStateOf(preferences.elevenLabsVoiceId) }
    var stability by remember { mutableStateOf(preferences.elevenLabsStability) }
    var similarity by remember { mutableStateOf(preferences.elevenLabsSimilarity) }
    var status by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ProviderField("API base URL", base, { base = it })
        ProviderField("Model ID", model, { model = it })
        ProviderField("Custom voice ID", voice, { voice = it })
        ProviderField("Stability (0–1)", stability, { stability = it })
        ProviderField("Similarity (0–1)", similarity, { similarity = it })
        Button(onClick = {
            status = runCatching {
                HttpSpeechProvider.elevenLabsUrl(base, voice.trim())
                require(model.isNotBlank()) { "Enter an ElevenLabs model ID." }
                val strength = stability.toDoubleOrNull()
                val boost = similarity.toDoubleOrNull()
                require(strength != null && strength in 0.0..1.0 && boost != null && boost in 0.0..1.0) {
                    "ElevenLabs stability and similarity must be between 0 and 1."
                }
                preferences.elevenLabsBaseUrl = base
                preferences.elevenLabsModel = model
                preferences.elevenLabsStability = stability
                preferences.elevenLabsSimilarity = similarity
                onVoiceSelected(voice.trim())
                "ElevenLabs settings saved."
            }.getOrElse { it.message ?: "Could not save provider settings." }
        }) { Text("Save ElevenLabs settings") }
        if (status.isNotBlank()) Text(status)
    }
}

@Composable
private fun ProviderField(label: String, text: String, change: (String) -> Unit, secret: Boolean = false) {
    OutlinedTextField(
        value = text,
        onValueChange = change,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = if (secret) KeyboardOptions(keyboardType = KeyboardType.Password) else KeyboardOptions.Default,
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        modifier = Modifier.fillMaxWidth()
    )
}
