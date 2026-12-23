# `feature/offlinesync/`

> Part of [`feature/`](../feature.md)  
> **Measured:** 84 tracked files — 35× `.kt`, 26× `.png`, 20× `.xml`, 2× `.md`, 1× `.kts`

**35 Kotlin files** — 4 screen(s), 5 ViewModel(s).

Screens: `ConflictScreen`, `FirstRunScreen`, `OfflineSyncScreen`, `SyncDraftsScreen`

ViewModels: `ConflictViewModel`, `FirstRunViewModel`, `OfflineSyncViewModel`, `SyncDraftsViewModel`, `SyncSheetViewModel`

**Consumes:** `core/store/center`, `core/store/client`, `core/store/group`, `core/store/offline`, `core/store/session`, `core/store/testing`

### Docs in the tree

| Path | |
|---|---|
| `feature/offlinesync/MIGRATION.md` | feature/offlinesync — migration notes |
| `feature/offlinesync/README.md` | :feature:offlinesync |

<!-- tree-scaffold:end -->
## Significance

_Authored below this marker; regeneration never touches it._

<!-- api-docs:begin module=feature/offlinesync sha=da9b8c047da0fb53abe26ba98409994f85944a4b -->
## API reference

_Generated from `feature/offlinesync` at tree `da9b8c047da0` by `scripts/docs/api-docs-gen.sh`._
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

<details><summary>Used in the template — <code>feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/firstrun/FirstRunScreen.kt:126</code></summary>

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
- `const val LOADING = "offline_first_run_loading"` — The shimmer shown in place of the client count + size while the roster loads.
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

<details><summary>Used in the template — <code>feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/firstrun/FirstRunScreen.kt:115</code></summary>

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

<details><summary>Used in the template — <code>feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/firstrun/FirstRunScreen.kt:107</code></summary>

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

<details><summary>Used in the template — <code>feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/di/OfflineSyncModule.kt:37</code></summary>

```kotlin
    }
    // First run "Get ready for offline" (D2): shown by the app lock's host after a first sign-in.
    viewModel { FirstRunViewModel(session = get(), clients = get(), offline = get(), network = get()) }
    // D6: the Sync & offline sheet, Sync & drafts and Conflict.
    viewModel {
        SyncSheetViewModel(
            inventory = get(),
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

### `feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/sync/ConflictDiff.kt`

```kotlin
sealed interface ConflictDiff
```
What the Conflict screen compares (ui.yaml#conflict_diff).

<details><summary>Used in the template — <code>feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/sync/ConflictScreen.kt:199</code></summary>

```kotlin
/** Field cards for a field diff; two summaries otherwise (ui.yaml#conflict_diff). */
@Composable
private fun DiffBody(diff: ConflictDiff) {
    Column(Modifier.testTag(SyncTestTags.CONFLICT_DIFF), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (diff) {
            is ConflictDiff.Fields -> {
                Text(
```

</details>

```kotlin
data class FieldDiff(val key: String, val mine: String, val server: String)
```
One differing field.

<details><summary>Used in the template — <code>feature/offlinesync/src/commonTest/kotlin/kpt/feature/offlinesync/sync/ConflictDiffTest.kt:29</code></summary>

```kotlin
        assertEquals(
            listOf(
                FieldDiff("mobileNo", "98765 43210", "91234 56780"),
                FieldDiff("dateOfBirth", "12 Mar 1988", "21 Mar 1988"),
            ),
            diff.fields,
        )
```

</details>

```kotlin
fun conflictDiff(localJson: String, serverJson: String): ConflictDiff
```
The differing top-level fields of `localJson` and `serverJson` (nested values compared as text), or summaries when either is not a JSON object. A field equal on both sides is never shown.

### `feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/sync/SyncModels.kt`

```kotlin
enum class ChangeStatus
```
A change kept on this phone, as the sheet and Sync & drafts show it (ui.yaml#change_row).

<details><summary>Used in the template — <code>feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/sync/SyncDraftsViewModel.kt:79</code></summary>

```kotlin
    val discardId: Long? = null,
) {
    private fun withStatus(status: ChangeStatus) = rows.filter { it.status.toChangeStatus() == status }

    /** Needs attention · N: failed rows (conflicts are listed above them). */
    val failed: List<DraftRecord> get() = withStatus(ChangeStatus.FAILED)
```

</details>

```kotlin
fun SubmitOutboxStatus.toChangeStatus(): ChangeStatus? = when (this)
```
The `ChangeStatus` of an outbox row; null for a SUBMITTED row, which is never listed.

```kotlin
fun List<DraftRecord>.inSyncOrder(): List<DraftRecord> =
```
Outbox rows in the order every D6 surface lists them: failed first, then sending, then waiting; newest first within each (business_logic.rules.preview_rows).

```kotlin
enum class SyncHeadline
```
What the sheet's status block says (ui.yaml#sheet_status), in priority order.

<details><summary>Used in the template — <code>feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/sync/SyncSheet.kt:260</code></summary>

```kotlin
            }
        }
        val busy = state.headline == SyncHeadline.SENDING
        Button(
            onClick = onSyncNow,
            // Online AND something queued (state.canSync) — pushing an empty outbox does nothing.
            enabled = state.canSync && !busy,
```

</details>

```kotlin
fun syncHeadline(failed: Int, online: Boolean, sending: Int, waiting: Int): SyncHeadline = when
```
The headline for these counts (business_logic.rules.headline_priority).

```kotlin
data class OfflineSummary(
```
What the phone holds for offline work (ui.yaml#sheet_offline_data).

<details><summary>Used in the template — <code>feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/sync/SyncPreviews.kt:61</code></summary>

```kotlin
    loading = false,
    lastSentMs = NOW - 18 * MINUTE,
    offline = OfflineSummary(centres = 12, groups = 48, clients = 310, lastDownloadMs = NOW - 150 * MINUTE),
    nowMs = NOW,
)

@Composable
```

</details>

```kotlin
fun offlineSummary(records: List<OfflineRecord>, refresh: RefreshSettings, nowMs: Long): OfflineSummary
```
The offline summary of `records` at `nowMs` under `refresh` (business_logic.rules.stale_download).

```kotlin
data class DownloadProgress(val done: Int, val total: Int, val current: String?)
```
A running download (ui.yaml#download_progress).

<details><summary>Used in the template — <code>feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/sync/SyncPreviews.kt:104</code></summary>

```kotlin
@Composable
internal fun SyncSheetDownloadingPreview() =
    Sheet(sent.copy(download = DownloadProgress(34, 120, "Rampur Centre · clients")))

@Preview(widthDp = PHONE_W, heightDp = PHONE_H)
@Composable
internal fun SyncSheetLowStoragePreview() = Sheet(sent.copy(lowStorage = true))
```

</details>

```kotlin
fun SyncJob?.runningDownload(): DownloadProgress? =
```
The running download in `job`; null when no download runs.

<details><summary>Used in the template — <code>feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/sync/SyncSheetViewModel.kt:135</code></summary>

```kotlin
        val conflicts: List<ConflictEntry>,
        val records: List<OfflineRecord>,
        val job: SyncJob?,
        val refresh: RefreshSettings,
        val online: Boolean,
        val lastSentMs: Long?,
    )
```

</details>

```kotlin
data class ChangeRowExtras(
```
What an app adds to one change row: a readable `title` in place of the raw form key, a `subtitle`, and `onOpen` — reopen the form the change came from. Supplied by the navigation registry; null fields keep the defaults.

<details><summary>Used in the template — <code>feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/sync/SyncDraftsScreen.kt:83</code></summary>

```kotlin
@Composable
internal fun SyncDraftsScreen(
    extras: (DraftRecord) -> ChangeRowExtras?,
    onBack: () -> Unit,
    onOpenConflict: (String) -> Unit,
    viewModel: SyncDraftsViewModel = koinViewModel(),
) {
```

</details>

```kotlin
fun DraftRecord.formName(): String = formKey.substringAfterLast('.').substringAfterLast('/')
```
The form name shown for a change without extras ("Saved change · <form>"): the form key, readable.

### `feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/sync/SyncNavigation.kt`

```kotlin
data object SyncSheetRoute
```
Home's sync icon → the Sync & offline sheet (D6).

```kotlin
data object SyncDraftsRoute
```
Sync & drafts (D6) — the fork's screen; the template's Settings one is no longer reached.

```kotlin
data class ConflictRoute(val id: String)
```
Changed on the server (D6).

```kotlin
data class SyncLinks(
```
What the D6 surfaces need from outside the feature — filled by the navigation registry, since a feature never depends on another.

```kotlin
fun NavGraphBuilder.syncDestinations(navController: NavController, links: SyncLinks)
```
Registers the Sync & offline sheet (a dialog over the screen that opened it), Sync & drafts and Conflict.

```kotlin
fun NavController.navigateToSyncSheet() = navigate(SyncSheetRoute)
```
Opens the Sync & offline sheet.

```kotlin
fun NavController.navigateToSyncDrafts() = navigate(SyncDraftsRoute)
```
Opens Sync & drafts.

---

_19 type(s), 26 function(s)/property(ies); 45 carry KDoc at source; 0 authored example(s); 14 live call site(s)._
<!-- api-docs:end -->
