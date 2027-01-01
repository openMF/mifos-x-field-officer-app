# `feature/watchlist/`

> Part of [`feature/`](../feature.md)  
> **Measured:** 31 tracked files — 20× `.xml`, 9× `.kt`, 1× `.md`, 1× `.kts`

**9 Kotlin files** — 1 screen(s), 1 ViewModel(s).

Screens: `WatchlistScreen`

ViewModels: `WatchlistViewModel`

**Consumes:** `core/store/watchlist`

**Store5 archetype(s) exercised:** `CACHE_ONLY` — from `core/store/STORE_ARCHETYPES.yaml`, which product-health fails the build against when an archetype loses its last showcase.

### Docs in the tree

| Path | |
|---|---|
| `feature/watchlist/README.md` | :feature:watchlist |

<!-- tree-scaffold:end -->
## Significance

A user-curated coin list — **`CACHE_ONLY`**, entirely local, no network of its own. It reads the same
`core/store/crypto` prices the market list does, so a watched coin never shows a different number than
the list it was added from.

<!-- api-docs:begin module=feature/watchlist sha=1aab5637516b074c69c0da69813dc8156f593319 -->
## API reference

_Generated from `feature/watchlist` at tree `1aab5637516b` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

This module is **fork-owned and writable** — the opposite of `core-base/**`. It is published
here as a WORKED EXAMPLE: this is the shape a generator should produce for a new feature,
with its real Screen / ViewModel / Route wiring. Call into `core/**` and `core-base/**`
rather than re-declaring what they already own.

### `feature/watchlist/src/commonMain/kotlin/kpt/feature/watchlist/di/WatchlistModule.kt`

```kotlin
val WatchlistModule = module
```
Koin module for the Watchlist feature (`read_local_list` demo). `WatchlistViewModel` takes no parameters — it reads reactively from the DI-provided `kpt.core.data.watchlist.WatchlistRepository`.

### `feature/watchlist/src/commonMain/kotlin/kpt/feature/watchlist/navigation/WatchlistNavigation.kt`

```kotlin
data object WatchlistRoute
```
Watchlist entry destination.

```kotlin
fun NavController.navigateToWatchlist(navOptions: NavOptions? = null)
```
Navigates to the watchlist.

```kotlin
fun NavGraphBuilder.watchlistGraph(navController: NavController)
```
Watchlist feature's navigation graph. The host (cmp-navigation) wires this into the top-level RootNavGraph by calling `watchlistGraph` inside its own `NavHost { ... }` builder once this feature is enabled.

### `feature/watchlist/src/commonMain/kotlin/kpt/feature/watchlist/ui/TestTags.kt`

```kotlin
object TestTags
```
Append-only test-tag registry for the watchlist feature. Consumed by Compose UI tests in `feature/watchlist/src/commonTest/`. APPEND-ONLY contract (RULE-KMP-COMPOSE-UITEST-001 CU-5).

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

- `const val SCREEN: String = "watchlist_screen"` — Root scaffold — always rendered regardless of load state.
- `const val ROW_PREFIX: String = "watchlist_row_"` — One row per saved coin. Suffix with the coinId for per-row assertions.
- `const val REMOVE_PREFIX: String = "watchlist_remove_"` — Per-row remove button. Suffix with the coinId.
- `const val REMOVING_PREFIX: String = "watchlist_removing_"` — The progress indicator that replaces a row's star while its removal is in flight; suffixed with coinId.
- `const val REMOVE_FAILED: String = "watchlist_remove_failed"` — Inline banner above the list when a removal failed.
- `const val REMOVE_RETRY: String = "watchlist_remove_retry"` — The banner's Retry action.
- `const val REMOVE_DISMISS: String = "watchlist_remove_dismiss"` — The banner's Dismiss action.

### `feature/watchlist/src/commonMain/kotlin/kpt/feature/watchlist/ui/WatchlistScreen.kt`

```kotlin
fun WatchlistScreen(
```
Watchlist — the toolkit's `read_local_list` demo and the mutation-stream showcase.

<details><summary>Used in the template — <code>feature/watchlist/src/commonMain/kotlin/kpt/feature/watchlist/navigation/WatchlistNavigation.kt:44</code></summary>

```kotlin
fun NavGraphBuilder.watchlistGraph(navController: NavController) {
    composableWithPushTransitions<WatchlistRoute> {
        WatchlistScreen(
            onBackClick = { navController.popBackStackSafely() },
        )
    }
}
```

</details>

### `feature/watchlist/src/commonMain/kotlin/kpt/feature/watchlist/ui/WatchlistViewModel.kt`

```kotlin
class WatchlistViewModel(
```
Watchlist ViewModel — the canonical `read_local_list` demo AND the **mutation-stream showcase**.

<details><summary>Used in the template — <code>feature/watchlist/src/commonMain/kotlin/kpt/feature/watchlist/di/WatchlistModule.kt:22</code></summary>

```kotlin
 */
val WatchlistModule = module {
    viewModel { WatchlistViewModel(repository = get()) }
}
```

</details>

```kotlin
sealed interface WatchlistAction
```
One-shot actions accepted by `WatchlistViewModel`.

---

_4 type(s), 11 function(s)/property(ies); 15 carry KDoc at source; 0 authored example(s); 3 live call site(s)._
<!-- api-docs:end -->
