# `core/ui`

> **Layer:** core — fork-owned; a codegen target
> **Corpus surface:** `CORE_UI.md`
> **Measured:** 116 Kotlin files, 3 test files

**Defines annotations:** `@DevicePreview`, `@FeatureTab`

## Principal types

`Actions`, `AppStatusDialogTestTags`, `BackgroundEvent`, `BaseViewModel`, `DatatableTestTags`, `DevicePreview`, `DirectorySections`, `DirectoryTestTags`, `DocumentKind`, `FabButton`, `FabButtonState`, `FabType`, `FeatureTab`, `FloatingActionButtonContent`  …and 25 more

<!-- scaffold:end -->

## Notes

_Authored prose below this marker is preserved by the scaffolder._

<!-- api-docs:begin module=core/ui sha=f02d60bf74a81bb8c73d1a92fe0b37664ed17870 -->
## API reference

_Generated from `core/ui` at tree `f02d60bf74a8` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

### `core/ui/src/commonMain/kotlin/kpt/core/ui/Transition.kt`

```kotlin
typealias EnterTransitionProvider =
```
Function type for providing nullable enter transitions in navigation. Used with `AnimatedContentTransitionScope` to define how a destination enters the screen.

<details><summary>Used in the template — <code>core-base/ui/src/commonMain/kotlin/kpt/core/base/ui/util/Transition.kt:30</code></summary>

```kotlin
 * Used with [AnimatedContentTransitionScope] to define how a destination enters the screen.
 */
typealias EnterTransitionProvider =
    (@JvmSuppressWildcards AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition?)

/**
 * Function type for providing nullable exit transitions in navigation.
```

</details>

```kotlin
typealias ExitTransitionProvider =
```
Function type for providing nullable exit transitions in navigation. Used with `AnimatedContentTransitionScope` to define how a destination exits the screen.

<details><summary>Used in the template — <code>core-base/ui/src/commonMain/kotlin/kpt/core/base/ui/util/Transition.kt:37</code></summary>

```kotlin
 * Used with [AnimatedContentTransitionScope] to define how a destination exits the screen.
 */
typealias ExitTransitionProvider =
    (@JvmSuppressWildcards AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition?)

/**
 * Function type for providing non-null enter transitions in navigation.
```

</details>

```kotlin
typealias NonNullEnterTransitionProvider =
```
Function type for providing non-null enter transitions in navigation. Used with `AnimatedContentTransitionScope` to define how a destination enters the screen.

<details><summary>Used in the template — <code>core-base/ui/src/commonMain/kotlin/kpt/core/base/ui/util/Transition.kt:44</code></summary>

```kotlin
 * Used with [AnimatedContentTransitionScope] to define how a destination enters the screen.
 */
typealias NonNullEnterTransitionProvider =
    (@JvmSuppressWildcards AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition)

/**
 * Function type for providing non-null exit transitions in navigation.
```

</details>

```kotlin
typealias NonNullExitTransitionProvider =
```
Function type for providing non-null exit transitions in navigation. Used with `AnimatedContentTransitionScope` to define how a destination exits the screen.

<details><summary>Used in the template — <code>core-base/ui/src/commonMain/kotlin/kpt/core/base/ui/util/Transition.kt:51</code></summary>

```kotlin
 * Used with [AnimatedContentTransitionScope] to define how a destination exits the screen.
 */
typealias NonNullExitTransitionProvider =
    (@JvmSuppressWildcards AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition)

/**
 * The default transition time (in milliseconds) for all fade transitions in the
```

</details>

```kotlin
val DEFAULT_STAY_TRANSITION_TIME_MS: Int =
```
The default transition time (in milliseconds) for all "stay"/no-op transitions in the `TransitionProviders`. This should be at least as large as any other transition that might also be happening during a navigation.

<details><summary>Used in the template — <code>core-base/ui/src/commonMain/kotlin/kpt/core/base/ui/util/Transition.kt:79</code></summary>

```kotlin
 * navigation.
 */
val DEFAULT_STAY_TRANSITION_TIME_MS: Int =
    maxOf(
        DEFAULT_FADE_TRANSITION_TIME_MS,
        DEFAULT_SLIDE_TRANSITION_TIME_MS,
        DEFAULT_PUSH_TRANSITION_TIME_MS,
```

</details>

```kotlin
val AnimatedContentTransitionScope<NavBackStackEntry>.isSameGraphNavigation: Boolean
```
Checks if the parent of the destination before and after the navigation is the same. This is useful to ignore certain enter/exit transitions when navigating between distinct, nested flows.

```kotlin
object TransitionProviders
```
Contains standard "transition providers" that may be used to specify the `EnterTransition` and `ExitTransition` used when building a typical composable destination.

<details><summary>Used in the template — <code>core-base/ui/src/commonMain/kotlin/kpt/core/base/ui/util/Transition.kt:99</code></summary>

```kotlin
 * components higher up in the graph.
 */
object TransitionProviders {
    /**
     * The standard set of "enter" transition providers.
     */
    object Enter {
```

</details>

- `val fadeIn: EnterTransitionProvider =` — Fades the new screen in. Note that this represents a `null` transition when navigating between different nested navigation graphs.
- `val pushLeft: EnterTransitionProvider =` — Slides the new screen in from the left of the screen.
- `val pushRight: EnterTransitionProvider =` — Slides the new screen in from the right of the screen.
- `val slideUp: EnterTransitionProvider =` — Slides the new screen in from the bottom of the screen. Note that this represents a `null` transition when navigating between different nested navigation graphs.
- `val stay: EnterTransitionProvider =` — A "no-op" transition: this changes nothing about the screen but "lasts" as long as other standard transitions in order to leave the screen in place such that it does not immediately appear while the other screen transitions away.
- `val fadeOut: ExitTransitionProvider =` — Fades the current screen out. Note that this represents a `null` transition when navigating between different nested navigation graphs.
- `val pushLeft: ExitTransitionProvider =` — Slides the current screen out to the left of the screen.
- `val pushRight: ExitTransitionProvider =` — Slides the current screen out to the right of the screen.
- `val slideDown: ExitTransitionProvider =` — Slides the current screen down to the bottom of the screen. Note that this represents a `null` transition when navigating between different nested navigation graphs.
- `val stay: ExitTransitionProvider =` — A "no-op" transition: this changes nothing about the screen but "lasts" as long as other standard transitions in order to leave the screen in place such that it does not immediately disappear while the other screen transitions into place.

```kotlin
object RootTransitionProviders
```
Contains standard "transition providers" that may be used to specify the `EnterTransition` and `ExitTransition` used when building a root `NavHost`, which requires a non-null value.

<details><summary>Used in the template — <code>core-base/ui/src/commonMain/kotlin/kpt/core/base/ui/nav/NavGraphBuilderExtensions.kt:53</code></summary>

```kotlin
        typeMap = typeMap,
        deepLinks = deepLinks,
        enterTransition = RootTransitionProviders.Kpt.Enter.slideUp(motion),
        exitTransition = RootTransitionProviders.Kpt.Exit.stay(motion),
        popEnterTransition = RootTransitionProviders.Kpt.Enter.stay(motion),
        popExitTransition = RootTransitionProviders.Kpt.Exit.slideDown(motion),
        sizeTransform = null,
```

</details>

- `val fadeIn: NonNullEnterTransitionProvider =` — Fades the new screen in.
- `val none: NonNullEnterTransitionProvider =` — There is no transition for the entering screen.
- `val pushLeft: NonNullEnterTransitionProvider =` — Slides the new screen in from the left of the screen.
- `val totalTransitionDurationMs = DEFAULT_PUSH_TRANSITION_TIME_MS`
- `val pushRight: NonNullEnterTransitionProvider =` — Slides the new screen in from the right of the screen.
- `val totalTransitionDurationMs = DEFAULT_PUSH_TRANSITION_TIME_MS`
- `val slideUp: NonNullEnterTransitionProvider =` — Slides the new screen in from the bottom of the screen.
- `val stay: NonNullEnterTransitionProvider =` — A "no-op" transition: this changes nothing about the screen but "lasts" as long as other standard transitions in order to leave the screen in place such that it does not immediately appear while the other screen transitions away.
- `val fadeOut: NonNullExitTransitionProvider =` — Fades the current screen out.
- `val none: NonNullExitTransitionProvider =` — There is no transition for the exiting screen. Unlike the `stay` transition, this will immediately remove the outgoing screen even if there is an ongoing enter transition happening for the new screen.
- `val pushLeft: NonNullExitTransitionProvider =` — Slides the current screen out to the left of the screen.
- `val totalTransitionDurationMs = DEFAULT_PUSH_TRANSITION_TIME_MS`
- `val delayMs = totalTransitionDurationMs / 7`
- `val slideWithoutDelayMs = totalTransitionDurationMs - delayMs`
  _…more members; read the file._

### `core/ui/src/commonMain/kotlin/kpt/core/ui/access/LocalAccess.kt`

```kotlin
val LocalAccess = compositionLocalOf { Access.NONE }
```
What the signed-in user may do, for composables. The app shell provides it once at the root from `AccessControl.access`, so it changes with sign-in and sign-out and every reader recomposes.

<details><summary>Used in the template — <code>feature/appflow/src/commonMain/kotlin/kpt/feature/appflow/ui/AllFeaturesScreen.kt:108</code></summary>

```kotlin
@Composable
internal fun AllFeaturesScreen(links: AppFlowLinks, onBack: () -> Unit) {
    val access = LocalAccess.current
    val features = remember(access) { AppFlowMap.visibleTo(access) }
    val opens = links.opens.mapNotNull { (feature, link) -> link.ifAllowed()?.let { feature to it } }.toMap()
    AllFeaturesContent(features = features, opens = opens, onBack = onBack)
}
```

</details>

```kotlin
fun <T> GatedLink<T>.ifAllowed(): T? = open.takeIf { LocalAccess.current.isAllowed(entry) }
```
`GatedLink.open` when the user may use the link, otherwise null — so the caller hides its button.

```kotlin
fun isAllowed(feature: AppFeature, action: UserAction, asChecker: Boolean = false): Boolean =
```
True when the user may do `action` on `feature`.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/bottombar/KptBottomBar.kt`

```kotlin
fun KptBottomBar(
```
App-level bottom navigation bar, driven by the generated tab registry. Tabs register by `@FeatureTab` annotation — never by editing a list here, which would make adding a feature a two-place change and silently drop it if one were missed.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/bottombar/KptNavigationBarItem.kt`

```kotlin
fun RowScope.KptNavigationBarItem(
```
One item in `KptBottomBar`: icon, label and selected state.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/bottombar/KptBottomBar.kt:44</code></summary>

```kotlin
    ) {
        navigationItems.forEach { navigationItem ->
            KptNavigationBarItem(
                contentDescriptionRes = navigationItem.contentDescriptionRes,
                selectedIcon = navigationItem.selectedIcon,
                unselectedIcon = navigationItem.icon,
                isSelected = selectedItem == navigationItem,
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/bottombar/KptNavigationRail.kt`

```kotlin
fun KptNavigationRail(
```
The side rail used instead of a bottom bar on wide windows — same tab source, different surface.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/bottombar/KptNavigationRailItem.kt`

```kotlin
fun ColumnScope.KptNavigationRailItem(
```
One item in `KptNavigationRail`.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/bottombar/KptNavigationRail.kt:69</code></summary>

```kotlin
        ) {
            navigationItems.forEach { navigationItem ->
                KptNavigationRailItem(
                    contentDescriptionRes = navigationItem.contentDescriptionRes,
                    selectedIconRes = navigationItem.selectedIcon,
                    unselectedIconRes = navigationItem.icon,
                    isSelected = navigationItem == selectedItem,
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AddChargeDialog.kt`

```kotlin
fun AddChargeBottomSheet(
```
Bottom sheet for adding a charge: pick the charge, then its amount and collection date.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreviewPart4.kt:184</code></summary>

```kotlin

    AppTheme {
        AddChargeBottomSheet(
            title = "Add Charge",
            confirmText = "Confirm",
            dismissText = "Cancel",
            showDatePicker = false,
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppActionsListingCardComponent.kt`

```kotlin
fun AppActionsListingComponentOutline(
```
Card frame of an actions listing; the content is clipped while collapsed.

```kotlin
fun AppActionsIdentifierListingComponent(
```
Identifier card with its actions menu.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/identifiers/ClientIdentifiersScreen.kt:215</code></summary>

```kotlin
                        val status = getClientIdentifierStatus(identifier.status)

                        AppActionsIdentifierListingComponent(
                            type = identifier.documentType?.name ?: notAvailable,
                            id = identifier.id?.toString() ?: notAvailable,
                            key = identifier.documentKey ?: notAvailable,
                            status = status,
```

</details>

```kotlin
fun AppActionsCollateralDataListingComponent(
```
Collateral card with its actions menu.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/collateraldetails/ClientCollateralDetailsScreen.kt:99</code></summary>

```kotlin
                items(items = items, key = { it.collateralId }) { item ->
                    val (total, totalCollateral) = collateralRowTotals(item)
                    AppActionsCollateralDataListingComponent(
                        name = item.name,
                        quantity = item.quantity.toString(),
                        totalValue = total.toString(),
                        totalCollateralValue = totalCollateral.toString(),
```

</details>

```kotlin
fun AppActionsClientDocumentListingComponent(
```
Client document card with its actions menu.

```kotlin
fun AppActionsLoanListingComponent(
```
Loan account card with its actions menu.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/loanaccounts/ClientLoanAccountsScreen.kt:295</code></summary>

```kotlin
    val menu = loanMenu(loan, canViewAccount, canMakeRepayment)

    AppActionsLoanListingComponent(
        accountNo = loan.accountNo ?: notAvailable,
        loanProduct = loan.productName ?: notAvailable,
        originalLoan = loan.originalLoan?.let(money) ?: notAvailable,
        // A pending loan has no amounts yet, so the original showed "N/A" rather than a formatted
```

</details>

```kotlin
fun AppActionsShareListingComponent(
```
Share account card with its actions menu.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/shareaccounts/ClientShareAccountsScreen.kt:200</code></summary>

```kotlin
        items(accounts, key = { it.id ?: it.accountNo.hashCode() }) { account ->
            val accountId = account.id ?: 0
            AppActionsShareListingComponent(
                accountNo = account.accountNo.orEmpty(),
                shareProductName = account.productName ?: account.shortProductName.orEmpty(),
                approvedShares = account.totalApprovedShares,
                pendingForApprovalShares = account.totalPendingForApprovalShares,
```

</details>

```kotlin
fun AppActionsChargeListingComponent(
```
Charge card with its actions menu, expandable for the details.

<details><summary>Used in the template — <code>feature/charge/src/commonMain/kotlin/kpt/feature/charge/list/ChargeListScreen.kt:223</code></summary>

```kotlin
) {
    Box(Modifier.testTag(TestTags.ChargeList.row(charge.id))) {
        AppActionsChargeListingComponent(
            chargeTitle = charge.name,
            type = charge.calculation,
            date = charge.dueDate ?: stringResource(Res.string.feature_charge_no_due_date),
            collectedOn = stringResource(Res.string.feature_charge_outstanding, charge.outstanding),
```

</details>

```kotlin
fun AppActionsSavingsListingComponent(
```
Savings account card with its actions menu, expandable for the details.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/depositaccounts/ClientDepositAccountsScreen.kt:260</code></summary>

```kotlin
        items(accounts, key = { it.id ?: it.accountNo.hashCode() }) { account ->
            val accountId = account.id ?: 0
            AppActionsSavingsListingComponent(
                accountNo = account.accountNo.orEmpty(),
                savingsProduct = productLabel,
                savingsProductName = account.productName.orEmpty(),
                balance = account.accountBalance
```

</details>

```kotlin
fun AppActionsClientFeeListingComponent(
```
Client fee card with its actions menu.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreview.kt:112</code></summary>

```kotlin
private fun PreviewAppActionsClientFeeListingComponent() {
    KptTheme {
        AppActionsClientFeeListingComponent(
            name = "John Doe",
            dueAsOf = "2025-08-19",
            due = "$1000",
            paid = "$400",
```

</details>

```kotlin
sealed class Actions(open val icon: ImageVector, open val text: StringResource)
```
An entry of a listing card's actions menu.

<details><summary>Used in the template — <code>feature/charge/src/commonMain/kotlin/kpt/feature/charge/list/ChargeListScreen.kt:230</code></summary>

```kotlin
            amount = charge.amount,
            menuList = buildList {
                add(Actions.ViewDetails())
                if (canEdit) add(Actions.Edit())
                if (canDelete) add(Actions.Delete())
            },
            onActionClicked = { action ->
```

</details>

```kotlin
fun AppActionsNoteListingComponent(
```
Note card with its actions menu, expandable for the full text.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreview.kt:57</code></summary>

```kotlin
private fun PreviewAppActionsNoteListingComponent() {
    KptTheme {
        AppActionsNoteListingComponent(
            createdBy = "John Doe",
            date = "02 September 2025",
            notes = "This is a note",
            menuList = listOf(
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAddressCard.kt`

```kotlin
fun AppAddressCard(
```
Titled card listing an address, one labelled line per field.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/address/ClientAddressScreen.kt:179</code></summary>

```kotlin
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(list, key = { it.addressId }) { address ->
                    AppAddressCard(
                        title = address.addressType,
                        addressList = mapOf(
                            stringResource(Res.string.feature_client_address_line_1) to address.addressLine1,
                            stringResource(Res.string.feature_client_address_line_2) to address.addressLine2,
```

</details>

```kotlin
fun AppAddressItem(
```
One labelled line of an address card.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAlertDialog.kt`

```kotlin
fun AppAlertDialog(
```
Alert dialog with a message, a confirm button and an optional dismiss button.

<details><summary>Used in the template — <code>feature/activate/src/commonMain/kotlin/kpt/feature/activate/ui/ActivateScreen.kt:250</code></summary>

```kotlin
    }

    AppAlertDialog(
        dialogText = text,
        // Success leaves the screen — the entity is active, so there is nothing left to do here,
        // and the caller re-reads it. A failure only dismisses.
        onConfirmation = {
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppBreadCrumb.kt`

```kotlin
fun AppBreadcrumbNavBar(
```
Breadcrumb trail of the back stack; tapping an entry pops back to it.

```kotlin
fun BreadcrumbItem(
```
One entry of a breadcrumb trail.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreview.kt:259</code></summary>

```kotlin
            modifier = Modifier.padding(DesignToken.padding.medium),
        ) {
            BreadcrumbItem(
                text = "Home",
                isActive = false,
                onClick = {},
            )
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppCheckBox.kt`

```kotlin
fun AppCheckBox(
```
Checkbox with a label.

<details><summary>Used in the template — <code>feature/center/src/commonMain/kotlin/kpt/feature/center/create/CreateCenterScreen.kt:155</code></summary>

```kotlin
                    modifier = Modifier.fillMaxWidth().testTag(CreateCenterTestTags.OFFICE),
                )
                AppCheckBox(
                    text = stringResource(Res.string.feature_center_activate),
                    checked = state.active,
                    onCheckChanged = { onAction(CreateCenterAction.ActiveToggled(it)) },
                    modifier = Modifier.fillMaxWidth().testTag(CreateCenterTestTags.ACTIVE),
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppDocumentViewer.kt`

```kotlin
fun AppDocumentViewer(
```
Shows a downloaded document in place — a PDF through PDFium (`pdf-viewer-kmp`), an image through Coil, anything else as an explanation pointing at Share.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/documentpreview/ClientDocumentPreviewScreen.kt:93</code></summary>

```kotlin
            )

            is PreviewContent.Loaded -> AppDocumentViewer(
                bytes = content.bytes,
                fileName = content.fileName,
                mimeType = content.mimeType,
                modifier = Modifier.fillMaxSize().testTag(ClientDocumentPreviewTestTags.VIEWER),
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppEmptyCard.kt`

```kotlin
fun AppEmptyCard(
```
Card shown when a list is empty, with an optional action button.

<details><summary>Used in the template — <code>feature/checkerinbox/src/commonMain/kotlin/kpt/feature/checkerinbox/ui/CheckerInboxScreen.kt:455</code></summary>

```kotlin
@Composable
private fun Empty(message: org.jetbrains.compose.resources.StringResource) {
    AppEmptyCard(msg = stringResource(message), modifier = Modifier.padding(KptTheme.spacing.md))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppEmptyUi.kt`

```kotlin
fun AppEmptyUi(
```
Centred icon and message for an empty screen.

<details><summary>Used in the template — <code>feature/charge/src/commonMain/kotlin/kpt/feature/charge/detail/ChargeDetailScreen.kt:125</code></summary>

```kotlin
            // Deleted elsewhere, or a link to a charge the account no longer carries.
            empty = {
                AppEmptyUi(
                    text = stringResource(Res.string.feature_charge_not_found),
                    icon = AppIcons.FileTask,
                    modifier = Modifier.testTag(TestTags.ChargeDetail.NOT_FOUND),
                )
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppErrorComponent.kt`

```kotlin
fun AppErrorComponent(
```
Error state: no-internet, empty-data or a message, with an optional retry.

```kotlin
fun NoInternetComponent(
```
No-internet state with an optional retry.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreview.kt:309</code></summary>

```kotlin
private fun NoInternetPreview() {
    AppTheme {
        NoInternetComponent()
    }
}
```

</details>

```kotlin
fun EmptyDataComponent(
```
Empty-data or error state with an optional retry.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreviewPart2.kt:27</code></summary>

```kotlin
private fun EmptyDataPreview() {
    AppTheme {
        EmptyDataComponent()
    }
}

@Preview
```

</details>

```kotlin
fun EmptyDataComponentWithModifiedMessageAndIcon(
```
Empty-data state with a custom message and icon.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreviewPart2.kt:37</code></summary>

```kotlin
) {
    AppTheme {
        EmptyDataComponentWithModifiedMessageAndIcon(
            message = "No data found",
            icon = AppIcons.Error,
            modifier = modifier,
            isEmptyData = true,
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppFAB.kt`

```kotlin
fun AppFAB(
```
Floating action button with an icon.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreviewPart2.kt:50</code></summary>

```kotlin
private fun AppFABPreview() {
    AppTheme {
        AppFAB(
            icon = AppIcons.Info,
            onClick = {},
        )
    }
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppFilePickerBottomSheet.kt`

```kotlin
fun AppFilePickerBottomSheet(
```
Bottom sheet for choosing a file from the gallery, the files app or more sources.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/addidentifier/ClientAddIdentifierScreen.kt:270</code></summary>

```kotlin

    if (state.isSourceSheetOpen) {
        AppFilePickerBottomSheet(
            onDismiss = { onAction(ClientAddIdentifierAction.DismissFileSource) },
            onGalleryClick = { onAction(ClientAddIdentifierAction.PickFromGallery) },
            onFilesClick = { onAction(ClientAddIdentifierAction.PickFromFiles) },
            // Dead in the original, kept — see `client-signature-more-option-inert`.
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppFormShimmer.kt`

```kotlin
fun AppFormShimmer(
```
A form-shaped shimmer placeholder: a column of field skeletons (a short label bar above a full-width input box).

<details><summary>Used in the template — <code>feature/loan/src/commonMain/kotlin/kpt/feature/loan/loanapplication/LoanApplicationPages.kt:101</code></summary>

```kotlin

        if (state.isLoadingTemplate) {
            AppFormShimmer(
                fieldCount = 7,
                modifier = Modifier.testTag(LoanApplicationTestTags.TEMPLATE_LOADING),
            )
        }
```

</details>

```kotlin
fun AppTableShimmer(
```
A table-shaped shimmer placeholder: a header bar above several evenly spaced rows. Shown while a server-calculated table (such as a repayment schedule) is being fetched.

<details><summary>Used in the template — <code>feature/loan/src/commonMain/kotlin/kpt/feature/loan/loanapplication/LoanApplicationPages.kt:350</code></summary>

```kotlin

        when {
            state.isLoadingSchedule -> AppTableShimmer(
                rowCount = 10,
                modifier = Modifier.testTag(LoanApplicationTestTags.SCHEDULE_LOADING),
            )
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppGeneralCard.kt`

```kotlin
fun AppGeneralCardComponentOutline(
```
Rounded outlined frame of a general card.

```kotlin
fun AppGeneralRowItem(
```
One key/value row of a general card.

```kotlin
fun AppGeneralCard(
```
Card listing `contentMap` as key/value rows.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppIcon.kt`

```kotlin
fun AppIcon(
```
App icon image.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreviewPart2.kt:63</code></summary>

```kotlin
) {
    AppTheme {
        AppIcon(
            mobileIcon = Res.drawable.core_ui_ic_centers_24dp,
            modifier = modifier,
        )
    }
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppImageCropperDialog.kt`

```kotlin
fun AppImageCropperDialog(
```
Dialog for cropping an image at `aspectRatio`.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/createnew/CreateNewClientScreen.kt:714</code></summary>

```kotlin
            // uploaded whatever aspect the camera produced.
            cropper.cropState?.let {
                AppImageCropperDialog(state = it, aspectRatio = AspectRatio(1, 1))
            }

        CreateClientDialog.CropFailed -> Notice(
            message = stringResource(Res.string.feature_client_createnew_crop_failed),
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppItemCard.kt`

```kotlin
fun AppItemCard(
```
Clickable card around caller-supplied content.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreviewPart2.kt:76</code></summary>

```kotlin
) {
    AppTheme {
        AppItemCard(
            onClick = {},
            modifier = modifier,
        ) {
            Text(text = "Card Content")
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppLinkText.kt`

```kotlin
fun AppLinkText(
```
Clickable link-styled text.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreviewPart2.kt:91</code></summary>

```kotlin
) {
    AppTheme {
        AppLinkText(
            text = "Link Text",
            onClick = {},
            modifier = modifier,
        )
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppListingComponent.kt`

```kotlin
fun AppListingComponentOutline(
```
Outlined frame of a listing card.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAddressCard.kt:33</code></summary>

```kotlin
    modifier: Modifier = Modifier,
) {
    AppListingComponentOutline {
        Column(
            modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(DesignToken.padding.extraSmall),
        ) {
```

</details>

```kotlin
fun AppListingRowItem(
```
One key/value row of a listing card, from composables.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppActionsListingCardComponent.kt:188</code></summary>

```kotlin
                    verticalArrangement = Arrangement.spacedBy(DesignToken.padding.medium),
                ) {
                    AppListingRowItem(
                        key = stringResource(Res.string.core_ui_document_id),
                        value = id,
                    )
                    AppListingRowItem(
```

</details>

```kotlin
fun AppListingColumnItem(
```
One key-above-value item of a listing card, from composables.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppActionsListingCardComponent.kt:895</code></summary>

```kotlin
                Spacer(Modifier.height(DesignToken.padding.large))

                AppListingColumnItem(
                    key = stringResource(Res.string.core_ui_note_date),
                    value = date,
                )
```

</details>

```kotlin
fun AppListingColumnItem(
```
One key-above-value item of a listing card.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppActionsListingCardComponent.kt:895</code></summary>

```kotlin
                Spacer(Modifier.height(DesignToken.padding.large))

                AppListingColumnItem(
                    key = stringResource(Res.string.core_ui_note_date),
                    value = date,
                )
```

</details>

```kotlin
fun AppListingRowItem(
```
One key/value row of a listing card.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppActionsListingCardComponent.kt:188</code></summary>

```kotlin
                    verticalArrangement = Arrangement.spacedBy(DesignToken.padding.medium),
                ) {
                    AppListingRowItem(
                        key = stringResource(Res.string.core_ui_document_id),
                        value = id,
                    )
                    AppListingRowItem(
```

</details>

```kotlin
fun AppListingRowItemHeader(
```
Header row of a listing card.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppActionsListingCardComponent.kt:180</code></summary>

```kotlin
        ) {
            Column(modifier = Modifier.padding(DesignToken.padding.large).onClick { onClick() }) {
                AppListingRowItemHeader(
                    text = type,
                    keyStyle = AppTypography.titleSmallEmphasized,
                )
                Spacer(Modifier.height(DesignToken.padding.large))
```

</details>

```kotlin
fun AppDefaultListingComponent(
```
Listing card of `data`'s key/value rows.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreviewPart2.kt:110</code></summary>

```kotlin

    AppTheme {
        AppDefaultListingComponent(data = sampleData)
    }
}

@Preview
```

</details>

```kotlin
fun AppDefaultListingComponentFromStringResources(
```
Listing card of `data`'s key/value rows, keys from string resources.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/details/ClientDetailsScreen.kt:309</code></summary>

```kotlin
            // Derived from the client rather than written into the state on load.
            detailCards(entity, notAvailable).forEach { card ->
                AppDefaultListingComponentFromStringResources(data = card)
                Spacer(Modifier.height(KptTheme.spacing.md))
            }

            Row(
```

</details>

```kotlin
fun AppClientFeeListingComponent(
```
Client fee card.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreviewPart2.kt:118</code></summary>

```kotlin
private fun PreviewAppClientFeeListingComponent() {
    KptTheme {
        AppClientFeeListingComponent(
            name = "John Doe",
            dueAsOf = "2025-08-19",
            due = "$1000",
            paid = "$400",
```

</details>

```kotlin
fun AppLoanListingComponent(
```
Loan account card.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreviewPart2.kt:133</code></summary>

```kotlin
private fun PreviewAppLoanListingComponent() {
    KptTheme {
        AppLoanListingComponent(
            accountNo = "LN12345",
            loanProduct = "Personal Loan",
            originalLoan = "$5000",
            amountPaid = "$2000",
```

</details>

```kotlin
fun AppSavingsListingComponent(
```
Savings account card.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreviewPart2.kt:148</code></summary>

```kotlin
private fun PreviewAppSavingsListingComponent() {
    KptTheme {
        AppSavingsListingComponent(
            accountNo = "SV9876",
            savingsProduct = "Regular Savings",
            lastActive = "2025-08-15",
            balance = "$1200",
```

</details>

```kotlin
fun AppCollateralDataListingComponent(
```
Collateral card.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreviewPart2.kt:161</code></summary>

```kotlin
private fun PreviewAppCollateralDataListingComponent() {
    KptTheme {
        AppCollateralDataListingComponent(
            name = "Gold Jewelry",
            quantity = "5",
            totalValue = "$2500",
            totalCollateralValue = "$2500",
```

</details>

```kotlin
fun AppIdentifierListingComponent(
```
Identifier card.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreviewPart2.kt:174</code></summary>

```kotlin
private fun PreviewAppIdentifierListingComponent() {
    KptTheme {
        AppIdentifierListingComponent(
            type = "Passport",
            id = "P1234567",
            key = "Government ID",
            status = Status.Active,
```

</details>

```kotlin
enum class Status(val color: Color)
```
Status of a listed item.

<details><summary>Used in the template — <code>feature/appflow/src/commonMain/kotlin/kpt/feature/appflow/AppFlowMap.kt:82</code></summary>

```kotlin
    fun visibleTo(access: Access): List<VisibleFeature> = features.mapNotNull { flow ->
        val allowed = flow.actions.filter { (action, _) -> access.allows(flow, action) }
        val byStatus = { test: (ScopeStatus) -> Boolean -> allowed.filter { test(it.second) }.map { it.first } }
        VisibleFeature(
            flow = flow,
            available = byStatus { it == ScopeStatus.IMPLEMENTED },
            comingSoon = byStatus { it.isComingSoon },
```

</details>

```kotlin
fun AppDelinquencyListingComponent(
```
Delinquency card: when it applies and whether it is paused.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreviewPart2.kt:189</code></summary>

```kotlin
private fun PreviewAppDelinquencyListingComponent() {
    KptTheme {
        AppDelinquencyListingComponent(
            date = "2025-08-01",
            time = "10:00 AM",
            isPause = false,
            startDate = "2025-07-01",
```

</details>

```kotlin
fun AppChargesListingComponent(
```
Charge card with due, paid, waived and outstanding amounts.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreviewPart2.kt:203</code></summary>

```kotlin
private fun PreviewAppChargesListingComponent() {
    KptTheme {
        AppChargesListingComponent(
            title = "Processing Fee",
            type = "Flat",
            dueAsOf = "2025-08-19",
            calculationType = "Fixed",
```

</details>

```kotlin
fun AppSellLoanListingComponent(
```
Loan sale card.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreviewPart2.kt:220</code></summary>

```kotlin
private fun PreviewAppSellLoanListingComponent() {
    KptTheme {
        AppSellLoanListingComponent(
            status = Status.Pending,
            effectiveForm = "2025-08-20",
            ownerExternalId = "OWN123",
            transferExternalId = "TRF456",
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppLottieHero.kt`

```kotlin
fun AppLottieHero(
```
An illustration with a calm Lottie overlay: the still `keyframe` is always drawn, and the `overlay` animation (Compottie) plays on top of it, looping, while the app is in the foreground.

<details><summary>Example</summary>

```kotlin
AppLottieHero(
    keyframe = painterResource(Res.drawable.onboarding_offline_hero),
    overlay = { LottieCompositionSpec.JsonString(Res.readBytes("files/onboarding/offline.json").decodeToString()) },
    animate = !reduceMotion,
    alignment = Alignment.BottomCenter,
)
```

</details>

<details><summary>Used in the template — <code>feature/onboarding/src/commonMain/kotlin/kpt/feature/onboarding/ui/OnboardingParts.kt:157</code></summary>

```kotlin
) {
    val overlay = page.overlayFile()
    AppLottieHero(
        keyframe = painterResource(page.keyframe()),
        overlay = overlay?.let { file ->
            { LottieCompositionSpec.JsonString(Res.readBytes("files/onboarding/$file.json").decodeToString()) }
        },
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppPillSearch.kt`

```kotlin
fun AppPillSearch(
```
An inline M3 pill search field: a leading search glyph, the query text, and a trailing clear button when non-empty, on a tonal surface-container pill.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppProgressIndicator.kt`

```kotlin
fun AppProgressIndicator(
```
Full-size loading indicator.

<details><summary>Used in the template — <code>feature/charge/src/commonMain/kotlin/kpt/feature/charge/form/ChargeFormScreen.kt:124</code></summary>

```kotlin
    ) { padding ->
        when {
            state.isLoadingTypes -> AppProgressIndicator(
                modifier = Modifier.fillMaxSize().padding(padding).testTag(TestTags.ChargeForm.LOADING),
            )

            state.typesError -> AppSweetError(
```

</details>

```kotlin
fun AppProgressIndicatorOverlay(
```
Loading indicator over the content, blocking touches.

<details><summary>Used in the template — <code>feature/applock/src/commonMain/kotlin/kpt/feature/applock/ui/AppLockScreen.kt:156</code></summary>

```kotlin
        // signing_out: the app's one progress indicator (NFR-PROG-01) while the session is cleared.
        if (state.signingOut) {
            AppProgressIndicatorOverlay(modifier = Modifier.fillMaxSize().testTag(AppLockTestTags.PROGRESS))
        }
    }
}
```

</details>

```kotlin
fun AppPagingAppendProgress(modifier: Modifier = Modifier)
```
Loading indicator at the end of a paged list.

```kotlin
fun AppProgressIndicatorMini(
```
Small loading indicator.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/createnew/CreateNewClientScreen.kt:277</code></summary>

```kotlin
                // resources and is rendered here.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppProgressIndicatorMini()
                    Spacer(Modifier.size(KptTheme.spacing.sm))
                    Text(
                        text = stringResource(Res.string.feature_client_createnew_uploading_photo),
                        style = AppTypography.bodySmall,
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppRadioButtonAlertDialog.kt`

```kotlin
fun AppRadioButtonDialog(
```
Dialog listing `items` as radio buttons, with `selectedItem` checked.

<details><summary>Used in the template — <code>core/designsystem/src/commonMain/kotlin/kpt/core/designsystem/fieldofficer/component/AppAlertDialog.kt:117</code></summary>

```kotlin
/** Dialog listing `items` as radio buttons, with `selectedItem` checked. */
@Composable
fun AppRadioButtonDialog(
    title: String,
    selectedItem: String,
    items: Array<String>,
    selectItem: (item: String, index: Int) -> Unit,
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppRoundIcon.kt`

```kotlin
fun AppRoundIcon(
```
Round icon image.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreviewPart3.kt:77</code></summary>

```kotlin
) {
    AppTheme {
        AppRoundIcon(
            iconId = Res.drawable.core_ui_ic_group_black_24dp,
            modifier = modifier,
        )
    }
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppRowCard.kt`

```kotlin
fun AppRowCard(
```
Clickable card with a title and two columns of text.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/details/ClientDetailsScreen.kt:364</code></summary>

```kotlin

            availableActions.forEach { item ->
                AppRowCard(
                    title = stringResource(item.title),
                    imageVector = item.icon,
                    leftValues = listOf(
                        TextUtil(
```

</details>

```kotlin
fun AppRowCard(
```
Card with an image, a title and two columns of text.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/details/ClientDetailsScreen.kt:364</code></summary>

```kotlin

            availableActions.forEach { item ->
                AppRowCard(
                    title = stringResource(item.title),
                    imageVector = item.icon,
                    leftValues = listOf(
                        TextUtil(
```

</details>

```kotlin
fun AppRowTextWithButton(
```
Row with a title, description and size, and a button.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreviewPart3.kt:86</code></summary>

```kotlin
@Preview
@Composable
private fun AppRowTextWithButton() {
    AppTheme {
        AppRowTextWithButton(
            title = "Title",
            description = "Description",
```

</details>

```kotlin
fun AppRowWithLabels(
```
Clickable row with an image, title, subtitle and two labels.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreviewPart3.kt:142</code></summary>

```kotlin
private fun AppRowWithLabelsPreview() {
    AppTheme {
        AppRowWithLabels(
            title = "Title",
            subTitle = "Sub Title",
            label1 = TextUtil("label1", color = Color.Green),
            label2 = TextUtil("label2"),
```

</details>

```kotlin
fun AppDropDownRow(
```
Clickable account row: status dot, title, account number, office and date.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreviewPart3.kt:157</code></summary>

```kotlin
private fun AppRowDropDownPreview() {
    AppTheme {
        AppDropDownRow(
            isActive = true,
            title = "John Wault",
            accountNo = "Acc No. 838272",
            office = "Head Office",
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppRowWithTextAndButton.kt`

```kotlin
fun AppRowWithTextAndButton(
```
Row with text and a button.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/addidentifier/ClientAddIdentifierScreen.kt:262</code></summary>

```kotlin
    onAction: (ClientAddIdentifierAction) -> Unit,
) {
    AppRowWithTextAndButton(
        text = state.fileName ?: stringResource(Res.string.feature_client_addidentifier_no_file),
        btnText = stringResource(Res.string.feature_client_addidentifier_pick),
        onBtnClick = { onAction(ClientAddIdentifierAction.OpenFileSource) },
        modifier = Modifier.testTag(ClientAddIdentifierTestTags.FILE_ROW),
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppSearchBar.kt`

```kotlin
fun AppSearchBar(
```
Search bar with back and search buttons.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/depositaccounts/ClientDepositAccountsScreen.kt:196</code></summary>

```kotlin

        if (state.isSearchBarActive) {
            AppSearchBar(
                query = state.searchText,
                onQueryChange = { onAction(ClientDepositAccountsAction.UpdateSearchValue(it)) },
                // Filtering is local — the list narrows as the officer types, so there is nothing
                // to submit. The originals re-fetched the whole account list per search tap.
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppSignatureDrawDialog.kt`

```kotlin
fun AppSignatureDrawDialog(
```
Dialog for drawing a signature; saving returns it as an image.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/signature/ClientSignatureScreen.kt:291</code></summary>

```kotlin
        ClientSignatureState.DialogState.ShowUploadOptions -> UploadOptions(onAction)

        ClientSignatureState.DialogState.ShowSignatureDraw -> AppSignatureDrawDialog(
            onSaveFile = { onAction(ClientSignatureAction.CropImage(it)) },
            onDismiss = { onAction(ClientSignatureAction.OnDismissDialog) },
        )
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppStatusDialog.kt`

```kotlin
fun AppStatusDialog(
```
Success or failure result, with a confirm button; inline or as a dialog.

<details><summary>Used in the template — <code>feature/charge/src/commonMain/kotlin/kpt/feature/charge/form/ChargeFormScreen.kt:163</code></summary>

```kotlin
    val failed = dialog as? ChargeFormState.DialogState.Failed
    val closeAction = if (failed == null) ChargeFormAction.NavigateBack else ChargeFormAction.CloseDialog
    AppStatusDialog(
        status = if (failed == null) ResultStatus.SUCCESS else ResultStatus.FAILURE,
        btnText = stringResource(Res.string.feature_charge_dialog_continue),
        // Success goes back to the list, which already shows the change; failure keeps the form.
        onConfirm = { onAction(closeAction) },
```

</details>

```kotlin
enum class ResultStatus
```
Outcome shown by an `AppStatusDialog`.

<details><summary>Used in the template — <code>feature/charge/src/commonMain/kotlin/kpt/feature/charge/form/ChargeFormScreen.kt:164</code></summary>

```kotlin
    val closeAction = if (failed == null) ChargeFormAction.NavigateBack else ChargeFormAction.CloseDialog
    AppStatusDialog(
        status = if (failed == null) ResultStatus.SUCCESS else ResultStatus.FAILURE,
        btnText = stringResource(Res.string.feature_charge_dialog_continue),
        // Success goes back to the list, which already shows the change; failure keeps the form.
        onConfirm = { onAction(closeAction) },
        onDismissRequest = { onAction(closeAction) },
```

</details>

```kotlin
object AppStatusDialogTestTags
```
Test tags of `AppStatusDialog`.

<details><summary>Used in the template — <code>feature/client/src/desktopTest/kotlin/kpt/feature/client/createnew/CreateNewClientFailedDialogTest.kt:53</code></summary>

```kotlin
        onNodeWithText("Could not create client").assertDoesNotExist()
        // Already kept offline → no "Save as draft" action to offer.
        onNodeWithTag(AppStatusDialogTestTags.SECONDARY).assertDoesNotExist()
    }

    @Test
    fun aGenuineServerRefusalKeepsTheFailureTitleAndOffersSaveAsDraft() = runComposeUiTest {
```

</details>

- `const val SECONDARY = "status-dialog:secondary"` — The secondary action under the button.
- `const val NOTE = "status-dialog:note"` — The note under the message.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppStepChips.kt`

```kotlin
data class StepChip(
```
One chip in an `AppStepChips` row.

<details><summary>Used in the template — <code>feature/loan/src/commonMain/kotlin/kpt/feature/loan/loanapplication/LoanApplicationScreen.kt:534</code></summary>

```kotlin
            else -> StepChipStatus.UPCOMING
        }
        StepChip(label = label, status = status)
    }
    AppStepChips(
        steps = chips,
        currentIndex = current,
```

</details>

```kotlin
enum class StepChipStatus
```
The visual state of a wizard step chip.

<details><summary>Used in the template — <code>feature/loan/src/commonMain/kotlin/kpt/feature/loan/loanapplication/LoanApplicationScreen.kt:529</code></summary>

```kotlin
        }
        val status = when {
            index == current -> StepChipStatus.CURRENT
            index < current -> StepChipStatus.DONE
            index <= state.furthestStepIndex -> StepChipStatus.ATTENTION
            else -> StepChipStatus.UPCOMING
        }
```

</details>

```kotlin
fun AppStepChips(
```
A horizontally scrollable wizard step chip row (Material-themed) that AUTO-CENTERS the current step.

<details><summary>Used in the template — <code>feature/loan/src/commonMain/kotlin/kpt/feature/loan/loanapplication/LoanApplicationScreen.kt:536</code></summary>

```kotlin
        StepChip(label = label, status = status)
    }
    AppStepChips(
        steps = chips,
        currentIndex = current,
        onStepClick = { onAction(LoanApplicationAction.OnStepSelected(it)) },
        modifier = Modifier
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppStepper.kt`

```kotlin
fun AppStepper(
```
Stepper over `steps`, showing the content of the current one.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreviewPart3.kt:236</code></summary>

```kotlin
    )

    AppStepper(
        steps = steps,
        currentIndex = 2,
        onStepChange = { },
        modifier = Modifier
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppTextUserImage.kt`

```kotlin
fun AppTextUserImage(
```
Round avatar showing the initial of `text`.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreviewPart4.kt:89</code></summary>

```kotlin
) {
    AppTheme {
        AppTextUserImage(
            text = "A",
            modifier = modifier,
        )
    }
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppTexts.kt`

```kotlin
fun AppTextTitleDescSingleLine(
```
Title and description on one line.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreviewPart4.kt:31</code></summary>

```kotlin
) {
    AppTheme {
        AppTextTitleDescSingleLine(
            title = "AppTextTitleDescSingleLine Title",
            description = "AppTextTitleDescSingleLine Description",
            modifier = modifier,
        )
```

</details>

```kotlin
fun AppTextTitleDescDoubleLine(
```
Title above its description.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreviewPart4.kt:45</code></summary>

```kotlin
) {
    AppTheme {
        AppTextTitleDescDoubleLine(
            title = "AppTextTitleDescDoubleLine Title",
            description = "AppTextTitleDescDoubleLine Description",
            descriptionStyle = KptTheme.typography.bodyMedium,
            modifier = modifier,
```

</details>

```kotlin
fun AppTextTitleDescDrawableSingleLine(
```
Title and description on one line, with a clickable image.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreviewPart4.kt:60</code></summary>

```kotlin
) {
    AppTheme {
        AppTextTitleDescDrawableSingleLine(
            title = "AppTextTitleDescDrawableSingleLine Title",
            description = "AppTextTitleDescDrawableSingleLine Description",
            imageResId = Res.drawable.core_ui_ic_centers_24dp,
            modifier = modifier,
```

</details>

```kotlin
fun AppTitleDescSingleLineEqual(
```
Title and description on one line, each taking half the width.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreviewPart4.kt:75</code></summary>

```kotlin
) {
    AppTheme {
        AppTitleDescSingleLineEqual(
            title = "AppTitleDescSingleLineEqual Title",
            description = "AppTitleDescSingleLineEqual Description",
            modifier = modifier,
        )
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppToolbar.kt`

```kotlin
fun SelectionModeTopAppBar(
```
Top bar of selection mode: the selected count, a close button and actions.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreviewPart4.kt:100</code></summary>

```kotlin
private fun SelectionModeTopAppBarPreview() {
    AppTheme {
        SelectionModeTopAppBar(
            itemCount = 3,
            resetSelectionMode = {},
        )
    }
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppTwoButtonRow.kt`

```kotlin
fun AppTwoButtonRow(
```
The cancel / confirm button pair used by every form in this app.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/collateral/ClientCollateralScreen.kt:221</code></summary>

```kotlin
        if (!items.isNullOrEmpty()) {
            val selected = items[state.currentSelectedIndex.coerceIn(items.indices)]
            AppTwoButtonRow(
                firstBtnText = stringResource(Res.string.feature_client_btn_back),
                secondBtnText = stringResource(Res.string.feature_client_btn_submit),
                onFirstBtnClick = { onAction(ClientCollateralAction.NavigateBack) },
                onSecondBtnClick = { onAction(ClientCollateralAction.OnSave(selected.id)) },
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppUserImage.kt`

```kotlin
fun AppUserImage(
```
Round profile picture from image bytes, or a placeholder.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/createnew/CreateNewClientScreen.kt:330</code></summary>

```kotlin
) {
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = KptTheme.spacing.md)) {
        AppUserImage(
            bitmap = state.photo?.bytes,
            hasBorder = true,
            modifier = Modifier
                .align(Alignment.Center)
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppUserSignature.kt`

```kotlin
fun AppUserSignatureImage(
```
Signature image from image bytes, or `emptyMessage` when there is none.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/signature/ClientSignatureScreen.kt:189</code></summary>

```kotlin
            Spacer(Modifier.height(DesignToken.padding.largeIncreased))

            AppUserSignatureImage(
                bitmap = state.clientSignatureImage,
                emptyMessage = stringResource(Res.string.feature_client_signature_not_found),
                modifier = Modifier.testTag(ClientSignatureTestTags.IMAGE),
            )
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/BrandBand.kt`

```kotlin
fun BrandBand(width: WindowWidth, modifier: Modifier = Modifier, download: Boolean = false)
```
The indigo brand band at the top of sign-in and the app lock below the expanded size class (D2 + D3 frames, the same `aside`): bg primary-container, h-`240px` md:h-`280px`, px-4 md:px-6, the partner's brand at the start and the D1 field officer at the end. Runs to the top edge; its height sits below the status bar.

<details><summary>Used in the template — <code>feature/applock/src/commonMain/kotlin/kpt/feature/applock/ui/AppLockScreen.kt:141</code></summary>

```kotlin
            Column(Modifier.fillMaxSize()) {
                if (band) {
                    BrandBand(width = width, modifier = Modifier.testTag(AppLockTestTags.BRAND_BAND))
                }
                MainPane(
                    state = state,
                    width = width,
```

</details>

```kotlin
fun BrandPane(modifier: Modifier = Modifier, download: Boolean = false)
```
The same brand at the expanded size class: a 40% (max 560dp, sized by the caller) indigo start pane, px-8 py-7 — brand, the field officer at 70%, three fact rows.

<details><summary>Used in the template — <code>feature/applock/src/commonMain/kotlin/kpt/feature/applock/ui/AppLockScreen.kt:125</code></summary>

```kotlin
            // lg:flex-row — aside lg:w-[40%] lg:max-w-[560px], main flex-1.
            Row(Modifier.fillMaxSize()) {
                BrandPane(
                    Modifier.fillMaxHeight().width(min(windowWidth * 0.4f, 560.dp)).testTag(AppLockTestTags.BRAND_BAND),
                )
                MainPane(
                    state = state,
```

</details>

```kotlin
fun BrandMarkTile(tile: Dp, mark: Dp, modifier: Modifier = Modifier)
```
The partner's launcher-derived mark on its white rounded tile (FR-BRAND-01) — shared by the brand band and the wide navigation drawer's header. `p-1.5 rounded-md bg-light-surface-container-lowest`, the mark `rounded-sm`.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/DocumentKind.kt`

```kotlin
enum class DocumentKind
```
What a document's bytes can be shown as.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppDocumentViewer.kt:65</code></summary>

```kotlin
    val kind = remember(bytes, fileName, mimeType) { documentKindOf(bytes, fileName, mimeType) }
    when (kind) {
        DocumentKind.Pdf -> PdfContent(bytes = bytes, modifier = modifier)

        DocumentKind.Image -> AsyncImage(
            model = bytes,
            contentDescription = stringResource(Res.string.core_ui_document_viewer_image_description),
```

</details>

```kotlin
fun documentKindOf(bytes: ByteArray, fileName: String? = null, mimeType: String? = null): DocumentKind
```
Decides how to show a document. The CONTENT is asked first — a file's leading bytes cannot be mislabelled, while a Fineract `fileName` or `type` is whatever the uploading client sent.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/EmptyDataView.kt`

```kotlin
fun EmptyDataView(
```
Centred icon and error message.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreview.kt:32</code></summary>

```kotlin
) {
    AppTheme {
        EmptyDataView(
            error = Res.string.core_ui_no_internet,
            modifier = modifier,
            image = null,
        )
```

</details>

```kotlin
fun EmptyDataView(
```
Centred image and error message, from a string resource.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreview.kt:32</code></summary>

```kotlin
) {
    AppTheme {
        EmptyDataView(
            error = Res.string.core_ui_no_internet,
            modifier = modifier,
            image = null,
        )
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/MultiFloatingActionButton.kt`

```kotlin
enum class FabType
```
What a create button creates.

```kotlin
sealed class FabButtonState
```
Whether the create buttons are shown.

```kotlin
sealed class FabButton(val fabType: FabType)
```
One create button.

```kotlin
fun FabItem(
```
One create button.

```kotlin
fun MultiFloatingActionButton(
```
Expanding floating action button that reveals the create buttons.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/NoInternet.kt`

```kotlin
fun NoInternet(
```
No-internet message with an optional retry.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppAllUiComponentsPreviewPart4.kt:169</code></summary>

```kotlin
) {
    AppTheme {
        NoInternet(
            error = Res.string.core_ui_no_internet,
            modifier = modifier,
            isRetryEnabled = true,
            retry = {},
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/PoweredByMifos.kt`

```kotlin
fun PoweredByMifos(modifier: Modifier = Modifier)
```
"Powered by Mifos Initiative" — the one piece of branding a partner build cannot change (FR-BRAND-02).

<details><summary>Used in the template — <code>feature/applock/src/commonMain/kotlin/kpt/feature/applock/ui/LockColumns.kt:385</code></summary>

```kotlin
            }
        }
        PoweredByMifos(modifier = Modifier.testTag(AppLockTestTags.POWERED_BY))
    }
}

/** avatar: a 64dp primary-container circle with the officer's initials in title-lg. */
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/PrintTextUtil.kt`

```kotlin
fun PrintTextUtil(
```
Text drawn from a `TextUtil`.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppActionsListingCardComponent.kt:589</code></summary>

```kotlin
                    verticalArrangement = Arrangement.spacedBy(DesignToken.padding.extraExtraSmall),
                ) {
                    PrintTextUtil(
                        TextUtil(
                            text = chargeTitle,
                            style = AppTypography.titleSmallEmphasized,
                        ),
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/components/Step.kt`

```kotlin
data class Step(
```
One step of an `AppStepper`.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/run/CollectionReview.kt:463</code></summary>

```kotlin
                    isError = error,
                    supportingText = if (error) {
                        { Text(amountError(editor.offStep[l.loanId], l.code)) }
                    } else {
                        null
                    },
                    singleLine = true,
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/datatable/DatatableFieldInput.kt`

```kotlin
fun DatatableFormFields(
```
Every field of `form`, one below another. `values` and `errors` are keyed by field name; `onValueChange` receives a field name and its new raw value in the format `kpt.core.data.datatable.validate` reads.

<details><summary>Used in the template — <code>feature/loan/src/commonMain/kotlin/kpt/feature/loan/loanapplication/LoanApplicationPages.kt:549</code></summary>

```kotlin
    ) {
        FieldGap()
        DatatableFormFields(
            form = form,
            values = state.datatableValues(table),
            errors = state.datatableErrors[table].orEmpty(),
            onValueChange = { column, value ->
```

</details>

```kotlin
fun DatatableFieldInput(
```
The input for one datatable `field`: a text field, number field, date picker, checkbox or dropdown.

```kotlin
object DatatableTestTags
```
Test tags for datatable inputs.

- `fun field(table: String, column: String): String = "datatable:$table:$column"` — The tag of the input for `column` of datatable `table`, e.g. `datatable:DATOS_CONTACTO:TELEFONO_FIJO`.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/directory/DirectoryList.kt`

```kotlin
fun <T> DirectoryList(
```
An A–Z sectioned directory list with an auto-hide fast-scroll rail — the shared body of the Clients · Groups · Centres tabs.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/directory/ClientDirectoryScreen.kt:449</code></summary>

```kotlin
            )
        } else {
            DirectoryList(
                items = shown,
                letterOf = { it.sectionLetter },
                key = { it.id },
                listState = effectiveState,
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/directory/DirectoryRow.kt`

```kotlin
fun DirectoryRow(
```
One directory row — the clean two-line shape locked for Clients · Groups · Centres.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/directory/ClientDirectoryScreen.kt:455</code></summary>

```kotlin
                listState = effectiveState,
            ) { entry ->
                DirectoryRow(
                    name = entry.name,
                    status = entry.status,
                    statusLabel = entry.statusLabel,
                    subtitle = entry.subtitle,
```

</details>

```kotlin
fun DirectoryRowSkeleton(modifier: Modifier = Modifier)
```
The `DirectoryRow` shape as a shimmer, for the first-page load: the avatar circle, the name and subtitle lines, and the same hairline divider, at the row's EXACT gaps, padding and avatar size — so when the real rows arrive they fill in with no layout shift. Animated via `KptShimmerLoadingBox`, never a spinner (data loading is always a screen-shaped shimmer). Lives beside `DirectoryRow` so the two layouts cannot drift apart.

```kotlin
fun DirectoryListSkeleton(rowCount: Int, modifier: Modifier = Modifier)
```
A column of `rowCount` `DirectoryRowSkeleton`s — the roster's first-page loading placeholder.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/directory/ClientDirectoryScreen.kt:622</code></summary>

```kotlin
@Composable
private fun DirectorySkeleton() {
    DirectoryListSkeleton(
        rowCount = SKELETON_ROWS,
        modifier = Modifier.fillMaxSize().testTag(DirectoryScreenTestTags.SKELETON),
    )
}
```

</details>

```kotlin
fun DirectoryCallButton(onCall: () -> Unit, modifier: Modifier = Modifier)
```
The outlined circular Call button on a client row. The phone number is not shown as text — the button is the whole affordance (the directory row's one action).

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/directory/ClientDirectoryScreen.kt:476</code></summary>

```kotlin
    val phone = entry.phone
    when {
        showCall && phone != null -> DirectoryCallButton(onCall = { onCall(phone) })
        clickable -> DirectoryChevron()
        else -> Unit
    }
}
```

</details>

```kotlin
fun DirectoryChevron(modifier: Modifier = Modifier)
```
The trailing chevron on group and centre rows (which open a detail but have no quick action).

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/directory/ClientDirectoryScreen.kt:477</code></summary>

```kotlin
    when {
        showCall && phone != null -> DirectoryCallButton(onCall = { onCall(phone) })
        clickable -> DirectoryChevron()
        else -> Unit
    }
}
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/directory/DirectoryTestTags.kt`

```kotlin
object DirectoryTestTags
```
Stable tags for the shared A–Z directory list, so tests address it without string drift.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/directory/DirectoryList.kt:116</code></summary>

```kotlin
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().testTag(DirectoryTestTags.LIST),
        ) {
            sections.groups.forEach { (letter, rows) ->
                stickyHeader(key = "header-$letter") { SectionHeader(letter) }
                items(rows, key = { key(it) }) { row(it) }
```

</details>

- `const val LIST = "directory:list"` — The A–Z sectioned list.
- `const val SECTION_HEADER = "directory:section-header"` — A sticky section-letter header.
- `const val RAIL = "directory:rail"` — The fast-scroll A–Z rail on the trailing edge.
- `const val BUBBLE = "directory:bubble"` — The large letter bubble shown while the rail is dragged.
- `const val ROW = "directory:row"` — One directory row.
- `const val ROW_CALL = "directory:row-call"` — The trailing Call button on a client row.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/fieldofficer/utils/IdentifierStatus.kt`

```kotlin
fun getClientIdentifierStatus(status: String?): Status?
```
The listing status of an identifier's status text, or null when there is none.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/input/PasswordStrengthIndicator.kt`

```kotlin
fun PasswordStrengthIndicator(
```
Live strength meter for a password field, from `PasswordChecker`'s verdict. Advisory only: it reflects the rules, it does not enforce them — validation belongs at submit.

```kotlin
enum class PasswordStrengthState
```
Rendered strength bands, from weakest to strongest.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/input/RevealSwipe.kt`

```kotlin
fun RevealSwipe(
```
Swipe-to-reveal row: drag aside to expose actions (delete, archive) behind the content. The revealed actions must ALSO be reachable another way — a swipe is invisible to a screen reader and unavailable to keyboard or pointer users.

```kotlin
fun BaseRevealSwipe(
```
Unstyled `RevealSwipe` core — gesture and offset handling with no chrome, for a caller that wants its own presentation.

```kotlin
enum class RevealDirection
```
Which side(s) a row may be dragged toward to reveal its actions.

```kotlin
enum class RevealValue
```
Possible values of `RevealState`.

```kotlin
fun rememberRevealState(
```
Create and `remember` a `RevealState` with the default animation clock.

```kotlin
data class RevealState(
```
Current offset and reveal state of one `RevealSwipe` row; hoist it to reset a row programmatically.

```kotlin
suspend fun RevealState.reset()
```
Reset the component to the default position, with an animation.

```kotlin
suspend fun RevealState.resetFast()
```
Reset the component to the default position, with an animation.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/navigation/FeatureTab.kt`

```kotlin
public annotation class FeatureTab
```
Marks a `NavigationItem` object as a bottom-navigation tab contributed by a feature.

<details><summary>Used in the template — <code>feature/checkerinbox/src/commonMain/kotlin/kpt/feature/checkerinbox/navigation/InboxTab.kt:39</code></summary>

```kotlin

/** The Inbox navigation tab (checker rights, gated in ForkTabRegistry.tabAccess). */
@FeatureTab
object InboxTab : NavigationItem {
    override val selectedIcon: ImageVector get() = AppIcons.InboxFilled
    override val icon: ImageVector get() = AppIcons.InboxOutlined
    override val labelRes: StringResource get() = Res.string.feature_checkerinbox_tab
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/navigation/NavigationItem.kt`

```kotlin
interface NavigationItem
```
Represents a user-interactable item to navigate a user via the bottom app bar or navigation rail.

<details><summary>Used in the template — <code>feature/checkerinbox/src/commonMain/kotlin/kpt/feature/checkerinbox/navigation/InboxTab.kt:40</code></summary>

```kotlin
/** The Inbox navigation tab (checker rights, gated in ForkTabRegistry.tabAccess). */
@FeatureTab
object InboxTab : NavigationItem {
    override val selectedIcon: ImageVector get() = AppIcons.InboxFilled
    override val icon: ImageVector get() = AppIcons.InboxOutlined
    override val labelRes: StringResource get() = Res.string.feature_checkerinbox_tab
    override val contentDescriptionRes: StringResource get() = Res.string.feature_checkerinbox_tab
```

</details>

- `val selectedIcon: ImageVector` — The resource ID for the icon representing the tab when it is selected.
- `val icon: ImageVector` — Resource id for the icon representing the tab.
- `val labelRes: StringResource` — Resource id for the label describing the tab.
- `val contentDescriptionRes: StringResource` — Resource id for the content description describing the tab.
- `val graphRoute: String` — Route of the tab's graph.
- `val startDestinationRoute: String` — Route of the tab's start destination.
- `val testTag: String` — The test tag of the tab.
- `val inlineTab: Boolean get() = true` — Whether this tab renders INLINE inside the navbar scaffold — its content swaps within the inner NavHost so the bottom bar stays visible and the tab keeps its own back stack (exactly like the backbone Home/Profile tabs) — versus a FULL-SCREEN destination pushed on the outer authenticated graph (the bottom bar is hidden; e.g. an immersive focus-timer that declares `bottom_navigation_visible: false`). Default `true` (inline). A full-screen tab overrides to `false`. An inline extra tab (beyond Home/Profile) MUST also register its start destination via `ForkTabRegistry.extraInlineTabDestinations` so the inner NavHost can host it; otherwise the tab has nothing to render inline.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/navigation/NavigationRoutes.kt`

```kotlin
fun <T : Any> T.toObjectNavigationRoute(): String = this::class.toObjectKClassNavigationRoute()
```
The navigation route string for a `@Serializable` route object.

```kotlin
fun <T : Any> KClass<T>.toObjectKClassNavigationRoute(): String = this.serializer().descriptor.serialName
```
The route string for a route object's `KClass` — its serial name.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/portfolio/PortfolioCard.kt`

```kotlin
fun portfolioColumns(maxWidth: Dp): Int = when
```
One column on a phone, two from 600dp, three from 840dp — the window size classes.

```kotlin
fun PortfolioCard(
```
The card all three lists share: a leading tile, the name with its status pill, the account line, then whatever detail rows the list adds. The whole card is the tap target.

<details><summary>Used in the template — <code>feature/center/src/commonMain/kotlin/kpt/feature/center/list/CenterListScreen.kt:299</code></summary>

```kotlin
    highlight: String = "",
) {
    PortfolioCard(
        title = center.name ?: stringResource(Res.string.feature_center_unnamed),
        status = center.recordStatus,
        serverStatusLabel = center.status?.value,
        accountLine = listOfNotNull("#${center.accountNo.orEmpty()}", center.externalId).joinToString(" · "),
```

</details>

```kotlin
fun StatusPill(status: RecordStatus, serverLabel: String?, modifier: Modifier = Modifier)
```
Status as a word in a tinted pill — never colour alone. `serverLabel` names an `RecordStatus.Other` state.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/CollectParts.kt:38</code></summary>

```kotlin
/** A status pill: `px-3 py-1 rounded-full label-md`. */
@Composable
internal fun StatusPill(text: String, container: Color, content: Color, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = content,
```

</details>

```kotlin
fun statusLabel(status: RecordStatus, serverLabel: String?): String = when (status)
```
The localized word for `status`; an unknown state keeps the server's label.

```kotlin
fun StatusFilterRow(
```
All · Active · Pending · Closed with counts. Single-select; `counts` null while loading hides the numbers.

<details><summary>Used in the template — <code>feature/center/src/commonMain/kotlin/kpt/feature/center/list/CenterListScreen.kt:255</code></summary>

```kotlin
private fun ListHeader(ui: CenterListState, view: CenterListView, onAction: (CenterListAction) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm)) {
        StatusFilterRow(
            selected = ui.status,
            counts = view.counts,
            onSelect = { onAction(CenterListAction.StatusSelected(it)) },
        )
```

</details>

```kotlin
fun MetaRow(modifier: Modifier = Modifier, content: @Composable () -> Unit)
```
One wrapping row of small icon + text items: officer, date, phone, center, office.

<details><summary>Used in the template — <code>feature/center/src/commonMain/kotlin/kpt/feature/center/list/CenterListScreen.kt:310</code></summary>

```kotlin
        highlight = highlight,
    ) {
        MetaRow {
            OfficerItem(center.staffName)
            RecordDateItem(recordDateOf(center.activationDate, center.timeline?.submittedOnDate, center.recordStatus))
            if (showOffice) center.officeName?.let { MetaItem(AppIcons.Business, it) }
        }
```

</details>

```kotlin
fun MetaItem(
```
A small icon and its label, muted. `description` replaces the label for screen readers when given.

<details><summary>Used in the template — <code>feature/center/src/commonMain/kotlin/kpt/feature/center/list/CenterListScreen.kt:313</code></summary>

```kotlin
            OfficerItem(center.staffName)
            RecordDateItem(recordDateOf(center.activationDate, center.timeline?.submittedOnDate, center.recordStatus))
            if (showOffice) center.officeName?.let { MetaItem(AppIcons.Business, it) }
        }
    }
}
```

</details>

```kotlin
fun OfficerItem(staffName: String?)
```
The loan officer, first name first.

<details><summary>Used in the template — <code>feature/center/src/commonMain/kotlin/kpt/feature/center/list/CenterListScreen.kt:311</code></summary>

```kotlin
    ) {
        MetaRow {
            OfficerItem(center.staffName)
            RecordDateItem(recordDateOf(center.activationDate, center.timeline?.submittedOnDate, center.recordStatus))
            if (showOffice) center.officeName?.let { MetaItem(AppIcons.Business, it) }
        }
    }
```

</details>

```kotlin
fun RecordDateItem(date: RecordDate?)
```
"Active since …" or, for a record never activated, "Submitted …" in the pending tone.

<details><summary>Used in the template — <code>feature/center/src/commonMain/kotlin/kpt/feature/center/list/CenterListScreen.kt:312</code></summary>

```kotlin
        MetaRow {
            OfficerItem(center.staffName)
            RecordDateItem(recordDateOf(center.activationDate, center.timeline?.submittedOnDate, center.recordStatus))
            if (showOffice) center.officeName?.let { MetaItem(AppIcons.Business, it) }
        }
    }
}
```

</details>

```kotlin
fun InitialsAvatar(initials: String, modifier: Modifier = Modifier, status: RecordStatus = RecordStatus.Active)
```
A circular avatar with a person's initials, tinted amber while the record is pending.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/list/ClientListScreen.kt:316</code></summary>

```kotlin
                )
            } else {
                InitialsAvatar(
                    initialsOf(client.firstname, client.lastname, client.displayName),
                    status = client.recordStatus,
                )
            }
```

</details>

```kotlin
fun IconTile(
```
A rounded square holding an icon — groups, centers and business clients.

<details><summary>Used in the template — <code>feature/center/src/commonMain/kotlin/kpt/feature/center/list/CenterListScreen.kt:304</code></summary>

```kotlin
        serverStatusLabel = center.status?.value,
        accountLine = listOfNotNull("#${center.accountNo.orEmpty()}", center.externalId).joinToString(" · "),
        leading = { IconTile(AppIcons.LocationOn) },
        onClick = onClick,
        modifier = modifier.testTag(CenterListTestTags.ROW),
        synced = center.sync,
        highlight = highlight,
```

</details>

```kotlin
fun OfflineListBanner(modifier: Modifier = Modifier)
```
The tertiary strip shown above a list rendered from the saved copy.

<details><summary>Used in the template — <code>feature/center/src/commonMain/kotlin/kpt/feature/center/list/CenterListScreen.kt:142</code></summary>

```kotlin
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!isOnline) Box(Modifier.testTag(CenterListTestTags.OFFLINE)) { OfflineListBanner() }
            // No TopAppBar: Centers is a TAB ROOT and the dashboard shell draws one bar above every
            // tab root. Only the pill search stays pinned; the chips and the summary line are the
            // first item of the list's own scroll, and sort + office live in a bottom sheet.
            if (rows !is ScreenState.Empty) {
```

</details>

```kotlin
val PortfolioCardShape = RoundedCornerShape(16.dp)
```
The list card's shape — 16dp corners, shared with the skeleton so loading matches content.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/portfolio/PortfolioStates.kt:77</code></summary>

```kotlin
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = PortfolioCardShape,
        colors = CardDefaults.cardColors(containerColor = KptTheme.colorScheme.surfaceContainer),
    ) {
        Row(
            modifier = Modifier.padding(KptTheme.spacing.md),
```

</details>

```kotlin
fun highlightMatch(text: String, query: String, color: Color): AnnotatedString = buildAnnotatedString
```
`text` with every case-insensitive occurrence of `query` in bold `color` — the search match on a card name ("Dulce **Maria** Garcia"). A blank query returns the text unstyled.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/portfolio/PortfolioFilters.kt`

```kotlin
fun PortfolioSearchBar(
```
The pinned pill search: search icon, the query, a clear button once typed, and the sort-and-filter button with a badge counting the filters in force (sort + offices).

<details><summary>Used in the template — <code>feature/center/src/commonMain/kotlin/kpt/feature/center/list/CenterListScreen.kt:152</code></summary>

```kotlin
                        .testTag(CenterListTestTags.SEARCH),
                ) {
                    PortfolioSearchBar(
                        query = ui.query,
                        onQueryChange = { onAction(CenterListAction.QueryChanged(it)) },
                        activeFilters = ui.activeFilters,
                        onOpenFilters = { onAction(CenterListAction.FilterVisibilityToggled) },
```

</details>

```kotlin
fun ActiveOfficeChips(offices: Set<String>, onRemove: (String) -> Unit, modifier: Modifier = Modifier)
```
One removable chip per office in force — "Office: CENTRAL ✕". Draws nothing when none are.

<details><summary>Used in the template — <code>feature/center/src/commonMain/kotlin/kpt/feature/center/list/CenterListScreen.kt:260</code></summary>

```kotlin
            onSelect = { onAction(CenterListAction.StatusSelected(it)) },
        )
        ActiveOfficeChips(ui.selectedOffices, onRemove = { onAction(CenterListAction.OfficeFilterToggled(it)) })
        SummaryLine(
            count = { ResultCount(ui, view) },
            sortLabel = ui.sort?.let { stringResource(it.labelRes()) },
            onSortClick = { onAction(CenterListAction.FilterVisibilityToggled) },
```

</details>

```kotlin
fun SummaryLine(
```
"42 of 100 clients" on the left, "Sort: Activation date ▾" on the right; the sort opens the sheet. A null `sortLabel` reads "Sort: Default order".

<details><summary>Used in the template — <code>feature/center/src/commonMain/kotlin/kpt/feature/center/list/CenterListScreen.kt:261</code></summary>

```kotlin
        )
        ActiveOfficeChips(ui.selectedOffices, onRemove = { onAction(CenterListAction.OfficeFilterToggled(it)) })
        SummaryLine(
            count = { ResultCount(ui, view) },
            sortLabel = ui.sort?.let { stringResource(it.labelRes()) },
            onSortClick = { onAction(CenterListAction.FilterVisibilityToggled) },
        )
```

</details>

```kotlin
fun SortFilterSheet(
```
Sort and office in one bottom sheet. Choices apply as they are tapped, so `showCount` ("42 clients") is always the live result; Show closes the sheet, Reset clears sort and offices.

<details><summary>Used in the template — <code>feature/center/src/commonMain/kotlin/kpt/feature/center/list/CenterListScreen.kt:219</code></summary>

```kotlin
@Composable
private fun FilterSheet(ui: CenterListState, view: CenterListView, onAction: (CenterListAction) -> Unit) {
    SortFilterSheet(
        sortOptions = CenterSort.entries.map { stringResource(it.labelRes()) },
        selectedSort = ui.sort?.ordinal ?: -1,
        onSortSelected = { onAction(CenterListAction.SortChanged(CenterSort.entries.getOrNull(it))) },
        // Derived from the loaded rows, never a second fetch.
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/portfolio/PortfolioGrid.kt`

```kotlin
fun <T> PortfolioGrid(
```
The cards of a client / group / center list, 1 / 2 / 3 columns by width, with `header` (status chips, the open filter panel, the result count) as the first, full-width item of the SAME scroll. The header scrolls away with the cards.

<details><summary>Used in the template — <code>feature/center/src/commonMain/kotlin/kpt/feature/center/list/CenterListScreen.kt:177</code></summary>

```kotlin
                modifier = Modifier.fillMaxSize().testTag(CenterListTestTags.REFRESH),
            ) { loaded, _ ->
                PortfolioGrid(
                    items = loaded.rows,
                    key = { it.id ?: it.hashCode() },
                    modifier = Modifier.testTag(CenterListTestTags.GRID),
                    header = {
```

</details>

```kotlin
val FAB_CLEARANCE: Dp = 96.dp
```
Room under the last card so the extended Create FAB never covers it.

<details><summary>Used in the template — <code>feature/documents/src/commonMain/kotlin/kpt/feature/documents/list/DocumentListScreen.kt:286</code></summary>

```kotlin
                top = KptTheme.spacing.md,
                end = KptTheme.spacing.md,
                bottom = FAB_CLEARANCE,
            ),
            horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(if (preferences.grid) KptTheme.spacing.md else 0.dp),
            modifier = Modifier
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/portfolio/PortfolioRecord.kt`

```kotlin
enum class RecordStatus
```
A record's lifecycle state, read from its Fineract status code.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/directory/DirectoryViewModel.kt:139</code></summary>

```kotlin
    val name: String,
    /** Lifecycle state for the status indicator and the avatar tint. */
    val status: RecordStatus,
    /** The server's own status label, shown only for [RecordStatus.Other]. */
    val statusLabel: String?,
    /** The muted "account · office" caption line. */
    val subtitle: String,
```

</details>

```kotlin
fun recordStatusOf(code: String?): RecordStatus = when (code?.substringAfterLast('.')?.lowercase())
```
Reads the state from a Fineract status code; groups use `clientStatusType.*`, centers `groupingStatusType.*`.

```kotlin
enum class StatusFilter
```
The status chip row. Closed covers every end state; `RecordStatus.Other` shows only under All.

<details><summary>Used in the template — <code>feature/center/src/commonMain/kotlin/kpt/feature/center/list/CenterListViewModel.kt:104</code></summary>

```kotlin
            CenterListAction.FiltersCleared ->
                mutableStateFlow.value = state.copy(
                    status = StatusFilter.All,
                    selectedOffices = emptySet(),
                    query = "",
                )
```

</details>

```kotlin
fun <T> statusCounts(rows: List<T>, status: (T) -> RecordStatus): Map<StatusFilter, Int> =
```
How many `rows` each chip would show. Pass rows already narrowed by search and office, never by status.

```kotlin
fun flipStaffName(staffName: String?): String?
```
"Zepeda, Irving" → "Irving Zepeda"; a name without a comma is shown as sent; blank → null.

```kotlin
sealed interface RecordDate
```
The card's date line: when the record became active, or when it was submitted if it never did.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/portfolio/PortfolioCard.kt:300</code></summary>

```kotlin
/** "Active since …" or, for a record never activated, "Submitted …" in the pending tone. */
@Composable
fun RecordDateItem(date: RecordDate?) {
    when (date) {
        is RecordDate.ActiveSince -> MetaItem(
            AppIcons.Calendar,
            stringResource(Res.string.core_ui_record_active_since, date.date),
```

</details>

```kotlin
fun recordDateOf(
```
The activation date when there is one, else the submitted date, else null (no date line).

```kotlin
fun activationSortKey(activationDate: List<Int?>?): Int =
```
Sort key for "Activation date, newest first": pending records (no date) sort last.

```kotlin
fun initialsOf(firstname: String?, lastname: String?, displayName: String?): String
```
Two letters for the avatar: first letter of the first name and of the last name, else of the first two words.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/portfolio/PortfolioStates.kt`

```kotlin
fun ListMessage(
```
A centred icon, title, one muted line and an optional button — the empty and filtered-empty states.

<details><summary>Used in the template — <code>feature/center/src/commonMain/kotlin/kpt/feature/center/list/CenterListScreen.kt:167</code></summary>

```kotlin
                loading = { SkeletonGrid(ui, onAction) },
                empty = {
                    ListMessage(
                        icon = AppIcons.LocationOn,
                        title = stringResource(Res.string.feature_center_empty_title),
                        body = stringResource(Res.string.feature_center_empty_body),
                        modifier = Modifier.testTag(CenterListTestTags.EMPTY),
```

</details>

```kotlin
fun SkeletonCard(modifier: Modifier = Modifier)
```
A card-shaped placeholder while the list loads: a circle, two bars and a pill.

<details><summary>Used in the template — <code>feature/center/src/commonMain/kotlin/kpt/feature/center/list/CenterListScreen.kt:283</code></summary>

```kotlin
            )
        },
    ) { SkeletonCard() }
}

/**
 * One center — everything on it comes from the list response, no per-row request. The tick marks a
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/portfolio/PortfolioTestTags.kt`

```kotlin
object PortfolioTestTags
```
Test tags shared by the client, group and center list cards.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/portfolio/PortfolioCard.kt:174</code></summary>

```kotlin
            .background(container)
            .padding(horizontal = KptTheme.spacing.sm, vertical = 2.dp)
            .testTag(PortfolioTestTags.STATUS_PILL),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs),
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(12.dp))
```

</details>

- `const val STATUS_ROW = "portfolio:status-row"` — The status chip row.
- `const val STATUS_CHIP = "portfolio:status-chip:"` — One status chip, suffixed with the filter name in lower case.
- `const val STATUS_PILL = "portfolio:status-pill"` — The status pill on a card.
- `const val OFFLINE_BANNER = "portfolio:offline-banner"` — The offline banner above a list.
- `const val SEARCH = "portfolio:search"` — The pill search field.
- `const val FILTER_BUTTON = "portfolio:filter-button"` — The sort-and-filter button inside the search pill.
- `const val SORT_BUTTON = "portfolio:sort-button"` — The "Sort: …" button on the summary line.
- `const val SHEET = "portfolio:sheet"` — The sort-and-filter bottom sheet.
- `const val SHEET_SHOW = "portfolio:sheet-show"` — The sheet's Show button.
- `const val SHEET_RESET = "portfolio:sheet-reset"` — The sheet's Reset button.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/scaffold/KptForkScaffold.kt`

```kotlin
fun KptScaffold(
```
App screen scaffold for a screen with a BACK affordance — the nav icon is always shown and `onNavigationIconClick` is required.

<details><summary>Used in the template — <code>feature/profile/src/commonMain/kotlin/kpt/feature/profile/ProfileScreen.kt:30</code></summary>

```kotlin
    profileBody: @Composable () -> Unit = {},
) {
    KptScaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag(TestTags.Profile.SCREEN),
    ) {
```

</details>

```kotlin
fun KptScaffold(
```
App screen scaffold whose back affordance is CONDITIONAL — pass `showNavigationIcon` when the same screen is reachable both as a tab root and as a pushed destination.

<details><summary>Used in the template — <code>feature/profile/src/commonMain/kotlin/kpt/feature/profile/ProfileScreen.kt:30</code></summary>

```kotlin
    profileBody: @Composable () -> Unit = {},
) {
    KptScaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag(TestTags.Profile.SCREEN),
    ) {
```

</details>

```kotlin
fun KptScaffold(
```
Fully slot-based scaffold: the caller supplies `topBar`, `bottomBar` and the FAB composables.

<details><summary>Used in the template — <code>feature/profile/src/commonMain/kotlin/kpt/feature/profile/ProfileScreen.kt:30</code></summary>

```kotlin
    profileBody: @Composable () -> Unit = {},
) {
    KptScaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag(TestTags.Profile.SCREEN),
    ) {
```

</details>

```kotlin
data class FloatingActionButtonContent(
```
Declarative FAB spec — icon, description and click — so a caller configures the FAB without passing a composable slot.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/address/ClientAddressScreen.kt:104</code></summary>

```kotlin
        // a real device, and it passed `contentDescription = null` so it was unlabelled too.
        floatingActionButtonContent = onAddAddress?.let {
            FloatingActionButtonContent(
                onClick = { viewModel.trySendAction(ClientAddressAction.ShowAddressForm) },
                contentColor = KptTheme.colorScheme.onPrimaryContainer,
                content = {
                    Icon(
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/scaffold/KptPullToRefreshState.kt`

```kotlin
data class KptPullToRefreshState(
```
Data class representing the pull-to-refresh state and behavior.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/scaffold/KptForkScaffold.kt:57</code></summary>

```kotlin
    containerColor: Color = KptTheme.colorScheme.background,
    floatingActionButtonContent: FloatingActionButtonContent? = null,
    pullToRefreshState: KptPullToRefreshState = rememberKptPullToRefreshState(),
    contentWindowInsets: WindowInsets = ScaffoldDefaults
        .contentWindowInsets
//        .union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Horizontal),
```

</details>

```kotlin
fun rememberKptPullToRefreshState(
```
Remembers and returns a `KptPullToRefreshState` instance.

```kotlin
fun rememberKptPullToRefreshState(
```
Bridge: derive a `KptPullToRefreshState` from a `PagingScreenStream` so `KptScaffold` / `KptRootScaffold` can drive pull-to-refresh on paginated screens without the consumer wiring isRefreshing/onRefresh manually.

<details><summary>Example</summary>

```kotlin
KptScaffold(
    pullToRefreshState = rememberKptPullToRefreshState(viewModel.pagingStream),
    ...
) { ... }
// and disable PagingScreenContent's built-in pull-to-refresh:
PagingScreenContent(
    pagingStream = viewModel.pagingStream,
    onRetry = viewModel::onRetry,
    enablePullToRefresh = false,   // scaffold owns the gesture
) { items(coins) { ... } }
```

</details>

```kotlin
fun <T> rememberKptPullToRefreshState(
```
Bridge for non-paginated single-key screens driven by `ScreenDataStream`. Use with `KptScaffold` for detail pages that benefit from pull-to-refresh.

<details><summary>Example</summary>

```kotlin
KptScaffold(
    pullToRefreshState = rememberKptPullToRefreshState(
        stream = viewModel.stream,
        currentState = uiState,  // your collectAsStateWithLifecycle value
    ),
    ...
) { ... }
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/util/AppPasswordChecker.kt`

```kotlin
object PasswordChecker
```
Password strength checks.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/utils/PasswordChecker.kt:20</code></summary>

```kotlin
 * Pure and platform-free, so the same verdict drives the indicator and any validation.
 */
object PasswordChecker {
    private const val MIN_PASSWORD_LENGTH = 8
    private const val STRONG_PASSWORD_LENGTH = 12
    private const val MIN_ENTROPY_BITS = 60.0
    private const val MAX_PASSWORD_LENGTH = 128
```

</details>

- `fun getPasswordStrengthResult(password: String): PasswordStrengthResult` — The password's strength, or an error when it is empty or too long.
- `val result = getPasswordStrength(password)`
- `val length = password.length`
- `val hasUpperCase = password.any { it.isUpperCase() }`
- `val hasLowerCase = password.any { it.isLowerCase() }`
- `val hasNumbers = password.any { it.isDigit() }`
- `val hasSymbols = password.any { !it.isLetterOrDigit() }`
- `val numTypesPresent =`
- `val entropyBits = calculateEntropy(password)`
- `val charPool = 26 + 26 + 10 + 33 // lowercase + uppercase + digits + symbols`
- `fun getPasswordFeedback(password: String): List<String>` — Hints for strengthening the password.
- `val feedback = mutableListOf<String>()`

```kotlin
sealed class PasswordStrengthResult
```
Result of a strength check.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/utils/PasswordChecker.kt:34</code></summary>

```kotlin
     */
    @Suppress("ReturnCount")
    fun getPasswordStrengthResult(password: String): PasswordStrengthResult {
        when {
            password.isEmpty() -> return PasswordStrengthResult.Error("Password cannot be empty.")
            password.length > MAX_PASSWORD_LENGTH -> {
                return PasswordStrengthResult.Error(
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/util/BackgroundEvent.kt`

```kotlin
interface BackgroundEvent
```
Almost all the events in the app involve navigation or toasts. To prevent accidentally navigating to the same view twice, by default, events are ignored if the view is not currently resumed.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/util/EventsEffect.kt:37</code></summary>

```kotlin
        eventFlow
            .filter {
                it is BackgroundEvent ||
                    lifecycleOwner.currentState.isAtLeast(Lifecycle.State.RESUMED)
            }
            .onEach { handler.invoke(it) }
            .launchIn(this)
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/util/BaseViewModel.kt`

```kotlin
abstract class BaseViewModel<S, E, A>(
```
A base `ViewModel` that helps enforce the unidirectional data flow pattern and associated responsibilities of a typical ViewModel: - Maintaining and emitting a current state (of type `S`) with the given `initialState`.

<details><summary>Used in the template — <code>feature/about/src/commonMain/kotlin/kpt/feature/about/ui/AboutViewModel.kt:36</code></summary>

```kotlin
internal class AboutViewModel(
    config: AboutConfig = AboutConfig.fromBuild(),
) : BaseViewModel<AboutState, AboutEvent, AboutAction>(AboutState.of(config)) {

    override fun handleAction(action: AboutAction) {
        when (action) {
            AboutAction.NavigateBack -> sendEvent(AboutEvent.NavigateBack)
```

</details>

- `val stateFlow: StateFlow<S> = mutableStateFlow.asStateFlow()` — A `StateFlow` representing state updates.
- `val eventFlow: Flow<E> = eventChannel.receiveAsFlow()` — A `Flow` of one-shot events. These may be received and consumed by only a single consumer. Any additional consumers will receive no events.
- `val actionChannel: SendChannel<A> = internalActionChannel` — A `SendChannel` for sending actions to the ViewModel for processing.
- `fun trySendAction(action: A)` — Convenience method for sending an action to the `actionChannel`.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/util/DeviceLocation.kt`

```kotlin
expect fun rememberLastKnownLocation(): GeoPoint?
```
Where the phone last knew it was, without asking for a fix: null when location permission was not granted (it is asked during onboarding), when the platform has no reading yet, or on a platform without one. Never prompts.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/util/DevicePreview.kt`

```kotlin
annotation class DevicePreview
```
Multipreview annotation that represents various device sizes. Add this annotation to a composable to render various devices.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/util/EventsEffect.kt`

```kotlin
fun <E> EventsEffect(
```
Convenience method for observing event flow from `BaseViewModel`. By default, events will only be consumed when the associated screen is resumed, to avoid bugs like duplicate navigation calls.

<details><summary>Used in the template — <code>feature/about/src/commonMain/kotlin/kpt/feature/about/ui/AboutScreen.kt:94</code></summary>

```kotlin
    // core-BASE's ShareUtils — the one MainActivity wires with `setActivityProvider`. core/ui has a
    // look-alike copy that nothing wires; calling it threw on the first tap (device, 2026-10-24).
    EventsEffect(viewModel.eventFlow) { event ->
        when (event) {
            AboutEvent.NavigateBack -> onNavigateBack()
            AboutEvent.OpenAppInfo -> ShareUtils.openAppInfo()
            is AboutEvent.OpenUrl -> ShareUtils.openUrl(event.url)
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/util/ImageToByteArray.kt`

```kotlin
fun imageToByteArray(image: String?): ByteArray?
```
Decodes a base64 image (with or without a `data:` prefix) and resizes it; null when it cannot be decoded.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/util/ImageUtil.kt`

```kotlin
expect object ImageUtil
```
Image resizing for uploads.

<details><summary>Used in the template — <code>core/ui/src/androidMain/kotlin/kpt/core/ui/util/ImageUtil.android.kt:21</code></summary>

```kotlin

/** Image resizing with Android's `BitmapFactory`. */
actual object ImageUtil {
    /** Widest an image is scaled to, in pixels. */
    actual val DEFAULT_MAX_WIDTH: Float = 816f

    /** Tallest an image is scaled to, in pixels. */
```

</details>

- `val DEFAULT_MAX_WIDTH: Float` — Widest an image is scaled to, in pixels.
- `val DEFAULT_MAX_HEIGHT: Float` — Tallest an image is scaled to, in pixels.
- `fun compressImage(` — Scales the image down to fit `maxWidth` × `maxHeight` and re-encodes it.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/util/LottieConstants.kt`

```kotlin
object LottieConstants
```
Paths of the bundled Lottie animations.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/components/AppProgressIndicator.kt:48</code></summary>

```kotlin
    val composition by rememberLottieComposition {
        LottieCompositionSpec.JsonString(
            Res.readBytes(LottieConstants.LOADING_ANIMATION).decodeToString(),
        )
    }
    val progress by animateLottieCompositionAsState(
        composition,
```

</details>

- `const val LOADING_ANIMATION = "files/loading_animation.json"` — The loading animation.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/util/MultipartRequestBody.kt`

```kotlin
fun multipartRequestBody(
```
Multipart form body carrying `file`, plus a description when given.

```kotlin
fun documentUpload(
```
What the officer picked, as a `DocumentUpload` — the document write path's input. The multipart encoding lives in `core/network` now; the UI only names the file it chose.

```kotlin
fun getMimeTypeFromPlatformFile(extension: String): String
```
MIME type for a file extension.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/util/ShareUtils.kt`

```kotlin
expect object ShareUtils
```
Platform share, dial, mail and browser actions.

<details><summary>Used in the template — <code>feature/about/src/commonMain/kotlin/kpt/feature/about/ui/AboutScreen.kt:97</code></summary>

```kotlin
        when (event) {
            AboutEvent.NavigateBack -> onNavigateBack()
            AboutEvent.OpenAppInfo -> ShareUtils.openAppInfo()
            is AboutEvent.OpenUrl -> ShareUtils.openUrl(event.url)
        }
    }
```

</details>

- `fun shareText(text: String)` — Shares `text` through the platform share sheet.
- `suspend fun shareImage(title: String, image: ImageBitmap)` — Shares an image through the platform share sheet, or saves it where there is none.
- `suspend fun shareImage(title: String, byte: ByteArray)` — Shares an image through the platform share sheet, or saves it where there is none.
- `fun openAppInfo()` — Opens this app's page in the system settings.
- `fun shareApp()` — Shares a link to this app's store listing.
- `fun callHelpline()` — Opens the dialler on the support helpline.
- `fun mailHelpline()` — Opens a mail draft to support.
- `fun openUrl(url: String)` — Opens `url` in the browser.
- `fun ossLicensesMenuActivity()` — Opens the open-source licences screen.
- `fun restartApplication()` — Restarts the app.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/util/TestTagsAsResourceIds.kt`

```kotlin
expect fun Modifier.exposeTestTagsAsResourceIds(): Modifier
```
Expose every `Modifier.testTag` below this node as an Android resource id, so device-level tools (Maestro `id:` selectors, UI Automator) can find them.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/util/TextFieldsValidator.kt`

```kotlin
object TextFieldsValidator
```
Validators for form text fields; each returns the error message, or null when the input is valid.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/collateral/ClientCollateralViewModel.kt:131</code></summary>

```kotlin

    private fun save(collateralId: Int) {
        val quantityError = TextFieldsValidator.numberValidator(state.quantity)
        if (quantityError != null) {
            mutableStateFlow.value = state.copy(quantityError = quantityError)
            return
        }
```

</details>

- `fun numberValidator(input: String): StringResource?` — Requires a whole number greater than zero.

### `core/ui/src/commonMain/kotlin/kpt/core/ui/util/TextUtil.kt`

```kotlin
data class TextUtil(
```
Text with an optional style and colour.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/details/ClientDetailsScreen.kt:368</code></summary>

```kotlin
                    imageVector = item.icon,
                    leftValues = listOf(
                        TextUtil(
                            text = stringResource(item.subTitle),
                            style = AppTypography.bodySmall,
                            color = KptTheme.colorScheme.secondary,
                        ),
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/util/ToDateFromList.kt`

```kotlin
fun List<Int?>?.toDateString(): String
```
Formats a Fineract `[year, month, day]` date as `dd-MM-yyyy`; empty when it is incomplete.

<details><summary>Used in the template — <code>feature/about/src/commonMain/kotlin/kpt/feature/about/ui/AboutScreen.kt:217</code></summary>

```kotlin

@Composable
private fun LinkSection(title: String, links: List<AboutLink>, onAction: (AboutAction) -> Unit) {
    Column(modifier = Modifier.padding(horizontal = KptTheme.spacing.md)) {
        Text(
            text = title,
            style = KptTheme.typography.titleSmall,
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/utils/PasswordChecker.kt`

```kotlin
object PasswordChecker
```
Scores a password against the app's rules and explains what is missing. Pure and platform-free, so the same verdict drives the indicator and any validation.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/util/AppPasswordChecker.kt:17</code></summary>

```kotlin

/** Password strength checks. */
object PasswordChecker {
    private const val MIN_PASSWORD_LENGTH = 8
    private const val STRONG_PASSWORD_LENGTH = 12
    private const val MIN_ENTROPY_BITS = 60.0
    private const val MAX_PASSWORD_LENGTH = 128
```

</details>

- `fun getPasswordStrengthResult(password: String): PasswordStrengthResult` — Validates then scores a password. Returns an error for empty or over-length input rather than a band, because neither has a meaningful strength.
- `val result = getPasswordStrength(password)`
- `fun getPasswordStrength(password: String): PasswordStrength` — Scores a password into a band from character-class variety, length and entropy.
- `val length = password.length`
- `val hasUpperCase = password.any { it.isUpperCase() }`
- `val hasLowerCase = password.any { it.isLowerCase() }`
- `val hasNumbers = password.any { it.isDigit() }`
- `val hasSymbols = password.any { !it.isLetterOrDigit() }`
- `val numTypesPresent =`
- `val entropyBits = calculateEntropy(password)`
- `val charPool = 26 + 26 + 10 + 33 // lowercase + uppercase + digits + symbols`
- `fun getPasswordFeedback(password: String): List<String>` — The unmet requirements, as user-facing sentences — what to fix, not just that it is weak. Empty when the password satisfies every rule.
- `val feedback = mutableListOf<String>()`

```kotlin
sealed class PasswordStrengthResult
```
The verdict: a strength band plus the unmet requirements, so the UI can say WHAT to fix rather than only that it is weak.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/util/AppPasswordChecker.kt:24</code></summary>

```kotlin

    /** The password's strength, or an error when it is empty or too long. */
    fun getPasswordStrengthResult(password: String): PasswordStrengthResult {
        return when {
            password.isEmpty() -> PasswordStrengthResult.Error("Password cannot be empty.")
            password.length > MAX_PASSWORD_LENGTH -> {
                PasswordStrengthResult.Error(
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/utils/PasswordStrength.kt`

```kotlin
enum class PasswordStrength
```
Password strength bands used by `PasswordChecker`.

<details><summary>Used in the template — <code>core/ui/src/commonMain/kotlin/kpt/core/ui/util/AppPasswordChecker.kt:34</code></summary>

```kotlin

            else -> {
                val result = getPasswordStrength(password)
                PasswordStrengthResult.Success(result)
            }
        }
    }
```

</details>

### `core/ui/src/commonMain/kotlin/kpt/core/ui/utils/PasswordStrengthExtensions.kt`

```kotlin
fun Int.toPasswordStrengthOrNull(): PasswordStrength? = when (this)
```
Converts the given `Int` to a `PasswordStrength`. A `null` value is returned if this value is not in the [0, 4] range.

```kotlin
fun PasswordStrength.toInt(): Int = when (this)
```
Converts the given `PasswordStrength` to an `Int`.

---

_44 type(s), 255 function(s)/property(ies); 274 carry KDoc at source; 3 authored example(s); 145 live call site(s)._
<!-- api-docs:end -->
