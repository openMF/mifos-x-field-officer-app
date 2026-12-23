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

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CentreLocationTest {

    @Test
    fun distanceIsTheGreatCircleInKilometres() {
        // Delhi (India Gate) to Agra (Taj Mahal): about 178 km as the crow flies.
        val km = GeoPoint(28.6129, 77.2295).distanceKmTo(GeoPoint(27.1751, 78.0421))
        assertEquals(178.0, km, 2.0)
        assertEquals(0.0, GeoPoint(12.0, 77.0).distanceKmTo(GeoPoint(12.0, 77.0)), 1e-9)
    }

    @Test
    fun aRowWithoutBothCoordinatesHasNoPoint() {
        assertNull(CentreLocation(latitude = 12.9).point)
        assertEquals(GeoPoint(12.9, 77.6), CentreLocation(latitude = 12.9, longitude = 77.6).point)
    }

    @Test
    fun directionsGoToThePoint() {
        assertEquals(
            "https://www.google.com/maps/dir/?api=1&destination=12.9,77.6",
            GeoPoint(12.9, 77.6).directionsUrl(),
        )
    }

    @Test
    fun decodesTheRowsFineractReturns() {
        // The registered table's read (GET datatables/centre_pinpoint_location/{centerId}): the link column is
        // center_id, and Fineract adds id / created_at / updated_at.
        val json = """[{"id":1,"center_id":5,"place_id":null,"place_address":"Rampur market",
            "latitude":27.57,"longitude":80.68,"created_at":"2026-12-09 18:00:00","updated_at":null}]"""
        val rows = Json { ignoreUnknownKeys = true }.decodeFromString(ListSerializer(CentreLocation.serializer()), json)
        assertEquals(5, rows.single().centreId)
        assertEquals("Rampur market", rows.single().placeAddress)
        assertEquals(GeoPoint(27.57, 80.68), rows.single().point)
    }
}
