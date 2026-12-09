/*
 * Copyright 2024 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.objects.checkerinboxtask

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.jsonPrimitive
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
/** A checker task. */
@Serializable
data class CheckerTask(
    /** The server id of this record. */
    val id: Int,
    /** When the maker made the change, in epoch milliseconds. */
    @Serializable(with = EpochMillisSerializer::class)
    val madeOnDate: Long,
    /** The result of processing the task. */
    val processingResult: String,
    /** The username of whoever made the change. */
    val maker: String,
    /** The action the task or permission covers (create, approve, …). */
    val actionName: String,
    /** The entity the task or permission covers (CLIENT, LOAN, …). */
    val entityName: String,
    /** The server id of the resource the request created or changed. */
    val resourceId: String,
    /** The client the task is about, when it is about one. */
    val clientId: Long? = null,
    /** That client's display name. */
    val clientName: String? = null,
    /** The loan the task is about, when it is about one. */
    val loanId: Long? = null,
    /** The savings account number the task is about, when it is about one. */
    val savingsAccountNo: String? = null,
) {

    /** True when the task is selected. */
    var selectedFlag = false

    /** The day the task was made, as `d Mon yyyy` in the device's time zone. */
    @OptIn(ExperimentalTime::class)
    fun getDate(): String {
        val instant = Instant.fromEpochMilliseconds(madeOnDate)
        val localDate = instant.toLocalDateTime(TimeZone.currentSystemDefault()).date
        return "${localDate.day} ${
            localDate.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
        } ${localDate.year}"
    }
}

/**
 * Fineract's `madeOnDate` as epoch milliseconds, whichever way the server writes it: whole milliseconds (older
 * builds) or epoch SECONDS with a fraction, e.g. `1780007422.410119000` (the mifos-bank-1 gateway, 2026-12-10). A
 * Long field could not read the second form, so the whole approval queue failed to decode.
 */
internal object EpochMillisSerializer : KSerializer<Long> {
    override val descriptor = PrimitiveSerialDescriptor("kpt.EpochMillis", PrimitiveKind.LONG)

    override fun deserialize(decoder: Decoder): Long {
        val raw = (decoder as? JsonDecoder)?.decodeJsonElement()?.jsonPrimitive?.content
            ?: return decoder.decodeLong()
        val value = raw.toDoubleOrNull()
        // Below 10^11 it is seconds (10^11 seconds is the year 5138); otherwise it already is milliseconds.
        return when {
            value == null -> 0L
            '.' in raw || value < SECONDS_LIMIT -> (value * MILLIS).toLong()
            else -> value.toLong()
        }
    }

    override fun serialize(encoder: Encoder, value: Long) = encoder.encodeLong(value)

    private const val SECONDS_LIMIT = 1e11
    private const val MILLIS = 1000
}
