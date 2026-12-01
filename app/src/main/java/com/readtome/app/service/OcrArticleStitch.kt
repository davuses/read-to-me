package com.readtome.app.service

import kotlin.math.abs

internal data class OcrLine(val text: String, val top: Int)

internal class OcrArticleStitch(initial: List<OcrLine>) {
    enum class Advance { APPENDED, UNCHANGED, UNVERIFIED }

    private var previous = initial
    private val lines = initial.toMutableList()

    fun append(next: List<OcrLine>, scrollDelta: Int, tolerance: Int): Advance {
        if (previous.isEmpty() || next.isEmpty() || scrollDelta < 0) return Advance.UNVERIFIED
        if (next.size == previous.size && next.indices.all { index ->
                next[index].text == previous[index].text &&
                    abs(next[index].top - previous[index].top) <= tolerance
            }
        ) return Advance.UNCHANGED

        if (scrollDelta > 0) return appendMeasured(next, scrollDelta, tolerance)

        val overlaps = (2..minOf(previous.size, next.size - 1)).filter { length ->
            val start = previous.size - length
            val displacement = previous[start].top - next.first().top
            displacement > tolerance &&
                (0 until length).all { offset ->
                    val old = previous[start + offset]
                    val current = next[offset]
                    old.text == current.text &&
                        abs(old.top - current.top - displacement) <= tolerance
                }
        }
        val overlap = overlaps.singleOrNull() ?: return Advance.UNVERIFIED
        val lastOverlap = next[overlap - 1]
        val shift = lines.last().top - lastOverlap.top
        lines.addAll(next.drop(overlap).map { it.copy(top = it.top + shift) })
        previous = next
        return Advance.APPENDED
    }

    private fun appendMeasured(next: List<OcrLine>, delta: Int, tolerance: Int): Advance {
        // Verify the scroll event with text anchors. OCR can spell the same line differently in two frames.
        val matched = previous.mapNotNull { old ->
            next.singleOrNull { current -> abs(old.top - current.top - delta) <= tolerance }
                ?.let { old to it }
        }
        val anchors = matched.filter { (old, current) -> old.text == current.text }
        if (anchors.size < 2 || anchors.size * 3 < matched.size * 2) return Advance.UNVERIFIED
        val advances = anchors.map { (old, current) -> old.top - current.top }.sorted()
        val advance = advances[advances.size / 2]
        if (advance <= tolerance) return Advance.UNVERIFIED
        val shift = lines.last().top - previous.last().top + advance
        val added = next.map { it.copy(top = it.top + shift) }.filter { it.top > lines.last().top + tolerance }
        if (added.isEmpty()) return Advance.UNCHANGED
        val steps = previous.zipWithNext { first, second -> second.top - first.top }.filter { it > 0 }.sorted()
        val step = steps.getOrNull(steps.size / 2) ?: return Advance.UNVERIFIED
        if (added.first().top - lines.last().top > step * 2.5) return Advance.UNVERIFIED
        lines.addAll(added)
        previous = next
        return Advance.APPENDED
    }

    fun paragraphs(): List<String> {
        val steps = lines.zipWithNext { first, second -> second.top - first.top }.filter { it > 0 }.sorted()
        val lineStep = steps.getOrNull(steps.size / 2) ?: Int.MAX_VALUE
        val paragraphs = mutableListOf<String>()
        val paragraph = StringBuilder()
        for ((index, line) in lines.withIndex()) {
            if (index > 0 && line.top - lines[index - 1].top > lineStep * 1.55) {
                paragraphs.add(paragraph.toString())
                paragraph.clear()
            }
            if (paragraph.isNotEmpty()) paragraph.append(' ')
            paragraph.append(line.text)
        }
        if (paragraph.isNotEmpty()) paragraphs.add(paragraph.toString())
        return paragraphs
    }
}
