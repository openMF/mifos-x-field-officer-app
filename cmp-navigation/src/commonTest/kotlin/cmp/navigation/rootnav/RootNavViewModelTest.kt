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

import cmp.navigation.testing.FakeUserDataRepository
import cmp.navigation.testing.defaultUserData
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
 * This ViewModel decides, on every user-data emission, whether the app shows onboarding, the auth
 * screen, the lock screen, or the authenticated graph. The `when` is ORDERED and the order IS the
 * policy — each branch is asserted with the LATER branches' conditions also satisfied, so a
 * reordering cannot pass. The passcode case is the sharp one: an empty passcode must land on
 * `UserLocked` even when `isUnlocked` is true, because otherwise a user with no passcode set walks
 * straight into the authenticated graph.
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

    @Test
    fun startsOnSplashBeforeAnyUserDataArrives() = runTest(dispatcher) {
        val vm = RootNavViewModel(FakeUserDataRepository())

        assertEquals(RootNavState.Splash, vm.stateFlow.value)
    }

    @Test
    fun firstTimeUserOutranksEveryOtherGate() = runTest(dispatcher) {
        // Authenticated + unlocked + passcode set — everything that would otherwise route to the
        // authenticated graph. Onboarding must still win.
        val repo = FakeUserDataRepository(defaultUserData(firstTimeUser = true))
        val vm = RootNavViewModel(repo)
        drain()

        assertEquals(RootNavState.ShowOnboarding, vm.stateFlow.value)
    }

    @Test
    fun unauthenticatedUserGoesToAuthEvenWhenUnlocked() = runTest(dispatcher) {
        val repo = FakeUserDataRepository(
            defaultUserData(isAuthenticated = false, isUnlocked = true),
        )
        val vm = RootNavViewModel(repo)
        drain()

        assertEquals(RootNavState.Auth, vm.stateFlow.value)
    }

    @Test
    fun emptyPasscodeLocksTheUserEvenWhenFlaggedUnlocked() = runTest(dispatcher) {
        // The security-relevant ordering: `passcode.isEmpty()` is checked BEFORE `isUnlocked`.
        // Swap those two branches and a user with no passcode reaches the authenticated graph.
        val repo = FakeUserDataRepository(defaultUserData(passcode = "", isUnlocked = true))
        val vm = RootNavViewModel(repo)
        drain()

        assertEquals(RootNavState.UserLocked, vm.stateFlow.value)
    }

    @Test
    fun unlockedUserReachesTheAuthenticatedGraphCarryingTheirId() = runTest(dispatcher) {
        val repo = FakeUserDataRepository(defaultUserData(activeUserId = "user-42"))
        val vm = RootNavViewModel(repo)
        drain()

        assertEquals(RootNavState.UserUnlocked("user-42"), vm.stateFlow.value)
    }

    @Test
    fun lockedUserFallsThroughToUserLocked() = runTest(dispatcher) {
        val repo = FakeUserDataRepository(defaultUserData(isUnlocked = false))
        val vm = RootNavViewModel(repo)
        drain()

        assertEquals(RootNavState.UserLocked, vm.stateFlow.value)
    }

    @Test
    fun reEvaluatesWhenUserDataChanges() = runTest(dispatcher) {
        // Locking is not a one-shot decision at startup — a lock event mid-session must move the
        // root graph back, or the authenticated UI stays on screen after the app locks.
        val repo = FakeUserDataRepository(defaultUserData(activeUserId = "user-7"))
        val vm = RootNavViewModel(repo)
        drain()
        assertEquals(RootNavState.UserUnlocked("user-7"), vm.stateFlow.value)

        repo.current.value = defaultUserData(activeUserId = "user-7", isUnlocked = false)
        drain()

        assertEquals(RootNavState.UserLocked, vm.stateFlow.value)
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
        val login = rootTargetRoute(RootNavState.Auth)
        assertEquals(login, rootTargetRoute(RootNavState.UserLocked))
        assertTrue(login !is String)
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
        val freshInstall = RootNavViewModel(FakeUserDataRepository(UserData.DEFAULT))
        advanceUntilIdle()
        assertEquals(
            if (AppSecurityConfig.FIRST_RUN_ONBOARDING) RootNavState.ShowOnboarding else RootNavState.Auth,
            freshInstall.stateFlow.value,
            "a fresh install must reach onboarding or sign-in, never the authenticated graph",
        )

        // Once onboarding is finished, the same default must land on sign-in.
        val onboarded = RootNavViewModel(FakeUserDataRepository(UserData.DEFAULT.copy(firstTimeUser = false)))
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
        val vm = RootNavViewModel(repo)
        advanceUntilIdle()
        assertEquals(RootNavState.UserUnlocked("officer-1"), vm.stateFlow.value)
    }
}
