# `feature/loans/`

> Part of [`feature/`](../feature.md)  
> **Measured:** 50 tracked files — 28× `.kt`, 20× `.xml`, 1× `.md`, 1× `.kts`

**28 Kotlin files** — 3 screen(s), 3 ViewModel(s).

Screens: `AddOrEditLoanScreen`, `LoanDetailScreen`, `PersonalLoansListScreen`

ViewModels: `EditLoanViewModel`, `LoanDetailViewModel`, `PersonalLoansListViewModel`

**Consumes:** `core/store/banking`, `core/store/config`

**Store5 archetype(s) exercised:** `CACHE_ONLY`, `LOAD_ONCE`, `OFFLINE_LOCAL_ONLY` — from `core/store/STORE_ARCHETYPES.yaml`, which product-health fails the build against when an archetype loses its last showcase.

### Docs in the tree

| Path | |
|---|---|
| `feature/loans/README.md` | :feature:loans |

<!-- tree-scaffold:end -->
## Significance

Personal loan tracking — and the template's reference for a **paging list plus a draft-backed edit
form**. `PersonalLoansListScreen` is `PagingScreenContent`; `AddOrEditLoanScreen` is
`DraftSubmitHandler`, so a part-filled loan survives process death.

It is a *tracker*, not a ledger: `principalRemaining`, `monthsRemaining` and `totalPaid` are
user-maintained, not derived from a payment history. That is a deliberate scope line — a "log a payment"
feature would recompute them, and until it exists the fields must not pretend to be computed.

<!-- api-docs:begin module=feature/loans sha=9e3d56c72d12c62dddfa49b2d7a2ad1d8a912203 -->
## API reference

_Generated from `feature/loans` at tree `9e3d56c72d12` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

This module is **fork-owned and writable** — the opposite of `core-base/**`. It is published
here as a WORKED EXAMPLE: this is the shape a generator should produce for a new feature,
with its real Screen / ViewModel / Route wiring. Call into `core/**` and `core-base/**`
rather than re-declaring what they already own.

### `feature/loans/src/commonMain/kotlin/kpt/feature/loans/LoanReminderUseCase.kt`

```kotlin
public class LoanReminderUseCase(
```
Cross-module proof-of-concept demonstrating consumer use of the sync layer.

<details><summary>Used in the template — <code>feature/loans/src/commonMain/kotlin/kpt/feature/loans/di/LoansModule.kt:60</code></summary>

```kotlin

    // Cross-module use case — depends on SyncManager from core/sync's SyncModule.
    singleOf(::LoanReminderUseCase)
}
```

</details>

### `feature/loans/src/commonMain/kotlin/kpt/feature/loans/di/LoansModule.kt`

```kotlin
val LoansModule = module
```
Koin module for the personal-loans feature. Wired into the app graph by `cmp-navigation/.../KoinModules.kt` (`featureModule.includes(LoansModule)`).

### `feature/loans/src/commonMain/kotlin/kpt/feature/loans/navigation/LoansNavigation.kt`

```kotlin
data object LoansGraphRoute
```
Route for the loans nested graph.

```kotlin
data object PersonalLoansListRoute
```
Route for the loan list — the graph's start destination.

```kotlin
data class LoanDetailRoute(val loanId: String)
```
Route for one loan's detail.

```kotlin
data class AddOrEditLoanRoute(val loanId: String? = null)
```
Route for the add/edit form. One route for both, since the form is identical and the id decides which.

```kotlin
fun NavController.navigateToLoans(navOptions: NavOptions? = null)
```
Navigates to the loans graph.

```kotlin
fun NavGraphBuilder.loansGraph(navController: NavController, onAmortizationClick: (loanId: String) -> Unit)
```
Registers the loans nested graph. Not `@FeatureDestination`: a loan's detail opens the amortization schedule, another feature, so the app shell registers this graph in `ForkFeatureRegistry` and supplies `onAmortizationClick`.

### `feature/loans/src/commonMain/kotlin/kpt/feature/loans/ui/AddOrEditLoanScreen.kt`

```kotlin
fun AddOrEditLoanScreen(
```
Combined add/edit screen. `loanId == null` → add a brand-new loan. `loanId != null` → edit.

<details><summary>Used in the template — <code>feature/loans/src/commonMain/kotlin/kpt/feature/loans/navigation/LoansNavigation.kt:92</code></summary>

```kotlin
        composableWithPushTransitions<AddOrEditLoanRoute> { entry ->
            val route = entry.toRoute<AddOrEditLoanRoute>()
            AddOrEditLoanScreen(
                loanId = route.loanId,
                onBackClick = { navController.popBackStackSafely() },
                onSaved = { navController.popBackStackSafely() },
            )
```

</details>

### `feature/loans/src/commonMain/kotlin/kpt/feature/loans/ui/EditLoanViewModel.kt`

```kotlin
class EditLoanViewModel(
```
**The canonical multi-formKey `BaseMutationViewModel` (`MutationMode.Draft`) showcase.** Each instance is scoped to a single loan via `uniqueKey = loanId`.

<details><summary>Used in the template — <code>feature/loans/src/commonMain/kotlin/kpt/feature/loans/di/LoansModule.kt:50</code></summary>

```kotlin
    }
    viewModel { params ->
        EditLoanViewModel(
            repository = get(),
            outbox = get(qualifier = AppOutboxQualifiers.Loan),
            drafts = get(),
            tracker = get(),
```

</details>

```kotlin
data class LoanFormState(
```
Multi-field form state for the add/edit loan screen. Default values render a sensible "blank form" — kind defaults to PERSONAL, dates default to a stable epoch so the form is deterministic in tests.

<details><summary>Used in the template — <code>feature/loans/src/commonMain/kotlin/kpt/feature/loans/ui/AddOrEditLoanScreen.kt:268</code></summary>

```kotlin
/** The nine loan fields, in the order the form shows them — one place, so the screen stays readable. */
@Composable
internal fun LoanFormFields(form: LoanFormState, viewModel: EditLoanViewModel, enabled: Boolean) = Column(
    verticalArrangement = Arrangement.spacedBy(12.dp),
) {
    OutlinedTextField(
        value = form.name,
```

</details>

### `feature/loans/src/commonMain/kotlin/kpt/feature/loans/ui/LoanDetailScreen.kt`

```kotlin
fun LoanDetailScreen(
```
One loan's detail — figures, next due-date and a link to its amortization schedule.

<details><summary>Used in the template — <code>feature/loans/src/commonMain/kotlin/kpt/feature/loans/navigation/LoansNavigation.kt:81</code></summary>

```kotlin
        composableWithPushTransitions<LoanDetailRoute> { entry ->
            val route = entry.toRoute<LoanDetailRoute>()
            LoanDetailScreen(
                loanId = route.loanId,
                onBackClick = { navController.popBackStackSafely() },
                onEditClick = { loanId ->
                    navController.navigate(AddOrEditLoanRoute(loanId = loanId))
```

</details>

### `feature/loans/src/commonMain/kotlin/kpt/feature/loans/ui/LoanDetailViewModel.kt`

```kotlin
class LoanDetailViewModel(
```
ViewModel for `LoanDetailScreen` — the SINGLE-KEY DETAIL read shape, plus its two edit-side companions.

<details><summary>Used in the template — <code>feature/loans/src/commonMain/kotlin/kpt/feature/loans/di/LoansModule.kt:47</code></summary>

```kotlin
    viewModel { PersonalLoansListViewModel(repository = get(), tracker = get()) }
    viewModel { params ->
        LoanDetailViewModel(repository = get(), tracker = get(), loanId = params.get())
    }
    viewModel { params ->
        EditLoanViewModel(
            repository = get(),
```

</details>

```kotlin
sealed interface LoanDetailAction
```
Action sealed-hierarchy for the loan-detail MVI loop.

### `feature/loans/src/commonMain/kotlin/kpt/feature/loans/ui/PersonalLoansListScreen.kt`

```kotlin
fun PersonalLoansListScreen(
```
The loan list, with per-row swipe actions and a summary header. Adaptive-panes showcase: the list is the main pane of an `AdaptiveListDetailPaneScaffold`.

<details><summary>Used in the template — <code>feature/loans/src/commonMain/kotlin/kpt/feature/loans/navigation/LoansNavigation.kt:71</code></summary>

```kotlin
    navigation<LoansGraphRoute>(startDestination = PersonalLoansListRoute) {
        composableWithPushTransitions<PersonalLoansListRoute> {
            PersonalLoansListScreen(
                onBackClick = { navController.popBackStackSafely() },
                onAddLoanClick = { navController.navigate(AddOrEditLoanRoute()) },
                onLoanClick = { loanId -> navController.navigate(LoanDetailRoute(loanId)) },
                onEditLoanClick = { loanId -> navController.navigate(AddOrEditLoanRoute(loanId = loanId)) },
```

</details>

### `feature/loans/src/commonMain/kotlin/kpt/feature/loans/ui/PersonalLoansListViewModel.kt`

```kotlin
class PersonalLoansListViewModel(
```
Read-side ViewModel for `PersonalLoansListScreen` — the LOCAL-LIST read shape.

<details><summary>Used in the template — <code>feature/loans/src/commonMain/kotlin/kpt/feature/loans/di/LoansModule.kt:45</code></summary>

```kotlin
    factory { LoansAnalyticsTracker(analyticsHelper = get()) }

    viewModel { PersonalLoansListViewModel(repository = get(), tracker = get()) }
    viewModel { params ->
        LoanDetailViewModel(repository = get(), tracker = get(), loanId = params.get())
    }
    viewModel { params ->
```

</details>

```kotlin
data class LoansListUiState(
```
Aggregated read-model for the loans list screen: the user-visible loans plus the consolidated totals tile rendered at the top of the screen.

<details><summary>Used in the template — <code>feature/loans/src/commonMain/kotlin/kpt/feature/loans/ui/PersonalLoansListScreen.kt:347</code></summary>

```kotlin

@Composable
internal fun SummaryHero(ui: LoansListUiState) {
    HeroCard {
        Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md)) {
            AmountDisplay(
                amountText = formatMoney(ui.totalPrincipalRemaining),
```

</details>

```kotlin
sealed interface LoansListAction
```
Action sealed-hierarchy for the loans-list MVI loop.

```kotlin
sealed interface LoansListEvent
```
One-shot events the screen reacts to (a toast, a navigation) — never state.

<details><summary>Used in the template — <code>feature/loans/src/commonMain/kotlin/kpt/feature/loans/ui/PersonalLoansListScreen.kt:241</code></summary>

```kotlin
    EventsEffect(eventFlow = viewModel.eventFlow) { event ->
        when (event) {
            LoansListEvent.LoanDeleted -> toast.showToast(message = deletedMessage)
        }
    }

    val sp = MaterialTheme.spacing
```

</details>

### `feature/loans/src/commonMain/kotlin/kpt/feature/loans/ui/TestTags.kt`

```kotlin
object TestTags
```
Append-only test-tag registry for the personal-loans feature. Consumed by: - Per-screen Compose UI tests in `feature/loans/src/commonTest/` (`PersonalLoansListScreenUiTest`, `LoanDetailScreenUiTest`, `AddOrEditLoanScreenUiTest`).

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

- `const val LIST: String = "loans_list"` — The scrollable `LazyColumn` hosting the loan rows.
- `const val ROW: String = "loans_list_row"` — Per-row tag prefix. Full tag = `"${ROW}_${loan.id}"` — allowing Maestro / Compose tests to pick a specific row without needing a synthetic label.
- `const val FAB: String = "loans_list_fab"` — Extended FAB that opens the "New loan" screen.
- `const val DELETE_CONFIRM: String = "loans_list_delete_confirm"` — Confirm button in the delete-loan alert dialog.
- `const val PANES: String = "loans_list_panes"` — Root of the adaptive list-detail scaffold (list pane + detail pane on wide windows).
- `const val DETAIL_PLACEHOLDER: String = "loans_list_detail_placeholder"` — The detail pane's "select a loan" placeholder — only composed when the pane is shown.
- `const val DETAIL_PANE: String = "loans_list_detail_pane"` — The detail pane once a loan is selected beside the list.
- `const val SCAFFOLD: String = "loan_detail_scaffold"` — Root `Scaffold` — always visible once the screen is composed.
- `const val SHARE: String = "loan_detail_share"` — Share the loan summary to another app (share showcase).
- `const val SCAFFOLD: String = "addedit_loan_scaffold"` — Root `Scaffold` — always visible once the screen is composed.
- `const val SAVE_EXIT: String = "addedit_loan_save_exit"` — Top-bar "Save & exit" action (add mode) — keeps the unfinished form as a resume-only draft.
- `const val SUBMIT: String = "addedit_loan_submit"` — The form's `SubmitButton` (Save Loan / Save changes) — enabled + progress derived from SubmitState.

---

_14 type(s), 18 function(s)/property(ies); 32 carry KDoc at source; 0 authored example(s); 11 live call site(s)._
<!-- api-docs:end -->
