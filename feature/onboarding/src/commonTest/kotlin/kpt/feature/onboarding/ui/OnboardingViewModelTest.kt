/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.onboarding.ui

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kpt.core.base.store.screen.ScreenDataStream
import kpt.core.data.user.UserDataRepository
import kpt.core.model.user.DarkThemeConfig
import kpt.core.model.user.LanguageConfig
import kpt.core.model.user.ThemeBrand
import kpt.core.model.user.UserData
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Locks the onboarding contract (docs.yaml#decisions, D1 redesign MIFOSAC-857):
 *
 * - each platform gets its own page set, privacy last on all;
 * - Skip and Before you start's Continue / Not now land on privacy, never past it, so consent is never skipped;
 * - permission answers are recorded per row and never block moving on, and nothing about them is written;
 * - both consents start OFF and stay in memory until a finishing button — browsing writes nothing;
 * - "Allow and get started" is the affirmative one-tap consent (both ON); "Continue …" saves the switches
 *   EXACTLY as shown. Either marks first run done LAST, so RootNav only moves on once consent is stored;
 * - a failed save leaves the officer on the privacy page and does NOT mark first run done.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    /** Records every write in order; the members onboarding must not touch throw. */
    private class FakeUserDataRepository(private val failWrites: Boolean = false) : UserDataRepository {
        val writes = mutableListOf<String>()

        override suspend fun setAnalyticsConsent(granted: Boolean) = record("analytics=$granted")
        override suspend fun setCrashReportingConsent(granted: Boolean) = record("crashReports=$granted")
        override suspend fun setFirstTimeState(firstTimeState: Boolean) = record("firstTime=$firstTimeState")

        private fun record(write: String) {
            if (failWrites) error("preferences write failed")
            writes += write
        }

        override val userData: StateFlow<UserData> get() = unused()
        override fun userDataStream(scope: CoroutineScope): ScreenDataStream<UserData> = unused()
        override val authToken: String? get() = unused()
        override val hasPasscode: Boolean get() = unused()
        override suspend fun verifyPasscode(candidate: String): Boolean = unused()
        override val observeLanguage: Flow<LanguageConfig> get() = unused()
        override val observeDarkThemeConfig: Flow<DarkThemeConfig> get() = unused()
        override val observeDynamicColorPreference: Flow<Boolean> get() = unused()
        override val observeScreenCapturePreference: Flow<Boolean> get() = unused()
        override val observeAnalyticsConsent: Flow<Boolean> get() = unused()
        override val observeCrashReportingConsent: Flow<Boolean> get() = unused()
        override suspend fun setLanguage(language: LanguageConfig) = unused()
        override suspend fun setThemeBrand(themeBrand: ThemeBrand) = unused()
        override suspend fun setDarkThemeConfig(darkThemeConfig: DarkThemeConfig) = unused()
        override suspend fun setDynamicColorPreference(useDynamicColor: Boolean) = unused()
        override suspend fun setIsAuthenticated(isAuthenticated: Boolean) = unused()
        override suspend fun setIsUnlocked(isUnlocked: Boolean) = unused()
        override suspend fun setIsPasscodeEnabled(isPasscodeEnabled: Boolean) = unused()
        override suspend fun setIsBiometricsEnabled(isBiometricsEnabled: Boolean) = unused()
        override suspend fun setShowOnboarding(showOnboarding: Boolean) = unused()
        override suspend fun setPasscode(passcode: String) = unused()
        override suspend fun clearUserData() = unused()

        private fun unused(): Nothing = throw AssertionError("onboarding must not touch this member")
    }

    /** Actions are handled on the main dispatcher; send one and let it (and any save it starts) finish. */
    private fun OnboardingViewModel.act(action: OnboardingAction) {
        trySendAction(action)
        dispatcher.scheduler.advanceUntilIdle()
    }

    private fun viewModel(
        platform: OnboardingPlatform = OnboardingPlatform.Mobile,
        repository: FakeUserDataRepository = FakeUserDataRepository(),
    ) = OnboardingViewModel(repository, platform)

    @Test
    fun eachPlatformGetsItsOwnPageSetWithPrivacyLast() {
        assertEquals(
            listOf(
                OnboardingPage.Offline,
                OnboardingPage.Planned,
                OnboardingPage.Capture,
                OnboardingPage.Role,
                OnboardingPage.Permissions,
                OnboardingPage.Privacy,
            ),
            pagesFor(OnboardingPlatform.Mobile),
        )
        assertEquals(
            listOf(
                OnboardingPage.DeskGlance,
                OnboardingPage.DeskApprove,
                OnboardingPage.DeskOffline,
                OnboardingPage.Privacy,
            ),
            pagesFor(OnboardingPlatform.Desktop),
        )
        assertEquals(
            listOf(OnboardingPage.WebBrowser, OnboardingPage.WebRole, OnboardingPage.WebApp, OnboardingPage.Privacy),
            pagesFor(OnboardingPlatform.Web),
        )
    }

    @Test
    fun startsOnThePlatformsFirstPageWithBothConsentsOff() {
        val mobile = viewModel(OnboardingPlatform.Mobile).stateFlow.value
        assertEquals(OnboardingPage.Offline, mobile.page)
        assertTrue(mobile.isFirstPage)
        assertFalse(mobile.analytics)
        assertFalse(mobile.crashReports)
        assertEquals(OnboardingPage.DeskGlance, viewModel(OnboardingPlatform.Desktop).stateFlow.value.page)
        assertEquals(OnboardingPage.WebBrowser, viewModel(OnboardingPlatform.Web).stateFlow.value.page)
    }

    @Test
    fun nextWalksTheMobilePagesAndTheLastIntroReadsGetStarted() {
        val vm = viewModel()
        repeat(3) { vm.act(OnboardingAction.Next) }
        assertEquals(OnboardingPage.Role, vm.stateFlow.value.page)
        assertTrue(vm.stateFlow.value.isLastIntro)

        vm.act(OnboardingAction.Next)
        assertEquals(OnboardingPage.Permissions, vm.stateFlow.value.page)
        assertFalse(vm.stateFlow.value.isLastIntro)
    }

    @Test
    fun theLastDesktopStepReadsGetStartedAndLeadsToPrivacy() {
        val vm = viewModel(OnboardingPlatform.Desktop)
        repeat(2) { vm.act(OnboardingAction.Next) }
        assertEquals(OnboardingPage.DeskOffline, vm.stateFlow.value.page)
        assertTrue(vm.stateFlow.value.isLastIntro)
        vm.act(OnboardingAction.Next)
        assertEquals(OnboardingPage.Privacy, vm.stateFlow.value.page)
    }

    @Test
    fun nextAndPreviousStayInsideThePageSet() {
        val vm = viewModel(OnboardingPlatform.Web)
        vm.act(OnboardingAction.Previous)
        assertEquals(OnboardingPage.WebBrowser, vm.stateFlow.value.page)
        repeat(10) { vm.act(OnboardingAction.Next) }
        assertEquals(OnboardingPage.Privacy, vm.stateFlow.value.page)
    }

    @Test
    fun skipLandsOnPrivacyPassingBeforeYouStart() {
        val vm = viewModel()
        vm.act(OnboardingAction.Next)
        vm.act(OnboardingAction.Skip)
        assertEquals(OnboardingPage.Privacy, vm.stateFlow.value.page)
        assertTrue(vm.stateFlow.value.permissions.isEmpty())
    }

    @Test
    fun permissionAnswersAreRecordedPerRowAndNeverBlock() = runTest(dispatcher) {
        val repository = FakeUserDataRepository()
        val vm = viewModel(repository = repository)
        repeat(4) { vm.act(OnboardingAction.Next) }
        assertEquals(OnboardingPermissionStatus.NotAsked, vm.stateFlow.value.statusOf(OnboardingPermission.Camera))

        vm.act(
            OnboardingAction.PermissionChanged(OnboardingPermission.Location, OnboardingPermissionStatus.Granted),
        )
        vm.act(
            OnboardingAction.PermissionChanged(
                permission = OnboardingPermission.Camera,
                status = OnboardingPermissionStatus.DeniedPermanently,
            ),
        )
        assertEquals(OnboardingPermissionStatus.Granted, vm.stateFlow.value.statusOf(OnboardingPermission.Location))
        assertEquals(
            OnboardingPermissionStatus.DeniedPermanently,
            vm.stateFlow.value.statusOf(OnboardingPermission.Camera),
        )

        vm.act(OnboardingAction.PermissionsDone)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(OnboardingPage.Privacy, vm.stateFlow.value.page)
        // Onboarding stores nothing about permissions — the OS keeps the answers.
        assertTrue(repository.writes.isEmpty())
    }

    @Test
    fun togglingTheSwitchesWritesNothing() = runTest(dispatcher) {
        val repository = FakeUserDataRepository()
        val vm = viewModel(repository = repository)
        vm.act(OnboardingAction.Skip)
        vm.act(OnboardingAction.SetAnalytics(true))
        vm.act(OnboardingAction.SetCrashReports(true))
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(vm.stateFlow.value.anyShared)
        assertTrue(repository.writes.isEmpty())
    }

    @Test
    fun allowAllSavesBothOnThenMarksFirstRunDoneLast() = runTest(dispatcher) {
        val repository = FakeUserDataRepository()
        val vm = viewModel(OnboardingPlatform.Desktop, repository)
        vm.act(OnboardingAction.Skip)
        vm.act(OnboardingAction.AllowAll)
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf("analytics=true", "crashReports=true", "firstTime=false"), repository.writes)
        assertFalse(vm.stateFlow.value.saving)
        assertFalse(vm.stateFlow.value.saveFailed)
    }

    @Test
    fun continueSavesTheSwitchesExactlyAsShown() = runTest(dispatcher) {
        val repository = FakeUserDataRepository()
        val vm = viewModel(OnboardingPlatform.Web, repository)
        vm.act(OnboardingAction.Skip)
        vm.act(OnboardingAction.SetCrashReports(true))
        vm.act(OnboardingAction.ContinueWithChoices)
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf("analytics=false", "crashReports=true", "firstTime=false"), repository.writes)
    }

    @Test
    fun continueWithBothOffSavesBothOff() = runTest(dispatcher) {
        val repository = FakeUserDataRepository()
        val vm = viewModel(repository = repository)
        vm.act(OnboardingAction.Skip)
        vm.act(OnboardingAction.ContinueWithChoices)
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf("analytics=false", "crashReports=false", "firstTime=false"), repository.writes)
    }

    @Test
    fun aFailedSaveStaysOnPrivacyAndDoesNotMarkFirstRunDone() = runTest(dispatcher) {
        val repository = FakeUserDataRepository(failWrites = true)
        val vm = viewModel(repository = repository)
        vm.act(OnboardingAction.Skip)
        vm.act(OnboardingAction.AllowAll)
        dispatcher.scheduler.advanceUntilIdle()

        val state = vm.stateFlow.value
        assertEquals(OnboardingPage.Privacy, state.page)
        assertTrue(state.saveFailed)
        assertFalse(state.saving)
        assertFalse("firstTime=false" in repository.writes)

        vm.act(OnboardingAction.DismissSaveError)
        assertFalse(vm.stateFlow.value.saveFailed)
    }
}
