/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.datastore.di

import com.russhwolf.settings.Settings
import kpt.core.base.common.manager.DispatcherManager
import kpt.core.datastore.applock.AppLockStore
import kpt.core.datastore.applock.SettingsAppLockStore
import kpt.core.datastore.collect.CollectionLogStore
import kpt.core.datastore.collect.SettingsCollectionLogStore
import kpt.core.datastore.documents.DocumentListPreferencesStore
import kpt.core.datastore.documents.SettingsDocumentListPreferencesStore
import kpt.core.datastore.offline.LastSentStore
import kpt.core.datastore.offline.OfflineSyncSettingsStore
import kpt.core.datastore.offline.SettingsLastSentStore
import kpt.core.datastore.offline.SettingsOfflineSyncSettingsStore
import kpt.core.datastore.prefs.ForkPreferencesRepository
import kpt.core.datastore.prefs.ForkPreferencesRepositoryImpl
import kpt.core.datastore.prefs.UserPreferencesRepository
import kpt.core.datastore.search.RecentSearchStore
import kpt.core.datastore.search.SettingsRecentSearchStore
import org.koin.core.qualifier.named
import org.koin.dsl.module

/**
 * THE FORK'S datastore DI seam. Empty on the neutral template — this is yours to fill.
 *
 * `DatastoreModule` beside it is `owner: template` and FULL-COPIES on a sync, so a binding added
 * there is replaced on the next adopt. This file is `owner: fork` and is never copied.
 *
 * Binds [ForkPreferencesRepository] — the fork's preferences, extending the framework's. The
 * delegate is the template's own implementation, bound by `DatastoreModule`, so every framework
 * preference is available through this one type without re-implementing any of them.
 */
val ForkDatastoreModule = module {
    single<ForkPreferencesRepository> {
        ForkPreferencesRepositoryImpl(
            delegate = get<UserPreferencesRepository>(),
            // The SAME instances the framework's impl uses — an ownership boundary, not a second
            // store. Namespace fork keys so they cannot collide with a future framework preference.
            plainSettings = get<Settings>(named("plain")),
            secureSettings = get<Settings>(named("secure")),
            dispatcher = get<DispatcherManager>(),
        )
    }
    single<OfflineSyncSettingsStore> { SettingsOfflineSyncSettingsStore(plainSettings = get<Settings>(named("plain"))) }
    single<LastSentStore> { SettingsLastSentStore(plainSettings = get<Settings>(named("plain"))) }
    single<AppLockStore> {
        SettingsAppLockStore(
            plainSettings = get<Settings>(named("plain")),
            secureSettings = get<Settings>(named("secure")),
        )
    }
    single<RecentSearchStore> { SettingsRecentSearchStore(plainSettings = get<Settings>(named("plain"))) }
    single<CollectionLogStore> { SettingsCollectionLogStore(plainSettings = get<Settings>(named("plain"))) }
    single<DocumentListPreferencesStore> {
        SettingsDocumentListPreferencesStore(plainSettings = get<Settings>(named("plain")))
    }
}
