package com.readtome.app.service.ui

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Point
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.readtome.app.R
import com.readtome.app.audio.PlaybackState
import com.readtome.app.audio.TtsEngine
import kotlin.math.abs

/**
 * Botão flutuante inteligente com Mini-Player integrado no estilo ReadToMe Studio:
 * - Modo Compacto: Círculo de 58dp com borda neon laranja e ícone metálico 3D.
 * - Modo Mini-Player: Barra de controles (Play/Pause, Stop, Velocidade e Recolher).
 * - Arrastável com snap suave para a borda da tela.
 * - O botão [X] no mini-player apenas pausa/interrompe o áudio e volta ao modo ícone flutuante.
 */
@SuppressLint("ViewConstructor")
class FloatingBubbleView(
    context: Context,
    private val windowManager: WindowManager,
    private val ttsEngine: TtsEngine,
    private val onCloseRequested: () -> Unit,
    private val onBubbleClicked: () -> Unit
) : FrameLayout(context) {

    companion object {
        private const val TAG = "FloatingBubbleView"
    }

    private val compactSize = dpToPx(58)
    private val expandedWidth = dpToPx(282)

    val layoutParams = WindowManager.LayoutParams().apply {
        type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        format = PixelFormat.TRANSLUCENT
        flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        gravity = Gravity.TOP or Gravity.START
        width = compactSize
        height = compactSize
        x = dpToPx(16)
        y = dpToPx(200)
    }

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var initialX = 0
    private var initialY = 0
    private var initialTouchX = 0f
    private var initialTouchY = 0f
    private var isDragging = false
    private var isMiniPlayerMode = false
    private var layoutAnimation: ValueAnimator? = null

    // Componentes de UI
    private val bubbleContainer: FrameLayout
    private val idleIcon: ImageView
    private val playerLayout: LinearLayout
    private val playPauseBtn: ImageView
    private val nextBtn: ImageView
    private val stopBtn: ImageView
    private val speedBtn: TextView
    private val closeBtn: ImageView

    init {
        val backgroundDrawable = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dpToPx(29).toFloat()
            setColor(Color.parseColor("#18181B")) // Dark Obsidian
            setStroke(dpToPx(2), Color.parseColor("#FF5722")) // Orange Primary Accent
        }

        bubbleContainer = FrameLayout(context).apply {
            background = backgroundDrawable
            elevation = dpToPx(12).toFloat()
            clipToOutline = true
        }

        // Ícone em modo ocioso (Microfone 3D Studio Laranja e Metálico)
        idleIcon = ImageView(context).apply {
            setImageResource(R.drawable.ic_readtome_bubble)
            val pad = dpToPx(2)
            setPadding(pad, pad, pad, pad)
            scaleType = ImageView.ScaleType.CENTER_CROP
        }
        bubbleContainer.addView(idleIcon, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        // Layout horizontal do Mini-Player
        playerLayout = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            visibility = View.GONE
            val padH = dpToPx(10)
            setPadding(padH, 0, padH, 0)
        }

        // Botão Play/Pause (Círculo Laranja com ícone branco)
        playPauseBtn = ImageView(context).apply {
            setImageResource(android.R.drawable.ic_media_pause)
            contentDescription = "Pause playback"
            setColorFilter(Color.WHITE)
            isClickable = true
            isFocusable = true
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#FF5722"))
            }
            val p = dpToPx(8)
            setPadding(p, p, p, p)
            setOnClickListener {
                Log.d(TAG, "Clique no botão Play/Pause do MiniPlayer")
                val state = ttsEngine.playbackState.value
                if (state is PlaybackState.Playing || state is PlaybackState.Buffering) {
                    ttsEngine.pause()
                } else if (state is PlaybackState.Paused) {
                    ttsEngine.resume()
                }
            }
        }
        playerLayout.addView(playPauseBtn, LinearLayout.LayoutParams(dpToPx(40), dpToPx(40)))

        // Botão Stop
        stopBtn = ImageView(context).apply {
            setImageResource(android.R.drawable.ic_media_previous)
            setColorFilter(Color.parseColor("#E0E0E0"))
            isClickable = true
            isFocusable = true
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#27272A"))
                setStroke(dpToPx(1), Color.parseColor("#3F3F46"))
            }
            val p = dpToPx(8)
            setPadding(p, p, p, p)
            setOnClickListener {
                if (ttsEngine.supportsSentenceNavigation) ttsEngine.previousSentence()
                else {
                    ttsEngine.stop()
                    setMiniPlayerVisible(false)
                }
            }
        }
        val stopParams = LinearLayout.LayoutParams(dpToPx(40), dpToPx(40)).apply {
            marginStart = dpToPx(8)
        }
        playerLayout.addView(stopBtn, stopParams)

        nextBtn = ImageView(context).apply {
            setImageResource(android.R.drawable.ic_media_next)
            setColorFilter(Color.WHITE)
            contentDescription = "Next sentence"
            isFocusable = true
            visibility = View.GONE
            setOnClickListener { ttsEngine.nextSentence() }
        }
        playerLayout.addView(nextBtn, LinearLayout.LayoutParams(dpToPx(40), dpToPx(40)))

        // Botão de Velocidade (1.0x / 1.5x / 2.0x)
        speedBtn = TextView(context).apply {
            text = "1.0x"
            contentDescription = "Playback speed, $text"
            setTextColor(Color.parseColor("#FF9800"))
            textSize = 12f
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dpToPx(16).toFloat()
                setColor(Color.parseColor("#27272A"))
                setStroke(dpToPx(1), Color.parseColor("#FF5722"))
            }
            setOnClickListener {
                val current = ttsEngine.currentSpeed
                val next = when {
                    current < 1.2f -> 1.5f
                    current < 1.7f -> 2.0f
                    else -> 1.0f
                }
                text = "${next}x"
                contentDescription = "Playback speed, $text"
                ttsEngine.setPlaybackSpeed(next)
            }
        }
        val speedParams = LinearLayout.LayoutParams(dpToPx(46), dpToPx(34)).apply {
            marginStart = dpToPx(8)
        }
        playerLayout.addView(speedBtn, speedParams)

        // Botão Fechar/Recolher (X): Para o áudio e volta ao ícone circular (sem remover da tela)
        closeBtn = ImageView(context).apply {
            setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
            contentDescription = "Close player"
            setColorFilter(Color.parseColor("#EF4444"))
            isClickable = true
            isFocusable = true
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#27272A"))
                setStroke(dpToPx(1), Color.parseColor("#3F3F46"))
            }
            val p = dpToPx(8)
            setPadding(p, p, p, p)
            setOnClickListener {
                Log.d(TAG, "Clique no botão Fechar: Interrompendo reprodução e recolhendo ao botão flutuante")
                ttsEngine.stop()
                setMiniPlayerVisible(false)
            }
        }
        val closeParams = LinearLayout.LayoutParams(dpToPx(40), dpToPx(40)).apply {
            marginStart = dpToPx(8)
        }
        playerLayout.addView(closeBtn, closeParams)

        bubbleContainer.addView(playerLayout, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(bubbleContainer, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        contentDescription = "Open ReadToMe"
        setOnClickListener { if (!isMiniPlayerMode) onBubbleClicked() }
    }

    /**
     * Atualiza o estado visual do player conforme emissões do motor de áudio.
     */
    fun updatePlaybackState(state: PlaybackState) {
        post {
            val canNavigate = ttsEngine.supportsSentenceNavigation
            nextBtn.visibility = if (canNavigate) View.VISIBLE else View.GONE
            stopBtn.contentDescription = if (canNavigate) "Previous sentence" else "Stop playback"
            stopBtn.setImageResource(if (canNavigate) android.R.drawable.ic_media_previous else android.R.drawable.ic_menu_close_clear_cancel)
            when (state) {
                is PlaybackState.Playing -> {
                    setMiniPlayerVisible(true)
                    playPauseBtn.setImageResource(android.R.drawable.ic_media_pause)
                    playPauseBtn.contentDescription = "Pause playback"
                    speedBtn.text = "${state.speed}x"
                    speedBtn.contentDescription = "Playback speed, ${speedBtn.text}"
                }
                is PlaybackState.Paused -> {
                    setMiniPlayerVisible(true)
                    playPauseBtn.setImageResource(android.R.drawable.ic_media_play)
                    playPauseBtn.contentDescription = "Resume playback"
                }
                is PlaybackState.Buffering -> {
                    setMiniPlayerVisible(true)
                    playPauseBtn.setImageResource(android.R.drawable.ic_popup_sync)
                    playPauseBtn.contentDescription = "Pause buffering"
                }
                is PlaybackState.Idle,
                is PlaybackState.Error -> {
                    setMiniPlayerVisible(false)
                }
            }
        }
    }

    private fun setMiniPlayerVisible(showPlayer: Boolean) {
        if (isMiniPlayerMode == showPlayer) return
        isMiniPlayerMode = showPlayer

        idleIcon.visibility = if (showPlayer) View.GONE else View.VISIBLE
        playerLayout.visibility = if (showPlayer) View.VISIBLE else View.GONE
        isClickable = !showPlayer
        contentDescription = if (showPlayer) null else "Open ReadToMe"
        animateToEdge(if (showPlayer) expandedWidth else compactSize)
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.action) {
            MotionEvent.ACTION_DOWN -> {
                initialX = layoutParams.x
                initialY = layoutParams.y
                initialTouchX = ev.rawX
                initialTouchY = ev.rawY
                isDragging = false
                // Em modo compacto, intercepta sempre para capturar toque ou arrasto
                return !isMiniPlayerMode
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = abs(ev.rawX - initialTouchX)
                val dy = abs(ev.rawY - initialTouchY)
                if (dx > touchSlop || dy > touchSlop) {
                    layoutAnimation?.cancel()
                    initialX = layoutParams.x
                    initialY = layoutParams.y
                    isDragging = true
                    return true
                }
            }
        }
        return false
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                initialX = layoutParams.x
                initialY = layoutParams.y
                initialTouchX = event.rawX
                initialTouchY = event.rawY
                isDragging = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = (event.rawX - initialTouchX).toInt()
                val dy = (event.rawY - initialTouchY).toInt()

                if (!isDragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                    layoutAnimation?.cancel()
                    initialX = layoutParams.x
                    initialY = layoutParams.y
                    isDragging = true
                }

                if (isDragging && isAttachedToWindow) {
                    val screenW = getRealScreenWidth()
                    val screenH = getRealScreenHeight()
                    val newX = (initialX + dx).coerceIn(0, (screenW - layoutParams.width).coerceAtLeast(0))
                    val newY = (initialY + dy).coerceIn(dpToPx(40), screenH - layoutParams.height - dpToPx(40))

                    layoutParams.x = newX
                    layoutParams.y = newY
                    try {
                        windowManager.updateViewLayout(this, layoutParams)
                    } catch (e: Exception) {
                        Log.w(TAG, "Erro ao arrastar FloatingBubble", e)
                    }
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                val dx = abs(event.rawX - initialTouchX)
                val dy = abs(event.rawY - initialTouchY)

                if (!isDragging && dx < touchSlop && dy < touchSlop) {
                    if (!isMiniPlayerMode) {
                        performClick()
                    }
                } else {
                    animateToEdge(if (isMiniPlayerMode) expandedWidth else compactSize)
                }
                isDragging = false
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                if (isDragging) animateToEdge(if (isMiniPlayerMode) expandedWidth else compactSize)
                isDragging = false
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onDetachedFromWindow() {
        layoutAnimation?.cancel()
        super.onDetachedFromWindow()
    }

    private fun animateToEdge(requestedWidth: Int) {
        layoutAnimation?.cancel()
        if (!isAttachedToWindow) return
        val screenWidth = getRealScreenWidth()
        val startWidth = layoutParams.width
        val startX = layoutParams.x
        val targetWidth = requestedWidth.coerceAtMost(screenWidth)
        val margin = dpToPx(12).coerceAtMost((screenWidth - targetWidth) / 2)
        val dockedLeft = startX + startWidth / 2 < screenWidth / 2
        val targetX = if (dockedLeft) margin else screenWidth - targetWidth - margin
        layoutAnimation = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 220
            interpolator = DecelerateInterpolator()
            addUpdateListener { animation ->
                if (isAttachedToWindow) {
                    val fraction = animation.animatedFraction
                    val width = startWidth + ((targetWidth - startWidth) * fraction).toInt()
                    val x = startX + ((targetX - startX) * fraction).toInt()
                    layoutParams.width = width
                    layoutParams.x = x.coerceIn(0, (screenWidth - width).coerceAtLeast(0))
                    try {
                        windowManager.updateViewLayout(this@FloatingBubbleView, layoutParams)
                    } catch (e: Exception) {
                        Log.w(TAG, "Could not position the floating player.", e)
                    }
                }
            }
            start()
        }
    }

    private fun getRealScreenWidth(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            windowManager.currentWindowMetrics.bounds.width()
        } else {
            val point = Point()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealSize(point)
            point.x
        }
    }

    private fun getRealScreenHeight(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            windowManager.currentWindowMetrics.bounds.height()
        } else {
            val point = Point()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealSize(point)
            point.y
        }
    }

    private fun dpToPx(dp: Int): Int =
        (dp * context.resources.displayMetrics.density).toInt()
}
