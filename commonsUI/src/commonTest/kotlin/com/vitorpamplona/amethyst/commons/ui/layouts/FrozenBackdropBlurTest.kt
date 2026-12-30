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
package com.vitorpamplona.amethyst.commons.ui.layouts

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FrozenBackdropBlurTest {
    @Test
    fun downsampleAndBoxBlurPreservesUniformColorAndDimensions() {
        val w = 24
        val h = 36
        val color = 0xFF336699.toInt()
        val src = IntArray(w * h) { color }
        val (dst, dstW, dstH) = downsampleAndBoxBlur(src, w, h, scale = 12, radius = 2)
        assertEquals(2, dstW)
        assertEquals(3, dstH)
        assertEquals(6, dst.size)
        dst.forEach { assertEquals(color, it) }
    }

    @Test
    fun downsampleAndBoxBlurSmoothsSharpEdge() {
        val w = 48
        val h = 12
        val src =
            IntArray(w * h) { idx ->
                val x = idx % w
                if (x < w / 2) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
            }
        val (dst, dstW, dstH) = downsampleAndBoxBlur(src, w, h, scale = 12, radius = 1)
        assertEquals(4, dstW)
        assertEquals(1, dstH)
        val leftRed = (dst[0] ushr 16) and 0xFF
        val midRed = (dst[1] ushr 16) and 0xFF
        val rightRed = (dst[3] ushr 16) and 0xFF
        assertTrue(leftRed < midRed && midRed < rightRed)
    }
}
