/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.settings.serverconfig

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kpt.core.base.store.infra.DraftInventory
import kpt.core.base.store.infra.DraftRecord
import kpt.core.base.store.submit.SubmitOutboxStatus
import kpt.core.data.serverconfig.SignInPrefill
import kpt.core.data.testing.ExperimentalDataTestingApi
import kpt.core.data.testing.FakeAuthCommandRepository
import kpt.core.data.testing.FakeNetworkMonitor
import kpt.core.data.testing.FakeServerConfigRepository
import kpt.core.data.testing.FakeSessionRepository
import kpt.core.model.objects.users.User
import kpt.core.model.utils.ConnectionTestResult
import kpt.core.model.utils.ServerConfig
import kpt.core.model.utils.ServerInstance
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Server configuration (D2a, MIFOSAC-877): the officer's own servers first, published demo instances second, a server
 * saved only after its connection test passed, and switching that never loses a session or unsynced work silently.
 */
@OptIn(ExperimentalCoroutinesApi::class, ExperimentalDataTestingApi::class)
class ServerConfigViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private val auth = FakeAuthCommandRepository()
    private val prefill = SignInPrefill()

    private class FakeDrafts(pending: Int = 0) : DraftInventory {
        val rows = MutableStateFlow(
            List(pending) { id ->
                DraftRecord(
                    id = id.toLong(),
                    formKey = "repayment",
                    uniqueKey = "u$id",
                    status = SubmitOutboxStatus.PENDING,
                    createdAtMs = 0L,
                    updatedAtMs = 0L,
                    errorMessage = null,
                )
            },
        )

        override fun observeAll(): Flow<List<DraftRecord>> = rows
        override suspend fun discard(id: Long) = Unit
        override suspend fun retry(id: Long) = Unit
        override suspend fun pruneExpired() = Unit
    }

    private val bancoArin = ServerInstance(
        id = "arin",
        name = "Banco Arin (staging)",
        config = ServerConfig("https://", "fineract.bancoarin.mx", "/fineract-provider/api/v1/", "443", "arin"),
        testedAtMs = 1_000L,
    )

    private fun TestScope.newModel(
        repository: FakeServerConfigRepository = FakeServerConfigRepository(),
        signedIn: Boolean = false,
        pending: Int = 0,
        online: Boolean = true,
    ) = ServerConfigViewModel(
        repository = repository,
        auth = auth,
        session = if (signedIn) {
            FakeSessionRepository(User(username = "fieldofficer", isAuthenticated = true))
        } else {
            FakeSessionRepository()
        },
        drafts = FakeDrafts(pending),
        networkMonitor = FakeNetworkMonitor(online = online),
        prefill = prefill,
    ).also { runCurrent() }

    private fun ServerConfigViewModel.send(action: ServerConfigAction) {
        actionChannel.trySend(action)
    }

    // ── the list ──────────────────────────────────────────────────────────────────────────────────

    @Test
    fun theOfficersServersLeadAndTheDemoListCollapsesWhileTheyExist() = runTest(dispatcher) {
        val repository = FakeServerConfigRepository().apply { own.value = listOf(bancoArin) }
        val model = newModel(repository)
        assertEquals(listOf("Banco Arin (staging)"), model.ui.value.own.map { it.name })
        assertFalse(model.ui.value.demoExpanded, "demo instances are secondary once the officer has a server")

        model.send(ServerConfigAction.ToggleDemo)
        runCurrent()
        assertTrue(model.ui.value.demoExpanded)
    }

    @Test
    fun withNoServersOfTheirOwnTheDemoListIsOpen() = runTest(dispatcher) {
        val model = newModel()
        assertTrue(model.ui.value.own.isEmpty())
        assertTrue(model.ui.value.demoExpanded, "the only way to try the app")
    }

    // ── switching ─────────────────────────────────────────────────────────────────────────────────

    @Test
    fun usingAServerWhileSignedOutAppliesAtOnce() = runTest(dispatcher) {
        val repository = FakeServerConfigRepository().apply { own.value = listOf(bancoArin) }
        val model = newModel(repository)
        model.send(ServerConfigAction.Use(bancoArin.id))
        runCurrent()
        assertEquals(bancoArin.config, repository.saved.value)
        assertNull(model.ui.value.dialog)
        assertTrue(auth.signOuts.isEmpty())
    }

    @Test
    fun usingAServerWhileSignedInAsksFirstThenSignsOutKeepingLocalData() = runTest(dispatcher) {
        val repository = FakeServerConfigRepository().apply { own.value = listOf(bancoArin) }
        val model = newModel(repository, signedIn = true)
        val before = repository.saved.value

        model.send(ServerConfigAction.Use(bancoArin.id))
        runCurrent()
        assertEquals(ServerDialog.SwitchConfirm("Banco Arin (staging)"), model.ui.value.dialog)
        assertEquals(before, repository.saved.value, "nothing changes until the officer confirms")

        model.send(ServerConfigAction.ConfirmSwitch)
        runCurrent()
        assertEquals(listOf(false), auth.signOuts, "signed out, but local data and drafts are kept")
        assertEquals(bancoArin.config, repository.saved.value)
    }

    @Test
    fun waitingChangesBlockTheSwitch() = runTest(dispatcher) {
        val repository = FakeServerConfigRepository().apply { own.value = listOf(bancoArin) }
        val model = newModel(repository, signedIn = true, pending = 3)
        val before = repository.saved.value

        model.send(ServerConfigAction.Use(bancoArin.id))
        runCurrent()
        assertEquals(ServerDialog.SwitchBlocked(waiting = 3), model.ui.value.dialog)
        assertEquals(before, repository.saved.value)
        assertTrue(auth.signOuts.isEmpty())
    }

    @Test
    fun tryAsSelectsTheInstanceAndHandsItsDemoSignInToSignIn() = runTest(dispatcher) {
        val repository = FakeServerConfigRepository()
        val model = newModel(repository)
        val demo = FakeServerConfigRepository.TEST_INSTANCES.first { it.isDemo }
        val events = mutableListOf<ServerConfigEvent>()
        val job = launch { model.eventFlow.collect { events += it } }

        model.send(ServerConfigAction.TryAs(demo.id, demo.demoAccounts.first().role))
        runCurrent()
        assertEquals(demo.config, repository.saved.value)
        assertEquals(demo.demoAccounts.first(), prefill.pending.value)
        assertEquals(listOf<ServerConfigEvent>(ServerConfigEvent.ReturnToSignIn), events)
        job.cancel()
    }

    @Test
    fun tryAsAnotherLoginOnTheServerInUseSignsOutAfterConfirmingThenOffersThatLogin() = runTest(dispatcher) {
        // Same server, signed in: picking another of its demo logins is a change of user, not a no-op.
        val demo = FakeServerConfigRepository.TEST_INSTANCES.first { it.isDemo }
        val repository = FakeServerConfigRepository(initial = demo.config)
        val model = newModel(repository, signedIn = true)
        val events = mutableListOf<ServerConfigEvent>()
        val job = launch { model.eventFlow.collect { events += it } }
        val login = demo.demoAccounts.last()

        model.send(ServerConfigAction.TryAs(demo.id, login.role))
        runCurrent()
        assertEquals(ServerDialog.SwitchConfirm(demo.name), model.ui.value.dialog)
        assertTrue(auth.signOuts.isEmpty(), "nothing happens until the officer confirms")

        model.send(ServerConfigAction.ConfirmSwitch)
        runCurrent()
        assertEquals(listOf(false), auth.signOuts, "signed out, local data kept for that same server")
        assertEquals(login, prefill.pending.value)
        assertEquals(listOf<ServerConfigEvent>(ServerConfigEvent.ReturnToSignIn), events)
        job.cancel()
    }

    @Test
    fun useOnTheServerAlreadyInUseStillDoesNothing() = runTest(dispatcher) {
        val demo = FakeServerConfigRepository.TEST_INSTANCES.first { it.isDemo }
        val model = newModel(FakeServerConfigRepository(initial = demo.config), signedIn = true)
        model.send(ServerConfigAction.Use(demo.id))
        runCurrent()
        assertNull(model.ui.value.dialog)
        assertTrue(auth.signOuts.isEmpty())
    }

    @Test
    fun tappingADemoInstanceOpensItsDetailsInTheAddFormToSaveAsYourOwn() = runTest(dispatcher) {
        val repository = FakeServerConfigRepository()
        val model = newModel(repository)
        val demo = FakeServerConfigRepository.TEST_INSTANCES.first { it.isDemo }
        val before = repository.saved.value

        model.send(ServerConfigAction.ViewDemo(demo.id))
        runCurrent()
        val form = assertNotNull(model.stateFlow.value.form)
        // A copy, never an edit of the shared instance: saving adds a server of the officer's own.
        assertEquals(null, form.editingId)
        assertEquals(demo.name, form.fromDemo)
        assertEquals(demo.name, form.name)
        assertEquals(demo.config.tenant, form.tenant)
        assertEquals("${demo.config.protocol}${demo.config.endPoint}", form.address)
        assertEquals(before, repository.saved.value, "seeing the details switches nothing")
    }

    @Test
    fun aDemosOwnDetailsAreTestedAgainstTheServerNotCalledADuplicate() = runTest(dispatcher) {
        // Device-found 2026-12-09: Test connection on an opened demo said "You've already saved this server" — the
        // duplicate check counted the very demo the details came from, and the officer never saved it.
        val model = newModel(FakeServerConfigRepository())
        val demo = FakeServerConfigRepository.TEST_INSTANCES.first { it.isDemo }
        model.send(ServerConfigAction.ViewDemo(demo.id))
        runCurrent()
        model.send(ServerConfigAction.TestConnection)
        runCurrent()
        assertEquals(ConnectionTestResult.Ok, model.stateFlow.value.form?.result)
    }

    // ── the add / edit form ───────────────────────────────────────────────────────────────────────

    private fun ServerConfigViewModel.fillArin() {
        send(ServerConfigAction.AddServer)
        send(ServerConfigAction.FormName("Banco Arin (staging)"))
        send(ServerConfigAction.FormAddress("https://fineract.bancoarin.mx"))
        send(ServerConfigAction.FormTenant("arin"))
    }

    @Test
    fun saveStaysDisabledUntilATestPassesForExactlyTheseValues() = runTest(dispatcher) {
        val repository = FakeServerConfigRepository()
        val model = newModel(repository)
        model.fillArin()
        runCurrent()
        assertFalse(model.ui.value.form!!.canSave, "never saved untested")

        model.send(ServerConfigAction.TestConnection)
        runCurrent()
        assertEquals(ConnectionTestResult.Ok, model.ui.value.form!!.result)
        assertTrue(model.ui.value.form!!.canSave)

        model.send(ServerConfigAction.FormTenant("arin2"))
        runCurrent()
        assertFalse(model.ui.value.form!!.canSave, "a change after the test needs a new test")
    }

    @Test
    fun aFailedTestNamesTheReasonAndKeepsSaveDisabled() = runTest(dispatcher) {
        val repository = FakeServerConfigRepository().apply { testResult = ConnectionTestResult.TenantNotFound }
        val model = newModel(repository)
        model.fillArin()
        model.send(ServerConfigAction.TestConnection)
        runCurrent()
        assertEquals(ConnectionTestResult.TenantNotFound, model.ui.value.form!!.result)
        assertFalse(model.ui.value.form!!.canSave)
        assertEquals("arin", model.ui.value.form!!.tenant, "fields keep their values")
    }

    @Test
    fun aServerAlreadySavedIsCaughtBeforeAnyCall() = runTest(dispatcher) {
        val repository = FakeServerConfigRepository().apply { own.value = listOf(bancoArin) }
        val model = newModel(repository)
        model.fillArin()
        model.send(ServerConfigAction.TestConnection)
        runCurrent()
        assertEquals(ConnectionTestResult.Duplicate, model.ui.value.form!!.result)
        assertTrue(repository.tested.isEmpty(), "a duplicate is a local check — the server is not called")
    }

    @Test
    fun savingStoresTheTestedServerAndClosesTheForm() = runTest(dispatcher) {
        val repository = FakeServerConfigRepository()
        val model = newModel(repository)
        model.fillArin()
        model.send(ServerConfigAction.TestConnection)
        runCurrent()
        model.send(ServerConfigAction.SaveServer)
        runCurrent()
        val saved = repository.own.value.single()
        assertEquals("Banco Arin (staging)", saved.name)
        assertEquals(bancoArin.config, saved.config)
        assertTrue(saved.testedAtMs != null)
        assertNull(model.ui.value.form)
    }

    @Test
    fun aPlainHttpAddressNeedsTheWarningAcknowledgedBeforeSaving() = runTest(dispatcher) {
        val model = newModel()
        model.send(ServerConfigAction.AddServer)
        model.send(ServerConfigAction.FormName("Local"))
        model.send(ServerConfigAction.FormAddress("http://10.0.2.2"))
        model.send(ServerConfigAction.FormPort("8080"))
        model.send(ServerConfigAction.FormTenant("default"))
        model.send(ServerConfigAction.TestConnection)
        runCurrent()
        assertTrue(model.ui.value.form!!.showsHttpWarning)
        assertFalse(model.ui.value.form!!.canSave)

        model.send(ServerConfigAction.AcknowledgeHttp)
        runCurrent()
        assertTrue(model.ui.value.form!!.canSave)
    }

    @Test
    fun editingOpensTheFormFilledAndUntested() = runTest(dispatcher) {
        val repository = FakeServerConfigRepository().apply { own.value = listOf(bancoArin) }
        val model = newModel(repository)
        model.send(ServerConfigAction.EditServer(bancoArin.id))
        runCurrent()
        val form = model.ui.value.form!!
        assertEquals("Banco Arin (staging)", form.name)
        assertEquals("https://fineract.bancoarin.mx", form.address)
        assertEquals(bancoArin.id, form.editingId)
        assertFalse(form.canSave)
    }

    // ── delete ────────────────────────────────────────────────────────────────────────────────────

    @Test
    fun deletingAsksThenRemovesOnlyThatServer() = runTest(dispatcher) {
        val repository = FakeServerConfigRepository().apply { own.value = listOf(bancoArin) }
        val model = newModel(repository)
        model.send(ServerConfigAction.RequestDelete(bancoArin.id))
        runCurrent()
        assertEquals(ServerDialog.DeleteConfirm(bancoArin.id, "Banco Arin (staging)"), model.ui.value.dialog)

        model.send(ServerConfigAction.ConfirmDelete)
        runCurrent()
        assertTrue(repository.own.value.isEmpty())
        assertNull(model.ui.value.dialog)
    }

    @Test
    fun theServerInUseCannotBeDeletedWhileSignedInToIt() = runTest(dispatcher) {
        val repository = FakeServerConfigRepository(initial = bancoArin.config).apply { own.value = listOf(bancoArin) }
        val model = newModel(repository, signedIn = true)
        assertFalse(model.ui.value.canDelete(bancoArin))
        model.send(ServerConfigAction.RequestDelete(bancoArin.id))
        runCurrent()
        assertNull(model.ui.value.dialog)
        assertEquals(listOf(bancoArin), repository.own.value)
    }

    // ── offline ───────────────────────────────────────────────────────────────────────────────────

    @Test
    fun offlineDisablesTestingAndSwitching() = runTest(dispatcher) {
        val repository = FakeServerConfigRepository().apply { own.value = listOf(bancoArin) }
        val model = newModel(repository, online = false)
        assertTrue(model.ui.value.isOffline)
        val before = repository.saved.value

        model.send(ServerConfigAction.Use(bancoArin.id))
        model.fillArin()
        model.send(ServerConfigAction.TestConnection)
        runCurrent()
        assertEquals(before, repository.saved.value)
        assertTrue(repository.tested.isEmpty())
        assertIs<ServerFormState>(model.ui.value.form)
        assertFalse(model.ui.value.form!!.canTest)
    }
}
