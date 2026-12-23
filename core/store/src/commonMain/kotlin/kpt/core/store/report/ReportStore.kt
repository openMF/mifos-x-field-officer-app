/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.report

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.map
import kpt.core.base.store.annotation.CacheKey
import kpt.core.base.store.annotation.StoreProvider
import kpt.core.base.store.infra.StoreFactory
import kpt.core.database.report.dao.ReportDao
import kpt.core.database.report.mapper.toDomain
import kpt.core.database.report.mapper.toEntityOrNull
import kpt.core.model.objects.runreport.client.ClientReportTypeItem
import kpt.core.network.mifos.report.api.RunReportsApi
import org.mobilenativefoundation.store.store5.Fetcher
import org.mobilenativefoundation.store.store5.SourceOfTruth
import org.mobilenativefoundation.store.store5.Store
import kotlin.coroutines.cancellation.CancellationException

/**
 * The full report catalogue, one `reportCategoryList` read per category joined into one list. Fineract answers that
 * read only WITH `R_reportCategory` and `genericResultSet = false, parameterType = true` (one row per report
 * parameter); without a category — what this store used to send — it answers 404, which left both Home's reports and
 * the Reports tab empty (found on device 2026-12-09).
 */
@StoreProvider(id = "reportTypes", ttl = "24h")
@CacheKey(name = "LIST", key = "reportTypes")
fun provideReportStore(
    service: RunReportsApi,
    dao: ReportDao,
): Store<Unit, List<ClientReportTypeItem>> = StoreFactory.createStore(
    fetcher = Fetcher.of { _: Unit ->
        fetchReportCatalogue { category ->
            service.getReportCategories(category = category, genericResultSet = false, parameterType = true)
        }
    },
    sourceOfTruth = SourceOfTruth.of(
        reader = { _: Unit -> dao.observeAll().map { rows -> rows.map { it.toDomain() } } },
        // Rows without the composite key cannot be stored; dropping them keeps the cache honest
        // rather than collapsing every keyless row onto (0, 0).
        writer = { _: Unit, reports: List<ClientReportTypeItem> ->
            dao.upsertAll(reports.mapNotNull { it.toEntityOrNull() })
        },
        delete = { _: Unit -> dao.deleteAll() },
        // What the logout purge (`Store.clear()`) calls; without it the rows outlived the session.
        deleteAll = { dao.deleteAll() },
    ),
)

/** Fineract's report categories — what the Reports tab filters by. */
internal val REPORT_CATEGORIES = listOf("Client", "Loan", "Savings", "Fund", "Accounting", "XBRL")

/**
 * Reads every category in parallel and joins the rows. A category the server refuses is skipped — one missing
 * category must not cost the rest — and only when every one fails does the first failure surface.
 */
internal suspend fun fetchReportCatalogue(
    read: suspend (category: String) -> List<ClientReportTypeItem>,
): List<ClientReportTypeItem> = coroutineScope {
    val results = REPORT_CATEGORIES.map { category ->
        async { runCatchingNonCancellation { read(category) } }
    }.awaitAll()
    if (results.all { it.isFailure }) throw results.first().exceptionOrNull()!!
    results.flatMap { it.getOrNull().orEmpty() }
}

private suspend fun <T> runCatchingNonCancellation(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (cancellation: CancellationException) {
    throw cancellation
} catch (error: Exception) {
    Result.failure(error)
}
