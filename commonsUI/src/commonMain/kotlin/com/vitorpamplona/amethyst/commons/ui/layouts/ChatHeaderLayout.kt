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

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vitorpamplona.amethyst.commons.chats.rooms.MessagesFolder
import com.vitorpamplona.amethyst.commons.icons.symbols.Icon
import com.vitorpamplona.amethyst.commons.icons.symbols.MaterialSymbols
import com.vitorpamplona.amethyst.commons.resources.Res
import com.vitorpamplona.amethyst.commons.resources.pinned_to_top
import com.vitorpamplona.amethyst.commons.ui.components.NewItemsBubble
import com.vitorpamplona.amethyst.commons.ui.stringRes
import com.vitorpamplona.amethyst.commons.ui.theme.ChatRowAvatarModifier
import com.vitorpamplona.amethyst.commons.ui.theme.Size15Modifier
import com.vitorpamplona.amethyst.commons.ui.theme.grayText
import com.vitorpamplona.amethyst.commons.ui.theme.placeholderText

@Immutable
data class ChatRowFolderMeta(
    val folder: MessagesFolder,
    val pinKey: String,
    val isPinned: Boolean,
    val unreadCount: Int,
    val rowShowsOwnPin: Boolean = false,
)

val LocalChatRowFolderMeta = compositionLocalOf<ChatRowFolderMeta?> { null }

private val ChatRowPadding = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
private val ChatRowAvatarGap = Modifier.width(12.dp)
private val ChatRowLineGap = Modifier.padding(top = 3.dp)
private val ChatRowDotGap = Modifier.width(8.dp)

/**
 * Title weight of a Messages-list row. Read rows sit at Medium so the list is calm; only a row with
 * something new goes Bold, which makes bold *mean* unread instead of being on every line.
 */
fun chatRowTitleWeight(hasNewMessages: Boolean): FontWeight = if (hasNewMessages) FontWeight.Bold else FontWeight.Medium

/**
 * Telegram-style circular/pill unread counter badge shared between chat rows and Messages tabs.
 * Shows exact count up to 99, then "99+".
 */
@Composable
fun UnreadCounterBadge(
    count: Int,
    modifier: Modifier = Modifier,
    active: Boolean = true,
    size: Dp = 20.dp,
    horizontalPadding: Dp = 6.dp,
) {
    if (count <= 0) return
    val scheme = MaterialTheme.colorScheme
    val bg = if (active) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.24f)
    val fg = if (active) scheme.onPrimary else scheme.onSurfaceVariant
    val label = if (count > 99) "99+" else count.toString()
    Box(
        modifier =
            modifier
                .height(size)
                .defaultMinSize(minWidth = size)
                .clip(CircleShape)
                .background(bg)
                .padding(horizontal = horizontalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 11.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * One Messages-list row: picture, then a title line over a preview line.
 *
 * The row owns its unread emphasis so every room kind agrees on it: [hasNewMessages] turns the title
 * Bold (titles inherit it from [LocalTextStyle] — don't hardcode a weight in [firstRow]), lifts the
 * preview from gray to full-contrast (preview text inherits [LocalContentColor] — don't hardcode a
 * color in [secondRow]), and draws the unread dot or counter pill at the end of the preview line.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatHeaderLayout(
    channelPicture: @Composable () -> Unit,
    firstRow: @Composable RowScope.() -> Unit,
    secondRow: @Composable RowScope.() -> Unit,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    hasNewMessages: Boolean = false,
    unreadCount: Int = 0,
) {
    val meta = LocalChatRowFolderMeta.current
    val effectiveUnreadCount = if (unreadCount > 0) unreadCount else meta?.unreadCount ?: 0
    val showUnread = hasNewMessages || effectiveUnreadCount > 0
    Row(
        modifier =
            Modifier
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .then(ChatRowPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(ChatRowAvatarModifier) { channelPicture() }

        Spacer(modifier = ChatRowAvatarGap)

        Column(
            modifier = Modifier.fillMaxWidth(),
        ) {
            CompositionLocalProvider(
                LocalTextStyle provides LocalTextStyle.current.copy(fontWeight = chatRowTitleWeight(showUnread)),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    firstRow()
                }
            }

            CompositionLocalProvider(
                LocalContentColor provides if (showUnread) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.grayText,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = ChatRowLineGap,
                ) {
                    secondRow()

                    if (meta?.isPinned == true && !meta.rowShowsOwnPin) {
                        Spacer(modifier = ChatRowDotGap)
                        Icon(
                            symbol = MaterialSymbols.PushPin,
                            contentDescription = stringRes(Res.string.pinned_to_top),
                            modifier = Size15Modifier,
                            tint = MaterialTheme.colorScheme.placeholderText,
                        )
                    }

                    if (effectiveUnreadCount > 0) {
                        Spacer(modifier = ChatRowDotGap)
                        UnreadCounterBadge(count = effectiveUnreadCount)
                    } else if (hasNewMessages) {
                        Spacer(modifier = ChatRowDotGap)
                        NewItemsBubble()
                    }
                }
            }
        }
    }
}
