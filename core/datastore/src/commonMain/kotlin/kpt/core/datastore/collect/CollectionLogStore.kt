/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.datastore.collect

import com.russhwolf.settings.Settings
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kpt.core.model.collectionsheet.RunRepayment

/**
 * What this phone collected per day (FR-COL-01: Collected · Partly · N of M visited). The server's sheet stops
 * listing a loan once it is paid, so the Today list reads who was visited, and for how much, from here.
 */
interface CollectionLogStore {
    /** The visits sent for [date] (`yyyy-MM-dd`): one entry per loan, amount 0 for Not paid. */
    fun visits(date: String): List<RunRepayment>

    /** Adds [visits] to [date]'s record and forgets days older than the last [KEEP_DAYS] recorded. */
    fun add(date: String, visits: List<RunRepayment>)

    /** Forgets every day — on sign-out, so the next officer starts clean. */
    fun clear()

    /** The store's limits. */
    companion object {
        /** Days of records kept. */
        const val KEEP_DAYS = 14
    }
}

internal const val COLLECTION_LOG_KEY = "fork.collect.log"

/** [Settings]-backed: one JSON key per day, plus an index of the days kept. */
class SettingsCollectionLogStore(private val plainSettings: Settings) : CollectionLogStore {

    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = ListSerializer(RunRepayment.serializer())

    override fun visits(date: String): List<RunRepayment> = plainSettings.getStringOrNull(key(date))
        ?.let { runCatching { json.decodeFromString(serializer, it) }.getOrNull() }
        .orEmpty()

    override fun add(date: String, visits: List<RunRepayment>) {
        if (visits.isEmpty()) return
        plainSettings.putString(key(date), json.encodeToString(serializer, visits(date) + visits))
        val days = (days() + date).distinct().sortedDescending()
        days.drop(CollectionLogStore.KEEP_DAYS).forEach { plainSettings.remove(key(it)) }
        plainSettings.putString(INDEX, days.take(CollectionLogStore.KEEP_DAYS).joinToString(","))
    }

    override fun clear() {
        days().forEach { plainSettings.remove(key(it)) }
        plainSettings.remove(INDEX)
    }

    private fun days(): List<String> =
        plainSettings.getStringOrNull(INDEX)?.split(',')?.filter { it.isNotEmpty() }.orEmpty()

    private fun key(date: String) = "$COLLECTION_LOG_KEY.$date"

    private companion object {
        const val INDEX = "$COLLECTION_LOG_KEY.days"
    }
}
