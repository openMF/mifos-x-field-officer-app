/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
@file:OptIn(ExperimentalTime::class, ExperimentalUuidApi::class)

package kpt.core.data.security.impl

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kpt.core.base.data.annotation.FromStore
import kpt.core.base.data.annotation.RepositoryBinding
import kpt.core.base.store.screen.FetchPolicy
import kpt.core.base.store.screen.ScreenDataStream
import kpt.core.base.store.screen.asScreenStream
import kpt.core.data.security.VaultRepository
import kpt.core.database.security.dao.SecuritySettingsDao
import kpt.core.database.security.dao.VaultDocumentDao
import kpt.core.model.security.DocumentType
import kpt.core.model.security.SecuritySettings
import kpt.core.model.security.VaultDocument
import kpt.core.model.security.VaultSummary
import kpt.core.model.security.vaultSummaryOf
import kpt.core.store.config.AppCacheKeys
import kpt.core.store.config.AppStoreIds
import kpt.core.store.security.impl.SECURITY_SETTINGS_ID
import kpt.core.store.security.impl.toDomain
import org.mobilenativefoundation.store.store5.MutableStore
import org.mobilenativefoundation.store.store5.Store
import org.mobilenativefoundation.store.store5.StoreWriteRequest
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Local-only impl of [VaultRepository] (F9). Documents stream through the vault read store; writes
 * (add / delete / analytics-consent / wipe) flow through the MutableStores. The summary + consent are
 * derived reactive reads. The demo persists document metadata only.
 */
@RepositoryBinding(binds = VaultRepository::class)
internal class VaultRepositoryImpl(
    @FromStore(AppStoreIds.VaultDocuments) private val documentsStore: Store<Unit, List<VaultDocument>>,
    @FromStore(AppStoreIds.VaultDocumentsMutable) private val documentWriteStore: MutableStore<String, VaultDocument>,
    @FromStore(AppStoreIds.SecuritySettingsMutable)
    private val settingsWriteStore: MutableStore<String, SecuritySettings>,
    private val vaultDao: VaultDocumentDao,
    private val settingsDao: SecuritySettingsDao,
) : VaultRepository {

    override fun documents(scope: CoroutineScope): ScreenDataStream<List<VaultDocument>> =
        documentsStore.asScreenStream(
            key = Unit,
            cacheKey = AppCacheKeys.VaultDocuments.LIST,
            scope = scope,
            fetchPolicy = FetchPolicy.CACHE_ONLY,
            isEmpty = { it.isEmpty() },
        )

    override fun summary(): Flow<VaultSummary> =
        vaultDao.observeAll().map { rows -> vaultSummaryOf(rows.map { it.toDomain() }) }

    override fun analyticsConsent(): Flow<Boolean> =
        settingsDao.observe().map { it?.toDomain()?.analyticsConsent ?: false }

    override suspend fun addDocument(title: String, type: DocumentType, sizeBytes: Long, note: String?) {
        val document = VaultDocument(
            id = Uuid.random().toString(),
            title = title,
            type = type,
            sizeBytes = sizeBytes,
            addedAtMs = Clock.System.now().toEpochMilliseconds(),
            note = note,
        )
        documentWriteStore.write(StoreWriteRequest.of<String, VaultDocument, Any>(key = document.id, value = document))
    }

    override suspend fun deleteDocument(id: String) {
        documentWriteStore.clear(id)
    }

    override suspend fun setAnalyticsConsent(enabled: Boolean) {
        settingsWriteStore.write(
            StoreWriteRequest.of<String, SecuritySettings, Any>(
                key = SECURITY_SETTINGS_ID,
                value = SecuritySettings(analyticsConsent = enabled),
            ),
        )
    }

    override suspend fun wipeAllData() {
        vaultDao.getAll().forEach { documentWriteStore.clear(it.id) }
        settingsWriteStore.clear(SECURITY_SETTINGS_ID)
    }

    override suspend fun exportData(): String = buildString {
        appendLine("Money Toolkit — vault export")
        appendLine()
        val documents = vaultDao.getAll().map { it.toDomain() }
        appendLine("Documents: ${documents.size}")
        documents.forEach { appendLine("  ${it.title} · ${it.type.name.lowercase()} · ${it.sizeBytes} bytes") }
    }.trimEnd()
}
