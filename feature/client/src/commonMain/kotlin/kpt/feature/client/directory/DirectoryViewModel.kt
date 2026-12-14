/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.client.directory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kpt.core.base.data.infra.NetworkMonitor
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.screen.mapContent
import kpt.core.data.center.CenterRepository
import kpt.core.data.client.ClientRepository
import kpt.core.data.group.GroupRepository
import kpt.core.model.center.Center
import kpt.core.model.client.Client
import kpt.core.model.group.Group
import kpt.core.ui.portfolio.RecordStatus
import kpt.core.ui.portfolio.StatusFilter
import kpt.core.ui.portfolio.initialsOf
import kpt.core.ui.portfolio.recordStatusOf

/**
 * The three directory tabs — Clients, Groups, Centres.
 *
 * Each tab is one entity's full offline roster (the stores walk every page), mapped to the shared
 * [DirectoryEntry] and sorted A–Z by name so the fast-scroll rail can address every section. A plain
 * [ViewModel]: navigation is the screen's callbacks, so there is no MVI action/event surface here —
 * only the three streams, the online flag, and per-tab retry / refresh.
 */
internal class DirectoryViewModel(
    clientRepository: ClientRepository,
    groupRepository: GroupRepository,
    centerRepository: CenterRepository,
    networkMonitor: NetworkMonitor,
    private val uiState: DirectoryUiState,
) : ViewModel() {

    private val clientStream = clientRepository.clientsStream(viewModelScope)
    private val groupStream = groupRepository.groupsStream(viewModelScope)
    private val centerStream = centerRepository.centersStream(viewModelScope)

    /** Clients A–Z — the only tab whose rows carry a phone (the Call action). */
    val clients: StateFlow<ScreenState<List<DirectoryEntry>>> =
        clientStream.state.mapContent { list, _ -> list.map { it.toEntry() }.sortedByName() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(TIMEOUT_MS), ScreenState.Loading)

    /** Groups A–Z (read-only in R1). */
    val groups: StateFlow<ScreenState<List<DirectoryEntry>>> =
        groupStream.state.mapContent { list, _ -> list.map { it.toEntry() }.sortedByName() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(TIMEOUT_MS), ScreenState.Loading)

    /** Centres A–Z (read-only in R1). */
    val centres: StateFlow<ScreenState<List<DirectoryEntry>>> =
        centerStream.state.mapContent { list, _ -> list.map { it.toEntry() }.sortedByName() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(TIMEOUT_MS), ScreenState.Loading)

    /** False while offline: the rows are the copy saved on the device, and Create is hidden. */
    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(TIMEOUT_MS), true)

    // Filter / tab / scroll live in [DirectoryUiState] (a Koin single), not here, so they survive the
    // Clients tab's nav entry being torn down and rebuilt across bottom-nav switches — a ViewModel on the
    // tab entry is cleared on that teardown, which is exactly what reset the directory before.

    /** The status filter the toolbar's tune sheet last chose; retained across tab switches. */
    val statusFilter: StateFlow<StatusFilter> = uiState.statusFilter.asStateFlow()

    /** The active scope tab index (into the visible tabs); retained across tab switches. */
    val selectedTab: StateFlow<Int> = uiState.selectedTab.asStateFlow()

    /** The roster's saved scroll position (first-visible index to pixel offset), restored on return. */
    val savedScroll: Pair<Int, Int> get() = uiState.scrollIndex to uiState.scrollOffset

    /** Apply a status filter (All / Active / Pending / Closed). */
    fun setStatusFilter(filter: StatusFilter) {
        uiState.statusFilter.value = filter
    }

    /** Remember the scope tab the officer paged to. */
    fun setSelectedTab(index: Int) {
        uiState.selectedTab.value = index
    }

    /** Remember the roster scroll position so returning to Clients lands where the officer left it. */
    fun saveScroll(index: Int, offset: Int) {
        uiState.scrollIndex = index
        uiState.scrollOffset = offset
    }

    /** Re-run the read for a tab. */
    fun retry(tab: DirectoryTab) = streamFor(tab).retry()

    /** Pull-to-refresh for a tab: a forced fetch. */
    fun refresh(tab: DirectoryTab) = streamFor(tab).refresh(forceFresh = true)

    private fun streamFor(tab: DirectoryTab) = when (tab) {
        DirectoryTab.Clients -> clientStream
        DirectoryTab.Groups -> groupStream
        DirectoryTab.Centres -> centerStream
    }

    private companion object {
        const val TIMEOUT_MS = 5_000L
    }
}

/** The three scope tabs of the directory. */
enum class DirectoryTab {
    /** The clients roster. */
    Clients,

    /** The groups roster (read-only in R1). */
    Groups,

    /** The centres roster (read-only in R1). */
    Centres,
}

/**
 * One directory row, derived from the list response alone — the common shape of a client, group or
 * centre. [phone] is non-null only for a client that has a mobile on file; it drives the Call action.
 */
data class DirectoryEntry(
    /** The record's server id — what a row tap opens. */
    val id: Int,
    /** The display name, used for both the title and the A–Z section. */
    val name: String,
    /** Lifecycle state for the status indicator and the avatar tint. */
    val status: RecordStatus,
    /** The server's own status label, shown only for [RecordStatus.Other]. */
    val statusLabel: String?,
    /** The muted "account · office" caption line. */
    val subtitle: String,
    /** Two-letter avatar initials. */
    val initials: String,
    /** The mobile number, or null — non-null shows the Call button instead of a chevron. */
    val phone: String?,
) {
    /** The A–Z section letter: the name's first letter, else '#' for names that do not start with one. */
    val sectionLetter: Char get() = name.trim().firstOrNull()?.takeIf { it.isLetter() }?.uppercaseChar() ?: '#'
}

private fun List<DirectoryEntry>.sortedByName(): List<DirectoryEntry> = sortedBy { it.name.lowercase() }

private fun subtitleOf(accountNo: String?, officeName: String?): String =
    listOfNotNull(accountNo?.takeIf { it.isNotBlank() }, officeName?.takeIf { it.isNotBlank() })
        .joinToString(" · ")

private fun Client.toEntry() = DirectoryEntry(
    id = id,
    name = displayName.orEmpty(),
    status = recordStatusOf(status?.code),
    statusLabel = status?.value,
    subtitle = subtitleOf(accountNo, officeName),
    initials = initialsOf(firstname, lastname, displayName),
    phone = mobileNo?.takeIf { it.isNotBlank() },
)

private fun Group.toEntry() = DirectoryEntry(
    id = id ?: 0,
    name = name.orEmpty(),
    status = recordStatusOf(status?.code),
    statusLabel = status?.value,
    subtitle = subtitleOf(accountNo, officeName),
    initials = initialsOf(null, null, name),
    phone = null,
)

private fun Center.toEntry() = DirectoryEntry(
    id = id ?: 0,
    name = name.orEmpty(),
    status = recordStatusOf(status?.code),
    statusLabel = status?.value,
    subtitle = subtitleOf(accountNo, officeName),
    initials = initialsOf(null, null, name),
    phone = null,
)
