/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.onboarding.ui

import androidx.compose.runtime.Composable

/**
 * Whether the system asks for reduced motion. The onboarding heroes then show their still key frame and pages
 * crossfade instead of sliding (ui.yaml#motion.hero_animation.reduce_motion).
 */
@Composable
expect fun rememberReduceMotion(): Boolean
