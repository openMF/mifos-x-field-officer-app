# `feature/accounts/`

> Part of [`feature/`](../feature.md)  
> **Measured:** 41 tracked files — 20× `.xml`, 20× `.kt`, 1× `.kts`

**20 Kotlin files** — 3 screen(s), 3 ViewModel(s).

Screens: `AccountDetailScreen`, `AccountsListScreen`, `AddOrEditAccountScreen`

ViewModels: `AccountDetailViewModel`, `AccountsListViewModel`, `EditAccountViewModel`

**Consumes:** `core/store/money`

<!-- tree-scaffold:end -->
## Significance

_Authored below this marker; regeneration never touches it._

<!-- api-docs:begin module=feature/accounts sha=ecc2556a640ae90f9fd3377433ca0a70e43d492b -->
## API reference

_Generated from `feature/accounts` at tree `ecc2556a640a` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

This module is **fork-owned and writable** — the opposite of `core-base/**`. It is published
here as a WORKED EXAMPLE: this is the shape a generator should produce for a new feature,
with its real Screen / ViewModel / Route wiring. Call into `core/**` and `core-base/**`
rather than re-declaring what they already own.

### `feature/accounts/src/commonMain/kotlin/kpt/feature/accounts/di/AccountsModule.kt`

```kotlin
val AccountsModule = module
```
Koin module for the accounts feature (Money Toolkit F1). Wired into the app graph by `cmp-navigation/.../KoinModules.kt` (`featureModule.includes(AccountsModule)`).

### `feature/accounts/src/commonMain/kotlin/kpt/feature/accounts/navigation/AccountsNavigation.kt`

```kotlin
data object AccountsGraphRoute
```
Route for the entire Accounts graph — entry for `NavController.navigateToAccounts`.

```kotlin
data object AccountsListRoute
```
Accounts list — the graph's start destination.

```kotlin
data class AccountDetailRoute(val accountId: String)
```
Route for one account's detail.

```kotlin
data class AccountAddEditRoute(val accountId: String? = null)
```
Add-or-edit screen. `accountId == null` means "create new"; non-null means "edit existing".

```kotlin
fun NavController.navigateToAccounts(navOptions: NavOptions? = null)
```
Entry point — jump into the accounts graph (e.g. from the Home net-worth card or the Money tab).

```kotlin
fun NavGraphBuilder.accountsGraph(navController: NavController)
```
Wires the self-contained accounts graph into a parent `NavGraphBuilder`.

### `feature/accounts/src/commonMain/kotlin/kpt/feature/accounts/ui/AccountDetailScreen.kt`

```kotlin
fun AccountDetailScreen(
```
One account's detail: a balance hero, the balance-trend sparkline, the balance-history list, and "Update balance" / "Delete" actions (edit + delete also sit in the top bar).

<details><summary>Used in the template — <code>feature/accounts/src/commonMain/kotlin/kpt/feature/accounts/navigation/AccountsNavigation.kt:73</code></summary>

```kotlin
        composableWithPushTransitions<AccountDetailRoute> { entry ->
            val route = entry.toRoute<AccountDetailRoute>()
            AccountDetailScreen(
                accountId = route.accountId,
                onBackClick = { navController.popBackStackSafely() },
                onEditClick = { accountId -> navController.navigate(AccountAddEditRoute(accountId = accountId)) },
                onDeleted = { navController.popBackStackSafely() },
```

</details>

### `feature/accounts/src/commonMain/kotlin/kpt/feature/accounts/ui/AccountDetailViewModel.kt`

```kotlin
class AccountDetailViewModel(
```
ViewModel for `AccountDetailScreen` — the SINGLE-KEY DETAIL read shape, plus the balance-update mutation and delete.

<details><summary>Used in the template — <code>feature/accounts/src/commonMain/kotlin/kpt/feature/accounts/di/AccountsModule.kt:31</code></summary>

```kotlin
    viewModel { AccountsListViewModel(repository = get()) }
    viewModel { params ->
        AccountDetailViewModel(repository = get(), accountId = params.get())
    }
    viewModel { params ->
        EditAccountViewModel(repository = get(), accountId = params.getOrNull())
    }
```

</details>

```kotlin
sealed interface AccountDetailAction
```
Action sealed-hierarchy for the account-detail MVI loop.

### `feature/accounts/src/commonMain/kotlin/kpt/feature/accounts/ui/AccountsListScreen.kt`

```kotlin
fun AccountsListScreen(
```
The accounts list: a net-worth hero (assets minus liabilities + a trend sparkline) above the user's accounts, grouped-by-kind order, with an "Add account" FAB.

<details><summary>Used in the template — <code>feature/accounts/src/commonMain/kotlin/kpt/feature/accounts/navigation/AccountsNavigation.kt:65</code></summary>

```kotlin
    navigation<AccountsGraphRoute>(startDestination = AccountsListRoute) {
        composableWithPushTransitions<AccountsListRoute> {
            AccountsListScreen(
                onBackClick = { navController.popBackStackSafely() },
                onAddAccountClick = { navController.navigate(AccountAddEditRoute()) },
                onAccountClick = { accountId -> navController.navigate(AccountDetailRoute(accountId)) },
            )
```

</details>

### `feature/accounts/src/commonMain/kotlin/kpt/feature/accounts/ui/AccountsListViewModel.kt`

```kotlin
class AccountsListViewModel(
```
Read-side ViewModel for `AccountsListScreen` — the LOCAL-LIST read shape.

<details><summary>Used in the template — <code>feature/accounts/src/commonMain/kotlin/kpt/feature/accounts/di/AccountsModule.kt:29</code></summary>

```kotlin
 */
val AccountsModule = module {
    viewModel { AccountsListViewModel(repository = get()) }
    viewModel { params ->
        AccountDetailViewModel(repository = get(), accountId = params.get())
    }
    viewModel { params ->
```

</details>

```kotlin
data class AccountsListUiState(
```
Aggregated read-model for the accounts list: the user's accounts plus the net-worth header figures (assets minus liabilities) rendered in the hero at the top of the screen.

<details><summary>Used in the template — <code>feature/accounts/src/commonMain/kotlin/kpt/feature/accounts/ui/AccountsListScreen.kt:175</code></summary>

```kotlin

@Composable
internal fun NetWorthHero(ui: AccountsListUiState, trend: List<Double>) {
    val sp = MaterialTheme.spacing
    HeroCard(modifier = Modifier.testTag(TestTags.AccountsList.NET_WORTH)) {
        Column(verticalArrangement = Arrangement.spacedBy(sp.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sp.sm)) {
```

</details>

### `feature/accounts/src/commonMain/kotlin/kpt/feature/accounts/ui/AddOrEditAccountScreen.kt`

```kotlin
fun AddOrEditAccountScreen(
```
Combined add/edit account form. `accountId == null` → add; non-null → edit (the VM hydrates once). Save runs the `SubmitHandler`; on `SubmitState.Submitted` the screen calls `onSaved` to pop back.

<details><summary>Used in the template — <code>feature/accounts/src/commonMain/kotlin/kpt/feature/accounts/navigation/AccountsNavigation.kt:82</code></summary>

```kotlin
        composableWithPushTransitions<AccountAddEditRoute> { entry ->
            val route = entry.toRoute<AccountAddEditRoute>()
            AddOrEditAccountScreen(
                accountId = route.accountId,
                onBackClick = { navController.popBackStackSafely() },
                onSaved = { navController.popBackStackSafely() },
            )
```

</details>

### `feature/accounts/src/commonMain/kotlin/kpt/feature/accounts/ui/EditAccountViewModel.kt`

```kotlin
class EditAccountViewModel(
```
ViewModel for `AddOrEditAccountScreen` — the INPUT/FORM shape (add or edit an account). Form fields are Compose snapshot state (`name`, `kind`, `currency`, `balanceText`).

<details><summary>Used in the template — <code>feature/accounts/src/commonMain/kotlin/kpt/feature/accounts/di/AccountsModule.kt:34</code></summary>

```kotlin
    }
    viewModel { params ->
        EditAccountViewModel(repository = get(), accountId = params.getOrNull())
    }
}
```

</details>

### `feature/accounts/src/commonMain/kotlin/kpt/feature/accounts/ui/TestTags.kt`

```kotlin
object TestTags
```
Append-only test-tag registry for the accounts feature (Money Toolkit F1). Consumed by per-screen Compose UI tests in `feature/accounts/src/commonTest/` and by the on-device Maestro flow.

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

- `const val LIST: String = "accounts_list"` — The scrollable list hosting the account rows.
- `const val ROW: String = "accounts_list_row"` — Per-row tag prefix. Full tag = `"${ROW}_${account.id}"`.
- `const val FAB: String = "accounts_list_fab"` — Extended FAB that opens the "Add account" screen.
- `const val NET_WORTH: String = "accounts_list_net_worth"` — The net-worth hero header.
- `const val EMPTY_CTA: String = "accounts_list_empty_cta"` — Empty-state call-to-action ("Add your first account").
- `const val SCAFFOLD: String = "account_detail_scaffold"` — Root scaffold — always visible once composed.
- `const val UPDATE_BALANCE: String = "account_detail_update_balance"` — "Update balance" action.
- `const val EDIT: String = "account_detail_edit"` — Edit action in the top bar.
- `const val DELETE: String = "account_detail_delete"` — Delete action in the top bar.
- `const val DELETE_CONFIRM: String = "account_detail_delete_confirm"` — Confirm button in the delete-account dialog.
- `const val SCAFFOLD: String = "account_form_scaffold"` — Root scaffold — always visible once composed.
- `const val NAME: String = "account_form_name"` — The name text field.
- `const val KIND: String = "account_form_kind"` — The kind picker.
- `const val CURRENCY: String = "account_form_currency"` — The currency text field.
  _…more members; read the file._

---

_10 type(s), 20 function(s)/property(ies); 30 carry KDoc at source; 0 authored example(s); 8 live call site(s)._
<!-- api-docs:end -->
