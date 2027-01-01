/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.sync

import kpt.core.base.data.infra.Syncable
import kpt.core.base.data.infra.Synchronizer
import org.koin.core.context.stopKoin
import org.koin.dsl.binds
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Proves the Koin contract that `DataSyncWorker`'s runtime discovery relies on: a repository bound under
 * its own interface but ALSO `binds`-ed to `Syncable` — exactly the shape `data-ksp` emits for
 * `@RepositoryBinding(alsoBinds = [Syncable::class])` — is returned by `getAll<Syncable>()`, and the
 * stripped-demo case (no `Syncable` bound at all) yields an empty discovery so the worker is a no-op
 * success. This is the empirical settle of "does Koin `getAll<T>()` resolve secondary `binds` types" for
 * the pinned Koin version, not an assumption.
 */
class SyncableKoinDiscoveryTest {

    private interface DemoRepo

    private class DemoRepoImpl : DemoRepo, Syncable {
        var synced: Boolean = false
        override suspend fun syncWith(synchronizer: Synchronizer): Boolean {
            synced = true
            return true
        }
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun syncable_bound_via_binds_is_discovered_by_getAll() {
        // Mirrors the generated binding: single<DemoRepo> { … }.binds(arrayOf(Syncable::class)).
        val koin = koinApplication {
            modules(
                module {
                    single<DemoRepo> { DemoRepoImpl() }.binds(arrayOf(Syncable::class))
                },
            )
        }.koin

        val syncables = koin.getAll<Syncable>()
        assertEquals(
            expected = 1,
            actual = syncables.size,
            message = "getAll<Syncable>() must find the .binds(Syncable::class) single",
        )
        // The SAME instance is resolvable under its primary interface too — one single, two types.
        assertTrue(koin.get<DemoRepo>() is Syncable)
    }

    @Test
    fun no_syncable_bound_yields_empty_discovery() {
        // The stripped-demo reality: the Syncable package is gone, so nothing is bound as Syncable.
        val koin = koinApplication {
            modules(module { single { "unrelated-binding" } })
        }.koin

        assertTrue(
            koin.getAll<Syncable>().isEmpty(),
            "with no Syncable bound, discovery is empty → DataSyncWorker is a no-op success",
        )
    }
}
