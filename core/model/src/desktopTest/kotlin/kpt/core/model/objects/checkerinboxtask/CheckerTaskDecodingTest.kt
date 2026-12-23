/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.objects.checkerinboxtask

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class CheckerTaskDecodingTest {

    // As the app's HTTP client decodes (core-base KtorHttpClient): lenient, unknown keys ignored.
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private fun decode(madeOnDate: String) = json.decodeFromString(
        ListSerializer(CheckerTask.serializer()),
        """[{"id":20020,"actionName":"ACTIVATE","entityName":"CLIENT","resourceId":3191,"maker":"supervisor",
            "madeOnDate":$madeOnDate,"processingResult":"Awaiting Approval","clientName":"FERNANDO HERNANDEZ",
            "clientId":3191}]""",
    ).single()

    @Test
    fun decodesTheGatewaysFractionalEpochSeconds() {
        // What apis.mifos.community returned on 2026-12-10; the whole queue failed to decode on the '.'.
        val task = decode("1780007422.410119000")
        assertEquals(1_780_007_422_410L, task.madeOnDate)
        assertEquals("FERNANDO HERNANDEZ", task.clientName)
        assertEquals(3191L, task.clientId)
    }

    @Test
    fun keepsWholeEpochMilliseconds() {
        assertEquals(1_780_007_422_410L, decode("1780007422410").madeOnDate)
    }
}
