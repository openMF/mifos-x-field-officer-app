/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.network.mifos.loan.dto

import kotlinx.serialization.Serializable

/**
 * Fineract's credit balance refund payload.
 *
 * @property transactionDate Tenant transaction date encoded with [dateFormat] and [locale].
 * @property transactionAmount Refund amount in the loan currency.
 * @property locale Locale used by Fineract's transaction parser.
 * @property dateFormat Pattern used to encode [transactionDate].
 * @property externalId Optional reference to the external transaction.
 * @property note Optional note saved with the refund transaction.
 */
@Serializable
data class CreditBalanceRefundRequestDto(
    val transactionDate: String,
    val transactionAmount: Double,
    val locale: String,
    val dateFormat: String,
    val externalId: String? = null,
    val note: String? = null,
)

/** The references returned after Fineract accepts the refund command. */
@Serializable
data class CreditBalanceRefundResponseDto(
    /** The transaction identifier, when the transaction was recorded. */
    val resourceId: Long? = null,
    /** The command identifier, which may be returned without a transaction identifier. */
    val commandId: Long? = null,
)
