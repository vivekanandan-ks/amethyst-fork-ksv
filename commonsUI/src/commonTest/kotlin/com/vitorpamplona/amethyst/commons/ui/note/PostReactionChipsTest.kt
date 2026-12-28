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
package com.vitorpamplona.amethyst.commons.ui.note

import com.vitorpamplona.amethyst.commons.model.AddressableNote
import com.vitorpamplona.amethyst.commons.model.Note
import com.vitorpamplona.amethyst.commons.model.User
import com.vitorpamplona.amethyst.commons.model.UserContext
import com.vitorpamplona.quartz.nip01Core.core.Event
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PostReactionChipsTest {
    private val context = UserContext { addr -> AddressableNote(addr) }

    private fun reactionNote(
        id: String,
        author: User,
        emoji: String,
        createdAt: Long,
    ): Note {
        val note = Note(id)
        note.loadEvent(
            event = Event(id = id, pubKey = author.pubkeyHex, createdAt = createdAt, kind = 7, tags = emptyArray(), content = emoji, sig = ""),
            author = author,
            replyTo = emptyList(),
        )
        return note
    }

    @Test
    fun deduplicatesAuthorKeepingNewestAndSortsByCount() {
        val target = Note("target")
        val me = User("00", context)
        val alice = User("01", context)
        val bob = User("02", context)

        target.addReaction(reactionNote("r1", alice, "+", createdAt = 10))
        target.addReaction(reactionNote("r2", alice, "+", createdAt = 25))
        target.addReaction(reactionNote("r3", bob, "+", createdAt = 15))
        target.addReaction(reactionNote("r4", me, "🔥", createdAt = 20))

        val chips = buildPostReactionChips(target, me)
        assertEquals(listOf("+", "🔥"), chips.map { it.type })
        assertEquals(listOf("r2", "r3"), chips[0].reactors.map { it.idHex })
        assertEquals(false, chips[0].includesMe)
        assertTrue(chips[1].includesMe)
    }

    @Test
    fun keepsOwnReactionWhenMoreThanTwelveEmojiTypesExist() {
        val target = Note("target")
        val me = User("00", context)
        val alice = User("01", context)
        val bob = User("02", context)

        val others = listOf("a", "b", "c", "d", "e", "f", "g", "h", "i", "j", "k", "l", "m")
        others.forEachIndexed { idx, emoji ->
            target.addReaction(reactionNote("a$idx", alice, emoji, createdAt = 100L + idx))
            target.addReaction(reactionNote("b$idx", bob, emoji, createdAt = 100L + idx))
        }
        target.addReaction(reactionNote("mine", me, "z", createdAt = 50L))

        val chips = buildPostReactionChips(target, me)
        assertTrue(chips.any { it.type == "z" && it.includesMe })
        assertEquals(13, chips.size)
    }
}
