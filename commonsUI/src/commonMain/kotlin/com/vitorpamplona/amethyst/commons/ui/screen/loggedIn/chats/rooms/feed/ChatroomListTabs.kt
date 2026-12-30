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
package com.vitorpamplona.amethyst.commons.ui.screen.loggedIn.chats.rooms.feed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vitorpamplona.amethyst.commons.chats.rooms.MessagesFolder
import com.vitorpamplona.amethyst.commons.chats.rooms.isPersonalChatRow
import com.vitorpamplona.amethyst.commons.chats.rooms.rowHasUnread
import com.vitorpamplona.amethyst.commons.feeds.FeedContentState
import com.vitorpamplona.amethyst.commons.feeds.FeedState
import com.vitorpamplona.amethyst.commons.feeds.LoadedFeedState
import com.vitorpamplona.amethyst.commons.icons.symbols.Icon
import com.vitorpamplona.amethyst.commons.icons.symbols.MaterialSymbols
import com.vitorpamplona.amethyst.commons.model.Account
import com.vitorpamplona.amethyst.commons.model.Note
import com.vitorpamplona.amethyst.commons.resources.Res
import com.vitorpamplona.amethyst.commons.resources.archived_chats_tab
import com.vitorpamplona.amethyst.commons.resources.mark_all_as_read
import com.vitorpamplona.amethyst.commons.resources.mark_all_known_as_read
import com.vitorpamplona.amethyst.commons.resources.mark_all_new_as_read
import com.vitorpamplona.amethyst.commons.resources.mark_as_read_dialog_title
import com.vitorpamplona.amethyst.commons.resources.messages_tab_all_groups
import com.vitorpamplona.amethyst.commons.resources.messages_tab_all_groups_hint
import com.vitorpamplona.amethyst.commons.resources.messages_tab_archived_hint
import com.vitorpamplona.amethyst.commons.resources.messages_tab_personal
import com.vitorpamplona.amethyst.commons.resources.messages_tab_personal_hint
import com.vitorpamplona.amethyst.commons.resources.messages_tab_requests
import com.vitorpamplona.amethyst.commons.resources.messages_tab_requests_hint
import com.vitorpamplona.amethyst.commons.resources.more_options
import com.vitorpamplona.amethyst.commons.ui.components.HoverTooltip
import com.vitorpamplona.amethyst.commons.ui.components.IconButton
import com.vitorpamplona.amethyst.commons.ui.components.M3ActionDialog
import com.vitorpamplona.amethyst.commons.ui.components.M3ActionRow
import com.vitorpamplona.amethyst.commons.ui.components.M3ActionSection
import com.vitorpamplona.amethyst.commons.ui.components.keyboardTabs
import com.vitorpamplona.amethyst.commons.ui.feeds.ScrollStateKeys
import com.vitorpamplona.amethyst.commons.ui.feeds.WatchLifecycleAndUpdateModel
import com.vitorpamplona.amethyst.commons.ui.layouts.FloatingTabBarPill
import com.vitorpamplona.amethyst.commons.ui.layouts.FloatingTopPillShape
import com.vitorpamplona.amethyst.commons.ui.layouts.ModernTabPillIndicator
import com.vitorpamplona.amethyst.commons.ui.layouts.UnreadCounterBadge
import com.vitorpamplona.amethyst.commons.ui.navigation.navs.INav
import com.vitorpamplona.amethyst.commons.ui.navigation.navs.zonedDrawerSwipeIfModal
import com.vitorpamplona.amethyst.commons.ui.screen.LocalDisplaySettings
import com.vitorpamplona.amethyst.commons.ui.stringRes
import com.vitorpamplona.amethyst.commons.ui.theme.Size40dp
import com.vitorpamplona.amethyst.commons.ui.theme.TabRowHeight
import com.vitorpamplona.amethyst.commons.ui.theme.placeholderText
import com.vitorpamplona.amethyst.commons.viewmodels.AccountViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource

@Immutable
class MessagesTabItem(
    val resource: StringResource,
    val hintResource: StringResource,
    val scrollStateKey: String,
    val feedContentState: FeedContentState,
    val folder: MessagesFolder,
    val rowFilter: ((Note) -> Boolean)? = null,
    val unreadChats: Int = 0,
)

@Composable
private fun rememberUnreadChatCount(
    feedContentState: FeedContentState,
    rowFilter: ((Note) -> Boolean)?,
    account: Account,
): Int {
    val feedState by feedContentState.feedContent.collectAsStateWithLifecycle()
    val loaded = feedState as? FeedState.Loaded
    val emptyFlow = remember { MutableStateFlow(LoadedFeedState(persistentListOf<Note>(), showHidden = false)) }
    val loadedItems by (loaded?.feed ?: emptyFlow).collectAsStateWithLifecycle()
    val rows =
        remember(loadedItems, rowFilter) {
            val all = loadedItems.list
            if (rowFilter != null) all.filter(rowFilter) else all
        }
    val unread by produceState(initialValue = 0, rows, account) {
        val signals = rows.mapNotNull { rowHasUnread(it, account) }
        if (signals.isEmpty()) {
            value = 0
            return@produceState
        }
        value = signals.count { it.initial }
        combine(signals.map { it.flow }) { states -> states.count { it } }
            .distinctUntilChanged()
            .collect { value = it }
    }
    return unread
}

/**
 * Personal (1:1 DMs), All Groups, Requests and, while any Marmot chat is archived, Archived.
 */
@Composable
fun rememberMessagesTabs(
    knownFeedContentState: FeedContentState,
    newFeedContentState: FeedContentState,
    accountViewModel: AccountViewModel,
): ImmutableList<MessagesTabItem> {
    val settings by accountViewModel.marmotChatSettingsFlow().collectAsStateWithLifecycle()
    val hasArchived = settings.archived.isNotEmpty()
    val archivedFeed = accountViewModel.feedStates.dmArchived
    if (hasArchived) WatchLifecycleAndUpdateModel(archivedFeed)

    val account = accountViewModel.account
    val myPubKey = accountViewModel.userProfile().pubkeyHex
    val personalFilter = remember(myPubKey, account) { { note: Note -> isPersonalChatRow(note, myPubKey, account) } }
    val groupsFilter = remember(myPubKey, account) { { note: Note -> !isPersonalChatRow(note, myPubKey, account) } }

    val personalUnread = rememberUnreadChatCount(knownFeedContentState, personalFilter, account)
    val groupsUnread = rememberUnreadChatCount(knownFeedContentState, groupsFilter, account)
    val requestsUnread = rememberUnreadChatCount(newFeedContentState, null, account)
    val archivedUnread = if (hasArchived) rememberUnreadChatCount(archivedFeed, null, account) else 0

    return remember(
        knownFeedContentState,
        newFeedContentState,
        hasArchived,
        personalFilter,
        groupsFilter,
        personalUnread,
        groupsUnread,
        requestsUnread,
        archivedUnread,
    ) {
        val base =
            persistentListOf(
                MessagesTabItem(Res.string.messages_tab_personal, Res.string.messages_tab_personal_hint, "messages/personal", knownFeedContentState, MessagesFolder.PERSONAL, personalFilter, personalUnread),
                MessagesTabItem(Res.string.messages_tab_all_groups, Res.string.messages_tab_all_groups_hint, "messages/groups", knownFeedContentState, MessagesFolder.GROUPS, groupsFilter, groupsUnread),
                MessagesTabItem(Res.string.messages_tab_requests, Res.string.messages_tab_requests_hint, ScrollStateKeys.MESSAGES_NEW, newFeedContentState, MessagesFolder.REQUESTS, null, requestsUnread),
            )
        if (hasArchived) {
            base.adding(MessagesTabItem(Res.string.archived_chats_tab, Res.string.messages_tab_archived_hint, ScrollStateKeys.MESSAGES_ARCHIVED, archivedFeed, MessagesFolder.ARCHIVED, null, archivedUnread))
        } else {
            base
        }
    }
}

@Composable
fun MessagesTabHeader(
    pagerState: PagerState,
    tabs: ImmutableList<MessagesTabItem>,
    onMarkKnownAsRead: () -> Unit,
    onMarkNewAsRead: () -> Unit,
) {
    var moreActionsExpanded by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    // The Archived tab goes away when the last chat is unarchived, maybe while it is the one shown.
    val lastTab = tabs.size - 1
    LaunchedEffect(lastTab) {
        if (pagerState.currentPage > lastTab) pagerState.scrollToPage(lastTab)
    }

    val display = LocalDisplaySettings.current
    val transparentTabs = display.modernFloatingBars || display.modernTranslucentBlur
    FloatingTabBarPill {
        Box(Modifier.fillMaxWidth()) {
            val selectedTab = pagerState.currentPage.coerceAtMost(lastTab)
            val tabItems: @Composable () -> Unit = {
                tabs.forEachIndexed { index, tab ->
                    val selected = selectedTab == index
                    HoverTooltip(
                        text = stringRes(tab.hintResource),
                        enableOnCompact = true,
                        below = true,
                    ) {
                        Tab(
                            modifier = if (display.modernFloatingBars) Modifier.clip(FloatingTopPillShape) else Modifier,
                            selected = selected,
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Text(text = stringRes(tab.resource), maxLines = 1, softWrap = false)
                                    UnreadCounterBadge(
                                        count = tab.unreadChats,
                                        active = selected,
                                        size = 18.dp,
                                        horizontalPadding = 5.dp,
                                    )
                                }
                            },
                            selectedContentColor = MaterialTheme.colorScheme.primary,
                            unselectedContentColor = MaterialTheme.colorScheme.placeholderText,
                            onClick = { coroutineScope.launch { pagerState.animateScrollToPage(index) } },
                        )
                    }
                }
            }
            if (tabs.size > 3) {
                PrimaryScrollableTabRow(
                    containerColor = if (transparentTabs) Color.Transparent else MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                    selectedTabIndex = selectedTab,
                    edgePadding = 8.dp,
                    modifier = TabRowHeight.padding(end = Size40dp),
                    indicator = {
                        if (display.modernAnimatedTabs && display.modernFloatingBars) {
                            ModernTabPillIndicator(selectedTab)
                        } else {
                            TabRowDefaults.PrimaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(selectedTab, matchContentSize = true),
                            )
                        }
                    },
                    divider = if (display.modernFloatingBars) ({}) else (@Composable { HorizontalDivider() }),
                    tabs = tabItems,
                )
            } else {
                PrimaryTabRow(
                    containerColor = if (transparentTabs) Color.Transparent else MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                    selectedTabIndex = selectedTab,
                    // A third tab reaches the menu button at the end: keep its label clear of it.
                    modifier = TabRowHeight.padding(end = Size40dp),
                    indicator = {
                        if (display.modernAnimatedTabs && display.modernFloatingBars) {
                            ModernTabPillIndicator(selectedTab)
                        } else {
                            TabRowDefaults.PrimaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(selectedTab, matchContentSize = true),
                            )
                        }
                    },
                    divider = if (display.modernFloatingBars) ({}) else (@Composable { HorizontalDivider() }),
                    tabs = tabItems,
                )
            }

            IconButton(
                modifier =
                    Modifier
                        .size(Size40dp)
                        .align(Alignment.CenterEnd),
                onClick = { moreActionsExpanded = true },
            ) {
                Icon(
                    symbol = MaterialSymbols.MoreVert,
                    contentDescription = stringRes(id = Res.string.more_options),
                    tint = MaterialTheme.colorScheme.placeholderText,
                )
            }

            if (moreActionsExpanded) {
                MessagesMarkAsReadDialog(
                    onDismiss = { moreActionsExpanded = false },
                    onMarkKnownAsRead = onMarkKnownAsRead,
                    onMarkNewAsRead = onMarkNewAsRead,
                )
            }
        }
    }
}

@Composable
fun MessagesPager(
    pagerState: PagerState,
    tabs: List<MessagesTabItem>,
    accountViewModel: AccountViewModel,
    nav: INav,
    modifier: Modifier = Modifier,
) {
    HorizontalPager(
        state = pagerState,
        userScrollEnabled = true,
        modifier = modifier.zonedDrawerSwipeIfModal(pagerState, nav).keyboardTabs(pagerState),
    ) { page ->
        val tab = tabs.getOrNull(page) ?: return@HorizontalPager
        ChatroomListFeedView(
            feedContentState = tab.feedContentState,
            scrollStateKey = tab.scrollStateKey,
            accountViewModel = accountViewModel,
            nav = nav,
            folder = tab.folder,
            rowFilter = tab.rowFilter,
        )
    }
}

@Composable
fun MessagesMarkAsReadDialog(
    onDismiss: () -> Unit,
    onMarkKnownAsRead: () -> Unit,
    onMarkNewAsRead: () -> Unit,
) {
    M3ActionDialog(
        title = stringRes(Res.string.mark_as_read_dialog_title),
        onDismiss = onDismiss,
    ) {
        M3ActionSection {
            M3ActionRow(
                icon = MaterialSymbols.Groups,
                text = stringRes(Res.string.mark_all_known_as_read),
            ) {
                onMarkKnownAsRead()
                onDismiss()
            }
            M3ActionRow(
                icon = MaterialSymbols.MoveToInbox,
                text = stringRes(Res.string.mark_all_new_as_read),
            ) {
                onMarkNewAsRead()
                onDismiss()
            }
            M3ActionRow(
                icon = MaterialSymbols.DoneAll,
                text = stringRes(Res.string.mark_all_as_read),
            ) {
                onMarkKnownAsRead()
                onMarkNewAsRead()
                onDismiss()
            }
        }
    }
}
