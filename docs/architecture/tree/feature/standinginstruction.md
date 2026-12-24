# `feature/standinginstruction/`

> Part of [`feature/`](../feature.md)  
> **Measured:** 18 tracked files — 9× `.kt`, 5× `.png`, 2× `.md`, 1× `.kts`, 1× `.xml`

**9 Kotlin files** — 1 screen(s), 1 ViewModel(s).

Screens: `StandingInstructionListScreen`

ViewModels: `StandingInstructionListViewModel`

**Consumes:** `core/store/standinginstruction`, `core/store/testing`

### Docs in the tree

| Path | |
|---|---|
| `feature/standinginstruction/MIGRATION.md` | feature/standinginstruction — migration ledger |
| `feature/standinginstruction/README.md` | feature/standinginstruction |

<!-- tree-scaffold:end -->
## Significance

The Savings summary supplies the client, source account and currency precision. The list
uses the same account filters for reads and post-write refreshes so an edit cannot replace
another account’s cached instructions. Editing and deletion require a connection.

<!-- api-docs:begin module=feature/standinginstruction sha=e53289eb8d5e1852a386c3db3b8b11c4ab4cdcab -->
## API reference

_Generated from `feature/standinginstruction` at tree `e53289eb8d5e` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

This module is **fork-owned and writable** — the opposite of `core-base/**`. It is published
here as a WORKED EXAMPLE: this is the shape a generator should produce for a new feature,
with its real Screen / ViewModel / Route wiring. Call into `core/**` and `core-base/**`
rather than re-declaring what they already own.

### `feature/standinginstruction/src/commonMain/kotlin/kpt/feature/standinginstruction/di/StandingInstructionModule.kt`

```kotlin
val StandingInstructionModule = module
```
Registers the standing instruction list ViewModel.

### `feature/standinginstruction/src/commonMain/kotlin/kpt/feature/standinginstruction/navigation/StandingInstructionListRoute.kt`

```kotlin
data class StandingInstructionListRoute(
```
Standing instructions scoped to the selected account when both account filters are supplied.

<details><summary>Used in the template — <code>feature/standinginstruction/src/commonMain/kotlin/kpt/feature/standinginstruction/list/StandingInstructionListViewModel.kt:51</code></summary>

```kotlin
    >(StandingInstructionListState()) {

    private val route = StandingInstructionListRoute(
        clientId = requireNotNull(savedStateHandle.get<Long>("clientId")),
        accountId = savedStateHandle.get<Long>("accountId"),
        accountType = savedStateHandle.get<Int>("accountType"),
        currencyCode = savedStateHandle.get<String>("currencyCode"),
```

</details>

```kotlin
fun NavController.navigateToStandingInstructions(
```
Supply both `accountId` and `accountType` for an account, or omit both for the client list.

```kotlin
fun NavGraphBuilder.standingInstructionDestinations(navController: NavController)
```
Registers the list in the authenticated navigation graph.

### `feature/standinginstruction/src/commonMain/kotlin/kpt/feature/standinginstruction/ui/TestTags.kt`

```kotlin
object TestTags
```
Append-only tags for Standing Instructions Compose UI tests and Maestro flows.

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

- `const val SCREEN: String = "standing_instruction_list_screen"` — Screen root.
- `const val REFRESH: String = "standing_instruction_list_refresh"` — Toolbar refresh button.
- `const val CONTENT: String = "standing_instruction_list_content"` — Refreshable screen content.
- `const val EMPTY: String = "standing_instruction_list_empty"` — Empty state for a client or account with no instructions.
- `const val LIST: String = "standing_instruction_list"` — Scrollable table of instructions.
- `const val HEADER: String = "standing_instruction_list_header"` — Sticky column headings.
- `const val DELETE_DIALOG: String = "standing_instruction_list_delete_dialog"` — Confirmation for deleting the selected instruction.
- `const val WRITE_ERROR: String = "standing_instruction_list_write_error"` — Error after an edit or deletion.
- `fun row(id: Long): String = "standing_instruction_list_row_$id"` — One row keyed by the standing instruction ID.

---

_2 type(s), 12 function(s)/property(ies); 14 carry KDoc at source; 0 authored example(s); 2 live call site(s)._
<!-- api-docs:end -->
