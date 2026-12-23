/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.serverconfig.impl

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kpt.core.base.data.annotation.FromStore
import kpt.core.base.data.annotation.RepositoryBinding
import kpt.core.base.network.NetworkConfigRepository
import kpt.core.base.store.mutation.MutationGateway
import kpt.core.base.store.screen.FetchPolicy
import kpt.core.base.store.screen.ScreenDataStream
import kpt.core.base.store.screen.asScreenStream
import kpt.core.data.serverconfig.ServerConfigRepository
import kpt.core.database.serverconfig.dao.OwnServerDao
import kpt.core.database.serverconfig.entity.OwnServerEntity
import kpt.core.model.utils.ConnectionTestResult
import kpt.core.model.utils.ServerConfig
import kpt.core.model.utils.ServerInstance
import kpt.core.model.utils.baseUrl
import kpt.core.network.mifos.server.AppServerConfig
import kpt.core.network.mifos.server.ServerProbe
import kpt.core.network.mifos.server.networkHeaders
import kpt.core.store.config.AppCacheKeys
import kpt.core.store.config.AppStoreIds
import org.mobilenativefoundation.store.store5.Store

@RepositoryBinding(binds = ServerConfigRepository::class)
internal class ServerConfigRepositoryImpl(
    private val gateway: MutationGateway,
    private val networkConfigs: NetworkConfigRepository,
    @FromStore(AppStoreIds.ServerConfig) private val store: Store<Unit, ServerConfig>,
    @FromStore(AppStoreIds.ServerInstances) private val instancesStore: Store<Unit, List<ServerInstance>>,
    private val ownServerDao: OwnServerDao,
    private val probe: ServerProbe,
) : ServerConfigRepository {

    override val defaultConfig: ServerConfig = AppServerConfig.DEFAULT

    // Store-backed like every other read: cached instances render at once, the remote list refreshes
    // behind them, and with nothing cached the screen shows its loading state until the fetch lands.
    override fun instancesStream(scope: CoroutineScope): ScreenDataStream<List<ServerInstance>> =
        instancesStore.asScreenStream(
            key = Unit,
            cacheKey = AppCacheKeys.ServerInstances.KEY,
            scope = scope,
            isEmpty = { it.isEmpty() },
        )

    override fun serverConfigStream(scope: CoroutineScope): ScreenDataStream<ServerConfig> =
        store.asScreenStream(
            key = Unit,
            cacheKey = AppCacheKeys.ServerConfig.KEY,
            scope = scope,
            fetchPolicy = FetchPolicy.CACHE_ONLY,
        )

    // Through the gateway's local-mutation door, as `AuthCommandRepository.resumeStoredSession` is.
    // The write edits the MAIN runtime network config (core-base) — persisted there, applied to the
    // very next request, and re-emitted to the store's reader, so the stream follows on its own.
    override suspend fun updateServerConfig(config: ServerConfig) =
        gateway.localMutation(table = TABLE) {
            val main = requireNotNull(networkConfigs.mainId) { "app-profile marks no main access point" }
            networkConfigs.update(main, baseUrl = config.baseUrl(), headers = config.networkHeaders())
        }

    override val ownServers: Flow<List<ServerInstance>> =
        ownServerDao.observeAll().map { rows -> rows.map { it.toModel() } }

    // Device state like the server preference: the same local-mutation door, no outbox, no sync.
    override suspend fun saveOwnServer(server: ServerInstance) =
        gateway.localMutation(table = OWN_SERVERS) { ownServerDao.upsert(server.toEntity()) }

    override suspend fun deleteOwnServer(id: String) =
        gateway.localMutation(table = OWN_SERVERS) { ownServerDao.delete(id) }

    override suspend fun testConnection(config: ServerConfig): ConnectionTestResult = probe.test(config)

    private companion object {
        const val TABLE = "server_config"
        const val OWN_SERVERS = "own_servers"
    }
}

internal fun OwnServerEntity.toModel() = ServerInstance(
    id = id,
    name = name,
    config = ServerConfig(protocol = protocol, endPoint = endPoint, apiPath = apiPath, port = port, tenant = tenant),
    testedAtMs = testedAtMs,
)

internal fun ServerInstance.toEntity() = OwnServerEntity(
    id = id,
    name = name.trim(),
    protocol = config.protocol,
    endPoint = config.endPoint.trim(),
    apiPath = config.apiPath.trim(),
    port = config.port.trim(),
    tenant = config.tenant.trim(),
    testedAtMs = requireNotNull(testedAtMs) { "an own server is saved only after a passing connection test" },
)
