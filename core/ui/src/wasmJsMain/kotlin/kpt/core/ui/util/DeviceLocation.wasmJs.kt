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

/** No last-known reading on this platform yet; Home hides the distance. */
@Composable
actual fun rememberLastKnownLocation(): GeoPoint? = null
