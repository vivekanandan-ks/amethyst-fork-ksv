/*
 * Copyright (c) 2025 Vitor Pamplona
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of
 * this software and associated documentation files (the "Software"), to deal in
 * the Software without restriction, including without limitation the rights to use,
 * copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the
 * Software, and to permit persons to whom the Software is furnished to do so,
 * subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS
 * FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR
 * COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN
 * AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION
 * WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */
package com.vitorpamplona.amethyst.commons.ui.note

import androidx.compose.ui.text.TextRange
import kotlin.test.Test
import kotlin.test.assertEquals

class SelectiveQuoteTest {
    @Test
    fun formatMarkdownQuoteHandlesSingleAndMultilineWithBlankLine() {
        assertEquals("> hello\n\n", formatMarkdownQuote("hello"))
        assertEquals("> line 1\n>\n> line 2\n\n", formatMarkdownQuote("line 1\n\nline 2"))
        assertEquals("", formatMarkdownQuote("   \n  "))
    }

    @Test
    fun splitMarkdownQuotesPreservesTextAboveAndBelowAndMultipleQuotes() {
        val body = "Intro\n> first line\n> second line\nmiddle > not a quote\n> another\nOutro"
        val segments = splitMarkdownQuotes(body)
        assertEquals(
            listOf(
                QuoteBlockSegment("Intro", isQuote = false),
                QuoteBlockSegment("first line\nsecond line", isQuote = true),
                QuoteBlockSegment("middle > not a quote", isQuote = false),
                QuoteBlockSegment("another", isQuote = true),
                QuoteBlockSegment("Outro", isQuote = false),
            ),
            segments,
        )
    }

    @Test
    fun whitespaceNormalizedMatchFindsWrappedMultilineQuote() {
        val source = "Hello   world\nfrom   Amethyst today."
        val ranges = findWhitespaceNormalizedPhraseRanges(source, "world from\namethyst")
        assertEquals(1, ranges.size)
        assertEquals("world\nfrom   Amethyst", source.substring(ranges[0]))
    }

    @Test
    fun resolveQuotedSelectionPreservesSelectionAcrossFocusLoss() {
        val source = "First sentence. Second sentence."
        assertEquals("Second", resolveQuotedSelection(source, TextRange(16, 22), TextRange.Zero))
        // Collapsed current selection (e.g. after focus moves to Quote button) uses last non-empty selection.
        assertEquals("Second", resolveQuotedSelection(source, TextRange.Zero, TextRange(16, 22)))
        assertEquals("Second", resolveQuotedSelection(source, TextRange(5, 5), TextRange(22, 16)))
        assertEquals(source, resolveQuotedSelection(source, TextRange.Zero, TextRange.Zero))
        assertEquals("sentence.", resolveQuotedSelection(source, TextRange(23, 99), TextRange.Zero))
    }
}
