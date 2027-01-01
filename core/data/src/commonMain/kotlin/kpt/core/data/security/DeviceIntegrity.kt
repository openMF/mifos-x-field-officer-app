/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.security

/**
 * What the platform's tamper detection found, read once per screen: the integrity facts a feature may show the
 * user. Nothing here changes while the app runs (a root or a debugger is there from launch), so a snapshot is
 * enough and no stream is needed.
 *
 * @property compromised the device is rooted / jailbroken: software outside the app can read what it stores
 * @property debuggerAttached a debugger is attached to the process: what the user enters may be visible to it
 */
data class DeviceIntegritySnapshot(
    val compromised: Boolean,
    val debuggerAttached: Boolean,
) {
    /** Whether there is anything worth telling the user. */
    val hasConcern: Boolean get() = compromised || debuggerAttached

    /** Construction helpers. */
    companion object {
        /** Nothing detected — the default for previews and tests. */
        val Clean: DeviceIntegritySnapshot = DeviceIntegritySnapshot(compromised = false, debuggerAttached = false)
    }
}

/**
 * The feature-facing port over the template-managed `core-base/security` tamper detection. Features ask for a
 * [snapshot] and render it; they never reach the detector itself.
 */
fun interface DeviceIntegrity {
    /** The integrity facts right now. */
    fun snapshot(): DeviceIntegritySnapshot
}
