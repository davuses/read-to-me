package com.readtome.app.service

internal enum class Coverage { COMPLETE, PARTIAL, UNSUPPORTED }
internal enum class ArticleRoute { TREE, SCROLL, OCR, URL, BROWSER }

internal data class ArticleBoundaryEvidence(
    val startVerified: Boolean,
    val initialEndExposed: Boolean,
    val endMarkerSeen: Boolean,
    val terminalEndExposed: Boolean
)

internal data class ArticleResult(
    val blocks: List<String>,
    val coverage: Coverage,
    val route: ArticleRoute,
    val reason: String,
    val elapsedMs: Long = 0,
    val scrollActions: Int = 0,
    val boundaryEvidence: ArticleBoundaryEvidence? = null,
    val title: String? = null,
    val sourceUrl: String? = null
) {
    val text: String get() = blocks.joinToString("\n\n")
}

internal object ArticleText {
    private val control = Regex(
        "^(subscribe( now)?|latest offers|cookie settings|return to (the )?(home ?page|top)|" +
            "privacy policy|terms of (use|service)|share( article)?|loading( (the )?article)?[.!…]*|" +
            "sign (in|up)|log in|advertisement|skip to (main )?content)$",
        RegexOption.IGNORE_CASE
    )
    private val endPattern = Regex("^(end of (the )?article|article ends here)[.!]?$", RegexOption.IGNORE_CASE)

    fun end(text: String): Boolean = endPattern.matches(text.trim())

    fun blocks(text: String): List<String> = text.lines()
        .map(String::trim)
        .filter { it.isNotEmpty() && !control.matches(it) && !end(it) }

    fun inlineParagraph(fragments: List<String>): String? {
        if (fragments.count { it.isNotBlank() } < 2) return null
        if (fragments.any { '\n' in it || '\r' in it || (it.isNotBlank() && blocks(it).isEmpty()) }) return null
        val paragraph = fragments.joinToString("").trim()
        return paragraph.takeIf { blocks(it).size == 1 }
    }

    fun hasTreeContinuation(tree: List<String>, visible: List<String>): Boolean {
        if (visible.isEmpty() || visible.size >= tree.size) return false
        var next = 0
        for ((index, block) in tree.withIndex()) {
            if (block != visible[next]) continue
            next++
            if (next == visible.size) return index < tree.lastIndex
        }
        return false
    }

    fun hasBody(blocks: List<String>): Boolean = blocks.sumOf { part -> part.count(Char::isLetter) } >= 28
}
