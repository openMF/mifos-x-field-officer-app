/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
@file:OptIn(
    kpt.core.data.testing.ExperimentalDataTestingApi::class,
    kotlinx.coroutines.ExperimentalCoroutinesApi::class,
)

package kpt.feature.loan.loanapplication

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kpt.core.base.store.screen.ScreenState
import kpt.core.data.testing.FakeDashboardRepository
import kpt.core.data.testing.FakeFormDraftRepository
import kpt.core.data.testing.FakeLoanCommandRepository
import kpt.core.data.testing.FakeLoanRepository
import kpt.core.model.objects.account.loan.loanWithAssociations.LoanWithAssociations
import kpt.core.model.objects.organisations.LoanProducts
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The CREATE wizard warms every product's `(client, product)` template on the SAME stream the product
 * catalog comes from — the moment the catalog lands, so picking a product is a cache hit rather than a
 * network wait. MODIFY does not (it loads only the one product being modified). Guards the warm wiring
 * on the [LoanApplicationViewModel.products] stream.
 */
class LoanApplicationViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun repo() = FakeLoanRepository(
        loanProducts = MutableStateFlow(ScreenState.Content(listOf(LoanProducts(id = 11, name = "Solidario")))),
        // MODIFY reads the loan to prefill; Loading just parks that path (the warm assertion is what matters).
        loan = MutableStateFlow<ScreenState<LoanWithAssociations>>(ScreenState.Loading),
    )

    private fun viewModel(repo: FakeLoanRepository, savedState: Map<String, Any>) =
        LoanApplicationViewModel(
            repository = repo,
            commands = FakeLoanCommandRepository(),
            savedStateHandle = SavedStateHandle(savedState),
            drafts = FakeFormDraftRepository(),
            dashboard = FakeDashboardRepository(),
        )

    @Test
    fun create_warmsEveryProductTemplateWhenTheCatalogLoads() = runTest(dispatcher) {
        val repo = repo()
        val vm = viewModel(repo, mapOf("clientId" to 42))
        // Warming rides the products stream, so collecting it is what triggers the warm.
        vm.products.state.test {
            while (awaitItem() !is ScreenState.Content) Unit
            advanceUntilIdle()
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(listOf(42), repo.prefetchQueries)
    }

    @Test
    fun modify_doesNotWarmAllTemplates() = runTest(dispatcher) {
        val repo = repo()
        val vm = viewModel(repo, mapOf("clientId" to 42, "loanId" to 7))
        vm.products.state.test {
            while (awaitItem() !is ScreenState.Content) Unit
            advanceUntilIdle()
            cancelAndIgnoreRemainingEvents()
        }
        assertTrue(repo.prefetchQueries.isEmpty())
    }
}
