# `feature/settings/`

> Part of [`feature/`](../feature.md)  
> **Measured:** 108 tracked files — 47× `.kt`, 36× `.png`, 20× `.xml`, 2× `.md`, 1× `.gitignore`

**47 Kotlin files** — 4 screen(s), 5 ViewModel(s).

Screens: `NotificationScreen`, `ServerConfigScreen`, `SettingsScreen`, `SyncAndDraftsScreen`

ViewModels: `ConflictInboxViewModel`, `ServerConfigViewModel`, `SettingsViewModel`, `SignOutViewModel`, `SyncAndDraftsViewModel`

**Consumes:** `core/store/auth`, `core/store/serverconfig`, `core/store/session`, `core/store/testing`, `core/store/user`

### Docs in the tree

| Path | |
|---|---|
| `feature/settings/MIGRATION.md` | feature/settings — migration ledger |
| `feature/settings/README.md` | :feature:settings |

<!-- tree-scaffold:end -->
## Significance

The largest feature, and the one that touches the most cross-cutting state: theme, language, dynamic
colour, screen capture, app lock, the conflict inbox and the sync-and-drafts view.

Two of those are worth calling out. The **conflict inbox** is where a MUTABLE store's divergences
surface for a human to resolve — without it, a server-wins resolution silently discards a user's edit.
The **sync-and-drafts** screen makes the offline write queue visible, which is the difference between
"the app lost my change" and "the app is holding my change until it can send it".

The **Licenses** screen lists every shipped library with its copyright and licence text, read from
the list `cmp-navigation` exports from the dependency graph on every build. Its settings row is
optional (`SettingsBody#onLicensesClick`). The whole flow, including the committed inventory, is in
[third-party licences](../../cross-cutting/third-party-licences.md).

`UserEditableSettings` is deliberately narrower than `UserData`, so a settings screen cannot write a
session or lock field it has no business touching.

<!-- api-docs:begin module=feature/settings sha=aaf12a31260c1ef5d7e0f62e7f78fadc2be954a0 -->
## API reference

_Generated from `feature/settings` at tree `aaf12a31260c` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

This module is **fork-owned and writable** — the opposite of `core-base/**`. It is published
here as a WORKED EXAMPLE: this is the shape a generator should produce for a new feature,
with its real Screen / ViewModel / Route wiring. Call into `core/**` and `core-base/**`
rather than re-declaring what they already own.

### `feature/settings/src/commonMain/kotlin/kpt/feature/settings/ConflictInboxViewModel.kt`

```kotlin
class ConflictInboxViewModel(
```
ViewModel for the Settings **Sync conflicts** screen — a live window over the `ConflictInbox` pending feed. Each row is a write the app made that the server diverged on (server-wins was applied, the user's version preserved).

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/SyncAndDraftsScreen.kt:84</code></summary>

```kotlin
    draftExtras: @Composable () -> (DraftRecord) -> DraftRowExtras? = { { null } },
    viewModel: SyncAndDraftsViewModel = koinViewModel(),
    conflictViewModel: ConflictInboxViewModel = koinViewModel(),
) {
    val uiState by viewModel.stateFlow.collectAsStateWithLifecycle()
    val conflictState by conflictViewModel.stateFlow.collectAsStateWithLifecycle()
    val conflicts = (conflictState as? ConflictInboxUiState.Success)?.conflicts ?: emptyList()
```

</details>

```kotlin
sealed interface ConflictInboxAction
```
Per-row conflict actions accepted by `ConflictInboxViewModel`.

```kotlin
sealed interface ConflictInboxUiState
```
UI state for the Sync conflicts screen.

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/SyncAndDraftsScreen.kt:88</code></summary>

```kotlin
    val uiState by viewModel.stateFlow.collectAsStateWithLifecycle()
    val conflictState by conflictViewModel.stateFlow.collectAsStateWithLifecycle()
    val conflicts = (conflictState as? ConflictInboxUiState.Success)?.conflicts ?: emptyList()
    SyncAndDraftsScreenContent(
        uiState = uiState,
        conflicts = conflicts,
        onBackClick = onBackClick,
```

</details>

### `feature/settings/src/commonMain/kotlin/kpt/feature/settings/DevMenuEntry.kt`

```kotlin
data class DevMenuEntry(
```
DevMenuEntry — a generic row in the Settings screen's "Developer" section.

### `feature/settings/src/commonMain/kotlin/kpt/feature/settings/LanguageDialog.kt`

```kotlin
fun LanguageDialog(onDismiss: () -> Unit, viewModel: SettingsViewModel = koinViewModel())
```
The language picker, wired to `SettingsViewModel`.

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/SettingsBody.kt:71</code></summary>

```kotlin
) {
    var showThemeDialog by rememberSaveable { mutableStateOf(false) }
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var showPrivacySheet by rememberSaveable { mutableStateOf(false) }

    SettingsScreenContent(
        onBackClick = onBackClick,
```

</details>

```kotlin
fun LanguageDialog(
```
The stateless language picker: the current `settings`, and `onChangeLanguage` for a pick.

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/SettingsBody.kt:71</code></summary>

```kotlin
) {
    var showThemeDialog by rememberSaveable { mutableStateOf(false) }
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var showPrivacySheet by rememberSaveable { mutableStateOf(false) }

    SettingsScreenContent(
        onBackClick = onBackClick,
```

</details>

```kotlin
fun LanguageChooserRow(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier)
```
One selectable language row.

### `feature/settings/src/commonMain/kotlin/kpt/feature/settings/Platform.kt`

```kotlin
expect fun getPlatform(): Platform
```
The platform the app is running on.

```kotlin
enum class Platform
```
The platforms the app ships on.

<details><summary>Used in the template — <code>feature/settings/src/androidMain/kotlin/kpt/feature/settings/Platform.android.kt:16</code></summary>

```kotlin

/** Reports [Platform.Android]. */
actual fun getPlatform(): Platform {
    return Platform.Android
}

/** True from Android 12 (API 31), where Material You colours are available. */
```

</details>

```kotlin
expect fun supportsDynamicTheming(): Boolean
```
True when the platform can derive the colour scheme from the wallpaper (Material You).

### `feature/settings/src/commonMain/kotlin/kpt/feature/settings/PrivacySheet.kt`

```kotlin
fun PrivacySheet(onDismiss: () -> Unit, viewModel: SettingsViewModel = koinViewModel())
```
Settings → Privacy, as a bottom sheet: the user's consent to usage analytics and crash reporting, each one switch, plus the link to the hosted privacy policy.

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/SettingsBody.kt:72</code></summary>

```kotlin
    var showThemeDialog by rememberSaveable { mutableStateOf(false) }
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var showPrivacySheet by rememberSaveable { mutableStateOf(false) }

    SettingsScreenContent(
        onBackClick = onBackClick,
        onThemeCardClick = { showThemeDialog = true },
```

</details>

```kotlin
fun PrivacySheet(
```
Privacy sheet over explicit state — the testable overload.

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/SettingsBody.kt:72</code></summary>

```kotlin
    var showThemeDialog by rememberSaveable { mutableStateOf(false) }
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var showPrivacySheet by rememberSaveable { mutableStateOf(false) }

    SettingsScreenContent(
        onBackClick = onBackClick,
        onThemeCardClick = { showThemeDialog = true },
```

</details>

### `feature/settings/src/commonMain/kotlin/kpt/feature/settings/SettingsBody.kt`

```kotlin
fun SettingsBody(
```
The STATEFUL settings body — the fork's replacement for the template's `kpt.feature.settings.demo.SettingsDemoBody`, which `customizer --clean` strips.

### `feature/settings/src/commonMain/kotlin/kpt/feature/settings/SettingsDialog.kt`

```kotlin
fun SettingsDialog(onDismiss: () -> Unit, viewModel: SettingsViewModel = koinViewModel())
```
The theme settings dialog, wired to `SettingsViewModel`.

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/SettingsBody.kt:89</code></summary>

```kotlin

    if (showThemeDialog) {
        SettingsDialog(onDismiss = { showThemeDialog = false })
    }
    if (showLanguageDialog) {
        LanguageDialog(onDismiss = { showLanguageDialog = false })
    }
```

</details>

```kotlin
fun SettingsDialog(
```
The stateless theme settings dialog: brand, dark mode and dynamic colour.

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/SettingsBody.kt:89</code></summary>

```kotlin

    if (showThemeDialog) {
        SettingsDialog(onDismiss = { showThemeDialog = false })
    }
    if (showLanguageDialog) {
        LanguageDialog(onDismiss = { showLanguageDialog = false })
    }
```

</details>

```kotlin
fun SettingsDialogThemeChooserRow(
```
One selectable choice row in the theme dialog.

### `feature/settings/src/commonMain/kotlin/kpt/feature/settings/SettingsRoute.kt`

```kotlin
data object SettingsRoute
```
The settings screen.

```kotlin
data object NotificationRoute
```
The notification settings screen.

```kotlin
data object SyncAndDraftsRoute
```
The sync and drafts screen.

```kotlin
fun NavController.navigateToSettings(navOptions: NavOptions? = null) = navigate(SettingsRoute, navOptions)
```
Opens the settings screen.

```kotlin
fun NavController.navigateToNotification(navOptions: NavOptions? = null) = navigate(NotificationRoute, navOptions)
```
Opens the notification settings.

```kotlin
fun NavController.navigateToSyncAndDrafts(navOptions: NavOptions? = null) = navigate(SyncAndDraftsRoute, navOptions)
```
Opens the sync and drafts screen.

```kotlin
fun NavGraphBuilder.settingsDestination(settingsBody: @Composable () -> Unit = {})
```
The settings backbone destination.

```kotlin
fun NavGraphBuilder.notificationDestination(onBackClick: () -> Unit)
```
Registers the notification settings screen in the nav graph.

```kotlin
fun NavGraphBuilder.syncAndDraftsDestination(
```
`draftExtras` lets the app name its drafts and reopen their forms (`DraftRowExtras`): called once per screen, it returns the per-row lookup. Default = the template's raw form-key rows.

### `feature/settings/src/commonMain/kotlin/kpt/feature/settings/SettingsViewModel.kt`

```kotlin
class SettingsViewModel(
```
Settings ViewModel — the toolkit's `local_only_prefs` demo, on the MVI `BaseViewModel` idiom (typed actions) with a Store5 read path.

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/LanguageDialog.kt:48</code></summary>

```kotlin
/** The language picker, wired to [SettingsViewModel]. */
@Composable
fun LanguageDialog(onDismiss: () -> Unit, viewModel: SettingsViewModel = koinViewModel()) {
    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
    LanguageDialog(
        onDismiss = onDismiss,
        settingsState = settingsState,
```

</details>

```kotlin
sealed interface SettingsAction
```
Preference-mutation intents accepted by `SettingsViewModel`.

```kotlin
data class UserEditableSettings(
```
The settings the user can change, as one snapshot.

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/LanguageDialog.kt:61</code></summary>

```kotlin
@Composable
fun LanguageDialog(
    settingsState: ScreenState<UserEditableSettings>,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onChangeLanguage: (language: LanguageConfig) -> Unit,
    modifier: Modifier = Modifier,
```

</details>

### `feature/settings/src/commonMain/kotlin/kpt/feature/settings/SyncAndDraftsScreen.kt`

```kotlin
data class DraftRowExtras(
```
What an app adds to one draft row: a readable `title` / `subtitle` in place of the raw form key, and `onOpen` — reopen the form the draft came from, so it can be resumed.

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/SettingsRoute.kt:68</code></summary>

```kotlin
fun NavGraphBuilder.syncAndDraftsDestination(
    onBackClick: () -> Unit,
    draftExtras: @Composable () -> (DraftRecord) -> DraftRowExtras? = { { null } },
) {
    composableWithPushTransitions<SyncAndDraftsRoute> {
        SyncAndDraftsScreen(
            onBackClick = onBackClick,
```

</details>

### `feature/settings/src/commonMain/kotlin/kpt/feature/settings/SyncAndDraftsViewModel.kt`

```kotlin
class SyncAndDraftsViewModel(
```
ViewModel for the template-level **Sync & Drafts** screen (Settings).

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/SyncAndDraftsScreen.kt:83</code></summary>

```kotlin
    modifier: Modifier = Modifier,
    draftExtras: @Composable () -> (DraftRecord) -> DraftRowExtras? = { { null } },
    viewModel: SyncAndDraftsViewModel = koinViewModel(),
    conflictViewModel: ConflictInboxViewModel = koinViewModel(),
) {
    val uiState by viewModel.stateFlow.collectAsStateWithLifecycle()
    val conflictState by conflictViewModel.stateFlow.collectAsStateWithLifecycle()
```

</details>

```kotlin
sealed interface SyncAndDraftsAction
```
Cross-form draft actions accepted by `SyncAndDraftsViewModel`.

```kotlin
sealed interface SyncAndDraftsUiState
```
UI state for the Sync & Drafts screen.

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/SyncAndDraftsPreview.kt:35</code></summary>

```kotlin
    KptTheme {
        SyncAndDraftsScreenContent(
            uiState = SyncAndDraftsUiState.Success(
                drafts = listOf(
                    DraftRecord(3, "bill", "electricity", SubmitOutboxStatus.PENDING, 0, 0, null),
                    DraftRecord(4, "loan", "home-loan", SubmitOutboxStatus.PENDING, 0, 0, null),
                ),
```

</details>

### `feature/settings/src/commonMain/kotlin/kpt/feature/settings/TestTags.kt`

```kotlin
object TestTags
```
Append-only test-tag registry for the settings feature. Consumed by Compose UI tests in `feature/settings/src/commonTest/`. APPEND-ONLY contract (RULE-KMP-COMPOSE-UITEST-001 CU-5).

<details><summary>Used in the template — <code>feature/charge/src/commonMain/kotlin/kpt/feature/charge/detail/ChargeDetailScreen.kt:106</code></summary>

```kotlin
        title = stringResource(Res.string.feature_charge_details),
        onBackPressed = { onAction(ChargeDetailAction.NavigateBack) },
        modifier = modifier.testTag(TestTags.ChargeDetail.SCREEN),
        actions = {
            // Only with something to edit, and only where Fineract can update it.
            if (canEdit && charge is ScreenState.Content) {
                IconButton(
```

</details>

- `const val ABOUT_ROW: String = "settings_about_row"` — The settings row that opens About.
- `const val OFFLINE_SYNC_ROW: String = "settings_offline_sync_row"` — The settings row that opens offline sync.
- `const val SECURITY_ROW: String = "settings_security_row"` — Settings › Security (feature appLock, security mode).
- `const val PRIVACY_ROW: String = "settings_privacy_row"` — The Privacy row that opens `PrivacySheet`.
- `const val SCREEN: String = "settings_screen"` — Root scaffold — always rendered regardless of dialog state.
- `const val SHEET: String = "privacy_sheet"` — The bottom sheet root.
- `const val ANALYTICS_SWITCH: String = "privacy_analytics_switch"` — The usage-analytics consent switch row.
- `const val CRASH_REPORTS_SWITCH: String = "privacy_crash_reports_switch"` — The crash-reporting consent switch row.
- `const val POLICY_LINK: String = "privacy_policy_link"` — The link that opens the privacy policy in the in-app browser.
- `const val SCREEN: String = "notification_screen"` — Root scaffold — always rendered regardless of content state.
- `const val SCREEN: String = "sync_and_drafts_screen"` — Root scaffold — always rendered regardless of content state.
- `const val PRUNE: String = "sync_and_drafts_prune"` — The manual "Prune expired" button (rendered only when there is content).
- `const val OPEN: String = "sync_and_drafts_open"` — The control that opens the sync and drafts screen.

### `feature/settings/src/commonMain/kotlin/kpt/feature/settings/di/SettingsModule.kt`

```kotlin
val SettingsModule = module
```
Koin bindings for the settings feature's view models.

### `feature/settings/src/commonMain/kotlin/kpt/feature/settings/serverconfig/ServerConfigRoute.kt`

```kotlin
data object ServerConfigRoute
```
The server-config screen.

<details><summary>Used in the template — <code>feature/settings/src/commonTest/kotlin/kpt/feature/settings/serverconfig/CloseServerConfigUiTest.kt:44</code></summary>

```kotlin
                composable<TestHomeRoute> {}
                composable<TestSignInRoute> {}
                composable<ServerConfigRoute> {}
            }
        }
        runOnIdle {
            nav.navigate(ServerConfigRoute)
```

</details>

```kotlin
fun NavController.navigateToServerConfig(navOptions: NavOptions? = null) =
```
Opens the server-config screen.

```kotlin
fun NavGraphBuilder.serverConfigDestination(
```
Server-config destination, installed on the **ROOT** graph — deliberately NOT annotated `@FeatureDestination`.

```kotlin
fun NavController.closeServerConfig()
```
Closes the server screen if it is still on the back stack, and does nothing otherwise.

### `feature/settings/src/commonMain/kotlin/kpt/feature/settings/serverconfig/ServerConfigScreen.kt`

```kotlin
fun ServerConfigScreen(
```
Server configuration — the approved D2a design (MIFOSAC-877).

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/serverconfig/ServerConfigRoute.kt:51</code></summary>

```kotlin
) {
    composableWithPushTransitions<ServerConfigRoute> {
        ServerConfigScreen(
            onBackClick = onBackClick,
            onReturnToSignIn = onReturnToSignIn,
            onOpenSyncAndDrafts = onOpenSyncAndDrafts,
        )
```

</details>

### `feature/settings/src/commonMain/kotlin/kpt/feature/settings/serverconfig/ServerConfigTestTags.kt`

```kotlin
object ServerConfigTestTags
```
Test tags of the server configuration screen (ui.yaml#components testTag), shared by previews, UI tests and Maestro.

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/serverconfig/ServerConfigList.kt:102</code></summary>

```kotlin
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(16.dp)
            .testTag(ServerConfigTestTags.IN_USE),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconTile(
            AppIcons.CloudQueue,
```

</details>

- `const val TOP_BAR = "server_config_top_bar"` — The top app bar.
- `const val LOADING = "server_config_loading"` — The list-shaped shimmer while the first data loads.
- `const val OFFLINE = "server_config_offline"` — "You're offline…" banner.
- `const val IN_USE = "server_config_in_use"` — The server in use.
- `const val OWN_ROW = "server_config_own_row"` — One of the officer's own servers.
- `const val OWN_MENU = "server_config_own_menu"` — An own server's ⋮ menu.
- `const val OWN_EMPTY = "server_config_own_empty"` — "No servers of your own yet".
- `const val ADD = "server_config_add"` — Add server.
- `const val USE = "server_config_use"` — Use on a row.
- `const val DEMO_HEADER = "server_config_demo_header"` — The Try a demo header (collapsed or open).
- `const val DEMO_UPDATED = "server_config_demo_updated"` — "Updated …".
- `const val DEMO_ROW = "server_config_demo_row"` — One demo instance.
- `const val DEMO_DETAILS = "server_config_demo_details"` — A demo instance's name and address: tap to see its details.
- `const val FROM_DEMO_NOTICE = "server_config_from_demo_notice"` — The Add form's line saying its details came from a shared demo instance.
  _…more members; read the file._

### `feature/settings/src/commonMain/kotlin/kpt/feature/settings/serverconfig/ServerConfigViewModel.kt`

```kotlin
class ServerConfigViewModel(
```
Server configuration (D2a, MIFOSAC-877): the server in use, the officer's own servers, and the published demo instances with "Try as {role}".

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/di/SettingsModule.kt:27</code></summary>

```kotlin
    // core-base StoreModule, included via appStoreModule).
    viewModelOf(::ConflictInboxViewModel)
    viewModelOf(::ServerConfigViewModel)
    viewModelOf(::SignOutViewModel)
}
```

</details>

```kotlin
data class ServerConfigEdits(
```
What the officer has changed on this screen; the rest of `ServerConfigUiState` comes from the repositories.

```kotlin
data class PendingSwitch(val serverId: String, val offerRole: String?)
```
A switch waiting for confirmation.

```kotlin
data class ServerConfigUiState(
```
Everything the server configuration screen renders.

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/serverconfig/ServerConfigList.kt:94</code></summary>

```kotlin
/** rounded-md surface-container-low p-4 gap-3: cloud tile, name + "In use" chip, host, tenant, signed in as. */
@Composable
internal fun InUseCard(state: ServerConfigUiState) {
    val inUse = state.inUse ?: return
    Row(
        modifier = Modifier
            .fillMaxWidth()
```

</details>

```kotlin
data class ServerFormState(
```
The Add / Edit server form (full screen on phones, a dialog from 600dp).

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/serverconfig/ServerConfigScreenPreview.kt:70</code></summary>

```kotlin
)

private val arinForm = ServerFormState(
    name = arin.name,
    address = "https://fineract.bancoarin.mx",
    tenant = "arin",
    advanced = true,
```

</details>

```kotlin
enum class ServerFormField
```
The form's fields, so a failure can be shown on its own field.

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/serverconfig/ServerFormContent.kt:387</code></summary>

```kotlin
        label = Res.string.feature_settings_server_name,
        error = Res.string.feature_settings_server_error_name.takeIf {
            form.name.isNotEmpty() && ServerFormField.Name in failures
        },
        tag = ServerConfigTestTags.NAME,
        capitalization = KeyboardCapitalization.Sentences,
    )
```

</details>

```kotlin
sealed interface ServerDialog
```
The dialogs this screen shows.

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/serverconfig/ServerConfigScreen.kt:423</code></summary>

```kotlin
/** Scrim on-surface/40 + a 342dp rounded-sheet surface-container-high card: headline-sm, body-md, text buttons. */
@Composable
private fun ServerDialogs(dialog: ServerDialog, onAction: (ServerConfigAction) -> Unit) {
    when (dialog) {
        is ServerDialog.SwitchConfirm -> DialogCard(
            title = stringResource(Res.string.feature_settings_server_switch_title, dialog.target),
            body = stringResource(Res.string.feature_settings_server_switch_body, dialog.target),
```

</details>

```kotlin
sealed interface ServerConfigAction
```
What the officer did on the server configuration screen.

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/serverconfig/ServerConfigList.kt:158</code></summary>

```kotlin
/** "Your servers": title-sm label, rows (or the empty illustration), the tonal Add server pill. */
@Composable
internal fun YourServers(state: ServerConfigUiState, onAction: (ServerConfigAction) -> Unit, wide: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionLabel(stringResource(Res.string.feature_settings_server_your_servers))
        if (state.own.isEmpty()) {
            Column(
```

</details>

```kotlin
sealed interface ServerConfigEvent
```
One-off effects of the server configuration screen.

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/serverconfig/ServerConfigScreen.kt:120</code></summary>

```kotlin
        viewModel.eventFlow.collect { event ->
            when (event) {
                ServerConfigEvent.ReturnToSignIn -> onReturnToSignIn()
                ServerConfigEvent.OpenSyncAndDrafts -> onOpenSyncAndDrafts()
                is ServerConfigEvent.NowUsing -> scope.launch {
                    snackbar.showSnackbar(nowUsing.replace("%s", event.name))
                }
```

</details>

### `feature/settings/src/commonMain/kotlin/kpt/feature/settings/signout/SignOutDialog.kt`

```kotlin
fun SignOutDialog(state: SignOutState, onAction: (SignOutAction) -> Unit)
```
The sign-out choice, shown while `SignOutState.confirming`. Stateless — `SignOutViewModel` owns it.

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/SettingsBody.kt:99</code></summary>

```kotlin
    val signOut by signOutViewModel.stateFlow.collectAsStateWithLifecycle()
    if (signOut.confirming) {
        SignOutDialog(state = signOut, onAction = { signOutViewModel.trySendAction(it) })
    }
}
```

</details>

### `feature/settings/src/commonMain/kotlin/kpt/feature/settings/signout/SignOutTestTags.kt`

```kotlin
object SignOutTestTags
```
Tags for the sign-out row and its confirm sheet.

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/SettingsScreen.kt:175</code></summary>

```kotlin
                    accentColor = MaterialTheme.colorScheme.error,
                    onClick = it,
                    modifier = Modifier.testTag(SignOutTestTags.ROW),
                )
            }
            Spacer(modifier = Modifier.fillMaxWidth().padding(sp.sm))
            VersionLabel(onLongClick = onFooterLongClick)
```

</details>

- `const val ROW = "settings.sign_out"` — The settings row that starts sign-out.
- `const val CONFIRM = "settings.sign_out.confirm"` — The confirm sheet's sign-out button.
- `const val KEEP_DATA = "settings.sign_out.keep_data"` — The "keep my data" choice.
- `const val CLEAR_DATA = "settings.sign_out.clear_data"` — The "remove my data" choice.
- `const val FAILED = "settings.sign_out.failed"` — The message shown when sign-out did not finish.

### `feature/settings/src/commonMain/kotlin/kpt/feature/settings/signout/SignOutViewModel.kt`

```kotlin
class SignOutViewModel(
```
Sign-out, at the bottom of Settings (moved from the Profile tab, 2026-10-25). Local only, so it works offline — a field officer who cannot sign out without signal is stranded.

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/SettingsBody.kt:68</code></summary>

```kotlin
    onOfflineSyncClick: (() -> Unit)? = null,
    onSecurityClick: (() -> Unit)? = null,
    signOutViewModel: SignOutViewModel = koinViewModel(),
) {
    var showThemeDialog by rememberSaveable { mutableStateOf(false) }
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var showPrivacySheet by rememberSaveable { mutableStateOf(false) }
```

</details>

```kotlin
enum class SignOutMode
```
What sign-out removes. `SessionAndData` is the default: it deletes everything the app stored, unsynced work included. `SessionOnly` keeps cached clients and unsynced work for the next sign-in.

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/signout/SignOutDialog.kt:59</code></summary>

```kotlin
                    Text(
                        stringResource(
                            if (state.mode == SignOutMode.SessionAndData) {
                                Res.string.feature_settings_sign_out_confirm_clear
                            } else {
                                Res.string.feature_settings_sign_out_confirm
                            },
```

</details>

```kotlin
data class SignOutState(
```
What the sign-out flow shows: the confirm sheet, the chosen mode and progress.

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/signout/SignOutDialog.kt:45</code></summary>

```kotlin
/** The sign-out choice, shown while [SignOutState.confirming]. Stateless — [SignOutViewModel] owns it. */
@Composable
fun SignOutDialog(state: SignOutState, onAction: (SignOutAction) -> Unit) {
    if (state.confirming) {
        AlertDialog(
            onDismissRequest = { onAction(SignOutAction.Cancelled) },
            title = { Text(stringResource(Res.string.feature_settings_sign_out)) },
```

</details>

```kotlin
sealed interface SignOutAction
```
What the officer did in the sign-out flow.

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/SettingsBody.kt:84</code></summary>

```kotlin
        onSecurityClick = onSecurityClick,
        onPrivacyClick = { showPrivacySheet = true },
        onSignOutClick = { signOutViewModel.trySendAction(SignOutAction.Requested) },
        modifier = modifier,
    )

    if (showThemeDialog) {
```

</details>

```kotlin
sealed interface SignOutEvent
```
One-off effects of the sign-out flow, for the screen to act on.

<details><summary>Used in the template — <code>feature/settings/src/commonTest/kotlin/kpt/feature/settings/signout/SignOutViewModelTest.kt:59</code></summary>

```kotlin
        assertEquals(SignOutMode.SessionAndData, vm.stateFlow.value.mode)
        vm.trySendAction(SignOutAction.Confirmed)
        assertEquals(SignOutEvent.SignedOut, vm.eventFlow.first())
        assertEquals(listOf(true), auth.signOuts)
    }

    @Test
```

</details>

---

_33 type(s), 55 function(s)/property(ies); 88 carry KDoc at source; 0 authored example(s); 32 live call site(s)._
<!-- api-docs:end -->
