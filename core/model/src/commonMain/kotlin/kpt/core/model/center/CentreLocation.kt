/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.center

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A point on the earth, in degrees.
 *
 * @property latitude degrees north
 * @property longitude degrees east
 */
data class GeoPoint(val latitude: Double, val longitude: Double) {

    /** The great-circle distance to [other], in kilometres (haversine). */
    fun distanceKmTo(other: GeoPoint): Double {
        val dLat = (other.latitude - latitude).toRadians()
        val dLng = (other.longitude - longitude).toRadians()
        val a = sin(dLat / 2).pow(2) +
            cos(latitude.toRadians()) * cos(other.latitude.toRadians()) * sin(dLng / 2).pow(2)
        return 2 * EARTH_RADIUS_KM * asin(sqrt(a))
    }

    /** A maps link with directions from wherever the phone is to this point. */
    fun directionsUrl(): String = "https://www.google.com/maps/dir/?api=1&destination=$latitude,$longitude"

    private companion object {
        const val EARTH_RADIUS_KM = 6371.0
    }
}

private fun Double.toRadians() = this * kotlin.math.PI / 180.0

/**
 * One row of the `centre_pinpoint_location` datatable (apptable `m_center`, multi-row) — a centre's saved meeting
 * place: `place_id`, `place_address`, `latitude`, `longitude`, the client pinpoint table's columns.
 *
 * @property centreId the centre (`center_id`, the link column Fineract adds for `m_center`)
 * @property latitude degrees north; null when unset
 * @property longitude degrees east; null when unset
 * @property placeAddress a human address for the place
 */
@Serializable
data class CentreLocation(
    @SerialName("center_id") val centreId: Int? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerialName("place_address") val placeAddress: String? = null,
) {
    /** The point, when both coordinates are set. */
    val point: GeoPoint? get() = if (latitude != null && longitude != null) GeoPoint(latitude, longitude) else null
}
