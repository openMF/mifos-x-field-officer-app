# `feature/household/`

> Part of [`feature/`](../feature.md)  
> **Measured:** 39 tracked files — 20× `.xml`, 18× `.kt`, 1× `.kts`

**18 Kotlin files** — 4 screen(s), 4 ViewModel(s).

Screens: `AddSharedExpenseScreen`, `HouseholdHomeScreen`, `MemberInviteScreen`, `SyncSettingsScreen`

ViewModels: `AddSharedExpenseViewModel`, `HouseholdHomeViewModel`, `MemberInviteViewModel`, `SyncSettingsViewModel`

**Consumes:** `core/store/household`

<!-- tree-scaffold:end -->
## Significance

_Authored below this marker; regeneration never touches it._

<!-- api-docs:begin module=feature/household sha=0de86d86b37618b8878ee3158cb34381807b8f6e -->
## API reference

_Generated from `feature/household` at tree `0de86d86b376` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

This module is **fork-owned and writable** — the opposite of `core-base/**`. It is published
here as a WORKED EXAMPLE: this is the shape a generator should produce for a new feature,
with its real Screen / ViewModel / Route wiring. Call into `core/**` and `core-base/**`
rather than re-declaring what they already own.

### `feature/household/src/commonMain/kotlin/kpt/feature/household/di/HouseholdModule.kt`

```kotlin
val HouseholdModule = module
```
Koin module for the household feature (Money Toolkit F8). Auto-included by the `@FeatureDestination` KSP aggregator (GeneratedFeatureKoinBindings). The `HouseholdRepository` binding is provided by `core/data` (local-first + demo cloud sync).

### `feature/household/src/commonMain/kotlin/kpt/feature/household/navigation/HouseholdNavigation.kt`

```kotlin
data object HouseholdGraphRoute
```
Route for the entire Household graph — entry for `NavController.navigateToHousehold`.

```kotlin
data object HouseholdHomeRoute
```
The household home — the graph's start destination.

```kotlin
data object SharedExpenseAddRoute
```
Add a shared expense.

```kotlin
data object MemberInviteRoute
```
Invite a member (shareable code).

```kotlin
data object SyncSettingsRoute
```
Cloud-sync settings + conflict resolution.

```kotlin
fun NavController.navigateToHousehold(navOptions: NavOptions? = null)
```
Entry point — jump into the household graph (e.g. from the Money tab / Home).

```kotlin
fun NavGraphBuilder.householdGraph(navController: NavController)
```
Wires the self-contained household graph into a parent `NavGraphBuilder`. `@FeatureDestination`: the KSP aggregator registers it in the generated feature registry with zero app-shell edit.

### `feature/household/src/commonMain/kotlin/kpt/feature/household/ui/AddSharedExpenseScreen.kt`

```kotlin
fun AddSharedExpenseScreen(
```
Log a shared expense (F8): amount, description, who paid (member picker) and the split. Submit writes through the MutableStore; on success the screen pops. Built to the Stitch `shared-expense-add` frame.

<details><summary>Used in the template — <code>feature/household/src/commonMain/kotlin/kpt/feature/household/navigation/HouseholdNavigation.kt:68</code></summary>

```kotlin
        }
        composableWithPushTransitions<SharedExpenseAddRoute> {
            AddSharedExpenseScreen(
                onBackClick = { navController.popBackStackSafely() },
                onSaved = { navController.popBackStackSafely() },
            )
        }
```

</details>

### `feature/household/src/commonMain/kotlin/kpt/feature/household/ui/AddSharedExpenseViewModel.kt`

```kotlin
class AddSharedExpenseViewModel(
```
ViewModel for `AddSharedExpenseScreen` (INPUT/FORM, F8). Logs a shared expense via the repository's MutableStore write; when cloud sync is on the write is mirrored + reconciled downstream. `members` backs the "paid by" picker.

<details><summary>Used in the template — <code>feature/household/src/commonMain/kotlin/kpt/feature/household/di/HouseholdModule.kt:28</code></summary>

```kotlin
val HouseholdModule = module {
    viewModel { HouseholdHomeViewModel(householdRepository = get()) }
    viewModel { AddSharedExpenseViewModel(householdRepository = get()) }
    viewModel { MemberInviteViewModel(householdRepository = get()) }
    viewModel { SyncSettingsViewModel(householdRepository = get()) }
}
```

</details>

### `feature/household/src/commonMain/kotlin/kpt/feature/household/ui/HouseholdHomeScreen.kt`

```kotlin
fun HouseholdHomeScreen(
```
The shared household: a sync-status chip, members with their net balances, the shared-expense activity feed, and an Invite action; an "Add shared expense" FAB. The empty state offers Create. Built to the Stitch `household-home` frame.

<details><summary>Used in the template — <code>feature/household/src/commonMain/kotlin/kpt/feature/household/navigation/HouseholdNavigation.kt:60</code></summary>

```kotlin
    navigation<HouseholdGraphRoute>(startDestination = HouseholdHomeRoute) {
        composableWithPushTransitions<HouseholdHomeRoute> {
            HouseholdHomeScreen(
                onBackClick = { navController.popBackStackSafely() },
                onAddExpenseClick = { navController.navigate(SharedExpenseAddRoute) },
                onInviteClick = { navController.navigate(MemberInviteRoute) },
                onSyncClick = { navController.navigate(SyncSettingsRoute) },
```

</details>

### `feature/household/src/commonMain/kotlin/kpt/feature/household/ui/HouseholdHomeViewModel.kt`

```kotlin
class HouseholdHomeViewModel(
```
Read-side ViewModel for `HouseholdHomeScreen` (F8). `home` is the composed read-model the screen renders (household + members + balances + activity + sync status); a null household is the Empty (Create) state. `S = Unit`.

<details><summary>Used in the template — <code>feature/household/src/commonMain/kotlin/kpt/feature/household/di/HouseholdModule.kt:27</code></summary>

```kotlin
 */
val HouseholdModule = module {
    viewModel { HouseholdHomeViewModel(householdRepository = get()) }
    viewModel { AddSharedExpenseViewModel(householdRepository = get()) }
    viewModel { MemberInviteViewModel(householdRepository = get()) }
    viewModel { SyncSettingsViewModel(householdRepository = get()) }
}
```

</details>

### `feature/household/src/commonMain/kotlin/kpt/feature/household/ui/MemberInviteScreen.kt`

```kotlin
fun MemberInviteScreen(
```
Invite a member: a large invite code with Share (platform share sheet), a short how-to, and the member list. "Add a member" simulates a join on this single device. Built to the Stitch `member-invite` frame.

<details><summary>Used in the template — <code>feature/household/src/commonMain/kotlin/kpt/feature/household/navigation/HouseholdNavigation.kt:74</code></summary>

```kotlin
        }
        composableWithPushTransitions<MemberInviteRoute> {
            MemberInviteScreen(onBackClick = { navController.popBackStackSafely() })
        }
        composableWithPushTransitions<SyncSettingsRoute> {
            SyncSettingsScreen(onBackClick = { navController.popBackStackSafely() })
        }
```

</details>

### `feature/household/src/commonMain/kotlin/kpt/feature/household/ui/MemberInviteViewModel.kt`

```kotlin
class MemberInviteViewModel(
```
ViewModel for `MemberInviteScreen` (F8). `home` carries the invite code + the member list; `addMember` simulates a member joining (single-device demo — there is no real multi-device channel). `S = Unit`.

<details><summary>Used in the template — <code>feature/household/src/commonMain/kotlin/kpt/feature/household/di/HouseholdModule.kt:29</code></summary>

```kotlin
    viewModel { HouseholdHomeViewModel(householdRepository = get()) }
    viewModel { AddSharedExpenseViewModel(householdRepository = get()) }
    viewModel { MemberInviteViewModel(householdRepository = get()) }
    viewModel { SyncSettingsViewModel(householdRepository = get()) }
}
```

</details>

### `feature/household/src/commonMain/kotlin/kpt/feature/household/ui/SyncSettingsScreen.kt`

```kotlin
fun SyncSettingsScreen(
```
Cloud-sync settings (F8 — the one auth/network surface): the sync toggle, last-synced + pending status, a "Sync now" action, and the conflict list with keep-mine / keep-theirs. Built to the Stitch `sync-settings` frame.

<details><summary>Used in the template — <code>feature/household/src/commonMain/kotlin/kpt/feature/household/navigation/HouseholdNavigation.kt:77</code></summary>

```kotlin
        }
        composableWithPushTransitions<SyncSettingsRoute> {
            SyncSettingsScreen(onBackClick = { navController.popBackStackSafely() })
        }
    }
}
```

</details>

### `feature/household/src/commonMain/kotlin/kpt/feature/household/ui/SyncSettingsViewModel.kt`

```kotlin
class SyncSettingsViewModel(
```
ViewModel for `SyncSettingsScreen` (F8) — the one cloud-sync surface. `home` carries the sync status + the cloud-sync flag; `conflicts` is the unresolved-conflict list.

<details><summary>Used in the template — <code>feature/household/src/commonMain/kotlin/kpt/feature/household/di/HouseholdModule.kt:30</code></summary>

```kotlin
    viewModel { AddSharedExpenseViewModel(householdRepository = get()) }
    viewModel { MemberInviteViewModel(householdRepository = get()) }
    viewModel { SyncSettingsViewModel(householdRepository = get()) }
}
```

</details>

### `feature/household/src/commonMain/kotlin/kpt/feature/household/ui/TestTags.kt`

```kotlin
object TestTags
```
Append-only test-tag registry for the household feature (Money Toolkit F8). Consumed by per-screen Compose UI tests + the Maestro flow. APPEND-ONLY (RULE-KMP-COMPOSE-UITEST-001 CU-5).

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

- `const val SCAFFOLD: String = "household_home_scaffold"` — Root scaffold.
- `const val LIST: String = "household_home_list"` — The scrollable content list.
- `const val SYNC_CHIP: String = "household_home_sync_chip"` — The sync-status chip (opens sync settings).
- `const val FAB: String = "household_home_fab"` — The "Add shared expense" FAB.
- `const val INVITE: String = "household_invite"` — The "Invite member" button.
- `const val CREATE: String = "household_home_create"` — The "Create household" button (empty state).
- `const val SCAFFOLD: String = "shared_expense_scaffold"` — Root scaffold.
- `const val AMOUNT: String = "shared_expense_amount"` — The amount field.
- `const val DESCRIPTION: String = "shared_expense_description"` — The description field.
- `const val PAID_BY: String = "shared_expense_paidby"` — The paid-by dropdown.
- `const val SPLIT: String = "shared_expense_split"` — The split segmented toggle.
- `const val SAVE: String = "shared_expense_save"` — The Save button.
- `const val SCAFFOLD: String = "member_invite_scaffold"` — Root scaffold.
- `const val CODE: String = "member_invite_code"` — The invite-code hero + share control.
  _…more members; read the file._

---

_10 type(s), 21 function(s)/property(ies); 31 carry KDoc at source; 0 authored example(s); 9 live call site(s)._
<!-- api-docs:end -->
