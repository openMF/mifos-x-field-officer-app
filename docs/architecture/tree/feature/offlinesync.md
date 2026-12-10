# `feature/offlinesync/`

> Part of [`feature/`](../feature.md)  
> **Measured:** 50 tracked files — 20× `.xml`, 15× `.kt`, 12× `.png`, 2× `.md`, 1× `.kts`

**15 Kotlin files** — 2 screen(s), 2 ViewModel(s).

Screens: `FirstRunScreen`, `OfflineSyncScreen`

ViewModels: `FirstRunViewModel`, `OfflineSyncViewModel`

**Consumes:** `core/store/center`, `core/store/client`, `core/store/group`, `core/store/offline`, `core/store/session`, `core/store/testing`

### Docs in the tree

| Path | |
|---|---|
| `feature/offlinesync/MIGRATION.md` | feature/offlinesync — migration notes |
| `feature/offlinesync/README.md` | :feature:offlinesync |

<!-- tree-scaffold:end -->
## Significance

_Authored below this marker; regeneration never touches it._

<!-- api-docs:begin module=feature/offlinesync sha=f7626e9a369ba5ea1d598f937fb0892d364f6065 -->
## API reference

_Generated from `feature/offlinesync` at tree `f7626e9a369b` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

This module is **fork-owned and writable** — the opposite of `core-base/**`. It is published
here as a WORKED EXAMPLE: this is the shape a generator should produce for a new feature,
with its real Screen / ViewModel / Route wiring. Call into `core/**` and `core-base/**`
rather than re-declaring what they already own.

### `feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/di/OfflineSyncModule.kt`

```kotlin
val OfflineSyncModule = module
```
Collected by `:cmp-navigation:generateFeatureKoinBindings` — the `di` package is load-bearing.

### `feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/firstrun/FirstRunScreen.kt`

```kotlin
fun FirstRunScreen(
```
"Get ready for offline" — offlineSync first_run mode, the approved D2 frames 07–09 (MIFOSAC-858).

### `feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/firstrun/FirstRunTestTags.kt`

```kotlin
object FirstRunTestTags
```
The first-run screen's test tags — offlineSync ui.yaml#components testTag, verbatim.

<details><summary>Used in the template — <code>feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/firstrun/FirstRunScreen.kt:124</code></summary>

```kotlin
                        .fillMaxHeight()
                        .width(min(windowWidth * 0.4f, 560.dp))
                        .testTag(FirstRunTestTags.HERO),
                    download = true,
                )
                Main(
                    state = state,
```

</details>

- `const val TITLE = "offline_first_run_title"` — first_run_title.
- `const val CONTENTS = "offline_first_run_contents"` — first_run_contents.
- `const val SIZE = "offline_first_run_size"` — first_run_size.
- `const val DOWNLOAD = "offline_first_run_download"` — download_now_button.
- `const val LATER = "offline_first_run_later"` — later_button.
- `const val PROGRESS = "offline_first_run_progress"` — first_run_progress.
- `const val PROGRESS_LINE = "offline_first_run_progress_line"` — first_run_progress_line.
- `const val BACKGROUND = "offline_first_run_background"` — first_run_background_line.
- `const val PAUSED = "offline_first_run_paused"` — first_run_paused_notice.
- `const val CONTINUE = "offline_first_run_continue"` — continue_button.
- `const val HERO = "offline_first_run_hero"` — first_run_hero (the band, or the start pane at the expanded size class).

### `feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/firstrun/FirstRunViewModel.kt`

```kotlin
enum class FirstRunStep
```
Which first-run screen is up: ui.yaml#states first_run / first_run_downloading (paused is `FirstRunState.paused`).

<details><summary>Used in the template — <code>feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/firstrun/FirstRunPreviews.kt:22</code></summary>

```kotlin

private val offer = FirstRunState(office = "CENTRAL", clientCount = 312)
private val downloading = offer.copy(step = FirstRunStep.Downloading, done = 131, total = 312)

@Composable
private fun Frame(state: FirstRunState, width: Dp = 412.dp, height: Dp = 884.dp) {
    AdaptivePreview(width = width, height = height) {
```

</details>

```kotlin
data class FirstRunState(
```
"Get ready for offline" after a first sign-in (offlineSync first_run mode, D2 FR-OFF-09/10).

<details><summary>Used in the template — <code>feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/firstrun/FirstRunPreviews.kt:21</code></summary>

```kotlin
/* @Preview siblings of the D2 first-run Stitch frames 07–09 (mockups/offlineSync/stitch), each at its frame's size. */

private val offer = FirstRunState(office = "CENTRAL", clientCount = 312)
private val downloading = offer.copy(step = FirstRunStep.Downloading, done = 131, total = 312)

@Composable
private fun Frame(state: FirstRunState, width: Dp = 412.dp, height: Dp = 884.dp) {
```

</details>

```kotlin
sealed interface FirstRunAction
```
What the first-run screen can ask for (ui.yaml#components on_click).

<details><summary>Used in the template — <code>feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/firstrun/FirstRunScreen.kt:113</code></summary>

```kotlin

@Composable
internal fun FirstRunContent(state: FirstRunState, onAction: (FirstRunAction) -> Unit, modifier: Modifier = Modifier) {
    val width = currentWindowWidth()
    BoxWithConstraints(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        val windowWidth = maxWidth
        val windowHeight = maxHeight
```

</details>

```kotlin
sealed interface FirstRunEvent
```
One-shot outcomes.

<details><summary>Used in the template — <code>feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/firstrun/FirstRunScreen.kt:105</code></summary>

```kotlin
        viewModel.eventFlow.collect { event ->
            when (event) {
                FirstRunEvent.Done -> onContinue()
            }
        }
    }
    FirstRunContent(state = state, onAction = viewModel::trySendAction, modifier = modifier)
```

</details>

```kotlin
class FirstRunViewModel(
```
The first download is the officer's client roster — every client with what is shown on it — queued as ONE background job in the same offline sync the dashboard uses (`OfflineSyncRepository.download`), so it survives the app closing, resumes after a lost connection and shows in Settings › Offline sync afterwards.

<details><summary>Used in the template — <code>feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/di/OfflineSyncModule.kt:29</code></summary>

```kotlin
    }
    // First run "Get ready for offline" (D2): shown by the app lock's host after a first sign-in.
    viewModel { FirstRunViewModel(session = get(), clients = get(), offline = get(), network = get()) }
}
```

</details>

### `feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/navigation/OfflineSyncRoute.kt`

```kotlin
data object OfflineSyncRoute
```
Settings → Offline sync.

```kotlin
data class OfflineSyncLinks(
```
Where the offline-sync screen leads outside this feature — callbacks `ForkFeatureRegistry` fills, since a feature never depends on another.

```kotlin
fun NavGraphBuilder.offlineSyncDestination(navController: NavController, links: OfflineSyncLinks)
```
Registers the offline-sync screen in the nav graph. Not `@FeatureDestination`: it opens records and drafts owned by other features, so `ForkFeatureRegistry` registers it with `OfflineSyncLinks`.

```kotlin
fun NavController.navigateToOfflineSync() = navigate(OfflineSyncRoute)
```
Opens the offline-sync screen.

---

_8 type(s), 15 function(s)/property(ies); 23 carry KDoc at source; 0 authored example(s); 6 live call site(s)._
<!-- api-docs:end -->
