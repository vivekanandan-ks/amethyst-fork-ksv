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
package com.vitorpamplona.amethyst.commons.nip30CustomEmojis.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.vitorpamplona.amethyst.commons.icons.symbols.Icon
import com.vitorpamplona.amethyst.commons.icons.symbols.MaterialSymbols
import com.vitorpamplona.amethyst.commons.model.Note
import com.vitorpamplona.amethyst.commons.model.PendingActions.Key.InList
import com.vitorpamplona.amethyst.commons.model.PendingActions.ListKind
import com.vitorpamplona.amethyst.commons.model.cache.LocalCache
import com.vitorpamplona.amethyst.commons.model.cache.filterIntoSet
import com.vitorpamplona.amethyst.commons.model.navigation.Route
import com.vitorpamplona.amethyst.commons.notices.EmojiListNotice
import com.vitorpamplona.amethyst.commons.relayClient.event.observeNoteEvent
import com.vitorpamplona.amethyst.commons.resources.Res
import com.vitorpamplona.amethyst.commons.resources.add_to_emoji_list
import com.vitorpamplona.amethyst.commons.resources.copied_to_clipboard
import com.vitorpamplona.amethyst.commons.resources.emoji_added_in_packs
import com.vitorpamplona.amethyst.commons.resources.emoji_copy_shortcode
import com.vitorpamplona.amethyst.commons.resources.emoji_from_pack
import com.vitorpamplona.amethyst.commons.resources.emoji_pack_add
import com.vitorpamplona.amethyst.commons.resources.emoji_pack_added
import com.vitorpamplona.amethyst.commons.resources.emoji_pack_name_label
import com.vitorpamplona.amethyst.commons.resources.kind_emoji_packs
import com.vitorpamplona.amethyst.commons.resources.my_emoji_list_by_author
import com.vitorpamplona.amethyst.commons.resources.new_emoji_pack
import com.vitorpamplona.amethyst.commons.resources.remove_from_emoji_list
import com.vitorpamplona.amethyst.commons.search.EmojiSearch
import com.vitorpamplona.amethyst.commons.ui.components.ShortNotice
import com.vitorpamplona.amethyst.commons.ui.components.rememberModalSheetState
import com.vitorpamplona.amethyst.commons.ui.components.rememberShortNotice
import com.vitorpamplona.amethyst.commons.ui.components.util.setText
import com.vitorpamplona.amethyst.commons.ui.layouts.InWindowGlassBottomSheet
import com.vitorpamplona.amethyst.commons.ui.layouts.InWindowGlassDialog
import com.vitorpamplona.amethyst.commons.ui.loadStringRes
import com.vitorpamplona.amethyst.commons.ui.navigation.navs.INav
import com.vitorpamplona.amethyst.commons.ui.note.observeShown
import com.vitorpamplona.amethyst.commons.ui.note.types.EmojiPackHeader
import com.vitorpamplona.amethyst.commons.ui.note.types.EmojiTile
import com.vitorpamplona.amethyst.commons.ui.note.types.EmojiTileSize
import com.vitorpamplona.amethyst.commons.ui.note.types.lists.listTitle
import com.vitorpamplona.amethyst.commons.ui.note.types.lists.loadPrivateItems
import com.vitorpamplona.amethyst.commons.ui.note.types.rememberEmojiTileModifier
import com.vitorpamplona.amethyst.commons.ui.note.types.rememberPackEmojis
import com.vitorpamplona.amethyst.commons.ui.stringRes
import com.vitorpamplona.amethyst.commons.viewmodels.AccountViewModel
import com.vitorpamplona.quartz.nip30CustomEmoji.EmojiUrlTag
import com.vitorpamplona.quartz.nip30CustomEmoji.pack.EmojiPackEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The shortcode fragments the reader is searching for, so a pack card drawn inside search results
 * can lead with, and ring, the emojis that matched. Empty everywhere else.
 *
 * Not static: the terms change with every search, and only the pack cards read them, so only they
 * should recompose, not every result the provider wraps.
 */
val LocalEmojiSearchTerms = compositionLocalOf { EmojiSearch.Terms.EMPTY }

@Immutable
data class CustomEmojiTarget(
    val url: String,
    val code: String? = null,
)

/** App-wide click handler for inline custom emojis (posts, bios, descriptions). */
val LocalCustomEmojiClick = compositionLocalOf<((CustomEmojiTarget) -> Unit)?> { null }

private suspend fun findEmojiPackMatch(
    url: String,
    accountViewModel: AccountViewModel,
): Pair<Note?, String?> =
    withContext(Dispatchers.Default) {
        val myPacks = accountViewModel.account.emoji.myPacks.value
        for (group in myPacks) {
            val match = group.emojis.firstOrNull { it.link == url }
            if (match != null) {
                val note = LocalCache.getAddressableNoteIfExists(group.address)
                if (note?.event is EmojiPackEvent) return@withContext note to match.code
            }
        }
        val preferredIds = accountViewModel.account.emoji.selectedPackIds.value
        val candidates =
            LocalCache.addressables.filterIntoSet(EmojiPackEvent.KIND) { _, note ->
                val event = note.event
                event is EmojiPackEvent && event.publicEmojis().any { it.url == url }
            }
        val best =
            candidates
                .sortedWith(
                    compareByDescending<Note> { it.idHex in preferredIds }
                        .thenByDescending { it.createdAt() ?: 0L },
                ).firstOrNull()
        val code = (best?.event as? EmojiPackEvent)?.publicEmojis()?.firstOrNull { it.url == url }?.code
        best to code
    }

/**
 * Looks up the kind 30030 pack containing [target] in the user's packs or [LocalCache], and opens
 * a single [EmojiPreviewDialog] with pack info (if found), copy, and owned-pack toggles.
 */
@Composable
fun CustomEmojiPackLookupHost(
    target: CustomEmojiTarget,
    accountViewModel: AccountViewModel,
    nav: INav?,
    onDismiss: () -> Unit,
) {
    val result by produceState<Pair<Note?, String?>?>(null, target.url) {
        value = findEmojiPackMatch(target.url, accountViewModel)
    }
    val resolved = result ?: return
    val packNote = resolved.first
    val code =
        resolved.second ?: target.code ?: target.url
            .substringAfterLast('/')
            .substringBefore('.')
            .ifBlank { "emoji" }
    EmojiPreviewDialog(
        emoji = EmojiUrlTag(code, target.url),
        packNote = packNote,
        accountViewModel = accountViewModel,
        nav = nav,
        onDismiss = onDismiss,
    )
}

/**
 * Whether [packNote] is in the account's emoji list (kind 10030). False while that list has not
 * arrived: adding is still safe then, because `Account.addEmojiPack` fetches the list before it
 * would build a new one, and refuses when no relay answers.
 */
@Composable
fun EmojiPackInMyList(
    packNote: Note,
    accountViewModel: AccountViewModel,
    content: @Composable (inList: Boolean) -> Unit,
) {
    val selected by accountViewModel.account.emoji.selectedPackIds
        .collectAsStateWithLifecycle()
    content(observeShown(InList(ListKind.EMOJI_PACK, packNote.idHex), packNote.idHex in selected, accountViewModel))
}

/** Adds or removes [packNote] from the account's emoji list. */
fun toggleEmojiPack(
    packNote: Note,
    inList: Boolean,
    accountViewModel: AccountViewModel,
) {
    if (inList) accountViewModel.removeEmojiPack(packNote) else accountViewModel.addEmojiPack(packNote)
}

/** A round ＋ that turns into a ✓ once the pack is in the reader's emoji list. Sized for a grid card. */
@Composable
fun EmojiPackInListToggle(
    packNote: Note,
    accountViewModel: AccountViewModel,
) {
    EmojiPackInMyList(packNote, accountViewModel) { inList ->
        val container = if (inList) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer
        val content = if (inList) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
        Box(
            modifier =
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(container)
                    .clickable { toggleEmojiPack(packNote, inList, accountViewModel) },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                symbol = if (inList) MaterialSymbols.Check else MaterialSymbols.Add,
                contentDescription = stringRes(if (inList) Res.string.remove_from_emoji_list else Res.string.add_to_emoji_list),
                modifier = Modifier.size(18.dp),
                tint = content,
            )
        }
    }
}

/**
 * One emoji, large: its `:shortcode:` (what a reader types to use it), the pack it belongs to and
 * who made it, with Copy and Add pack. Opened by tapping an emoji in a pack card or in search.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmojiPreviewDialog(
    emoji: EmojiUrlTag,
    packNote: Note?,
    accountViewModel: AccountViewModel,
    nav: INav?,
    onDismiss: () -> Unit,
) {
    val shortcode = remember(emoji.code) { ":${emoji.code}:" }
    val clipboard = LocalClipboard.current
    val notice: ShortNotice = rememberShortNotice()
    val scope = rememberCoroutineScope()
    val canAddToOwnPack = remember(emoji.code) { accountViewModel.isWriteable() && EmojiUrlTag.isValidShortcode(emoji.code) }
    val ownedPacks by accountViewModel.account.ownedEmojiPacks.latestEmojiPacks
        .collectAsStateWithLifecycle()
    val addedCount = remember(ownedPacks, emoji.url) { ownedPacks.count { pack -> pack.publicEmojis().any { it.url == emoji.url } } }
    var showPackPicker by remember(emoji.url) { mutableStateOf(false) }

    InWindowGlassDialog(
        onDismiss = onDismiss,
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.widthIn(max = 360.dp),
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(160.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = emoji.url,
                    contentDescription = shortcode,
                    modifier = Modifier.size(128.dp),
                    contentScale = ContentScale.Fit,
                )
            }

            Text(
                text = shortcode,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            packNote?.let { PackOrigin(it, accountViewModel, nav, onDismiss) }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            clipboard.setText(shortcode)
                            notice.show(loadStringRes(Res.string.copied_to_clipboard))
                        }
                    },
                ) {
                    Icon(MaterialSymbols.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(stringRes(Res.string.emoji_copy_shortcode), modifier = Modifier.padding(start = 8.dp))
                }

                if (packNote != null && packNote.event is EmojiPackEvent) {
                    EmojiPackInMyList(packNote, accountViewModel) { inList ->
                        Button(onClick = { toggleEmojiPack(packNote, inList, accountViewModel) }) {
                            Icon(
                                symbol = if (inList) MaterialSymbols.Check else MaterialSymbols.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringRes(if (inList) Res.string.emoji_pack_added else Res.string.emoji_pack_add),
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                }

                if (canAddToOwnPack) {
                    val ownPackLabel =
                        if (ownedPacks.isNotEmpty() && addedCount > 0) {
                            stringRes(Res.string.emoji_added_in_packs, addedCount, ownedPacks.size)
                        } else {
                            stringRes(Res.string.add_to_emoji_list)
                        }
                    val ownPackIcon = if (addedCount > 0) MaterialSymbols.Check else MaterialSymbols.Add
                    if (packNote != null) {
                        OutlinedButton(onClick = { showPackPicker = !showPackPicker }) {
                            Icon(ownPackIcon, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(ownPackLabel, modifier = Modifier.padding(start = 8.dp))
                        }
                    } else {
                        Button(onClick = { showPackPicker = !showPackPicker }) {
                            Icon(ownPackIcon, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(ownPackLabel, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }

            if (showPackPicker && canAddToOwnPack) {
                AddEmojiToOwnedPackSection(
                    emoji = emoji,
                    ownedPacks = ownedPacks,
                    accountViewModel = accountViewModel,
                    nav = nav,
                    onDismiss = onDismiss,
                    onAdded = {
                        scope.launch { notice.show(loadStringRes(Res.string.emoji_pack_added)) }
                        showPackPicker = false
                    },
                )
            }
        }
    }
}

@Composable
private fun AddEmojiToOwnedPackSection(
    emoji: EmojiUrlTag,
    ownedPacks: List<EmojiPackEvent>,
    accountViewModel: AccountViewModel,
    nav: INav?,
    onDismiss: () -> Unit,
    onAdded: () -> Unit,
) {
    var newPackName by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val account = accountViewModel.account

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        if (ownedPacks.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 160.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ownedPacks.forEach { pack ->
                    val title = listTitle(pack.titleOrName(), pack.dTag(), Res.string.kind_emoji_packs)
                    val matchedEmoji = remember(pack, emoji.url) { pack.publicEmojis().firstOrNull { it.url == emoji.url } }
                    val alreadyHas = matchedEmoji != null
                    val togglePack: () -> Unit = {
                        if (!busy) {
                            busy = true
                            scope.launch {
                                if (alreadyHas) {
                                    val code = matchedEmoji.code
                                    withContext(Dispatchers.IO) {
                                        account.removeEmojiFromOwnedPack(pack.dTag(), code, isPrivate = false)
                                    }
                                } else {
                                    val selected =
                                        withContext(Dispatchers.IO) {
                                            account.addEmojiToOwnedPack(pack.dTag(), emoji, isPrivate = false)
                                        }
                                    if (!selected) {
                                        accountViewModel.notices.notify(EmojiListNotice.NotLoaded)
                                    }
                                }
                                busy = false
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .combinedClickable(
                                    enabled = !busy,
                                    onClick = togglePack,
                                    onLongClick =
                                        nav?.let { targetNav ->
                                            {
                                                onDismiss()
                                                targetNav.nav(Route.EmojiPackView(pack.dTag()))
                                            }
                                        },
                                ).padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Checkbox(
                            checked = alreadyHas,
                            onCheckedChange = { togglePack() },
                            enabled = !busy,
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = newPackName,
            onValueChange = { newPackName = it },
            label = { Text(stringRes(Res.string.emoji_pack_name_label)) },
            singleLine = true,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
        )
        TextButton(
            enabled = newPackName.isNotBlank() && !busy,
            modifier = Modifier.align(Alignment.End),
            onClick = {
                val title = newPackName.trim()
                busy = true
                scope.launch {
                    val selected =
                        withContext(Dispatchers.IO) {
                            account.createOwnedEmojiPackWithEmoji(title, emoji)
                        }
                    busy = false
                    newPackName = ""
                    if (selected) {
                        onAdded()
                    } else {
                        accountViewModel.notices.notify(EmojiListNotice.NotLoaded)
                    }
                }
            },
        ) {
            Icon(MaterialSymbols.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(stringRes(Res.string.new_emoji_pack), modifier = Modifier.padding(start = 6.dp))
        }
    }
}

/** "From <pack> · by <author>", which opens the pack when [nav] is given. */
@Composable
private fun PackOrigin(
    packNote: Note,
    accountViewModel: AccountViewModel,
    nav: INav?,
    onDismiss: () -> Unit,
) {
    val pack by observeNoteEvent<EmojiPackEvent>(packNote, accountViewModel)
    val event = pack ?: return
    val title = listTitle(event.titleOrName(), event.dTag(), Res.string.kind_emoji_packs)
    val cover = remember(event) { event.image()?.takeIf { it.isNotBlank() } }
    val author = remember(packNote) { packNote.author?.toBestDisplayName() }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .then(
                    if (nav != null) {
                        Modifier.clickable {
                            onDismiss()
                            nav.nav(Route.Note(packNote.idHex))
                        }
                    } else {
                        Modifier
                    },
                ).padding(8.dp),
    ) {
        if (cover != null) {
            AsyncImage(
                model = cover,
                contentDescription = null,
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop,
            )
        } else {
            Box(
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(MaterialSymbols.EmojiEmotions, contentDescription = null, modifier = Modifier.size(20.dp))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringRes(Res.string.emoji_from_pack, title),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!author.isNullOrBlank()) {
                Text(
                    text = stringRes(Res.string.my_emoji_list_by_author, author),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (nav != null) {
            Icon(MaterialSymbols.AutoMirrored.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

/**
 * The whole pack in a bottom sheet, opened by long-pressing a pack card, so browsing does not
 * navigate. A lazy grid, not the feed card's FlowRow: a pack can hold a thousand emojis, and only
 * the rows on screen should be composed and fetched.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmojiPackSheet(
    packNote: Note,
    accountViewModel: AccountViewModel,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalSheetState(skipPartiallyExpanded = true)

    InWindowGlassBottomSheet(
        onDismiss = onDismiss,
        sheetState = sheetState,
    ) {
        val noteEvent by observeNoteEvent<EmojiPackEvent>(packNote, accountViewModel)
        noteEvent?.let { EmojiPackSheetGrid(it, packNote, accountViewModel) }
    }
}

@Composable
private fun EmojiPackSheetGrid(
    noteEvent: EmojiPackEvent,
    packNote: Note,
    accountViewModel: AccountViewModel,
) {
    val privateEmojis by loadPrivateItems(noteEvent, accountViewModel) { noteEvent.privateEmojis(it) }
    val allEmojis = rememberPackEmojis(noteEvent, privateEmojis)
    val tileModifier = rememberEmojiTileModifier()
    var preview by remember { mutableStateOf<EmojiUrlTag?>(null) }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(EmojiTileSize),
        modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Box(modifier = Modifier.padding(bottom = 4.dp)) {
                EmojiPackHeader(noteEvent, packNote, true, allEmojis, privateEmojis, accountViewModel)
            }
        }
        items(allEmojis) { emoji ->
            Box(contentAlignment = Alignment.Center) {
                EmojiTile(emoji, tileModifier) { preview = it }
            }
        }
    }

    preview?.let { emoji ->
        EmojiPreviewDialog(emoji, packNote, accountViewModel, nav = null) { preview = null }
    }
}
