/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package cmp.navigation.rootnav

import cmp.navigation.applock.AppLockRoute
import cmp.navigation.testing.FakeUserDataRepository
import cmp.navigation.testing.defaultUserData
import cmp.navigation.testing.testVault
import cmp.navigation.utils.toObjectNavigationRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kpt.core.base.security.SecureVault
import kpt.core.model.config.AppSecurityConfig
import kpt.core.model.user.UserData
import kpt.feature.onboarding.OnboardingRoute
import kpt.feature.signin.SignInRoute
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Locks the [RootNavViewModel] gate ordering.
 *
 * This ViewModel decides, on every user-data or vault emission, whether the app shows onboarding, the
 * auth screen, the lock screen, or the authenticated graph. The `when` is ORDERED and the order IS the
 * policy — each branch is asserted with the LATER branches' conditions also satisfied, so a reordering
 * cannot pass.
 *
 * Since KMPPT-106 the lock is the VAULT's state, not a preference flag: `UserData.isUnlocked == true`
 * must not open a locked vault, because a flag can say "unlocked" while the data key is not in memory.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RootNavViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.drain() {
        repeat(3) {
            runCurrent()
            advanceUntilIdle()
        }
    }

    /** A vault holding a credential, locked — what a cold start with app lock on looks like. */
    private suspend fun lockedVault(): SecureVault = testVault().apply {
        setCredential("2580")
        lock()
    }

    @Test
    fun startsOnSplashBeforeAnyUserDataArrives() = runTest(dispatcher) {
        val vm = RootNavViewModel(FakeUserDataRepository(), testVault())

        assertEquals(RootNavState.Splash, vm.stateFlow.value)
    }

    @Test
    fun firstTimeUserOutranksEveryOtherGate() = runTest(dispatcher) {
        // Authenticated + vault locked — everything that would otherwise route elsewhere. Onboarding wins.
        val repo = FakeUserDataRepository(defaultUserData(firstTimeUser = true))
        val vm = RootNavViewModel(repo, lockedVault())
        drain()

        assertEquals(RootNavState.ShowOnboarding, vm.stateFlow.value)
    }

    @Test
    fun unauthenticatedUserGoesToAuthEvenWhenTheVaultIsLocked() = runTest(dispatcher) {
        val repo = FakeUserDataRepository(defaultUserData(isAuthenticated = false))
        val vm = RootNavViewModel(repo, lockedVault())
        drain()

        assertEquals(RootNavState.Auth, vm.stateFlow.value)
    }

    @Test
    fun aLockedVaultLocksTheAppEvenWhenThePreferenceSaysUnlocked() = runTest(dispatcher) {
        // The security-relevant case: the old gate trusted `isUnlocked`. A locked vault must win over it.
        val repo = FakeUserDataRepository(defaultUserData(isUnlocked = true))
        val vm = RootNavViewModel(repo, lockedVault())
        drain()

        assertEquals(RootNavState.UserLocked, vm.stateFlow.value)
    }

    @Test
    fun appLockOnWithoutAPasscodeShowsTheLockScreenToCreateOne() = runTest(dispatcher) {
        // Passcode lock is on (defaultUserData) but the vault has no credential yet.
        val repo = FakeUserDataRepository(defaultUserData(passcode = "", isUnlocked = true))
        val vm = RootNavViewModel(repo, testVault())
        drain()

        assertEquals(RootNavState.UserLocked, vm.stateFlow.value)
    }

    @Test
    fun noPasscodeWithPasscodeLockOffIsNotLocked() = runTest(dispatcher) {
        // A fresh install: no credential and lock off. It must reach the app, not stall on a lock screen.
        val repo = FakeUserDataRepository(
            defaultUserData(passcode = "", isUnlocked = true).copy(isPasscodeEnabled = false),
        )
        val vm = RootNavViewModel(repo, testVault())
        drain()

        assertEquals(RootNavState.UserUnlocked("user-1"), vm.stateFlow.value)
    }

    @Test
    fun anUnlockedVaultReachesTheAuthenticatedGraphCarryingTheUserId() = runTest(dispatcher) {
        val vault = testVault().apply { setCredential("2580") }
        val repo = FakeUserDataRepository(defaultUserData(activeUserId = "user-42"))
        val vm = RootNavViewModel(repo, vault)
        drain()

        assertEquals(RootNavState.UserUnlocked("user-42"), vm.stateFlow.value)
    }

    @Test
    fun reEvaluatesWhenTheVaultLocksAndUnlocks() = runTest(dispatcher) {
        // Locking is not a one-shot decision at startup: the session timeout locks the vault mid-session,
        // and the authenticated UI must leave the screen.
        val vault = testVault().apply { setCredential("2580") }
        val vm = RootNavViewModel(FakeUserDataRepository(defaultUserData(activeUserId = "user-7")), vault)
        drain()
        assertEquals(RootNavState.UserUnlocked("user-7"), vm.stateFlow.value)

        vault.lock()
        drain()
        assertEquals(RootNavState.UserLocked, vm.stateFlow.value)

        vault.unlock("2580")
        drain()
        assertEquals(RootNavState.UserUnlocked("user-7"), vm.stateFlow.value)
    }

    /**
     * Every [RootNavState] must map to a real route OBJECT.
     *
     * Before S1, `Auth`, `ShowOnboarding` and `UserLocked` mapped to the empty STRING — three of five
     * states were unreachable dead ends, and since `RootNavViewModel` checks `firstTimeUser` first, a
     * fresh install was stranded on `ShowOnboarding` before it could even reach sign-in.
     *
     * Asserting "not a String" rather than "not empty" is deliberate: the caller feeds this to
     * `toObjectNavigationRoute()`, which is `<T : Any> T.() -> String` over the KClass serializer, so
     * a `""` target silently became the route string `"kotlin.String"` instead of staying empty. A
     * String here is the defect, whatever its content.
     */
    @Test
    fun everyRootStateMapsToARouteObjectNotAPlaceholderString() {
        val states = listOf(
            RootNavState.Splash,
            RootNavState.ShowOnboarding,
            RootNavState.Auth,
            RootNavState.UserLocked,
            RootNavState.UserUnlocked(activeUserId = "u1"),
        )
        val deadEnds = states.filter { rootTargetRoute(it) is String }
        assertEquals(emptyList(), deadEnds, "states mapped to a String are unrouted dead ends")
    }

    /**
     * A route with arguments (SignInRoute(reason)) registers its destination with an argument template. The
     * already-at-target guard compares route NAMES, or it never matches on sign-in and re-navigates on every re-entry.
     */
    @Test
    fun theAlreadyThereGuardComparesRouteNamesWithoutArguments() {
        val target = SignInRoute().toObjectNavigationRoute()
        assertEquals(target, routeName("$target?reason={reason}"))
        assertEquals(target, routeName(target))
        assertEquals(null, routeName(null))
    }

    /** Signed out and locked land on sign-in, exactly as `6b66e8a43:RootNavScreen.kt` did. */
    @Test
    fun unauthenticatedStatesRouteToLogin() {
        // Auth lands on the fork's backend sign-in; UserLocked on the template's passcode app lock
        // (KMPPT-106, adopted in the e6216d10 sync). Both are real route objects, never a String.
        val auth = rootTargetRoute(RootNavState.Auth)
        val locked = rootTargetRoute(RootNavState.UserLocked)
        assertEquals(SignInRoute(), auth)
        assertEquals(AppLockRoute, locked)
        assertTrue(auth !is String)
        assertTrue(locked !is String)
    }

    /**
     * A first run routes to onboarding (2026-11-05), not straight to sign-in. Before `feature/onboarding` existed
     * this state fell through to sign-in, and the privacy-consent question was never asked.
     */
    @Test
    fun firstRunRoutesToOnboarding() {
        assertEquals(OnboardingRoute, rootTargetRoute(RootNavState.ShowOnboarding))
    }

    /**
     * A FRESH INSTALL must land on sign-in, not inside the app.
     *
     * `UserData.DEFAULT` shipped `isAuthenticated = true` — correct for the kmp-project-template,
     * whose demo has no sign-in, and wrong for this fork. With it, the gate read
     * `firstTimeUser=false -> isAuthenticated=true -> passcode non-empty -> isUnlocked=true` and a
     * brand-new install entered the authenticated graph with no credentials. Confirmed on a physical
     * device: the fresh install rendered the empty Home shell and sign-in was unreachable.
     *
     * Asserted against `UserData.DEFAULT` itself rather than a hand-built fixture — a fixture would
     * keep passing if the shipped default regressed, which is the only thing this test is for.
     */
    @Test
    fun aFreshInstallDefaultIsNotAuthenticated() = runTest(dispatcher) {
        // This fork ships onboarding (app.yaml#security.first_run_onboarding), so a fresh install shows it first.
        val freshInstall = RootNavViewModel(FakeUserDataRepository(UserData.DEFAULT), testVault())
        advanceUntilIdle()
        assertEquals(
            if (AppSecurityConfig.FIRST_RUN_ONBOARDING) RootNavState.ShowOnboarding else RootNavState.Auth,
            freshInstall.stateFlow.value,
            "a fresh install must reach onboarding or sign-in, never the authenticated graph",
        )

        // Once onboarding is finished, the same default must land on sign-in.
        val onboarded = RootNavViewModel(
            FakeUserDataRepository(UserData.DEFAULT.copy(firstTimeUser = false)),
            testVault(),
        )
        advanceUntilIdle()
        assertEquals(
            RootNavState.Auth,
            onboarded.stateFlow.value,
            "after onboarding a fresh install must reach sign-in, never the authenticated graph",
        )
    }

    /**
     * ...and `isUnlocked` must stay true in the default, or signing in loops.
     *
     * `updateFineractUser` sets `isAuthenticated` only. If the default also cleared `isUnlocked`, a
     * just-signed-in user would match the gate's `else -> UserLocked` branch, which S1 routes back to
     * sign-in because this fork has no unlock screen.
     */
    @Test
    fun aSignedInUserReachesTheAuthenticatedGraphRatherThanLoopingToLocked() = runTest(dispatcher) {
        val repo = FakeUserDataRepository(
            // firstTimeUser = false: onboarding always finishes before sign-in is reachable.
            UserData.DEFAULT.copy(isAuthenticated = true, activeUserId = "officer-1", firstTimeUser = false),
        )
        // An unlocked vault with a credential: the signed-in officer reaches the graph, not the lock screen.
        val vm = RootNavViewModel(repo, testVault().apply { setCredential("2580") })
        advanceUntilIdle()
        assertEquals(RootNavState.UserUnlocked("officer-1"), vm.stateFlow.value)
    }
}
