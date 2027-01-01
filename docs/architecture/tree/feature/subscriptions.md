# `feature/subscriptions/`

> Part of [`feature/`](../feature.md)  
> **Measured:** 42 tracked files — 21× `.kt`, 20× `.xml`, 1× `.kts`

**21 Kotlin files** — 4 screen(s), 4 ViewModel(s).

Screens: `AddOrEditSubscriptionScreen`, `MarkPaidScreen`, `SubscriptionDetailScreen`, `SubscriptionsListScreen`

ViewModels: `EditSubscriptionViewModel`, `MarkPaidViewModel`, `SubscriptionDetailViewModel`, `SubscriptionsListViewModel`

**Consumes:** `core/store/money`, `core/store/subscriptions`

<!-- tree-scaffold:end -->
## Significance

_Authored below this marker; regeneration never touches it._

<!-- api-docs:begin module=feature/subscriptions sha=0c2b623f49157c8ca9415c7393b14297344b393d -->
## API reference

_Generated from `feature/subscriptions` at tree `0c2b623f4915` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

This module is **fork-owned and writable** — the opposite of `core-base/**`. It is published
here as a WORKED EXAMPLE: this is the shape a generator should produce for a new feature,
with its real Screen / ViewModel / Route wiring. Call into `core/**` and `core-base/**`
rather than re-declaring what they already own.

### `feature/subscriptions/src/commonMain/kotlin/kpt/feature/subscriptions/di/SubscriptionsModule.kt`

```kotlin
val SubscriptionsModule = module
```
Koin module for the subscriptions feature (Money Toolkit F5). Auto-included by the `@FeatureDestination` KSP aggregator (GeneratedFeatureKoinBindings).

### `feature/subscriptions/src/commonMain/kotlin/kpt/feature/subscriptions/navigation/SubscriptionsNavigation.kt`

```kotlin
data object SubscriptionsGraphRoute
```
Route for the entire Subscriptions graph — entry for `NavController.navigateToSubscriptions`.

```kotlin
data object SubscriptionsListRoute
```
Bills & subscriptions list — the graph's start destination.

```kotlin
data class SubscriptionDetailRoute(val subscriptionId: String)
```
Route for one item's detail.

```kotlin
data class SubscriptionAddEditRoute(val subscriptionId: String? = null)
```
Add-or-edit screen. `subscriptionId == null` means "create new"; non-null means "edit existing".

```kotlin
data class SubscriptionPayRoute(val subscriptionId: String)
```
Mark an item paid.

```kotlin
fun NavController.navigateToSubscriptions(navOptions: NavOptions? = null)
```
Entry point — jump into the subscriptions graph (e.g. from the Money tab / Home).

```kotlin
fun NavGraphBuilder.subscriptionsGraph(navController: NavController)
```
Wires the self-contained subscriptions graph into a parent `NavGraphBuilder`. `@FeatureDestination`: the KSP aggregator registers it in the generated feature registry with zero app-shell edit.

### `feature/subscriptions/src/commonMain/kotlin/kpt/feature/subscriptions/ui/AddOrEditSubscriptionScreen.kt`

```kotlin
fun AddOrEditSubscriptionScreen(
```
Add or edit a bill / subscription: name, a Bill/Subscription toggle, amount, a Weekly/Monthly/ Yearly cadence toggle, an optional next-due date, and an optional category. Save upserts via `SubmitButton`; on success the screen pops back.

<details><summary>Used in the template — <code>feature/subscriptions/src/commonMain/kotlin/kpt/feature/subscriptions/navigation/SubscriptionsNavigation.kt:91</code></summary>

```kotlin
        composableWithPushTransitions<SubscriptionAddEditRoute> { entry ->
            val route = entry.toRoute<SubscriptionAddEditRoute>()
            AddOrEditSubscriptionScreen(
                subscriptionId = route.subscriptionId,
                onBackClick = { navController.popBackStackSafely() },
                onSaved = { navController.popBackStackSafely() },
            )
```

</details>

### `feature/subscriptions/src/commonMain/kotlin/kpt/feature/subscriptions/ui/EditSubscriptionViewModel.kt`

```kotlin
class EditSubscriptionViewModel(
```
ViewModel for `AddOrEditSubscriptionScreen` (INPUT/FORM). Fields are Compose snapshot state. In edit mode the form hydrates once from the item.

<details><summary>Used in the template — <code>feature/subscriptions/src/commonMain/kotlin/kpt/feature/subscriptions/di/SubscriptionsModule.kt:32</code></summary>

```kotlin
    }
    viewModel { params ->
        EditSubscriptionViewModel(subscriptionRepository = get(), subscriptionId = params.getOrNull())
    }
    viewModel { params ->
        MarkPaidViewModel(
            subscriptionRepository = get(),
```

</details>

### `feature/subscriptions/src/commonMain/kotlin/kpt/feature/subscriptions/ui/MarkPaidScreen.kt`

```kotlin
fun MarkPaidScreen(
```
Mark an item paid: an amount (prefilled) and an optional source account (debited via the F1 seam). Save records the payment + advances the next-due date; on success the screen pops back. Built to the Stitch `subscription-pay` frame.

<details><summary>Used in the template — <code>feature/subscriptions/src/commonMain/kotlin/kpt/feature/subscriptions/navigation/SubscriptionsNavigation.kt:99</code></summary>

```kotlin
        composableWithPushTransitions<SubscriptionPayRoute> { entry ->
            val route = entry.toRoute<SubscriptionPayRoute>()
            MarkPaidScreen(
                subscriptionId = route.subscriptionId,
                onBackClick = { navController.popBackStackSafely() },
                onSaved = { navController.popBackStackSafely() },
            )
```

</details>

### `feature/subscriptions/src/commonMain/kotlin/kpt/feature/subscriptions/ui/MarkPaidViewModel.kt`

```kotlin
class MarkPaidViewModel(
```
ViewModel for `MarkPaidScreen` (INPUT/FORM).

<details><summary>Used in the template — <code>feature/subscriptions/src/commonMain/kotlin/kpt/feature/subscriptions/di/SubscriptionsModule.kt:35</code></summary>

```kotlin
    }
    viewModel { params ->
        MarkPaidViewModel(
            subscriptionRepository = get(),
            accountRepository = get(),
            subscriptionId = params.get(),
        )
```

</details>

### `feature/subscriptions/src/commonMain/kotlin/kpt/feature/subscriptions/ui/SubscriptionDetailScreen.kt`

```kotlin
fun SubscriptionDetailScreen(
```
One item in detail: a due hero (amount, cadence, next-due, category), the payment history, edit / delete, and a full-width "Mark paid". Built to the Stitch `subscription-detail` frame.

<details><summary>Used in the template — <code>feature/subscriptions/src/commonMain/kotlin/kpt/feature/subscriptions/navigation/SubscriptionsNavigation.kt:81</code></summary>

```kotlin
        composableWithPushTransitions<SubscriptionDetailRoute> { entry ->
            val route = entry.toRoute<SubscriptionDetailRoute>()
            SubscriptionDetailScreen(
                subscriptionId = route.subscriptionId,
                onBackClick = { navController.popBackStackSafely() },
                onEditClick = { id -> navController.navigate(SubscriptionAddEditRoute(subscriptionId = id)) },
                onMarkPaidClick = { id -> navController.navigate(SubscriptionPayRoute(subscriptionId = id)) },
```

</details>

### `feature/subscriptions/src/commonMain/kotlin/kpt/feature/subscriptions/ui/SubscriptionDetailViewModel.kt`

```kotlin
class SubscriptionDetailViewModel(
```
Read-side ViewModel for `SubscriptionDetailScreen` plus a delete action.

<details><summary>Used in the template — <code>feature/subscriptions/src/commonMain/kotlin/kpt/feature/subscriptions/di/SubscriptionsModule.kt:29</code></summary>

```kotlin
    viewModel { SubscriptionsListViewModel(subscriptionRepository = get()) }
    viewModel { params ->
        SubscriptionDetailViewModel(subscriptionRepository = get(), subscriptionId = params.get())
    }
    viewModel { params ->
        EditSubscriptionViewModel(subscriptionRepository = get(), subscriptionId = params.getOrNull())
    }
```

</details>

```kotlin
data class SubscriptionDetailUiState(
```
The subscription-detail read-model: the item (the screen reads payments separately).

<details><summary>Used in the template — <code>feature/subscriptions/src/commonMain/kotlin/kpt/feature/subscriptions/ui/SubscriptionDetailScreen.kt:197</code></summary>

```kotlin
private fun SubscriptionDetailTitle(viewModel: SubscriptionDetailViewModel) {
    val state by viewModel.subscription.state.collectAsStateWithLifecycle(initialValue = ScreenState.Loading)
    val name = (state as? ScreenState.Content<SubscriptionDetailUiState>)?.data?.subscription?.name
    Text(
        text = name.orEmpty(),
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    )
```

</details>

### `feature/subscriptions/src/commonMain/kotlin/kpt/feature/subscriptions/ui/SubscriptionsListScreen.kt`

```kotlin
fun SubscriptionsListScreen(
```
The bills & subscriptions list: a monthly-cost hero (total normalized spend + item count), then items grouped under Overdue / Due soon / Upcoming. An "Add" FAB; tap a card → detail.

<details><summary>Used in the template — <code>feature/subscriptions/src/commonMain/kotlin/kpt/feature/subscriptions/navigation/SubscriptionsNavigation.kt:73</code></summary>

```kotlin
    navigation<SubscriptionsGraphRoute>(startDestination = SubscriptionsListRoute) {
        composableWithPushTransitions<SubscriptionsListRoute> {
            SubscriptionsListScreen(
                onBackClick = { navController.popBackStackSafely() },
                onAddClick = { navController.navigate(SubscriptionAddEditRoute()) },
                onItemClick = { id -> navController.navigate(SubscriptionDetailRoute(id)) },
            )
```

</details>

### `feature/subscriptions/src/commonMain/kotlin/kpt/feature/subscriptions/ui/SubscriptionsListViewModel.kt`

```kotlin
class SubscriptionsListViewModel(
```
Read-side ViewModel for `SubscriptionsListScreen`.

<details><summary>Used in the template — <code>feature/subscriptions/src/commonMain/kotlin/kpt/feature/subscriptions/di/SubscriptionsModule.kt:27</code></summary>

```kotlin
 */
val SubscriptionsModule = module {
    viewModel { SubscriptionsListViewModel(subscriptionRepository = get()) }
    viewModel { params ->
        SubscriptionDetailViewModel(subscriptionRepository = get(), subscriptionId = params.get())
    }
    viewModel { params ->
```

</details>

```kotlin
data class SubscriptionsListUiState(
```
The subscriptions-list read-model: every item (the screen buckets by due date).

<details><summary>Used in the template — <code>feature/subscriptions/src/commonTest/kotlin/kpt/feature/subscriptions/ui/SubscriptionsListViewModelTest.kt:62</code></summary>

```kotlin
        vm.subscriptions.state.test {
            var s = awaitItem()
            while (s !is ScreenState.Content<SubscriptionsListUiState>) s = awaitItem()
            assertEquals(2, s.data.items.size)
            cancelAndIgnoreRemainingEvents()
        }
        vm.totalMonthlyCost.test {
```

</details>

### `feature/subscriptions/src/commonMain/kotlin/kpt/feature/subscriptions/ui/TestTags.kt`

```kotlin
object TestTags
```
Append-only test-tag registry for the subscriptions feature (Money Toolkit F5). Consumed by per-screen Compose UI tests + the Maestro flow. APPEND-ONLY (RULE-KMP-COMPOSE-UITEST-001 CU-5).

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

- `const val LIST: String = "subscriptions_list"` — The scrollable list of item cards.
- `const val ROW: String = "subscriptions_list_row"` — Per-row tag prefix. Full tag = `"${ROW}_${item.id}"`.
- `const val FAB: String = "subscriptions_list_fab"` — Extended FAB that opens the "Add" screen.
- `const val HERO: String = "subscriptions_list_hero"` — The monthly-cost hero header.
- `const val SCAFFOLD: String = "subscription_detail_scaffold"` — Root scaffold — always visible once composed.
- `const val EDIT: String = "subscription_detail_edit"` — Edit action in the top bar.
- `const val DELETE: String = "subscription_detail_delete"` — Delete action in the top bar.
- `const val DELETE_CONFIRM: String = "subscription_detail_delete_confirm"` — Confirm button in the delete dialog.
- `const val MARK_PAID: String = "subscription_detail_mark_paid"` — The "Mark paid" primary button.
- `const val SCAFFOLD: String = "subscription_form_scaffold"` — Root scaffold.
- `const val NAME: String = "subscription_form_name"` — The name field.
- `const val KIND: String = "subscription_form_kind"` — The bill/subscription toggle.
- `const val AMOUNT: String = "subscription_form_amount"` — The amount field.
- `const val CADENCE: String = "subscription_form_cadence"` — The weekly/monthly/yearly cadence toggle.
  _…more members; read the file._

---

_12 type(s), 21 function(s)/property(ies); 33 carry KDoc at source; 0 authored example(s); 11 live call site(s)._
<!-- api-docs:end -->
