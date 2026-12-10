# `feature/checkerinbox/`

> Part of [`feature/`](../feature.md)  
> **Measured:** 19 tracked files — 8× `.kt`, 7× `.png`, 2× `.md`, 1× `.kts`, 1× `.xml`

**8 Kotlin files** — 1 screen(s), 1 ViewModel(s).

Screens: `CheckerInboxScreen`

ViewModels: `CheckerInboxViewModel`

**Consumes:** `core/store/access`, `core/store/checkerinbox`, `core/store/testing`

### Docs in the tree

| Path | |
|---|---|
| `feature/checkerinbox/MIGRATION.md` | feature/checkerinbox — migration ledger |
| `feature/checkerinbox/README.md` | :feature:checkerinbox |

<!-- tree-scaffold:end -->
## Significance

_Authored below this marker; regeneration never touches it._

<!-- api-docs:begin module=feature/checkerinbox sha=418fec52fd4da2a513adf5cf8bda0c8ff078fdf6 -->
## API reference

_Generated from `feature/checkerinbox` at tree `418fec52fd4d` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

This module is **fork-owned and writable** — the opposite of `core-base/**`. It is published
here as a WORKED EXAMPLE: this is the shape a generator should produce for a new feature,
with its real Screen / ViewModel / Route wiring. Call into `core/**` and `core-base/**`
rather than re-declaring what they already own.

### `feature/checkerinbox/src/commonMain/kotlin/kpt/feature/checkerinbox/di/CheckerInboxModule.kt`

```kotlin
val CheckerInboxModule = module
```
Collected by `:cmp-navigation:generateFeatureKoinBindings` — the `di` package is load-bearing.

### `feature/checkerinbox/src/commonMain/kotlin/kpt/feature/checkerinbox/navigation/CheckerInboxRoute.kt`

```kotlin
data class CheckerInboxRoute(
```
The checker inbox.

```kotlin
data class CheckerInboxLinks(val openLoanReschedules: GatedLink<(loanId: Int) -> Unit>)
```
Where the checker inbox leads outside this feature — callbacks `ForkFeatureRegistry` fills, since a feature never depends on another.

<details><summary>Used in the template — <code>feature/checkerinbox/src/commonMain/kotlin/kpt/feature/checkerinbox/navigation/InboxTab.kt:54</code></summary>

```kotlin
 * callbacks the full-screen copy gets, so a loan's reschedules still open on the outer graph.
 */
fun NavGraphBuilder.inboxTabGraph(links: CheckerInboxLinks) {
    navigation<InboxDestination>(startDestination = InboxRoute) {
        composableWithStayTransitions<InboxRoute> {
            CheckerInboxScreen(
                startOnReschedules = false,
```

</details>

```kotlin
fun NavGraphBuilder.checkerInboxDestinations(navController: NavController, links: CheckerInboxLinks)
```
Registers the checker inbox and its task detail in the nav graph. Not `@FeatureDestination`: it opens a loan's reschedules, so `ForkFeatureRegistry` registers it with `CheckerInboxLinks`.

```kotlin
fun NavController.navigateToCheckerInbox(reschedules: Boolean = false) = navigate(CheckerInboxRoute(reschedules))
```
Opens the maker-checker inbox.

### `feature/checkerinbox/src/commonMain/kotlin/kpt/feature/checkerinbox/navigation/InboxTab.kt`

```kotlin
data object InboxDestination
```
The Inbox tab's graph — the tab lands here so it keeps its own back stack (D4 shell, MIFOSAC-860).

```kotlin
data object InboxRoute
```
The Inbox tab's own start screen. Argument-free on purpose: the shell draws the bar only on a tab root, matched by route, and `CheckerInboxRoute`'s `reschedules` argument made its route never match (device-found 2026-12-09).

```kotlin
object InboxTab : NavigationItem
```
The Inbox navigation tab (checker rights, gated in ForkTabRegistry.tabAccess).

<details><summary>Used in the template — <code>feature/checkerinbox/src/commonMain/kotlin/kpt/feature/checkerinbox/ui/CheckerInboxPreviews.kt:82</code></summary>

```kotlin
@Preview
@Composable
internal fun CheckerInboxReschedulesPreview() = Inbox(CheckerInboxState(tab = InboxTab.RESCHEDULES))

@Preview
@Composable
internal fun CheckerInboxOutcomePreview() = Inbox(
```

</details>

```kotlin
fun NavGraphBuilder.inboxTabGraph(links: CheckerInboxLinks)
```
The tab copy of the checker inbox, on the navbar's inner host: no back arrow. `links` are the same callbacks the full-screen copy gets, so a loan's reschedules still open on the outer graph.

---

_5 type(s), 4 function(s)/property(ies); 9 carry KDoc at source; 0 authored example(s); 2 live call site(s)._
<!-- api-docs:end -->
