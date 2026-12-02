package com.readtome.app.audio

import java.io.File
import java.text.Normalizer
import java.util.Locale

/** Produces Kokoro phonemes without passing article text to the native lexicon frontend. */
internal class KokoroPronunciation(tokens: File, lexicons: List<File>) {
    private val alphabet = tokens.useLines { lines ->
        lines.mapNotNull { line ->
            val symbol = line.trimEnd().dropLastWhile(Char::isDigit).trimEnd().ifEmpty { " " }
            symbol.codePointAt(0).takeIf { symbol.codePointCount(0, symbol.length) == 1 }
        }.toSet()
    }
    private val dictionary = buildMap<String, String> {
        for (lexicon in lexicons) lexicon.forEachLine { line ->
            if (line.isBlank() || line.startsWith('#')) return@forEachLine
            val divider = line.indexOf("||").takeIf { it >= 0 } ?: line.indexOfFirst(Char::isWhitespace)
            if (divider <= 0) return@forEachLine
            val key = normalize(line.take(divider).trim()).lowercase(Locale.ROOT)
            val phones = line.substring(divider).removePrefix("||").trim()
                .replace("||", " ").filterNot(Char::isWhitespace)
            if (phones.isNotEmpty() && phones.length <= MAX_PHONES && phones.codePoints().allMatch { it in alphabet }) {
                putIfAbsent(key, phones)
            }
        }
    }

    fun encode(text: String): Array<IntArray> {
        val words = WORD.findAll(normalize(text)).map { it.value.lowercase(Locale.ROOT) }.toList()
        val buffers = mutableListOf<IntArray>()
        val chunk = mutableListOf<Int>()
        fun append(phones: String) {
            if (phones.isEmpty()) return
            val codes = phones.codePoints().toArray()
            require(codes.all { it in alphabet }) { "The Kokoro model has an incompatible pronunciation inventory." }
            if (chunk.isNotEmpty() && chunk.size + codes.size + 1 > MAX_PHONES) {
                buffers.add(chunk.toIntArray())
                chunk.clear()
            }
            if (chunk.isNotEmpty() && codes.first() !in PAUSE_CODES && ' '.code in alphabet) chunk.add(' '.code)
            chunk.addAll(codes.toList())
        }

        var index = 0
        while (index < words.size) {
            var matchSize = minOf(6, words.size - index)
            var match: String? = null
            while (matchSize > 0) {
                val phrase = words.subList(index, index + matchSize)
                val separator = if (phrase.all { HAN.matches(it) }) "" else " "
                match = dictionary[phrase.joinToString(separator)]
                if (match != null) break
                matchSize--
            }
            if (match != null) {
                append(match)
                index += matchSize
                continue
            }

            val word = words[index++]
            val punctuation = PUNCTUATION[word] ?: word.singleOrNull()?.takeIf { it.code in PAUSE_CODES }?.toString()
            if (punctuation != null) {
                if (punctuation[0].code in alphabet && chunk.isNotEmpty()) append(punctuation)
                continue
            }
            val spokenSymbol = SYMBOLS[word]?.let(dictionary::get)
            if (spokenSymbol != null) {
                append(spokenSymbol)
                continue
            }
            val unaccented = Normalizer.normalize(word, Normalizer.Form.NFD).replace(MARKS, "")
            fun spell(code: Int) {
                val char = code.toChar()
                when {
                    code in 'a'.code..'z'.code -> append(LETTERS[char - 'a'])
                    Character.isDigit(code) -> append(DIGITS[Character.digit(code, 10)])
                    code == '\''.code -> Unit
                    else -> {
                        // An audible, reversible fallback for an unsupported Unicode character.
                        append(LETTERS['u' - 'a'])
                        code.toString(16).forEach { digit ->
                            append(if (digit.isDigit()) DIGITS[digit - '0'] else LETTERS[digit - 'a'])
                        }
                    }
                }
            }
            unaccented.ifEmpty { word }.codePoints().forEachOrdered(::spell)
        }
        if (chunk.isNotEmpty()) buffers.add(chunk.toIntArray())
        return buffers.toTypedArray()
    }

    private companion object {
        const val MAX_PHONES = 175
        val WORD = Regex("\\p{IsHan}|[\\p{L}\\p{M}&&[^\\p{IsHan}]]+(?:'[\\p{L}\\p{M}&&[^\\p{IsHan}]]+)*|\\p{Nd}+|[^\\s]")
        val HAN = Regex("\\p{IsHan}")
        val MARKS = Regex("\\p{M}+")
        val PAUSE_CODES = ",.;:!?—…\"()“.‘’”".codePoints().toArray().toSet()
        val PUNCTUATION = mapOf("、" to ",", "。" to ".", "-" to "—", "–" to "—")
        val SYMBOLS = mapOf("&" to "and", "%" to "percent", "@" to "at", "+" to "plus")
        val LETTERS = listOf("ˈA", "bˈi", "sˈi", "dˈi", "ˈi", "ˈɛf", "ʤˈi", "ˈAʧ", "ˈI", "ʤˈA", "kˈA", "ˈɛl", "ˈɛm",
            "ˈɛn", "ˈO", "pˈi", "kjˈu", "ˈɑɹ", "ˈɛs", "tˈi", "jˈu", "vˈi", "dˈʌbəlju", "ˈɛks", "wˈI", "zˈi")
        val DIGITS = listOf("zˈɪɹO", "wˈʌn", "tˈu", "θɹˈi", "fˈɔɹ", "fˈIv", "sˈɪks", "sˈɛvən", "ˈAt", "nˈIn")

        fun normalize(value: String): String = Normalizer.normalize(value, Normalizer.Form.NFKC).replace('’', '\'')
    }
}
