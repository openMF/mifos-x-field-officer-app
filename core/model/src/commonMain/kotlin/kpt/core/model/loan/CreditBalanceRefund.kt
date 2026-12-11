/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.loan

import kotlinx.datetime.LocalDate

/**
 * A refund entered by the officer, before conversion to the Fineract request.
 *
 * @property date Tenant transaction date supplied by the refund template.
 * @property amount Refund amount in the loan currency.
 * @property externalId Optional reference to the external transaction.
 * @property note Optional note saved with the refund transaction.
 */
data class CreditBalanceRefundInput(
    val date: LocalDate,
    val amount: Double,
    val externalId: String?,
    val note: String?,
)

/** References returned by Fineract when it accepts a refund request. */
data class CreditBalanceRefundReceipt(
    /** The recorded refund transaction, when available. */
    val transactionId: Long?,
    /** The submitted command, which may still be awaiting approval. */
    val commandId: Long?,
)

/** The server explicitly declined the refund before it could be applied. */
class CreditBalanceRefundRejected : Exception()
