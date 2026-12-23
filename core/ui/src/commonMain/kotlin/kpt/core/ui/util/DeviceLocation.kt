/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.ui.util

import androidx.compose.runtime.Composable
import kpt.core.model.center.GeoPoint

/**
 * Where the phone last knew it was, without asking for a fix: null when location permission was not granted (it is
 * asked during onboarding), when the platform has no reading yet, or on a platform without one. Never prompts.
 */
@Composable
expect fun rememberLastKnownLocation(): GeoPoint?
