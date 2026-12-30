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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vitorpamplona.amethyst.commons.ui.components.PlatformBackHandler
import com.vitorpamplona.amethyst.commons.ui.components.rememberModalSheetState
import com.vitorpamplona.amethyst.commons.ui.screen.LocalDisplaySettings
import dev.chrisbanes.haze.blur.HazeBlurDefaults
import kotlinx.coroutines.launch

/**
 * In-window overlay host inside [AmethystApp]'s root window so dialogs, sheets, and menus can use
 * GPU-side Haze blur on Desktop and Android 12+ without CPU readback or pop-in.
 */
val LocalOverlayHost = compositionLocalOf<OverlayHostState?> { null }

internal class OverlayEntry(
    val id: Any,
    val dismissOnBackPress: Boolean,
    val onDismiss: () -> Unit,
    val content: @Composable () -> Unit,
)

@Stable
class OverlayHostState {
    internal val entries = mutableStateListOf<OverlayEntry>()

    // True when AmethystApp owns an active root hazeSource behind InWindowOverlayHost.
    internal var hasBackdrop by mutableStateOf(false)

    internal fun add(entry: OverlayEntry) {
        entries.add(entry)
    }

    internal fun remove(id: Any) {
        entries.removeAll { it.id === id }
    }
}

@Composable
fun InWindowOverlayHost(state: OverlayHostState) {
    if (state.entries.isEmpty()) return

    PlatformBackHandler(onBack = {
        val top = state.entries.lastOrNull()
        if (top != null && top.dismissOnBackPress) {
            top.onDismiss()
        }
    })

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                        val top = state.entries.lastOrNull() ?: return@onPreviewKeyEvent false
                        if (top.dismissOnBackPress) {
                            top.onDismiss()
                        }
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

/** True when GPU Haze blur can sample the app content behind an in-window overlay (Desktop, Android 12+). */
@Composable
fun canUseInWindowGlassOverlay(): Boolean {
    val display = LocalDisplaySettings.current
    return display.modernTranslucentBlur &&
        !display.performanceMode &&
        LocalOverlayHost.current?.hasBackdrop == true &&
        HazeBlurDefaults.isBlurEnabledByDefault()
}

@Composable
private fun RegisterOverlay(
    onDismiss: () -> Unit,
    dismissOnBackPress: Boolean = true,
    content: @Composable () -> Unit,
) {
    val host = LocalOverlayHost.current ?: return
    val id = remember { Any() }
    val currentDismiss by rememberUpdatedState(onDismiss)
    val currentContent by rememberUpdatedState(content)
    DisposableEffect(host, id, dismissOnBackPress) {
        host.add(OverlayEntry(id, dismissOnBackPress = dismissOnBackPress, onDismiss = { currentDismiss() }, content = { currentContent() }))
        onDispose { host.remove(id) }
    }
}

/**
 * Centered dialog rendered inside [LocalOverlayHost] with GPU Haze blur on Desktop and Android 12+,
 * else a standard Compose [Dialog] with translucent styling on Android < 31.
 */
@Composable
fun InWindowGlassDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = FloatingTabPillShape,
    dismissOnClickOutside: Boolean = true,
    dismissOnBackPress: Boolean = true,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    if (canUseInWindowGlassOverlay()) {
        RegisterOverlay(onDismiss = onDismiss, dismissOnBackPress = dismissOnBackPress) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { if (dismissOnClickOutside) onDismiss() },
                        ).imePadding(),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = shape,
                    color = Color.Transparent,
                    contentColor = scheme.onSurface,
                    modifier =
                        Modifier
                            .padding(horizontal = 24.dp, vertical = 24.dp)
                            // Cap width before caller modifier so fillMaxWidth() cannot expand to full window.
                            .widthIn(max = 460.dp)
                            .then(modifier)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            ).modernChromeSurface(
                                shape = shape,
                                keepShape = true,
                            ),
                ) {
                    content()
                }
            }
        }
        return
    }

    val translucent = LocalDisplaySettings.current.modernTranslucentBlur
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = dismissOnBackPress, dismissOnClickOutside = dismissOnClickOutside),
    ) {
        Surface(
            modifier = modifier,
            shape = shape,
            color = if (translucent) scheme.surfaceContainerLow.copy(alpha = 0.90f) else scheme.surfaceContainerHigh,
            contentColor = scheme.onSurface,
        ) {
            content()
        }
    }
}

private val GlassSheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

/**
 * Bottom sheet rendered inside [LocalOverlayHost] with GPU Haze blur and vertical drag-to-dismiss
 * on Desktop and Android 12+, falling back to Material3 [ModalBottomSheet] otherwise.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InWindowGlassBottomSheet(
    onDismiss: () -> Unit,
    sheetState: SheetState = rememberModalSheetState(skipPartiallyExpanded = true),
    maxHeightFraction: Float = 0.85f,
    dismissible: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    if (canUseInWindowGlassOverlay()) {
        RegisterOverlay(onDismiss = onDismiss, dismissOnBackPress = dismissible) {
            val density = LocalDensity.current
            val maxHeight = with(density) { (LocalWindowInfo.current.containerSize.height * maxHeightFraction).toDp() }
            val dismissThresholdPx = with(density) { 120.dp.toPx() }
            val dismissVelocityPx = with(density) { 900.dp.toPx() }
            val dragOffsetY = remember { Animatable(0f) }
            var sheetHeightPx by remember { mutableFloatStateOf(0f) }
            val scope = rememberCoroutineScope()
            val canDismiss by rememberUpdatedState(dismissible)

            fun settle(velocityY: Float) {
                if (!canDismiss) {
                    scope.launch { dragOffsetY.animateTo(0f, spring()) }
                    return
                }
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
                    if (!canDismiss) return@rememberDraggableState
                    scope.launch { dragOffsetY.snapTo((dragOffsetY.value + delta).coerceAtLeast(0f)) }
                }
            val nestedScroll =
                remember(dismissThresholdPx, dismissVelocityPx) {
                    object : NestedScrollConnection {
                        override fun onPreScroll(
                            available: Offset,
                            source: NestedScrollSource,
                        ): Offset {
                            if (canDismiss && available.y < 0f && dragOffsetY.value > 0f) {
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
                            if (canDismiss && available.y > 0f) {
                                val next = (dragOffsetY.value + available.y).coerceAtLeast(0f)
                                scope.launch { dragOffsetY.snapTo(next) }
                                return Offset(0f, available.y)
                            }
                            return Offset.Zero
                        }

                        override suspend fun onPreFling(available: Velocity): Velocity {
                            if (canDismiss && dragOffsetY.value > 0f) {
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
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { if (canDismiss) onDismiss() },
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
                                enabled = dismissible,
                                onDragStopped = { velocity -> settle(velocity) },
                            ).modernChromeSurface(
                                shape = GlassSheetShape,
                                keepShape = true,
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
        onDismissRequest = { if (dismissible) onDismiss() },
        sheetState = sheetState,
        containerColor = if (translucent) scheme.surfaceContainerLow.copy(alpha = 0.90f) else scheme.surfaceContainerLow,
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
    placeBeside: Boolean = false,
    interceptOutsideClicks: Boolean = true,
    extraOffset: IntOffset = IntOffset.Zero,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    RegisterOverlay(onDismiss = onDismiss) {
        val windowSize = LocalWindowInfo.current.containerSize
        val marginPx = with(LocalDensity.current) { 8.dp.roundToPx() }
        var popupSize by remember { mutableStateOf(IntSize.Zero) }

        val pos =
            if (popupSize == IntSize.Zero) {
                IntOffset.Zero
            } else {
                val rawX =
                    when {
                        placeBeside -> {
                            val after = anchorBounds.right
                            val before = anchorBounds.left - popupSize.width
                            if (after + popupSize.width + marginPx <= windowSize.width) after else before
                        }

                        placeAbove -> {
                            anchorBounds.left + (anchorBounds.width - popupSize.width) / 2
                        }

                        else -> {
                            anchorBounds.left
                        }
                    } + extraOffset.x
                val fitsAbove = anchorBounds.top - popupSize.height - marginPx >= 0
                val fitsBelow = anchorBounds.bottom + popupSize.height + marginPx <= windowSize.height
                val rawY =
                    when {
                        placeBeside -> anchorBounds.top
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
        val surfaceContent: @Composable () -> Unit = {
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
                        ),
            ) {
                content()
            }
        }

        if (interceptOutsideClicks) {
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
                surfaceContent()
            }
        } else {
            surfaceContent()
        }
    }
}

/**
 * Telegram-style split floating popup inside a single [RegisterOverlay]: a glass reactions pill
 * above a compact glass options card with a clear gap between them, aligned to the bubble side.
 */
@Composable
fun InWindowSplitPopup(
    anchorBounds: IntRect?,
    onDismiss: () -> Unit,
    topContent: (@Composable () -> Unit)? = null,
    topShape: Shape = FloatingTabPillShape,
    bottomShape: Shape = RoundedCornerShape(20.dp),
    bottomModifier: Modifier = Modifier,
    bottomContent: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    RegisterOverlay(onDismiss = onDismiss) {
        val windowSize = LocalWindowInfo.current.containerSize
        val marginPx = with(LocalDensity.current) { 8.dp.roundToPx() }
        var popupSize by remember { mutableStateOf(IntSize.Zero) }
        val alignEnd = anchorBounds != null && anchorBounds.center.x > windowSize.width / 2

        val pos =
            if (popupSize == IntSize.Zero) {
                IntOffset.Zero
            } else if (anchorBounds == null) {
                val cx = ((windowSize.width - popupSize.width) / 2).coerceAtLeast(marginPx)
                val cy = ((windowSize.height - popupSize.height) / 2).coerceAtLeast(marginPx)
                IntOffset(cx, cy)
            } else {
                val rawX = if (alignEnd) anchorBounds.right - popupSize.width else anchorBounds.left
                val fitsBelow = anchorBounds.bottom + popupSize.height + marginPx <= windowSize.height
                val fitsAbove = anchorBounds.top - popupSize.height - marginPx >= 0
                val rawY =
                    when {
                        fitsBelow -> anchorBounds.bottom + marginPx
                        fitsAbove -> anchorBounds.top - popupSize.height - marginPx
                        else -> (windowSize.height - popupSize.height) / 2
                    }
                val maxX = (windowSize.width - popupSize.width - marginPx).coerceAtLeast(marginPx)
                val maxY = (windowSize.height - popupSize.height - marginPx).coerceAtLeast(marginPx)
                IntOffset(rawX.coerceIn(marginPx, maxX), rawY.coerceIn(marginPx, maxY))
            }
        val maxHeightDp = with(LocalDensity.current) { (windowSize.height - marginPx * 4).coerceAtLeast(160).toDp() }
        val consumeClick = remember { MutableInteractionSource() }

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
            Column(
                horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier =
                    Modifier
                        .offset { pos }
                        .alpha(if (popupSize == IntSize.Zero) 0f else 1f)
                        .heightIn(max = maxHeightDp)
                        .onSizeChanged { popupSize = it },
            ) {
                if (topContent != null) {
                    Surface(
                        shape = topShape,
                        color = Color.Transparent,
                        contentColor = scheme.onSurface,
                        modifier =
                            Modifier
                                .clickable(interactionSource = consumeClick, indication = null, onClick = {})
                                .modernChromeSurface(shape = topShape, keepShape = true),
                    ) {
                        topContent()
                    }
                }
                Surface(
                    shape = bottomShape,
                    color = Color.Transparent,
                    contentColor = scheme.onSurface,
                    modifier =
                        bottomModifier
                            .weight(1f, fill = false)
                            .clickable(interactionSource = consumeClick, indication = null, onClick = {})
                            .modernChromeSurface(shape = bottomShape, keepShape = true),
                ) {
                    bottomContent()
                }
            }
        }
    }
}
