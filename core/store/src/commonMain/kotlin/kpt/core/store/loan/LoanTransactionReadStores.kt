/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.loan

import kpt.core.base.store.annotation.CacheKey
import kpt.core.base.store.annotation.StoreProvider
import kpt.core.database.cache.dao.ApiResponseCacheDao
import kpt.core.network.mifos.loan.api.LoanApi
import kpt.core.network.mifos.loan.dto.LoanWithAssociationsDto
import kpt.core.store.cache.cachedRead
import kpt.core.store.config.AppCacheKeys
import org.mobilenativefoundation.store.store5.Store
import kpt.core.model.loan.LoanTransactionTemplate as LoanTransactionTemplateModel

/**
 * A loan's activity — its transactions and repayment schedule, plus the template for recording a new
 * transaction. Keyed reads with no table of their own, cached through the shared read cache so the
 * last-known answer still renders with no signal.
 */

/** Store reading the loan with transactions. */
@StoreProvider(id = "loanGetLoanWithTransactions", ttl = "12h")
@CacheKey(fn = "forKey", key = "loanGetLoanWithTransactions:{key}", params = ["key:String"])
fun provideGetLoanWithTransactionsStore(
    loanApi: LoanApi,
    cache: ApiResponseCacheDao,
): Store<Int, LoanWithAssociationsDto> = cachedRead(
    dao = cache,
    keyOf = { key -> AppCacheKeys.LoanGetLoanWithTransactions.forKey(key.toString()) },
    fetch = { key -> loanApi.getLoanWithTransactions(loanId = key) },
)

/** Store reading the loan repayment schedule. */
@StoreProvider(id = "loanGetLoanRepaymentSchedule", ttl = "12h")
@CacheKey(fn = "forKey", key = "loanGetLoanRepaymentSchedule:{key}", params = ["key:String"])
fun provideGetLoanRepaymentScheduleStore(
    loanApi: LoanApi,
    cache: ApiResponseCacheDao,
): Store<Int, LoanWithAssociationsDto> = cachedRead(
    dao = cache,
    keyOf = { key -> AppCacheKeys.LoanGetLoanRepaymentSchedule.forKey(key.toString()) },
    fetch = { key -> loanApi.getLoanRepaymentSchedule(loanId = key) },
)

/** Store reading the loan transaction template. */
@StoreProvider(id = "loanGetLoanTransactionTemplate", ttl = "12h")
@CacheKey(fn = "forKey", key = "loanGetLoanTransactionTemplate:{key}", params = ["key:String"])
fun provideGetLoanTransactionTemplateStore(
    loanApi: LoanApi,
    cache: ApiResponseCacheDao,
): Store<GetLoanTransactionTemplateKey, LoanTransactionTemplateModel> = cachedRead(
    dao = cache,
    keyOf = { key -> AppCacheKeys.LoanGetLoanTransactionTemplate.forKey("${key.loanId}:${key.command}") },
    fetch = { key -> loanApi.getLoanTransactionTemplate(loanId = key.loanId, command = key.command) },
)
