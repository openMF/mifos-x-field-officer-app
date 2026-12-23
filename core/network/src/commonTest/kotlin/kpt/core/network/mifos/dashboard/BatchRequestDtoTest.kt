/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.network.mifos.dashboard

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kpt.core.network.mifos.dashboard.dto.BatchRequestDto
import kotlin.test.Test
import kotlin.test.assertEquals

class BatchRequestDtoTest {

    @Test
    fun theMethodIsAlwaysSent() {
        // Fineract's POST batches answers 500 for a request with no method — and a plain Json (no
        // encodeDefaults, like the app's client) drops a default value. Today's collections failed so.
        val json = Json.encodeToJsonElement(BatchRequestDto.serializer(), BatchRequestDto(1, "loans/7"))
        assertEquals("GET", json.jsonObject["method"]?.jsonPrimitive?.content)
    }
}
