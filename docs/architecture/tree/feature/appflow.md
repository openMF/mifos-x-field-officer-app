# `feature/appflow/`

> Part of [`feature/`](../feature.md)  
> **Measured:** 17 tracked files — 10× `.kt`, 3× `.png`, 2× `.xml`, 1× `.md`, 1× `.kts`

**10 Kotlin files** — 1 screen(s), 0 ViewModel(s).

Screens: `AllFeaturesScreen`

### Docs in the tree

| Path | |
|---|---|
| `feature/appflow/README.md` | feature/appflow — All features |

<!-- tree-scaffold:end -->
## Significance

_Authored below this marker; regeneration never touches it._

<!-- api-docs:begin module=feature/appflow sha=bb9e18a0af000176369c23693369bc20574b6238 -->
## API reference

_Generated from `feature/appflow` at tree `bb9e18a0af00` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

This module is **fork-owned and writable** — the opposite of `core-base/**`. It is published
here as a WORKED EXAMPLE: this is the shape a generator should produce for a new feature,
with its real Screen / ViewModel / Route wiring. Call into `core/**` and `core-base/**`
rather than re-declaring what they already own.

### `feature/appflow/src/commonMain/kotlin/kpt/feature/appflow/navigation/AllFeaturesNavigation.kt`

```kotlin
data object AllFeaturesRoute
```
The All features screen.

```kotlin
data class AppFlowLinks(
```
The screens All features can open, by feature — each an `AppFlow` gated link, so a row offers Open only when the user may use that entry.

<details><summary>Used in the template — <code>feature/appflow/src/commonMain/kotlin/kpt/feature/appflow/ui/AllFeaturesScreen.kt:107</code></summary>

```kotlin
/** Every permission the user's role holds, out of the whole catalogue: available, coming soon, or web app. */
@Composable
internal fun AllFeaturesScreen(links: AppFlowLinks, onBack: () -> Unit) {
    val access = LocalAccess.current
    val features = remember(access) { AppFlowMap.visibleTo(access) }
    val opens = links.opens.mapNotNull { (feature, link) -> link.ifAllowed()?.let { feature to it } }.toMap()
    AllFeaturesContent(features = features, opens = opens, onBack = onBack)
```

</details>

```kotlin
fun NavController.navigateToAllFeatures() = navigate(AllFeaturesRoute)
```
Opens All features.

```kotlin
fun NavGraphBuilder.allFeaturesDestination(navController: NavController, links: AppFlowLinks)
```
All features, opening other features only through `links`.

---

_2 type(s), 2 function(s)/property(ies); 4 carry KDoc at source; 0 authored example(s); 1 live call site(s)._
<!-- api-docs:end -->
