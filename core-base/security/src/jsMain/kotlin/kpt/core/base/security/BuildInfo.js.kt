/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.security

/** Kotlin/JS — the expression stays literal in the bundle so webpack can replace it. */
internal actual fun webpackNodeEnv(): String? =
    js("(function () { try { return process.env.NODE_ENV; } catch (e) { return null; } })()") as String?
