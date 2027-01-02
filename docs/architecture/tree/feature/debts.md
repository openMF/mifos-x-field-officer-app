# `feature/debts/`

> Part of [`feature/`](../feature.md)  
> **Measured:** 42 tracked files — 21× `.kt`, 20× `.xml`, 1× `.kts`

**21 Kotlin files** — 4 screen(s), 4 ViewModel(s).

Screens: `AddOrEditDebtScreen`, `AddPaymentScreen`, `DebtDetailScreen`, `DebtsListScreen`

ViewModels: `AddPaymentViewModel`, `DebtDetailViewModel`, `DebtsListViewModel`, `EditDebtViewModel`

**Consumes:** `core/store/debts`, `core/store/money`

<!-- tree-scaffold:end -->
## Significance

_Authored below this marker; regeneration never touches it._

<!-- api-docs:begin module=feature/debts sha=5c3807882a476e016eebdbd3176c6e01ae192395 -->
## API reference

_Generated from `feature/debts` at tree `5c3807882a47` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

This module is **fork-owned and writable** — the opposite of `core-base/**`. It is published
here as a WORKED EXAMPLE: this is the shape a generator should produce for a new feature,
with its real Screen / ViewModel / Route wiring. Call into `core/**` and `core-base/**`
rather than re-declaring what they already own.

### `feature/debts/src/commonMain/kotlin/kpt/feature/debts/di/DebtsModule.kt`

```kotlin
val DebtsModule = module
```
Koin module for the debts feature (Money Toolkit F4). Auto-included by the `@FeatureDestination` KSP aggregator (GeneratedFeatureKoinBindings).

### `feature/debts/src/commonMain/kotlin/kpt/feature/debts/navigation/DebtsNavigation.kt`

```kotlin
data object DebtsGraphRoute
```
Route for the entire Debts graph — entry for `NavController.navigateToDebts`.

```kotlin
data object DebtsListRoute
```
Debts list — the graph's start destination.

```kotlin
data class DebtDetailRoute(val debtId: String)
```
Route for one debt's detail.

```kotlin
data class DebtAddEditRoute(val debtId: String? = null)
```
Add-or-edit screen. `debtId == null` means "create new"; non-null means "edit existing".

```kotlin
data class PaymentAddRoute(val debtId: String)
```
Log a payment toward a debt.

```kotlin
fun NavController.navigateToDebts(navOptions: NavOptions? = null)
```
Entry point — jump into the debts graph (e.g. from the Money tab / Home).

```kotlin
fun NavGraphBuilder.debtsGraph(navController: NavController)
```
Wires the self-contained debts graph into a parent `NavGraphBuilder`. `@FeatureDestination`: the KSP aggregator registers it in the generated feature registry with zero app-shell edit.

### `feature/debts/src/commonMain/kotlin/kpt/feature/debts/ui/AddOrEditDebtScreen.kt`

```kotlin
fun AddOrEditDebtScreen(
```
Add or edit a debt: name, a Loan/Credit-card toggle, current balance, APR, minimum payment, and an optional due day. Save upserts via `SubmitButton`; on success the screen pops back. Built to the Stitch `debt-addedit` frame.

<details><summary>Used in the template — <code>feature/debts/src/commonMain/kotlin/kpt/feature/debts/navigation/DebtsNavigation.kt:91</code></summary>

```kotlin
        composableWithPushTransitions<DebtAddEditRoute> { entry ->
            val route = entry.toRoute<DebtAddEditRoute>()
            AddOrEditDebtScreen(
                debtId = route.debtId,
                onBackClick = { navController.popBackStackSafely() },
                onSaved = { navController.popBackStackSafely() },
            )
```

</details>

### `feature/debts/src/commonMain/kotlin/kpt/feature/debts/ui/AddPaymentScreen.kt`

```kotlin
fun AddPaymentScreen(
```
Log a payment toward a debt: an amount and an optional source account (debited via the F1 seam). Save reduces the balance + records the payment; on success the screen pops back. Built to the Stitch `payment-add` frame.

<details><summary>Used in the template — <code>feature/debts/src/commonMain/kotlin/kpt/feature/debts/navigation/DebtsNavigation.kt:99</code></summary>

```kotlin
        composableWithPushTransitions<PaymentAddRoute> { entry ->
            val route = entry.toRoute<PaymentAddRoute>()
            AddPaymentScreen(
                debtId = route.debtId,
                onBackClick = { navController.popBackStackSafely() },
                onSaved = { navController.popBackStackSafely() },
            )
```

</details>

### `feature/debts/src/commonMain/kotlin/kpt/feature/debts/ui/AddPaymentViewModel.kt`

```kotlin
class AddPaymentViewModel(
```
ViewModel for `AddPaymentScreen` (INPUT/FORM). Records a payment toward a debt via `DebtRepository.recordPayment`, which reduces the debt balance and — when a source account is chosen — debits it (the cross-feature seam).

<details><summary>Used in the template — <code>feature/debts/src/commonMain/kotlin/kpt/feature/debts/di/DebtsModule.kt:35</code></summary>

```kotlin
    }
    viewModel { params ->
        AddPaymentViewModel(
            debtRepository = get(),
            accountRepository = get(),
            debtId = params.get(),
        )
```

</details>

### `feature/debts/src/commonMain/kotlin/kpt/feature/debts/ui/DebtDetailScreen.kt`

```kotlin
fun DebtDetailScreen(
```
One debt in detail: a payoff hero (balance remaining, APR, progress, projected payoff), the payment history, edit / delete, and a full-width "Log payment".

<details><summary>Used in the template — <code>feature/debts/src/commonMain/kotlin/kpt/feature/debts/navigation/DebtsNavigation.kt:81</code></summary>

```kotlin
        composableWithPushTransitions<DebtDetailRoute> { entry ->
            val route = entry.toRoute<DebtDetailRoute>()
            DebtDetailScreen(
                debtId = route.debtId,
                onBackClick = { navController.popBackStackSafely() },
                onEditClick = { id -> navController.navigate(DebtAddEditRoute(debtId = id)) },
                onAddPaymentClick = { id -> navController.navigate(PaymentAddRoute(debtId = id)) },
```

</details>

### `feature/debts/src/commonMain/kotlin/kpt/feature/debts/ui/DebtDetailViewModel.kt`

```kotlin
class DebtDetailViewModel(
```
Read-side ViewModel for `DebtDetailScreen` plus a delete action.

<details><summary>Used in the template — <code>feature/debts/src/commonMain/kotlin/kpt/feature/debts/di/DebtsModule.kt:29</code></summary>

```kotlin
    viewModel { DebtsListViewModel(debtRepository = get()) }
    viewModel { params ->
        DebtDetailViewModel(debtRepository = get(), debtId = params.get())
    }
    viewModel { params ->
        EditDebtViewModel(debtRepository = get(), debtId = params.getOrNull())
    }
```

</details>

```kotlin
data class DebtDetailUiState(
```
The debt-detail read-model: the debt (the screen folds payoff + reads payments).

<details><summary>Used in the template — <code>feature/debts/src/commonMain/kotlin/kpt/feature/debts/ui/DebtDetailScreen.kt:199</code></summary>

```kotlin
private fun DebtDetailTitle(viewModel: DebtDetailViewModel) {
    val state by viewModel.debt.state.collectAsStateWithLifecycle(initialValue = ScreenState.Loading)
    val name = (state as? ScreenState.Content<DebtDetailUiState>)?.data?.debt?.name
    Text(
        text = name.orEmpty(),
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    )
```

</details>

### `feature/debts/src/commonMain/kotlin/kpt/feature/debts/ui/DebtsListScreen.kt`

```kotlin
fun DebtsListScreen(
```
The debts list: a total-owed hero, an Avalanche/Snowball strategy toggle that reorders the cards, and a debt card per debt (kind chip, balance, APR, payoff bar). An "Add debt" FAB; tap → detail.

<details><summary>Used in the template — <code>feature/debts/src/commonMain/kotlin/kpt/feature/debts/navigation/DebtsNavigation.kt:73</code></summary>

```kotlin
    navigation<DebtsGraphRoute>(startDestination = DebtsListRoute) {
        composableWithPushTransitions<DebtsListRoute> {
            DebtsListScreen(
                onBackClick = { navController.popBackStackSafely() },
                onAddDebtClick = { navController.navigate(DebtAddEditRoute()) },
                onDebtClick = { id -> navController.navigate(DebtDetailRoute(id)) },
            )
```

</details>

### `feature/debts/src/commonMain/kotlin/kpt/feature/debts/ui/DebtsListViewModel.kt`

```kotlin
class DebtsListViewModel(
```
Read-side ViewModel for `DebtsListScreen`.

<details><summary>Used in the template — <code>feature/debts/src/commonMain/kotlin/kpt/feature/debts/di/DebtsModule.kt:27</code></summary>

```kotlin
 */
val DebtsModule = module {
    viewModel { DebtsListViewModel(debtRepository = get()) }
    viewModel { params ->
        DebtDetailViewModel(debtRepository = get(), debtId = params.get())
    }
    viewModel { params ->
```

</details>

```kotlin
data class DebtsListUiState(
```
The debts-list read-model: every debt (the screen reorders by strategy + folds payoff).

<details><summary>Used in the template — <code>feature/debts/src/commonTest/kotlin/kpt/feature/debts/ui/DebtsListViewModelTest.kt:60</code></summary>

```kotlin
        vm.debts.state.test {
            var s = awaitItem()
            while (s !is ScreenState.Content<DebtsListUiState>) s = awaitItem()
            assertEquals(2, s.data.debts.size)
            cancelAndIgnoreRemainingEvents()
        }
        vm.totalOwed.test {
```

</details>

### `feature/debts/src/commonMain/kotlin/kpt/feature/debts/ui/EditDebtViewModel.kt`

```kotlin
class EditDebtViewModel(
```
ViewModel for `AddOrEditDebtScreen` (INPUT/FORM). Fields are Compose snapshot state.

<details><summary>Used in the template — <code>feature/debts/src/commonMain/kotlin/kpt/feature/debts/di/DebtsModule.kt:32</code></summary>

```kotlin
    }
    viewModel { params ->
        EditDebtViewModel(debtRepository = get(), debtId = params.getOrNull())
    }
    viewModel { params ->
        AddPaymentViewModel(
            debtRepository = get(),
```

</details>

### `feature/debts/src/commonMain/kotlin/kpt/feature/debts/ui/TestTags.kt`

```kotlin
object TestTags
```
Append-only test-tag registry for the debts feature (Money Toolkit F4). Consumed by per-screen Compose UI tests + the Maestro flow. APPEND-ONLY (RULE-KMP-COMPOSE-UITEST-001 CU-5).

<details><summary>Used in the template — <code>feature/accounts/src/commonMain/kotlin/kpt/feature/accounts/ui/AccountDetailScreen.kt:102</code></summary>

```kotlin

    Scaffold(
        modifier = modifier.testTag(TestTags.AccountDetail.SCAFFOLD),
        topBar = {
            AccountDetailTopBar(
                accountId = accountId,
                stream = viewModel,
```

</details>

- `const val LIST: String = "debts_list"` — The scrollable list of debt cards.
- `const val ROW: String = "debts_list_row"` — Per-row tag prefix. Full tag = `"${ROW}_${debt.id}"`.
- `const val FAB: String = "debts_list_fab"` — Extended FAB that opens the "Add debt" screen.
- `const val HERO: String = "debts_list_hero"` — The total-owed hero header.
- `const val STRATEGY: String = "debts_list_strategy"` — The avalanche/snowball strategy toggle.
- `const val EMPTY_CTA: String = "debts_list_empty_cta"` — Empty-state call-to-action.
- `const val SCAFFOLD: String = "debt_detail_scaffold"` — Root scaffold — always visible once composed.
- `const val EDIT: String = "debt_detail_edit"` — Edit action in the top bar.
- `const val DELETE: String = "debt_detail_delete"` — Delete action in the top bar.
- `const val DELETE_CONFIRM: String = "debt_detail_delete_confirm"` — Confirm button in the delete dialog.
- `const val ADD_PAYMENT: String = "debt_detail_add_payment"` — The "Log payment" primary button.
- `const val SCAFFOLD: String = "debt_form_scaffold"` — Root scaffold.
- `const val NAME: String = "debt_form_name"` — The debt-name field.
- `const val KIND: String = "debt_form_kind"` — The loan/credit-card toggle.
  _…more members; read the file._

---

_12 type(s), 21 function(s)/property(ies); 33 carry KDoc at source; 0 authored example(s); 11 live call site(s)._
<!-- api-docs:end -->
