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

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.vitorpamplona.amethyst.commons.service.image.argbPixelsToImageBitmap
import com.vitorpamplona.amethyst.commons.ui.components.PlatformBackHandler
import com.vitorpamplona.amethyst.commons.ui.components.rememberModalSheetState
import com.vitorpamplona.amethyst.commons.ui.screen.LocalDisplaySettings
import com.vitorpamplona.amethyst.commons.ui.theme.isLight
import dev.chrisbanes.haze.blur.HazeBlurDefaults
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * In-window overlay host inside [AmethystApp]'s root window so dialogs, sheets, and menus can use
 * live Haze blur (or a Telegram-style frozen 1/12-scale blurred snapshot for modals, including
 * Android API < 31).
 */
val LocalOverlayHost = compositionLocalOf<OverlayHostState?> { null }

internal const val BACKDROP_DOWNSCALE = 12

internal class OverlayEntry(
    val id: Any,
    val isModal: Boolean,
    val onDismiss: () -> Unit,
    val content: @Composable () -> Unit,
)

@Stable
class OverlayHostState {
    internal val entries = mutableStateListOf<OverlayEntry>()
    internal val hasModal by derivedStateOf { entries.any { it.isModal } }
    internal var captureRequested by mutableStateOf(false)
    internal var frozenBackdrop by mutableStateOf<ImageBitmap?>(null)
    internal var backdropLayer: GraphicsLayer? = null

    internal fun add(entry: OverlayEntry) {
        entries.add(entry)
    }

    internal fun remove(id: Any) {
        entries.removeAll { it.id === id }
    }
}

/**
 * Records the app content into a layer only while a modal overlay is capturing its one-shot
 * blurred snapshot (zero extra layer overhead during steady-state scrolling).
 */
@Composable
fun Modifier.recordModalBackdrop(host: OverlayHostState): Modifier {
    val layer = rememberGraphicsLayer()
    DisposableEffect(host, layer) {
        host.backdropLayer = layer
        onDispose { if (host.backdropLayer === layer) host.backdropLayer = null }
    }
    return this.drawWithContent {
        if (host.captureRequested) {
            layer.record { this@drawWithContent.drawContent() }
            drawLayer(layer)
        } else {
            drawContent()
        }
    }
}

/** Downsamples row-major ARGB pixels by [scale] via box averaging, then applies a 2-pass box blur. */
internal fun downsampleAndBoxBlur(
    src: IntArray,
    srcW: Int,
    srcH: Int,
    scale: Int = BACKDROP_DOWNSCALE,
    radius: Int = 2,
): Triple<IntArray, Int, Int> {
    if (srcW <= 0 || srcH <= 0 || src.size < srcW * srcH) return Triple(IntArray(0), 0, 0)
    val safeScale = scale.coerceAtLeast(1)
    val dstW = (srcW / safeScale).coerceAtLeast(1)
    val dstH = (srcH / safeScale).coerceAtLeast(1)
    val dst = IntArray(dstW * dstH)

    for (dy in 0 until dstH) {
        val y0 = (dy * srcH) / dstH
        val y1 = (((dy + 1) * srcH) / dstH).coerceAtLeast(y0 + 1).coerceAtMost(srcH)
        for (dx in 0 until dstW) {
            val x0 = (dx * srcW) / dstW
            val x1 = (((dx + 1) * srcW) / dstW).coerceAtLeast(x0 + 1).coerceAtMost(srcW)
            var aSum = 0
            var rSum = 0
            var gSum = 0
            var bSum = 0
            var count = 0
            for (y in y0 until y1) {
                val row = y * srcW
                for (x in x0 until x1) {
                    val p = src[row + x]
                    aSum += (p ushr 24) and 0xFF
                    rSum += (p ushr 16) and 0xFF
                    gSum += (p ushr 8) and 0xFF
                    bSum += p and 0xFF
                    count++
                }
            }
            dst[dy * dstW + dx] = ((aSum / count) shl 24) or ((rSum / count) shl 16) or ((gSum / count) shl 8) or (bSum / count)
        }
    }

    if (radius <= 0 || (dstW < 2 && dstH < 2)) return Triple(dst, dstW, dstH)
    val tmp = IntArray(dst.size)
    repeat(2) {
        // Horizontal pass
        for (y in 0 until dstH) {
            val row = y * dstW
            for (x in 0 until dstW) {
                val x0 = (x - radius).coerceAtLeast(0)
                val x1 = (x + radius).coerceAtMost(dstW - 1)
                var aSum = 0
                var rSum = 0
                var gSum = 0
                var bSum = 0
                val count = x1 - x0 + 1
                for (k in x0..x1) {
                    val p = dst[row + k]
                    aSum += (p ushr 24) and 0xFF
                    rSum += (p ushr 16) and 0xFF
                    gSum += (p ushr 8) and 0xFF
                    bSum += p and 0xFF
                }
                tmp[row + x] = ((aSum / count) shl 24) or ((rSum / count) shl 16) or ((gSum / count) shl 8) or (bSum / count)
            }
        }
        // Vertical pass
        for (y in 0 until dstH) {
            val y0 = (y - radius).coerceAtLeast(0)
            val y1 = (y + radius).coerceAtMost(dstH - 1)
            val count = y1 - y0 + 1
            for (x in 0 until dstW) {
                var aSum = 0
                var rSum = 0
                var gSum = 0
                var bSum = 0
                for (k in y0..y1) {
                    val p = tmp[k * dstW + x]
                    aSum += (p ushr 24) and 0xFF
                    rSum += (p ushr 16) and 0xFF
                    gSum += (p ushr 8) and 0xFF
                    bSum += p and 0xFF
                }
                dst[y * dstW + x] = ((aSum / count) shl 24) or ((rSum / count) shl 16) or ((gSum / count) shl 8) or (bSum / count)
            }
        }
    }
    return Triple(dst, dstW, dstH)
}

@Composable
fun InWindowOverlayHost(state: OverlayHostState) {
    val windowSize = LocalWindowInfo.current.containerSize
    LaunchedEffect(state.hasModal, windowSize) {
        if (!state.hasModal) {
            state.captureRequested = false
            state.frozenBackdrop = null
            return@LaunchedEffect
        }
        val layer = state.backdropLayer ?: return@LaunchedEffect
        state.frozenBackdrop = null
        state.captureRequested = true
        // Wait two frames so record() executes once before GPU readback.
        withFrameNanos { }
        withFrameNanos { }
        val captured = runCatching { layer.toImageBitmap() }.getOrNull()
        state.captureRequested = false
        if (captured != null && captured.width > 0 && captured.height > 0) {
            val blurred =
                withContext(Dispatchers.Default) {
                    runCatching {
                        val pixels = IntArray(captured.width * captured.height)
                        captured.readPixels(pixels)
                        val (out, w, h) = downsampleAndBoxBlur(pixels, captured.width, captured.height)
                        if (w > 0 && h > 0) argbPixelsToImageBitmap(out, w, h) else null
                    }.getOrNull()
                }
            if (state.hasModal) state.frozenBackdrop = blurred
        }
    }

    if (state.entries.isEmpty()) return

    PlatformBackHandler(onBack = {
        state.entries
            .lastOrNull()
            ?.onDismiss
            ?.invoke()
    })

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                        state.entries
                            .lastOrNull()
                            ?.onDismiss
                            ?.invoke()
                        true
                    } else {
                        false
                    }
                },
    ) {
        state.entries.forEach { entry ->
            entry.content()
        }
    }
}

/** True when in-window modal overlays (with frozen snapshot blur, including Android < 31) can be hosted. */
@Composable
fun canUseInWindowModalOverlay(): Boolean {
    val display = LocalDisplaySettings.current
    return display.modernTranslucentBlur && !display.performanceMode && LocalOverlayHost.current != null
}

/** True when live Haze blur can sample the app content behind an in-window anchored popup. */
@Composable
fun canUseInWindowGlassOverlay(): Boolean =
    canUseInWindowModalOverlay() &&
        LocalChromeHazeState.current != null &&
        HazeBlurDefaults.isBlurEnabledByDefault()

/**
 * Draws the modal's slice of [frozenBackdrop] when captured (skipping per-frame Haze blur and
 * giving Android API < 31 real frosted glass), otherwise falls back to [modernChromeSurface].
 */
@Composable
private fun Modifier.modalGlassSurface(
    shape: Shape,
    tintBaseColor: Color,
): Modifier {
    val frozen = LocalOverlayHost.current?.frozenBackdrop
    if (frozen == null) {
        return this.modernChromeSurface(shape = shape, keepShape = true, tintBaseColor = tintBaseColor)
    }
    val scheme = MaterialTheme.colorScheme
    val isLight = scheme.isLight
    val tint = tintBaseColor.copy(alpha = if (isLight) TINT_ALPHA_LIGHT else TINT_ALPHA_DARK)
    val rimBrush = if (isLight) LightRimBrush else DarkRimBrush
    val windowSize = LocalWindowInfo.current.containerSize
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    return this
        .clip(shape)
        .onGloballyPositioned { coords = it }
        .drawWithContent {
            if (windowSize.width > 0 && windowSize.height > 0 && size.width > 0f && size.height > 0f) {
                val rootPos = coords?.takeIf { it.isAttached }?.positionInRoot() ?: Offset.Zero
                val srcX = ((rootPos.x / windowSize.width) * frozen.width).roundToInt().coerceIn(0, frozen.width - 1)
                val srcY = ((rootPos.y / windowSize.height) * frozen.height).roundToInt().coerceIn(0, frozen.height - 1)
                val srcW = ((size.width / windowSize.width) * frozen.width).roundToInt().coerceIn(1, frozen.width - srcX)
                val srcH = ((size.height / windowSize.height) * frozen.height).roundToInt().coerceIn(1, frozen.height - srcY)
                drawImage(
                    image = frozen,
                    srcOffset = IntOffset(srcX, srcY),
                    srcSize = IntSize(srcW, srcH),
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    filterQuality = FilterQuality.Medium,
                )
            }
            drawRect(tint)
            drawContent()
        }.border(width = 0.5.dp, brush = rimBrush, shape = shape)
}

@Composable
private fun RegisterOverlay(
    isModal: Boolean,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val host = LocalOverlayHost.current ?: return
    val id = remember { Any() }
    val currentDismiss by rememberUpdatedState(onDismiss)
    val currentContent by rememberUpdatedState(content)
    DisposableEffect(host, id) {
        host.add(OverlayEntry(id, isModal = isModal, onDismiss = { currentDismiss() }, content = { currentContent() }))
        onDispose { host.remove(id) }
    }
}

/**
 * Centered dialog rendered inside [LocalOverlayHost] with one-shot frozen blurred backdrop
 * (works on Android 11+, Desktop, and iOS), else a standard Compose [Dialog].
 */
@Composable
fun InWindowGlassDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = FloatingTabPillShape,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    if (canUseInWindowModalOverlay()) {
        RegisterOverlay(isModal = true, onDismiss = onDismiss) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.32f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss,
                        ).imePadding(),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = shape,
                    color = Color.Transparent,
                    contentColor = scheme.onSurface,
                    modifier =
                        modifier
                            .padding(horizontal = 24.dp, vertical = 24.dp)
                            .widthIn(max = 520.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            ).modalGlassSurface(
                                shape = shape,
                                tintBaseColor = scheme.surfaceContainerHigh,
                            ),
                ) {
                    content()
                }
            }
        }
        return
    }

    val translucent = LocalDisplaySettings.current.modernTranslucentBlur
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = modifier,
            shape = shape,
            color = if (translucent) scheme.surfaceContainerHigh.copy(alpha = 0.88f) else scheme.surfaceContainerHigh,
            contentColor = scheme.onSurface,
        ) {
            content()
        }
    }
}

private val GlassSheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

/**
 * Bottom sheet rendered inside [LocalOverlayHost] with one-shot frozen blurred backdrop and
 * vertical drag-to-dismiss, falling back to Material3 [ModalBottomSheet] otherwise.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InWindowGlassBottomSheet(
    onDismiss: () -> Unit,
    sheetState: SheetState = rememberModalSheetState(skipPartiallyExpanded = true),
    maxHeightFraction: Float = 0.85f,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    if (canUseInWindowModalOverlay()) {
        RegisterOverlay(isModal = true, onDismiss = onDismiss) {
            val density = LocalDensity.current
            val maxHeight = with(density) { (LocalWindowInfo.current.containerSize.height * maxHeightFraction).toDp() }
            val dismissThresholdPx = with(density) { 120.dp.toPx() }
            val dismissVelocityPx = with(density) { 900.dp.toPx() }
            val dragOffsetY = remember { Animatable(0f) }
            var sheetHeightPx by remember { mutableFloatStateOf(0f) }
            val scope = rememberCoroutineScope()

            fun settle(velocityY: Float) {
                val targetHeight = if (sheetHeightPx > 0f) sheetHeightPx else dismissThresholdPx * 3f
                val shouldDismiss = dragOffsetY.value > minOf(dismissThresholdPx, targetHeight * 0.25f) || velocityY > dismissVelocityPx
                scope.launch {
                    if (shouldDismiss) {
                        dragOffsetY.animateTo(targetHeight, tween(durationMillis = 180))
                        onDismiss()
                    } else {
                        dragOffsetY.animateTo(0f, spring())
                    }
                }
            }

            val draggableState =
                rememberDraggableState { delta ->
                    scope.launch { dragOffsetY.snapTo((dragOffsetY.value + delta).coerceAtLeast(0f)) }
                }
            val nestedScroll =
                remember(dismissThresholdPx, dismissVelocityPx) {
                    object : NestedScrollConnection {
                        override fun onPreScroll(
                            available: Offset,
                            source: NestedScrollSource,
                        ): Offset {
                            if (available.y < 0f && dragOffsetY.value > 0f) {
                                val next = (dragOffsetY.value + available.y).coerceAtLeast(0f)
                                val consumedY = next - dragOffsetY.value
                                scope.launch { dragOffsetY.snapTo(next) }
                                return Offset(0f, consumedY)
                            }
                            return Offset.Zero
                        }

                        override fun onPostScroll(
                            consumed: Offset,
                            available: Offset,
                            source: NestedScrollSource,
                        ): Offset {
                            if (available.y > 0f) {
                                val next = (dragOffsetY.value + available.y).coerceAtLeast(0f)
                                scope.launch { dragOffsetY.snapTo(next) }
                                return Offset(0f, available.y)
                            }
                            return Offset.Zero
                        }

                        override suspend fun onPreFling(available: Velocity): Velocity {
                            if (dragOffsetY.value > 0f) {
                                settle(available.y)
                                return available
                            }
                            return Velocity.Zero
                        }
                    }
                }

            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .drawBehind {
                                val progress = if (sheetHeightPx > 0f) (dragOffsetY.value / sheetHeightPx).coerceIn(0f, 1f) else 0f
                                drawRect(Color.Black.copy(alpha = 0.32f * (1f - progress)))
                            }.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onDismiss,
                            ),
                )
                Surface(
                    shape = GlassSheetShape,
                    color = Color.Transparent,
                    contentColor = scheme.onSurface,
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .heightIn(max = maxHeight)
                            .onSizeChanged { sheetHeightPx = it.height.toFloat() }
                            .graphicsLayer { translationY = dragOffsetY.value }
                            .nestedScroll(nestedScroll)
                            .draggable(
                                state = draggableState,
                                orientation = Orientation.Vertical,
                                onDragStopped = { velocity -> settle(velocity) },
                            ).modalGlassSurface(
                                shape = GlassSheetShape,
                                tintBaseColor = scheme.surfaceContainerHigh,
                            ).clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            ).navigationBarsPadding(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier =
                                Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .padding(top = 12.dp, bottom = 8.dp)
                                    .size(width = 36.dp, height = 4.dp)
                                    .background(scheme.onSurfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(50)),
                        )
                        content()
                    }
                }
            }
        }
        return
    }

    val translucent = LocalDisplaySettings.current.modernTranslucentBlur
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (translucent) scheme.surfaceContainerHigh.copy(alpha = 0.88f) else scheme.surfaceContainerLow,
        contentColor = scheme.onSurface,
        content = content,
    )
}

/**
 * Anchored popup rendered inside [LocalOverlayHost] so menus/reaction pills get live Haze blur
 * on Desktop and Android 12+, clamped inside the window bounds.
 */
@Composable
fun InWindowAnchoredPopup(
    anchorBounds: IntRect,
    onDismiss: () -> Unit,
    shape: Shape = FloatingTabPillShape,
    placeAbove: Boolean = false,
    extraOffset: IntOffset = IntOffset.Zero,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    RegisterOverlay(isModal = false, onDismiss = onDismiss) {
        val windowSize = LocalWindowInfo.current.containerSize
        val marginPx = with(LocalDensity.current) { 8.dp.roundToPx() }
        var popupSize by remember { mutableStateOf(IntSize.Zero) }

        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
        ) {
            val pos =
                if (popupSize == IntSize.Zero) {
                    IntOffset.Zero
                } else {
                    val rawX =
                        if (placeAbove) {
                            anchorBounds.left + (anchorBounds.width - popupSize.width) / 2
                        } else {
                            anchorBounds.left
                        } + extraOffset.x
                    val fitsAbove = anchorBounds.top - popupSize.height - marginPx >= 0
                    val fitsBelow = anchorBounds.bottom + popupSize.height + marginPx <= windowSize.height
                    val rawY =
                        when {
                            placeAbove && fitsAbove -> anchorBounds.top - popupSize.height
                            !placeAbove && fitsBelow -> anchorBounds.bottom
                            fitsAbove -> anchorBounds.top - popupSize.height
                            else -> anchorBounds.bottom
                        } + extraOffset.y
                    val maxX = (windowSize.width - popupSize.width - marginPx).coerceAtLeast(marginPx)
                    val maxY = (windowSize.height - popupSize.height - marginPx).coerceAtLeast(marginPx)
                    IntOffset(rawX.coerceIn(marginPx, maxX), rawY.coerceIn(marginPx, maxY))
                }
            val maxHeightDp = with(LocalDensity.current) { (windowSize.height - marginPx * 4).coerceAtLeast(120).toDp() }

            Surface(
                shape = shape,
                color = Color.Transparent,
                contentColor = scheme.onSurface,
                modifier =
                    Modifier
                        .offset { pos }
                        .alpha(if (popupSize == IntSize.Zero) 0f else 1f)
                        .heightIn(max = maxHeightDp)
                        .onSizeChanged { popupSize = it }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ).modernChromeSurface(
                            shape = shape,
                            keepShape = true,
                            tintBaseColor = scheme.surfaceContainerHigh,
                        ),
            ) {
                content()
            }
        }
    }
}
