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
package com.vitorpamplona.amethyst.commons.ui.screen.loggedIn.profile.header

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.vitorpamplona.amethyst.commons.icons.symbols.Icon
import com.vitorpamplona.amethyst.commons.icons.symbols.MaterialSymbols
import com.vitorpamplona.amethyst.commons.model.User
import com.vitorpamplona.amethyst.commons.resources.Res
import com.vitorpamplona.amethyst.commons.resources.more_options
import com.vitorpamplona.amethyst.commons.resources.search_button
import com.vitorpamplona.amethyst.commons.search.SearchSeed
import com.vitorpamplona.amethyst.commons.ui.layouts.modernChromeSurface
import com.vitorpamplona.amethyst.commons.ui.navigation.navs.INav
import com.vitorpamplona.amethyst.commons.ui.navigation.topbars.ShorterTopAppBar
import com.vitorpamplona.amethyst.commons.ui.navigation.topbars.searchRouteFor
import com.vitorpamplona.amethyst.commons.ui.note.ArrowBackIcon
import com.vitorpamplona.amethyst.commons.ui.screen.LocalDisplaySettings
import com.vitorpamplona.amethyst.commons.ui.stringRes
import com.vitorpamplona.amethyst.commons.ui.theme.ZeroPadding
import com.vitorpamplona.amethyst.commons.ui.theme.placeholderText
import com.vitorpamplona.amethyst.commons.viewmodels.AccountViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileTopBar(
    baseUser: User,
    accountViewModel: AccountViewModel,
    nav: INav,
) {
    val translucent = LocalDisplaySettings.current.modernTranslucentBlur
    val iconTint = if (translucent) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.placeholderText

    ShorterTopAppBar(
        title = {},
        colors =
            TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                scrolledContainerColor = Color.Transparent,
            ),
        navigationIcon = {
            if (nav.canPop()) {
                ProfileTopBarCircleButton(
                    modifier = Modifier.padding(start = 10.dp),
                    translucent = translucent,
                    onClick = nav::popBack,
                ) {
                    ArrowBackIcon(tint = iconTint)
                }
            }
        },
        actions = {
            var popupExpanded by remember { mutableStateOf(false) }

            // Search this person's posts. Styled as the other floating buttons here rather than a
            // plain icon: this bar sits over the profile banner, where a bare icon can land on an
            // image and disappear.
            ProfileTopBarCircleButton(
                modifier = Modifier.padding(end = 10.dp),
                translucent = translucent,
                onClick = { nav.nav(searchRouteFor(SearchSeed.byAuthor(baseUser.pubkeyHex))) },
            ) {
                Icon(
                    tint = iconTint,
                    symbol = MaterialSymbols.Search,
                    contentDescription = stringRes(Res.string.search_button),
                )
            }

            ProfileTopBarCircleButton(
                modifier = Modifier.padding(end = 10.dp),
                translucent = translucent,
                onClick = { popupExpanded = true },
            ) {
                Icon(
                    tint = iconTint,
                    symbol = MaterialSymbols.MoreVert,
                    contentDescription = stringRes(Res.string.more_options),
                )

                UserProfileDropDownMenu(
                    baseUser,
                    popupExpanded,
                    { popupExpanded = false },
                    accountViewModel,
                )
            }
        },
    )
}

@Composable
private fun ProfileTopBarCircleButton(
    modifier: Modifier,
    translucent: Boolean,
    onClick: () -> Unit,
    content: @Composable RowScope.() -> Unit,
) {
    val surfaceModifier =
        if (translucent) {
            Modifier.modernChromeSurface(shape = CircleShape, keepShape = true)
        } else {
            Modifier
        }
    val colors =
        ButtonDefaults.buttonColors(
            containerColor = if (translucent) Color.Transparent else MaterialTheme.colorScheme.background,
        )
    Button(
        modifier = modifier.size(30.dp).then(surfaceModifier),
        onClick = onClick,
        shape = CircleShape,
        colors = colors,
        contentPadding = ZeroPadding,
        content = content,
    )
}
