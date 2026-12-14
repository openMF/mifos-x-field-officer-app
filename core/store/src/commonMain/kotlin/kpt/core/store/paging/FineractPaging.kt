/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.paging

import kpt.core.model.objects.clients.Page

/**
 * One chunk per request when walking a Fineract paged endpoint to assemble the full roster.
 *
 * Large enough that a 1,000-row office is six requests, not sixty; small enough to stay well under
 * the server's own response ceiling. A single read used to pass `limit = 100` and keep ONLY that
 * page — on `mifos-bank-1` (1,113 clients) that silently hid ~90% of the book. The directory screens
 * (clients · groups · centres) need the WHOLE list in memory for the A–Z fast-scroll rail and to
 * cache a complete offline roster, so the fetcher walks every page instead of stopping at the first.
 */
private const val FINERACT_PAGE_CHUNK = 200

/**
 * Walks every page of a Fineract paged endpoint and returns the full list.
 *
 * The first response carries `totalFilteredRecords`; we keep requesting from the running offset until
 * we hold that many rows. An empty page short-circuits the loop so a server that reports a stale total
 * can never spin.
 *
 * @param chunk rows per request (defaults to [FINERACT_PAGE_CHUNK]).
 * @param fetchPage fetches one page given `(offset, limit)` — e.g. `{ o, l -> api.getAllClients(true, o, l) }`.
 */
internal suspend fun <T> fetchAllPages(
    chunk: Int = FINERACT_PAGE_CHUNK,
    fetchPage: suspend (offset: Int, limit: Int) -> Page<T>,
): List<T> {
    val first = fetchPage(0, chunk)
    val total = first.totalFilteredRecords
    val all = ArrayList<T>(maxOf(total, first.pageItems.size))
    all += first.pageItems
    while (all.size < total) {
        val next = fetchPage(all.size, chunk)
        if (next.pageItems.isEmpty()) break
        all += next.pageItems
    }
    return all
}
