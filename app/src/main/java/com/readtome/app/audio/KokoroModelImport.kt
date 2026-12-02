package com.readtome.app.audio

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import com.readtome.app.data.UserPreferencesRepository
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal object KokoroModelImport {
    private const val LIMIT = 1_000_000_000L
    private val modelFiles = setOf("model.int8.onnx", "model.onnx", "voices.bin", "tokens.txt",
        "lexicon-us-en.txt", "lexicon-gb-en.txt", "lexicon-en-us.txt", "lexicon-zh.txt")
    private val modelFolders = setOf("dict")

    fun directory(context: Context, preferences: UserPreferencesRepository): File? =
        preferences.kokoroModelId.takeIf { runCatching { UUID.fromString(it).toString() == it }.getOrDefault(false) }
            ?.let { File(File(context.noBackupFilesDir, "kokoro-models"), it) }

    fun modelFile(folder: File): File? = listOf("model.int8.onnx", "model.onnx")
        .map { File(folder, it) }.firstOrNull { it.isFile && it.length() > 0 }

    fun isPackage(folder: File): Boolean = modelFile(folder) != null &&
        listOf("voices.bin", "tokens.txt").all { File(folder, it).length() > 0 } &&
        listOf("lexicon-us-en.txt", "lexicon-en-us.txt", "lexicon-gb-en.txt", "lexicon-zh.txt")
            .any { File(folder, it).length() > 0 }

    suspend fun install(context: Context, tree: Uri, preferences: UserPreferencesRepository) = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val target = File(File(context.noBackupFilesDir, "kokoro-models"), id)
        val resolver = context.contentResolver
        check(target.mkdirs()) { "Could not create a model directory." }
        var bytes = 0L
        var entries = 0
        var accepted = false
        try {
            fun copy(documentId: String, destination: File, depth: Int) {
                require(depth <= 12) { "The model folder is too deeply nested." }
                val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, documentId)
                val columns = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE)
                val cursor = resolver.query(children, columns, null, null, null) ?: throw IOException("Cannot read the selected folder.")
                cursor.use {
                    while (it.moveToNext()) {
                        ensureActive()
                        val child = it.getString(0)
                        val name = it.getString(1)
                        val folder = it.getString(2) == Document.MIME_TYPE_DIR
                        if (depth == 0 && name !in (if (folder) modelFolders else modelFiles)) continue
                        require(name.isNotBlank() && name !in setOf(".", "..") && '/' !in name && '\\' !in name) {
                            "The selected folder contains an invalid file name."
                        }
                        require(++entries <= 8192) { "The selected folder has too many files." }
                        val output = File(destination, name)
                        if (folder) {
                            check(output.mkdir()) { "The selected folder contains duplicate file names." }
                            copy(child, output, depth + 1)
                        } else {
                            val uri = DocumentsContract.buildDocumentUriUsingTree(tree, child)
                            val input = resolver.openInputStream(uri) ?: throw IOException("Cannot read a model file.")
                            input.use { source ->
                                output.outputStream().use { stream ->
                                    val buffer = ByteArray(65_536)
                                    while (true) {
                                        ensureActive()
                                        val count = source.read(buffer)
                                        if (count < 0) break
                                        bytes += count
                                        require(bytes <= LIMIT) { "The model package exceeds 1 GB." }
                                        stream.write(buffer, 0, count)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            copy(DocumentsContract.getTreeDocumentId(tree), target, 0)
            require(isPackage(target)) { "Select an extracted Kokoro model folder with voices, tokens, and a lexicon." }
            ensureActive()
            preferences.kokoroModelId = id
            accepted = true
        } finally {
            if (!accepted) target.deleteRecursively()
        }
    }
}
