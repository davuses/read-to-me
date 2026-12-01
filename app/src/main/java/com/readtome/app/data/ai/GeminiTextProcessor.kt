package com.readtome.app.data.ai

import android.util.Log
import com.google.ai.client.generativeai.GenerativeModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Processador de texto com Gemini:
 * - Limpa ruídos de OCR (horários, botões de UI, cabeçalhos de mensagem).
 * - Adapta notícias e artigos longos em roteiro de locução falada e fluida.
 */
object GeminiTextProcessor {

    private const val TAG = "GeminiTextProcessor"
    private const val MODEL_NAME = "gemini-1.5-flash"

    /**
     * Sanitiza textos de OCR retirando artefatos visuais e botões de interface.
     */
    suspend fun cleanOcrText(rawText: String, apiKey: String): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Add a Gemini API key."))
        }

        try {
            val generativeModel = GenerativeModel(
                modelName = MODEL_NAME,
                apiKey = apiKey
            )

            val prompt = """
                Clean the following OCR text for reading aloud.

                <ocr_text>$rawText</ocr_text>

                Remove obvious interface labels and repair broken lines and paragraphs.
                Preserve the original language, words and reading order. Do not translate, summarize or rewrite.
                Return only the cleaned text.
            """.trimIndent()

            val response = generativeModel.generateContent(prompt)
            val cleaned = response.text?.trim() ?: rawText
            Result.success(cleaned)
        } catch (e: Exception) {
            Log.e(TAG, "Falha na sanitização com Gemini", e)
            Result.failure(e)
        }
    }

    /**
     * Resume e formata um artigo longo para locução falada de rádio/podcast.
     */
    suspend fun summarizeForSpokenAudio(articleText: String, apiKey: String): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Add a Gemini API key."))
        }

        try {
            val generativeModel = GenerativeModel(
                modelName = MODEL_NAME,
                apiKey = apiKey
            )

            val prompt = """
                Summarize the following article as a clear script for reading aloud.

                <article>$articleText</article>

                Keep the article's original language. Start with the main point and aim for one to two minutes of speech.
                Return only the spoken script, without a heading or production notes.
            """.trimIndent()

            val response = generativeModel.generateContent(prompt)
            val script = response.text?.trim() ?: articleText
            Result.success(script)
        } catch (e: Exception) {
            Log.e(TAG, "Falha no resumo de áudio com Gemini", e)
            Result.failure(e)
        }
    }
}
