/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.devtools.impl

import kpt.core.base.data.annotation.RepositoryBinding
import kpt.core.base.network.NetworkConfigRepository
import kpt.core.data.devtools.ServerOption
import kpt.core.data.devtools.ServerSwitcher

/**
 * [ServerSwitcher] over `core-base/network`'s `NetworkConfigRepository` — the runtime-network-config
 * showcase. Only configs of the same kind as the declared main are switchable; selecting one re-targets the
 * `DynamicBaseUrlPlugin` with no client rebuild, which is the whole point of the capability.
 */
@RepositoryBinding(binds = ServerSwitcher::class)
class NetworkConfigServerSwitcher(
    private val repository: NetworkConfigRepository,
) : ServerSwitcher {

    override fun servers(): List<ServerOption> {
        val mainKind = repository.declaredMain?.kind ?: return emptyList()
        val activeId = repository.mainId
        return repository.all()
            .filter { it.kind == mainKind }
            .map { ServerOption(id = it.id, baseUrl = it.baseUrl, active = it.id == activeId) }
    }

    override fun select(id: String) = repository.setMain(id)

    override fun reset() = repository.resetAll()

    override val changed: Boolean
        get() = repository.mainId != repository.declaredMain?.id
}
