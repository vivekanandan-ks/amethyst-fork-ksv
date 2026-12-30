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
package com.vitorpamplona.amethyst.commons.ui.screen.loggedIn.chats.utils

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vitorpamplona.amethyst.commons.icons.symbols.Icon
import com.vitorpamplona.amethyst.commons.icons.symbols.MaterialSymbols
import com.vitorpamplona.amethyst.commons.model.Note
import com.vitorpamplona.amethyst.commons.relayClient.user.observeUserName
import com.vitorpamplona.amethyst.commons.resources.Res
import com.vitorpamplona.amethyst.commons.resources.cancel
import com.vitorpamplona.amethyst.commons.resources.clear_quote
import com.vitorpamplona.amethyst.commons.resources.quick_action_quote_text
import com.vitorpamplona.amethyst.commons.resources.quote
import com.vitorpamplona.amethyst.commons.resources.reply_description
import com.vitorpamplona.amethyst.commons.ui.components.IconButton
import com.vitorpamplona.amethyst.commons.ui.components.RoundedDropdownMenu
import com.vitorpamplona.amethyst.commons.ui.components.RoundedMenuItemModifier
import com.vitorpamplona.amethyst.commons.ui.components.RoundedMenuSection
import com.vitorpamplona.amethyst.commons.ui.layouts.modernChromeSurface
import com.vitorpamplona.amethyst.commons.ui.navigation.navs.INav
import com.vitorpamplona.amethyst.commons.ui.note.QuoteTextSelectionDialog
import com.vitorpamplona.amethyst.commons.ui.screen.LocalDisplaySettings
import com.vitorpamplona.amethyst.commons.ui.screen.loggedIn.chats.feed.LocalChatComposerReplyBridge
import com.vitorpamplona.amethyst.commons.ui.screen.loggedIn.chats.feed.LocalChatDisplayNameResolver
import com.vitorpamplona.amethyst.commons.ui.stringRes
import com.vitorpamplona.amethyst.commons.ui.theme.Size20Modifier
import com.vitorpamplona.amethyst.commons.ui.theme.placeholderText
import com.vitorpamplona.amethyst.commons.viewmodels.AccountViewModel

private val ReplyStripShape = RoundedCornerShape(16.dp)

@Composable
fun DisplayReplyingToNote(
    replyingNote: Note?,
    accountViewModel: AccountViewModel,
    nav: INav,
    onCancel: () -> Unit,
) {
    val bridge = LocalChatComposerReplyBridge.current
    var quoteDialogOpen by remember { mutableStateOf(false) }

    LaunchedEffect(replyingNote?.idHex) {
        if (bridge != null && bridge.replyNoteId != replyingNote?.idHex) {
            bridge.clearQuote()
            bridge.replyNoteId = replyingNote?.idHex
        }
    }

    if (replyingNote == null) return

    val sourceText = remember(replyingNote) { replyingNote.event?.content.orEmpty() }
    val hasSourceText = sourceText.isNotBlank()
    if (quoteDialogOpen && bridge != null) {
        QuoteTextSelectionDialog(
            sourceText = sourceText,
            onQuote = { quotedMarkdown ->
                bridge.messageField?.let { field ->
                    bridge.applyQuote(field, replyingNote, quotedMarkdown)
                }
            },
            onDismiss = {
                quoteDialogOpen = false
                bridge.requestFocus()
            },
        )
    }

    val nameOverride = LocalChatDisplayNameResolver.current?.invoke(replyingNote)
    val author = replyingNote.author
    val observedName = if (nameOverride == null && author != null) observeUserName(author, accountViewModel).value else ""
    val authorName = nameOverride ?: observedName
    val activeQuote = bridge?.activeQuote?.takeIf { bridge.replyNoteId == replyingNote.idHex && it.isNotBlank() }

    ReplyPreviewStrip(
        authorName = authorName,
        previewText = activeQuote ?: sourceText,
        isQuote = activeQuote != null,
        hasSourceText = hasSourceText,
        onSelectQuote = if (bridge != null && hasSourceText) ({ quoteDialogOpen = true }) else null,
        onClearQuote =
            if (bridge != null && activeQuote != null) {
                {
                    bridge.clearQuote(stripFromField = true)
                    bridge.requestFocus()
                }
            } else {
                null
            },
        onLongPressJump = bridge?.let { b -> ({ b.jumpToReply?.invoke(replyingNote) }) },
        onCancel = {
            bridge?.clearQuote()
            onCancel()
        },
        modifier = Modifier.padding(horizontal = 10.dp).padding(top = 4.dp),
    )
}

/**
 * Compact 48.dp reply/quote strip attached above the chat composer (Telegram-style):
 * shows only the author label and either the quoted snippet OR a single-line message preview,
 * never both.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ReplyPreviewStrip(
    authorName: String,
    previewText: String,
    isQuote: Boolean,
    hasSourceText: Boolean,
    onSelectQuote: (() -> Unit)?,
    onClearQuote: (() -> Unit)?,
    onLongPressJump: (() -> Unit)?,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }
    val display = LocalDisplaySettings.current
    val modern = display.modernFloatingBars || display.modernTranslucentBlur
    val accent = MaterialTheme.colorScheme.primary
    val canOpenMenu = (hasSourceText && onSelectQuote != null) || (isQuote && onClearQuote != null)
    val collapsedPreview =
        remember(previewText) {
            previewText
                .take(300)
                .lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString(" ")
        }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(ReplyStripShape)
                .modernChromeSurface(
                    shape = ReplyStripShape,
                    isSecondaryPill = true,
                    keepShape = true,
                    tintBaseColor = if (modern) Color.Unspecified else MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .combinedClickable(
                        enabled = canOpenMenu || onLongPressJump != null,
                        onClick = { if (canOpenMenu) menuOpen = true },
                        onLongClick = {
                            if (onLongPressJump != null) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLongPressJump()
                            }
                        },
                    ).padding(start = 12.dp, end = 4.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            AnimatedContent(
                targetState = Triple(authorName, collapsedPreview, isQuote),
                transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                label = "reply-preview-strip",
            ) { (name, preview, quoting) ->
                val prefix = stringRes(if (quoting) Res.string.quote else Res.string.reply_description)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        symbol = if (quoting) MaterialSymbols.FormatQuote else MaterialSymbols.Reply,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = accent,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = if (name.isNotBlank()) "$prefix · $name" else prefix,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (preview.isNotEmpty()) {
                            Text(
                                text = preview,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (canOpenMenu) {
                RoundedDropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                ) {
                    RoundedMenuSection {
                        if (hasSourceText && onSelectQuote != null) {
                            DropdownMenuItem(
                                text = { Text(stringRes(Res.string.quick_action_quote_text)) },
                                onClick = {
                                    menuOpen = false
                                    onSelectQuote()
                                },
                                modifier = RoundedMenuItemModifier,
                            )
                        }
                        if (isQuote && onClearQuote != null) {
                            DropdownMenuItem(
                                text = { Text(stringRes(Res.string.clear_quote)) },
                                onClick = {
                                    menuOpen = false
                                    onClearQuote()
                                },
                                modifier = RoundedMenuItemModifier,
                            )
                        }
                    }
                }
            }
        }

        IconButton(
            onClick = onCancel,
            modifier = Modifier.padding(end = 6.dp).size(36.dp),
        ) {
            Icon(
                symbol = MaterialSymbols.Close,
                contentDescription = stringRes(Res.string.cancel),
                modifier = Size20Modifier,
                tint = MaterialTheme.colorScheme.placeholderText,
            )
        }
    }
}
