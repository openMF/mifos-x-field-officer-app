# `feature/transactions/`

> Part of [`feature/`](../feature.md)  
> **Measured:** 45 tracked files — 24× `.kt`, 20× `.xml`, 1× `.kts`

**24 Kotlin files** — 5 screen(s), 5 ViewModel(s).

Screens: `AddOrEditTransactionScreen`, `BudgetsScreen`, `EditBudgetScreen`, `TransactionDetailScreen`, `TransactionsListScreen`

ViewModels: `BudgetsViewModel`, `EditBudgetViewModel`, `EditTransactionViewModel`, `TransactionDetailViewModel`, `TransactionsListViewModel`

**Consumes:** `core/store/ledger`, `core/store/money`

<!-- tree-scaffold:end -->
## Significance

_Authored below this marker; regeneration never touches it._

<!-- api-docs:begin module=feature/transactions sha=0dd342d6dc2780258e1b0cb1c4dd7988194c674a -->
## API reference

_Generated from `feature/transactions` at tree `0dd342d6dc27` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

This module is **fork-owned and writable** — the opposite of `core-base/**`. It is published
here as a WORKED EXAMPLE: this is the shape a generator should produce for a new feature,
with its real Screen / ViewModel / Route wiring. Call into `core/**` and `core-base/**`
rather than re-declaring what they already own.

### `feature/transactions/src/commonMain/kotlin/kpt/feature/transactions/di/TransactionsModule.kt`

```kotlin
val TransactionsModule = module
```
Koin module for the transactions feature (Money Toolkit F2). Wired into the app graph by `cmp-navigation/.../KoinModules.kt` (`featureModule.includes(TransactionsModule)`).

### `feature/transactions/src/commonMain/kotlin/kpt/feature/transactions/navigation/TransactionsNavigation.kt`

```kotlin
data object TransactionsGraphRoute
```
Route for the entire Transactions graph — entry for `NavController.navigateToTransactions`.

```kotlin
data object TransactionsListRoute
```
Transactions list — the graph's start destination.

```kotlin
data class TransactionDetailRoute(val transactionId: String)
```
Route for one transaction's detail.

```kotlin
data class TransactionAddEditRoute(val transactionId: String? = null)
```
Add-or-edit screen. `transactionId == null` means "create new"; non-null means "edit existing".

```kotlin
data object BudgetsRoute
```
Budgets overview — this month's per-category spend-vs-budget.

```kotlin
data class BudgetEditRoute(val category: String? = null)
```
Set-or-edit a category's monthly budget. `category == null` opens the picker for a new budget; a `TransactionCategory``kpt.core.model.ledger.TransactionCategory` name pre-selects + locks it.

```kotlin
fun NavController.navigateToTransactions(navOptions: NavOptions? = null)
```
Entry point — jump into the transactions graph (e.g. from the Money tab).

```kotlin
fun NavGraphBuilder.transactionsGraph(navController: NavController)
```
Wires the self-contained transactions graph into a parent `NavGraphBuilder`. `@FeatureDestination`: the KSP aggregator registers it in the generated feature registry with zero app-shell edit — the annotate-and-done ergonomic.

### `feature/transactions/src/commonMain/kotlin/kpt/feature/transactions/ui/AddOrEditTransactionScreen.kt`

```kotlin
fun AddOrEditTransactionScreen(
```
Add or edit a transaction: an income/expense segmented toggle, amount, category picker, optional account picker (F1 accounts), and a note.

<details><summary>Used in the template — <code>feature/transactions/src/commonMain/kotlin/kpt/feature/transactions/navigation/TransactionsNavigation.kt:99</code></summary>

```kotlin
        composableWithPushTransitions<TransactionAddEditRoute> { entry ->
            val route = entry.toRoute<TransactionAddEditRoute>()
            AddOrEditTransactionScreen(
                transactionId = route.transactionId,
                onBackClick = { navController.popBackStackSafely() },
                onSaved = { navController.popBackStackSafely() },
            )
```

</details>

### `feature/transactions/src/commonMain/kotlin/kpt/feature/transactions/ui/BudgetsScreen.kt`

```kotlin
fun BudgetsScreen(
```
The budgets overview: a budget-summary hero (total spent vs budgeted) above per-category spend-vs-limit cards, each with a progress bar tinted over-budget.

<details><summary>Used in the template — <code>feature/transactions/src/commonMain/kotlin/kpt/feature/transactions/navigation/TransactionsNavigation.kt:106</code></summary>

```kotlin
        }
        composableWithPushTransitions<BudgetsRoute> {
            BudgetsScreen(
                onBackClick = { navController.popBackStackSafely() },
                onSetBudgetClick = { navController.navigate(BudgetEditRoute()) },
                onBudgetClick = { category -> navController.navigate(BudgetEditRoute(category = category)) },
            )
```

</details>

### `feature/transactions/src/commonMain/kotlin/kpt/feature/transactions/ui/BudgetsViewModel.kt`

```kotlin
class BudgetsViewModel(
```
Read-side ViewModel for `BudgetsScreen` — the COMPUTED budget-vs-actual read shape. All three reads are scoped to `yearMonth`.

<details><summary>Used in the template — <code>feature/transactions/src/commonMain/kotlin/kpt/feature/transactions/di/TransactionsModule.kt:47</code></summary>

```kotlin
        )
    }
    viewModel { BudgetsViewModel(budgetRepository = get()) }
    viewModel { params ->
        EditBudgetViewModel(budgetRepository = get(), categoryName = params.getOrNull())
    }
}
```

</details>

```kotlin
data class BudgetsUiState(
```
Budgets read-model: the budget count drives Empty vs Content; the rows come from `BudgetsViewModel.categorySpend`.

### `feature/transactions/src/commonMain/kotlin/kpt/feature/transactions/ui/EditBudgetScreen.kt`

```kotlin
fun EditBudgetScreen(
```
Set or edit a category's monthly budget: a category picker (locked in edit mode) and the monthly limit. Save wraps a local Room upsert in `SubmitButton`; on success the screen pops back.

<details><summary>Used in the template — <code>feature/transactions/src/commonMain/kotlin/kpt/feature/transactions/navigation/TransactionsNavigation.kt:114</code></summary>

```kotlin
        composableWithPushTransitions<BudgetEditRoute> { entry ->
            val route = entry.toRoute<BudgetEditRoute>()
            EditBudgetScreen(
                categoryName = route.category,
                onBackClick = { navController.popBackStackSafely() },
                onSaved = { navController.popBackStackSafely() },
            )
```

</details>

### `feature/transactions/src/commonMain/kotlin/kpt/feature/transactions/ui/EditBudgetViewModel.kt`

```kotlin
class EditBudgetViewModel(
```
ViewModel for `EditBudgetScreen` — the INPUT/FORM shape (set or edit a category's monthly budget). Form fields are Compose snapshot state (`category`, `amountText`).

<details><summary>Used in the template — <code>feature/transactions/src/commonMain/kotlin/kpt/feature/transactions/di/TransactionsModule.kt:49</code></summary>

```kotlin
    viewModel { BudgetsViewModel(budgetRepository = get()) }
    viewModel { params ->
        EditBudgetViewModel(budgetRepository = get(), categoryName = params.getOrNull())
    }
}
```

</details>

### `feature/transactions/src/commonMain/kotlin/kpt/feature/transactions/ui/EditTransactionViewModel.kt`

```kotlin
class EditTransactionViewModel(
```
ViewModel for `AddOrEditTransactionScreen` — the INPUT/FORM shape (add or edit a transaction). Form fields are Compose snapshot state (`type`, `amountText`, `category`, `accountId`, `note`).

<details><summary>Used in the template — <code>feature/transactions/src/commonMain/kotlin/kpt/feature/transactions/di/TransactionsModule.kt:41</code></summary>

```kotlin
    }
    viewModel { params ->
        EditTransactionViewModel(
            transactionRepository = get(),
            accountRepository = get(),
            transactionId = params.getOrNull(),
        )
```

</details>

### `feature/transactions/src/commonMain/kotlin/kpt/feature/transactions/ui/TestTags.kt`

```kotlin
object TestTags
```
Append-only test-tag registry for the transactions feature (Money Toolkit F2). Consumed by per-screen Compose UI tests in `feature/transactions/src/commonTest/` and by the on-device Maestro flow.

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

- `const val LIST: String = "transactions_list"` — The scrollable list hosting the day-grouped transaction rows.
- `const val ROW: String = "transactions_list_row"` — Per-row tag prefix. Full tag = `"${ROW}_${transaction.id}"`.
- `const val FAB: String = "transactions_list_fab"` — Extended FAB that opens the "Add transaction" screen.
- `const val SUMMARY: String = "transactions_list_summary"` — The month-summary hero header (income / expense / net).
- `const val FILTERS: String = "transactions_list_filters"` — The filter-chip row (all / income / expense).
- `const val BUDGETS_ACTION: String = "transactions_list_budgets_action"` — Top-bar action that opens the budgets overview.
- `const val EMPTY_CTA: String = "transactions_list_empty_cta"` — Empty-state call-to-action ("Add your first transaction").
- `const val SCAFFOLD: String = "transaction_detail_scaffold"` — Root scaffold — always visible once composed.
- `const val EDIT: String = "transaction_detail_edit"` — Edit action in the top bar.
- `const val DELETE: String = "transaction_detail_delete"` — Delete action in the top bar.
- `const val DELETE_CONFIRM: String = "transaction_detail_delete_confirm"` — Confirm button in the delete-transaction dialog.
- `const val SCAFFOLD: String = "transaction_form_scaffold"` — Root scaffold — always visible once composed.
- `const val TYPE: String = "transaction_form_type"` — The income/expense segmented toggle.
- `const val AMOUNT: String = "transaction_form_amount"` — The amount text field.
  _…more members; read the file._

### `feature/transactions/src/commonMain/kotlin/kpt/feature/transactions/ui/TransactionDetailScreen.kt`

```kotlin
fun TransactionDetailScreen(
```
One transaction's detail: a signed-amount hero (income +tint / expense −tint) with the type + category chips, then account / date / note rows, with edit + delete actions in the top bar.

<details><summary>Used in the template — <code>feature/transactions/src/commonMain/kotlin/kpt/feature/transactions/navigation/TransactionsNavigation.kt:90</code></summary>

```kotlin
        composableWithPushTransitions<TransactionDetailRoute> { entry ->
            val route = entry.toRoute<TransactionDetailRoute>()
            TransactionDetailScreen(
                transactionId = route.transactionId,
                onBackClick = { navController.popBackStackSafely() },
                onEditClick = { id -> navController.navigate(TransactionAddEditRoute(transactionId = id)) },
                onDeleted = { navController.popBackStackSafely() },
```

</details>

### `feature/transactions/src/commonMain/kotlin/kpt/feature/transactions/ui/TransactionDetailViewModel.kt`

```kotlin
class TransactionDetailViewModel(
```
ViewModel for `TransactionDetailScreen` — the SINGLE-KEY DETAIL read shape plus delete.

<details><summary>Used in the template — <code>feature/transactions/src/commonMain/kotlin/kpt/feature/transactions/di/TransactionsModule.kt:34</code></summary>

```kotlin
    viewModel { TransactionsListViewModel(transactionRepository = get()) }
    viewModel { params ->
        TransactionDetailViewModel(
            transactionRepository = get(),
            accountRepository = get(),
            transactionId = params.get(),
        )
```

</details>

```kotlin
sealed interface TransactionDetailAction
```
Action sealed-hierarchy for the transaction-detail MVI loop.

### `feature/transactions/src/commonMain/kotlin/kpt/feature/transactions/ui/TransactionsListScreen.kt`

```kotlin
fun TransactionsListScreen(
```
The transactions list: a month-summary hero (income / expense / net) above the month's transactions, grouped by day with a per-day subtotal, income tinted positive and expense negative.

<details><summary>Used in the template — <code>feature/transactions/src/commonMain/kotlin/kpt/feature/transactions/navigation/TransactionsNavigation.kt:81</code></summary>

```kotlin
    navigation<TransactionsGraphRoute>(startDestination = TransactionsListRoute) {
        composableWithPushTransitions<TransactionsListRoute> {
            TransactionsListScreen(
                onBackClick = { navController.popBackStackSafely() },
                onAddTransactionClick = { navController.navigate(TransactionAddEditRoute()) },
                onTransactionClick = { id -> navController.navigate(TransactionDetailRoute(id)) },
                onBudgetsClick = { navController.navigate(BudgetsRoute) },
```

</details>

### `feature/transactions/src/commonMain/kotlin/kpt/feature/transactions/ui/TransactionsListViewModel.kt`

```kotlin
class TransactionsListViewModel(
```
Read-side ViewModel for `TransactionsListScreen` — the MONTH-SCOPED LOCAL-LIST read shape.

<details><summary>Used in the template — <code>feature/transactions/src/commonMain/kotlin/kpt/feature/transactions/di/TransactionsModule.kt:32</code></summary>

```kotlin
 */
val TransactionsModule = module {
    viewModel { TransactionsListViewModel(transactionRepository = get()) }
    viewModel { params ->
        TransactionDetailViewModel(
            transactionRepository = get(),
            accountRepository = get(),
```

</details>

```kotlin
data class TransactionsListUiState(
```
The transactions-list read-model: the month's transactions (the screen applies the day grouping).

<details><summary>Used in the template — <code>feature/transactions/src/commonTest/kotlin/kpt/feature/transactions/ui/TransactionsListViewModelTest.kt:58</code></summary>

```kotlin
        vm.transactions.state.test {
            var s = awaitItem()
            while (s !is ScreenState.Content<TransactionsListUiState>) s = awaitItem()
            assertEquals(3, s.data.transactions.size)
            cancelAndIgnoreRemainingEvents()
        }
        vm.monthSummary.test {
```

</details>

```kotlin
enum class TransactionFilter
```
The in-state list filter.

<details><summary>Used in the template — <code>feature/transactions/src/commonMain/kotlin/kpt/feature/transactions/ui/TransactionsListScreen.kt:146</code></summary>

```kotlin
            val visible = ui.transactions.filter { txn ->
                when (filter) {
                    TransactionFilter.ALL -> true
                    TransactionFilter.INCOME -> txn.type == TransactionType.INCOME
                    TransactionFilter.EXPENSE -> txn.type == TransactionType.EXPENSE
                }
            }
```

</details>

---

_16 type(s), 22 function(s)/property(ies); 38 carry KDoc at source; 0 authored example(s); 13 live call site(s)._
<!-- api-docs:end -->
