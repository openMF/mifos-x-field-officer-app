/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.datastore.offline

import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// datastore-scope: per-device — "last sent" describes this phone's outbox, which sign-out empties anyway.

/**
 * When this phone last had nothing left to send (D6 "Last sent 10:42"). The outbox does not keep sent rows in
 * its live feed, so the time is recorded here by the app-wide tracker the moment the outbox empties after a send.
 */
interface LastSentStore {
    /** The last time the outbox emptied after a send, epoch millis; null until the first send. */
    val lastSentAtMs: StateFlow<Long?>

    /** Records [atMs] as the last time everything was sent. */
    fun record(atMs: Long)
}

internal const val LAST_SENT_KEY = "fork.sync.last_sent_at_ms"

/** [LastSentStore] on multiplatform-settings, like [SettingsOfflineSyncSettingsStore]. */
class SettingsLastSentStore(private val plainSettings: Settings) : LastSentStore {
    private val state = MutableStateFlow(plainSettings.getLongOrNull(LAST_SENT_KEY))

    override val lastSentAtMs: StateFlow<Long?> = state.asStateFlow()

    override fun record(atMs: Long) {
        plainSettings.putLong(LAST_SENT_KEY, atMs)
        state.value = atMs
    }
}
