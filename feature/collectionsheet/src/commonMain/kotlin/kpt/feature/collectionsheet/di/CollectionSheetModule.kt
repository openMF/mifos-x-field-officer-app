/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.collectionsheet.di

import kpt.core.data.collectionsheet.COLLECTION_RUN_OUTBOX_QUALIFIER
import kpt.feature.collectionsheet.ui.run.CollectionRunViewModel
import kpt.feature.collectionsheet.ui.today.CollectTodayViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** Collected by `:cmp-navigation:generateFeatureKoinBindings` — the `di` package is load-bearing. */
val CollectionSheetModule = module {
    // Explicit rather than `viewModelOf`: the collection outbox is QUALIFIER-scoped — an unqualified
    // `get()` would hand these view models another form's outbox (see `OutboxQualifiers`).
    viewModel {
        CollectTodayViewModel(
            sessionRepository = get(),
            dashboardRepository = get(),
            sheets = get(),
            centers = get(),
            accessControl = get(),
            outbox = get(qualifier = named(COLLECTION_RUN_OUTBOX_QUALIFIER)),
            offices = get(),
            staff = get(),
            commands = get(),
        )
    }
    viewModel { params ->
        CollectionRunViewModel(
            args = params.get(),
            sheets = get(),
            commands = get(),
            outbox = get(qualifier = named(COLLECTION_RUN_OUTBOX_QUALIFIER)),
            accessControl = get(),
            dashboard = get(),
        )
    }
}
