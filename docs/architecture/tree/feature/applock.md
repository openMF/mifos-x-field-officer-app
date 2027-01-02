# `feature/applock/`

> Part of [`feature/`](../feature.md)  
> **Measured:** 33 tracked files — 17× `.png`, 14× `.kt`, 1× `.kts`, 1× `.xml`

**14 Kotlin files** — 1 screen(s), 1 ViewModel(s).

Screens: `AppLockScreen`

ViewModels: `AppLockViewModel`

**Consumes:** `core/store/applock`, `core/store/auth`, `core/store/dashboard`, `core/store/serverconfig`, `core/store/session`, `core/store/testing`

<!-- tree-scaffold:end -->
## Significance

_Authored below this marker; regeneration never touches it._

The passcode / biometric gate that fronts the app after launch and after the auto-lock timer. It is the
template's showcase for a **pure-UI feature with NO store**: `AppLockViewModel` holds only local
interaction state in `S` (`AppLockState`: entered digits, lock step, auto-lock setting) and drives
platform seams — `AppLockController` (lock timer, biometric availability), `AppLockGate` (setup done),
`BiometricAuthenticator` (`expect`/`actual` per platform) — through typed `AppLockAction`s. The one
reactive read it does take (`provider.identity()`, the signed-in officer for the header) is a seam flow,
not a store stream, so it is folded into `S` rather than exposed as a `ScreenDataStream`; a feature with
a store-backed read uses the stream idiom instead (`feature/loans`). Forks keep the gate and swap the
provider; the passcode itself lives in `core/datastore` via `UserDataRepository`, never here.

<!-- api-docs:begin module=feature/applock sha=2e75649f40e145601d702252a3be2a81a6256613 -->
## API reference

_Generated from `feature/applock` at tree `2e75649f40e1` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

This module is **fork-owned and writable** — the opposite of `core-base/**`. It is published
here as a WORKED EXAMPLE: this is the shape a generator should produce for a new feature,
with its real Screen / ViewModel / Route wiring. Call into `core/**` and `core-base/**`
rather than re-declaring what they already own.

### `feature/applock/src/commonMain/kotlin/kpt/feature/applock/AppLockHost.kt`

```kotlin
fun AppLockHost(
```
Draws the app lock OVER `content` (the whole navigation) instead of navigating to it, so unlocking returns to the exact screen the officer left — its back stack and state intact (appLock flow.yaml#flow_logic: `pop` to the previous screen).

### `feature/applock/src/commonMain/kotlin/kpt/feature/applock/SecurityRoute.kt`

```kotlin
data object SecurityRoute
```
Settings › Security (appLock security mode). Setup and unlock are not routes: `AppLockHost` draws them over the navigation, so the screen underneath keeps its place.

```kotlin
fun NavGraphBuilder.securityDestination(onBackClick: () -> Unit)
```
Registers Settings › Security; back returns to Settings.

```kotlin
fun NavController.navigateToSecurity() = navigate(SecurityRoute)
```
Opens Settings › Security.

### `feature/applock/src/commonMain/kotlin/kpt/feature/applock/di/AppLockModule.kt`

```kotlin
val AppLockModule = module
```
Koin bindings for the app lock. The mode is a parameter: one view model class, three uses.

### `feature/applock/src/commonMain/kotlin/kpt/feature/applock/ui/AppLockScreen.kt`

```kotlin
fun AppLockScreen(mode: LockMode, modifier: Modifier = Modifier, instance: Int = 0, onClose: () -> Unit = {})
```
The app lock — the approved D3 design (MIFOSAC-859). **UI source: the Stitch frames under `idea-layer/mockups/appLock/stitch/`** (RULE-UI-SOURCE-001 US9), on the D1 theme.

<details><summary>Used in the template — <code>feature/applock/src/commonMain/kotlin/kpt/feature/applock/AppLockHost.kt:107</code></summary>

```kotlin
            LockGate.Open -> Unit
            LockGate.GetReady -> getReady(gate::getReadyDone)
            LockGate.Setup -> AppLockScreen(mode = LockMode.Setup, instance = generation.intValue)
            LockGate.Locked -> AppLockScreen(mode = LockMode.Unlock, instance = generation.intValue)
        }
    }
}
```

</details>

### `feature/applock/src/commonMain/kotlin/kpt/feature/applock/ui/AppLockState.kt`

```kotlin
enum class LockMode
```
The three uses of the one lock route (ui.yaml#modes).

<details><summary>Used in the template — <code>feature/applock/src/commonMain/kotlin/kpt/feature/applock/AppLockHost.kt:107</code></summary>

```kotlin
            LockGate.Open -> Unit
            LockGate.GetReady -> getReady(gate::getReadyDone)
            LockGate.Setup -> AppLockScreen(mode = LockMode.Setup, instance = generation.intValue)
            LockGate.Locked -> AppLockScreen(mode = LockMode.Unlock, instance = generation.intValue)
        }
    }
}
```

</details>

```kotlin
enum class LockStep
```
What the screen is showing (ui.yaml#states, with mismatch / wrong as `PadMessage`s on a pad step).

<details><summary>Used in the template — <code>feature/applock/src/commonMain/kotlin/kpt/feature/applock/ui/AppLockPreviews.kt:29</code></summary>

```kotlin
private val irving = Officer(firstName = "Irving", initials = "IZ", username = "fieldofficer", tenant = "mifos-bank-1")

private val setup = AppLockState(mode = LockMode.Setup, step = LockStep.Create, officer = irving)
private val unlock = AppLockState(
    mode = LockMode.Unlock,
    step = LockStep.Locked,
    officer = irving,
```

</details>

```kotlin
sealed interface PadMessage
```
The line under the dots.

<details><summary>Used in the template — <code>feature/applock/src/commonMain/kotlin/kpt/feature/applock/ui/AppLockPreviews.kt:70</code></summary>

```kotlin
@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun AppLockConfirmMismatchPreview() = Frame(setup.copy(message = PadMessage.Mismatch))

@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun AppLockBiometricOfferPreview() = Frame(setup.copy(step = LockStep.BiometricOffer))
```

</details>

```kotlin
data class Officer(
```
Who the lock greets — never more than this; nothing about clients or accounts (NFR-LOCK-01).

<details><summary>Used in the template — <code>feature/applock/src/commonMain/kotlin/kpt/feature/applock/ui/AppLockPreviews.kt:27</code></summary>

```kotlin
 */

private val irving = Officer(firstName = "Irving", initials = "IZ", username = "fieldofficer", tenant = "mifos-bank-1")

private val setup = AppLockState(mode = LockMode.Setup, step = LockStep.Create, officer = irving)
private val unlock = AppLockState(
    mode = LockMode.Unlock,
```

</details>

```kotlin
data class AppLockState(
```
The app lock screen's state. The digits typed are not here — only how many — so nothing that renders or logs state can show them.

<details><summary>Used in the template — <code>feature/applock/src/commonMain/kotlin/kpt/feature/applock/ui/AppLockPreviews.kt:29</code></summary>

```kotlin
private val irving = Officer(firstName = "Irving", initials = "IZ", username = "fieldofficer", tenant = "mifos-bank-1")

private val setup = AppLockState(mode = LockMode.Setup, step = LockStep.Create, officer = irving)
private val unlock = AppLockState(
    mode = LockMode.Unlock,
    step = LockStep.Locked,
    officer = irving,
```

</details>

```kotlin
sealed interface AppLockAction
```
What the screen can ask for (ui.yaml#components on_click / on_select / on_toggle).

<details><summary>Used in the template — <code>feature/applock/src/commonMain/kotlin/kpt/feature/applock/ui/AppLockScreen.kt:91</code></summary>

```kotlin

@Composable
internal fun AppLockContent(state: AppLockState, onAction: (AppLockAction) -> Unit, modifier: Modifier = Modifier) {
    // ui.yaml#modes: setup cannot be skipped and unlock never steps behind the lock, so back is taken here; in
    // Settings › Security it closes the change-passcode steps, then the screen.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
```

</details>

```kotlin
sealed interface AppLockEvent
```
One-shot outcomes the route acts on.

<details><summary>Used in the template — <code>feature/applock/src/commonMain/kotlin/kpt/feature/applock/ui/AppLockScreen.kt:83</code></summary>

```kotlin
        viewModel.eventFlow.collect { event ->
            when (event) {
                AppLockEvent.Close -> onClose()
            }
        }
    }
    AppLockContent(state = state, onAction = viewModel::trySendAction, modifier = modifier)
```

</details>

### `feature/applock/src/commonMain/kotlin/kpt/feature/applock/ui/AppLockTestTags.kt`

```kotlin
object AppLockTestTags
```
The app lock's test tags — ui.yaml#components testTag, verbatim.

<details><summary>Used in the template — <code>feature/applock/src/commonMain/kotlin/kpt/feature/applock/ui/AppLockScreen.kt:126</code></summary>

```kotlin
            Row(Modifier.fillMaxSize()) {
                BrandPane(
                    Modifier.fillMaxHeight().width(min(windowWidth * 0.4f, 560.dp)).testTag(AppLockTestTags.BRAND_BAND),
                )
                MainPane(
                    state = state,
                    width = width,
```

</details>

- `const val BRAND_BAND = "applock_brand_band"` — brand_band (and the expanded start pane).
- `const val POWERED_BY = "applock_powered_by"` — powered_by.
- `const val AVATAR = "applock_avatar"` — avatar.
- `const val WELCOME = "applock_welcome"` — welcome_title.
- `const val ACCOUNT = "applock_account"` — account_line.
- `const val UNLOCK_BIOMETRIC = "applock_unlock_biometric"` — unlock_button.
- `const val USE_PASSCODE = "applock_use_passcode"` — use_passcode_button.
- `const val SWITCH_ACCOUNT = "applock_switch_account"` — switch_account_link.
- `const val PASSCODE_TITLE = "applock_passcode_title"` — passcode_title.
- `const val PASSCODE_MESSAGE = "applock_passcode_message"` — passcode_message.
- `const val PASSCODE_DOTS = "applock_passcode_dots"` — passcode_dots.
- `const val NUMBER_PAD = "applock_number_pad"` — number_pad.
- `fun key(digit: Int) = "applock_key_$digit"` — One key of the pad: `applock_key_0` … `applock_key_9`.
- `fun length(length: Int) = "applock_length_$length"` — passcode_length: the chip for a `length`-digit passcode on Create.
  _…more members; read the file._

### `feature/applock/src/commonMain/kotlin/kpt/feature/applock/ui/AppLockViewModel.kt`

```kotlin
class AppLockViewModel(
```
The app lock (feature appLock, flow.yaml#transitions): set a passcode, unlock, and Settings › Security.

<details><summary>Used in the template — <code>feature/applock/src/commonMain/kotlin/kpt/feature/applock/di/AppLockModule.kt:20</code></summary>

```kotlin
val AppLockModule = module {
    viewModel { (mode: LockMode) ->
        AppLockViewModel(
            mode = mode,
            repository = get(),
            gate = get(),
            biometric = get(),
```

</details>

---

_10 type(s), 19 function(s)/property(ies); 29 carry KDoc at source; 0 authored example(s); 10 live call site(s)._
<!-- api-docs:end -->
