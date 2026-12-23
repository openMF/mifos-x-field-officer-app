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
import kpt.core.network.mifos.loan.dto.GuarantorAccountTemplateDto
import kpt.core.network.mifos.loan.dto.GuarantorTemplateDto
import kpt.core.store.cache.cachedRead
import kpt.core.store.config.AppCacheKeys
import org.mobilenativefoundation.store.store5.Store

/**
 * A loan's guarantors — the guarantor form template and the per-client guarantor-account template.
 * Keyed reads with no table of their own, cached through the shared read cache so the last-known
 * answer still renders with no signal.
 */

/** Store reading the guarantor template. */
@StoreProvider(id = "loanGetGuarantorTemplate", ttl = "12h")
@CacheKey(fn = "forKey", key = "loanGetGuarantorTemplate:{key}", params = ["key:String"])
fun provideGetGuarantorTemplateStore(
    loanApi: LoanApi,
    cache: ApiResponseCacheDao,
): Store<Int, GuarantorTemplateDto> = cachedRead(
    dao = cache,
    keyOf = { key -> AppCacheKeys.LoanGetGuarantorTemplate.forKey(key.toString()) },
    fetch = { key -> loanApi.getGuarantorTemplate(loanId = key) },
)

/** Store reading the guarantor account template. */
@StoreProvider(id = "loanGetGuarantorAccountTemplate", ttl = "12h")
@CacheKey(fn = "forKey", key = "loanGetGuarantorAccountTemplate:{key}", params = ["key:String"])
fun provideGetGuarantorAccountTemplateStore(
    loanApi: LoanApi,
    cache: ApiResponseCacheDao,
): Store<GetGuarantorAccountTemplateKey, GuarantorAccountTemplateDto> = cachedRead(
    dao = cache,
    keyOf = { key -> AppCacheKeys.LoanGetGuarantorAccountTemplate.forKey("${key.loanId}:${key.clientId}") },
    fetch = { key -> loanApi.getGuarantorAccountTemplate(loanId = key.loanId, clientId = key.clientId) },
)
