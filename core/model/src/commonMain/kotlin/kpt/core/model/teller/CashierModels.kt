/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.teller

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/** A Fineract teller returned by `GET /v1/tellers`. */
@Serializable
data class Teller(
    /** Server-assigned teller identifier. */
    val id: Long,
    /** Office identifier owning the teller. */
    val officeId: Long? = null,
    /** Display name of the teller. */
    val name: String? = null,
    /** Optional description of the teller. */
    val description: String? = null,
    /** Lifecycle status string (for example, `ACTIVE`). */
    val status: String? = null,
    /** Display name of the teller's office. */
    val officeName: String? = null,
)

/** Response of `GET /v1/tellers/{tellerId}/cashiers`. */
@Serializable
data class TellerCashiersResponse(
    /** Identifier of the parent teller. */
    val tellerId: Long? = null,
    /** Display name of the parent teller. */
    val tellerName: String? = null,
    /** Office identifier of the parent teller. */
    val officeId: Long? = null,
    /** Office display name of the parent teller. */
    val officeName: String? = null,
    /** Cashiers configured under this teller. */
    val cashiers: List<Cashier> = emptyList(),
)

/** A cashier assignment under a teller, linked to a staff member via [staffId]. */
@Serializable
data class Cashier(
    /** Server-assigned cashier identifier. */
    val id: Long,
    /** Identifier of the parent teller. */
    val tellerId: Long? = null,
    /** Office identifier of the cashier. */
    val officeId: Long? = null,
    /** Linked staff identifier matching the loan officer's sign-in `staffId`. */
    val staffId: Long? = null,
    /** Display name of the assigned staff member. */
    val staffName: String? = null,
    /** Optional description of the cashier assignment. */
    val description: String? = null,
    /** Assignment start date in ISO `yyyy-MM-dd` format. */
    @Serializable(with = FineractFlexibleDateSerializer::class)
    val startDate: String? = null,
    /** Assignment end date in ISO `yyyy-MM-dd` format. */
    @Serializable(with = FineractFlexibleDateSerializer::class)
    val endDate: String? = null,
    /** Whether the cashier is assigned for the full working day. */
    val isFullDay: Boolean? = null,
)

/** Resolved teller/cashier link for a signed-in loan officer. */
@Serializable
data class CashierAssignment(
    /** Parent teller identifier. */
    val tellerId: Long,
    /** Parent teller display name. */
    val tellerName: String? = null,
    /** Cashier identifier for the signed-in officer. */
    val cashierId: Long,
    /** Cashier display name. */
    val cashierName: String? = null,
    /** Office display name. */
    val officeName: String? = null,
)

/** Non-null wrapper for Store5 caching when a staff member may not be assigned as a cashier. */
@Serializable
data class CashierAssignmentResult(
    /** Resolved cashier assignment, or `null` when the user is not set up as a cashier. */
    val assignment: CashierAssignment? = null,
)

/** Fineract cashier transaction type (`101` Allocate, `102` Settle, `103` Cash In, `104` Cash Out). */
@Serializable
data class CashierTxnType(
    /** Fineract numeric enum id. */
    val id: Int? = null,
    /** Human-readable transaction type label. */
    val value: String? = null,
) {
    /** True for inflows (Cash In / Allocate Cash). */
    val isInflow: Boolean
        get() = id == ALLOCATE_CASH_ID ||
            id == INWARD_CASH_ID ||
            value.equals("Allocate Cash", ignoreCase = true) ||
            value.equals("Cash In", ignoreCase = true)

    /** True for outflows (Cash Out / Settle Cash). */
    val isOutflow: Boolean
        get() = id == SETTLE_CASH_ID ||
            id == OUTWARD_CASH_ID ||
            value.equals("Settle Cash", ignoreCase = true) ||
            value.equals("Cash Out", ignoreCase = true)

    /** Fineract cashier transaction type identifiers. */
    companion object {
        /** Allocate cash to cashier (inflow). */
        const val ALLOCATE_CASH_ID = 101

        /** Settle cash from cashier (outflow). */
        const val SETTLE_CASH_ID = 102

        /** Inward cash transaction (inflow). */
        const val INWARD_CASH_ID = 103

        /** Outward cash transaction (outflow). */
        const val OUTWARD_CASH_ID = 104
    }
}

/** One transaction row from Fineract's cashier transactions endpoints. */
@Serializable
data class CashierTransaction(
    /** Server-assigned transaction identifier. */
    val id: Long = 0,
    /** Owning cashier identifier. */
    val cashierId: Long? = null,
    /** Transaction type descriptor (inflow/outflow). */
    val txnType: CashierTxnType? = null,
    /** Monetary amount of the transaction. */
    val txnAmount: Double = 0.0,
    /** Transaction date in ISO `yyyy-MM-dd` format. */
    @Serializable(with = FineractFlexibleDateSerializer::class)
    val txnDate: String? = null,
    /** Linked domain entity type (for example, `loans` or `savings`). */
    val entityType: String? = null,
    /** Linked domain entity identifier. */
    val entityId: Long? = null,
    /** Optional note describing the transaction. */
    val txnNote: String? = null,
    /** Record creation date in ISO `yyyy-MM-dd` format. */
    @Serializable(with = FineractFlexibleDateSerializer::class)
    val createdDate: String? = null,
    /** Office identifier. */
    val officeId: Long? = null,
    /** Office display name. */
    val officeName: String? = null,
    /** Parent teller identifier. */
    val tellerId: Long? = null,
    /** Parent teller display name. */
    val tellerName: String? = null,
    /** Cashier display name. */
    val cashierName: String? = null,
    /** ISO currency code for [txnAmount]. */
    val currencyCode: String? = null,
)

/**
 * Response of `GET /v1/tellers/{tellerId}/cashiers/{cashierId}/summaryandtransactions`.
 *
 * [cashierTransactions] decodes both Fineract's paged object (`{ pageItems: [...] }`) and legacy
 * bare array (`[...]`) shapes.
 */
@Serializable
data class CashierTransactionsWithSummary(
    /** Total allocated cash amount. */
    val sumCashAllocation: Double = 0.0,
    /** Total inward cash received. */
    val sumInwardCash: Double = 0.0,
    /** Total outward cash paid out. */
    val sumOutwardCash: Double = 0.0,
    /** Total cash settled back to teller. */
    val sumCashSettlement: Double = 0.0,
    /** Net cash balance reported by Fineract. */
    val netCash: Double = 0.0,
    /** Office display name. */
    val officeName: String? = null,
    /** Parent teller identifier. */
    val tellerId: Long? = null,
    /** Parent teller display name. */
    val tellerName: String? = null,
    /** Cashier identifier. */
    val cashierId: Long? = null,
    /** Cashier display name. */
    val cashierName: String? = null,
    /** Transactions returned alongside the summary totals. */
    @Serializable(with = CashierTransactionListSerializer::class)
    val cashierTransactions: List<CashierTransaction> = emptyList(),
    /** True when Fineract's transaction history exceeded the fetch cap and is incomplete. */
    val isTransactionHistoryPartial: Boolean = false,
)

/**
 * Response wrapper for `GET /v1/tellers/{tellerId}/cashiers/{cashierId}/transactions`.
 *
 * Accepts both Fineract's `Page<CashierTransactionData>` object (`pageItems`) and a raw JSON array.
 */
@Serializable(with = CashierTransactionPageSerializer::class)
data class CashierTransactionPage(
    /** Decoded list of cashier transactions. */
    val transactions: List<CashierTransaction> = emptyList(),
    /** Total matching records reported by Fineract when paginated, or null for bare arrays. */
    val totalFilteredRecords: Int? = null,
)

/** Decodes Fineract dates written as `[yyyy, m, d]`, epoch milliseconds, or ISO `yyyy-MM-dd` strings. */
internal object FineractFlexibleDateSerializer : KSerializer<String?> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("kpt.FineractFlexibleDate", PrimitiveKind.STRING)

    @OptIn(ExperimentalTime::class)
    override fun deserialize(decoder: Decoder): String? {
        val jsonDecoder = decoder as? JsonDecoder ?: return decoder.decodeString()
        val element = jsonDecoder.decodeJsonElement()
        return when (element) {
            is JsonNull -> null
            is JsonArray -> {
                val parts = element.mapNotNull { it.jsonPrimitive.intOrNull }
                if (parts.size >= DATE_PARTS) {
                    val y = parts[0].toString().padStart(YEAR_WIDTH, '0')
                    val m = parts[1].toString().padStart(DATE_WIDTH, '0')
                    val d = parts[2].toString().padStart(DATE_WIDTH, '0')
                    "$y-$m-$d"
                } else {
                    null
                }
            }
            is JsonPrimitive -> {
                val asLong = element.longOrNull
                if (asLong != null) {
                    val millis = if (asLong < SECONDS_LIMIT) asLong * MILLIS_PER_SECOND else asLong
                    Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date.toString()
                } else {
                    element.contentOrNull?.take(ISO_DATE_LENGTH)?.takeIf { it.isNotBlank() }
                }
            }
            else -> null
        }
    }

    override fun serialize(encoder: Encoder, value: String?) {
        val jsonEncoder = encoder as? JsonEncoder
        if (jsonEncoder != null) {
            jsonEncoder.encodeJsonElement(if (value == null) JsonNull else JsonPrimitive(value))
        } else {
            encoder.encodeString(value.orEmpty())
        }
    }

    private const val DATE_PARTS = 3
    private const val YEAR_WIDTH = 4
    private const val DATE_WIDTH = 2
    private const val ISO_DATE_LENGTH = 10
    private const val SECONDS_LIMIT = 100_000_000_000L
    private const val MILLIS_PER_SECOND = 1_000L
}

/** Decodes either a JSON array of [CashierTransaction] or a Fineract `Page` object with `pageItems`. */
internal object CashierTransactionListSerializer : KSerializer<List<CashierTransaction>> {
    private val listSerializer = ListSerializer(CashierTransaction.serializer())
    override val descriptor: SerialDescriptor = listSerializer.descriptor

    override fun deserialize(decoder: Decoder): List<CashierTransaction> {
        val jsonDecoder = decoder as? JsonDecoder ?: return listSerializer.deserialize(decoder)
        return decodeTransactionList(jsonDecoder, jsonDecoder.decodeJsonElement())
    }

    override fun serialize(encoder: Encoder, value: List<CashierTransaction>) {
        listSerializer.serialize(encoder, value)
    }
}

/** Serializer for [CashierTransactionPage] supporting both `pageItems` objects and raw JSON arrays. */
internal object CashierTransactionPageSerializer : KSerializer<CashierTransactionPage> {
    private val listSerializer = ListSerializer(CashierTransaction.serializer())
    override val descriptor: SerialDescriptor = listSerializer.descriptor

    override fun deserialize(decoder: Decoder): CashierTransactionPage {
        val jsonDecoder = decoder as? JsonDecoder
            ?: return CashierTransactionPage(listSerializer.deserialize(decoder))
        val element = jsonDecoder.decodeJsonElement()
        val total = (element as? JsonObject)?.get("totalFilteredRecords")?.jsonPrimitive?.intOrNull
        return CashierTransactionPage(
            transactions = decodeTransactionList(jsonDecoder, element),
            totalFilteredRecords = total,
        )
    }

    override fun serialize(encoder: Encoder, value: CashierTransactionPage) {
        listSerializer.serialize(encoder, value.transactions)
    }
}

private fun decodeTransactionList(
    decoder: JsonDecoder,
    element: JsonElement,
): List<CashierTransaction> {
    val array = when (element) {
        is JsonArray -> element
        is JsonObject -> element["pageItems"]?.jsonArray
        else -> null
    }
    return array
        ?.map { decoder.json.decodeFromJsonElement(CashierTransaction.serializer(), it) }
        .orEmpty()
}
