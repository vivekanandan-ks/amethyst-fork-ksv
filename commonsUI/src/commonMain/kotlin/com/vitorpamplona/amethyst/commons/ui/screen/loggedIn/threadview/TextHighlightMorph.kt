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

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.vitorpamplona.amethyst.commons.ui.components.LocalAnimationsEnabled
import com.vitorpamplona.quartz.nip01Core.core.HexKey
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

internal const val HIGHLIGHT_MORPH_DURATION_MS = 420
internal const val HIGHLIGHT_GLOW_DURATION_MS = 3_000
internal const val HIGHLIGHT_JUMP_HOLD_MS = 320L
internal const val HIGHLIGHT_SEARCH_SETTLE_MS = 280L
internal const val HIGHLIGHT_GLOW_EXTRA_ALPHA = 0.30f
internal const val HIGHLIGHT_H_PAD_DP = 3f
internal const val HIGHLIGHT_END_CORNER_DP = 4f

@Immutable
data class QuoteJumpTarget(
    val noteId: HexKey,
    val text: String,
    val nonce: Int,
)

@Immutable
data class SearchHighlight(
    val query: String = "",
    val exact: Boolean = false,
)

@Stable
class HighlightMorphRegistry(
    val key: Any?,
) {
    private val completed = HashSet<String>()

    fun isCompleted(id: String): Boolean = id in completed

    fun markCompleted(id: String) {
        completed.add(id)
    }
}

@Composable
fun rememberHighlightMorphRegistry(key: Any?): HighlightMorphRegistry = remember(key) { HighlightMorphRegistry(key) }

@Immutable
data class HighlightMorphTarget(
    val itemId: String,
    val registry: HighlightMorphRegistry,
    val settleDelayMs: Long = HIGHLIGHT_JUMP_HOLD_MS,
    val showRestingUntilStart: Boolean = false,
)

val LocalHighlightMorphTarget = compositionLocalOf<HighlightMorphTarget?> { null }
val LocalHighlightMorphController = compositionLocalOf<HighlightMorphController?> { null }

internal fun easeOutQuint(t: Float): Float {
    val c = t.coerceIn(0f, 1f)
    return 1f - (1f - c).pow(5)
}

internal fun computeMorphRect(
    from: Rect,
    to: Rect,
    t: Float,
): Rect {
    val c = t.coerceIn(0f, 1f)
    return Rect(
        left = from.left + (to.left - from.left) * c,
        top = from.top + (to.top - from.top) * c,
        right = from.right + (to.right - from.right) * c,
        bottom = from.bottom + (to.bottom - from.bottom) * c,
    )
}

internal fun computeHighlightAlpha(
    baseAlpha: Float,
    glowProgress: Float,
): Float {
    val p = glowProgress.coerceIn(0f, 1f)
    // Three full trough-to-peak cycles across 3 seconds, settling cleanly on baseAlpha at p = 1.
    val pulse = (1f - cos(p * 6f * PI.toFloat())) * 0.5f
    val envelope = 1f - 0.30f * p
    return (baseAlpha + HIGHLIGHT_GLOW_EXTRA_ALPHA * envelope * pulse).coerceIn(0f, 1f)
}

/**
 * Pads, merges overlapping spans on the same visual line, and midpoint-tiles vertically
 * adjacent lines that overlap horizontally so multi-line hits have no seam or double-alpha.
 */
internal fun mergeHighlightLineRects(
    raw: List<Rect>,
    hPadPx: Float,
    containerWidth: Float,
): List<Rect> {
    if (raw.isEmpty()) return emptyList()
    val padded = ArrayList<Rect>(raw.size)
    val hasBound = containerWidth > 0f
    for (r in raw) {
        val left = min(r.left, r.right)
        val right = max(r.left, r.right)
        val top = min(r.top, r.bottom)
        val bottom = max(r.top, r.bottom)
        if (right - left <= 0.5f || bottom - top <= 0.5f) continue
        val pLeft = if (hasBound) (left - hPadPx).coerceIn(0f, containerWidth) else left - hPadPx
        val pRight = if (hasBound) (right + hPadPx).coerceIn(0f, containerWidth) else right + hPadPx
        if (pRight - pLeft <= 0.5f) continue
        padded.add(Rect(pLeft, top, pRight, bottom))
    }
    if (padded.isEmpty()) return emptyList()

    padded.sortWith(compareBy<Rect> { it.top }.thenBy { it.left })

    // Group spans sharing the same visual line and merge only overlapping/touching horizontal runs.
    val lines = ArrayList<ArrayList<Rect>>()
    for (r in padded) {
        val lastLine = lines.lastOrNull()
        val ref = lastLine?.firstOrNull()
        if (ref != null && abs(r.top - ref.top) <= 2f && abs(r.bottom - ref.bottom) <= 2f) {
            val prev = lastLine.last()
            if (r.left <= prev.right + 1f) {
                lastLine[lastLine.lastIndex] =
                    Rect(
                        left = min(prev.left, r.left),
                        top = min(prev.top, r.top),
                        right = max(prev.right, r.right),
                        bottom = max(prev.bottom, r.bottom),
                    )
            } else {
                lastLine.add(r)
            }
        } else {
            lines.add(arrayListOf(r))
        }
    }

    // Tile adjacent lines at their vertical midpoint when horizontally overlapping.
    for (i in 1 until lines.size) {
        val prevLine = lines[i - 1]
        val curLine = lines[i]
        val prevRef = prevLine[0]
        val curRef = curLine[0]
        val gap = curRef.top - prevRef.bottom
        val maxTileGap = max(prevRef.height, curRef.height) * 0.6f
        val overlapsHorizontally =
            prevLine.any { p -> curLine.any { c -> p.left < c.right && c.left < p.right } }
        if (overlapsHorizontally && gap < maxTileGap) {
            val mid = (prevRef.bottom + curRef.top) * 0.5f
            for (j in prevLine.indices) {
                val p = prevLine[j]
                prevLine[j] = Rect(p.left, p.top, p.right, mid)
            }
            for (j in curLine.indices) {
                val c = curLine[j]
                curLine[j] = Rect(c.left, mid, c.right, c.bottom)
            }
        }
    }

    val out = ArrayList<Rect>(padded.size)
    for (line in lines) {
        out.addAll(line)
    }
    return out
}

internal fun buildHighlightLineRects(
    layout: TextLayoutResult,
    ranges: List<IntRange>,
    text: String,
): List<Rect> {
    if (ranges.isEmpty() || text.isEmpty() || layout.lineCount == 0) return emptyList()
    val safeLen = min(text.length, layout.layoutInput.text.length)
    if (safeLen == 0) return emptyList()
    val out = ArrayList<Rect>(ranges.size)

    for (range in ranges) {
        val rStart = range.first.coerceIn(0, safeLen - 1)
        val rEnd = range.last.coerceIn(0, safeLen - 1)
        if (rEnd < rStart) continue
        val firstLine = layout.getLineForOffset(rStart).coerceIn(0, layout.lineCount - 1)
        val lastLine = layout.getLineForOffset(rEnd).coerceIn(0, layout.lineCount - 1)

        for (line in firstLine..lastLine) {
            val lineStart = layout.getLineStart(line)
            val visibleEndExclusive = layout.getLineEnd(line, visibleEnd = true).coerceAtMost(safeLen)
            if (visibleEndExclusive <= lineStart) continue
            val segStart = max(rStart, lineStart)
            val segEnd = min(rEnd, visibleEndExclusive - 1)
            if (segEnd < segStart) continue

            val lineTop = layout.getLineTop(line)
            val lineBottom = layout.getLineBottom(line)
            if (lineBottom <= lineTop) continue
            val lineRightBound = layout.getLineRight(line)

            // Split BiDi direction runs so mixed LTR/RTL lines highlight only the matched glyphs.
            var runDir: ResolvedTextDirection? = null
            var runLeft = Float.POSITIVE_INFINITY
            var runRight = Float.NEGATIVE_INFINITY
            var hasVisibleGlyph = false

            fun flushRun() {
                if (hasVisibleGlyph && runRight - runLeft > 0.5f) {
                    val clampedRight = min(runRight, lineRightBound)
                    if (clampedRight - runLeft > 0.5f) {
                        out.add(Rect(runLeft, lineTop, clampedRight, lineBottom))
                    }
                }
                runLeft = Float.POSITIVE_INFINITY
                runRight = Float.NEGATIVE_INFINITY
                hasVisibleGlyph = false
            }

            var i = segStart
            while (i <= segEnd) {
                val ch = text[i]
                if (ch.isLowSurrogate() || ch == '\n' || ch == '\r') {
                    i++
                    continue
                }
                val box = layout.getBoundingBox(i)
                if (box.width > 0f && box.height > 0f) {
                    val dir = layout.getBidiRunDirection(i)
                    if (runDir != null && dir != runDir) {
                        flushRun()
                    }
                    runDir = dir
                    if (!ch.isWhitespace() || hasVisibleGlyph) {
                        runLeft = min(runLeft, min(box.left, box.right))
                        runRight = max(runRight, max(box.left, box.right))
                        hasVisibleGlyph = true
                    }
                }
                i++
            }
            flushRun()
        }
    }
    return out
}

@Stable
class HighlightMorphController internal constructor(
    internal val itemId: String,
    internal val registry: HighlightMorphRegistry?,
    internal val initialCompleted: Boolean,
    internal val settleDelayMs: Long,
    internal val showRestingUntilStart: Boolean,
) {
    internal class SegmentEntry(
        var coords: LayoutCoordinates,
        var localRects: List<Rect>,
    )

    private val segments = LinkedHashMap<Any, SegmentEntry>()
    internal val layerPaint = Paint()

    internal val morph = Animatable(if (initialCompleted) 1f else 0f)
    internal val glow = Animatable(if (initialCompleted) 1f else 0f)
    internal var animStarted by mutableStateOf(initialCompleted)
    internal var hasMatches by mutableStateOf(false)
    internal var layoutVersion by mutableIntStateOf(0)
    internal var cardCoords: LayoutCoordinates? = null
    private var lastCardSize = IntSize.Zero

    private var cachedVersion = -1
    private var cachedWidth = -1f
    private var cachedHPad = -1f
    private var cachedCardRects: List<Rect> = emptyList()

    internal fun updateCardCoords(coords: LayoutCoordinates) {
        val size = coords.size
        if (cardCoords !== coords || size != lastCardSize) {
            cardCoords = coords
            lastCardSize = size
            layoutVersion++
        }
    }

    internal fun updateSegment(
        key: Any,
        coords: LayoutCoordinates,
        layout: TextLayoutResult,
        ranges: List<IntRange>,
        text: String,
    ) {
        val rects = buildHighlightLineRects(layout, ranges, text)
        if (rects.isEmpty()) {
            unregister(key)
            return
        }
        segments[key] = SegmentEntry(coords, rects)
        hasMatches = true
        layoutVersion++
    }

    internal fun unregister(key: Any) {
        if (segments.remove(key) != null) {
            hasMatches = segments.isNotEmpty()
            layoutVersion++
        }
    }

    internal fun cardSpaceRects(
        containerWidth: Float,
        hPadPx: Float,
    ): List<Rect> {
        val version = layoutVersion
        if (version == cachedVersion && containerWidth == cachedWidth && hPadPx == cachedHPad) {
            return cachedCardRects
        }
        val root = cardCoords
        if (root == null || !root.isAttached || segments.isEmpty()) {
            cachedVersion = version
            cachedWidth = containerWidth
            cachedHPad = hPadPx
            cachedCardRects = emptyList()
            return emptyList()
        }
        val raw = ArrayList<Rect>(segments.size * 2)
        for (entry in segments.values) {
            val child = entry.coords
            if (!child.isAttached) continue
            val offset = root.localPositionOf(child, Offset.Zero)
            for (r in entry.localRects) {
                raw.add(r.translate(offset))
            }
        }
        val merged = mergeHighlightLineRects(raw, hPadPx = hPadPx, containerWidth = containerWidth)
        cachedVersion = version
        cachedWidth = containerWidth
        cachedHPad = hPadPx
        cachedCardRects = merged
        return merged
    }
}

@Composable
fun rememberHighlightMorphController(
    itemId: String,
    highlightQuery: String,
): HighlightMorphController? {
    val target = LocalHighlightMorphTarget.current
    val animationsEnabled = LocalAnimationsEnabled.current
    if (highlightQuery.isEmpty() || target == null || target.itemId != itemId) return null

    val controller =
        remember(itemId, highlightQuery, target.registry, animationsEnabled, target.settleDelayMs, target.showRestingUntilStart) {
            val completed = !animationsEnabled || target.registry.isCompleted(itemId)
            HighlightMorphController(
                itemId = itemId,
                registry = target.registry,
                initialCompleted = completed,
                settleDelayMs = target.settleDelayMs,
                showRestingUntilStart = target.showRestingUntilStart,
            )
        }

    LaunchedEffect(controller) {
        if (controller.initialCompleted) return@LaunchedEffect
        snapshotFlow { controller.hasMatches }.first { it }
        delay(controller.settleDelayMs)
        if (!controller.hasMatches) return@LaunchedEffect
        controller.animStarted = true
        coroutineScope {
            launch {
                controller.morph.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = HIGHLIGHT_MORPH_DURATION_MS, easing = ::easeOutQuint),
                )
                controller.registry?.markCompleted(controller.itemId)
            }
            launch {
                controller.glow.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = HIGHLIGHT_GLOW_DURATION_MS, easing = LinearEasing),
                )
            }
        }
    }
    return controller
}

fun Modifier.highlightMorphSurface(
    controller: HighlightMorphController?,
    startCorner: Dp = 6.dp,
): Modifier {
    if (controller == null) return this
    return composed {
        val primary = MaterialTheme.colorScheme.primary
        val density = LocalDensity.current
        this
            .onGloballyPositioned { coords -> controller.updateCardCoords(coords) }
            .drawBehind {
                drawHighlightMorph(controller, primary, density, startCorner)
            }
    }
}

private fun DrawScope.drawHighlightMorph(
    controller: HighlightMorphController,
    primary: Color,
    density: Density,
    startCorner: Dp,
) {
    val hPadPx = with(density) { HIGHLIGHT_H_PAD_DP.dp.toPx() }
    val targetRects = controller.cardSpaceRects(containerWidth = size.width, hPadPx = hPadPx)
    if (targetRects.isEmpty()) return

    val endCornerPx = with(density) { HIGHLIGHT_END_CORNER_DP.dp.toPx() }
    val startCornerPx = with(density) { startCorner.toPx() }

    // Global search shows calm resting rects while scrolling past; jumps hold the lit card rect.
    if (!controller.animStarted && controller.showRestingUntilStart) {
        val color = primary.copy(alpha = THREAD_SEARCH_HIGHLIGHT_ALPHA)
        val radius = CornerRadius(endCornerPx, endCornerPx)
        for (rect in targetRects) {
            drawRoundRect(color = color, topLeft = rect.topLeft, size = rect.size, cornerRadius = radius)
        }
        return
    }

    val morphT = controller.morph.value
    val glowT = controller.glow.value
    val alpha = computeHighlightAlpha(THREAD_SEARCH_HIGHLIGHT_ALPHA, glowT)
    val cornerPx = startCornerPx + (endCornerPx - startCornerPx) * morphT
    val corner = CornerRadius(cornerPx, cornerPx)

    if (morphT >= 0.999f) {
        val color = primary.copy(alpha = alpha)
        for (rect in targetRects) {
            drawRoundRect(color = color, topLeft = rect.topLeft, size = rect.size, cornerRadius = corner)
        }
        return
    }

    val fromRect = Rect(Offset.Zero, size)
    if (morphT <= 0.001f) {
        drawRoundRect(
            color = primary.copy(alpha = alpha),
            topLeft = fromRect.topLeft,
            size = fromRect.size,
            cornerRadius = CornerRadius(startCornerPx, startCornerPx),
        )
        return
    }

    if (targetRects.size == 1) {
        val r = computeMorphRect(fromRect, targetRects[0], morphT)
        drawRoundRect(color = primary.copy(alpha = alpha), topLeft = r.topLeft, size = r.size, cornerRadius = corner)
        return
    }

    // One saveLayer keeps overlapping lerped rects at a single uniform alpha during the 420 ms morph.
    val solid = primary.copy(alpha = 1f)
    controller.layerPaint.alpha = alpha
    drawIntoCanvas { canvas ->
        canvas.saveLayer(fromRect, controller.layerPaint)
        try {
            for (target in targetRects) {
                val r = computeMorphRect(fromRect, target, morphT)
                drawRoundRect(color = solid, topLeft = r.topLeft, size = r.size, cornerRadius = corner)
            }
        } finally {
            canvas.restore()
        }
    }
}

@Stable
internal class HighlightTextBinding(
    private val controller: HighlightMorphController?,
) {
    var coords: LayoutCoordinates? = null
    var layout: TextLayoutResult? = null
    var ranges: List<IntRange> = emptyList()
    var text: String = ""

    val onTextLayout: (TextLayoutResult) -> Unit = { result ->
        layout = result
        push()
    }

    fun push() {
        val c = controller ?: return
        val l = layout
        val x = coords
        val r = ranges
        if (l != null && x != null && x.isAttached && r.isNotEmpty()) {
            c.updateSegment(this, x, l, r, text)
        } else {
            c.unregister(this)
        }
    }
}

@Composable
internal fun rememberHighlightTextBinding(
    controller: HighlightMorphController?,
    text: String,
    ranges: List<IntRange>,
): HighlightTextBinding? {
    if (controller == null) return null
    val binding = remember(controller) { HighlightTextBinding(controller) }
    SideEffect {
        binding.text = text
        binding.ranges = ranges
        binding.push()
    }
    DisposableEffect(binding) {
        onDispose { controller.unregister(binding) }
    }
    return binding
}

internal fun Modifier.trackHighlightText(
    binding: HighlightTextBinding?,
    hasMatches: Boolean,
): Modifier {
    if (binding == null || !hasMatches) return this
    return onGloballyPositioned { coords ->
        binding.coords = coords
        binding.push()
    }
}
