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
package com.vitorpamplona.amethyst.commons.ui.screen.loggedIn.chats.feed

import com.vitorpamplona.amethyst.commons.ui.note.stripQuotesForInnerPreview
import kotlin.test.Test
import kotlin.test.assertEquals

class ChatQuoteBridgeTest {
    @Test
    fun extractQuotePreviewTextStripsMarkersAndBlankLines() {
        assertEquals("hello world", extractQuotePreviewText("> hello\n>\n>   world\n"))
        assertEquals("single line", extractQuotePreviewText("> single line"))
        assertEquals("", extractQuotePreviewText("   \n>\n"))
    }

    @Test
    fun stripChatQuoteRemovesMatchingBlockCleanly() {
        val quote = "> hello\n> world"
        assertEquals("", stripChatQuote(quote, quote))
        assertEquals("reply below", stripChatQuote("$quote\nreply below", quote))
        assertEquals("intro above", stripChatQuote("intro above\n$quote", quote))
        assertEquals("intro\nreply", stripChatQuote("intro\n$quote\nreply", quote))
    }

    @Test
    fun stripChatQuoteLeavesEditedOrMissingTextUntouched() {
        val quote = "> original line"
        val edited = "> edited line\nmy reply"
        assertEquals(edited, stripChatQuote(edited, quote))
        assertEquals("no quote here", stripChatQuote("no quote here", quote))
    }

    @Test
    fun stripQuotesForInnerPreviewFlattensNestedQuotes() {
        assertEquals("my reply", stripQuotesForInnerPreview("> quoted parent\n\nmy reply"))
        assertEquals("only quoted line", stripQuotesForInnerPreview("> only quoted line"))
        assertEquals("plain message", stripQuotesForInnerPreview("plain message"))
    }
}
