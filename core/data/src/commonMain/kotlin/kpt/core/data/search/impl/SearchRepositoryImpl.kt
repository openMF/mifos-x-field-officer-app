/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.search.impl

import kotlinx.coroutines.CoroutineScope
import kpt.core.base.data.annotation.FromStore
import kpt.core.base.data.annotation.RepositoryBinding
import kpt.core.base.store.screen.FetchPolicy
import kpt.core.base.store.screen.ScreenDataStream
import kpt.core.base.store.screen.asScreenStream
import kpt.core.data.search.SearchRepository
import kpt.core.model.search.GlobalSearchKey
import kpt.core.model.search.SearchHit
import kpt.core.store.config.AppCacheKeys
import kpt.core.store.config.AppStoreIds
import kpt.core.store.config.AppStoreRegistry
import org.mobilenativefoundation.store.store5.Store

@RepositoryBinding(binds = SearchRepository::class)
internal class SearchRepositoryImpl(
    @FromStore(AppStoreIds.GlobalSearch)
    private val store: Store<GlobalSearchKey, List<SearchHit>>,
) : SearchRepository {

    override fun searchStream(key: GlobalSearchKey, scope: CoroutineScope): ScreenDataStream<List<SearchHit>> =
        store.asScreenStream(
            key = key,
            cacheKey = AppCacheKeys.GlobalSearch.forKey("${key.query}:${key.resource}"),
            scope = scope,
            // The device's rows at once, then the server asked on every search. No `isEmpty`: an empty list is a
            // real answer (no matches), not a missing one.
            fetchPolicy = FetchPolicy.NETWORK_WITH_CACHE,
            ttl = AppStoreRegistry.Ttl.GLOBAL_SEARCH,
        )
}
