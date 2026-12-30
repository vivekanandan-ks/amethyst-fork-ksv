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
package com.vitorpamplona.amethyst.commons.model.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.vitorpamplona.amethyst.commons.chats.rooms.LocalChatPinState
import com.vitorpamplona.quartz.nip01Core.core.HexKey
import com.vitorpamplona.quartz.utils.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

/** Per-account DataStore persistence for [LocalChatPinState]. */
class LocalChatPinStore(
    private val store: DataStore<Preferences>,
    private val scope: CoroutineScope,
    private val pubKeyHex: HexKey,
    private val states: LocalChatPinState,
) {
    private val personalKey = stringSetPreferencesKey("$KEY_PREFIX$pubKeyHex.personal")
    private val groupsKey = stringSetPreferencesKey("$KEY_PREFIX$pubKeyHex.groups")
    private val requestsKey = stringSetPreferencesKey("$KEY_PREFIX$pubKeyHex.requests")

    init {
        scope.launch {
            restoreFromDisk()
            combine(states.personal, states.groups, states.requests) { p, g, r -> Triple(p, g, r) }
                .drop(1)
                .collect { (personal, groups, requests) -> persist(personal, groups, requests) }
        }
    }

    private suspend fun restoreFromDisk() {
        try {
            val prefs = store.data.first()
            states.restore(
                prefs[personalKey].orEmpty(),
                prefs[groupsKey].orEmpty(),
                prefs[requestsKey].orEmpty(),
            )
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e("LocalChatPins") { "Error reading local chat pins: ${e.message}" }
        }
    }

    private suspend fun persist(
        personal: Set<String>,
        groups: Set<String>,
        requests: Set<String>,
    ) {
        try {
            store.edit { prefs ->
                prefs[personalKey] = personal
                prefs[groupsKey] = groups
                prefs[requestsKey] = requests
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e("LocalChatPins") { "Error writing local chat pins: ${e.message}" }
        }
    }

    companion object {
        private const val KEY_PREFIX = "messages.localPins."
    }
}
