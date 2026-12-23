/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.dashboard

import kotlinx.coroutines.flow.combine
import kotlinx.serialization.builtins.ListSerializer
import kpt.core.base.store.annotation.CacheKey
import kpt.core.base.store.annotation.StoreProvider
import kpt.core.base.store.infra.StoreFactory
import kpt.core.database.cache.dao.ApiResponseCacheDao
import kpt.core.database.cache.entity.ApiResponseCacheEntity
import kpt.core.model.client.Client
import kpt.core.model.dashboard.DashboardClient
import kpt.core.model.objects.noncoreobjects.Identifier
import kpt.core.store.cache.cacheJson
import kpt.core.store.config.AppCacheKeys
import org.mobilenativefoundation.store.store5.SourceOfTruth
import org.mobilenativefoundation.store.store5.Store

/**
 * Whose active clients Home's "Documents missing" row counts: the officer's ([staffId]), or the whole office when
 * the user is not a loan officer.
 *
 * @property officeId the user's office
 * @property staffId the user's staff record; null for a user who is no loan officer
 */
data class MissingKycKey(val officeId: Long, val staffId: Long?)

/**
 * The active clients in [MissingKycKey]'s book that have no client identifier (KYC document), from what the offline
 * download put on the device — each client's record (`clientGetClient`) and identifier list
 * (`clientGetClientListIdentifiers`). A client whose identifiers were never downloaded is unknown and not counted.
 *
 * CACHE_ONLY and read-only: no network leg, so the count works offline and is as fresh as the last download. The
 * rows belong to the client stores, which purge them at sign-out.
 */
// owner-scope: caller-threaded -- the office/staff filter is carried on MissingKycKey (resolved by the
// dashboard ViewModel) and applied in missingKyc(), so the count is already office-scoped. It is NOT
// CurrentOwner-driven because the key also carries staffId (the per-officer "my book" axis, which the
// office-based CurrentOwner does not supply). Migrate the officeId half to CurrentOwner in the
// records-scoping hygiene follow-up; the result is office-scoped today, not an unscoped sweep.
// logout-exempt: owns no rows; the client stores it reads purge them at sign-out
@StoreProvider(id = "dashboardMissingKyc", logout = false)
@CacheKey(fn = "forKey", key = "dashboardMissingKyc:{key}", params = ["key:String"])
fun provideDashboardMissingKycStore(cache: ApiResponseCacheDao): Store<MissingKycKey, List<DashboardClient>> =
    StoreFactory.createOfflineStore(
        sourceOfTruth = SourceOfTruth.of(
            reader = { key: MissingKycKey ->
                combine(
                    cache.observeByPrefix(AppCacheKeys.ClientGetClient.forKey("")),
                    cache.observeByPrefix(AppCacheKeys.ClientGetClientListIdentifiers.forKey("")),
                ) { clients, identifiers -> missingKyc(key, clients, identifiers) }
            },
            writer = { _: MissingKycKey, _: List<DashboardClient> -> Unit },
        ),
    )

/** [key]'s active clients whose downloaded identifier list is empty, by name. */
internal fun missingKyc(
    key: MissingKycKey,
    clients: List<ApiResponseCacheEntity>,
    identifiers: List<ApiResponseCacheEntity>,
): List<DashboardClient> {
    val withoutKyc = identifiers.mapNotNullTo(HashSet()) { row ->
        val owner = row.cacheKey.substringAfterLast(':').toLongOrNull() ?: return@mapNotNullTo null
        runCatching { cacheJson.decodeFromString(ListSerializer(Identifier.serializer()), row.payload) }
            .getOrNull()
            ?.takeIf { it.isEmpty() }
            ?.let { owner }
    }
    return clients.mapNotNull { row ->
        runCatching { cacheJson.decodeFromString(Client.serializer(), row.payload) }.getOrNull()
    }
        .filter { c ->
            c.active && c.id.toLong() in withoutKyc &&
                if (key.staffId != null) c.staffId.toLong() == key.staffId else c.officeId.toLong() == key.officeId
        }
        .distinctBy { it.id }
        .map { DashboardClient(it.id.toLong(), it.displayName.orEmpty(), it.accountNo, it.officeName) }
        .sortedBy { it.displayName.lowercase() }
}
