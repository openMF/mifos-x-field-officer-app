# `feature/collectionsheet/`

> Part of [`feature/`](../feature.md)  
> **Measured:** 64 tracked files — 21× `.kt`, 20× `.xml`, 19× `.png`, 2× `.md`, 1× `.kts`

**21 Kotlin files** — 2 screen(s), 2 ViewModel(s).

Screens: `CollectTodayScreen`, `CollectionRunScreen`

ViewModels: `CollectTodayViewModel`, `CollectionRunViewModel`

**Consumes:** `core/store/access`, `core/store/center`, `core/store/collectionsheet`, `core/store/dashboard`, `core/store/office`, `core/store/session`, `core/store/staff`, `core/store/testing`

### Docs in the tree

| Path | |
|---|---|
| `feature/collectionsheet/MIGRATION.md` | feature/collectionsheet — migration ledger |
| `feature/collectionsheet/README.md` | :feature:collectionsheet |

<!-- tree-scaffold:end -->
## Significance

_Authored below this marker; regeneration never touches it._

<!-- api-docs:begin module=feature/collectionsheet sha=8e200b0d36ad74d0951d3e73a9a12ff3060ef99d -->
## API reference

_Generated from `feature/collectionsheet` at tree `8e200b0d36ad` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

This module is **fork-owned and writable** — the opposite of `core-base/**`. It is published
here as a WORKED EXAMPLE: this is the shape a generator should produce for a new feature,
with its real Screen / ViewModel / Route wiring. Call into `core/**` and `core-base/**`
rather than re-declaring what they already own.

### `feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/di/CollectionSheetModule.kt`

```kotlin
val CollectionSheetModule = module
```
Collected by `:cmp-navigation:generateFeatureKoinBindings` — the `di` package is load-bearing.

### `feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/navigation/CollectTab.kt`

```kotlin
data object CollectDestination
```
The Collect tab's graph — the tab lands here so it keeps its own back stack (D4 shell, MIFOSAC-860).

```kotlin
object CollectTab : NavigationItem
```
The Collect navigation tab (READ_COLLECTIONSHEET permission-gated in ForkTabRegistry.tabAccess).

```kotlin
fun NavGraphBuilder.collectTabGraph(outerNav: NavController)
```
The tab copy of the Collect screen, on the navbar's inner host: no back arrow, and everything it opens pushes on `outerNav` so a drill-down covers the navigation bar.

### `feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/navigation/CollectionSheetNavigation.kt`

```kotlin
data object CollectTodayRoute
```
Collect's Today list: the Collect tab's start, and pushed from Home's "Start collection".

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/navigation/CollectTab.kt:39</code></summary>

```kotlin
    override val contentDescriptionRes: StringResource get() = Res.string.feature_collectionsheet_tab
    override val graphRoute: String get() = CollectDestination.toObjectNavigationRoute()
    override val startDestinationRoute: String get() = CollectTodayRoute.toObjectNavigationRoute()
    override val testTag: String get() = "CollectTab"
}

/**
```

</details>

```kotlin
data class CollectionRunRoute(
```
One collection run. Property names are the keys `kpt.feature.collectionsheet.ui.run.CollectionRunViewModel` reads from its `SavedStateHandle`.

```kotlin
class CollectLinks(val openDrafts: () -> Unit)
```
Where Collect leads outside its own feature.

```kotlin
fun NavGraphBuilder.collectDestinations(navController: NavController, links: CollectLinks)
```
Collect's pushed destinations: Today (from Home) and the run. Registered by the fork's feature registry.

```kotlin
fun CollectionRunRoute.toArgs() = RunArgs(
```
The run a route opens.

```kotlin
fun RunArgs.toRoute() = CollectionRunRoute(
```
The route that opens `args`.

```kotlin
fun NavController.navigateToIndividualCollectionSheet() = navigate(CollectTodayRoute)
```
Open Collect's Today list.

```kotlin
fun meetingRun(scope: CollectScope, stop: MeetingStop) = RunArgs(
```
The run for a centre meeting on the scope's day.

```kotlin
fun individualRun(scope: CollectScope, focusClientId: Int?) = RunArgs(
```
The individual clients' run for the scope, at `focusClientId` when one was tapped.

### `feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/run/CollectionRunModels.kt`

```kotlin
data class RunRequest(
```
Which run: the route's arguments.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/navigation/CollectionSheetNavigation.kt:80</code></summary>

```kotlin
/** The run a route opens. */
fun CollectionRunRoute.toArgs() = RunArgs(
    request = RunRequest(RunKind.valueOf(kind), id, calendarId, officeId, staffId, date, place),
    focusClientId = focusClientId,
)

/** The route that opens [args]. */
```

</details>

```kotlin
data class PaymentType(val id: Int, val name: String)
```
A payment type the sheet offers.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/CollectPreviews.kt:130</code></summary>

```kotlin
    request = RunRequest(RunKind.CENTRE, 1, 11, 1, null, DAY, "Rampur Centre"),
    sheet = ScreenState.Content(
        RunSheet(people, listOf(PaymentType(1, "Cash"), PaymentType(2, "Cheque")), meeting = true),
    ),
    canSave = true,
    canAttend = true,
    lateByLoan = mapOf(6 to 45),
```

</details>

```kotlin
data class RunSheet(
```
The run's sheet.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/CollectPreviews.kt:130</code></summary>

```kotlin
    request = RunRequest(RunKind.CENTRE, 1, 11, 1, null, DAY, "Rampur Centre"),
    sheet = ScreenState.Content(
        RunSheet(people, listOf(PaymentType(1, "Cash"), PaymentType(2, "Cheque")), meeting = true),
    ),
    canSave = true,
    canAttend = true,
    lateByLoan = mapOf(6 to 45),
```

</details>

```kotlin
sealed interface Mark
```
What the officer recorded for one person.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/CollectPreviews.kt:138</code></summary>

```kotlin

private val partlyDone = runState.copy(
    marks = mapOf(5 to Mark.Paid, 6 to Mark.NotPaid, 7 to Mark.Part(mapOf(7 to 3000.0), null, null)),
    attendance = mapOf(5 to true, 6 to false, 7 to true),
)

@Composable
```

</details>

```kotlin
data class PartEditor(
```
The part-payment sheet while it is open.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/CollectPreviews.kt:158</code></summary>

```kotlin
@Composable
internal fun CollectPartPaymentPreview() =
    Run(partlyDone.copy(part = PartEditor(7, mapOf(7 to "3000"))))

@Preview
@Composable
internal fun CollectPartPaymentErrorPreview() =
```

</details>

```kotlin
data class PaymentDetails(
```
What a non-cash payment carries besides its amount (FR-COL-03: shown only for a type other than cash).

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/run/CollectionReview.kt:527</code></summary>

```kotlin

@Composable
private fun PaymentDetailFields(details: PaymentDetails, onAction: (CollectionRunAction) -> Unit) {
    val edit = { change: (PaymentDetails) -> PaymentDetails ->
        onAction(CollectionRunAction.EditPart { it.copy(details = change(it.details)) })
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
```

</details>

```kotlin
enum class RunStage
```
Where the run is.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/CollectPreviews.kt:171</code></summary>

```kotlin
@Preview
@Composable
internal fun CollectReviewPreview() = Run(partlyDone.copy(stage = RunStage.REVIEW))

@Preview
@Composable
internal fun CollectReviewRejectedPreview() =
```

</details>

```kotlin
sealed interface RunOutcome
```
How a save ended.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/CollectPreviews.kt:181</code></summary>

```kotlin
@Composable
internal fun CollectSavedOnPhonePreview() =
    Run(partlyDone.copy(stage = RunStage.DONE, outcome = RunOutcome.SavedOnPhone))

@Preview
@Composable
internal fun CollectSentPreview() =
```

</details>

```kotlin
enum class RunFilter
```
The run's filter chips.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/run/CollectionRunScreen.kt:269</code></summary>

```kotlin
        is ScreenState.Content -> {
            FilterPills(
                entries = RunFilter.entries,
                selected = state.filter,
                label = { stringResource(it.label) },
                tag = { CollectTags.FILTER_PREFIX + it.name },
                onSelect = { onAction(CollectionRunAction.Filter(it)) },
```

</details>

```kotlin
data class CollectionRunState(
```
State of a collection run.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/CollectPreviews.kt:127</code></summary>

```kotlin
)

private val runState = CollectionRunState(
    request = RunRequest(RunKind.CENTRE, 1, 11, 1, null, DAY, "Rampur Centre"),
    sheet = ScreenState.Content(
        RunSheet(people, listOf(PaymentType(1, "Cash"), PaymentType(2, "Cheque")), meeting = true),
    ),
```

</details>

```kotlin
sealed interface CollectionRunAction
```
What a run can be told.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/run/CollectionReview.kt:123</code></summary>

```kotlin
 */
@Composable
internal fun ColumnScope.CollectionReview(state: CollectionRunState, onAction: (CollectionRunAction) -> Unit) {
    RunTitle(
        state,
        onBack = { onAction(CollectionRunAction.BackToRun) },
        title = stringResource(Res.string.feature_collect_review_title),
```

</details>

### `feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/run/CollectionRunViewModel.kt`

```kotlin
class CollectionRunViewModel(
```
One collection run (FR-COL-02..07): a centre meeting or the individual clients due on a day.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/di/CollectionSheetModule.kt:37</code></summary>

```kotlin
    }
    viewModel { params ->
        CollectionRunViewModel(
            args = params.get(),
            sheets = get(),
            commands = get(),
            outbox = get(qualifier = named(COLLECTION_RUN_OUTBOX_QUALIFIER)),
```

</details>

```kotlin
data class RunArgs(val request: RunRequest, val focusClientId: Int? = null)
```
What opens a run: the request and the person to scroll to.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/navigation/CollectionSheetNavigation.kt:79</code></summary>

```kotlin

/** The run a route opens. */
fun CollectionRunRoute.toArgs() = RunArgs(
    request = RunRequest(RunKind.valueOf(kind), id, calendarId, officeId, staffId, date, place),
    focusClientId = focusClientId,
)
```

</details>

### `feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/today/CollectModels.kt`

```kotlin
data class Amount(val value: Double, val code: String)
```
An amount in one currency — Collect never adds amounts across currencies (FR-COL-01).

<details><summary>Used in the template — <code>feature/charge/src/commonMain/kotlin/kpt/feature/charge/form/ChargeFormViewModel.kt:87</code></summary>

```kotlin
                    selectedCharge = action.charge,
                    // The chosen charge's DEFAULT amount, which the officer may then edit.
                    amount = formatAmount(action.charge.amount),
                    chargeError = false,
                    amountError = false,
                )
            }
```

</details>

```kotlin
data class LoanDue(val loanId: Int, val product: String, val accountNo: String, val due: Double, val code: String)
```
One loan as the sheet lists it.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/CollectPreviews.kt:47</code></summary>

```kotlin
        "Lakshmi Devi",
        listOf(
            LoanDue(3, "Business loan", "000004518", 3000.0, "INR"),
            LoanDue(4, "Emergency loan", "000004519", 1500.0, "INR"),
        ),
    ),
    PersonDue(6, "Meena Kumari", listOf(LoanDue(6, "Business loan", "000004520", 25000.0, "INR")), daysLate = 45),
```

</details>

```kotlin
data class PersonDue(
```
A person on a sheet — rows are people, not loans (FR-COL-02).

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/CollectPreviews.kt:43</code></summary>

```kotlin

private val people = listOf(
    PersonDue(
        5,
        "Lakshmi Devi",
        listOf(
            LoanDue(3, "Business loan", "000004518", 3000.0, "INR"),
```

</details>

```kotlin
enum class Visit
```
How a person's visit went today — the Today list's status pill.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/CollectPreviews.kt:65</code></summary>

```kotlin
    people = people.map { p ->
        when (p.clientId) {
            5 -> p.copy(collected = listOf(Amount(4500.0, "INR")), visit = Visit.COLLECTED)
            7 -> p.copy(collected = listOf(Amount(3000.0, "INR")), visit = Visit.PARTLY)
            else -> p
        }
    },
```

</details>

```kotlin
data class MeetingStop(
```
A centre meeting today.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/navigation/CollectionSheetNavigation.kt:100</code></summary>

```kotlin

/** The run for a centre meeting on the scope's day. */
fun meetingRun(scope: CollectScope, stop: MeetingStop) = RunArgs(
    RunRequest(RunKind.CENTRE, stop.centreId, stop.calendarId, scope.officeId, null, scope.date, stop.name),
)

/** The individual clients' run for the scope, at [focusClientId] when one was tapped. */
```

</details>

```kotlin
data class TodayView(
```
The Today list.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/CollectPreviews.kt:57</code></summary>

```kotlin

/** The Today frame's day: Lakshmi collected, Asha part-paid, Meena late, Radha not yet; Sitapur's meeting under way. */
private val today = TodayView(
    date = DAY,
    meetings = listOf(
        MeetingStop(1, "Rampur Centre", 11, "10:00", 12, listOf(Amount(24000.0, "INR"))),
        MeetingStop(2, "Sitapur Mahila Group", 12, "14:30", 9, listOf(Amount(18450.0, "INR")), visited = 5),
```

</details>

```kotlin
enum class TodayFilter
```
The Today list's filter chips.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/today/CollectTodayScreen.kt:273</code></summary>

```kotlin
        item {
            FilterPills(
                entries = TodayFilter.entries,
                selected = state.filter,
                label = { stringResource(it.label) },
                tag = { CollectTags.FILTER_PREFIX + it.name },
                onSelect = { onAction(CollectTodayAction.Filter(it)) },
```

</details>

```kotlin
data class CollectTodayState(
```
State of the Today list.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/CollectPreviews.kt:73</code></summary>

```kotlin
)

private val todayState = CollectTodayState(
    scope = CollectScope(1, null, DAY),
    officeWide = true,
    today = ScreenState.Content(today),
)
```

</details>

```kotlin
data class Pick(val id: Int, val name: String)
```
An office or officer to pick from.

<details><summary>Used in the template — <code>feature/checkerinbox/src/commonMain/kotlin/kpt/feature/checkerinbox/ui/CheckerInboxScreen.kt:528</code></summary>

```kotlin
/** "All" first, then the server's names. Picking "All" clears the criterion. */
@Composable
private fun NameDropdown(label: String, all: String, value: String?, names: List<String>, onPick: (String?) -> Unit) {
    val choices = listOf(all) + names
    AppTextFieldDropdown(
        value = value ?: all,
        onOptionSelected = { index, _ -> onPick(if (index == 0) null else names[index - 1]) },
```

</details>

```kotlin
data class ScopeEditor(
```
The office / officer / date sheet — only for users who see the whole office (FR-COL-01).

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/CollectPreviews.kt:117</code></summary>

```kotlin
    todayState.copy(
        officeWide = true,
        scopeEditor = ScopeEditor(
            offices = listOf(Pick(1, "Head Office"), Pick(2, "Rampur")),
            officers = listOf(Pick(10, "Asha Devi")),
            officeId = 1,
            staffId = null,
```

</details>

```kotlin
sealed interface CollectTodayEvent
```
What the Today list asks the screen to do.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/today/CollectTodayViewModel.kt:72</code></summary>

```kotlin
    private val staff: StaffRepository,
    private val commands: CollectionSheetCommandRepository,
) : BaseViewModel<CollectTodayState, CollectTodayEvent, CollectTodayAction>(CollectTodayState()) {

    private val streams = mutableListOf<ScreenDataStream<*>>()

    private fun <S : ScreenDataStream<*>> S.tracked(): S = also { streams += it }
```

</details>

```kotlin
sealed interface CollectTodayAction
```
What the Today list can be told.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/today/CollectTodayScreen.kt:139</code></summary>

```kotlin
internal fun CollectTodayContent(
    state: CollectTodayState,
    onAction: (CollectTodayAction) -> Unit,
    onStartMeeting: (MeetingStop) -> Unit,
    onCollectIndividuals: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
```

</details>

### `feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/today/CollectTodayViewModel.kt`

```kotlin
class CollectTodayViewModel(
```
Collect's Today list (FR-COL-01): today's centre meetings and the people due on the individual sheet, with the amount due per currency and which runs are kept on this phone.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/di/CollectionSheetModule.kt:24</code></summary>

```kotlin
    // `get()` would hand these view models another form's outbox (see `OutboxQualifiers`).
    viewModel {
        CollectTodayViewModel(
            sessionRepository = get(),
            dashboardRepository = get(),
            sheets = get(),
            centers = get(),
```

</details>

```kotlin
data class CollectScope(val officeId: Int, val staffId: Int?, val date: String)
```
Whose sheet and which day.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/navigation/CollectionSheetNavigation.kt:100</code></summary>

```kotlin

/** The run for a centre meeting on the scope's day. */
fun meetingRun(scope: CollectScope, stop: MeetingStop) = RunArgs(
    RunRequest(RunKind.CENTRE, stop.centreId, stop.calendarId, scope.officeId, null, scope.date, stop.name),
)

/** The individual clients' run for the scope, at [focusClientId] when one was tapped. */
```

</details>

---

_32 type(s), 8 function(s)/property(ies); 40 carry KDoc at source; 0 authored example(s); 28 live call site(s)._
<!-- api-docs:end -->
