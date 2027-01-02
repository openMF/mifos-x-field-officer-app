/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.applock

import kpt.core.model.applock.BiometricMethod

/**
 * The platform's biometric method, for the unlock label and icon (ui.yaml#unlock_button.label_by_platform). The
 * app shell injects this into `AppLockController`. Android reports [BiometricMethod.FINGERPRINT] (the system
 * BiometricPrompt covers fingerprint and face under one label); iOS Face ID; macOS Touch ID; Windows Hello; web a
 * passkey. A fork may override it.
 */
expect fun platformBiometricMethod(): BiometricMethod
