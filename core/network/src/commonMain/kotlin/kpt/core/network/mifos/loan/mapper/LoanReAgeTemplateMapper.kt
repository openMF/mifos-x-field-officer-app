/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.network.mifos.loan.mapper

import kpt.core.model.objects.account.loan.Currency
import kpt.core.model.objects.account.loan.reage.LoanReAgeTemplate
import kpt.core.model.objects.account.loan.reage.ReAgeInterestHandlingOption
import kpt.core.model.objects.account.loan.reage.ReAgeReasonOption
import kpt.core.network.mifos.loan.dto.LoanReAgeTemplateDto

/** Wire → domain for the loan re-age template. */
fun LoanReAgeTemplateDto.toDomain(): LoanReAgeTemplate = LoanReAgeTemplate(
    currency = currency?.let {
        Currency(
            code = it.code,
            name = it.name,
            decimalPlaces = it.decimalPlaces,
            inMultiplesOf = it.inMultiplesOf,
            displaySymbol = it.displaySymbol,
            nameCode = it.nameCode,
        )
    },
    date = date,
    calculatedStartDate = calculatedStartDate,
    periodFrequencyOptions = periodFrequencyOptions,
    reAgeInterestHandlingOptions = reAgeInterestHandlingOptions.map {
        ReAgeInterestHandlingOption(
            id = it.id,
            code = it.code,
            value = it.value,
        )
    },
    reAgeReasonOptions = reAgeReasonOptions.map {
        ReAgeReasonOption(
            id = it.id,
            name = it.name,
            description = it.description,
            active = it.active,
            mandatory = it.mandatory,
        )
    },
)
