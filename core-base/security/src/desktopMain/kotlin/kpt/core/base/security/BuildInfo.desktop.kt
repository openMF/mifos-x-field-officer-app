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
 * Desktop — `-Dapp.release=true|false` when given; otherwise a jpackage-launched app (every packaged
 * DMG, MSI, DEB or distributable sets `jpackage.app-path`) is release, and `./gradlew run` is not.
 *
 * It used to default to debug when the property was absent, and no packaging task set it, so every
 * shipped desktop build logged and showed debug screens as a debug build.
 */
internal actual fun platformIsReleaseBuild(): Boolean =
    System.getProperty("app.release")?.toBoolean() ?: (System.getProperty("jpackage.app-path") != null)
