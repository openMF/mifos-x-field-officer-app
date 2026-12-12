/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.offlinesync.di

import kpt.core.data.offline.LastSentTracker
import kpt.core.data.offline.OfflineSyncScheduler
import kpt.feature.offlinesync.firstrun.FirstRunViewModel
import kpt.feature.offlinesync.sync.ConflictViewModel
import kpt.feature.offlinesync.sync.DefaultOfflineSyncScheduler
import kpt.feature.offlinesync.sync.SyncDraftsViewModel
import kpt.feature.offlinesync.sync.SyncSheetViewModel
import kpt.feature.offlinesync.ui.OfflineSyncViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Collected by `:cmp-navigation:generateFeatureKoinBindings` — the `di` package is load-bearing. */
val OfflineSyncModule = module {
    // Settings → Offline sync scheduling, routed through the sync/ WorkScheduler façade.
    single<OfflineSyncScheduler> { DefaultOfflineSyncScheduler(workScheduler = get()) }
    viewModel {
        OfflineSyncViewModel(
            repository = get(),
            centers = get(),
            groups = get(),
            clients = get(),
            networkMonitor = get(),
        )
    }
    // First run "Get ready for offline" (D2): shown by the app lock's host after a first sign-in.
    viewModel { FirstRunViewModel(session = get(), clients = get(), offline = get(), network = get()) }
    // D6: the Sync & offline sheet, Sync & drafts and Conflict.
    viewModel {
        SyncSheetViewModel(
            inventory = get(),
            conflicts = get(),
            offline = get(),
            networkMonitor = get(),
            lastSentAtMs = get<LastSentTracker>().lastSentAtMs,
            storage = get(),
        )
    }
    viewModel { SyncDraftsViewModel(inventory = get(), conflicts = get(), networkMonitor = get()) }
    viewModel { params -> ConflictViewModel(conflictId = params.get(), inbox = get(), networkMonitor = get()) }
}
