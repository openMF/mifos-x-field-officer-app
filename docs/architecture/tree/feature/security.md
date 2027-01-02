# `feature/security/`

> Part of [`feature/`](../feature.md)  
> **Measured:** 36 tracked files — 20× `.xml`, 15× `.kt`, 1× `.kts`

**15 Kotlin files** — 3 screen(s), 3 ViewModel(s).

Screens: `AddDocumentScreen`, `DocumentVaultScreen`, `SecurityHomeScreen`

ViewModels: `AddDocumentViewModel`, `DocumentVaultViewModel`, `SecurityHomeViewModel`

**Consumes:** `core/store/security`

<!-- tree-scaffold:end -->
## Significance

_Authored below this marker; regeneration never touches it._

<!-- api-docs:begin module=feature/security sha=802865a4f175acb57f37870569c44eb012e83bf0 -->
## API reference

_Generated from `feature/security` at tree `802865a4f175` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

This module is **fork-owned and writable** — the opposite of `core-base/**`. It is published
here as a WORKED EXAMPLE: this is the shape a generator should produce for a new feature,
with its real Screen / ViewModel / Route wiring. Call into `core/**` and `core-base/**`
rather than re-declaring what they already own.

### `feature/security/src/commonMain/kotlin/kpt/feature/security/di/SecurityModule.kt`

```kotlin
val SecurityModule = module
```
Koin module for the security feature (Money Toolkit F9). Auto-included by the `@FeatureDestination` KSP aggregator (GeneratedFeatureKoinBindings). The `VaultRepository` binding is provided by `core/data`. VMs stay factory-bound.

<details><summary>Used in the template — <code>core-base/security/src/androidMain/kotlin/kpt/core/base/security/di/SecurityModule.android.kt:24</code></summary>

```kotlin

/** `platformSecurityModule` on Android. */
actual val platformSecurityModule: Module = module {
    single { SecureKeyProvider() }
    single<WipeTarget>(named("wipe.field-key")) {
        val keys = get<SecureKeyProvider>()
        WipeTarget("field encryption key") {
```

</details>

### `feature/security/src/commonMain/kotlin/kpt/feature/security/navigation/SecurityNavigation.kt`

```kotlin
data object SecurityGraphRoute
```
Route for the entire Security graph — entry for `NavController.navigateToSecurityCenter`.

```kotlin
data object SecurityHomeRoute
```
The security home — the graph's start destination.

```kotlin
data object DocumentVaultRoute
```
The document vault list.

```kotlin
data object DocumentAddRoute
```
Add a document to the vault.

```kotlin
fun NavController.navigateToSecurityCenter(navOptions: NavOptions? = null)
```
Entry point — jump into the security graph (e.g. from the Money tab / Home).

```kotlin
fun NavGraphBuilder.securityCenterGraph(navController: NavController)
```
Wires the self-contained security graph into a parent `NavGraphBuilder`. `@FeatureDestination`: the KSP aggregator registers it with zero app-shell edit.

### `feature/security/src/commonMain/kotlin/kpt/feature/security/ui/AddDocumentScreen.kt`

```kotlin
fun AddDocumentScreen(
```
Add a document to the vault (F9). The "Choose file or photo" button is a demo stand-in for the platform picker; with a file picked + a title, Save stores the document metadata. On success the screen pops.

<details><summary>Used in the template — <code>feature/security/src/commonMain/kotlin/kpt/feature/security/navigation/SecurityNavigation.kt:70</code></summary>

```kotlin
        }
        composableWithPushTransitions<DocumentAddRoute> {
            AddDocumentScreen(
                onBackClick = { navController.popBackStackSafely() },
                onSaved = { navController.popBackStackSafely() },
            )
        }
```

</details>

### `feature/security/src/commonMain/kotlin/kpt/feature/security/ui/AddDocumentViewModel.kt`

```kotlin
class AddDocumentViewModel(
```
ViewModel for `AddDocumentScreen` (INPUT/FORM, F9). The demo "pick" (`pickDemo`) stands in for the platform file/photo picker — it sets a sample byte size so the write path is exercised without a real secure-storage seam.

<details><summary>Used in the template — <code>feature/security/src/commonMain/kotlin/kpt/feature/security/di/SecurityModule.kt:27</code></summary>

```kotlin
    viewModel { SecurityHomeViewModel(vaultRepository = get()) }
    viewModel { DocumentVaultViewModel(vaultRepository = get()) }
    viewModel { AddDocumentViewModel(vaultRepository = get()) }
}
```

</details>

### `feature/security/src/commonMain/kotlin/kpt/feature/security/ui/DocumentVaultScreen.kt`

```kotlin
fun DocumentVaultScreen(
```
The encrypted document vault list: per-document title, type chip, date and size; an "Add document" FAB. Empty → a prompt to add the first document. Built to the Stitch `document-vault` frame.

<details><summary>Used in the template — <code>feature/security/src/commonMain/kotlin/kpt/feature/security/navigation/SecurityNavigation.kt:64</code></summary>

```kotlin
        }
        composableWithPushTransitions<DocumentVaultRoute> {
            DocumentVaultScreen(
                onBackClick = { navController.popBackStackSafely() },
                onAddClick = { navController.navigate(DocumentAddRoute) },
            )
        }
```

</details>

### `feature/security/src/commonMain/kotlin/kpt/feature/security/ui/DocumentVaultViewModel.kt`

```kotlin
class DocumentVaultViewModel(
```
Read-side ViewModel for `DocumentVaultScreen` (F9). `documents` is the vault list; `delete` removes one. `S = Unit`.

<details><summary>Used in the template — <code>feature/security/src/commonMain/kotlin/kpt/feature/security/di/SecurityModule.kt:26</code></summary>

```kotlin
val SecurityModule = module {
    viewModel { SecurityHomeViewModel(vaultRepository = get()) }
    viewModel { DocumentVaultViewModel(vaultRepository = get()) }
    viewModel { AddDocumentViewModel(vaultRepository = get()) }
}
```

</details>

### `feature/security/src/commonMain/kotlin/kpt/feature/security/ui/SecurityHomeScreen.kt`

```kotlin
fun SecurityHomeScreen(
```
The security home: a link to the existing app-lock setup, an analytics-consent switch, the document vault entry, and the data actions (export / wipe). App lock itself is NOT re-implemented here — this delegates to the app-lock feature.

<details><summary>Used in the template — <code>feature/security/src/commonMain/kotlin/kpt/feature/security/navigation/SecurityNavigation.kt:57</code></summary>

```kotlin
    navigation<SecurityGraphRoute>(startDestination = SecurityHomeRoute) {
        composableWithPushTransitions<SecurityHomeRoute> {
            SecurityHomeScreen(
                onBackClick = { navController.popBackStackSafely() },
                onAppLockClick = { navController.navigateToSecurity() },
                onVaultClick = { navController.navigate(DocumentVaultRoute) },
            )
```

</details>

### `feature/security/src/commonMain/kotlin/kpt/feature/security/ui/SecurityHomeViewModel.kt`

```kotlin
class SecurityHomeViewModel(
```
ViewModel for `SecurityHomeScreen` (F9). Surfaces the vault roll-up + the analytics-consent flag and the data actions (export / wipe). App lock itself is the existing app-lock feature, which the screen links to. `S = Unit`.

<details><summary>Used in the template — <code>feature/security/src/commonMain/kotlin/kpt/feature/security/di/SecurityModule.kt:25</code></summary>

```kotlin
 */
val SecurityModule = module {
    viewModel { SecurityHomeViewModel(vaultRepository = get()) }
    viewModel { DocumentVaultViewModel(vaultRepository = get()) }
    viewModel { AddDocumentViewModel(vaultRepository = get()) }
}
```

</details>

### `feature/security/src/commonMain/kotlin/kpt/feature/security/ui/TestTags.kt`

```kotlin
object TestTags
```
Append-only test-tag registry for the security feature (Money Toolkit F9). Consumed by per-screen Compose UI tests + the Maestro flow. APPEND-ONLY (RULE-KMP-COMPOSE-UITEST-001 CU-5).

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

- `const val SCAFFOLD: String = "security_home_scaffold"` — Root scaffold.
- `const val APP_LOCK: String = "security_app_lock"` — The app-lock row (opens the existing app-lock setup).
- `const val ANALYTICS: String = "security_analytics"` — The analytics-consent switch.
- `const val VAULT: String = "security_vault_link"` — The document-vault entry card.
- `const val EXPORT: String = "security_export"` — The data-export action.
- `const val WIPE: String = "security_wipe"` — The wipe-all-data action.
- `const val WIPE_CONFIRM: String = "security_wipe_confirm"` — Confirm button in the wipe dialog.
- `const val SCAFFOLD: String = "document_vault_scaffold"` — Root scaffold.
- `const val LIST: String = "document_vault_list"` — The document list.
- `const val ROW: String = "vault_row"` — Per-row tag prefix. Full tag = `"${ROW}_${doc.id}"`.
- `const val FAB: String = "vault_fab"` — The add-document FAB.
- `const val SCAFFOLD: String = "add_document_scaffold"` — Root scaffold.
- `const val PICK: String = "document_pick"` — The pick-file button (demo).
- `const val TITLE: String = "document_title"` — The title field.
  _…more members; read the file._

---

_8 type(s), 20 function(s)/property(ies); 28 carry KDoc at source; 0 authored example(s); 8 live call site(s)._
<!-- api-docs:end -->
