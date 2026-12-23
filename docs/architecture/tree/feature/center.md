# `feature/center/`

> Part of [`feature/`](../feature.md)  
> **Measured:** 36 tracked files — 19× `.kt`, 13× `.png`, 2× `.md`, 1× `.kts`, 1× `.xml`

**19 Kotlin files** — 3 screen(s), 3 ViewModel(s).

Screens: `CenterDetailScreen`, `CenterListScreen`, `CreateCenterScreen`

ViewModels: `CenterDetailViewModel`, `CenterListViewModel`, `CreateCenterViewModel`

**Consumes:** `core/store/center`, `core/store/group`, `core/store/office`, `core/store/recent`, `core/store/testing`

### Docs in the tree

| Path | |
|---|---|
| `feature/center/MIGRATION.md` | feature/center — migration ledger |
| `feature/center/README.md` | :feature:center |

<!-- tree-scaffold:end -->
## Significance

_Authored below this marker; regeneration never touches it._

<!-- api-docs:begin module=feature/center sha=08399c8a6183ed3b479af32b368775f7a3a62166 -->
## API reference

_Generated from `feature/center` at tree `08399c8a6183` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

This module is **fork-owned and writable** — the opposite of `core-base/**`. It is published
here as a WORKED EXAMPLE: this is the shape a generator should produce for a new feature,
with its real Screen / ViewModel / Route wiring. Call into `core/**` and `core-base/**`
rather than re-declaring what they already own.

### `feature/center/src/commonMain/kotlin/kpt/feature/center/di/CenterModule.kt`

```kotlin
val CenterModule = module
```
Collected into `GeneratedFeatureKoinBindings` by `:cmp-navigation:generateFeatureKoinBindings`, which scans each feature module's `di` package — no registry edit.

### `feature/center/src/commonMain/kotlin/kpt/feature/center/navigation/CenterNavigation.kt`

```kotlin
data object CenterDestination
```
The tab's graph. Mirrors `ClientDestination` — the tab points at the graph, not at a screen.

```kotlin
data object CenterListRoute
```
The centre list.

```kotlin
data class CenterDetailRoute(val centerId: Int)
```
Center detail. `centerId` is a type-safe route argument, not a SavedStateHandle default.

```kotlin
fun NavController.navigateToCenterList(navOptions: NavOptions? = null) =
```
Opens the centre list.

```kotlin
fun NavController.navigateToCenters(navOptions: NavOptions? = null) =
```
Opens the centres graph (the tab's destination).

```kotlin
fun NavController.navigateToCenterDetail(centerId: Int, navOptions: NavOptions? = null) =
```
Opens centre `centerId`'s details.

```kotlin
data object CreateCenterRoute
```
The new-centre form.

```kotlin
fun NavController.navigateToCreateCenter(navOptions: NavOptions? = null) = navigate(CreateCenterRoute, navOptions)
```
Opens the new-centre form.

```kotlin
data class CenterLinks(
```
Where the centre screens lead outside this feature.

```kotlin
fun NavGraphBuilder.centerListDestination(navController: NavController, links: CenterLinks)
```
The center list — a TOP-LEVEL destination on the authenticated graph. Not `@FeatureDestination`: the detail screen opens other features, so `ForkFeatureRegistry` registers it with `CenterLinks`.

---

_5 type(s), 6 function(s)/property(ies); 11 carry KDoc at source; 0 authored example(s); 0 live call site(s)._
<!-- api-docs:end -->
