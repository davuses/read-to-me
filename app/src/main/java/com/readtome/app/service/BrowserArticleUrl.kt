package com.readtome.app.service

import android.view.accessibility.AccessibilityNodeInfo
import java.net.URI

private const val CHROME = "com.android.chrome"

internal fun visibleBrowserArticleUrl(root: AccessibilityNodeInfo?): String? {
    if (root?.packageName?.toString() != CHROME) return null
    if (listOf("location_bar_incognito_badge", "incognito_badge", "incognito_indicator").any { id ->
            root.findAccessibilityNodeInfosByViewId("$CHROME:id/$id").any { it.isVisibleToUser }
        }
    ) return null
    val address = root.findAccessibilityNodeInfosByViewId("$CHROME:id/url_bar")
        .singleOrNull { it.isVisibleToUser && !it.isFocused && !it.isPassword }
        ?.text?.toString() ?: return null
    return parseBrowserArticleUrl(address)
}

internal fun parseBrowserArticleUrl(address: String): String? {
    val shown = address.trim()
    if ('…' in shown || shown.endsWith("...") || shown.any(Char::isWhitespace)) return null
    val uri = runCatching { URI(if ("://" in shown) shown else "https://$shown") }.getOrNull() ?: return null
    val host = uri.host ?: return null
    if (uri.scheme.lowercase() !in setOf("https", "http") || uri.userInfo != null || uri.port != -1) return null
    if ('.' !in host || host.none(Char::isLetter) || host.endsWith(".local", ignoreCase = true)) return null
    if (uri.rawPath.isNullOrBlank() || uri.rawPath == "/" || uri.rawQuery != null || uri.rawFragment != null) return null
    return uri.toASCIIString()
}
