/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.offline

/**
 * Free space where the app keeps its data — the Sync & offline sheet warns when it is low (D6), because a full
 * phone is what makes a download fail.
 */
fun interface DeviceStorage {
    /** Free bytes on the app's data volume, or null where the platform does not report it. */
    fun freeBytes(): Long?
}

/** Below this the Sync & offline sheet shows the low-storage warning (D6: 200 MB). */
const val LOW_STORAGE_BYTES: Long = 200L * 1024 * 1024

/** Whether [freeBytes] is known and under [LOW_STORAGE_BYTES]. */
fun isLowStorage(freeBytes: Long?): Boolean = freeBytes != null && freeBytes < LOW_STORAGE_BYTES
