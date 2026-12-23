# `feature/report/`

> Part of [`feature/`](../feature.md)  
> **Measured:** 28 tracked files — 18× `.kt`, 6× `.png`, 2× `.md`, 1× `.kts`, 1× `.xml`

**18 Kotlin files** — 2 screen(s), 2 ViewModel(s).

Screens: `ReportListScreen`, `ReportRunScreen`

ViewModels: `ReportListViewModel`, `ReportRunViewModel`

**Consumes:** `core/store/access`, `core/store/report`, `core/store/testing`

### Docs in the tree

| Path | |
|---|---|
| `feature/report/MIGRATION.md` | feature/report — migration ledger |
| `feature/report/README.md` | :feature:report |

<!-- tree-scaffold:end -->
## Significance

_Authored below this marker; regeneration never touches it._

<!-- api-docs:begin module=feature/report sha=76a243a464f900aaa6e14c724e97846d56093f9b -->
## API reference

_Generated from `feature/report` at tree `76a243a464f9` by `scripts/docs/api-docs-gen.sh`._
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

<details><summary>Used in the template — <code>feature/report/src/commonMain/kotlin/kpt/feature/report/navigation/ReportsTab.kt:39</code></summary>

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

<details><summary>Used in the template — <code>feature/report/src/commonMain/kotlin/kpt/feature/report/navigation/ReportsTab.kt:52</code></summary>

```kotlin
            ReportListScreen(
                onNavigateBack = null,
                onOpenReport = { outerNav.navigate(ReportRunRoute(it)) },
            )
        }
    }
}
```

</details>

```kotlin
fun NavGraphBuilder.reportDestinations(navController: NavController)
```
Registers the report list and the run-report screen in the nav graph.

```kotlin
fun NavController.navigateToReports() = navigate(ReportListRoute)
```
Opens the report list.

```kotlin
fun NavController.navigateToReport(reportName: String) = navigate(ReportRunRoute(reportName))
```
Opens one report's parameter form and result (Home's Your reports).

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

_4 type(s), 5 function(s)/property(ies); 9 carry KDoc at source; 0 authored example(s); 2 live call site(s)._
<!-- api-docs:end -->
