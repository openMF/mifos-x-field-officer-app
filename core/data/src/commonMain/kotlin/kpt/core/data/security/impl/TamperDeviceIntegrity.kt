/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.security.impl

import kpt.core.base.data.annotation.RepositoryBinding
import kpt.core.base.security.TamperDetector
import kpt.core.data.security.DeviceIntegrity
import kpt.core.data.security.DeviceIntegritySnapshot

/**
 * [DeviceIntegrity] over the `core-base/security` [TamperDetector]: root / jailbreak indicators and an attached
 * debugger, per platform `actual`. Tamper-detection showcase (KMPPT-127): Settings → Privacy renders the snapshot
 * as a notice, so a detection is told to the user instead of only being logged.
 */
@RepositoryBinding(binds = DeviceIntegrity::class)
class TamperDeviceIntegrity(
    private val detector: TamperDetector,
) : DeviceIntegrity {
    override fun snapshot(): DeviceIntegritySnapshot = DeviceIntegritySnapshot(
        compromised = detector.isDeviceCompromised(),
        debuggerAttached = detector.isDebuggerAttached(),
    )
}
