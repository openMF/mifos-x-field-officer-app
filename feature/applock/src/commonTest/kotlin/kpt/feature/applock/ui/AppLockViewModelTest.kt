/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.applock.ui

import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kpt.core.data.applock.AppLockGate
import kpt.core.data.applock.AppLockRepository
import kpt.core.data.applock.BiometricMethod
import kpt.core.data.applock.BiometricOutcome
import kpt.core.data.applock.BiometricUnlock
import kpt.core.data.applock.LockGate
import kpt.core.data.applock.PasscodeHasher
import kpt.core.data.applock.SignOutNotice
import kpt.core.data.testing.ExperimentalDataTestingApi
import kpt.core.data.testing.FakeAuthCommandRepository
import kpt.core.data.testing.FakeDashboardRepository
import kpt.core.data.testing.FakeServerConfigRepository
import kpt.core.data.testing.FakeSessionRepository
import kpt.core.datastore.applock.SettingsAppLockStore
import kpt.core.model.applock.AutoLockTimer
import kpt.core.model.dashboard.DashboardUser
import kpt.core.model.objects.users.User
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** appLock flow.yaml#transitions, one test per path (setup · unlock · security). */
@OptIn(ExperimentalCoroutinesApi::class, ExperimentalDataTestingApi::class)
class AppLockViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val gateScope = CoroutineScope(SupervisorJob() + dispatcher)

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest fun tearDown() {
        gateScope.cancel()
        Dispatchers.resetMain()
    }

    private class FakeBiometric(
        var available: Boolean = true,
        var outcome: BiometricOutcome = BiometricOutcome.Success,
        var changed: Boolean = false,
    ) : BiometricUnlock {
        var prompts = 0
        var remembered = 0
        override val method = BiometricMethod.FINGERPRINT
        override fun isAvailable() = available
        override suspend fun authenticate(reason: String): BiometricOutcome {
            prompts++
            return outcome
        }
        override fun rememberEnrollment() {
            remembered++
            changed = false
        }
        override fun enrollmentChanged() = changed
    }

    private val plain = MapSettings()
    private val secure = MapSettings()
    private val repository = AppLockRepository(
        SettingsAppLockStore(plain, secure),
        PasscodeHasher(randomBytes = Random.Default::nextBytes, iterations = 2),
    )
    private val signedIn = MutableStateFlow(true)
    private val gate by lazy { AppLockGate(repository, signedIn, gateScope) }
    private val biometric = FakeBiometric()
    private val auth = FakeAuthCommandRepository()
    private val notice = SignOutNotice()
    private val officer = User(username = "fieldofficer", userId = 7, isAuthenticated = true)

    // As the gateway stores this officer: upper-case (device-found 2026-12-09: "Welcome back, IRVING").
    private val record = DashboardUser(id = 7, firstname = "IRVING", lastname = "ZAMBRANO")

    private fun TestScope.model(mode: LockMode) = AppLockViewModel(
        mode = mode,
        repository = repository,
        gate = gate,
        biometric = biometric,
        auth = auth,
        signOutNotice = notice,
        session = FakeSessionRepository(officer),
        serverConfig = FakeServerConfigRepository(),
        dashboard = FakeDashboardRepository(user = record),
    ).also { runCurrent() }

    private fun TestScope.type(model: AppLockViewModel, digits: String) {
        digits.forEach { model.trySendAction(AppLockAction.Key(it.digitToInt())) }
        runCurrent()
    }

    private val AppLockViewModel.now get() = stateFlow.value

    // ──────────────────────────────────────────────── setup ────────────────────────────────────────────────

    @Test
    fun setupAsksTwiceStoresTheHashAndOffersTheBiometric() = runTest(dispatcher) {
        val model = model(LockMode.Setup)
        assertEquals(LockStep.Create, model.now.step)

        type(model, "25")
        assertEquals(2, model.now.entered)
        type(model, "80")
        assertEquals(LockStep.Confirm, model.now.step)
        assertEquals(0, model.now.entered)
        assertFalse(repository.settings.value.hasPasscode, "nothing is stored before the confirmation")

        type(model, "2580")
        assertTrue(repository.matches("2580"))
        assertEquals(LockStep.BiometricOffer, model.now.step)
    }

    @Test
    fun theOfficerChoosesTheLengthAndUnlockAsksForThatMany() = runTest(dispatcher) {
        val setup = model(LockMode.Setup)
        assertEquals(4, setup.now.length)
        setup.trySendAction(AppLockAction.SetLength(6))
        runCurrent()
        assertEquals(6, setup.now.length)

        type(setup, "1234")
        assertEquals(LockStep.Create, setup.now.step, "four of six digits is not a passcode yet")
        type(setup, "56")
        assertEquals(LockStep.Confirm, setup.now.step)
        type(setup, "123456")
        assertTrue(repository.matches("123456"))

        val unlock = model(LockMode.Unlock)
        assertEquals(6, unlock.now.length)
    }

    @Test
    fun theLengthOnlyChangesBeforeTheFirstEntry() = runTest(dispatcher) {
        val setup = model(LockMode.Setup)
        type(setup, "1234")
        setup.trySendAction(AppLockAction.SetLength(8))
        runCurrent()
        // Confirming against a different length would be a guaranteed mismatch.
        assertEquals(4, setup.now.length)
    }

    @Test
    fun withoutABiometricSetupEndsAtTheConfirmation() = runTest(dispatcher) {
        biometric.available = false
        assertEquals(LockGate.Setup, gate.state.value, "signed in with no passcode")
        val model = model(LockMode.Setup)
        type(model, "25802580")
        assertEquals(LockGate.Open, gate.state.value)
    }

    @Test
    fun aMismatchStartsOverAndTheNextDigitClearsTheMessage() = runTest(dispatcher) {
        val model = model(LockMode.Setup)
        type(model, "25801111")
        assertEquals(LockStep.Create, model.now.step)
        assertEquals(PadMessage.Mismatch, model.now.message)
        assertEquals(1, model.now.shake)
        assertFalse(repository.settings.value.hasPasscode)

        type(model, "1")
        assertNull(model.now.message)
    }

    @Test
    fun turningTheBiometricOnSavesItOnlyAfterThePromptPasses() = runTest(dispatcher) {
        val model = model(LockMode.Setup)
        type(model, "25802580")

        biometric.outcome = BiometricOutcome.Cancelled
        model.trySendAction(AppLockAction.TurnOnBiometric(reason = "Unlock"))
        runCurrent()
        assertFalse(repository.settings.value.biometricEnabled)
        assertEquals(LockStep.BiometricOffer, model.now.step)

        biometric.outcome = BiometricOutcome.Success
        model.trySendAction(AppLockAction.TurnOnBiometric(reason = "Unlock"))
        runCurrent()
        assertTrue(repository.settings.value.biometricEnabled)
        assertEquals(1, biometric.remembered)
        assertEquals(LockGate.Open, gate.state.value)
    }

    @Test
    fun notNowKeepsPasscodeOnlyAndOpensTheApp() = runTest(dispatcher) {
        val model = model(LockMode.Setup)
        type(model, "25802580")
        model.trySendAction(AppLockAction.NotNow)
        runCurrent()
        assertFalse(repository.settings.value.biometricEnabled)
        assertEquals(LockGate.Open, gate.state.value)
    }

    // ─────────────────────────────────────────────── unlock ────────────────────────────────────────────────

    private fun locked(biometricOn: Boolean) {
        repository.setPasscode("2580")
        repository.setBiometricEnabled(biometricOn)
    }

    @Test
    fun theLockGreetsTheOfficerByFirstNameWithInitialsAndTenant() = runTest(dispatcher) {
        locked(biometricOn = true)
        val model = model(LockMode.Unlock)
        val tenant = FakeServerConfigRepository().defaultConfig.tenant
        assertEquals(Officer("Irving", "IZ", "fieldofficer", tenant), model.now.officer)
        assertEquals(LockStep.Locked, model.now.step)
    }

    @Test
    fun withBiometricOffTheLockOpensOnThePad() = runTest(dispatcher) {
        locked(biometricOn = false)
        assertEquals(LockStep.Passcode, model(LockMode.Unlock).now.step)
    }

    @Test
    fun aDismissedPromptIsNotAFailedAttempt() = runTest(dispatcher) {
        locked(biometricOn = true)
        biometric.outcome = BiometricOutcome.Cancelled
        val model = model(LockMode.Unlock)
        model.trySendAction(AppLockAction.UnlockBiometric(reason = "Unlock"))
        runCurrent()
        assertEquals(LockStep.Locked, model.now.step)
        assertEquals(0, repository.settings.value.failedAttempts)
    }

    @Test
    fun aPassingPromptUnlocks() = runTest(dispatcher) {
        locked(biometricOn = true)
        val model = model(LockMode.Unlock)
        model.trySendAction(AppLockAction.UnlockBiometric(reason = "Unlock"))
        runCurrent()
        assertEquals(LockGate.Open, gate.state.value)
    }

    @Test
    fun wrongPasscodesCountDownThenTheRightOneUnlocks() = runTest(dispatcher) {
        locked(biometricOn = true)
        val model = model(LockMode.Unlock)
        model.trySendAction(AppLockAction.UsePasscode)
        runCurrent()
        type(model, "1111")
        type(model, "1111")
        assertEquals(PadMessage.Wrong(attemptsLeft = 3), model.now.message)
        assertEquals(0, model.now.entered)

        type(model, "2580")
        assertEquals(LockGate.Open, gate.state.value)
    }

    @Test
    fun theFifthWrongPasscodeSignsOutKeepingDataAndTellsSignIn() = runTest(dispatcher) {
        locked(biometricOn = false)
        val model = model(LockMode.Unlock)
        type(model, "1111".repeat(5))
        assertTrue(model.now.signingOut)
        assertEquals(listOf(false), auth.signOuts, "sign out keeps local data and unsynced work")
        assertTrue(notice.take())
    }

    @Test
    fun forgotAndSwitchAccountSignOutWithoutTheAttemptsNotice() = runTest(dispatcher) {
        locked(biometricOn = false)
        model(LockMode.Unlock).apply {
            trySendAction(AppLockAction.Forgot)
            runCurrent()
        }
        model(LockMode.Unlock).apply {
            trySendAction(AppLockAction.SwitchAccount)
            runCurrent()
        }
        assertEquals(listOf(false, false), auth.signOuts)
        assertFalse(notice.take())
    }

    @Test
    fun aChangedBiometricAsksForThePasscodeThenReOffersIt() = runTest(dispatcher) {
        locked(biometricOn = true)
        biometric.changed = true
        val model = model(LockMode.Unlock)
        assertEquals(LockStep.Passcode, model.now.step)
        assertTrue(model.now.biometricChanged)

        type(model, "2580")
        assertEquals(1, biometric.remembered, "the new enrollment is accepted after the passcode")
        assertEquals(LockStep.Locked, model(LockMode.Unlock).now.step)
    }

    // ────────────────────────────────────────────── security ───────────────────────────────────────────────

    @Test
    fun securityShowsTheTimerAndSavesAChoiceWithinThePolicy() = runTest(dispatcher) {
        locked(biometricOn = false)
        val model = model(LockMode.Security)
        assertEquals(LockStep.Security, model.now.step)
        model.trySendAction(AppLockAction.SetAutoLock(AutoLockTimer.S30))
        runCurrent()
        assertEquals(AutoLockTimer.S30, model.now.autoLock)
        assertEquals(AutoLockTimer.S30, repository.settings.value.autoLock)
    }

    @Test
    fun theBiometricSwitchTurnsOnOnlyAfterACheck() = runTest(dispatcher) {
        locked(biometricOn = false)
        val model = model(LockMode.Security)
        biometric.outcome = BiometricOutcome.Cancelled
        model.trySendAction(AppLockAction.SetBiometric(on = true, reason = "Unlock"))
        runCurrent()
        assertFalse(model.now.biometricEnabled)

        biometric.outcome = BiometricOutcome.Success
        model.trySendAction(AppLockAction.SetBiometric(on = true, reason = "Unlock"))
        runCurrent()
        assertTrue(model.now.biometricEnabled)

        model.trySendAction(AppLockAction.SetBiometric(on = false, reason = "Unlock"))
        runCurrent()
        assertFalse(repository.settings.value.biometricEnabled)
    }

    @Test
    fun changePasscodeAsksForTheCurrentOneFirstThenStoresTheNewOne() = runTest(dispatcher) {
        locked(biometricOn = false)
        val model = model(LockMode.Security)
        model.trySendAction(AppLockAction.ChangePasscode)
        runCurrent()
        assertEquals(LockStep.Current, model.now.step)

        type(model, "1111")
        assertEquals(PadMessage.Wrong(attemptsLeft = 4), model.now.message)
        assertTrue(repository.matches("2580"))

        type(model, "2580")
        assertEquals(LockStep.Create, model.now.step)
        type(model, "13691369")
        assertEquals(LockStep.Security, model.now.step)
        assertTrue(repository.matches("1369"))
    }

    @Test
    fun backDuringChangePasscodeKeepsTheOldOne() = runTest(dispatcher) {
        locked(biometricOn = false)
        val model = model(LockMode.Security)
        model.trySendAction(AppLockAction.ChangePasscode)
        runCurrent()
        type(model, "258013")
        model.trySendAction(AppLockAction.Back)
        runCurrent()
        assertEquals(LockStep.Security, model.now.step)
        assertTrue(repository.matches("2580"))
    }

    @Test
    fun backDuringSetupDoesNothing() = runTest(dispatcher) {
        val model = model(LockMode.Setup)
        type(model, "25")
        model.trySendAction(AppLockAction.Back)
        runCurrent()
        assertEquals(LockStep.Create, model.now.step)
        assertEquals(2, model.now.entered)
    }
}
