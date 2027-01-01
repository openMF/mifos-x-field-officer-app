/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.common.security

/**
 * One piece of local data that a security wipe must destroy — a key, a store, a database file.
 *
 * Each module that owns sensitive data registers its own target in Koin
 * (`single<WipeTarget>(named("wipe.<what>")) { … }`), and `core-base/security`'s `SecureWiper`
 * runs every registered target. Security therefore needs no dependency on the modules that hold the
 * data, and a module that adds a store cannot forget to make it wipeable without leaving its data
 * behind on a wipe.
 *
 * Lives in `core-base/common` because every data-owning module already depends on it.
 *
 * @property name what this target destroys, for the wipe report. Never includes user data.
 */
fun interface WipeTarget {
    /**
     * Destroys this target's data. Throws if it could not — a target that cannot confirm the data is
     * gone must not report success, since the caller tells the user their data was erased.
     */
    fun wipe()

    /** A short label for the wipe report. */
    val name: String get() = this::class.simpleName ?: "wipe target"
}

/** A [WipeTarget] with an explicit [name]. */
fun WipeTarget(name: String, wipe: () -> Unit): WipeTarget = object : WipeTarget {
    override val name: String = name
    override fun wipe() = wipe()
}
