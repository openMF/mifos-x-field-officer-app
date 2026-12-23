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

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kpt.core.model.center.GeoPoint

/** The freshest last-known fix across the enabled providers, read once per context. */
@Composable
actual fun rememberLastKnownLocation(): GeoPoint? {
    val context = LocalContext.current
    var point by remember { mutableStateOf<GeoPoint?>(null) }
    LaunchedEffect(context) { point = context.lastKnownLocation() }
    return point
}

/** The freshest last-known fix across the enabled providers; no request, so no battery cost and no prompt. */
@Suppress("MissingPermission") // checked just above each read
private fun Context.lastKnownLocation(): GeoPoint? {
    val granted = listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        .any { ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED }
    val manager = getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    if (!granted || manager == null) return null
    return runCatching {
        manager.getProviders(true)
            .mapNotNull { manager.getLastKnownLocation(it) }
            .maxByOrNull { it.time }
            ?.let { GeoPoint(it.latitude, it.longitude) }
    }.getOrNull()
}
