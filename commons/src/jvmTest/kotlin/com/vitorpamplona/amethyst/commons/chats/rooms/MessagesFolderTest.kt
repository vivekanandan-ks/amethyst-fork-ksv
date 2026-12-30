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

import com.vitorpamplona.amethyst.commons.model.chats.PinnedChatroomNote
import com.vitorpamplona.quartz.nip17Dm.base.ChatroomKey
import kotlinx.collections.immutable.persistentSetOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MessagesFolderTest {
    @Test
    fun localChatPinsAreIndependentPerFolder() {
        val state = LocalChatPinState()
        val key = "dm:alice"
        state.toggle(MessagesFolder.REQUESTS, key)
        assertTrue(state.isPinned(MessagesFolder.REQUESTS, key))
        assertFalse(state.isPinned(MessagesFolder.PERSONAL, key))
        assertFalse(state.isPinned(MessagesFolder.GROUPS, key))

        state.toggle(MessagesFolder.GROUPS, "marmot:g1")
        assertTrue(state.isPinned(MessagesFolder.GROUPS, "marmot:g1"))
        state.toggle(MessagesFolder.REQUESTS, key)
        assertFalse(state.isPinned(MessagesFolder.REQUESTS, key))
        assertTrue(state.isPinned(MessagesFolder.GROUPS, "marmot:g1"))

        state.restore(setOf("dm:bob"), setOf("nip28:c1"), setOf("dm:charlie"))
        assertEquals(setOf("dm:bob"), state.personal.value)
        assertEquals(setOf("nip28:c1"), state.groups.value)
        assertEquals(setOf("dm:charlie"), state.requests.value)
    }

    @Test
    fun pinnedDmClassificationSeparatesOneOnOneFromGroupDms() {
        val oneOnOne = PinnedChatroomNote(ChatroomKey(persistentSetOf("alice")))
        val groupDm = PinnedChatroomNote(ChatroomKey(persistentSetOf("alice", "bob")))
        assertTrue(isPersonalChatRow(oneOnOne, "me"))
        assertFalse(isPersonalChatRow(groupDm, "me"))
        assertEquals("dm:alice", folderPinKey(oneOnOne, "me"))
        assertEquals("dm:alice,bob", folderPinKey(groupDm, "me"))
    }
}
