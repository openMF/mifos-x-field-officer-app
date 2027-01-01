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

import kpt.core.database.security.entity.SecuritySettingsEntity
import kpt.core.database.security.entity.VaultDocumentEntity
import kpt.core.model.security.SecuritySettings
import kpt.core.model.security.VaultDocument

/** Entity → domain for a vault document (F9). */
fun VaultDocumentEntity.toDomain(): VaultDocument = VaultDocument(
    id = id,
    title = title,
    type = type,
    sizeBytes = sizeBytes,
    addedAtMs = addedAtMs,
    note = note,
)

/** Domain → entity for a vault document (F9). */
fun VaultDocument.toEntity(): VaultDocumentEntity = VaultDocumentEntity(
    id = id,
    title = title,
    type = type,
    sizeBytes = sizeBytes,
    addedAtMs = addedAtMs,
    note = note,
)

/** Entity → domain for the security settings (F9). */
fun SecuritySettingsEntity.toDomain(): SecuritySettings = SecuritySettings(analyticsConsent = analyticsConsent)

/** Domain → entity for the security settings (F9), under the fixed single-row id. */
fun SecuritySettings.toEntity(id: String): SecuritySettingsEntity =
    SecuritySettingsEntity(id = id, analyticsConsent = analyticsConsent)
