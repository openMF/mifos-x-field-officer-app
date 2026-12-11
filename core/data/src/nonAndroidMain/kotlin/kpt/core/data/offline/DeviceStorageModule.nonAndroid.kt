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
import org.koin.dsl.module

// iOS, desktop and web share this source set and none of them reports free space through a common API, so the
// value is "not known" and the low-storage warning stays hidden there; field phones are Android.
internal actual val deviceStorageModule: Module = module {
    single<DeviceStorage> { DeviceStorage { null } }
}
