/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.collectionsheet

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kpt.core.model.objects.collectionsheets.CollectionSheetRequestPayload
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Every collection-sheet request carries its date format and locale. The app's Json leaves defaults out (no
 * `encodeDefaults`), and these two ARE the defaults — so without `@EncodeDefault` Fineract got "10 December 2026"
 * with no format and answered 400 ("transactionDate requires a dateFormat"), found on a device on 2026-12-10.
 */
class SheetPayloadEncodingTest {

    // As KtorHttpClient's: no encodeDefaults, no explicit nulls.
    private val json = Json {
        isLenient = true
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private fun <T> sent(serializer: KSerializer<T>, value: T): JsonObject =
        json.encodeToJsonElement(serializer, value).jsonObject

    private fun JsonObject.assertDated() {
        assertEquals("dd MMMM yyyy", get("dateFormat")?.jsonPrimitive?.content)
        assertEquals("en", get("locale")?.jsonPrimitive?.content)
    }

    @Test
    fun anIndividualSaveSendsItsDateFormat() = sent(
        IndividualCollectionSheetPayload.serializer(),
        IndividualCollectionSheetPayload(transactionDate = DAY),
    ).assertDated()

    @Test
    fun aCentreSaveSendsItsDateFormat() = sent(
        ProductiveCollectionSheetPayload.serializer(),
        ProductiveCollectionSheetPayload(transactionDate = DAY),
    ).assertDated()

    @Test
    fun aGroupSaveSendsItsDateFormat() =
        sent(CollectionSheetPayload.serializer(), CollectionSheetPayload(transactionDate = DAY)).assertDated()

    @Test
    fun aMeetingSheetRequestSendsItsDateFormat() =
        sent(CollectionSheetRequestPayload.serializer(), CollectionSheetRequestPayload(transactionDate = DAY))
            .assertDated()

    private companion object {
        const val DAY = "10 December 2026"
    }
}
