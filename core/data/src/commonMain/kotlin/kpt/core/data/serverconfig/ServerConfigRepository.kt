/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.serverconfig

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kpt.core.base.store.mutation.MutationResult
import kpt.core.base.store.screen.ScreenDataStream
import kpt.core.model.utils.ConnectionTestResult
import kpt.core.model.utils.ServerConfig
import kpt.core.model.utils.ServerInstance

/**
 * The Fineract server configuration, read and written through `core/data` like every other
 * value a screen shows — never by a ViewModel reaching into `core/datastore` itself.
 */
interface ServerConfigRepository {

    /** The server the app ships pointed at — what "Use defaults" restores. Derived from app-profile. */
    val defaultConfig: ServerConfig

    /**
     * The named servers to pick from — Supabase `app_server_config` (this app's rows) through the
     * `serverInstances` store; demo instances carry their published sign-ins.
     */
    fun instancesStream(scope: CoroutineScope): ScreenDataStream<List<ServerInstance>>

    /** Local-only (`CACHE_ONLY`): the configuration is a device preference with no network source. */
    fun serverConfigStream(scope: CoroutineScope): ScreenDataStream<ServerConfig>

    /** Persists [config]; the stream re-emits it. */
    suspend fun updateServerConfig(config: ServerConfig): MutationResult<Unit>

    /**
     * The servers the officer added on this device (D2a "Your servers"), oldest first, as [ServerInstance]s with no
     * demo accounts and their [ServerInstance.testedAtMs]. Local only; no credential is ever stored with them.
     */
    val ownServers: Flow<List<ServerInstance>>

    /** Saves [server] (a new id adds, an existing id edits). Only call after a passing [testConnection]. */
    suspend fun saveOwnServer(server: ServerInstance): MutationResult<Unit>

    /** Deletes the saved server [id] from this device. The caller refuses it for the server in use while signed in. */
    suspend fun deleteOwnServer(id: String): MutationResult<Unit>

    /** Test connection: is a Mifos X server at [config], and does it know its tenant? Sends no credentials. */
    suspend fun testConnection(config: ServerConfig): ConnectionTestResult
}
