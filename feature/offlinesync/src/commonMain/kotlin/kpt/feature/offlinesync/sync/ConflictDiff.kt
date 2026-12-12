/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.offlinesync.sync

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** What the Conflict screen compares (ui.yaml#conflict_diff). */
sealed interface ConflictDiff {
    /**
     * Both payloads are JSON objects: only the fields that differ.
     *
     * @property fields the differing fields, in the officer's payload order, then server-only fields
     */
    data class Fields(val fields: List<FieldDiff>) : ConflictDiff

    /**
     * Either payload is not a JSON object: the two values as summaries.
     *
     * @property mine what the phone tried to send
     * @property server what the server holds
     */
    data class Summary(val mine: String, val server: String) : ConflictDiff
}

/**
 * One differing field.
 *
 * @property key the payload key
 * @property mine the phone's value; empty when the field is only on the server
 * @property server the server's value; empty when the field is only on the phone
 */
data class FieldDiff(val key: String, val mine: String, val server: String) {
    /** The key as a label: `mobileNo` → "Mobile no", `date_of_birth` → "Date of birth". */
    val label: String
        get() = key.replace(Regex("([a-z0-9])([A-Z])"), "$1 $2").replace('_', ' ').lowercase()
            .replaceFirstChar { it.uppercase() }
}

private val lenient = Json { isLenient = true }

/**
 * The differing top-level fields of [localJson] and [serverJson] (nested values compared as text), or summaries when
 * either is not a JSON object. A field equal on both sides is never shown.
 */
fun conflictDiff(localJson: String, serverJson: String): ConflictDiff {
    val mine = parseObject(localJson)
    val server = parseObject(serverJson)
    if (mine == null || server == null) return ConflictDiff.Summary(localJson.trim(), serverJson.trim())
    val keys = mine.keys + (server.keys - mine.keys)
    val fields = keys.mapNotNull { key ->
        val a = mine[key].display()
        val b = server[key].display()
        if (a == b) null else FieldDiff(key, a, b)
    }
    return ConflictDiff.Fields(fields)
}

private fun parseObject(json: String): JsonObject? = runCatching { lenient.parseToJsonElement(json) }
    .getOrNull() as? JsonObject

private fun JsonElement?.display(): String = when (this) {
    null, JsonNull -> ""
    is JsonPrimitive -> content
    else -> toString()
}
