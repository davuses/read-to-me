package com.readtome.app.service

import com.google.mlkit.vision.text.Text

internal fun Text.articleLines(bitmapHeight: Int): List<OcrLine> {
    val lines = textBlocks.flatMap { it.lines }.mapNotNull { line ->
        line.boundingBox?.let { bounds ->
            ArticleText.blocks(line.text).singleOrNull()?.let { it to bounds }
        }
    }
    val heights = lines.map { (_, bounds) -> bounds.height() }.sorted()
    val edge = (heights.getOrNull(heights.size / 2) ?: return emptyList()) / 3
    return lines.filter { (_, bounds) -> bounds.top > edge && bounds.bottom < bitmapHeight - edge }
        .map { (text, bounds) -> OcrLine(text, bounds.top) }
        .sortedBy(OcrLine::top)
}
