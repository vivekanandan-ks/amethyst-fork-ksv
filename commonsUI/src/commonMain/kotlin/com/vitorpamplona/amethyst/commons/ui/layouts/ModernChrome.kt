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

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TabIndicatorScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.vitorpamplona.amethyst.commons.ui.screen.LocalDisplaySettings
import com.vitorpamplona.amethyst.commons.ui.theme.isLight
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeSourceRetention
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurDefaults
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

/** Shared backdrop source owned by [DisappearingScaffold] (or the tab strip overlay), null when blur is off or unavailable. */
val LocalChromeHazeState = compositionLocalOf<HazeState?> { null }

/** Height of an overlaid desktop tab strip so screens pad initial content below it while still scrolling behind it. */
val LocalTopChromeStripHeight = compositionLocalOf { 0.dp }

val FloatingBarEdgePadding = 10.dp
val FloatingBarTopGap = 4.dp
val FloatingBarPillGap = 6.dp
val FloatingBottomBarGap = 8.dp
val FloatingTopPillShape = RoundedCornerShape(50)
val FloatingTabPillShape = RoundedCornerShape(20.dp)

private val FloatingBlurRadius = 20.dp
internal const val TINT_ALPHA_LIGHT = 0.76f
internal const val TINT_ALPHA_DARK = 0.78f
internal const val POPUP_TINT_ALPHA_LIGHT = 0.56f
internal const val POPUP_TINT_ALPHA_DARK = 0.56f
private const val FALLBACK_ALPHA_LIGHT = 0.90f
private const val FALLBACK_ALPHA_DARK = 0.88f
private const val NAV_BAR_3_BUTTON_MIN_DP = 36f
internal val LightRimBrush = Brush.verticalGradient(listOf(Color(0x11000000), Color(0x20000000)))
internal val DarkRimBrush = Brush.verticalGradient(listOf(Color(0x06FFFFFF), Color(0x11FFFFFF)))

/**
 * Styles navigation chrome (top bar, secondary tab pill, bottom bar) according to the Modern
 * settings. Independent combinations are all valid: docked+solid, docked+blur, floating+solid,
 * floating+blur. Falls back to a translucent tinted fill when live blur is disabled (performance
 * mode or Android API < 31).
 */
@Composable
fun Modifier.modernChromeSurface(
    shape: Shape = RectangleShape,
    isSecondaryPill: Boolean = false,
    showRim: Boolean = true,
    keepShape: Boolean = false,
    tintBaseColor: Color = Color.Unspecified,
    tintAlphaLight: Float = TINT_ALPHA_LIGHT,
    tintAlphaDark: Float = TINT_ALPHA_DARK,
): Modifier {
    val display = LocalDisplaySettings.current
    val floating = display.modernFloatingBars
    val translucent = display.modernTranslucentBlur
    val scheme = MaterialTheme.colorScheme

    if (!floating && !translucent) {
        return this.background(if (tintBaseColor != Color.Unspecified) tintBaseColor else scheme.background, if (keepShape) shape else RectangleShape)
    }

    val rounded = floating || keepShape
    val effectiveShape = if (rounded) shape else RectangleShape
    val isLight = scheme.isLight
    val baseColor =
        when {
            tintBaseColor != Color.Unspecified -> tintBaseColor
            floating -> scheme.surfaceContainerLow
            else -> scheme.background
        }
    val hazeState = LocalChromeHazeState.current
    val liveBlur = translucent && !display.performanceMode && hazeState != null && HazeBlurDefaults.isBlurEnabledByDefault()

    val surfaceMod =
        if (rounded && !translucent) {
            val elevation = if (isSecondaryPill) 1.5.dp else 2.5.dp
            this.shadow(elevation = elevation, shape = effectiveShape, clip = false).clip(effectiveShape)
        } else if (rounded) {
            // Skip shadow under translucent fills so an opaque drop shadow cannot darken the pill interior.
            this.clip(effectiveShape)
        } else {
            this.clip(RectangleShape)
        }

    val fillMod =
        if (liveBlur) {
            val tintColor = baseColor.copy(alpha = if (isLight) tintAlphaLight else tintAlphaDark)
            val fallbackTint = baseColor.copy(alpha = if (isLight) FALLBACK_ALPHA_LIGHT else FALLBACK_ALPHA_DARK)
            val style =
                remember(baseColor, tintColor, fallbackTint) {
                    HazeBlurStyle {
                        blurEnabled(true)
                        blurRadius(FloatingBlurRadius)
                        backgroundColor(baseColor)
                        colorEffects(listOf(HazeColorEffect.tint(tintColor)))
                        fallbackColorEffect(HazeColorEffect.tint(fallbackTint))
                    }
                }
            surfaceMod.hazeBlur(
                input = HazeInput.Sources(state = hazeState, retention = HazeSourceRetention.KeepLastFrame),
                style = style,
                performanceMode = HazePerformanceMode.Performance,
            )
        } else {
            val alpha =
                if (translucent) {
                    if (isLight) FALLBACK_ALPHA_LIGHT else FALLBACK_ALPHA_DARK
                } else {
                    1f
                }
            surfaceMod.background(baseColor.copy(alpha = alpha))
        }

    return if (rounded && showRim) {
        val rimBrush = if (isLight) LightRimBrush else DarkRimBrush
        fillMod.border(width = 0.5.dp, brush = rimBrush, shape = effectiveShape)
    } else {
        fillMod
    }
}

/** Circular frosted-glass surface tinted with [MaterialTheme.colorScheme.primary] for primary FABs. */
@Composable
fun Modifier.modernPrimaryFabSurface(): Modifier =
    if (LocalDisplaySettings.current.modernTranslucentBlur) {
        this.modernChromeSurface(
            shape = CircleShape,
            keepShape = true,
            tintBaseColor = MaterialTheme.colorScheme.primary,
        )
    } else {
        this
    }

/** Soft translucent capsule indicator for floating secondary/primary tab rows. */
@Composable
fun TabIndicatorScope.ModernTabPillIndicator(
    selectedTabIndex: Int,
    color: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
) {
    Box(
        modifier =
            Modifier
                .tabIndicatorOffset(selectedTabIndex, matchContentSize = false)
                .fillMaxHeight()
                .padding(horizontal = 4.dp, vertical = 5.dp)
                .background(color, FloatingTopPillShape),
    )
}

/**
 * Wraps a secondary tab bar (Home New Threads/Conversations, Discover, Notifications, Messages)
 * as its own floating pill with a transparent gap above it so scrolling content peeks between
 * pill 1 and pill 2.
 */
@Composable
fun FloatingTabBarPill(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val display = LocalDisplaySettings.current
    val outerModifier =
        if (display.modernFloatingBars) {
            modifier
                .fillMaxWidth()
                .padding(start = FloatingBarEdgePadding, end = FloatingBarEdgePadding, top = FloatingBarPillGap)
                .modernChromeSurface(shape = FloatingTabPillShape, isSecondaryPill = true)
        } else {
            modifier
                .fillMaxWidth()
                .modernChromeSurface(shape = RectangleShape, isSecondaryPill = true)
        }
    Box(modifier = outerModifier, content = content)
}

/** Subtle fade behind floating top chrome so scrolled text softens behind the status bar and gap. */
@Composable
fun TopChromeFadeScrim(modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val topInset = with(density) { WindowInsets.systemBars.getTop(this).toDp() }
    val stripHeight = LocalTopChromeStripHeight.current
    val bg = MaterialTheme.colorScheme.background
    val brush =
        remember(bg) {
            Brush.verticalGradient(listOf(bg.copy(alpha = 0.72f), bg.copy(alpha = 0f)))
        }
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(topInset + stripHeight + 24.dp)
                .background(brush),
    )
}

/** Scrim over tall (3-button) Android navigation bars so scrolled posts don't obscure system buttons. */
@Composable
fun BottomNavBarProtectionScrim(modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val navBottom = with(density) { WindowInsets.navigationBars.getBottom(this).toDp() }
    if (navBottom.value < NAV_BAR_3_BUTTON_MIN_DP) return
    val bg = MaterialTheme.colorScheme.background
    val brush =
        remember(bg) {
            Brush.verticalGradient(listOf(bg.copy(alpha = 0f), bg.copy(alpha = 0.75f)))
        }
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(navBottom + 12.dp)
                .background(brush),
    )
}
