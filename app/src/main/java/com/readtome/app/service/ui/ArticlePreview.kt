package com.readtome.app.service.ui

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.readtome.app.service.ArticleResult
import com.readtome.app.service.Coverage

internal class ArticlePreview(
    context: Context,
    private val dismiss: () -> Unit,
    private val playArticle: ((ArticleResult) -> Unit)? = null,
    fetchUrl: (String) -> Unit
) : LinearLayout(context) {
    val windowParams = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_SECURE,
        PixelFormat.OPAQUE
    ).apply { softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE }

    private val summary = TextView(context)
    private val detail = TextView(context)
    private val text = TextView(context)
    private var currentArticle: ArticleResult? = null
    private val listen = Button(context).apply {
        visibility = View.GONE
        setOnClickListener { currentArticle?.let { playArticle?.invoke(it) } }
    }
    private val fetch = Button(context).apply { this.text = "Fetch" }
    private val urlRow = LinearLayout(context).apply { visibility = View.GONE }
    private val field = EditText(context).apply {
        hint = "Public article URL"
        setTextColor(Color.WHITE)
        setHintTextColor(Color.LTGRAY)
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
        maxLines = 1
    }

    init {
        orientation = VERTICAL
        setBackgroundColor(Color.rgb(24, 24, 27))
        setPadding(dp(20), dp(44), dp(20), dp(16))
        addView(Button(context).apply {
            this.text = "Close preview"
            setOnClickListener { dismiss() }
        }, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        for (view in listOf(summary, detail, text)) view.setTextColor(Color.WHITE)
        summary.textSize = 22f
        detail.textSize = 15f
        detail.setPadding(0, dp(8), 0, dp(16))
        text.textSize = 17f
        text.setTextIsSelectable(true)
        addView(summary)
        addView(detail)
        addView(ScrollView(context).apply { addView(text) }, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
        addView(listen)

        urlRow.addView(field, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        urlRow.addView(fetch)
        fetch.setOnClickListener {
            (context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                .hideSoftInputFromWindow(field.windowToken, 0)
            fetch.isEnabled = false
            detail.text = "Fetching public page…"
            fetchUrl(field.text.toString())
        }
        addView(urlRow)
        addView(Button(context).apply {
            this.text = "Use a public URL"
            setOnClickListener { urlRow.visibility = if (urlRow.isShown) View.GONE else View.VISIBLE }
        })
    }

    fun suggestPublicUrl(url: String) {
        field.setText(url)
        urlRow.visibility = View.VISIBLE
    }

    fun showStatus(result: ArticleResult, reason: String) {
        show(result)
        detail.append("\n$reason")
    }

    fun show(result: ArticleResult) {
        currentArticle = result
        listen.visibility = if (playArticle != null && result.blocks.isNotEmpty()) View.VISIBLE else View.GONE
        listen.text = if (result.coverage == Coverage.COMPLETE) "Read article aloud" else "Read available text aloud"
        summary.text = result.coverage.name.lowercase().replaceFirstChar(Char::uppercase) + " · " + result.route.name
        detail.text = listOfNotNull(
            result.title, result.sourceUrl, result.reason, "${result.blocks.size} blocks · ${result.elapsedMs} ms"
        ).joinToString("\n")
        text.text = result.text
        fetch.isEnabled = true
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(event)
        if (event.action == KeyEvent.ACTION_UP) dismiss()
        return true
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
