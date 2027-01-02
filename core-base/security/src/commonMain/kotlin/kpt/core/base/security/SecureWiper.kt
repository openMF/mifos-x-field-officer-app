/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.security

import co.touchlab.kermit.Logger
import kpt.core.base.common.security.WipeTarget

/**
 * Destroys local sensitive data: the encryption key, the secure settings and the database files.
 *
 * It runs every [WipeTarget] registered in Koin. Each data-owning module registers its own, so this
 * class knows WHAT to wipe without depending on those modules. Every target runs even if an earlier
 * one fails, and [wipeSecureStorage] throws [WipeIncompleteException] if any failed: the caller tells
 * the user their data was erased, so a partial wipe must never look like a complete one.
 *
 * Until KMPPT-102 the Android actual of this class only logged, and [FailedAttemptTracker] still
 * reported `DATA_WIPED`.
 *
 * After a wipe the app must restart: open stores and database connections still hold handles to
 * what was deleted.
 *
 * @param targets everything to destroy; in production `getAll<WipeTarget>()`.
 */
class SecureWiper(private val targets: List<WipeTarget>) {

    /** Destroys every target. Throws [WipeIncompleteException] if any target failed. */
    fun wipeSecureStorage() {
        Logger.w(tag = "SecureWiper") { "Wiping ${targets.size} target(s)" }
        val failed = targets.mapNotNull { target ->
            runCatching { target.wipe() }.exceptionOrNull()?.let { target.name to it }
        }
        if (failed.isNotEmpty()) throw WipeIncompleteException(failed.map { it.first }, failed.first().second)
        if (targets.isEmpty()) throw WipeIncompleteException(emptyList(), null)
    }

    /** Overwrites [data] with zeros. */
    fun scrubMemory(data: ByteArray) = data.fill(0)
}

/**
 * A wipe did not destroy everything it was asked to. [failedTargets] names what may still hold data;
 * empty means nothing was registered to wipe, which is itself a failure.
 */
class WipeIncompleteException(
    /** Names of the targets whose wipe failed; empty when no target was registered. */
    val failedTargets: List<String>,
    cause: Throwable?,
) : IllegalStateException(
    if (failedTargets.isEmpty()) {
        "No wipe targets are registered; nothing was erased"
    } else {
        "Wipe incomplete; may still hold data: ${failedTargets.joinToString()}"
    },
    cause,
)
