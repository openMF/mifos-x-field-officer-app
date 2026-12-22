/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.objects.account.loan

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonTransformingSerializer
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray

private const val DATE_PARTS_COUNT = 3

/**
 * Normalizes Fineract date fields that arrive as either `[year, month, day]` arrays or
 * `"yyyy-MM-dd"` ISO strings into a `List<Int>`.
 */
object FineractDateListSerializer : JsonTransformingSerializer<List<Int>>(
    ListSerializer(Int.serializer()),
) {
    override fun transformDeserialize(element: JsonElement): JsonElement = when {
        element is JsonArray -> element
        element is JsonPrimitive && element.isString -> {
            val parts = element.content.split('-').mapNotNull { it.toIntOrNull() }
            if (parts.size == DATE_PARTS_COUNT) {
                buildJsonArray { parts.forEach { add(it) } }
            } else {
                element
            }
        }
        else -> element
    }
}
