/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.standinginstruction

import kpt.core.base.store.annotation.CacheKey
import kpt.core.base.store.annotation.StoreProvider
import kpt.core.database.cache.dao.ApiResponseCacheDao
import kpt.core.model.standinginstruction.StandingInstruction
import kpt.core.model.standinginstruction.StandingInstructionAccountType
import kpt.core.network.mifos.standinginstruction.api.StandingInstructionApi
import kpt.core.store.cache.cachedRead
import kpt.core.store.config.AppCacheKeys
import kpt.core.store.mapping.toDomain
import org.mobilenativefoundation.store.store5.Store

private const val DELETED_STATUS = 3L
private const val LIMIT = 14
private const val OFFSET = 0

/** Identifies a client's standing instructions, optionally scoped to one loan or savings account. */
data class StandingInstructionKey(
    /** Client whose instructions are requested. */
    val clientId: Long,
    /** Source account identifier, omitted for a client-wide list. */
    val accountId: Long? = null,
    /** Portfolio type of the source account. */
    val accountType: StandingInstructionAccountType? = null,
) {
    init {
        require((accountId == null) == (accountType == null)) {
            "Account ID and account type must be supplied together."
        }
    }
}

/** Caches the first page of standing instructions for a client or one of their accounts. */
@StoreProvider(id = "standingInstructions", ttl = "15m")
@CacheKey(
    fn = "forKey",
    key = "standingInstructions:{key}",
    params = ["key:String"],
)
fun provideStandingInstructionsStore(
    api: StandingInstructionApi,
    cache: ApiResponseCacheDao,
): Store<StandingInstructionKey, List<StandingInstruction>> = cachedRead(
    dao = cache,
    keyOf = { key -> key.cacheKey() },
    fetch = { key ->
        api.getStandingInstructions(
            clientId = key.clientId,
            fromAccountId = key.accountId,
            fromAccountType = key.accountType?.id,
            limit = LIMIT,
            offset = OFFSET,
        )
    },
    map = { page ->
        page.pageItems.filterNot {
            it.status?.id == DELETED_STATUS || it.status?.code == "standingInstructionStatus.deleted"
        }.map { it.toDomain() }
    },
)

/** Shared by the Room response cache and the repository's freshness tracking. */
fun StandingInstructionKey.cacheKey(): String {
    val scope = accountType?.let { "${it.id}:$accountId" } ?: "client"
    return AppCacheKeys.StandingInstructions.forKey("$clientId:$scope:$OFFSET:$LIMIT")
}
