/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.database.security.entity

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import kpt.core.base.database.annotation.DbEntity

/**
 * Single-row security-settings record (F9) — the net-new privacy flags. App-lock / biometric /
 * auto-lock settings live in the app-lock feature's own store, not here (no duplication). Mirrors the
 * net-new fields of [kpt.core.model.security.SecuritySettings].
 */
@DbEntity
@Entity(tableName = "money_security_settings")
data class SecuritySettingsEntity(
    /** Fixed single-row id. */
    @PrimaryKey
    val id: String,
    /** Whether the user consented to anonymous analytics. */
    val analyticsConsent: Boolean,
)
