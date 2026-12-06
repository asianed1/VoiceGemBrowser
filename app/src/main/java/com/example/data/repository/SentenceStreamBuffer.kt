package com.example.data.repository

import java.util.Locale

/**
 * Buffers streamed text deltas from Gemini SSE chunks and emits complete,
 * abbreviation-safe spoken sentences as soon as sentence boundaries complete.
 */
class SentenceStreamBuffer(
    private val sanitizer: (String) -> String
) {
    private val pending = StringBuilder()

    fun append(delta: String): List<String> {
        if (delta.isEmpty()) return emptyList()
        pending.append(delta)

        val emitted = mutableListOf<String>()
        while (true) {
            val splitIndex = findNextSentenceBoundary(pending)
            if (splitIndex < 0) break

            val rawSentence = pending.substring(0, splitIndex + 1)
            pending.delete(0, splitIndex + 1)
            // Trim leading whitespace left after delimiter
            while (pending.isNotEmpty() && pending[0].isWhitespace()) {
                pending.deleteCharAt(0)
            }

            val cleaned = sanitizer(rawSentence)
            if (cleaned.isNotBlank()) {
                emitted.add(cleaned)
            }
        }
        return emitted
    }

    fun flushRemainder(): String? {
        if (pending.isEmpty()) return null
        val raw = pending.toString()
        pending.clear()
        val cleaned = sanitizer(raw)
        return cleaned.takeIf { it.isNotBlank() }
    }

    private fun findNextSentenceBoundary(buffer: CharSequence): Int {
        val len = buffer.length
        for (i in 0 until len) {
            val ch = buffer[i]

            // Paragraph / line breaks also signal a clean spoken clause boundary when buffer has content
            if (ch == '\n' && i >= MIN_CLAUSE_CHARS_ON_NEWLINE) {
                return i
            }

            if (ch == '.' || ch == '!' || ch == '?') {
                // Consume any closing punctuation immediately attached (e.g. "?", '."', ").")
                var boundaryEnd = i
                while (boundaryEnd + 1 < len && buffer[boundaryEnd + 1] in CLOSING_PUNCTUATION) {
                    boundaryEnd++
                }

                // Wait for whitespace or end-of-chunk context after punctuation so decimals/URLs don't split mid-token
                val nextIdx = boundaryEnd + 1
                if (nextIdx >= len) {
                    // Wait for the next token/whitespace so we don't break "3." + "5" or "Dr." + "Smith"
                    continue
                }
                val nextChar = buffer[nextIdx]
                if (!nextChar.isWhitespace()) {
                    continue
                }

                // Guard decimals like "7. 5" or "3.5" (already skipped above) and ellipsis "..."
                if (ch == '.' && i > 0 && buffer[i - 1] == '.') {
                    continue
                }

                // Guard abbreviations and single-letter initials (e.g. "Dr.", "U.S.", "J.")
                if (ch == '.' && isAbbreviationOrInitial(buffer, i)) {
                    continue
                }

                // Ensure minimum natural chunk size before cutting tiny fragments like "Yes." unless followed by real text
                val segment = buffer.subSequence(0, boundaryEnd + 1).toString().trim()
                if (segment.length >= MIN_SENTENCE_CHARS) {
                    return boundaryEnd
                }
            }
        }
        return -1
    }

    private fun isAbbreviationOrInitial(buffer: CharSequence, dotIndex: Int): Boolean {
        var wordStart = dotIndex - 1
        while (wordStart >= 0 && !buffer[wordStart].isWhitespace() && buffer[wordStart] !in OPENING_PUNCTUATION) {
            wordStart--
        }
        val token = buffer.subSequence(wordStart + 1, dotIndex).toString()
        if (token.isEmpty()) return true

        val lower = token.lowercase(Locale.US)
        if (ABBREVIATIONS.contains(lower)) return true

        // Multi-period acronyms like "U.S" or "e.g" or "a.m"
        if (token.contains('.')) return true

        // Single-letter initials like "J." or numbered list prefix like "1."
        if (token.length == 1 && (token[0].isLetter() || token[0].isDigit())) return true
        if (token.all { it.isDigit() } && token.length <= 2) return true

        return false
    }

    companion object {
        private const val MIN_SENTENCE_CHARS = 12
        private const val MIN_CLAUSE_CHARS_ON_NEWLINE = 18
        private val CLOSING_PUNCTUATION = setOf('"', '\'', ')', ']', '”', '’')
        private val OPENING_PUNCTUATION = setOf('(', '[', '"', '\'', '“', '‘')
        private val ABBREVIATIONS = setOf(
            "mr", "mrs", "ms", "dr", "prof", "sr", "jr", "st", "rev", "gen", "col",
            "lt", "sgt", "capt", "vs", "etc", "approx", "est", "fig", "no", "vol",
            "jan", "feb", "mar", "apr", "jun", "jul", "aug", "sep", "sept", "oct", "nov", "dec",
            "inc", "ltd", "corp", "co", "ave", "blvd", "rd", "dept", "gov", "pres"
        )
    }
}
