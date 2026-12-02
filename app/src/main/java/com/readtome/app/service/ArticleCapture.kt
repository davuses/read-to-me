package com.readtome.app.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.math.abs

internal class ArticleCapture(
    private val service: AccessibilityService,
    private val readWindowOcr: suspend (Int) -> List<OcrLine>
) {
    private data class Target(val window: Int, val owner: String)
    private data class ContentScope(val node: AccessibilityNodeInfo, val nativeScrollRegion: Boolean)
    private data class Snapshot(
        val tree: MutableList<String> = mutableListOf(),
        val visible: MutableList<WindowStitch.Block> = mutableListOf(),
        var end: Boolean = false,
        var visibleEnd: Boolean = false,
        var endMarkerSeen: Boolean = false,
        var sensitive: Boolean = false
    )

    private var target: Target? = null
    private var scrollDelta = 0
    private var scrollDisplacement = 0
    private var scrollEvents = 0

    fun onScrolled(event: AccessibilityEvent) {
        val active = target ?: return
        if (event.windowId == active.window && event.packageName?.toString() == active.owner) {
            if (event.scrollDeltaY != 0 && event.scrollDeltaY != -1) {
                scrollDelta += event.scrollDeltaY
                scrollDisplacement += event.scrollDeltaY
                scrollEvents++
            }
        }
    }

    suspend fun capture(): ArticleResult {
        val start = SystemClock.elapsedRealtime()
        val initialRoot = service.rootInActiveWindow
            ?: return ArticleResult(emptyList(), Coverage.UNSUPPORTED, ArticleRoute.TREE, "No active article window.")
        val owner = initialRoot.packageName?.toString()
        if (owner == null || owner == service.packageName || owner == "com.android.systemui") {
            return ArticleResult(emptyList(), Coverage.UNSUPPORTED, ArticleRoute.TREE, "Open an article in another app first.")
        }
        val active = Target(initialRoot.windowId, owner)
        target = active
        scrollDisplacement = 0
        scrollEvents = 0
        try {
            val page = contentRoot(initialRoot, active)
            val scope = findArticle(page, active)?.let { ContentScope(it, nativeScrollRegion = false) }
                ?: if (page == initialRoot && active.owner !in BROWSER_PACKAGES) {
                    scrollable(page)?.takeUnless { it == page }?.let { ContentScope(it, nativeScrollRegion = true) }
                } else null
            val scoped = scope?.let { snapshot(it.node, active) }?.takeIf { ArticleText.hasBody(it.tree) }
            val first = scoped ?: snapshot(page, active)
            val tree = captureTree(active, page, first, scope.takeIf { scoped != null })
            val normalized = if (tree.coverage == Coverage.UNSUPPORTED && !first.sensitive && root(active) != null) {
                captureOcr(active)
            } else tree
            return normalized.copy(elapsedMs = SystemClock.elapsedRealtime() - start)
        } finally {
            target = null
        }
    }

    private suspend fun captureOcr(active: Target): ArticleResult {
        fun unsupported(reason: String) = ArticleResult(emptyList(), Coverage.UNSUPPORTED, ArticleRoute.OCR, reason)
        val first = root(active) ?: return unsupported("The foreground window changed.")
        if (isUnsafeForOcr(first, active)) return unsupported("The foreground window contains a sensitive field.")
        val initial = readWindowOcr(active.window)
        val current = root(active) ?: return unsupported("The foreground window changed during OCR.")
        if (isUnsafeForOcr(current, active)) return unsupported("The foreground window contains a sensitive field.")
        if (!ArticleText.hasBody(initial.map(OcrLine::text))) return unsupported("This window exposed no usable article text.")

        val stitch = OcrArticleStitch(initial)
        val tolerance = (8 * service.resources.displayMetrics.density).toInt()
        var attempts = 0
        var reason = "OCR captured one viewport. The rest of the article is unverified."
        while (attempts < 10) {
            val before = root(active) ?: break
            if (isUnsafeForOcr(before, active)) break
            val pane = scrollable(contentRoot(before, active)) ?: break
            if (!hasAction(pane, FORWARD)) break
            scrollDelta = 0
            attempts++
            if (!swipe(pane, forward = true, fraction = .32f)) break
            delay(350)
            val next = root(active) ?: break
            if (isUnsafeForOcr(next, active)) break
            val recognized = readWindowOcr(active.window)
            val after = root(active) ?: break
            if (isUnsafeForOcr(after, active)) break
            when (stitch.append(recognized, scrollDelta, tolerance)) {
                OcrArticleStitch.Advance.APPENDED -> reason = "OCR joined overlapping viewports. The article ending is unverified."
                OcrArticleStitch.Advance.UNCHANGED -> break
                OcrArticleStitch.Advance.UNVERIFIED -> {
                    reason = "OCR could not verify the overlap between viewports."
                    break
                }
            }
        }
        if (root(active) == null) reason = "The foreground window changed during OCR."
        if (scrollDisplacement > 0 && root(active) != null) restore(active, scrollDisplacement)
        return ArticleResult(stitch.paragraphs(), Coverage.PARTIAL, ArticleRoute.OCR, reason, scrollActions = attempts)
    }

    private fun isUnsafeForOcr(root: AccessibilityNodeInfo, active: Target): Boolean =
        containsSensitiveField(root) || snapshot(contentRoot(root, active), active).sensitive

    private fun containsSensitiveField(node: AccessibilityNodeInfo): Boolean {
        if (node.isPassword || (Build.VERSION.SDK_INT >= 34 && node.isAccessibilityDataSensitive)) return true
        return (0 until node.childCount).any { node.getChild(it)?.let(::containsSensitiveField) == true }
    }

    private suspend fun captureTree(
        active: Target,
        initialPage: AccessibilityNodeInfo,
        first: Snapshot,
        scope: ContentScope?
    ): ArticleResult {
        if (!ArticleText.hasBody(first.tree)) {
            return ArticleResult(emptyList(), Coverage.UNSUPPORTED, ArticleRoute.TREE, "No article body in the accessibility tree.")
        }
        val initialContainer = scrollable(initialPage)
        val fromTop = initialContainer == null || !hasAction(initialContainer, BACKWARD)
        var endMarkerSeen = first.endMarkerSeen
        var terminalEndExposed = first.end
        fun boundaryEvidence() = ArticleBoundaryEvidence(fromTop, first.end, endMarkerSeen, terminalEndExposed)
        if (first.end && fromTop) {
            return ArticleResult(first.tree, Coverage.COMPLETE, ArticleRoute.TREE,
                "The article tree exposed an explicit ending.", boundaryEvidence = boundaryEvidence())
        }
        if (initialContainer == null || !ArticleText.hasBody(first.visible.map { it.text })) {
            return ArticleResult(first.tree, Coverage.PARTIAL, ArticleRoute.TREE,
                "The available tree has no verified ending.", boundaryEvidence = boundaryEvidence())
        }

        val stitch = WindowStitch(first.visible)
        val tolerance = (10 * service.resources.displayMetrics.density).toInt()
        // A scoped Firefox tree can expose text beyond the viewport without providing a verified start.
        val watchStableTree = active.owner == FIREFOX && scope != null && !fromTop &&
            ArticleText.hasTreeContinuation(first.tree, first.visible.map { it.text })
        var bestTree = first.tree.toList()
        var confirmedBlocks: List<String>? = null
        var gestures = false
        var stable = 0
        var stableTree = 0
        var attempts = 0
        var reason = "The scroll limit was reached before a verified ending."
        while (attempts < 16) {
            val current = root(active)
            if (current == null) {
                reason = "The foreground window changed."
                break
            }
            val container = scrollable(contentRoot(current, active))
            scrollDelta = 0
            attempts++
            val accepted = if (gestures) swipe(container ?: current, forward = true) else {
                container?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) == true
            }
            if (!accepted && !gestures) {
                gestures = true
                continue
            }
            if (!accepted) {
                reason = if (root(active) == null) {
                    "The foreground window changed."
                } else {
                    "The article no longer accepted scrolling."
                }
                break
            }
            delay(if (stable == 0) 320 else 650)
            val currentRoot = root(active)
            if (currentRoot == null) {
                reason = "The foreground window changed."
                break
            }
            val next = currentSnapshot(currentRoot, active, scope)
            if (next == null) {
                reason = "The article region changed during capture."
                break
            }
            endMarkerSeen = endMarkerSeen || next.endMarkerSeen
            terminalEndExposed = terminalEndExposed || next.end
            if (watchStableTree && next.tree == bestTree &&
                ArticleText.hasTreeContinuation(next.tree, next.visible.map { it.text })) {
                if (++stableTree == 3) {
                    reason = "Scrolling exposed no text beyond the available article tree. The boundaries remain unverified."
                    break
                }
            } else stableTree = 0
            val extendsTree = next.tree.size >= bestTree.size && next.tree.take(bestTree.size) == bestTree
            if (extendsTree) bestTree = next.tree.toList()
            if (next.end && extendsTree && fromTop && bestTree.firstOrNull() == first.tree.firstOrNull()) {
                confirmedBlocks = bestTree
                reason = "The expanded tree exposed the article ending."
                break
            }
            when (stitch.accept(next.visible, scrollDelta, tolerance)) {
                WindowStitch.Advance.APPENDED -> stable = 0
                WindowStitch.Advance.UNCHANGED -> {
                    gestures = true
                    if (++stable == 3) {
                        reason = "Scrolling stopped exposing new text before a verified ending."
                        break
                    }
                }
                WindowStitch.Advance.AMBIGUOUS, WindowStitch.Advance.GAP -> {
                    if (!gestures && attempts < 15) {
                        attempts++
                        val rolledBack = scrollable(contentRoot(currentRoot, active))
                            ?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) == true
                        if (rolledBack) {
                            delay(320)
                            val previousRoot = root(active)
                            if (previousRoot == null) {
                                reason = "The foreground window changed."
                                break
                            }
                            val previous = currentSnapshot(previousRoot, active, scope)
                            if (previous != null && stitch.isAtPreviousViewport(previous.visible, tolerance)) {
                                gestures = true
                                stable = 0
                                continue
                            }
                        }
                    }
                    reason = "The overlap between viewports could not be verified."
                    break
                }
            }
            if (next.visibleEnd && fromTop) {
                confirmedBlocks = stitch.paragraphs()
                reason = "Overlapping viewports reached the article ending."
                break
            }
        }
        val stitched = stitch.paragraphs()
        val blocks = confirmedBlocks
            ?: if (bestTree.sumOf(String::length) >= stitched.sumOf(String::length)) bestTree else stitched
        // Restore only when actual displacement is available and the same window remains active.
        val distance = scrollDisplacement
        if (distance > 0 && scrollEvents > 0 && root(active) != null) {
            restore(active, distance)
        }
        return ArticleResult(
            blocks, if (confirmedBlocks != null) Coverage.COMPLETE else Coverage.PARTIAL,
            ArticleRoute.SCROLL, reason, scrollActions = attempts, boundaryEvidence = boundaryEvidence()
        )
    }

    private suspend fun restore(active: Target, distance: Int) {
        // A native scroll-to-top action is not generally exposed. Use measured, overlapping reverse swipes.
        var remaining = distance
        repeat(12) {
            val current = root(active) ?: return
            val container = scrollable(contentRoot(current, active)) ?: current
            scrollDelta = 0
            if (!swipe(container, forward = false, limitPx = remaining)) return
            delay(220)
            val moved = abs(scrollDelta)
            if (moved == 0) return
            remaining -= moved
            if (remaining < 24) return
        }
    }

    private fun root(active: Target): AccessibilityNodeInfo? =
        service.rootInActiveWindow?.takeIf {
            it.windowId == active.window && it.packageName?.toString() == active.owner
        }

    private fun contentRoot(root: AccessibilityNodeInfo, active: Target): AccessibilityNodeInfo =
        webView(root, active) ?: root

    private fun currentSnapshot(root: AccessibilityNodeInfo, active: Target, scope: ContentScope?): Snapshot? {
        val page = contentRoot(root, active)
        if (scope == null) return snapshot(page, active)
        val currentScope = if (scope.nativeScrollRegion) scrollable(page) else findArticle(page, active)
        return currentScope?.takeIf { it == scope.node }?.let { snapshot(it, active) }
    }

    private fun findArticle(page: AccessibilityNodeInfo, active: Target): AccessibilityNodeInfo? {
        var article: AccessibilityNodeInfo? = null
        fun find(node: AccessibilityNodeInfo): Boolean {
            if (node.packageName?.toString() != active.owner || role(node) in PAGE_CHROME) return true
            if (role(node) == "article") {
                if (article != null) return false
                article = node
                return true
            }
            for (index in 0 until node.childCount) {
                if (node.getChild(index)?.let(::find) == false) return false
            }
            return true
        }
        return if (find(page)) article else null
    }

    private fun role(node: AccessibilityNodeInfo): String? {
        val extras = node.extras
        val engineRole = if (node.packageName?.toString() == FIREFOX) {
            extras.getCharSequence("AccessibilityNodeInfo.geckoRole")
        } else extras.getCharSequence("AccessibilityNodeInfo.chromeRole")
        return (engineRole?.takeIf { it.isNotBlank() }
            ?: extras.getCharSequence("AccessibilityNodeInfo.roleDescription"))
            ?.toString()?.trim()?.lowercase()
    }

    private fun webView(node: AccessibilityNodeInfo, active: Target): AccessibilityNodeInfo? {
        if (node.packageName?.toString() != active.owner) return null
        if (node.className?.toString() == "android.webkit.WebView" && node.isVisibleToUser) return node
        for (index in 0 until node.childCount) {
            val match = node.getChild(index)?.let { webView(it, active) }
            if (match != null) return match
        }
        return null
    }

    private fun snapshot(content: AccessibilityNodeInfo, active: Target): Snapshot {
        val result = Snapshot()
        fun sensitive(node: AccessibilityNodeInfo) =
            node.isEditable || node.isPassword || (Build.VERSION.SDK_INT >= 34 && node.isAccessibilityDataSensitive)

        fun excluded(node: AccessibilityNodeInfo, nodeRole: String?) =
            nodeRole in PAGE_CHROME || node.className?.toString()?.endsWith("Button") == true

        fun append(node: AccessibilityNodeInfo, blocks: List<String>) {
            if (blocks.isEmpty()) return
            result.end = false
            result.tree.addAll(blocks)
            if (node.isVisibleToUser) {
                result.visibleEnd = false
                val bounds = Rect()
                node.getBoundsInScreen(bounds)
                if (!bounds.isEmpty) result.visible.addAll(blocks.map { WindowStitch.Block(it, bounds.top) })
            }
        }

        fun firefoxParagraph(node: AccessibilityNodeInfo): String? {
            val fragments = mutableListOf<String>()
            fun collect(part: AccessibilityNodeInfo): Boolean {
                val partRole = role(part)
                if (part.packageName?.toString() != active.owner || sensitive(part) || excluded(part, partRole) ||
                    (part !== node && partRole == "paragraph")) return false
                val text = part.text?.toString().orEmpty()
                if (ArticleText.end(text) || part.contentDescription?.let { ArticleText.end(it.toString()) } == true) return false
                val before = fragments.size
                for (index in 0 until part.childCount) {
                    val child = part.getChild(index) ?: return false
                    if (!collect(child)) return false
                }
                if (fragments.size == before && text.isNotEmpty()) fragments.add(text)
                return true
            }
            return if (collect(node)) ArticleText.inlineParagraph(fragments) else null
        }

        fun visit(node: AccessibilityNodeInfo) {
            if (node.packageName?.toString() != active.owner) return
            if (sensitive(node)) {
                result.sensitive = true
                return
            }
            val nodeRole = role(node)
            if (excluded(node, nodeRole)) return
            val text = node.text?.toString()?.trim().orEmpty()
            val description = node.contentDescription?.toString()?.trim().orEmpty()
            if (ArticleText.end(text) || ArticleText.end(description)) {
                result.endMarkerSeen = true
                result.end = true
                if (node.isVisibleToUser) result.visibleEnd = true
                return
            }
            if (active.owner == FIREFOX && nodeRole == "paragraph") {
                firefoxParagraph(node)?.let {
                    append(node, listOf(it))
                    return
                }
            }
            val before = result.tree.size
            for (index in 0 until node.childCount) node.getChild(index)?.let(::visit)
            if (result.tree.size != before) return
            append(node, ArticleText.blocks(text))
            if (text.lines().lastOrNull()?.let(ArticleText::end) == true) {
                result.endMarkerSeen = true
                result.end = true
                if (node.isVisibleToUser) result.visibleEnd = true
            }
        }
        visit(content)
        return result
    }

    private fun hasAction(node: AccessibilityNodeInfo, action: AccessibilityNodeInfo.AccessibilityAction): Boolean =
        action in node.actionList

    private fun scrollable(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.isScrollable && (hasAction(node, FORWARD) || hasAction(node, BACKWARD))) return node
        for (index in 0 until node.childCount) {
            val candidate = node.getChild(index)?.let(::scrollable)
            if (candidate != null) return candidate
        }
        return null
    }

    private suspend fun swipe(
        node: AccessibilityNodeInfo,
        forward: Boolean,
        limitPx: Int = Int.MAX_VALUE,
        fraction: Float = .49f
    ): Boolean {
        val bounds = Rect()
        node.getBoundsInScreen(bounds)
        if (bounds.height() < 80 || bounds.width() < 80) return false
        val x = bounds.exactCenterX()
        val low = bounds.top + bounds.height() * .27f
        val distance = minOf(bounds.height() * fraction, limitPx.toFloat())
        val path = Path().apply {
            moveTo(x, if (forward) low + distance else low)
            lineTo(x, if (forward) low else low + distance)
        }
        val gesture = GestureDescription.Builder().addStroke(
            GestureDescription.StrokeDescription(path, 0, 350)
        ).build()
        return withTimeoutOrNull(1500) {
            suspendCancellableCoroutine { continuation ->
                val callback = object : AccessibilityService.GestureResultCallback() {
                    override fun onCompleted(gesture: GestureDescription) {
                        if (continuation.isActive) continuation.resume(true)
                    }
                    override fun onCancelled(gesture: GestureDescription) {
                        if (continuation.isActive) continuation.resume(false)
                    }
                }
                if (!service.dispatchGesture(gesture, callback, null) && continuation.isActive) {
                    continuation.resume(false)
                }
            }
        } == true
    }

    private companion object {
        const val FIREFOX = "org.mozilla.firefox"
        val BROWSER_PACKAGES = setOf("com.android.chrome", FIREFOX)
        val PAGE_CHROME = setOf("navigation", "banner", "contentinfo", "footer", "toolbar", "complementary")
        val FORWARD = AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD
        val BACKWARD = AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD
    }
}
