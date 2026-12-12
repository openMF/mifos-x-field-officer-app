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

import org.koin.core.module.Module

/**
 * Binds [DeviceStorage] per platform: Android reads the data volume's free space; elsewhere the platform does not
 * report it and the low-storage warning never shows. Included by the fork's `ForkRepositoryModule`, so the template's
 * `platformModule` stays untouched.
 */
internal expect val deviceStorageModule: Module
