/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
@file:OptIn(kpt.core.base.store.screen.ExperimentalScreenDataStreamTestingApi::class)

package kpt.feature.groups.create

import app.cash.turbine.test
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kpt.core.base.store.mutation.BlockReason
import kpt.core.base.store.mutation.MutationResult
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.screen.screenDataStreamForTesting
import kpt.core.base.store.submit.SubmitOutboxStatus
import kpt.core.base.store.submit.draft.FormDraftSlot
import kpt.core.data.group.GroupCommandRepository
import kpt.core.data.office.OfficeRepository
import kpt.core.data.testing.ExperimentalDataTestingApi
import kpt.core.data.testing.FakeFormDraftRepository
import kpt.core.model.draft.CreateForm
import kpt.core.model.group.GroupPayload
import kpt.core.model.objects.clients.ActivatePayload
import kpt.core.model.objects.responses.SaveResponse
import kpt.core.model.office.Office
import kpt.core.model.utils.ApiDateFormatter
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** A created group opens its detail — the original's `onGroupCreated`; that needs the server's id. */
@OptIn(ExperimentalCoroutinesApi::class, ExperimentalDataTestingApi::class, ExperimentalTime::class)
class CreateGroupViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private val offices = object : OfficeRepository {
        override fun officesStream(scope: CoroutineScope) =
            screenDataStreamForTesting(
                flowOf<ScreenState<List<Office>>>(ScreenState.Content(listOf(Office(id = 1, name = "CENTRAL")))),
            )
    }

    private fun commands(result: MutationResult<SaveResponse>) = object : GroupCommandRepository {
        override suspend fun createGroup(groupPayload: GroupPayload?) = result
        override suspend fun activateGroup(groupId: Int, activatePayload: ActivatePayload) = error("unused")
    }

    private suspend fun createdEvent(result: MutationResult<SaveResponse>): CreateGroupEvent {
        val vm = CreateGroupViewModel(offices, commands(result), FakeFormDraftRepository())
        vm.actionChannel.trySend(CreateGroupAction.UpdateName("FOTest Group"))
        vm.actionChannel.trySend(CreateGroupAction.UpdateOffice(OfficeOption(1, "CENTRAL")))
        var event: CreateGroupEvent? = null
        vm.eventFlow.test {
            vm.actionChannel.trySend(CreateGroupAction.Submit)
            event = awaitItem()
            cancelAndIgnoreRemainingEvents()
        }
        return event!!
    }

    @Test
    fun anOnlineCreateCarriesTheServersGroupId() = runTest(dispatcher) {
        val event = createdEvent(MutationResult.Applied(SaveResponse(groupId = 30, resourceId = 30), synced = true))
        assertEquals(CreateGroupEvent.Created(synced = true, groupId = 30), event)
    }

    @Test
    fun aQueuedCreateHasNoIdToOpen() = runTest(dispatcher) {
        val event = createdEvent(MutationResult.Applied(SaveResponse(), synced = false))
        assertEquals(CreateGroupEvent.Created(synced = false, groupId = null), event)
    }

    // ---- drafts ----

    private fun TestScope.submitted(
        result: MutationResult<SaveResponse>,
        drafts: FakeFormDraftRepository,
    ): CreateGroupViewModel {
        val vm = CreateGroupViewModel(offices, commands(result), drafts)
        vm.actionChannel.trySend(CreateGroupAction.UpdateName("FOTest Group"))
        vm.actionChannel.trySend(CreateGroupAction.UpdateOffice(OfficeOption(1, "CENTRAL")))
        vm.actionChannel.trySend(CreateGroupAction.Submit)
        advanceUntilIdle()
        return vm
    }

    @Test
    fun anOfflineCreateIsKeptAsAPendingDraftWithoutAsking() = runTest(dispatcher) {
        val drafts = FakeFormDraftRepository()
        val vm = submitted(MutationResult.Blocked(BlockReason.OFFLINE), drafts)

        val kept = drafts.saved.value.single()
        assertEquals(SubmitOutboxStatus.PENDING, kept.status)
        assertEquals("FOTest Group", kept.draft.title)
        assertTrue(vm.stateFlow.value.draftSaved)
    }

    @Test
    fun aRefusedCreateIsKeptOnlyWhenAskedAndCarriesTheServersReason() = runTest(dispatcher) {
        val drafts = FakeFormDraftRepository()
        val vm = submitted(MutationResult.Failed(RuntimeException("rejected"), rolledBack = false), drafts)
        assertEquals(emptyList(), drafts.saved.value, "not kept until the officer asks")

        vm.actionChannel.trySend(CreateGroupAction.SaveDraft)
        advanceUntilIdle()

        val kept = drafts.saved.value.single()
        assertEquals(SubmitOutboxStatus.FAILED, kept.status)
        assertEquals("rejected", kept.errorMessage)
    }

    @Test
    fun resumingADraftRestoresTheFormAsLeft() = runTest(dispatcher) {
        val drafts = FakeFormDraftRepository()
        submitted(MutationResult.Blocked(BlockReason.OFFLINE), drafts)

        val reopened = CreateGroupViewModel(offices, commands(MutationResult.Applied(SaveResponse(), true)), drafts)
        advanceUntilIdle()
        assertEquals("FOTest Group", reopened.offeredDraft.value?.draft?.title)

        reopened.actionChannel.trySend(CreateGroupAction.ResumeDraft)
        advanceUntilIdle()

        assertEquals("FOTest Group", reopened.stateFlow.value.name)
        assertEquals(OfficeOption(1, "CENTRAL"), reopened.stateFlow.value.office)
        assertEquals(null, reopened.offeredDraft.value, "the banner goes once resumed")
    }

    @Test
    fun aSuccessfulCreateClearsTheDraft() = runTest(dispatcher) {
        val drafts = FakeFormDraftRepository()
        submitted(MutationResult.Blocked(BlockReason.OFFLINE), drafts)
        submitted(MutationResult.Applied(SaveResponse(groupId = 30), synced = true), drafts)
        assertEquals(emptyList(), drafts.saved.value)
    }

    @Test
    fun aFreshGroupUsesTodaysDateInsteadOfEpoch() = runTest(dispatcher) {
        val captured = mutableListOf<GroupPayload?>()
        val recordingCommands = object : GroupCommandRepository {
            override suspend fun createGroup(groupPayload: GroupPayload?): MutationResult<SaveResponse> {
                captured += groupPayload
                return MutationResult.Applied(SaveResponse(groupId = 30, resourceId = 30), synced = true)
            }

            override suspend fun activateGroup(groupId: Int, activatePayload: ActivatePayload) = error("unused")
        }

        val beforeMs = Clock.System.now().toEpochMilliseconds()
        val vm = CreateGroupViewModel(offices, recordingCommands, FakeFormDraftRepository())
        val afterMs = Clock.System.now().toEpochMilliseconds()

        val initial = vm.stateFlow.value
        assertTrue(
            initial.submissionDateMillis in beforeMs..afterMs,
            "expected submissionDateMillis in $beforeMs..$afterMs, got ${initial.submissionDateMillis}",
        )
        assertTrue(
            initial.activationDateMillis in beforeMs..afterMs,
            "expected activationDateMillis in $beforeMs..$afterMs, got ${initial.activationDateMillis}",
        )

        vm.actionChannel.trySend(CreateGroupAction.UpdateName("FOTest Group"))
        vm.actionChannel.trySend(CreateGroupAction.UpdateOffice(OfficeOption(1, "CENTRAL")))
        vm.actionChannel.trySend(CreateGroupAction.UpdateActive(true))
        vm.actionChannel.trySend(CreateGroupAction.Submit)
        advanceUntilIdle()

        val payload = captured.single()!!
        val expectedSubmission = ApiDateFormatter.formatForApi(
            initial.submissionDateMillis,
            CreateGroupViewModel.SUBMIT_DATE_FORMAT,
        )
        val expectedActivation = ApiDateFormatter.formatForApi(
            initial.activationDateMillis,
            CreateGroupViewModel.SUBMIT_DATE_FORMAT,
        )
        assertEquals(expectedSubmission, payload.submittedOnDate)
        assertEquals(expectedActivation, payload.activationDate)
    }

    @Test
    fun togglingActiveOffAndBackOnRestoresTodaysActivationDate() = runTest(dispatcher) {
        val vm = CreateGroupViewModel(
            offices,
            commands(MutationResult.Applied(SaveResponse(groupId = 30), synced = true)),
            FakeFormDraftRepository(),
        )

        vm.actionChannel.trySend(CreateGroupAction.UpdateActive(true))
        vm.actionChannel.trySend(CreateGroupAction.UpdateActive(false))
        advanceUntilIdle()
        assertEquals(0L, vm.stateFlow.value.activationDateMillis)

        val beforeMs = Clock.System.now().toEpochMilliseconds()
        vm.actionChannel.trySend(CreateGroupAction.UpdateActive(true))
        advanceUntilIdle()
        val afterMs = Clock.System.now().toEpochMilliseconds()

        val restored = vm.stateFlow.value.activationDateMillis
        assertTrue(
            restored in beforeMs..afterMs,
            "expected restored activationDateMillis in $beforeMs..$afterMs, got $restored",
        )
    }

    @Test
    fun resumingADraftReplacesZeroDatesAndPreservesSavedDates() = runTest(dispatcher) {
        val zeroDrafts = FakeFormDraftRepository()
        val zeroState = CreateGroupState(name = "Old", isActive = true)
        FormDraftSlot(
            zeroDrafts,
            backgroundScope,
            CreateForm.GROUP.key,
            ownerId = null,
            CreateGroupState.serializer(),
            GroupPayload.serializer(),
        ).saveDraft("Old", zeroState, zeroState.toPayload())
        advanceUntilIdle()

        val reopenedZero = CreateGroupViewModel(
            offices,
            commands(MutationResult.Applied(SaveResponse(groupId = 30), synced = true)),
            zeroDrafts,
        )
        advanceUntilIdle()
        val beforeMs = Clock.System.now().toEpochMilliseconds()
        reopenedZero.actionChannel.trySend(CreateGroupAction.ResumeDraft)
        advanceUntilIdle()
        val afterMs = Clock.System.now().toEpochMilliseconds()

        assertTrue(reopenedZero.stateFlow.value.submissionDateMillis in beforeMs..afterMs)
        assertTrue(reopenedZero.stateFlow.value.activationDateMillis in beforeMs..afterMs)

        val savedDate = 1_771_372_800_000L
        val savedDrafts = FakeFormDraftRepository()
        val savedState = CreateGroupState(
            name = "Saved",
            isActive = true,
            submissionDateMillis = savedDate,
            activationDateMillis = savedDate,
        )
        FormDraftSlot(
            savedDrafts,
            backgroundScope,
            CreateForm.GROUP.key,
            ownerId = null,
            CreateGroupState.serializer(),
            GroupPayload.serializer(),
        ).saveDraft("Saved", savedState, savedState.toPayload())
        advanceUntilIdle()

        val reopenedSaved = CreateGroupViewModel(
            offices,
            commands(MutationResult.Applied(SaveResponse(groupId = 30), synced = true)),
            savedDrafts,
        )
        advanceUntilIdle()
        reopenedSaved.actionChannel.trySend(CreateGroupAction.ResumeDraft)
        advanceUntilIdle()

        assertEquals(savedDate, reopenedSaved.stateFlow.value.submissionDateMillis)
        assertEquals(savedDate, reopenedSaved.stateFlow.value.activationDateMillis)
    }

    @Test
    fun resumingAnInactiveDraftKeepsActivationDateAtZero() = runTest(dispatcher) {
        val drafts = FakeFormDraftRepository()
        val inactiveState = CreateGroupState(name = "Inactive", isActive = false)
        FormDraftSlot(
            drafts,
            backgroundScope,
            CreateForm.GROUP.key,
            ownerId = null,
            CreateGroupState.serializer(),
            GroupPayload.serializer(),
        ).saveDraft("Inactive", inactiveState, inactiveState.toPayload())
        advanceUntilIdle()

        val reopened = CreateGroupViewModel(
            offices,
            commands(MutationResult.Applied(SaveResponse(groupId = 30), synced = true)),
            drafts,
        )
        advanceUntilIdle()
        val beforeMs = Clock.System.now().toEpochMilliseconds()
        reopened.actionChannel.trySend(CreateGroupAction.ResumeDraft)
        advanceUntilIdle()
        val afterMs = Clock.System.now().toEpochMilliseconds()

        assertTrue(reopened.stateFlow.value.submissionDateMillis in beforeMs..afterMs)
        assertEquals(0L, reopened.stateFlow.value.activationDateMillis)
    }
}
