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
package com.vitorpamplona.amethyst.commons.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.vitorpamplona.amethyst.commons.icons.symbols.Icon
import com.vitorpamplona.amethyst.commons.icons.symbols.MaterialSymbol
import com.vitorpamplona.amethyst.commons.icons.symbols.MaterialSymbols
import com.vitorpamplona.amethyst.commons.ui.layouts.InWindowAnchoredPopup
import com.vitorpamplona.amethyst.commons.ui.layouts.canUseInWindowGlassOverlay
import com.vitorpamplona.amethyst.commons.ui.screen.LocalDisplaySettings
import com.vitorpamplona.amethyst.commons.ui.theme.isLight
import kotlin.math.roundToInt

private val MenuShape = RoundedCornerShape(20.dp)
private val MenuSectionShape = RoundedCornerShape(14.dp)
private val MenuItemShape = RoundedCornerShape(10.dp)

/** Space between the menu's sides and its sections: the 8dp Material already leaves above and below them. */
private val MenuSidePadding = 8.dp

/** Space between sections. */
private val MenuSectionGap = 6.dp

/** Space between a section's edge and its rows. */
private val MenuSectionPadding = 4.dp

/**
 * How far a menu's first row sits below the menu's top edge: Material's 8dp and the section's
 * own padding. A submenu offsets by it to line its first row up with the row that opened it.
 */
val RoundedMenuFirstRowInset = 8.dp + MenuSectionPadding

/**
 * A dropdown in the look of the app's action dialogs ([M3ActionDialog]): a rounded container
 * holding rounded [RoundedMenuSection]s, instead of Material's 4dp menu with flat dividers.
 */
@Composable
fun RoundedDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 0.dp),
    properties: PopupProperties = PopupProperties(focusable = true),
    content: @Composable ColumnScope.() -> Unit,
) {
    var anchorBounds by remember { mutableStateOf<IntRect?>(null) }
    Spacer(
        modifier =
            Modifier.size(0.dp).onGloballyPositioned { coords ->
                val parent = coords.parentLayoutCoordinates?.takeIf { it.isAttached } ?: return@onGloballyPositioned
                val r = parent.boundsInRoot()
                anchorBounds = IntRect(r.left.roundToInt(), r.top.roundToInt(), r.right.roundToInt(), r.bottom.roundToInt())
            },
    )

    val windowSize = LocalWindowInfo.current.containerSize
    val anchor = anchorBounds
    val canAnchorSize = anchor == null || (anchor.width < windowSize.width * 0.9f && anchor.height < windowSize.height * 0.9f)
    if (canUseInWindowGlassOverlay() && canAnchorSize) {
        if (expanded && anchor != null) {
            val offsetPx =
                with(LocalDensity.current) {
                    IntOffset(offset.x.roundToPx(), offset.y.roundToPx())
                }
            InWindowAnchoredPopup(
                anchorBounds = anchor,
                onDismiss = onDismissRequest,
                shape = MenuShape,
                extraOffset = offsetPx,
            ) {
                Column(
                    modifier =
                        modifier
                            .widthIn(min = 112.dp, max = 280.dp + (MenuSidePadding + MenuSectionPadding) * 2)
                            .width(IntrinsicSize.Max)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = MenuSidePadding, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(MenuSectionGap),
                ) {
                    content()
                }
            }
        }
        return
    }

    val translucent = LocalDisplaySettings.current.modernTranslucentBlur
    val scheme = MaterialTheme.colorScheme
    val containerColor = if (translucent) scheme.surfaceContainerHigh.copy(alpha = 0.88f) else scheme.surfaceContainerHigh
    val border =
        if (translucent) {
            val rimColor = if (scheme.isLight) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.12f)
            BorderStroke(0.5.dp, rimColor)
        } else {
            null
        }
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        offset = offset,
        properties = properties,
        shape = MenuShape,
        containerColor = containerColor,
        border = border,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = MenuSidePadding),
            verticalArrangement = Arrangement.spacedBy(MenuSectionGap),
        ) {
            content()
        }
    }
}

/** One group of related rows in a [RoundedDropdownMenu], as [M3ActionSection] is in the dialog. */
@Composable
fun RoundedMenuSection(content: @Composable ColumnScope.() -> Unit) {
    val translucent = LocalDisplaySettings.current.modernTranslucentBlur
    val color =
        if (translucent) {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        }
    Surface(
        shape = MenuSectionShape,
        color = color,
    ) {
        Column(Modifier.padding(MenuSectionPadding)) {
            content()
        }
    }
}

/** Rounds a menu row, so its hover and press highlight is a pill inside the section. */
val RoundedMenuItemModifier = Modifier.clip(MenuItemShape)

/**
 * The container of a [RoundedDropdownMenu], for a menu placed by its own Popup: a submenu,
 * which Material's DropdownMenu cannot place beside its row (its offset shifts both of the sides
 * it tries, so it never flips to the left at the window's edge). Sized and padded as Material
 * sizes its menus.
 */
@Composable
internal fun RoundedMenuColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier =
            Modifier
                // Material's own 112–280dp item bounds, plus this container's side and section padding.
                .widthIn(min = 112.dp, max = 280.dp + (MenuSidePadding + MenuSectionPadding) * 2)
                .width(IntrinsicSize.Max)
                .padding(horizontal = MenuSidePadding, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(MenuSectionGap),
        content = content,
    )
}

@Composable
fun RoundedMenuSurface(content: @Composable ColumnScope.() -> Unit) {
    val translucent = LocalDisplaySettings.current.modernTranslucentBlur
    val scheme = MaterialTheme.colorScheme
    val color = if (translucent) scheme.surfaceContainerHigh.copy(alpha = 0.88f) else scheme.surfaceContainerHigh
    val border =
        if (translucent) {
            val rimColor = if (scheme.isLight) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.12f)
            BorderStroke(0.5.dp, rimColor)
        } else {
            null
        }
    Surface(
        shape = MenuShape,
        color = color,
        shadowElevation = if (translucent) 2.dp else 3.dp,
        border = border,
    ) {
        RoundedMenuColumn(content)
    }
}

/**
 * Places a submenu beside the row that opened it ([anchorBounds]): after it when it fits, else
 * before it, its first row level with that row ([firstRowInsetPx] above it) and kept inside the
 * window.
 */
class SubmenuPositionProvider(
    private val firstRowInsetPx: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val width = popupContentSize.width
        val after = if (layoutDirection == LayoutDirection.Ltr) anchorBounds.right else anchorBounds.left - width
        val before = if (layoutDirection == LayoutDirection.Ltr) anchorBounds.left - width else anchorBounds.right
        val x =
            when {
                after >= 0 && after + width <= windowSize.width -> after
                before >= 0 && before + width <= windowSize.width -> before
                else -> (windowSize.width - width).coerceAtLeast(0)
            }
        val y = (anchorBounds.top - firstRowInsetPx).coerceAtMost(windowSize.height - popupContentSize.height).coerceAtLeast(0)
        return IntOffset(x, y)
    }
}

/**
 * A context menu in the [RoundedDropdownMenu] look, with its corner on the cursor: [at] is the
 * click, in pixels from the top-left of the element the menu is composed in. Material's
 * DropdownMenu opens at that element's corner (and keeps 48dp off the window's top edge), a long
 * way from a right click.
 */
@Composable
fun RoundedCursorMenu(
    at: IntOffset,
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (canUseInWindowGlassOverlay()) {
        var anchorPoint by remember { mutableStateOf<IntRect?>(null) }
        Spacer(
            modifier =
                Modifier.size(0.dp).onGloballyPositioned { coords ->
                    val parent = coords.parentLayoutCoordinates?.takeIf { it.isAttached } ?: return@onGloballyPositioned
                    val r = parent.boundsInRoot()
                    val x = r.left.roundToInt() + at.x
                    val y = r.top.roundToInt() + at.y
                    anchorPoint = IntRect(x, y, x, y)
                },
        )
        val point = anchorPoint ?: return
        InWindowAnchoredPopup(
            anchorBounds = point,
            onDismiss = onDismissRequest,
            shape = MenuShape,
        ) {
            RoundedMenuColumn(content)
        }
        return
    }
    val position = remember(at) { CursorMenuPositionProvider(at) }
    Popup(popupPositionProvider = position, onDismissRequest = onDismissRequest, properties = PopupProperties(focusable = true)) {
        RoundedMenuSurface(content)
    }
}

/**
 * Places a context menu with its corner on the cursor, [at] from the anchor's top-left: below and
 * after it when it fits, else above or before it, and always inside the window.
 */
class CursorMenuPositionProvider(
    private val at: IntOffset,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val x = anchorBounds.left + at.x
        val y = anchorBounds.top + at.y
        val width = popupContentSize.width
        val height = popupContentSize.height
        val after = if (layoutDirection == LayoutDirection.Ltr) x else x - width
        val before = if (layoutDirection == LayoutDirection.Ltr) x - width else x
        val left = if (after >= 0 && after + width <= windowSize.width) after else before
        val top = if (y + height <= windowSize.height) y else y - height
        return IntOffset(
            left.coerceAtMost(windowSize.width - width).coerceAtLeast(0),
            top.coerceAtMost(windowSize.height - height).coerceAtLeast(0),
        )
    }
}

/**
 * One row of a rounded menu, inside a [RoundedMenuSection]: an optional icon, the [text], and a
 * check when [checked], or [trailing] for a control of its own (a row's delete button).
 */
@Composable
fun RoundedMenuRow(
    text: String,
    onClick: () -> Unit,
    leading: MaterialSymbol? = null,
    checked: Boolean = false,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        RoundedMenuItemModifier
            .widthIn(min = 200.dp, max = 320.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(20.dp), contentAlignment = Alignment.Center) {
            leading?.let { Icon(it, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp)) }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (checked) {
            Spacer(Modifier.width(8.dp))
            Icon(MaterialSymbols.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        }
        trailing?.let {
            Spacer(Modifier.width(8.dp))
            it()
        }
    }
}
