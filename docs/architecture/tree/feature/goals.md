# `feature/goals/`

> Part of [`feature/`](../feature.md)  
> **Measured:** 42 tracked files — 21× `.kt`, 20× `.xml`, 1× `.kts`

**21 Kotlin files** — 4 screen(s), 4 ViewModel(s).

Screens: `AddContributionScreen`, `AddOrEditGoalScreen`, `GoalDetailScreen`, `GoalsListScreen`

ViewModels: `AddContributionViewModel`, `EditGoalViewModel`, `GoalDetailViewModel`, `GoalsListViewModel`

**Consumes:** `core/store/goals`, `core/store/money`

<!-- tree-scaffold:end -->
## Significance

_Authored below this marker; regeneration never touches it._

<!-- api-docs:begin module=feature/goals sha=7fbe03d30f4702aeca0a664b5016a1bf6cf717e1 -->
## API reference

_Generated from `feature/goals` at tree `7fbe03d30f47` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

This module is **fork-owned and writable** — the opposite of `core-base/**`. It is published
here as a WORKED EXAMPLE: this is the shape a generator should produce for a new feature,
with its real Screen / ViewModel / Route wiring. Call into `core/**` and `core-base/**`
rather than re-declaring what they already own.

### `feature/goals/src/commonMain/kotlin/kpt/feature/goals/di/GoalsModule.kt`

```kotlin
val GoalsModule = module
```
Koin module for the goals feature (Money Toolkit F3). Wired into the app graph by `cmp-navigation/.../KoinModules.kt` (`featureModule.includes(GoalsModule)`).

### `feature/goals/src/commonMain/kotlin/kpt/feature/goals/navigation/GoalsNavigation.kt`

```kotlin
data object GoalsGraphRoute
```
Route for the entire Goals graph — entry for `NavController.navigateToGoals`.

```kotlin
data object GoalsListRoute
```
Goals list — the graph's start destination.

```kotlin
data class GoalDetailRoute(val goalId: String)
```
Route for one goal's detail.

```kotlin
data class GoalAddEditRoute(val goalId: String? = null)
```
Add-or-edit screen. `goalId == null` means "create new"; non-null means "edit existing".

```kotlin
data class ContributionAddRoute(val goalId: String)
```
Log a contribution toward a goal.

```kotlin
fun NavController.navigateToGoals(navOptions: NavOptions? = null)
```
Entry point — jump into the goals graph (e.g. from the Money tab / Home).

```kotlin
fun NavGraphBuilder.goalsGraph(navController: NavController)
```
Wires the self-contained goals graph into a parent `NavGraphBuilder`. `@FeatureDestination`: the KSP aggregator registers it in the generated feature registry with zero app-shell edit — the annotate-and-done ergonomic.

### `feature/goals/src/commonMain/kotlin/kpt/feature/goals/ui/AddContributionScreen.kt`

```kotlin
fun AddContributionScreen(
```
Log a contribution toward a goal: an amount and an optional source account (debited via the F1 balance seam). Save wraps a local Room commit in `SubmitButton`; on success the screen pops back.

<details><summary>Used in the template — <code>feature/goals/src/commonMain/kotlin/kpt/feature/goals/navigation/GoalsNavigation.kt:100</code></summary>

```kotlin
        composableWithPushTransitions<ContributionAddRoute> { entry ->
            val route = entry.toRoute<ContributionAddRoute>()
            AddContributionScreen(
                goalId = route.goalId,
                onBackClick = { navController.popBackStackSafely() },
                onSaved = { navController.popBackStackSafely() },
            )
```

</details>

### `feature/goals/src/commonMain/kotlin/kpt/feature/goals/ui/AddContributionViewModel.kt`

```kotlin
class AddContributionViewModel(
```
ViewModel for `AddContributionScreen` — the INPUT/FORM shape (log a contribution toward a goal). Fields are Compose snapshot state (`amountText`, `accountId`); `accountOptions` lists the F1 accounts for the optional source-account picker.

<details><summary>Used in the template — <code>feature/goals/src/commonMain/kotlin/kpt/feature/goals/di/GoalsModule.kt:39</code></summary>

```kotlin
    }
    viewModel { params ->
        AddContributionViewModel(
            goalRepository = get(),
            accountRepository = get(),
            goalId = params.get(),
        )
```

</details>

### `feature/goals/src/commonMain/kotlin/kpt/feature/goals/ui/AddOrEditGoalScreen.kt`

```kotlin
fun AddOrEditGoalScreen(
```
Add or edit a savings goal: name, target amount, and an optional target date. Save wraps a local Room commit in `SubmitButton` (`SubmitState`); on success the screen pops back.

<details><summary>Used in the template — <code>feature/goals/src/commonMain/kotlin/kpt/feature/goals/navigation/GoalsNavigation.kt:92</code></summary>

```kotlin
        composableWithPushTransitions<GoalAddEditRoute> { entry ->
            val route = entry.toRoute<GoalAddEditRoute>()
            AddOrEditGoalScreen(
                goalId = route.goalId,
                onBackClick = { navController.popBackStackSafely() },
                onSaved = { navController.popBackStackSafely() },
            )
```

</details>

### `feature/goals/src/commonMain/kotlin/kpt/feature/goals/ui/EditGoalViewModel.kt`

```kotlin
class EditGoalViewModel(
```
ViewModel for `AddOrEditGoalScreen` — the INPUT/FORM shape (add or edit a goal). Form fields are Compose snapshot state (`nameText`, `targetText`, `targetDateText`).

<details><summary>Used in the template — <code>feature/goals/src/commonMain/kotlin/kpt/feature/goals/di/GoalsModule.kt:36</code></summary>

```kotlin
    }
    viewModel { params ->
        EditGoalViewModel(goalRepository = get(), goalId = params.getOrNull())
    }
    viewModel { params ->
        AddContributionViewModel(
            goalRepository = get(),
```

</details>

### `feature/goals/src/commonMain/kotlin/kpt/feature/goals/ui/GoalDetailScreen.kt`

```kotlin
fun GoalDetailScreen(
```
One goal in detail: a progress hero (saved / target, percent, bar, projected completion or "Reached"), the contribution history, and edit / delete actions plus a primary "Add contribution".

<details><summary>Used in the template — <code>feature/goals/src/commonMain/kotlin/kpt/feature/goals/navigation/GoalsNavigation.kt:82</code></summary>

```kotlin
        composableWithPushTransitions<GoalDetailRoute> { entry ->
            val route = entry.toRoute<GoalDetailRoute>()
            GoalDetailScreen(
                goalId = route.goalId,
                onBackClick = { navController.popBackStackSafely() },
                onEditClick = { id -> navController.navigate(GoalAddEditRoute(goalId = id)) },
                onAddContributionClick = { id -> navController.navigate(ContributionAddRoute(goalId = id)) },
```

</details>

### `feature/goals/src/commonMain/kotlin/kpt/feature/goals/ui/GoalDetailViewModel.kt`

```kotlin
class GoalDetailViewModel(
```
Read-side ViewModel for `GoalDetailScreen` — the DETAIL read shape plus a delete action. `goal` is the single-goal offline stream the screen renders via `ScreenContent` (Empty when the id is absent/deleted).

<details><summary>Used in the template — <code>feature/goals/src/commonMain/kotlin/kpt/feature/goals/di/GoalsModule.kt:33</code></summary>

```kotlin
    viewModel { GoalsListViewModel(goalRepository = get()) }
    viewModel { params ->
        GoalDetailViewModel(goalRepository = get(), goalId = params.get())
    }
    viewModel { params ->
        EditGoalViewModel(goalRepository = get(), goalId = params.getOrNull())
    }
```

</details>

```kotlin
data class GoalDetailUiState(
```
The goal-detail read-model: the goal (the screen folds in saved + contributions for the hero).

<details><summary>Used in the template — <code>feature/goals/src/commonMain/kotlin/kpt/feature/goals/ui/GoalDetailScreen.kt:205</code></summary>

```kotlin
        initialValue = kpt.core.base.store.screen.ScreenState.Loading,
    )
    val name = (state as? kpt.core.base.store.screen.ScreenState.Content<GoalDetailUiState>)?.data?.goal?.name
    Text(
        text = name.orEmpty(),
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    )
```

</details>

### `feature/goals/src/commonMain/kotlin/kpt/feature/goals/ui/GoalsListScreen.kt`

```kotlin
fun GoalsListScreen(
```
The savings-goals list: a "Total saved" hero above the goal cards, each with a progress bar and a projected-completion estimate or a "Reached" chip. An "Add goal" FAB opens the create form; a card tap opens the goal detail.

<details><summary>Used in the template — <code>feature/goals/src/commonMain/kotlin/kpt/feature/goals/navigation/GoalsNavigation.kt:74</code></summary>

```kotlin
    navigation<GoalsGraphRoute>(startDestination = GoalsListRoute) {
        composableWithPushTransitions<GoalsListRoute> {
            GoalsListScreen(
                onBackClick = { navController.popBackStackSafely() },
                onAddGoalClick = { navController.navigate(GoalAddEditRoute()) },
                onGoalClick = { id -> navController.navigate(GoalDetailRoute(id)) },
            )
```

</details>

### `feature/goals/src/commonMain/kotlin/kpt/feature/goals/ui/GoalsListViewModel.kt`

```kotlin
class GoalsListViewModel(
```
Read-side ViewModel for `GoalsListScreen` — the LOCAL-LIST read shape. `goals` is the offline-local `GoalRepository.goals` stream the screen renders via `ScreenContent` (Loading / Empty / Error owned by the stream).

<details><summary>Used in the template — <code>feature/goals/src/commonMain/kotlin/kpt/feature/goals/di/GoalsModule.kt:31</code></summary>

```kotlin
 */
val GoalsModule = module {
    viewModel { GoalsListViewModel(goalRepository = get()) }
    viewModel { params ->
        GoalDetailViewModel(goalRepository = get(), goalId = params.get())
    }
    viewModel { params ->
```

</details>

```kotlin
data class GoalsListUiState(
```
The goals-list read-model: every goal (the screen folds in each goal's saved total for progress).

<details><summary>Used in the template — <code>feature/goals/src/commonTest/kotlin/kpt/feature/goals/ui/GoalsListViewModelTest.kt:63</code></summary>

```kotlin
        vm.goals.state.test {
            var s = awaitItem()
            while (s !is ScreenState.Content<GoalsListUiState>) s = awaitItem()
            assertEquals(2, s.data.goals.size)
            cancelAndIgnoreRemainingEvents()
        }
        vm.savedByGoal.test {
```

</details>

### `feature/goals/src/commonMain/kotlin/kpt/feature/goals/ui/TestTags.kt`

```kotlin
object TestTags
```
Append-only test-tag registry for the goals feature (Money Toolkit F3). Consumed by per-screen Compose UI tests in `feature/goals/src/commonTest/` and by the on-device Maestro flow.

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

- `const val LIST: String = "goals_list"` — The scrollable list hosting the goal cards.
- `const val ROW: String = "goals_list_row"` — Per-row tag prefix. Full tag = `"${ROW}_${goal.id}"`.
- `const val FAB: String = "goals_list_fab"` — Extended FAB that opens the "Add goal" screen.
- `const val HERO: String = "goals_list_hero"` — The total-saved hero header.
- `const val EMPTY_CTA: String = "goals_list_empty_cta"` — Empty-state call-to-action ("Set your first goal").
- `const val SCAFFOLD: String = "goal_detail_scaffold"` — Root scaffold — always visible once composed.
- `const val EDIT: String = "goal_detail_edit"` — Edit action in the top bar.
- `const val DELETE: String = "goal_detail_delete"` — Delete action in the top bar.
- `const val DELETE_CONFIRM: String = "goal_detail_delete_confirm"` — Confirm button in the delete-goal dialog.
- `const val ADD_CONTRIBUTION: String = "goal_detail_add_contribution"` — The "Add contribution" primary button.
- `const val SCAFFOLD: String = "goal_form_scaffold"` — Root scaffold — always visible once composed.
- `const val NAME: String = "goal_form_name"` — The goal-name field.
- `const val TARGET: String = "goal_form_target"` — The target-amount field.
- `const val DATE: String = "goal_form_date"` — The optional target-date field.
  _…more members; read the file._

---

_12 type(s), 21 function(s)/property(ies); 33 carry KDoc at source; 0 authored example(s); 11 live call site(s)._
<!-- api-docs:end -->
