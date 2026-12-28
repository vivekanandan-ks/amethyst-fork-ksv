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
package com.vitorpamplona.amethyst.commons.ui.navigation.topbars

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vitorpamplona.amethyst.commons.ui.layouts.FloatingBarEdgePadding
import com.vitorpamplona.amethyst.commons.ui.layouts.FloatingBarTopGap
import com.vitorpamplona.amethyst.commons.ui.layouts.FloatingTopPillShape
import com.vitorpamplona.amethyst.commons.ui.layouts.LocalTopChromeStripHeight
import com.vitorpamplona.amethyst.commons.ui.layouts.modernChromeSurface
import com.vitorpamplona.amethyst.commons.ui.layouts.windowDragRegion
import com.vitorpamplona.amethyst.commons.ui.screen.LocalDisplaySettings

val TopBarSize = 50.dp

@ExperimentalMaterial3Api
@Composable
fun ShorterTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    expandedHeight: Dp = TopBarSize,
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(),
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    val display = LocalDisplaySettings.current
    val floating = display.modernFloatingBars
    val translucent = display.modernTranslucentBlur
    // Non-zero only on plain Scaffold screens under an overlaid desktop tab strip (DisappearingScaffold resets this to 0.dp).
    val stripTop = LocalTopChromeStripHeight.current
    val barModifier = if (stripTop > 0.dp) modifier.padding(top = stripTop) else modifier

    // Leave explicitly transparent/translucent overlay bars (e.g. Profile, Nest, FollowPack) untouched.
    val isOverlayBar = colors.containerColor != Color.Unspecified && colors.containerColor.alpha < 1f
    if ((!floating && !translucent) || isOverlayBar) {
        TopAppBar(
            title,
            barModifier.windowDragRegion(maxTop = 48.dp),
            navigationIcon,
            actions,
            expandedHeight,
            windowInsets,
            colors,
            scrollBehavior,
        )
        return
    }

    val transparentColors =
        colors.copy(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
        )

    if (floating) {
        // Keep status-bar inset and macOS drag region outside the rounded pill.
        Box(
            modifier =
                barModifier
                    .windowDragRegion(maxTop = 48.dp)
                    .windowInsetsPadding(windowInsets)
                    .padding(horizontal = FloatingBarEdgePadding)
                    .padding(top = FloatingBarTopGap),
        ) {
            TopAppBar(
                title = title,
                modifier = Modifier.modernChromeSurface(shape = FloatingTopPillShape),
                navigationIcon = navigationIcon,
                actions = actions,
                expandedHeight = expandedHeight,
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = transparentColors,
                scrollBehavior = scrollBehavior,
            )
        }
    } else {
        TopAppBar(
            title = title,
            modifier =
                barModifier
                    .windowDragRegion(maxTop = 48.dp)
                    .modernChromeSurface(shape = RectangleShape),
            navigationIcon = navigationIcon,
            actions = actions,
            expandedHeight = expandedHeight,
            windowInsets = windowInsets,
            colors = transparentColors,
            scrollBehavior = scrollBehavior,
        )
    }
}
