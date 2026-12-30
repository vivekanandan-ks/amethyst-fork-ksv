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
package com.vitorpamplona.amethyst.commons.ui.screen.loggedIn.threadview

import androidx.compose.ui.geometry.Rect
import com.vitorpamplona.amethyst.commons.search.QueryParser
import com.vitorpamplona.amethyst.commons.ui.screen.loggedIn.search.extractHighlightSpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TextHighlightMorphTest {
    @Test
    fun mergeDropsEmptyAndNormalizesInvertedRects() {
        val merged =
            mergeHighlightLineRects(
                raw =
                    listOf(
                        Rect(10f, 10f, 10f, 30f),
                        Rect(50f, 30f, 20f, 10f),
                    ),
                hPadPx = 3f,
                containerWidth = 100f,
            )
        assertEquals(listOf(Rect(17f, 10f, 53f, 30f)), merged)
    }

    @Test
    fun mergeCombinesOverlappingSameLineAndKeepsSeparateWordsDistinct() {
        val merged =
            mergeHighlightLineRects(
                raw =
                    listOf(
                        Rect(10f, 0f, 30f, 20f),
                        Rect(28f, 0f, 45f, 20f),
                        Rect(70f, 0f, 90f, 20f),
                    ),
                hPadPx = 3f,
                containerWidth = 100f,
            )
        assertEquals(
            listOf(
                Rect(7f, 0f, 48f, 20f),
                Rect(67f, 0f, 93f, 20f),
            ),
            merged,
        )
    }

    @Test
    fun mergeClampsHorizontalPaddingToContainerWidth() {
        val merged =
            mergeHighlightLineRects(
                raw = listOf(Rect(1f, 0f, 99f, 20f)),
                hPadPx = 6f,
                containerWidth = 100f,
            )
        assertEquals(listOf(Rect(0f, 0f, 100f, 20f)), merged)
    }

    @Test
    fun mergeMidpointTilesAdjacentOverlappingLines() {
        val merged =
            mergeHighlightLineRects(
                raw =
                    listOf(
                        Rect(10f, 0f, 60f, 20f),
                        Rect(10f, 24f, 50f, 44f),
                    ),
                hPadPx = 0f,
                containerWidth = 100f,
            )
        assertEquals(
            listOf(
                Rect(10f, 0f, 60f, 22f),
                Rect(10f, 22f, 50f, 44f),
            ),
            merged,
        )
    }

    @Test
    fun mergeDoesNotBridgeAcrossBlankParagraphGap() {
        val merged =
            mergeHighlightLineRects(
                raw =
                    listOf(
                        Rect(10f, 0f, 60f, 20f),
                        Rect(10f, 40f, 60f, 60f),
                    ),
                hPadPx = 0f,
                containerWidth = 100f,
            )
        assertEquals(
            listOf(
                Rect(10f, 0f, 60f, 20f),
                Rect(10f, 40f, 60f, 60f),
            ),
            merged,
        )
    }

    @Test
    fun morphAndAlphaBounds() {
        val from = Rect(0f, 0f, 100f, 100f)
        val to = Rect(20f, 40f, 60f, 60f)
        assertEquals(from, computeMorphRect(from, to, -0.5f))
        assertEquals(to, computeMorphRect(from, to, 1.5f))
        assertEquals(Rect(10f, 20f, 80f, 80f), computeMorphRect(from, to, 0.5f))

        assertEquals(0f, easeOutQuint(0f), 1e-5f)
        assertEquals(1f, easeOutQuint(1f), 1e-5f)
        assertTrue(easeOutQuint(0.5f) > 0.9f)

        val peak1 = computeHighlightAlpha(THREAD_SEARCH_HIGHLIGHT_ALPHA, 1f / 6f)
        val trough1 = computeHighlightAlpha(THREAD_SEARCH_HIGHLIGHT_ALPHA, 2f / 6f)
        val peak2 = computeHighlightAlpha(THREAD_SEARCH_HIGHLIGHT_ALPHA, 3f / 6f)
        val trough2 = computeHighlightAlpha(THREAD_SEARCH_HIGHLIGHT_ALPHA, 4f / 6f)
        val peak3 = computeHighlightAlpha(THREAD_SEARCH_HIGHLIGHT_ALPHA, 5f / 6f)
        val settled = computeHighlightAlpha(THREAD_SEARCH_HIGHLIGHT_ALPHA, 1f)
        assertTrue(peak1 > THREAD_SEARCH_HIGHLIGHT_ALPHA + 0.2f)
        assertTrue(peak2 > THREAD_SEARCH_HIGHLIGHT_ALPHA + 0.2f)
        assertTrue(peak3 > THREAD_SEARCH_HIGHLIGHT_ALPHA + 0.15f)
        assertEquals(THREAD_SEARCH_HIGHLIGHT_ALPHA, trough1, 1e-4f)
        assertEquals(THREAD_SEARCH_HIGHLIGHT_ALPHA, trough2, 1e-4f)
        assertEquals(THREAD_SEARCH_HIGHLIGHT_ALPHA, settled, 1e-5f)
    }

    @Test
    fun extractHighlightSpecStripsOperatorsAndExclusions() {
        val spec = extractHighlightSpec(QueryParser.parse("from:alice kind:1 bitcoin OR lightning -spam"))
        assertEquals("bitcoin lightning", spec.query)
        assertFalse(spec.exact)

        val exactPhrase = extractHighlightSpec(QueryParser.parse("since:2025-01-01 \"hello world\""))
        assertEquals("hello world", exactPhrase.query)
        assertTrue(exactPhrase.exact)

        val operatorOnly = extractHighlightSpec(QueryParser.parse("from:alice kind:1"))
        assertEquals("", operatorOnly.query)
    }
}
