/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package cmp.shared.utils

import cmp.navigation.di.KoinModules
import cmp.navigation.privacy.PrivacyConsentApplier
import cmp.navigation.registry.ForkInitializers
import cmp.shared.generated.WorkerKmpAuto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kpt.core.base.common.logging.ReleaseLogPolicy
import kpt.core.base.security.SecureVault
import kpt.core.base.security.VaultState
import kpt.core.base.security.declareReleaseBuild
import kpt.core.base.security.isReleaseBuild
import kpt.core.base.sync.infra.WorkerBootstrap
import kpt.core.base.sync.infra.initSyncNotifier
import org.koin.core.context.loadKoinModules
import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.koinApplication
import org.koin.mp.KoinPlatform

/**
 * The Koin application, configured but not started — what a Compose `KoinApplication` takes and what a test can build
 * in isolation.
 */
fun koinConfiguration() = koinApplication {
    modules(KoinModules.allModules)
}

/**
 * Starts Koin with the app's modules.
 *
 * @param isRelease whether this is a release build; sets the minimum log level before anything logs.
 *   Platforms with a build-time flag pass it (Android `!BuildConfig.DEBUG`, iOS
 *   `!Platform.isDebugBinary`); the default is [isReleaseBuild].
 * @param config extra declarations, e.g. a platform module or a test override.
 */
fun initKoin(isRelease: Boolean = isReleaseBuild(), config: KoinAppDeclaration? = null) {
    // The one place the build type is declared: every later isReleaseBuild() call returns this.
    declareReleaseBuild(isRelease)
    ReleaseLogPolicy.apply(isRelease)
    startKoin {
        config?.invoke(this)
    }
    // Register the app's modules WITHOUT eager-creating the `createdAtStart` singles. `startKoin`
    // eager-creates whatever modules it is handed, and the `@DataProvider(createdAtStart = true)` submit
    // syncers open the encrypted DB (via DatabaseKeyProvider) — so passing the modules to `startKoin` is
    // exactly what crashed a locked app-lock vault at startup, before the lock screen could even show.
    // `loadKoinModules` defaults `createEagerInstances = false`, so the singles are REGISTERED now and
    // CREATED later, once the vault is ready (see [initDatabaseDependentStartup]). The `androidContext` /
    // `androidLogger` the caller sets inside `config` carry no `createdAtStart`, so `startKoin` above
    // eager-creates nothing.
    loadKoinModules(KoinModules.allModules)

    // Privacy consent first: analytics starts OFF (core-base) and only the user's stored choice may turn it
    // on. commonMain, so every platform follows the same consent. Reads preferences, NOT the encrypted
    // Room DB, so it is safe before the vault is unlocked.
    KoinPlatform.getKoin().get<PrivacyConsentApplier>().start()

    // Fork-owned app-startup hooks (analytics, crash reporting, remote-config, …) from the
    // white-label ForkInitializers seam. commonMain, so EVERY platform (Android / iOS / Desktop /
    // Web) runs them once after Koin init — no per-platform app-class edit (S3/S4 heal, T7,
    // epic pure-white-label-store5-network). None of these touch the encrypted DB, so they also run
    // before any unlock. A fork registers hooks in cmp-navigation's ForkInitializers.
    ForkInitializers.runAll()

    // The remaining startup work OPENS THE ENCRYPTED DATABASE, so it is gated on vault readiness.
    initDatabaseDependentStartup()
}

/**
 * Database-dependent eager startup, gated on the [SecureVault] so app-lock no longer crashes the app.
 *
 * `createEagerInstances()` builds the `@DataProvider(createdAtStart = true)` submit syncers + the
 * store-logout purge, and [WorkerBootstrap] schedules the draft-drain workers — all of which open the
 * encrypted Room DB (`DatabaseKeyProvider.key()`). With app-lock on and the vault **Locked** at
 * startup (a credential set but not yet entered), running these during `initKoin` threw
 * `VaultLockedException` BEFORE the lock screen could even show — the app crashed on every relaunch
 * once a passcode was set. The `DatabaseKeyProvider` contract is explicit that the fork "must open the
 * unlock screen first" and not read the DB while locked; this is where the template honours it.
 *
 * - Vault absent (plaintext DB), `NoCredential` (app-lock off / device mode) or already `Unlocked` →
 *   the DB is accessible, so run immediately (unchanged behaviour for the common case).
 * - Vault `Locked` → defer until the first unlock (the `SecurityGate` lock screen drives it), then run
 *   once. `createEagerInstances()` caches, and `WorkerBootstrap` uses an UPDATE policy, so the deferred
 *   run is idempotent.
 */
private fun initDatabaseDependentStartup() {
    val koin = KoinPlatform.getKoin()
    val run = {
        // Create every `createdAtStart` single NOW, explicitly. On the web targets Koin 4.2's startKoin
        // did not: the auth bridge, the store logout purge and every other eager binding silently never
        // ran, so the first request after sign-in went out with no Authorization and got a 403 (measured
        // on mifos-pay's web build, 2026-11-07). Already-created singles are cached, so this is a no-op
        // wherever startKoin did create them.
        koin.createEagerInstances()

        // worker-kmp single-API: ONE commonMain call wires the workers on EVERY platform (Android / iOS /
        // Desktop / Web). Worker set aggregated cross-module (worker-kmp 4.0.16): DataSyncWorker +
        // DraftDrainWorker (core/sync), NotificationWorker (core-base/sync), plus any @WorkerKmpWorker in
        // the fork seam. Adding a worker needs no edit here.
        WorkerKmpAuto.install()

        // Declarative periodic scheduling: auto-schedule every worker carrying an `every:<dur>` tag.
        // Idempotent (UPDATE policy), so safe on every launch.
        koin.get<WorkerBootstrap>().start()

        // KMPNotifier one-time setup — NotificationWorker posts local notifications through
        // NotifierManager.getLocalNotifier() (all worker code lives in sync/).
        initSyncNotifier()
    }

    gateOnVaultReady(
        vaultState = koin.getOrNull<SecureVault>()?.state,
        scope = CoroutineScope(Dispatchers.Default + SupervisorJob()),
        run = run,
    )
}

/**
 * Runs [run] as soon as the encrypted database is openable: immediately when there is no credential
 * vault ([vaultState] is null, [VaultState.NoCredential] or [VaultState.Unlocked]), otherwise AFTER the
 * vault's first transition out of [VaultState.Locked] (the lock screen drives that unlock).
 *
 * Extracted and `internal` so the app-lock deferral is unit-tested without a live Koin graph. [run] may
 * fire once, so callers must be idempotent.
 */
internal fun gateOnVaultReady(
    vaultState: StateFlow<VaultState>?,
    scope: CoroutineScope,
    run: () -> Unit,
) {
    if (vaultState == null || vaultState.value !is VaultState.Locked) {
        run()
    } else {
        // A credential vault is locked: defer every DB read until the user unlocks.
        scope.launch {
            vaultState.first { it !is VaultState.Locked }
            run()
        }
    }
}
