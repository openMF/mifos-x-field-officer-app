# `feature/investments/`

> Part of [`feature/`](../feature.md)  
> **Measured:** 40 tracked files — 20× `.xml`, 19× `.kt`, 1× `.kts`

**19 Kotlin files** — 4 screen(s), 4 ViewModel(s).

Screens: `AddOrEditHoldingScreen`, `AddWatchSymbolScreen`, `HoldingDetailScreen`, `PortfolioListScreen`

ViewModels: `AddWatchSymbolViewModel`, `EditHoldingViewModel`, `HoldingDetailViewModel`, `PortfolioListViewModel`

**Consumes:** `core/store/investments`

<!-- tree-scaffold:end -->
## Significance

_Authored below this marker; regeneration never touches it._

<!-- api-docs:begin module=feature/investments sha=b0352a9bd3158307430ca77c77598942740bf1fe -->
## API reference

_Generated from `feature/investments` at tree `b0352a9bd315` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

This module is **fork-owned and writable** — the opposite of `core-base/**`. It is published
here as a WORKED EXAMPLE: this is the shape a generator should produce for a new feature,
with its real Screen / ViewModel / Route wiring. Call into `core/**` and `core-base/**`
rather than re-declaring what they already own.

### `feature/investments/src/commonMain/kotlin/kpt/feature/investments/di/InvestmentsModule.kt`

```kotlin
val InvestmentsModule = module
```
Koin module for the investments feature (Money Toolkit F6). Auto-included by the `@FeatureDestination` KSP aggregator (GeneratedFeatureKoinBindings).

### `feature/investments/src/commonMain/kotlin/kpt/feature/investments/navigation/InvestmentsNavigation.kt`

```kotlin
data object InvestmentsGraphRoute
```
Route for the entire Investments graph — entry for `NavController.navigateToInvestments`.

```kotlin
data object PortfolioListRoute
```
Portfolio list — the graph's start destination.

```kotlin
data class HoldingDetailRoute(val holdingId: String)
```
Route for one holding's detail.

```kotlin
data class HoldingAddEditRoute(val holdingId: String? = null)
```
Add-or-edit screen. `holdingId == null` means "create new"; non-null means "edit existing".

```kotlin
data object WatchlistAddRoute
```
Add a symbol to the watchlist.

```kotlin
fun NavController.navigateToInvestments(navOptions: NavOptions? = null)
```
Entry point — jump into the investments graph (e.g. from the Money tab / Home).

```kotlin
fun NavGraphBuilder.investmentsGraph(navController: NavController)
```
Wires the self-contained investments graph into a parent `NavGraphBuilder`. `@FeatureDestination`: the KSP aggregator registers it in the generated feature registry with zero app-shell edit.

### `feature/investments/src/commonMain/kotlin/kpt/feature/investments/ui/AddOrEditHoldingScreen.kt`

```kotlin
fun AddOrEditHoldingScreen(
```
Add or edit a holding: symbol (price-feed id), quantity, and cost basis per unit. Save upserts via `SubmitButton`; on success the screen pops back. Built to the Stitch `holding-addedit` frame.

<details><summary>Used in the template — <code>feature/investments/src/commonMain/kotlin/kpt/feature/investments/navigation/InvestmentsNavigation.kt:87</code></summary>

```kotlin
        composableWithPushTransitions<HoldingAddEditRoute> { entry ->
            val route = entry.toRoute<HoldingAddEditRoute>()
            AddOrEditHoldingScreen(
                holdingId = route.holdingId,
                onBackClick = { navController.popBackStackSafely() },
                onSaved = { navController.popBackStackSafely() },
            )
```

</details>

### `feature/investments/src/commonMain/kotlin/kpt/feature/investments/ui/AddWatchSymbolScreen.kt`

```kotlin
fun AddWatchSymbolScreen(
```
Add a symbol to the watchlist (no position). Submit inserts a watch symbol; on success the screen pops back. Built to the Stitch `watchlist-add` frame.

<details><summary>Used in the template — <code>feature/investments/src/commonMain/kotlin/kpt/feature/investments/navigation/InvestmentsNavigation.kt:94</code></summary>

```kotlin
        }
        composableWithPushTransitions<WatchlistAddRoute> {
            AddWatchSymbolScreen(
                onBackClick = { navController.popBackStackSafely() },
                onSaved = { navController.popBackStackSafely() },
            )
        }
```

</details>

### `feature/investments/src/commonMain/kotlin/kpt/feature/investments/ui/AddWatchSymbolViewModel.kt`

```kotlin
class AddWatchSymbolViewModel(
```
ViewModel for `AddWatchSymbolScreen` (INPUT/FORM). Adds a symbol to the watchlist (no position). `symbolText` is the price-feed id; the display name is derived from it. `saveSubmit` inserts a `WatchSymbol` via the repository.

<details><summary>Used in the template — <code>feature/investments/src/commonMain/kotlin/kpt/feature/investments/di/InvestmentsModule.kt:34</code></summary>

```kotlin
        EditHoldingViewModel(holdingRepository = get(), holdingId = params.getOrNull())
    }
    viewModel { AddWatchSymbolViewModel(holdingRepository = get()) }
}
```

</details>

### `feature/investments/src/commonMain/kotlin/kpt/feature/investments/ui/EditHoldingViewModel.kt`

```kotlin
class EditHoldingViewModel(
```
ViewModel for `AddOrEditHoldingScreen` (INPUT/FORM). Fields are Compose snapshot state. In edit mode the form hydrates once from the holding. `symbol` is the price-feed id (lower-cased); the display name is derived from it on add.

<details><summary>Used in the template — <code>feature/investments/src/commonMain/kotlin/kpt/feature/investments/di/InvestmentsModule.kt:32</code></summary>

```kotlin
    }
    viewModel { params ->
        EditHoldingViewModel(holdingRepository = get(), holdingId = params.getOrNull())
    }
    viewModel { AddWatchSymbolViewModel(holdingRepository = get()) }
}
```

</details>

### `feature/investments/src/commonMain/kotlin/kpt/feature/investments/ui/HoldingDetailScreen.kt`

```kotlin
fun HoldingDetailScreen(
```
One holding in detail: a value hero (market value, gain/loss ±%, live price + day change), a simple price line, cost basis + quantity, and edit / delete. Built to the Stitch frame.

<details><summary>Used in the template — <code>feature/investments/src/commonMain/kotlin/kpt/feature/investments/navigation/InvestmentsNavigation.kt:78</code></summary>

```kotlin
        composableWithPushTransitions<HoldingDetailRoute> { entry ->
            val route = entry.toRoute<HoldingDetailRoute>()
            HoldingDetailScreen(
                holdingId = route.holdingId,
                onBackClick = { navController.popBackStackSafely() },
                onEditClick = { id -> navController.navigate(HoldingAddEditRoute(holdingId = id)) },
                onDeleted = { navController.popBackStackSafely() },
```

</details>

### `feature/investments/src/commonMain/kotlin/kpt/feature/investments/ui/HoldingDetailViewModel.kt`

```kotlin
class HoldingDetailViewModel(
```
Read-side ViewModel for `HoldingDetailScreen` plus a delete action. `holding` is the single-holding stream; `quote` is its networked live price (NETWORK_WITH_CACHE); `deleteSubmit` removes the holding and the screen pops back on `Submitted`.

<details><summary>Used in the template — <code>feature/investments/src/commonMain/kotlin/kpt/feature/investments/di/InvestmentsModule.kt:29</code></summary>

```kotlin
    viewModel { PortfolioListViewModel(holdingRepository = get()) }
    viewModel { params ->
        HoldingDetailViewModel(holdingRepository = get(), holdingId = params.get())
    }
    viewModel { params ->
        EditHoldingViewModel(holdingRepository = get(), holdingId = params.getOrNull())
    }
```

</details>

```kotlin
data class HoldingDetailUiState(
```
The holding-detail read-model: the holding (the screen folds in the live quote).

<details><summary>Used in the template — <code>feature/investments/src/commonMain/kotlin/kpt/feature/investments/ui/HoldingDetailScreen.kt:181</code></summary>

```kotlin
private fun HoldingDetailTitle(viewModel: HoldingDetailViewModel) {
    val state by viewModel.holding.state.collectAsStateWithLifecycle(initialValue = ScreenState.Loading)
    val symbol = (state as? ScreenState.Content<HoldingDetailUiState>)?.data?.holding?.symbol
    Text(
        text = symbol?.uppercase().orEmpty(),
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    )
```

</details>

### `feature/investments/src/commonMain/kotlin/kpt/feature/investments/ui/PortfolioListScreen.kt`

```kotlin
fun PortfolioListScreen(
```
The portfolio list: a value hero (total value, total gain/loss, today's change, staleness note), holding cards folded from holdings × live quotes, and a watchlist strip. An "Add holding" FAB; tap a card → detail.

<details><summary>Used in the template — <code>feature/investments/src/commonMain/kotlin/kpt/feature/investments/navigation/InvestmentsNavigation.kt:69</code></summary>

```kotlin
    navigation<InvestmentsGraphRoute>(startDestination = PortfolioListRoute) {
        composableWithPushTransitions<PortfolioListRoute> {
            PortfolioListScreen(
                onBackClick = { navController.popBackStackSafely() },
                onAddHoldingClick = { navController.navigate(HoldingAddEditRoute()) },
                onHoldingClick = { id -> navController.navigate(HoldingDetailRoute(id)) },
                onAddWatchClick = { navController.navigate(WatchlistAddRoute) },
```

</details>

### `feature/investments/src/commonMain/kotlin/kpt/feature/investments/ui/PortfolioListViewModel.kt`

```kotlin
class PortfolioListViewModel(
```
Read-side ViewModel for `PortfolioListScreen`.

<details><summary>Used in the template — <code>feature/investments/src/commonMain/kotlin/kpt/feature/investments/di/InvestmentsModule.kt:27</code></summary>

```kotlin
 */
val InvestmentsModule = module {
    viewModel { PortfolioListViewModel(holdingRepository = get()) }
    viewModel { params ->
        HoldingDetailViewModel(holdingRepository = get(), holdingId = params.get())
    }
    viewModel { params ->
```

</details>

```kotlin
data class PortfolioListUiState(
```
The portfolio-list read-model: every holding (the screen folds quotes + the roll-up).

<details><summary>Used in the template — <code>feature/investments/src/commonTest/kotlin/kpt/feature/investments/ui/PortfolioListViewModelTest.kt:45</code></summary>

```kotlin
        vm.holdings.state.test {
            var s = awaitItem()
            while (s !is ScreenState.Content<PortfolioListUiState>) s = awaitItem()
            assertEquals(2, s.data.holdings.size)
            cancelAndIgnoreRemainingEvents()
        }
    }
```

</details>

### `feature/investments/src/commonMain/kotlin/kpt/feature/investments/ui/TestTags.kt`

```kotlin
object TestTags
```
Append-only test-tag registry for the investments feature (Money Toolkit F6). Consumed by per-screen Compose UI tests + the Maestro flow. APPEND-ONLY (RULE-KMP-COMPOSE-UITEST-001 CU-5).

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

- `const val LIST: String = "portfolio_list"` — The scrollable list of holding cards.
- `const val ROW: String = "portfolio_list_row"` — Per-row tag prefix. Full tag = `"${ROW}_${holding.id}"`.
- `const val FAB: String = "portfolio_list_fab"` — Extended FAB that opens the "Add holding" screen.
- `const val HERO: String = "portfolio_list_hero"` — The portfolio-value hero header.
- `const val WATCHLIST: String = "portfolio_list_watchlist"` — The watchlist strip + its add control.
- `const val WATCHLIST_ADD: String = "portfolio_list_watchlist_add"` — The watchlist "add symbol" control.
- `const val SCAFFOLD: String = "holding_detail_scaffold"` — Root scaffold — always visible once composed.
- `const val EDIT: String = "holding_detail_edit"` — Edit action in the top bar.
- `const val DELETE: String = "holding_detail_delete"` — Delete action in the top bar.
- `const val DELETE_CONFIRM: String = "holding_detail_delete_confirm"` — Confirm button in the delete dialog.
- `const val SCAFFOLD: String = "holding_form_scaffold"` — Root scaffold.
- `const val SYMBOL: String = "holding_form_symbol"` — The symbol field.
- `const val QUANTITY: String = "holding_form_quantity"` — The quantity field.
- `const val COST: String = "holding_form_cost"` — The cost-basis field.
  _…more members; read the file._

---

_12 type(s), 21 function(s)/property(ies); 33 carry KDoc at source; 0 authored example(s); 11 live call site(s)._
<!-- api-docs:end -->
