/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.database.serverconfig.entity

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import kpt.core.base.database.annotation.DbEntity

/**
 * A Mifos X server the officer added on this device (D2a "Your servers", api.yaml#local_writes saveOwnServer).
 *
 * Device state, not server state: no outbox, no sync. There is deliberately NO password, username or token column — a
 * server is an address and a tenant; credentials are typed at sign-in and never stored with it.
 */
@DbEntity
@Entity(tableName = "own_servers")
data class OwnServerEntity(
    /** A UUID generated when the server is first saved; editing keeps it. */
    @PrimaryKey val id: String,
    /** The officer's label for the server, e.g. "Banco Arin (staging)". */
    val name: String,
    /** "https://" or "http://". */
    val protocol: String,
    /** The host, e.g. "fineract.bancoarin.mx". */
    val endPoint: String,
    /** The API path with leading and trailing slashes, e.g. "/fineract-provider/api/v1/". */
    val apiPath: String,
    /** The port, e.g. "443". */
    val port: String,
    /** The Fineract tenant identifier. */
    val tenant: String,
    /** When the last passing connection test ran, in epoch milliseconds — "Tested today, 09:40". */
    val testedAtMs: Long,
)
