/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.devtools

/**
 * One backend the main access point can be pointed at (the runtime-network-config showcase).
 *
 * @property id the access point / config id
 * @property baseUrl the URL requests resolve against
 * @property active whether main-bound clients follow this one now
 */
data class ServerOption(val id: String, val baseUrl: String, val active: Boolean)

/**
 * The feature-facing port over `core-base/network`'s `NetworkConfigRepository`: list the servers the main
 * access point can switch between, make one of them main, or clear the override. Settings → Developer tools
 * is its home. Features never touch the network layer directly (the feature-layer boundary forbids
 * `core-base/network`), so this port lives in `core/data`, which may.
 */
interface ServerSwitcher {
    /** The configs the main slot can switch between (same kind as the declared main), the active one marked. */
    fun servers(): List<ServerOption>

    /** Point the main access point at the config [id]; a later [servers] reflects it. */
    fun select(id: String)

    /** Clear every runtime network override — back to the app-profile declared main. */
    fun reset()

    /** Whether a non-declared main is in effect (the declared main is the first server listed). */
    val changed: Boolean
}
