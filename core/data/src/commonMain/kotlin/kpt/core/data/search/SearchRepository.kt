/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.search

import kotlinx.coroutines.CoroutineScope
import kpt.core.base.store.screen.ScreenDataStream
import kpt.core.model.search.GlobalSearchKey
import kpt.core.model.search.SearchHit

/**
 * Fineract resource search — the read behind the Home tab.
 *
 * `SearchApi`, `SearchKeyedReadStores` and `SearchedEntity` all existed; only this repository was
 * missing, which is why S2 could not start (`feature/home/MIGRATION.md` §3). The original consumed a
 * `SearchRepository` of the same name from `com.mifos.core.data`.
 */
interface SearchRepository {

    /**
     * Global search (D5) for [key], over the `globalSearch` store (NETWORK_WITH_CACHE): content at once from the
     * records downloaded on this device, `isRefreshing` while `GET /search` is asked, the merged rows when it answers,
     * and `lastError` on the content when the server could not be reached or failed — the device rows stay.
     */
    fun searchStream(key: GlobalSearchKey, scope: CoroutineScope): ScreenDataStream<List<SearchHit>>
}
