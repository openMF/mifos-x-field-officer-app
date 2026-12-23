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

package kpt.feature.client.shareapplication

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.screen.screenDataStreamForTesting
import kpt.core.base.store.submit.draft.FormDraftSlot
import kpt.core.data.savings.SavingsAccountRepository
import kpt.core.data.savings.SavingsCommandRepository
import kpt.core.data.testing.ExperimentalDataTestingApi
import kpt.core.data.testing.FakeFormDraftRepository
import kpt.core.model.draft.CreateForm
import kpt.core.model.objects.account.saving.SavingsActivationInput
import kpt.core.model.objects.account.saving.SavingsApplicationInput
import kpt.core.model.objects.account.saving.SavingsApprovalInput
import kpt.core.model.objects.account.saving.SavingsTransactionInput
import kpt.core.model.savings.FixedDepositPayload
import kpt.core.model.savings.ShareAccountPayload
import kpt.core.model.savings.ShareTemplate
import kpt.core.model.utils.ApiDateFormatter
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalDataTestingApi::class, ExperimentalTime::class)
class ShareApplicationViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private val repository = object : SavingsAccountRepository {
        override fun savingsAccountStream(savingsAccountType: String, savingsAccountId: Int, scope: CoroutineScope) =
            error("unused")

        override suspend fun transactionTemplate(
            savingsAccountType: String,
            savingsAccountId: Int,
            transactionType: String,
        ) = error("unused")

        override fun savingsProductsStream(scope: CoroutineScope) = error("unused")

        override fun shareTemplateStream(clientId: Int, productId: Int?, scope: CoroutineScope) =
            screenDataStreamForTesting(flowOf<ScreenState<ShareTemplate>>(ScreenState.Loading))

        override fun fixedDepositTemplateStream(clientId: Int, productId: Int?, scope: CoroutineScope) =
            error("unused")

        override suspend fun savingsApplicationTemplate(ownerId: Int, productId: Int, isGroup: Boolean) =
            error("unused")
    }

    private val commands = object : SavingsCommandRepository {
        override suspend fun createFixedDepositAccount(fixedDepositPayload: FixedDepositPayload) = error("unused")

        override suspend fun processTransaction(
            savingsAccountType: String,
            savingsAccountId: Int,
            transactionType: String,
            input: SavingsTransactionInput,
        ) = error("unused")

        override suspend fun activateSavings(savingsAccountId: Int, input: SavingsActivationInput) = error("unused")

        override suspend fun approveSavingsApplication(savingsAccountId: Int, input: SavingsApprovalInput) =
            error("unused")

        override suspend fun createSavingsAccount(input: SavingsApplicationInput) = error("unused")

        override suspend fun createShareAccount(shareAccountPayload: ShareAccountPayload) = error("unused")
    }

    @Test
    fun aFreshApplicationUsesTodaysDateForBothDatesInsteadOfEpoch() = runTest(dispatcher) {
        val beforeMs = Clock.System.now().toEpochMilliseconds()
        val vm = ShareApplicationViewModel(
            repository = repository,
            commands = commands,
            savedStateHandle = SavedStateHandle(),
            drafts = FakeFormDraftRepository(),
        )
        val afterMs = Clock.System.now().toEpochMilliseconds()

        val state = vm.stateFlow.value
        assertTrue(
            state.submissionDateMillis in beforeMs..afterMs,
            "expected submissionDateMillis in $beforeMs..$afterMs, got ${state.submissionDateMillis}",
        )
        assertEquals(state.submissionDateMillis, state.applicationDateMillis)

        val expected = ApiDateFormatter.formatForApi(
            state.submissionDateMillis,
            ShareApplicationViewModel.SUBMIT_DATE_FORMAT,
        )
        val payload = state.toPayload()
        assertEquals(expected, payload.submittedDate)
        assertEquals(expected, payload.applicationDate)
    }

    @Test
    fun resumingADraftReplacesZeroDatesAndPreservesSavedDates() = runTest(dispatcher) {
        val zeroDrafts = FakeFormDraftRepository()
        val zeroState = ShareApplicationState(
            clientId = -1,
            submissionDateMillis = 0L,
            applicationDateMillis = 0L,
        )
        FormDraftSlot(
            zeroDrafts,
            backgroundScope,
            CreateForm.SHARE.key,
            ownerId = -1L,
            ShareApplicationState.serializer(),
            ShareAccountPayload.serializer(),
        ).saveDraft("Old Share", zeroState, zeroState.toPayload())
        advanceUntilIdle()

        val reopenedZero = ShareApplicationViewModel(
            repository = repository,
            commands = commands,
            savedStateHandle = SavedStateHandle(),
            drafts = zeroDrafts,
        )
        advanceUntilIdle()
        val beforeMs = Clock.System.now().toEpochMilliseconds()
        reopenedZero.actionChannel.trySend(ShareApplicationAction.ResumeDraft)
        advanceUntilIdle()
        val afterMs = Clock.System.now().toEpochMilliseconds()

        val restoredZero = reopenedZero.stateFlow.value
        assertTrue(restoredZero.submissionDateMillis in beforeMs..afterMs)
        assertEquals(restoredZero.submissionDateMillis, restoredZero.applicationDateMillis)

        val savedDate = 1_771_372_800_000L
        val savedDrafts = FakeFormDraftRepository()
        val savedState = ShareApplicationState(
            clientId = -1,
            submissionDateMillis = savedDate,
            applicationDateMillis = savedDate,
        )
        FormDraftSlot(
            savedDrafts,
            backgroundScope,
            CreateForm.SHARE.key,
            ownerId = -1L,
            ShareApplicationState.serializer(),
            ShareAccountPayload.serializer(),
        ).saveDraft("Saved Share", savedState, savedState.toPayload())
        advanceUntilIdle()

        val reopenedSaved = ShareApplicationViewModel(
            repository = repository,
            commands = commands,
            savedStateHandle = SavedStateHandle(),
            drafts = savedDrafts,
        )
        advanceUntilIdle()
        reopenedSaved.actionChannel.trySend(ShareApplicationAction.ResumeDraft)
        advanceUntilIdle()

        val restoredSaved = reopenedSaved.stateFlow.value
        assertEquals(savedDate, restoredSaved.submissionDateMillis)
        assertEquals(savedDate, restoredSaved.applicationDateMillis)
    }
}
