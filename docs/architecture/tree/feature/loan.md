# `feature/loan/`

> Part of [`feature/`](../feature.md)  
> **Measured:** 102 tracked files — 74× `.kt`, 24× `.png`, 2× `.md`, 1× `.kts`, 1× `.xml`

**74 Kotlin files** — 13 screen(s), 13 ViewModel(s).

Screens: `GroupLoanApplicationScreen`, `LoanApplicationScreen`, `LoanApprovalScreen`, `LoanDisbursementScreen`, `LoanProfileScreen`, `LoanRepaymentScreen`, `LoanRescheduleFormScreen`, `LoanReschedulesScreen`, `LoanScheduleScreen`, `LoanSummaryScreen`, `LoanTransactionsScreen`, `LoanTransferScreen`, `NewLoanApplicationScreen`

ViewModels: `GroupLoanApplicationViewModel`, `LoanApplicationViewModel`, `LoanApprovalViewModel`, `LoanDisbursementViewModel`, `LoanProfileViewModel`, `LoanRepaymentViewModel`, `LoanRescheduleFormViewModel`, `LoanReschedulesViewModel`, `LoanScheduleViewModel`, `LoanSummaryViewModel`, `LoanTransactionsViewModel`, `LoanTransferViewModel`, `NewLoanApplicationViewModel`

**Consumes:** `core/store/dashboard`, `core/store/datatable`, `core/store/loan`, `core/store/recent`, `core/store/sync`, `core/store/testing`

### Docs in the tree

| Path | |
|---|---|
| `feature/loan/MIGRATION.md` | feature/loan — migration ledger |
| `feature/loan/README.md` | :feature:loan |

<!-- tree-scaffold:end -->
## Significance

_Authored below this marker; regeneration never touches it._

### Entity datatable checks in the new loan application

The individual loan wizard (`newloan/`) asks for the datatables the chosen product's entity checks
require. Fineract returns them in the loan template's `datatables` array, so no extra call is made and
the forms are cached with the template.

* `LoanTemplate.requiredDatatables()` (`core/data`) turns each table into a `DatatableForm`, leaving out
  the primary key, `loan_id` and the audit timestamps.
* The steps are Details, Terms, Schedule, one `DatatableStep` per form with fields, then Preview.
  A form with no fields gets no step.
* Next validates the current datatable step with `DatatableForm.validate`; submit validates every
  form and lands on the first step with a refused field.
* The payload carries one `DatatableEntry` per checked table, including tables with no fields, inside
  the loan create request. Fineract rejects a loan with a missing checked entry, so the values cannot
  be posted after creation.
* The inputs are drawn by `DatatableFormFields` in `core/ui`. Datatable input is part of the draft.

<!-- api-docs:begin module=feature/loan sha=cdd75d2faae83db5584b3c74be52010dabec86c8 -->
## API reference

_Generated from `feature/loan` at tree `cdd75d2faae8` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

This module is **fork-owned and writable** — the opposite of `core-base/**`. It is published
here as a WORKED EXAMPLE: this is the shape a generator should produce for a new feature,
with its real Screen / ViewModel / Route wiring. Call into `core/**` and `core-base/**`
rather than re-declaring what they already own.

### `feature/loan/src/commonMain/kotlin/kpt/feature/loan/di/LoanModule.kt`

```kotlin
val LoanModule = module
```
Collected into `GeneratedFeatureKoinBindings` by `:cmp-navigation:generateFeatureKoinBindings`, which scans each feature module's `di` package — no registry edit (spec §4).

### `feature/loan/src/commonMain/kotlin/kpt/feature/loan/navigation/LoanNavigation.kt`

```kotlin
data class LoanProfileRoute(val loanId: Int)
```
A loan account's profile. `loanId` is required — the original's route defaulted it, so a missing argument produced a screen that asked Fineract for loan `-1`.

```kotlin
data class LoanScheduleRoute(val loanId: Int)
```
The repayment schedule and the transaction history. Both carry only `loanId`: they are projections of the SAME `loans/{id}?associations=all` read the profile already cached, so there is nothing else to pass.

```kotlin
data class LoanTransactionsRoute(val loanId: Int)
```
A loan's transactions.

```kotlin
data class LoanApprovalRoute(val loanId: Int)
```
Approve a pending loan. `loanId` only. The original route carried the whole `LoanWithAssociations` JSON-encoded through the back stack — see `kpt.feature.loan.approval.LoanApprovalViewModel`'s header for the three things that broke.

```kotlin
data class LoanRepaymentRoute(val loanId: Int)
```
Record a repayment.

```kotlin
data class LoanSummaryRoute(val loanId: Int)
```
A loan account's fuller SUMMARY — the detail screen search and group detail launched before the profile became the single entry point.

```kotlin
data class LoanDisbursementRoute(val loanId: Int)
```
Disburse an approved loan. Reached only from the SUMMARY — `waitingForDisbursal` is one of the two states the loan profile collapses into "Unknown", so the profile never offers this action.

```kotlin
data class LoanTransferRoute(val loanId: Int)
```
Transfer funds out of a loan. `loanId` only, where the original's route carried FIVE fields — client id, office id, account number, currency and account id — each snapshotted by the caller from the loan it had just rendered.

```kotlin
data class LoanReschedulesRoute(val loanId: Int)
```
Every reschedule proposed on a loan, with approve and reject.

```kotlin
fun NavController.navigateToLoanReschedules(loanId: Int) = navigate(LoanReschedulesRoute(loanId))
```
Opens loan `loanId`'s reschedules — where they are proposed, approved and rejected.

```kotlin
data class LoanRescheduleFormRoute(val loanId: Int)
```
Propose a reschedule. Reached from the reschedules list's "+".

```kotlin
data class NewLoanApplicationRoute(val clientId: Int)
```
Apply for a new INDIVIDUAL loan. Reached from the client's loan-accounts list "add account" affordance, whose whole chain was already ported and `null`-gated — the original's `clientLoanAccountsDestination(createAccount = …)` edge.

```kotlin
fun NavController.navigateToNewLoanApplication(clientId: Int, navOptions: NavOptions? = null) =
```
Opens the new-loan application for client `clientId`.

```kotlin
data class LoanApplicationRoute(
```
The loan-application LIFECYCLE wizard (supersedes `NewLoanApplicationRoute`; both coexist until newloan is removed). Create a NEW application for a client, or — with a `loanId` — modify a Submitted-&-pending one.

```kotlin
fun NavController.navigateToLoanApplication(
```
Opens the loan-application wizard. For CREATE pass `clientId`; for MODIFY/DELETE of a pending application pass `loanId` (the ViewModel reads the client from the loan itself) and, for delete, `startDelete`.

```kotlin
data class GroupLoanApplicationRoute(val groupId: Int)
```
Apply for a GROUP loan. Reached from group detail's overflow menu — the original's `addGroupLoanAccount`. Keyed on `groupId`, not `loanId`: this is the one route in this file that CREATES a loan rather than opening one.

```kotlin
fun NavController.navigateToGroupLoanApplication(groupId: Int, navOptions: NavOptions? = null) =
```
Opens the group-loan application for group `groupId`.

```kotlin
fun NavController.navigateToLoanProfile(loanId: Int, navOptions: NavOptions? = null) =
```
Opens loan `loanId`'s profile.

```kotlin
fun NavController.navigateToLoanSummary(loanId: Int, navOptions: NavOptions? = null) =
```
Opens loan `loanId`'s fuller summary — the profile's "Details" drill-down.

```kotlin
fun NavController.navigateToLoanRepayment(loanId: Int, navOptions: NavOptions? = null) =
```
Record a repayment, reached directly rather than through a loan detail screen.

```kotlin
data class LoanLinks(
```
Where the loan screens lead outside this feature — the generic per-entity modules. A feature never depends on another, so these are callbacks; `ForkFeatureRegistry` fills each with the owning feature's `navigateTo…` of the same shape.

```kotlin
fun NavGraphBuilder.loanDestinations(navController: NavController, links: LoanLinks)
```
Registered ONCE, by `ForkFeatureRegistry` with `LoanLinks` — the client's loan list and group detail both open it. Not `@FeatureDestination`, because it opens charges, documents, datatables and notes.

### `feature/loan/src/commonMain/kotlin/kpt/feature/loan/profile/components/LoanProfileActionItem.kt`

```kotlin
sealed class LoanProfileActionItem(
```
Ported verbatim from `6b66e8a43:feature/loan/loanAccountProfile/components/LoanAccountProfileActionItem.kt` — all thirteen items, same titles, subtitles and icons.

<details><summary>Used in the template — <code>feature/loan/src/commonMain/kotlin/kpt/feature/loan/navigation/LoanNavigation.kt:345</code></summary>

```kotlin
}

private fun NavController.navigateToProfileDetail(item: LoanProfileActionItem, loanId: Int, links: LoanLinks) {
    when (item) {
        // The "Details" drill-down into the fuller loan summary.
        LoanProfileActionItem.Details ->
            navigateToLoanSummary(loanId)
```

</details>

---

_15 type(s), 9 function(s)/property(ies); 24 carry KDoc at source; 0 authored example(s); 1 live call site(s)._
<!-- api-docs:end -->
