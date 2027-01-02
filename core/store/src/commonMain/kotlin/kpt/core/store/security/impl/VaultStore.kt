/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.security.impl

import kotlinx.coroutines.flow.map
import kpt.core.base.store.annotation.CacheKey
import kpt.core.base.store.annotation.StoreProvider
import kpt.core.base.store.infra.StoreFactory
import kpt.core.database.security.dao.SecuritySettingsDao
import kpt.core.database.security.dao.VaultDocumentDao
import kpt.core.model.security.SecuritySettings
import kpt.core.model.security.VaultDocument
import org.mobilenativefoundation.store.store5.MutableStore
import org.mobilenativefoundation.store.store5.SourceOfTruth
import org.mobilenativefoundation.store.store5.Store

/** Offline-only read [Store] for the whole document vault (F9). OFFLINE_LOCAL_ONLY. */
@StoreProvider(id = "vaultDocuments")
@CacheKey(name = "LIST", key = "vaultDocuments")
fun provideVaultDocumentsStore(dao: VaultDocumentDao): Store<Unit, List<VaultDocument>> =
    StoreFactory.createOfflineStore(
        sourceOfTruth = SourceOfTruth.of(
            reader = { _: Unit -> dao.observeAll().map { rows -> rows.map { it.toDomain() } } },
            writer = { _: Unit, items: List<VaultDocument> -> items.forEach { dao.upsert(it.toEntity()) } },
            delete = { _: Unit -> dao.clear() },
            deleteAll = { dao.clear() },
        ),
    )

/** Per-item WRITE store for vault documents (F9) — add / delete flow through `store.write` / `store.clear`. */
@StoreProvider(id = "vaultDocumentsMutable", logout = false)
fun provideVaultDocumentWriteStore(dao: VaultDocumentDao): MutableStore<String, VaultDocument> =
    StoreFactory.createOfflineMutableStore(
        sourceOfTruth = SourceOfTruth.of(
            reader = { id: String -> dao.observeById(id).map { it?.toDomain() } },
            writer = { _: String, item: VaultDocument -> dao.upsert(item.toEntity()) },
            delete = { id: String -> dao.deleteById(id) },
            deleteAll = { dao.clear() },
        ),
    )

/**
 * Per-item WRITE store for the single-row security settings (F9). The analytics-consent toggle flows
 * through `store.write`, keyed by the fixed [SECURITY_SETTINGS_ID].
 */
@StoreProvider(id = "securitySettingsMutable", logout = false)
fun provideSecuritySettingsWriteStore(dao: SecuritySettingsDao): MutableStore<String, SecuritySettings> =
    StoreFactory.createOfflineMutableStore(
        sourceOfTruth = SourceOfTruth.of(
            reader = { _: String -> dao.observe().map { it?.toDomain() } },
            writer = { id: String, item: SecuritySettings -> dao.upsert(item.toEntity(id)) },
            delete = { _: String -> dao.clear() },
            deleteAll = { dao.clear() },
        ),
    )

/**
 * Paired read [Store] for the security settings — carries the logout purge for the settings row.
 * [provideSecuritySettingsWriteStore] opts out (Store5 cannot register a `MutableStore`); this
 * registered read store over the same [SecuritySettingsDao] wipes the row on sign-out.
 */
@StoreProvider(id = "securitySettings")
fun provideSecuritySettingsReadStore(dao: SecuritySettingsDao): Store<String, SecuritySettings> =
    StoreFactory.createOfflineStore(
        sourceOfTruth = SourceOfTruth.of(
            reader = { _: String -> dao.observe().map { it?.toDomain() } },
            writer = { _: String, _: SecuritySettings -> },
            delete = { _: String -> dao.clear() },
            deleteAll = { dao.clear() },
        ),
    )

/** The fixed single-row id for the security-settings record. */
const val SECURITY_SETTINGS_ID: String = "security-settings"
