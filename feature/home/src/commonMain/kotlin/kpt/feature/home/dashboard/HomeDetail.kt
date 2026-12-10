/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.home.dashboard

import kotlinx.datetime.LocalDate
import kpt.core.model.dashboard.DashboardLoan
import kpt.core.model.objects.checkerinboxtask.CheckerTask

/*
 * The detail Home derives for its rows from what the server sends: how long a submission has waited, and what an
 * approval is about (the client, the loan's product and amount, whether the client's KYC is on file).
 */

/** `[y, m, d]` as epoch days; null when absent or malformed. */
internal fun List<Int>?.toEpochDay(): Int? =
    this?.takeIf { it.size >= 3 }?.let { (y, m, d) ->
        runCatching { LocalDate(y, m, d).toEpochDays().toInt() }.getOrNull()
    }

/** [Submission.waitedDays] from the submitted epoch day to [today]; never negative. */
internal fun Submission.waitedSince(today: Long?): Submission {
    val days = waitedDays?.let { since -> today?.let { (it - since).toInt().coerceAtLeast(0) } }
    return when (this) {
        is Submission.Loan -> copy(waitedDays = days)
        is Submission.Client -> copy(waitedDays = days)
    }
}

/** The queue's row as Home's approval, with what it is about when the queue names it. */
internal fun CheckerTask.toApproval(): Approval {
    val entity = entityName.uppercase()
    // Fineract often stores names upper-case ("FERNANDO HERNANDEZ"); rows read them as names.
    val clientName = clientName?.toNameCase()
    val subject = when {
        "LOAN" in entity && clientName != null -> ApprovalSubject.Loan(null, null, clientName)
        "SAVINGS" in entity && clientName != null -> ApprovalSubject.Savings(clientName, savingsAccountNo)
        entity == "CLIENT" && clientName != null -> ApprovalSubject.Client(clientName)
        else -> null
    }
    return Approval(id, actionName, entityName, maker, subject, clientId = clientId, loanId = loanId)
}

/** Each loan approval with its product and amount, from the submitted loans. */
internal fun Approvals.withLoans(loans: List<DashboardLoan>): Approvals = copy(
    top = top.map { a ->
        val subject = a.subject as? ApprovalSubject.Loan
        val loan = loans.firstOrNull { it.id == a.loanId }
        if (subject == null || loan == null) {
            a
        } else {
            a.copy(
                subject = subject.copy(
                    product = loan.productName?.toNameCase(),
                    principal = Money(loan.principal, loan.currencyCode, loan.currencySymbol),
                ),
            )
        }
    },
)

/** Each client approval marked with whether the client has an identifier on file. */
internal fun Approvals.withKyc(kyc: Map<Long, Boolean>): Approvals = copy(
    top = top.map { a ->
        val subject = a.subject as? ApprovalSubject.Client ?: return@map a
        a.copy(subject = subject.copy(kycVerified = kyc[a.clientId]))
    },
)
