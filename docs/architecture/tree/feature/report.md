# `feature/report/`

> Part of [`feature/`](../feature.md)  
> **Measured:** 33 tracked files — 21× `.kt`, 8× `.png`, 2× `.md`, 1× `.kts`, 1× `.xml`

**21 Kotlin files** — 3 screen(s), 3 ViewModel(s).

Screens: `CashierSummaryScreen`, `ReportListScreen`, `ReportRunScreen`

ViewModels: `CashierSummaryViewModel`, `ReportListViewModel`, `ReportRunViewModel`

**Consumes:** `core/store/access`, `core/store/dashboard`, `core/store/report`, `core/store/session`, `core/store/teller`, `core/store/testing`

### Docs in the tree

| Path | |
|---|---|
| `feature/report/MIGRATION.md` | feature/report — migration ledger |
| `feature/report/README.md` | :feature:report |

<!-- tree-scaffold:end -->
## Significance

_Authored below this marker; regeneration never touches it._

<!-- api-docs:begin module=feature/report sha=be903943ef63b0d1b5a00b5d1d79ac615f207934 -->
## API reference

_Generated from `feature/report` at tree `be903943ef63` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

This module is **fork-owned and writable** — the opposite of `core-base/**`. It is published
here as a WORKED EXAMPLE: this is the shape a generator should produce for a new feature,
with its real Screen / ViewModel / Route wiring. Call into `core/**` and `core-base/**`
rather than re-declaring what they already own.

### `feature/report/src/commonMain/kotlin/kpt/feature/report/di/ReportModule.kt`

```kotlin
val ReportModule = module
```
Collected by `:cmp-navigation:generateFeatureKoinBindings` — the `di` package is load-bearing.

### `feature/report/src/commonMain/kotlin/kpt/feature/report/navigation/ReportNavigation.kt`

```kotlin
data object ReportListRoute
```
The drawer's "Run Reports" — the original's `RunReportScreenRoute`.

<details><summary>Used in the template — <code>feature/report/src/commonMain/kotlin/kpt/feature/report/navigation/ReportsTab.kt:42</code></summary>

```kotlin
    override val contentDescriptionRes: StringResource get() = Res.string.feature_report_tab
    override val graphRoute: String get() = ReportsDestination.toObjectNavigationRoute()
    override val startDestinationRoute: String get() = ReportListRoute.toObjectNavigationRoute()
    override val testTag: String get() = "ReportsTab"
}

/**
```

</details>

```kotlin
data class ReportRunRoute(val reportName: String)
```
One report, by name: its parameter form, then its result.

<details><summary>Used in the template — <code>feature/report/src/commonMain/kotlin/kpt/feature/report/navigation/ReportsTab.kt:60</code></summary>

```kotlin
            ReportListScreen(
                onNavigateBack = null,
                onOpenReport = { outerNav.navigate(ReportRunRoute(it)) },
                onOpenCashierSummary = openCashier,
            )
        }
    }
```

</details>

```kotlin
data object CashierSummaryRoute
```
Cashier Transactions & Summary screen (MIFOSAC-346).

```kotlin
fun NavGraphBuilder.reportDestinations(navController: NavController)
```
Registers the report list, run-report, and cashier summary screens in the nav graph.

```kotlin
fun NavController.navigateToReports() = navigate(ReportListRoute)
```
Opens the report list.

```kotlin
fun NavController.navigateToReport(reportName: String) = navigate(ReportRunRoute(reportName))
```
Opens one report's parameter form and result (Home's Your reports).

```kotlin
fun NavController.navigateToCashierSummary() = navigate(CashierSummaryRoute)
```
Opens the officer's cashier transactions and summary screen.

### `feature/report/src/commonMain/kotlin/kpt/feature/report/navigation/ReportsTab.kt`

```kotlin
data object ReportsDestination
```
The Reports tab's graph — the tab lands here so it keeps its own back stack (D4 shell, MIFOSAC-860).

```kotlin
object ReportsTab : NavigationItem
```
The Reports navigation tab (READ_REPORT permission-gated in ForkTabRegistry.tabAccess).

```kotlin
fun NavGraphBuilder.reportsTabGraph(outerNav: NavController)
```
The tab copy of the Reports screen, on the navbar's inner host: no back arrow, and everything it opens pushes on `outerNav` so a drill-down covers the navigation bar.

---

_5 type(s), 6 function(s)/property(ies); 11 carry KDoc at source; 0 authored example(s); 2 live call site(s)._
<!-- api-docs:end -->
