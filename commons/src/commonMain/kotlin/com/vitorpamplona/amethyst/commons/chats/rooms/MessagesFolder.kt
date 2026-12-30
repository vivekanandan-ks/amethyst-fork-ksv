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
package com.vitorpamplona.amethyst.commons.chats.rooms

import com.vitorpamplona.amethyst.commons.model.Account
import com.vitorpamplona.amethyst.commons.model.Note
import com.vitorpamplona.amethyst.commons.model.chats.ConcordServerRoomNote
import com.vitorpamplona.amethyst.commons.model.chats.PinnedChatroomNote
import com.vitorpamplona.amethyst.commons.model.chats.RelayGroupServerRoomNote
import com.vitorpamplona.amethyst.commons.model.concord.ConcordChannel
import com.vitorpamplona.amethyst.commons.model.cordnGroups.CordnGroupChatroom
import com.vitorpamplona.amethyst.commons.model.geohashChat.GeohashChatChannel
import com.vitorpamplona.amethyst.commons.model.marmotGroups.MarmotGroupChatroom
import com.vitorpamplona.amethyst.commons.model.nip29RelayGroups.RelayGroupChannel
import com.vitorpamplona.amethyst.commons.model.publicChatChannelIdOf
import com.vitorpamplona.quartz.experimental.bitchat.geohash.GeohashChatEvent
import com.vitorpamplona.quartz.experimental.ephemChat.chat.EphemeralChatEvent
import com.vitorpamplona.quartz.nip01Core.core.HexKey
import com.vitorpamplona.quartz.nip17Dm.base.ChatroomKey
import com.vitorpamplona.quartz.nip17Dm.base.ChatroomKeyable
import com.vitorpamplona.quartz.nip28PublicChat.admin.ChannelCreateEvent
import com.vitorpamplona.quartz.nip28PublicChat.admin.ChannelMetadataEvent
import com.vitorpamplona.quartz.nip28PublicChat.message.ChannelMessageEvent
import com.vitorpamplona.quartz.nip37Drafts.DraftWrapEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Folder tabs in the Messages screen. */
enum class MessagesFolder {
    PERSONAL,
    GROUPS,
    REQUESTS,
    ARCHIVED,
}

/**
 * Per-account, device-local pins for each Messages folder so pinning inside Requests never
 * promotes a request into Known, and non-DM/non-Marmot groups can pin independently.
 */
class LocalChatPinState {
    private val _personal = MutableStateFlow<Set<String>>(emptySet())
    val personal: StateFlow<Set<String>> = _personal.asStateFlow()

    private val _groups = MutableStateFlow<Set<String>>(emptySet())
    val groups: StateFlow<Set<String>> = _groups.asStateFlow()

    private val _requests = MutableStateFlow<Set<String>>(emptySet())
    val requests: StateFlow<Set<String>> = _requests.asStateFlow()

    fun flowFor(folder: MessagesFolder): StateFlow<Set<String>> =
        when (folder) {
            MessagesFolder.PERSONAL -> personal
            MessagesFolder.GROUPS -> groups
            MessagesFolder.REQUESTS -> requests
            MessagesFolder.ARCHIVED -> _groups
        }

    fun isPinned(
        folder: MessagesFolder,
        key: String,
    ): Boolean = key in flowFor(folder).value

    fun toggle(
        folder: MessagesFolder,
        key: String,
    ) {
        val target =
            when (folder) {
                MessagesFolder.PERSONAL -> _personal
                MessagesFolder.GROUPS -> _groups
                MessagesFolder.REQUESTS -> _requests
                MessagesFolder.ARCHIVED -> return
            }
        target.update { current -> if (key in current) current - key else current + key }
    }

    fun restore(
        personal: Set<String>,
        groups: Set<String>,
        requests: Set<String>,
    ) {
        _personal.value = personal
        _groups.value = groups
        _requests.value = requests
    }
}

/** True for 1-on-1 DMs (including self-notes and empty pinned 1:1 rows); multi-party DMs belong in Groups. */
fun isPersonalChatRow(
    note: Note,
    myPubKey: HexKey,
    account: Account? = null,
): Boolean {
    if (note is PinnedChatroomNote) return note.room.users.size <= 1
    if (note is RelayGroupServerRoomNote || note is ConcordServerRoomNote) return false
    if (note.inGatherers?.any {
            it is MarmotGroupChatroom ||
                it is RelayGroupChannel ||
                it is ConcordChannel ||
                it is CordnGroupChatroom ||
                it is GeohashChatChannel
        } == true
    ) {
        return false
    }
    return when (val event = note.event) {
        is ChannelMessageEvent, is ChannelMetadataEvent, is ChannelCreateEvent,
        is EphemeralChatEvent, is GeohashChatEvent,
        -> {
            false
        }

        is ChatroomKeyable -> {
            event.chatroomKey(myPubKey).users.size <= 1
        }

        is DraftWrapEvent -> {
            val rumor = account?.draftsDecryptionCache?.preCachedDraft(event) as? ChatroomKeyable
            if (rumor != null) {
                rumor.chatroomKey(myPubKey).users.size <= 1
            } else {
                draftChatroomKeyOf(note, account)?.users?.size?.let { it <= 1 } ?: false
            }
        }

        else -> {
            false
        }
    }
}

/** Stable string key for pinning a chatroom row inside its folder tab. */
fun folderPinKey(
    note: Note,
    myPubKey: HexKey,
    account: Account? = null,
): String {
    if (note is PinnedChatroomNote) return "dm:${note.room.users.sorted().joinToString(",")}"
    if (note is RelayGroupServerRoomNote) return "nip29srv:${note.relay.url}"
    if (note is ConcordServerRoomNote) return "concordsrv:${note.communityId}"

    note.inGatherers?.forEach { gatherer ->
        when (gatherer) {
            is CordnGroupChatroom -> return "cordn:${gatherer.gid}"
            is MarmotGroupChatroom -> return "marmot:${gatherer.nostrGroupId}"
            is RelayGroupChannel -> return "nip29:${gatherer.groupId.relayUrl.url}|${gatherer.groupId.id}"
            is ConcordChannel -> return "concord:${gatherer.channelId.communityId}|${gatherer.channelId.channelId}"
            is GeohashChatChannel -> return "geo:${gatherer.geohash}"
            else -> Unit
        }
    }

    return when (val event = note.event) {
        is ChannelMessageEvent, is ChannelMetadataEvent, is ChannelCreateEvent -> {
            publicChatChannelIdOf(event)?.let { "nip28:$it" } ?: "note:${note.idHex}"
        }

        is EphemeralChatEvent -> {
            event.roomId()?.let { "eph:${it.relayUrl.url}|${it.id}" } ?: "note:${note.idHex}"
        }

        is GeohashChatEvent -> {
            event.geohash()?.let { "geo:$it" } ?: "note:${note.idHex}"
        }

        is ChatroomKeyable -> {
            "dm:${event.chatroomKey(myPubKey).users.sorted().joinToString(",")}"
        }

        is DraftWrapEvent -> {
            val rumor = account?.draftsDecryptionCache?.preCachedDraft(event) as? ChatroomKeyable
            val key = rumor?.chatroomKey(myPubKey) ?: draftChatroomKeyOf(note, account)
            if (key != null) "dm:${key.users.sorted().joinToString(",")}" else "note:${note.idHex}"
        }

        else -> {
            "note:${note.idHex}"
        }
    }
}

private fun draftChatroomKeyOf(
    note: Note,
    account: Account?,
): ChatroomKey? {
    val gatherers = note.inGatherers ?: return null
    val rooms = account?.chatroomList?.rooms ?: return null
    var found: ChatroomKey? = null
    rooms.forEach { key, room ->
        if (found == null && room in gatherers) found = key
    }
    return found
}

fun isRowPinnedInFolder(
    note: Note,
    folder: MessagesFolder,
    myPubKey: HexKey,
    account: Account,
    localPins: Set<String> = account.localChatPins.flowFor(folder).value,
    syncedDmPins: Set<ChatroomKey> = account.settings.syncedSettings.chats.pinnedChatrooms.value,
    marmotPins: Set<HexKey> = account.marmotChatSettings.state.value.pinned,
): Boolean {
    if (folderPinKey(note, myPubKey, account) in localPins) return true
    return when (folder) {
        MessagesFolder.REQUESTS, MessagesFolder.ARCHIVED -> {
            false
        }

        MessagesFolder.PERSONAL, MessagesFolder.GROUPS -> {
            val dmKey =
                when {
                    note is PinnedChatroomNote -> {
                        note.room
                    }

                    note.event is ChatroomKeyable -> {
                        (note.event as ChatroomKeyable).chatroomKey(myPubKey)
                    }

                    note.event is DraftWrapEvent -> {
                        val rumor = account.draftsDecryptionCache.preCachedDraft(note.event as DraftWrapEvent) as? ChatroomKeyable
                        rumor?.chatroomKey(myPubKey) ?: draftChatroomKeyOf(note, account)
                    }

                    else -> {
                        null
                    }
                }
            if (dmKey != null && dmKey in syncedDmPins) return true
            if (folder == MessagesFolder.GROUPS && marmotPins.isNotEmpty()) {
                note.inGatherers?.any { it is MarmotGroupChatroom && it.nostrGroupId in marmotPins } == true
            } else {
                false
            }
        }
    }
}
