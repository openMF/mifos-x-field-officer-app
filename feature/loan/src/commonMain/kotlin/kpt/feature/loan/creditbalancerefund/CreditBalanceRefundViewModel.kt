/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.loan.creditbalancerefund

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kpt.core.base.data.infra.NetworkMonitor
import kpt.core.base.store.freshness.FreshnessBand
import kpt.core.base.store.mutation.BlockReason
import kpt.core.base.store.mutation.MutationResult
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.ui.viewmodel.BaseViewModel
import kpt.core.data.access.AccessControl
import kpt.core.data.loan.LoanCommandRepository
import kpt.core.data.loan.LoanRepository
import kpt.core.model.loan.CreditBalanceRefundInput
import kpt.core.model.loan.CreditBalanceRefundReceipt
import kpt.core.model.loan.CreditBalanceRefundRejected
import kpt.core.model.loan.LoanTransactionTemplate
import kpt.core.model.objects.account.loan.loanWithAssociations.LoanWithAssociations
import kpt.feature.loan.navigation.creditBalanceRefundAccess
import kotlin.time.Clock

internal class CreditBalanceRefundViewModel(
    repository: LoanRepository,
    private val commands: LoanCommandRepository,
    private val accessControl: AccessControl,
    networkMonitor: NetworkMonitor,
    private val savedStateHandle: SavedStateHandle,
) : BaseViewModel<CreditBalanceRefundState, CreditBalanceRefundEvent, CreditBalanceRefundAction>(
    CreditBalanceRefundState(
        outcome = if (savedStateHandle.get<Boolean>(UNVERIFIED_REFUND) == true) RefundOutcome.Unverified else null,
    ),
) {
    private val loanId: Int = checkNotNull(savedStateHandle["loanId"])
    private val loan = repository.loanStream(loanId, viewModelScope)
    private val template = repository.creditBalanceRefundTemplateStream(loanId, viewModelScope)

    val isOnline = networkMonitor.isOnline
    private val freshness = template.freshness.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val details = combine(loan.state, template.state, freshness, isOnline, accessControl.access) {
            loanState, templateState, signal, online, access ->
        when {
            !access.isAllowed(creditBalanceRefundAccess) -> ScreenState.Unauthenticated
            templateState !is ScreenState.Content -> templateState.withoutContent()
            online && signal?.lastError != null -> ScreenState.Error(checkNotNull(signal.lastError))
            online && (signal == null || templateState.freshnessSignal.isRefreshing) -> ScreenState.Loading
            online && signal?.band != FreshnessBand.Fresh ->
                ScreenState.Error(IllegalStateException("Stale refund template"))
            loanState is ScreenState.Content -> buildRefundDetails(loanState.data, templateState.data)
            else -> loanState.withoutContent()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ScreenState.Loading)

    override fun handleAction(action: CreditBalanceRefundAction) {
        if (state.isSubmitting) return
        when (action) {
            CreditBalanceRefundAction.Back -> sendEvent(CreditBalanceRefundEvent.Back)
            CreditBalanceRefundAction.RetryLoad -> {
                loan.retry()
                template.retry()
            }
            CreditBalanceRefundAction.Submit -> submit()
            CreditBalanceRefundAction.DismissOutcome -> dismissOutcome()
            is CreditBalanceRefundAction.Amount -> mutableStateFlow.update { it.copy(amount = action.value) }
            is CreditBalanceRefundAction.ExternalId -> mutableStateFlow.update { it.copy(externalId = action.value) }
            is CreditBalanceRefundAction.Note -> mutableStateFlow.update { it.copy(note = action.value) }
        }
    }

    private fun submit() {
        val canSend = state.outcome == null && isOnline.value &&
            accessControl.access.value.isAllowed(creditBalanceRefundAccess)
        if (!canSend) return
        val request = refundInput() ?: return
        savedStateHandle[UNVERIFIED_REFUND] = true
        mutableStateFlow.update { it.copy(isSubmitting = true) }
        viewModelScope.launch {
            val outcome = commands.creditBalanceRefund(loanId, request).toOutcome()
            if (outcome == RefundOutcome.Declined || outcome == RefundOutcome.Offline) {
                savedStateHandle[UNVERIFIED_REFUND] = false
            }
            mutableStateFlow.update { it.copy(isSubmitting = false, outcome = outcome) }
        }
    }

    private fun refundInput(): CreditBalanceRefundInput? {
        val refund = (details.value as? ScreenState.Content)?.data ?: return null
        val signal = freshness.value
        val fetchedAt = signal?.lastSyncedAt
        val canUseTemplate = signal != null && fetchedAt != null && !signal.isRefreshing && signal.lastError == null &&
            Clock.System.now() - fetchedAt <= signal.ttl
        if (!canUseTemplate) template.retry()
        val amount = refund.validAmount(state.amount ?: refund.defaultAmount)
        return if (canUseTemplate && amount != null) {
            CreditBalanceRefundInput(
                date = refund.date,
                amount = amount,
                externalId = state.externalId.trim().ifEmpty { null },
                note = state.note.trim().ifEmpty { null },
            )
        } else {
            null
        }
    }

    private fun dismissOutcome() {
        when (state.outcome) {
            RefundOutcome.Declined, RefundOutcome.Offline -> {
                mutableStateFlow.update { it.copy(outcome = null) }
                template.retry()
            }
            null -> Unit
            else -> sendEvent(CreditBalanceRefundEvent.Back)
        }
    }
}

private const val UNVERIFIED_REFUND = "creditBalanceRefundUnverified"

private fun ScreenState<*>.withoutContent(): ScreenState<Nothing> = when (this) {
    is ScreenState.Content, ScreenState.Loading -> ScreenState.Loading
    ScreenState.Empty -> ScreenState.Empty
    is ScreenState.Error -> this
    is ScreenState.NoNetwork -> this
    ScreenState.Unauthenticated -> ScreenState.Unauthenticated
}

private fun buildRefundDetails(
    loan: LoanWithAssociations,
    template: LoanTransactionTemplate,
): ScreenState<RefundDetails> {
    val maximum = template.amount?.takeIf { it.isFinite() && it > 0 }
    if (loan.status?.overpaid != true || maximum == null) return ScreenState.Empty
    val currency = loan.currency
    val scale = currency?.decimalPlaces?.takeIf { it >= 0 }
    val date = template.date.takeIf { it.size == 3 }?.let { (year, month, day) ->
        runCatching { LocalDate(year, month, day) }.getOrNull()
    }
    return if (date == null || scale == null) {
        ScreenState.Error(IllegalArgumentException("Invalid refund template date or currency precision"))
    } else {
        ScreenState.Content(RefundDetails(loan.clientName, loan.accountNo, date, maximum, currency.code, scale))
    }
}

private fun MutationResult<CreditBalanceRefundReceipt>.toOutcome(): RefundOutcome = when (this) {
    is MutationResult.Applied -> when {
        value.transactionId != null -> RefundOutcome.Applied(checkNotNull(value.transactionId))
        value.commandId != null -> RefundOutcome.Submitted
        else -> RefundOutcome.Unverified
    }
    is MutationResult.Blocked -> if (reason == BlockReason.OFFLINE) RefundOutcome.Offline else RefundOutcome.Declined
    is MutationResult.Failed -> if (cause is CreditBalanceRefundRejected) {
        RefundOutcome.Declined
    } else {
        RefundOutcome.Unverified
    }
    is MutationResult.Conflicted -> RefundOutcome.Unverified
}

internal data class RefundDetails(
    val clientName: String?,
    val accountNumber: String?,
    val date: LocalDate,
    val maximum: Double,
    val currencyCode: String?,
    val decimalPlaces: Int,
) {
    val defaultAmount: String get() = maximum.toString().removeSuffix(".0").takeIf { validAmount(it) != null }.orEmpty()

    fun validAmount(input: String): Double? {
        val text = input.trim().replace(',', '.')
        if (!DECIMAL.matches(text) || text.substringAfter('.', "").length > decimalPlaces) return null
        return text.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 && it <= maximum }
    }

    private companion object {
        val DECIMAL = Regex("[0-9]+(\\.[0-9]+)?")
    }
}

internal data class CreditBalanceRefundState(
    val amount: String? = null,
    val externalId: String = "",
    val note: String = "",
    val isSubmitting: Boolean = false,
    val outcome: RefundOutcome? = null,
)

internal sealed interface RefundOutcome {
    data class Applied(val transactionId: Long) : RefundOutcome
    data object Submitted : RefundOutcome
    data object Unverified : RefundOutcome
    data object Declined : RefundOutcome
    data object Offline : RefundOutcome
}

internal sealed interface CreditBalanceRefundAction {
    data object Back : CreditBalanceRefundAction
    data object RetryLoad : CreditBalanceRefundAction
    data object Submit : CreditBalanceRefundAction
    data object DismissOutcome : CreditBalanceRefundAction
    data class Amount(val value: String) : CreditBalanceRefundAction
    data class ExternalId(val value: String) : CreditBalanceRefundAction
    data class Note(val value: String) : CreditBalanceRefundAction
}

internal enum class CreditBalanceRefundEvent { Back }
