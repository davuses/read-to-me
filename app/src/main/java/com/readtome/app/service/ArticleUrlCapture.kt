package com.readtome.app.service

import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.dankito.readability4j.Readability4J
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.io.IOException
import java.net.URI

private const val ARTICLE_BLOCKS = "p, h1, h2, h3, h4, h5, h6, li, blockquote, pre"
private const val MAX_SOURCE_BYTES = 2_000_000
private val downloadHeading = Regex("downloads?(?: (?:&|and) related information)?", RegexOption.IGNORE_CASE)
private val downloadIntroduction = Regex("^the following sections contain links to download\\b", RegexOption.IGNORE_CASE)

internal suspend fun capturePublicUrl(input: String): ArticleResult = withContext(Dispatchers.IO) {
    val started = SystemClock.elapsedRealtime()
    fun result(blocks: List<String>, coverage: Coverage, reason: String) =
        ArticleResult(blocks, coverage, ArticleRoute.URL, reason, SystemClock.elapsedRealtime() - started)
    val url = runCatching { URI(input.trim()) }.getOrNull()
    if (url?.scheme?.lowercase() !in setOf("http", "https") || url?.host.isNullOrBlank() || url?.userInfo != null) {
        return@withContext result(emptyList(), Coverage.UNSUPPORTED, "Enter a public HTTP or HTTPS article URL.")
    }
    try {
        val response = Jsoup.connect(url.toString()).timeout(10_000).maxBodySize(MAX_SOURCE_BYTES).execute()
        val responseFits = response.bodyAsBytes().size < MAX_SOURCE_BYTES
        extractPublicDocument(response.parse(), responseFits).copy(elapsedMs = SystemClock.elapsedRealtime() - started)
    } catch (_: IOException) {
        result(emptyList(), Coverage.UNSUPPORTED, "The public page could not be retrieved.")
    } catch (_: IllegalArgumentException) {
        result(emptyList(), Coverage.UNSUPPORTED, "The public page could not be parsed.")
    }
}

internal fun extractPublicDocument(fetched: Document, responseFits: Boolean): ArticleResult {
    val wikinews = archivedWikinews(fetched)
    val article = fetched.select("main article, article, [role=article]").singleOrNull()
    val markedBody = article?.select("[itemprop=articleBody], .entry-content")?.singleOrNull()
    val source = wikinews ?: markedBody ?: article
        ?: Readability4J(fetched.location(), fetched.html()).parse().articleContent
        ?: return ArticleResult(emptyList(), Coverage.UNSUPPORTED, ArticleRoute.URL, "The response has no readable article body.")
    val pendingContent = fetched.selectFirst("link[rel=next]") != null ||
        source.`is`("[aria-busy=true], [data-loading=true]") ||
        source.selectFirst("[aria-busy=true], [role=progressbar], [rel=next], [data-loading=true]") != null
    source.select(
        "nav, footer, aside, figure, figcaption, form, button, [hidden], [aria-hidden=true], " +
            "[role=navigation], [role=contentinfo], [role=complementary], .mw-editsection, sup.reference"
    ).remove()
    val trailingSupport = markedBody?.children()?.lastOrNull()?.takeIf {
        it.normalName() == "p" && downloadIntroduction.containsMatchIn(it.text())
    }
    val supportHeading = trailingSupport?.previousElementSibling()?.takeIf {
        it.normalName() in setOf("h2", "h3", "h4", "h5", "h6") && downloadHeading.matches(it.text())
    }
    if (supportHeading != null) {
        supportHeading.remove()
        trailingSupport.remove()
    }
    val articleBlocks = source.select(ARTICLE_BLOCKS).mapNotNull { node ->
        val block = node.clone()
        for (nested in block.select(ARTICLE_BLOCKS)) {
            if (nested !== block) nested.remove()
        }
        block.text().takeIf(String::isNotBlank)
    }
    val blocks = articleBlocks.flatMap(ArticleText::blocks)
    if (!ArticleText.hasBody(blocks)) {
        return ArticleResult(emptyList(), Coverage.UNSUPPORTED, ArticleRoute.URL, "The page contains no usable article paragraphs.")
    }
    val explicitEnd = articleBlocks.lastOrNull()?.let(ArticleText::end) == true
    val ending = responseFits && !pendingContent && (explicitEnd || supportHeading != null || wikinews != null)
    return ArticleResult(
        blocks, if (ending) Coverage.COMPLETE else Coverage.PARTIAL, ArticleRoute.URL,
        when {
            !responseFits -> "The downloaded page exceeded the read limit."
            pendingContent -> "The downloaded page indicates that more content may be available."
            ending && wikinews != null -> "The archived Wikinews article reached its references."
            ending -> "The publisher HTML exposed the article ending."
            else -> "Downloaded HTML has no verified article ending."
        }
    )
}

private fun archivedWikinews(page: Document): Element? {
    val host = runCatching { URI(page.location()).host }.getOrNull()?.lowercase()
    if (host != "en.wikinews.org" || !page.body().hasClass("ns-0")) return null
    if (page.selectFirst("#catlinks a[href='/wiki/Category:Archived']") == null) return null
    val body = page.select("#mw-content-text > .mw-parser-output").singleOrNull()?.clone() ?: return null
    if (body.selectFirst(".xambox a[href='/wiki/Wikinews:Archive_conventions']") == null) return null
    body.select(".noprint, .metadata, table.infobox, .published, .hatnote").remove()
    val references = body.children().firstOrNull { section ->
        (section.id() in setOf("Sources", "External_links") || section.selectFirst("h2#Sources, h2#External_links") != null) &&
            section.nextElementSibling()?.selectFirst("li a[href]") != null
    } ?: return null
    val afterReferences = references.nextElementSiblings()
    val proseAfterReferences = afterReferences.select("p").any(Element::hasText)
    val laterSection = afterReferences.select("h2:not(#Sources, #External_links), h3, h4, h5, h6").isNotEmpty()
    val pendingAfterReferences = afterReferences.select("[aria-busy=true], [data-loading=true], [role=progressbar], [rel=next]").isNotEmpty()
    if (proseAfterReferences || laterSection || pendingAfterReferences) return null
    afterReferences.remove()
    references.remove()
    return body
}
