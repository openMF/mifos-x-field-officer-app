/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.home.dashboard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.Serializable
import kpt.core.base.designsystem.theme.KptTheme
import kpt.core.base.store.screen.ScreenDataStream
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.screen.emptyIfContent
import kpt.core.base.ui.nav.composableWithPushTransitions
import kpt.core.base.ui.screen.RefreshableScreenContent
import kpt.core.data.dashboard.DashboardRepository
import kpt.core.data.session.SessionRepository
import kpt.core.designsystem.fieldofficer.component.AppScaffold
import kpt.core.model.dashboard.DashboardClient
import kpt.core.model.objects.users.User
import kpt.feature.home.generated.resources.Res
import kpt.feature.home.generated.resources.feature_home_dashboard_pending_clients_empty
import kpt.feature.home.generated.resources.feature_home_dashboard_queue_pending_clients
import kpt.feature.home.ui.TestTags
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** The work queue's "Clients pending activation": the office's clients waiting to be activated. */
@Serializable
data object PendingClientsRoute

/** Opens the pending-activation list. */
fun NavController.navigateToPendingClients() = navigate(PendingClientsRoute)

/** The pending-activation list; a row opens the client, whose profile offers Activate (when allowed). */
fun NavGraphBuilder.pendingClientsDestination(onBack: () -> Unit, onClientClick: (Long) -> Unit) {
    composableWithPushTransitions<PendingClientsRoute> {
        PendingClientsScreen(onBack = onBack, onClientClick = onClientClick)
    }
}

/** The office's pending clients — the list behind the Home count, from the same query. */
@OptIn(ExperimentalCoroutinesApi::class)
class PendingClientsViewModel(
    sessionRepository: SessionRepository,
    dashboardRepository: DashboardRepository,
) : ViewModel() {
    private var clients: ScreenDataStream<List<DashboardClient>>? = null

    /** The clients, or empty when none is waiting. */
    val state: StateFlow<ScreenState<List<DashboardClient>>> =
        sessionRepository.sessionStream(viewModelScope).state
            .filterIsInstance<ScreenState.Content<User>>()
            .flatMapLatest { session ->
                dashboardRepository.clientsStream(session.data.officeId, PENDING, viewModelScope)
                    .also { clients = it }
                    .state
            }
            .emptyIfContent { it.isEmpty() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ScreenState.Loading)

    /** Reloads the list after a failure. */
    fun retry() {
        clients?.retry()
    }

    private companion object {
        const val PENDING = "pending"
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

@Composable
internal fun PendingClientsScreen(
    onBack: () -> Unit,
    onClientClick: (Long) -> Unit,
    viewModel: PendingClientsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PendingClientsContent(state, onBack, viewModel::retry, onClientClick)
}

@Composable
internal fun PendingClientsContent(
    state: ScreenState<List<DashboardClient>>,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onClientClick: (Long) -> Unit,
) {
    AppScaffold(
        title = stringResource(Res.string.feature_home_dashboard_queue_pending_clients),
        onBackPressed = onBack,
    ) { padding ->
        RefreshableScreenContent(
            state = state,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize().padding(padding).testTag(TestTags.Home.PENDING_CLIENTS),
            empty = {
                Text(
                    stringResource(Res.string.feature_home_dashboard_pending_clients_empty),
                    modifier = Modifier.fillMaxWidth().padding(KptTheme.spacing.lg),
                    color = KptTheme.colorScheme.onSurfaceVariant,
                )
            },
        ) { clients, _ ->
            LazyColumn(Modifier.fillMaxSize()) {
                items(clients, key = { it.id }) { client ->
                    ClientRow(client) { onClientClick(client.id) }
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun ClientRow(client: DashboardClient, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = KptTheme.spacing.md, vertical = KptTheme.spacing.sm)
            .testTag(TestTags.Home.pendingClientRow(client.id)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs)) {
            Text(client.displayName, style = KptTheme.typography.bodyLarge)
            Text(
                listOfNotNull(client.accountNo, client.officeName).joinToString("  ·  "),
                style = KptTheme.typography.bodySmall,
                color = KptTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
