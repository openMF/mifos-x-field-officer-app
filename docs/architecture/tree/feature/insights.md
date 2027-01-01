# `feature/insights/`

> Part of [`feature/`](../feature.md)  
> **Measured:** 39 tracked files — 20× `.xml`, 18× `.kt`, 1× `.kts`

**18 Kotlin files** — 4 screen(s), 4 ViewModel(s).

Screens: `CashflowTrendScreen`, `InsightsOverviewScreen`, `ReportExportScreen`, `SpendingByCategoryScreen`

ViewModels: `CashflowTrendViewModel`, `InsightsOverviewViewModel`, `ReportExportViewModel`, `SpendingByCategoryViewModel`

**Consumes:** `core/store/insights`

<!-- tree-scaffold:end -->
## Significance

_Authored below this marker; regeneration never touches it._

<!-- api-docs:begin module=feature/insights sha=f3a32f7f2cf1ee397b358e2abce710d7e11ae066 -->
## API reference

_Generated from `feature/insights` at tree `f3a32f7f2cf1` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

This module is **fork-owned and writable** — the opposite of `core-base/**`. It is published
here as a WORKED EXAMPLE: this is the shape a generator should produce for a new feature,
with its real Screen / ViewModel / Route wiring. Call into `core/**` and `core-base/**`
rather than re-declaring what they already own.

### `feature/insights/src/commonMain/kotlin/kpt/feature/insights/di/InsightsModule.kt`

```kotlin
val InsightsModule = module
```
Koin module for the insights feature (Money Toolkit F7). Auto-included by the `@FeatureDestination` KSP aggregator (GeneratedFeatureKoinBindings).

### `feature/insights/src/commonMain/kotlin/kpt/feature/insights/navigation/InsightsNavigation.kt`

```kotlin
data object InsightsGraphRoute
```
Route for the entire Insights graph — entry for `NavController.navigateToInsights`.

```kotlin
data object InsightsOverviewRoute
```
The analytics overview — the graph's start destination.

```kotlin
data class SpendingByCategoryRoute(val period: InsightsPeriod)
```
Spending-by-category drill-down, scoped to a period.

```kotlin
data class CashflowTrendRoute(val period: InsightsPeriod)
```
Cash-flow drill-down, scoped to a period.

```kotlin
data class ReportExportRoute(val period: InsightsPeriod)
```
Report export, pre-selected to a period.

```kotlin
fun NavController.navigateToInsights(navOptions: NavOptions? = null)
```
Entry point — jump into the insights graph (e.g. from the Money tab / Home).

```kotlin
fun NavGraphBuilder.insightsGraph(navController: NavController)
```
Wires the self-contained insights graph into a parent `NavGraphBuilder`. `@FeatureDestination`: the KSP aggregator registers it in the generated feature registry with zero app-shell edit.

### `feature/insights/src/commonMain/kotlin/kpt/feature/insights/ui/CashflowTrendScreen.kt`

```kotlin
fun CashflowTrendScreen(
```
Cash-flow drill-down: per-month net bars (tinted by sign) over the period, with month rows showing income / expense / net below. Built to the Stitch `cashflow-trend` frame.

<details><summary>Used in the template — <code>feature/insights/src/commonMain/kotlin/kpt/feature/insights/navigation/InsightsNavigation.kt:90</code></summary>

```kotlin
        composableWithPushTransitions<CashflowTrendRoute> { entry ->
            val route = entry.toRoute<CashflowTrendRoute>()
            CashflowTrendScreen(
                period = route.period,
                onBackClick = { navController.popBackStackSafely() },
            )
        }
```

</details>

### `feature/insights/src/commonMain/kotlin/kpt/feature/insights/ui/CashflowTrendViewModel.kt`

```kotlin
class CashflowTrendViewModel(
```
Read-side ViewModel for `CashflowTrendScreen`. The `period` is fixed for the screen (carried in from the overview via the nav route). `S = Unit`.

<details><summary>Used in the template — <code>feature/insights/src/commonMain/kotlin/kpt/feature/insights/di/InsightsModule.kt:34</code></summary>

```kotlin
    }
    viewModel { params ->
        CashflowTrendViewModel(insightsRepository = get(), period = params.get<InsightsPeriod>())
    }
    viewModel { params ->
        ReportExportViewModel(insightsRepository = get(), initialPeriod = params.get<InsightsPeriod>())
    }
```

</details>

### `feature/insights/src/commonMain/kotlin/kpt/feature/insights/ui/InsightsOverviewScreen.kt`

```kotlin
fun InsightsOverviewScreen(
```
The analytics overview: a period picker, an income/expense/net hero, a spending-trend sparkline, a top-categories drill-down card and a net-worth drill-down card, with an "Export report" action. Every card drills into a period-scoped detail.

<details><summary>Used in the template — <code>feature/insights/src/commonMain/kotlin/kpt/feature/insights/navigation/InsightsNavigation.kt:74</code></summary>

```kotlin
    navigation<InsightsGraphRoute>(startDestination = InsightsOverviewRoute) {
        composableWithPushTransitions<InsightsOverviewRoute> {
            InsightsOverviewScreen(
                onBackClick = { navController.popBackStackSafely() },
                onCategoriesClick = { period -> navController.navigate(SpendingByCategoryRoute(period)) },
                onNetWorthClick = { period -> navController.navigate(CashflowTrendRoute(period)) },
                onExportClick = { period -> navController.navigate(ReportExportRoute(period)) },
```

</details>

### `feature/insights/src/commonMain/kotlin/kpt/feature/insights/ui/InsightsOverviewViewModel.kt`

```kotlin
class InsightsOverviewViewModel(
```
Read-side ViewModel for `InsightsOverviewScreen`. The selected `InsightsPeriod` is a reactive input (`periodFlow`); the repository `flatMapLatest`-es over it, so changing the period re-folds `overview` without the screen re-subscribing.

<details><summary>Used in the template — <code>feature/insights/src/commonMain/kotlin/kpt/feature/insights/di/InsightsModule.kt:29</code></summary>

```kotlin
 */
val InsightsModule = module {
    viewModel { InsightsOverviewViewModel(insightsRepository = get()) }
    viewModel { params ->
        SpendingByCategoryViewModel(insightsRepository = get(), period = params.get<InsightsPeriod>())
    }
    viewModel { params ->
```

</details>

### `feature/insights/src/commonMain/kotlin/kpt/feature/insights/ui/ReportExportScreen.kt`

```kotlin
fun ReportExportScreen(
```
Report export (the one write-ish surface): pick a period + sections, preview the summary, then share a plain-text report via the platform share sheet. On a successful share the screen pops. Built to the Stitch `report-export` frame.

<details><summary>Used in the template — <code>feature/insights/src/commonMain/kotlin/kpt/feature/insights/navigation/InsightsNavigation.kt:97</code></summary>

```kotlin
        composableWithPushTransitions<ReportExportRoute> { entry ->
            val route = entry.toRoute<ReportExportRoute>()
            ReportExportScreen(
                period = route.period,
                onBackClick = { navController.popBackStackSafely() },
                onExported = { navController.popBackStackSafely() },
            )
```

</details>

### `feature/insights/src/commonMain/kotlin/kpt/feature/insights/ui/ReportExportViewModel.kt`

```kotlin
class ReportExportViewModel(
```
ViewModel for `ReportExportScreen` (the one write-ish surface of F7). Builds a plain-text period report from the live projections and hands it to the platform share sheet (`ShareUtils.shareText`) — there is no DB write.

<details><summary>Used in the template — <code>feature/insights/src/commonMain/kotlin/kpt/feature/insights/di/InsightsModule.kt:37</code></summary>

```kotlin
    }
    viewModel { params ->
        ReportExportViewModel(insightsRepository = get(), initialPeriod = params.get<InsightsPeriod>())
    }
}
```

</details>

```kotlin
data class ReportSections(
```
Which blocks an exported report includes; all on by default.

<details><summary>Used in the template — <code>feature/insights/src/commonMain/kotlin/kpt/feature/insights/ui/ReportExportScreen.kt:182</code></summary>

```kotlin
@Composable
private fun SectionChecks(
    sections: ReportSections,
    onToggle: (ReportSection) -> Unit,
) {
    val sp = MaterialTheme.spacing
    Column(
```

</details>

```kotlin
enum class ReportSection
```
The toggleable report sections, for `ReportExportViewModel.onToggleSection`.

<details><summary>Used in the template — <code>feature/insights/src/commonMain/kotlin/kpt/feature/insights/ui/ReportExportScreen.kt:183</code></summary>

```kotlin
private fun SectionChecks(
    sections: ReportSections,
    onToggle: (ReportSection) -> Unit,
) {
    val sp = MaterialTheme.spacing
    Column(
        modifier = Modifier.fillMaxWidth().testTag(TestTags.ReportExport.SECTIONS),
```

</details>

### `feature/insights/src/commonMain/kotlin/kpt/feature/insights/ui/SpendingByCategoryScreen.kt`

```kotlin
fun SpendingByCategoryScreen(
```
Spending-by-category drill-down: a donut of the period's expense split and a sorted row list (category, amount, % of total, mini bar). Built to the Stitch `spending-by-category` frame.

<details><summary>Used in the template — <code>feature/insights/src/commonMain/kotlin/kpt/feature/insights/navigation/InsightsNavigation.kt:83</code></summary>

```kotlin
        composableWithPushTransitions<SpendingByCategoryRoute> { entry ->
            val route = entry.toRoute<SpendingByCategoryRoute>()
            SpendingByCategoryScreen(
                period = route.period,
                onBackClick = { navController.popBackStackSafely() },
            )
        }
```

</details>

### `feature/insights/src/commonMain/kotlin/kpt/feature/insights/ui/SpendingByCategoryViewModel.kt`

```kotlin
class SpendingByCategoryViewModel(
```
Read-side ViewModel for `SpendingByCategoryScreen`. The `period` is fixed for the screen's lifetime (carried in from the overview via the nav route), so it is a constant single-element flow. `S = Unit`.

<details><summary>Used in the template — <code>feature/insights/src/commonMain/kotlin/kpt/feature/insights/di/InsightsModule.kt:31</code></summary>

```kotlin
    viewModel { InsightsOverviewViewModel(insightsRepository = get()) }
    viewModel { params ->
        SpendingByCategoryViewModel(insightsRepository = get(), period = params.get<InsightsPeriod>())
    }
    viewModel { params ->
        CashflowTrendViewModel(insightsRepository = get(), period = params.get<InsightsPeriod>())
    }
```

</details>

### `feature/insights/src/commonMain/kotlin/kpt/feature/insights/ui/TestTags.kt`

```kotlin
object TestTags
```
Append-only test-tag registry for the insights feature (Money Toolkit F7). Consumed by per-screen Compose UI tests + the Maestro flow. APPEND-ONLY (RULE-KMP-COMPOSE-UITEST-001 CU-5).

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

- `const val LIST: String = "insights_overview_list"` — The scrollable content list.
- `const val PERIOD: String = "insights_overview_period"` — The period segmented picker.
- `const val HERO: String = "insights_overview_hero"` — The income/expense/net hero.
- `const val CATEGORIES: String = "insights_overview_categories"` — The top-categories drill-down card.
- `const val NETWORTH: String = "insights_overview_networth"` — The net-worth trend drill-down card.
- `const val EXPORT: String = "insights_export"` — The "Export report" button.
- `const val SCAFFOLD: String = "spending_by_category_scaffold"` — Root scaffold.
- `const val LIST: String = "spending_by_category_list"` — The category rows list.
- `const val ROW: String = "spending_by_category_row"` — Per-row tag prefix. Full tag = `"${ROW}_${category.name}"`.
- `const val SCAFFOLD: String = "cashflow_trend_scaffold"` — Root scaffold.
- `const val LIST: String = "cashflow_trend_list"` — The month rows list.
- `const val ROW: String = "cashflow_trend_row"` — Per-row tag prefix. Full tag = `"${ROW}_${yearMonth}"`.
- `const val SCAFFOLD: String = "report_export_scaffold"` — Root scaffold.
- `const val PERIOD: String = "report_period"` — The period dropdown.
  _…more members; read the file._

---

_12 type(s), 21 function(s)/property(ies); 33 carry KDoc at source; 0 authored example(s); 11 live call site(s)._
<!-- api-docs:end -->
