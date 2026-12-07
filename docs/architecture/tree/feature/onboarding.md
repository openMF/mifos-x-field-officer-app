# `feature/onboarding/`

> Part of [`feature/`](../feature.md)  
> **Measured:** 92 tracked files — 26× `.kt`, 21× `.xml`, 21× `.png`, 12× `.webp`, 11× `.json`

**26 Kotlin files** — 1 screen(s), 1 ViewModel(s).

Screens: `OnboardingScreen`

ViewModels: `OnboardingViewModel`

**Consumes:** `core/store/user`

<!-- tree-scaffold:end -->
## Significance

_Authored below this marker; regeneration never touches it._

First-run onboarding, and the place an app asks for analytics and crash-report consent before collecting
anything. Three intro pages and a privacy page, shown once on a fresh install.

**It is off by default.** `RootNavViewModel` routes to it only when `UserData.firstTimeUser` is true, and a fresh
install's value comes from `app-profile/app.yaml#security.first_run_onboarding` (generated into
`AppSecurityConfig.FIRST_RUN_ONBOARDING`, default `false`). An app that turns it on gets the screen on first launch;
every other app is unaffected. `RootNavScreen` installs it on the root graph — it is not a `@FeatureDestination`,
because it runs before the authenticated graph exists.

**The consent behaviour is the part to keep when you rebrand it.** Both switches start OFF. Nothing is saved while
the user browses or flips switches — only a finishing button writes. "Allow and get started" is the one-tap
affirmative consent (both on); "Continue without sharing" / "Continue with my choices" saves the switches exactly as
shown, and is the same size and prominence. Pre-ticked switches, or "turn it off later in Settings", are not valid
consent under GDPR/ePrivacy, UK GDPR/PECR or India's DPDP Act. The two choices are written FIRST and
`setFirstTimeState(false)` LAST, so RootNav only moves on once consent is stored; `PrivacyConsentApplier` then
applies it on every platform. A failed write keeps the user on the privacy page and does not mark first run done.

**What a fork changes:** the three intro pages (copy, page art — this starter uses design-system icons, a fork
drops in its own illustrations and brand mark), and the agreement wording. The Terms link reads
`AppOrgLinks["terms"]` (`app-profile/app.yaml#org.links.terms`) and the policy link
`AppPrivacyConfig.PRIVACY_POLICY_URL`, both opened in-app. An app with a server-setup screen passes it to
`onboardingDestination(onOpenServerConfig = …)` to show a "Set up your server" link; the template passes nothing and
the link is hidden.

**Layout:** the page dots and actions sit in a fixed bottom bar, only the content above scrolls, and pages move with
the template shared-axis motion (`KptSharedAxis`). Wide windows get a two-pane layout. System back and horizontal
swipes move between pages; back on the first page leaves without saving.

Like the other `feature/` starters, this module is fork-owned once forked: a template sync never overwrites it.

<!-- api-docs:begin module=feature/onboarding sha=a20b542c06e6a7041fdfd0ca40dff9208b76985a -->
## API reference

_Generated from `feature/onboarding` at tree `a20b542c06e6` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

This module is **fork-owned and writable** — the opposite of `core-base/**`. It is published
here as a WORKED EXAMPLE: this is the shape a generator should produce for a new feature,
with its real Screen / ViewModel / Route wiring. Call into `core/**` and `core-base/**`
rather than re-declaring what they already own.

### `feature/onboarding/src/commonMain/kotlin/kpt/feature/onboarding/OnboardingRoute.kt`

```kotlin
data object OnboardingRoute
```
First-run onboarding — three intro pages and the privacy consent page.

```kotlin
fun NavController.navigateToOnboarding(navOptions: NavOptions? = null) = navigate(OnboardingRoute, navOptions)
```
Opens onboarding.

```kotlin
fun NavGraphBuilder.onboardingDestination(onOpenServerConfig: () -> Unit)
```
Onboarding is NOT annotated `@FeatureDestination`, for the same reason sign-in is not: that annotation registers onto the AUTHENTICATED graph, and onboarding runs before sign-in.

### `feature/onboarding/src/commonMain/kotlin/kpt/feature/onboarding/di/OnboardingModule.kt`

```kotlin
val OnboardingModule = module
```
Koin bindings for the onboarding feature's view model; the platform picks the page set.

### `feature/onboarding/src/commonMain/kotlin/kpt/feature/onboarding/ui/OnboardingPlatform.kt`

```kotlin
enum class OnboardingPlatform
```
Which onboarding the running app shows (ui.yaml#platform_page_sets). The PLATFORM picks the page set; the window width only picks the layout — a phone platform on a tablet keeps the mobile pages in the split layout.

<details><summary>Used in the template — <code>feature/onboarding/src/androidMain/kotlin/kpt/feature/onboarding/ui/OnboardingPlatform.android.kt:13</code></summary>

```kotlin

/** Android shows the Mobile onboarding. */
actual val currentOnboardingPlatform: OnboardingPlatform = OnboardingPlatform.Mobile
```

</details>

```kotlin
expect val currentOnboardingPlatform: OnboardingPlatform
```
The platform this build runs on.

### `feature/onboarding/src/commonMain/kotlin/kpt/feature/onboarding/ui/OnboardingTestTags.kt`

```kotlin
object OnboardingTestTags
```
Stable handles for the onboarding screen — the Preview, the Compose UI test and the Maestro flow (idea-layer/screens/onboarding/maestro) all read these, never a hand-typed string. Names match ui.yaml#components[].testTag.

<details><summary>Used in the template — <code>feature/onboarding/src/commonMain/kotlin/kpt/feature/onboarding/ui/OnboardingActions.kt:125</code></summary>

```kotlin
                    onClick = { callbacks.onAction(OnboardingAction.Previous) },
                    enabled = !state.saving,
                    modifier = Modifier.testTag(OnboardingTestTags.BACK),
                ) {
                    Text(stringResource(Res.string.feature_onboarding_back))
                }
            }
```

</details>

- `const val SCREEN = "onboarding_pager"` — The screen root.
- `const val HERO = "onboarding_hero"` — The hero illustration (key frame + Lottie overlay).
- `const val HERO_SMALL = "onboarding_hero_small"` — The small hero on Before you start and the privacy page.
- `const val SKIP = "onboarding_skip"` — Skip, on the intro and step pages.
- `const val STEPPER = "onboarding_stepper"` — The 1 · 2 · 3 · 4 stepper (wide layouts).
- `const val TITLE = "onboarding_title"` — The page's title.
- `const val BODY = "onboarding_body"` — The page's body.
- `const val PAGE_INDICATOR = "onboarding_page_indicator"` — The page dots (compact layouts).
- `const val BACK = "onboarding_back"` — Back (wide layouts, from the second step).
- `const val NEXT = "onboarding_next"` — Next / Get started.
- `const val PERMISSIONS_TITLE = "onboarding_permissions_title"` — "Before you start".
- `const val PERMISSION_LOCATION = "onboarding_permission_location"` — The Location row.
- `const val PERMISSION_CAMERA = "onboarding_permission_camera"` — The Camera row.
- `const val PERMISSION_NOTIFICATIONS = "onboarding_permission_notifications"` — The Notifications row.
  _…more members; read the file._

### `feature/onboarding/src/commonMain/kotlin/kpt/feature/onboarding/ui/OnboardingViewModel.kt`

```kotlin
class OnboardingViewModel(
```
First-run onboarding (idea-layer/screens/onboarding, D1 redesign MIFOSAC-857). The page set depends on the platform (`pagesFor`): mobile shows four intro pages, Before you start and privacy; desktop and web show three steps and privacy.

<details><summary>Used in the template — <code>feature/onboarding/src/commonMain/kotlin/kpt/feature/onboarding/di/OnboardingModule.kt:19</code></summary>

```kotlin
/** Koin bindings for the onboarding feature's view model; the platform picks the page set. */
val OnboardingModule = module {
    viewModel { OnboardingViewModel(userDataRepository = get(), platform = currentOnboardingPlatform) }
}
```

</details>

```kotlin
enum class OnboardingPage
```
Every onboarding page; `pagesFor` picks the platform's set and order.

<details><summary>Used in the template — <code>feature/onboarding/src/commonMain/kotlin/kpt/feature/onboarding/ui/OnboardingActions.kt:105</code></summary>

```kotlin
    val sp = MaterialTheme.spacing
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(sp.sm)) {
        if (state.page == OnboardingPage.Privacy && state.saveFailed) SaveFailedText()
        // The two finishing buttons get a row of their own, equally wide — a narrow content panel cannot fit them
        // beside Back, and neither may be pushed out of view.
        if (state.page.actionKind() == ActionKind.Privacy) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(sp.sm)) {
```

</details>

```kotlin
fun pagesFor(platform: OnboardingPlatform): List<OnboardingPage> = when (platform)
```
The pages `platform` shows, in order (ui.yaml#platform_page_sets).

```kotlin
enum class OnboardingPermission
```
A device permission onboarding asks for.

<details><summary>Used in the template — <code>feature/onboarding/src/commonMain/kotlin/kpt/feature/onboarding/ui/OnboardingParts.kt:300</code></summary>

```kotlin
            when (page) {
                OnboardingPage.DeskOffline -> PermissionRow(
                    permission = OnboardingPermission.Notifications,
                    status = state.statusOf(OnboardingPermission.Notifications),
                    icon = AppIcons.OutlinedNotifications,
                    label = stringResource(Res.string.feature_onboarding_perm_notifications),
                    reason = stringResource(Res.string.feature_onboarding_desk_notifications_reason),
```

</details>

```kotlin
enum class OnboardingPermissionStatus
```
The answer a permission row shows.

<details><summary>Used in the template — <code>feature/onboarding/src/commonMain/kotlin/kpt/feature/onboarding/ui/OnboardingParts.kt:406</code></summary>

```kotlin
internal fun PermissionRow(
    permission: OnboardingPermission,
    status: OnboardingPermissionStatus,
    icon: ImageVector,
    label: String,
    reason: String,
    deniedText: String,
```

</details>

```kotlin
data class OnboardingState(
```
What the onboarding screen renders.

<details><summary>Used in the template — <code>feature/onboarding/src/commonMain/kotlin/kpt/feature/onboarding/ui/OnboardingActions.kt:64</code></summary>

```kotlin
 */
@Composable
internal fun CompactBottomBar(state: OnboardingState, callbacks: OnboardingCallbacks, modifier: Modifier = Modifier) {
    val sp = MaterialTheme.spacing
    val motion = MaterialTheme.motion
    Column(
        modifier = modifier.fillMaxWidth(),
```

</details>

```kotlin
sealed interface OnboardingAction
```
Intents accepted by `OnboardingViewModel`.

<details><summary>Used in the template — <code>feature/onboarding/src/commonMain/kotlin/kpt/feature/onboarding/ui/OnboardingActions.kt:123</code></summary>

```kotlin
            if (!state.isFirstPage) {
                TextButton(
                    onClick = { callbacks.onAction(OnboardingAction.Previous) },
                    enabled = !state.saving,
                    modifier = Modifier.testTag(OnboardingTestTags.BACK),
                ) {
                    Text(stringResource(Res.string.feature_onboarding_back))
```

</details>

### `feature/onboarding/src/commonMain/kotlin/kpt/feature/onboarding/ui/ReduceMotion.kt`

```kotlin
expect fun rememberReduceMotion(): Boolean
```
Whether the system asks for reduced motion. The onboarding heroes then show their still key frame and pages crossfade instead of sliding (ui.yaml#motion.hero_animation.reduce_motion).

---

_9 type(s), 20 function(s)/property(ies); 29 carry KDoc at source; 0 authored example(s); 8 live call site(s)._
<!-- api-docs:end -->
