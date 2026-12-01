package com.readtome.app.service

import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.dankito.readability4j.Readability4J
import org.jsoup.Jsoup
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
        val fetched = response.parse()
        val article = fetched.select("main article, article, [role=article]").singleOrNull()
        val markedBody = article?.select("[itemprop=articleBody], .entry-content")?.singleOrNull()
        val source = markedBody ?: article
            ?: Readability4J(fetched.location(), fetched.html()).parse().articleContent
            ?: return@withContext result(emptyList(), Coverage.UNSUPPORTED, "The response has no readable article body.")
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
            return@withContext result(emptyList(), Coverage.UNSUPPORTED, "The page contains no usable article paragraphs.")
        }
        val explicitEnd = articleBlocks.lastOrNull()?.let(ArticleText::end) == true
        val ending = responseFits && !pendingContent && (explicitEnd || supportHeading != null)
        result(
            blocks, if (ending) Coverage.COMPLETE else Coverage.PARTIAL,
            when {
                !responseFits -> "The downloaded page exceeded the read limit."
                pendingContent -> "The downloaded page indicates that more content may be available."
                ending -> "The publisher HTML exposed the article ending."
                else -> "Downloaded HTML has no verified article ending."
            }
        )
    } catch (_: IOException) {
        result(emptyList(), Coverage.UNSUPPORTED, "The public page could not be retrieved.")
    } catch (_: IllegalArgumentException) {
        result(emptyList(), Coverage.UNSUPPORTED, "The public page could not be parsed.")
    }
}
