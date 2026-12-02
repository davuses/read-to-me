package com.readtome.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.readtome.app.ReadToMeApp
import com.readtome.app.audio.KokoroModelImport
import com.readtome.app.audio.SpeechManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun KokoroModelSettings(app: ReadToMeApp, speakerId: Int, onSpeakerSelected: (Int) -> Unit) {
    val scope = rememberCoroutineScope()
    var importing by remember { mutableStateOf(false) }
    var installed by remember {
        mutableStateOf((app.ttsEngine as? SpeechManager)?.kokoroEngine?.getKokoroModelDir() != null)
    }
    var speaker by remember(speakerId) { mutableStateOf(speakerId.toString()) }
    var status by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { folder ->
        if (folder != null) scope.launch {
            importing = true
            status = "Copying model files…"
            try {
                KokoroModelImport.install(app, folder, app.preferences)
                installed = true
                onSpeakerSelected(0)
                status = "Kokoro model installed."
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (invalid: IllegalArgumentException) {
                status = invalid.message ?: "Select a valid Kokoro model folder."
            } catch (_: Exception) {
                status = "Could not import the model. Check folder access and available storage."
            } finally {
                importing = false
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(if (installed) "Model installed" else "Select an extracted Kokoro model folder.")
        Button(onClick = { picker.launch(null) }, enabled = !importing) {
            Text(if (installed) "Choose another model folder" else "Import model folder")
        }
        OutlinedTextField(
            value = speaker,
            onValueChange = { speaker = it },
            label = { Text("Kokoro speaker ID") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = {
            val id = speaker.toIntOrNull()
            if (id != null && id >= 0) {
                onSpeakerSelected(id)
                status = "Kokoro speaker saved."
            } else status = "Enter a non-negative speaker ID from your model's voice list."
        }, enabled = !importing) { Text("Save speaker") }
        if (status.isNotBlank()) Text(status)
    }
}
