package com.readtome.app.service

import org.json.JSONException
import org.json.JSONObject
import java.net.URI

private const val BROWSER_PREFIX = "ReadToMe article v1\n"
private const val MAX_BROWSER_PAYLOAD = 120_000

/** Returns null for ordinary Android shares. Recognized envelopes always open a review-only preview. */
internal fun parseBrowserArticle(sharedText: String): ArticleResult? {
    if (!sharedText.startsWith(BROWSER_PREFIX)) return null
    fun unsupported() = ArticleResult(
        emptyList(), Coverage.UNSUPPORTED, ArticleRoute.BROWSER, "ReadToMe could not import this browser capture."
    )
    if (sharedText.length > MAX_BROWSER_PAYLOAD || sharedText.toByteArray(Charsets.UTF_8).size > MAX_BROWSER_PAYLOAD) {
        return unsupported()
    }
    return try {
        val payload = JSONObject(sharedText.removePrefix(BROWSER_PREFIX))
        val url = URI(payload.getString("url"))
        if (url.scheme?.lowercase() !in setOf("http", "https") || url.host.isNullOrBlank() || url.userInfo != null) {
            return unsupported()
        }
        val paragraphs = payload.getJSONArray("blocks")
        if (paragraphs.length() !in 1..2_000) return unsupported()
        val blocks = List(paragraphs.length()) { index -> paragraphs.getString(index) }
        if (blocks.any(String::isBlank) || !ArticleText.hasBody(blocks)) return unsupported()
        val reason = when (payload.optString("boundary")) {
            "explicit-ending" -> "The browser capture reached an explicit article ending."
            "separate-support-section" -> "The browser capture reached a separate supporting section after the article."
            "archived-wikinews-references" -> "The browser capture reached the archived Wikinews references."
                .takeIf { url.host.equals("en.wikinews.org", ignoreCase = true) && url.path.startsWith("/wiki/") }
            else -> null
        }
        ArticleResult(
            blocks, if (reason != null) Coverage.COMPLETE else Coverage.PARTIAL, ArticleRoute.BROWSER,
            reason ?: "The browser supplied article text without confirming its ending.",
            elapsedMs = payload.optLong("elapsedMs").coerceIn(0, 60_000),
            title = payload.optString("title").take(300).takeIf(String::isNotBlank),
            sourceUrl = url.toASCIIString()
        )
    } catch (_: JSONException) {
        unsupported()
    } catch (_: java.net.URISyntaxException) {
        unsupported()
    }
}
