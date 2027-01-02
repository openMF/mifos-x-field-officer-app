/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.security

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kpt.core.base.store.screen.ScreenDataStream
import kpt.core.model.security.DocumentType
import kpt.core.model.security.VaultDocument
import kpt.core.model.security.VaultSummary

/**
 * The local document vault + net-new privacy settings (F9) — purely local (OFFLINE_LOCAL_ONLY). App
 * lock / biometric / auto-lock are NOT here; they live in the app-lock feature, which this feature
 * links to rather than duplicating.
 *
 * The demo stores document METADATA only; a fork wires the platform secure-storage seam to keep bytes.
 */
interface VaultRepository {

    /** The document list (the vault screen). */
    fun documents(scope: CoroutineScope): ScreenDataStream<List<VaultDocument>>

    /** The vault roll-up (count + total size) for the security-home entry card. */
    fun summary(): Flow<VaultSummary>

    /** The analytics-consent flag. */
    fun analyticsConsent(): Flow<Boolean>

    /** Add a document (metadata) via the MutableStore. */
    suspend fun addDocument(title: String, type: DocumentType, sizeBytes: Long, note: String?)

    /** Delete one document. */
    suspend fun deleteDocument(id: String)

    /** Set the analytics-consent flag. */
    suspend fun setAnalyticsConsent(enabled: Boolean)

    /** Wipe all local vault data + settings (the destructive data-wipe action). */
    suspend fun wipeAllData()

    /** A plain-text export of the vault contents, for the platform share sheet. */
    suspend fun exportData(): String
}
