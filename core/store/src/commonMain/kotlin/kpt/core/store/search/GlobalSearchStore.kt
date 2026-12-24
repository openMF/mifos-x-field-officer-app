/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.search

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.serialization.serializer
import kpt.core.base.store.annotation.CacheKey
import kpt.core.base.store.annotation.StoreProvider
import kpt.core.base.store.infra.StoreFactory
import kpt.core.base.store.scope.CurrentOwner
import kpt.core.database.cache.dao.ApiResponseCacheDao
import kpt.core.database.cache.entity.ApiResponseCacheEntity
import kpt.core.database.center.dao.CenterDao
import kpt.core.model.center.Center
import kpt.core.model.client.Client
import kpt.core.model.client.ClientAccounts
import kpt.core.model.group.Group
import kpt.core.model.objects.SearchedEntity
import kpt.core.model.search.GlobalSearchKey
import kpt.core.model.search.SearchHit
import kpt.core.model.search.SearchStatus
import kpt.core.model.search.SearchType
import kpt.core.network.mifos.search.api.SearchApi
import kpt.core.store.cache.cacheJson
import kpt.core.store.config.AppCacheKeys
import kpt.core.store.mapping.toModel
import org.mobilenativefoundation.store.store5.Fetcher
import org.mobilenativefoundation.store.store5.SourceOfTruth
import org.mobilenativefoundation.store.store5.Store
import org.mobilenativefoundation.store.store5.StoreReadResponse

/**
 * Global search (D5) — NETWORK_WITH_CACHE: the device answers first, the server joins.
 *
 * The source of truth is what this device can say about [GlobalSearchKey] right now: the downloaded clients, groups,
 * centres and their accounts that match (read from the rows their own stores hold — reactive, never the network),
 * merged with the server's last answer for the same key. That answer is held in memory only (decided 2026-12-09):
 * search results are throwaway, and offline answers come from the downloaded records, so nothing is written to disk.
 * The fetcher is `GET /search`; its rows are written back and the merged list re-emits — device rows keep their place
 * and their office, new server rows join below them. The screen reads one stream: content at once from the device,
 * `isRefreshing` while the server is asked, `lastError` when it could not be reached or failed.
 *
 * ## Records-scoping (SECURITY-CRITICAL)
 * The device leg reads the whole `api_response_cache` — every downloaded client/group/centre, across offices on a
 * shared device. So it is scoped to the signed-in owner via [CurrentOwner] (the fork's `SignedInOwner`, by office):
 * device rows are filtered to the owner's office before matching, and the leg **fails closed** when no owner is
 * signed in (an [OwnerScope] Error → no device rows, never the previous user's). An unscoped principal
 * (`OwnerScope(null)`) matches the whole set, as the server already data-scopes it. Server `/search` rows carry no
 * office and are scoped by Fineract server-side (office hierarchy), so only the device leg is filtered here.
 */
@StoreProvider(id = "globalSearch", ttl = "5m")
@CacheKey(fn = "forKey", key = "globalSearch:{key}", params = ["key:String"])
fun provideGlobalSearchStore(
    searchApi: SearchApi,
    cache: ApiResponseCacheDao,
    centres: CenterDao,
    owner: CurrentOwner,
): Store<GlobalSearchKey, List<SearchHit>> = globalSearchStore(
    fetch = { key ->
        searchApi.searchResources(query = key.query, resource = key.resource, exactMatch = false).toHits(key.types)
    },
    onDevice = { key -> deviceRows(key, owner, cache, centres) },
)

/** The store, over any server and device source — what [provideGlobalSearchStore] wires and the tests drive. */
internal fun globalSearchStore(
    fetch: suspend (GlobalSearchKey) -> List<SearchHit>,
    onDevice: (GlobalSearchKey) -> Flow<List<SearchHit>>,
): Store<GlobalSearchKey, List<SearchHit>> {
    val fromServer = MutableStateFlow<Map<GlobalSearchKey, List<SearchHit>>>(emptyMap())
    return StoreFactory.createStore(
        fetcher = Fetcher.of { key: GlobalSearchKey -> fetch(key) },
        sourceOfTruth = SourceOfTruth.of(
            reader = { key: GlobalSearchKey ->
                combine(onDevice(key), fromServer.map { it[key] }.distinctUntilChanged()) { device, server ->
                    mergeHits(device, server.orEmpty())
                }
            },
            writer = { key: GlobalSearchKey, hits: List<SearchHit> ->
                // Newest last; only the recent answers are kept.
                fromServer.update { held ->
                    (held - key + (key to hits)).entries.toList().takeLast(KEEP_ANSWERS).associate { it.toPair() }
                }
            },
            delete = { key: GlobalSearchKey -> fromServer.update { it - key } },
            deleteAll = { fromServer.value = emptyMap() },
        ),
    )
}

/**
 * Device rows first; a row the server also returned takes the server's fields but keeps its place and its office
 * (GET /search has none); the server's other rows follow, in type order.
 */
internal fun mergeHits(device: List<SearchHit>, server: List<SearchHit>): List<SearchHit> {
    val fromServer = server.associateBy { it.type to it.id }
    val first = device.map { d -> fromServer[d.type to d.id]?.copy(officeName = d.officeName, onDevice = true) ?: d }
    val seen = first.map { it.type to it.id }.toSet()
    return (first + server.filterNot { (it.type to it.id) in seen }).sortedBy { it.type.ordinal }
}

/** The server's rows of the asked [types]; centres and groups both come back from the `groups` resource. */
private fun List<SearchedEntity>.toHits(types: Set<SearchType>): List<SearchHit> = mapNotNull { entity ->
    val type = SearchType.ofEntityType(entity.entityType)?.takeIf { it in types } ?: return@mapNotNull null
    SearchHit(
        type = type,
        id = entity.entityId.toLong(),
        name = entity.entityName.orEmpty(),
        accountNo = entity.entityAccountNo,
        parentName = entity.parentName,
        status = SearchStatus.of(entity.entityStatus?.code),
    )
}

/**
 * The downloaded records matching [key], live as downloads land — scoped to the signed-in [owner]'s office and
 * fail-closed when no owner is signed in.
 */
private fun deviceRows(
    key: GlobalSearchKey,
    owner: CurrentOwner,
    cache: ApiResponseCacheDao,
    centres: CenterDao,
): Flow<List<SearchHit>> =
    combine(
        owner.scope(),
        cache.observeByPrefix(AppCacheKeys.ClientGetClient.forKey("")),
        cache.observeByPrefix(AppCacheKeys.ClientGetClientAccounts.forKey("")),
        cache.observeByPrefix(AppCacheKeys.GroupGetGroup.forKey("")),
        centres.readAllCenters(),
    ) { scope, clients, accounts, groups, centreRows ->
        // Fail closed: only Data carries an owner; Error/Loading → no device rows (never the previous user's).
        if (scope !is StoreReadResponse.Data) return@combine emptyList()
        // ownerId null = unscoped principal (admin) → no office filter; non-null → only that office's records.
        val ownerId = scope.value.ownerId
        deviceHits(
            key = key,
            clients = clients.decodeEach<Client>().map { it.second }.scopedTo(ownerId) { it.officeId.toLong() },
            accounts = accounts.decodeEach<ClientAccounts>().mapNotNull { (cacheKey, value) ->
                cacheKey.substringAfterLast(':').toIntOrNull()?.let { it to value }
            }.toMap(),
            groups = groups.decodeEach<Group>().map { it.second }.scopedTo(ownerId) { it.officeId?.toLong() },
            centres = centreRows.map { it.toModel() }.scopedTo(ownerId) { it.officeId?.toLong() },
        )
    }

/**
 * Narrows owned records to [ownerId]'s office. `null` [ownerId] is the unscoped principal — the whole set, as the
 * server already data-scopes it. A record with no office ([officeOf] `null`) is never a match for a scoped owner.
 */
internal inline fun <T> List<T>.scopedTo(ownerId: Long?, officeOf: (T) -> Long?): List<T> =
    if (ownerId == null) this else filter { officeOf(it) == ownerId }

/** Server answers kept in memory. */
private const val KEEP_ANSWERS = 50

/** Each row's key and value; a row that no longer decodes (an older payload shape) is skipped, never fatal. */
private inline fun <reified T> List<ApiResponseCacheEntity>.decodeEach(): List<Pair<String, T>> = mapNotNull { row ->
    runCatching { row.cacheKey to cacheJson.decodeFromString(serializer<T>(), row.payload) }.getOrNull()
}

/** The matches for [key] among the downloaded records; at most [DEVICE_LIMIT] of each type. */
internal fun deviceHits(
    key: GlobalSearchKey,
    clients: List<Client>,
    accounts: Map<Int, ClientAccounts>,
    groups: List<Group>,
    centres: List<Center>,
): List<SearchHit> {
    val q = key.query.trim()
    if (q.length < MIN_CHARS) return emptyList()
    fun String?.hit() = this?.contains(q, ignoreCase = true) == true
    return buildList {
        if (SearchType.CLIENT in key.types) {
            clients.filter { it.displayName.hit() || it.accountNo.hit() || it.mobileNo.hit() }.take(DEVICE_LIMIT)
                .mapTo(this) { c ->
                    SearchHit(
                        SearchType.CLIENT,
                        c.id.toLong(),
                        c.displayName.orEmpty(),
                        c.accountNo,
                        c.groupName,
                        c.officeName,
                        SearchStatus.of(c.status?.code),
                        onDevice = true,
                    )
                }
        }
        if (SearchType.GROUP in key.types) {
            groups.filter { (it.name.hit() || it.accountNo.hit()) && it.id != null }
                .take(DEVICE_LIMIT)
                .mapTo(this) { g ->
                    SearchHit(
                        SearchType.GROUP,
                        g.id!!.toLong(),
                        g.name.orEmpty(),
                        g.accountNo,
                        g.centerName,
                        g.officeName,
                        SearchStatus.of(g.status?.code),
                        onDevice = true,
                    )
                }
        }
        if (SearchType.CENTRE in key.types) {
            centres.filter { (it.name.hit() || it.accountNo.hit()) && it.id != null }
                .take(DEVICE_LIMIT)
                .mapTo(this) { c ->
                    SearchHit(
                        SearchType.CENTRE,
                        c.id!!.toLong(),
                        c.name.orEmpty(),
                        c.accountNo,
                        null,
                        c.officeName,
                        SearchStatus.of(c.status?.code),
                        onDevice = true,
                    )
                }
        }
        addAll(accountHits(key.types, clients, accounts) { it.hit() })
    }
}

private fun accountHits(
    types: Set<SearchType>,
    clients: List<Client>,
    accounts: Map<Int, ClientAccounts>,
    hit: (String?) -> Boolean,
): List<SearchHit> {
    val loans = mutableListOf<SearchHit>()
    val savings = mutableListOf<SearchHit>()
    clients.forEach { c ->
        val owned = accounts[c.id] ?: return@forEach
        val byClient = hit(c.displayName)
        if (SearchType.LOAN in types) {
            owned.loanAccounts.filter { (byClient || hit(it.accountNo) || hit(it.productName)) && it.id != null }
                .mapTo(loans) { l ->
                    SearchHit(
                        SearchType.LOAN,
                        l.id!!.toLong(),
                        l.productName.orEmpty(),
                        l.accountNo,
                        c.displayName,
                        c.officeName,
                        SearchStatus.of(l.status?.code),
                        onDevice = true,
                    )
                }
        }
        if (SearchType.SAVINGS in types) {
            owned.savingsAccounts.filter { (byClient || hit(it.accountNo) || hit(it.productName)) && it.id != null }
                .mapTo(savings) { s ->
                    SearchHit(
                        SearchType.SAVINGS,
                        s.id!!.toLong(),
                        s.productName.orEmpty(),
                        s.accountNo,
                        c.displayName,
                        c.officeName,
                        SearchStatus.of(s.status?.code),
                        onDevice = true,
                    )
                }
        }
    }
    return loans.take(DEVICE_LIMIT) + savings.take(DEVICE_LIMIT)
}

private const val MIN_CHARS = 2

/** Enough for any group the screen shows in full; bounds what one keystroke renders. */
private const val DEVICE_LIMIT = 50
