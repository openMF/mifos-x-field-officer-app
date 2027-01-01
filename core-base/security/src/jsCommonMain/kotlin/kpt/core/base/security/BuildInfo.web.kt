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

/**
 * Web — webpack's `process.env.NODE_ENV`, which webpack replaces with the literal build mode
 * (`"production"` or `"development"`) when it bundles the app. Only `"development"` is debug; any
 * other value, or none (a page run outside webpack), is release.
 */
internal actual fun platformIsReleaseBuild(): Boolean = webpackNodeEnv() != "development"

/** `process.env.NODE_ENV` as webpack inlined it, or null when the code was not bundled by webpack. */
internal expect fun webpackNodeEnv(): String?
