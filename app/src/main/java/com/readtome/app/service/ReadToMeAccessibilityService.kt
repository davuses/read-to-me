package com.readtome.app.service

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build
import android.util.Log
import android.view.Choreographer
import android.view.Display
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.readtome.app.BuildConfig
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.readtome.app.ReadToMeApp
import com.readtome.app.audio.ArticlePlaybackService
import com.readtome.app.audio.PlaybackState
import com.readtome.app.data.ai.GeminiTextProcessor
import com.readtome.app.service.ui.FloatingBubbleView
import com.readtome.app.service.ui.ArticlePreview
import com.readtome.app.service.ui.SelectionOverlayView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import kotlin.coroutines.resume

/**
 * Serviço central do ReadToMe:
 * - Exibe e controla o botão flutuante e overlay de seleção.
 * - Prioridade 1: Extrai nós estruturados de texto via AccessibilityNodeInfo (janela ativa e todas as janelas do sistema).
 * - Prioridade 2: Fallback transparente via takeScreenshot() + Google ML Kit OCR.
 * - Sanitização opcional com Gemini e reprodução via TtsEngine com mini-player flutuante.
 */
class ReadToMeAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "ReadToMeA11y"
        var instance: ReadToMeAccessibilityService? = null
            private set
    }

    private lateinit var windowManager: WindowManager
    private var floatingBubbleView: FloatingBubbleView? = null
    private var selectionOverlayView: SelectionOverlayView? = null
    private var isProcessingSelection = false
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val articleCapture by lazy { ArticleCapture(this, ::readArticleWindowOcr) }
    private var articleJob: Job? = null
    private var articlePreview: ArticlePreview? = null

    private val textRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        Log.i(TAG, "ReadToMeAccessibilityService conectado com sucesso!")
        setupFloatingBubble()
        observePlaybackState()
        setupAccessibilityButtonCallback()
    }

    private fun setupAccessibilityButtonCallback() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            accessibilityButtonController.registerAccessibilityButtonCallback(object :
                android.accessibilityservice.AccessibilityButtonController.AccessibilityButtonCallback() {
                override fun onClicked(controller: android.accessibilityservice.AccessibilityButtonController?) {
                    super.onClicked(controller)
                    Log.i(TAG, "Botão de atalho de acessibilidade nativo acionado pelo usuário.")
                    openSelectionOverlay()
                }
            })
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED) articleCapture.onScrolled(event)
    }

    override fun onInterrupt() {
        Log.w(TAG, "Serviço de acessibilidade interrompido.")
    }

    fun updateBubbleVisibility() {
        val enabled = ReadToMeApp.instance.preferences.isFloatingBubbleEnabled
        Log.i(TAG, "Atualizando visibilidade do botão flutuante: $enabled")
        if (enabled) {
            setupFloatingBubble()
        } else {
            removeFloatingBubble()
        }
    }

    override fun onDestroy() {
        instance = null
        serviceScope.cancel()
        closeArticlePreview()
        removeFloatingBubble()
        closeSelectionOverlay()
        textRecognizer.close()
        super.onDestroy()
    }

    // =========================================================================
    // CONTROLE DOS OVERLAYS & MINI-PLAYER
    // =========================================================================

    private fun setupFloatingBubble() {
        try {
            val isEnabled = ReadToMeApp.instance.preferences.isFloatingBubbleEnabled
            if (!isEnabled) {
                Log.d(TAG, "Botão flutuante desativado nas preferências do usuário.")
                removeFloatingBubble()
                return
            }

            if (floatingBubbleView == null) {
                val app = ReadToMeApp.instance
                floatingBubbleView = FloatingBubbleView(
                    context = this,
                    windowManager = windowManager,
                    ttsEngine = app.ttsEngine,
                    onCloseRequested = {
                        // Não remove do WindowManager ao fechar reprodução; apenas recolhe
                        Log.d(TAG, "Solicitação de recolhimento do mini player")
                    }
                ) {
                    openSelectionOverlay()
                }
                windowManager.addView(floatingBubbleView, floatingBubbleView?.layoutParams)
                Log.i(TAG, "FloatingBubbleView adicionada com sucesso ao WindowManager.")
            } else {
                floatingBubbleView?.visibility = View.VISIBLE
            }
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao configurar FloatingBubbleView", e)
        }
    }

    private fun observePlaybackState() {
        serviceScope.launch {
            ReadToMeApp.instance.ttsEngine.playbackState.collect { state ->
                floatingBubbleView?.updatePlaybackState(state)
                if (state is PlaybackState.Error && articlePreview == null) {
                    Toast.makeText(this@ReadToMeAccessibilityService, state.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun removeFloatingBubble() {
        try {
            floatingBubbleView?.let {
                if (it.isAttachedToWindow) {
                    windowManager.removeView(it)
                }
                floatingBubbleView = null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao remover FloatingBubbleView", e)
        }
    }

    private fun openSelectionOverlay() {
        try {
            if (articleJob?.isActive == true) {
                articleJob?.cancel()
                return
            }
            if (articlePreview != null) return
            if (selectionOverlayView != null) return

            floatingBubbleView?.visibility = View.INVISIBLE

            selectionOverlayView = SelectionOverlayView(
                context = this,
                onAreaSelected = { rect ->
                    handleSelection(rect)
                },
                onArticleRequested = ::extractArticle,
                onDismiss = {
                    closeSelectionOverlay()
                }
            )
            windowManager.addView(selectionOverlayView, selectionOverlayView?.windowLayoutParams)
            Log.i(TAG, "SelectionOverlayView aberto com sucesso.")
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao abrir SelectionOverlayView", e)
            floatingBubbleView?.visibility = View.VISIBLE
            isProcessingSelection = false
        }
    }

    private fun extractArticle() {
        if (isProcessingSelection || articleJob?.isActive == true) return
        val request = filesDir.resolve("codex-article-benchmark.request")
        val nonce = if (BuildConfig.DEBUG && request.isFile) request.readText() else ""
        val report = BuildConfig.DEBUG && request.delete() && isSyntheticBenchmark(nonce)
        closeSelectionOverlay()
        articleJob = serviceScope.launch {
            if (report) filesDir.resolve("codex-article-result.json").delete()
            val originalUrl = visibleBrowserArticleUrl(rootInActiveWindow)
            val result = articleCapture.capture()
            if (report) {
                val json = JSONObject()
                    .put("coverage", result.coverage.name)
                    .put("route", result.route.name)
                    .put("reason", result.reason)
                    .put("elapsed_ms", result.elapsedMs)
                    .put("scroll_actions", result.scrollActions)
                    .put("blocks", JSONArray(result.blocks))
                result.boundaryEvidence?.let { evidence ->
                    json.put("boundary_evidence", JSONObject()
                        .put("start_verified", evidence.startVerified)
                        .put("initial_end_exposed", evidence.initialEndExposed)
                        .put("end_marker_seen", evidence.endMarkerSeen)
                        .put("terminal_end_exposed", evidence.terminalEndExposed))
                }
                filesDir.resolve("codex-article-result.json").writeText(json.toString())
            }
            val suggestedUrl = originalUrl?.takeIf {
                result.coverage != Coverage.COMPLETE && it == visibleBrowserArticleUrl(rootInActiveWindow)
            }
            showArticlePreview(result, suggestedUrl)
        }
    }

    private fun isSyntheticBenchmark(nonce: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val packageName = root.packageName?.toString()
        if (packageName == "dev.codex.articlefixture") return true
        if (packageName != "com.android.chrome" && packageName != "org.mozilla.firefox") return false
        if (!nonce.matches(Regex("[a-f0-9]{32}"))) return false
        val marker = "Article benchmark $nonce"
        fun containsMarker(node: AccessibilityNodeInfo): Boolean {
            if (node.text?.toString() == marker || node.contentDescription?.toString() == marker) return true
            for (index in 0 until node.childCount) {
                if (node.getChild(index)?.let(::containsMarker) == true) return true
            }
            return false
        }
        return containsMarker(root)
    }

    private fun showArticlePreview(result: ArticleResult, suggestedUrl: String?) {
        var visibleResult = result
        val preview = ArticlePreview(this, ::closeArticlePreview, ::readCapturedArticle) { url ->
            serviceScope.launch {
                val view = articlePreview ?: return@launch
                val fetched = capturePublicUrl(url)
                if (articlePreview !== view) return@launch
                if (fetched.coverage != Coverage.COMPLETE && visibleResult.blocks.isNotEmpty()) {
                    view.showStatus(visibleResult, fetched.reason)
                } else {
                    visibleResult = fetched
                    view.show(fetched)
                }
            }
        }
        floatingBubbleView?.visibility = View.INVISIBLE
        try {
            windowManager.addView(preview, preview.windowParams)
            articlePreview = preview
            preview.show(result)
            suggestedUrl?.let(preview::suggestPublicUrl)
        } catch (_: WindowManager.BadTokenException) {
            floatingBubbleView?.visibility = View.VISIBLE
        }
    }

    private fun readCapturedArticle(article: ArticleResult) {
        val view = articlePreview ?: return
        val started = ArticlePlaybackService.start(this, article.text, ReadToMeApp.instance.preferences.playbackSpeed) { state ->
            if (articlePreview === view) {
                if (state is PlaybackState.Error) view.showStatus(article, state.message)
                else closeArticlePreview()
            }
        }
        if (!started) view.showStatus(article, "Android did not allow background playback. Try again from ReadToMe.")
    }

    private fun closeArticlePreview() {
        articlePreview?.let { if (it.isAttachedToWindow) windowManager.removeView(it) }
        articlePreview = null
        floatingBubbleView?.visibility = View.VISIBLE
    }

    private suspend fun readArticleWindowOcr(windowId: Int): List<OcrLine> {
        if (Build.VERSION.SDK_INT < 34) return emptyList()
        return withTimeoutOrNull(3500) {
            suspendCancellableCoroutine { continuation ->
                takeScreenshotOfWindow(windowId, ContextCompat.getMainExecutor(this@ReadToMeAccessibilityService), object : TakeScreenshotCallback {
                    override fun onSuccess(result: ScreenshotResult) {
                        val bitmap = result.hardwareBuffer.use { buffer ->
                            Bitmap.wrapHardwareBuffer(buffer, result.colorSpace)?.copy(Bitmap.Config.ARGB_8888, false)
                        }
                        if (bitmap == null || !continuation.isActive) {
                            bitmap?.recycle()
                            if (continuation.isActive) continuation.resume(emptyList())
                            return
                        }
                        val bitmapHeight = bitmap.height
                        textRecognizer.process(InputImage.fromBitmap(bitmap, 0))
                            .addOnCompleteListener { task ->
                                bitmap.recycle()
                                if (continuation.isActive) {
                                    val lines = if (task.isSuccessful) task.result.articleLines(bitmapHeight) else emptyList()
                                    continuation.resume(lines)
                                }
                            }
                    }

                    override fun onFailure(errorCode: Int) {
                        if (continuation.isActive) continuation.resume(emptyList())
                    }
                })
            }
        }.orEmpty()
    }

    private fun closeSelectionOverlay() {
        try {
            selectionOverlayView?.let {
                if (it.isAttachedToWindow) {
                    windowManager.removeView(it)
                }
                selectionOverlayView = null
            }
        } catch (e: Exception) {
            Log.w(TAG, "Erro ao fechar SelectionOverlayView", e)
        } finally {
            selectionOverlayView = null
            floatingBubbleView?.visibility = View.VISIBLE
            isProcessingSelection = false
        }
    }

    // =========================================================================
    // PIPELINE HÍBRIDO DE CAPTURA
    // =========================================================================

    private fun handleSelection(selectedRect: Rect) {
        if (isProcessingSelection) {
            Log.w(TAG, "handleSelection já em andamento, ignorando evento duplicado.")
            return
        }
        isProcessingSelection = true

        try {
            // Interrompe qualquer áudio anterior
            ReadToMeApp.instance.ttsEngine.stop()

            // Prioridade 1: Buscar nós nativos de texto dentro da área selecionada
            val extractedNodeText = extractTextFromAccessibilityNodes(selectedRect)

            if (extractedNodeText.isNotBlank()) {
                closeSelectionOverlay()
                dispatchTextToPipeline(extractedNodeText)
                return
            }

            // Prioridade 2: Fallback para Screenshot + OCR (API 30+)
            Log.d(TAG, "Nenhum nó de texto nativo encontrado. Acionando Fallback OCR...")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                captureScreenshotAndOcr(selectedRect)
            } else {
                Log.e(TAG, "Fallback de screenshot requer Android 11+ (API 30).")
                Toast.makeText(this, "No accessible text found.", Toast.LENGTH_SHORT).show()
                closeSelectionOverlay()
                isProcessingSelection = false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Erro durante handleSelection", e)
            closeSelectionOverlay()
            isProcessingSelection = false
        }
    }

    private fun extractTextFromAccessibilityNodes(selectedRect: Rect): String {
        val collectedNodes = mutableListOf<Pair<Rect, CharSequence>>()
        val visitedRoots = mutableSetOf<AccessibilityNodeInfo>()

        fun traverse(node: AccessibilityNodeInfo?) {
            if (node == null || !node.isVisibleToUser) return

            val nodeRect = Rect()
            node.getBoundsInScreen(nodeRect)

            if (Rect.intersects(nodeRect, selectedRect)) {
                val text = node.text ?: node.contentDescription
                if (!text.isNullOrBlank()) {
                    collectedNodes.add(Pair(nodeRect, text))
                }
            }

            for (i in 0 until node.childCount) {
                traverse(node.getChild(i))
            }
        }

        // 1. Tenta a janela ativa principal
        rootInActiveWindow?.let { root ->
            visitedRoots.add(root)
            traverse(root)
        }

        // 2. Explora todas as demais janelas interativas do sistema
        try {
            for (window in windows) {
                val root = window.root
                if (root != null && visitedRoots.add(root)) {
                    traverse(root)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Erro ao iterar windows de acessibilidade", e)
        }

        // Ordena espacialmente (top-to-bottom, left-to-right) para fluxo natural de leitura
        collectedNodes.sortWith(compareBy({ it.first.top }, { it.first.left }))

        return collectedNodes.joinToString(separator = "\n") { it.second.toString().trim() }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    @SuppressLint("WrongConstant")
    private fun captureScreenshotAndOcr(selectedRect: Rect) {
        selectionOverlayView?.visibility = View.INVISIBLE
        floatingBubbleView?.visibility = View.INVISIBLE

        Choreographer.getInstance().postFrameCallback {
            takeScreenshot(
                Display.DEFAULT_DISPLAY,
                ContextCompat.getMainExecutor(this),
                object : TakeScreenshotCallback {
                    override fun onSuccess(screenshotResult: ScreenshotResult) {
                        try {
                            val hardwareBuffer = screenshotResult.hardwareBuffer
                            val colorSpace = screenshotResult.colorSpace

                            val hwBitmap = Bitmap.wrapHardwareBuffer(hardwareBuffer, colorSpace)
                            val softwareBitmap = hwBitmap?.copy(Bitmap.Config.ARGB_8888, false)
                            hardwareBuffer.close()

                            if (softwareBitmap != null) {
                                processCroppedBitmapWithOcr(softwareBitmap, selectedRect)
                            } else {
                                Log.e(TAG, "Falha ao converter HardwareBuffer em Software Bitmap.")
                                isProcessingSelection = false
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Erro no processamento do screenshot", e)
                            isProcessingSelection = false
                        } finally {
                            closeSelectionOverlay()
                        }
                    }

                    override fun onFailure(errorCode: Int) {
                        Log.e(TAG, "takeScreenshot falhou com código: $errorCode")
                        Toast.makeText(this@ReadToMeAccessibilityService, "Could not capture the screen.", Toast.LENGTH_SHORT).show()
                        closeSelectionOverlay()
                        isProcessingSelection = false
                    }
                }
            )
        }
    }

    private fun processCroppedBitmapWithOcr(bitmap: Bitmap, rect: Rect) {
        val safeLeft = rect.left.coerceIn(0, bitmap.width - 1)
        val safeTop = rect.top.coerceIn(0, bitmap.height - 1)
        val safeWidth = rect.width().coerceAtMost(bitmap.width - safeLeft)
        val safeHeight = rect.height().coerceAtMost(bitmap.height - safeTop)

        if (safeWidth <= 0 || safeHeight <= 0) {
            Log.w(TAG, "Dimensões de corte inválidas após clamping.")
            isProcessingSelection = false
            return
        }

        val croppedBitmap = Bitmap.createBitmap(bitmap, safeLeft, safeTop, safeWidth, safeHeight)
        val inputImage = InputImage.fromBitmap(croppedBitmap, 0)

        textRecognizer.process(inputImage)
            .addOnSuccessListener { visionText ->
                val detectedText = visionText.text
                if (detectedText.isNotBlank()) {
                    dispatchTextToPipeline(detectedText)
                } else {
                    Log.w(TAG, "OCR não detectou nenhum texto na área recortada.")
                    Toast.makeText(this, "No text found in this area.", Toast.LENGTH_SHORT).show()
                    isProcessingSelection = false
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Falha no reconhecimento de texto do ML Kit", e)
                Toast.makeText(this, "Text recognition failed.", Toast.LENGTH_SHORT).show()
                isProcessingSelection = false
            }
    }

    /**
     * Sanitiza o texto (com Gemini, se habilitado) e inicia a reprodução de voz via TtsEngine.
     */
    private fun dispatchTextToPipeline(rawText: String) {
        val app = ReadToMeApp.instance
        val prefs = app.preferences

        serviceScope.launch {
            try {
                Toast.makeText(this@ReadToMeAccessibilityService, "Reading screen text…", Toast.LENGTH_SHORT).show()
                val textToRead = if (prefs.isAiCleaningEnabled && prefs.geminiApiKey.isNotBlank()) {
                    val cleanResult = GeminiTextProcessor.cleanOcrText(rawText, prefs.geminiApiKey)
                    cleanResult.getOrDefault(rawText)
                } else {
                    rawText
                }

                setupFloatingBubble()
                app.ttsEngine.stop()
                app.ttsEngine.speak(textToRead, prefs.playbackSpeed)
            } finally {
                isProcessingSelection = false
            }
        }
    }
}
