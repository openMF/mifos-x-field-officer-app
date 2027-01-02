/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.security

import kotlinx.serialization.Serializable

/** The kind of document kept in the vault (F9). */
@Serializable
enum class DocumentType {
    /** A bank or card statement. */
    STATEMENT,

    /** A receipt / invoice. */
    RECEIPT,

    /** Anything else. */
    OTHER,
}

/**
 * A document in the local encrypted vault (F9). The template demo stores METADATA only (the bytes are
 * represented by [sizeBytes]); a fork wires the real secure-storage seam to keep the content.
 */
@Serializable
data class VaultDocument(
    /** Stable id. */
    val id: String,
    /** Display title. */
    val title: String,
    /** The document kind. */
    val type: DocumentType,
    /** Size of the stored bytes. */
    val sizeBytes: Long,
    /** When it was added (epoch ms). */
    val addedAtMs: Long,
    /** Optional free-text note. */
    val note: String?,
)

/** Roll-up of the vault contents — the entry card on the security home (F9). */
@Serializable
data class VaultSummary(
    /** Number of documents. */
    val count: Int,
    /** Total size of all documents. */
    val totalBytes: Long,
)

/** Net-new local security settings (F9) — app-lock/biometric/auto-lock live in the app-lock feature. */
@Serializable
data class SecuritySettings(
    /** Whether the user consented to anonymous analytics. */
    val analyticsConsent: Boolean,
)

/** Fold the vault documents into a [VaultSummary]. Pure. */
fun vaultSummaryOf(documents: List<VaultDocument>): VaultSummary =
    VaultSummary(count = documents.size, totalBytes = documents.sumOf { it.sizeBytes })
