# `core/data`

> **Layer:** core — fork-owned; a codegen target
> **Corpus surface:** `CORE_DATA.md`
> **Measured:** 240 Kotlin files, 47 test files

## Codegen contracts owned here

| annotation | processor | generates |
|---|---|---|
| `@RepositoryBinding` | `data-ksp` | di/GeneratedRepositoryBindings |
| `@DataProvider` | `data-ksp` | di/GeneratedRepositoryBindings, config/AppOutboxQualifiers |
| `@FromStore` | `data-ksp` |  |
| `@FromQualifier` | `data-ksp` |  |

Declared in [`../../CONTRACT.yaml`](../../CONTRACT.yaml); that file is the machine-verified SoT and this table is its human projection.

**Defines annotations:** `@ExperimentalDataTestingApi`

## Principal types

`AccessControl`, `AccessControlImpl`, `AccountRepository`, `AccountRepositoryImpl`, `AccountStores`, `AppLockController`, `AppLockGate`, `AppLockRepository`, `AuthCommandRepository`, `AuthCommandRepositoryImpl`, `BiometricHooks`, `BiometricMethod`, `BiometricOutcome`, `BiometricUnlock`  …and 144 more

<!-- scaffold:end -->

## Notes

_Authored prose below this marker is preserved by the scaffolder._

**What this module is for.** The repository is the ONLY seam a ViewModel talks to. Each repository
owns one or more `Store`s from `core/store` and turns them into `ScreenDataStream<T>`s
(`store.asScreenStream(key, cacheKey = AppCacheKeys.X.LIST, scope, fetchPolicy)`, or
`asPagingScreenStream` for infinite lists); writes go THROUGH the store (`MutationGateway` /
`store.write`, the offline `MutableStore`'s write) — never a DAO write, never a DAO read beside a
stream (`vm-stream-idiom.sh` VS-4). The `Impl` is annotated `@RepositoryBinding` and `data-ksp`
generates its Koin binding; `RepositoryModule` carries zero domain imports so a template sync can
replace it. Bookkeepers for two-way stores are `@DataProvider` functions here, not in `core/store`.

**The shape of a repository, by read:** whole-list → `fun xsStream(scope): ScreenDataStream<List<X>>`
(`LoanRepository.loansStream`) · single key → `fun xDetailStream(id, scope)` (`loanDetailStream`) ·
dynamic key → `fun xStream(keyFlow: Flow<K>, scope)` (`CurrencyRepository.rateHistoryStream`) ·
paged → `PagingScreenStream<X>` (`CryptoRepository.coinMarketsStream`) · policy switch →
`spotRateStream(online = …)` (`FetchPolicy.NETWORK_ONLY` vs `CACHE_ONLY`). A derived figure (a total,
a count) is NOT a repository function — the ViewModel derives it with `mapContent` on the stream so it
can never disagree with the list rendered beside it.

**What happens above it.** The ViewModel EXPOSES the stream (deriving with `mapContent` /
`combineContent` / `combineScreenStreams` / `switchScreenStream`) and the screen hands it to
`ScreenContent(stream = …)`; nothing is re-wrapped in a `StateFlow` (`vm-stream-idiom.sh` VS-1..3).
Walkthrough: [`core/store-implementation.md`](store-implementation.md) · contract: [`core/data/CONSUMPTION.md`](../../../../core/data/CONSUMPTION.md).

<!-- api-docs:begin module=core/data sha=767716a2bc945f5031745b655581b5b4de06bbbd -->
## API reference

_Generated from `core/data` at tree `767716a2bc94` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

### `core/data/src/commonMain/kotlin/kpt/core/data/access/AccessControl.kt`

```kotlin
interface AccessControl
```
The one place that decides what the signed-in user may see and do. It reads the permissions stored (encrypted) with the session at sign-in and answers yes/no per feature and action; nothing else in the app reads the permission list.

<details><summary>Used in the template — <code>feature/checkerinbox/src/commonMain/kotlin/kpt/feature/checkerinbox/ui/CheckerInboxViewModel.kt:56</code></summary>

```kotlin
    repository: CheckerInboxRepository,
    private val commands: CheckerInboxCommandRepository,
    private val accessControl: AccessControl,
) : BaseViewModel<CheckerInboxState, CheckerInboxEvent, CheckerInboxAction>(
    inboxStateFor(accessControl.access.value),
) {
```

</details>

- `val access: StateFlow<Access>` — What the current user may do. `Access.NONE` when nobody is signed in.

```kotlin
fun AccessControl.isAllowed(feature: AppFeature, action: UserAction, asChecker: Boolean = false): Boolean =
```
True when the current user may do `action` on `feature`.

```kotlin
fun AccessControl.isAllowed(entry: FlowEntry): Boolean = access.value.isAllowed(entry)
```
True when the current user may use `entry`.

```kotlin
fun AccessControl.canView(feature: AppFeature): Boolean = access.value.canView(feature)
```
True when the current user may see `feature`.

### `core/data/src/commonMain/kotlin/kpt/core/data/applock/AppLockController.kt`

```kotlin
sealed interface PasscodeCheck
```
The outcome of a passcode entered on the lock screen or in Change passcode.

<details><summary>Used in the template — <code>feature/applock/src/commonMain/kotlin/kpt/feature/applock/ui/AppLockViewModel.kt:148</code></summary>

```kotlin
    private fun check(entry: String, onCorrect: () -> Unit) {
        when (val result = repository.check(entry)) {
            PasscodeCheck.Correct -> {
                setDigits("")
                mutableStateFlow.value = state.copy(message = null)
                onCorrect()
            }
```

</details>

```kotlin
sealed interface BiometricOutcome
```
The outcome of a biometric unlock attempt.

<details><summary>Used in the template — <code>feature/applock/src/commonMain/kotlin/kpt/feature/applock/ui/AppLockViewModel.kt:173</code></summary>

```kotlin
    private fun unlockWithBiometric(reason: String) = viewModelScope.launch {
        when (biometric.authenticate(reason)) {
            BiometricOutcome.Success -> unlocked()
            // u_bio_fail: a refused biometric is an attempt, and the pad takes over.
            BiometricOutcome.Rejected -> mutableStateFlow.value = state.copy(step = LockStep.Passcode)
            // u_bio_cancel: dismissed or unavailable is not an attempt (FR-LOCK-07).
            BiometricOutcome.Cancelled, BiometricOutcome.Unavailable -> Unit
```

</details>

```kotlin
class BiometricHooks(
```
The platform's biometric facts the controller needs, resolved by the app shell (core/platform + the `core-base/security` authenticator) so neither the controller nor the feature touches a platform API.

<details><summary>Used in the template — <code>core/data/src/commonTest/kotlin/kpt/core/data/applock/AppLockControllerTest.kt:76</code></summary>

```kotlin
            store = prefs,
            policy = policy,
            biometric = BiometricHooks(BiometricMethod.FINGERPRINT, { false }, { false }, {}),
        )
    }

    private fun passcode(value: String) = SensitiveString.fromString(value)
```

</details>

```kotlin
class AppLockController(
```
The app lock's single seam over the TEMPLATE-MANAGED `core-base/security` primitives (feature appLock, business_logic `crud`): the `SecureVault` holds the passcode-wrapped data key, the `FailedAttemptTracker` keeps the persisted wrong-attempt ledger and runs the lockout ladder / wipe threshold, the `SecureAuthManager` is the one success entry (it resets the ledger and starts the security session), and the `SecureWiper` scrubs every credential buffer once the vault has seen it. This adapter translates their results into the UI's vocabulary and holds only the two non-secret prefs (`AppLockStore`: auto-lock timer + passcode length). Passcodes arrive as `SensitiveString`s and are closed here: nothing above this class keeps a credential after the check, and nothing in this class keeps one at all. `feature/applock` depends on THIS (a `core/` seam) for every vault operation; it reaches `core-base/security` directly only for the `SensitiveString` buffer type.

<details><summary>Used in the template — <code>core/data/src/commonTest/kotlin/kpt/core/data/applock/AppLockControllerTest.kt:69</code></summary>

```kotlin
        )
        val prefs = InMemoryAppLockStore()
        val controller = AppLockController(
            vault = vault,
            tracker = tracker,
            auth = SecureAuthManager(tracker, session, BiometricAuthenticator()),
            wiper = wiper,
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/applock/AppLockGate.kt`

```kotlin
enum class LockGate
```
What the app shell shows above everything else.

<details><summary>Used in the template — <code>feature/applock/src/commonMain/kotlin/kpt/feature/applock/AppLockHost.kt:72</code></summary>

```kotlin
    }
    LaunchedEffect(cover) {
        while (cover == LockGate.Open) {
            delay(IDLE_CHECK_MILLIS)
            gate.checkIdle()
        }
    }
```

</details>

```kotlin
class AppLockGate(
```
Decides when the app is covered by the lock (FR-LOCK-05): every cold start, more than 5 seconds in the background, or idle past the officer's timer — and the first-run sequence after a first sign-in (Get ready → Create a passcode).

<details><summary>Used in the template — <code>feature/applock/src/commonMain/kotlin/kpt/feature/applock/AppLockHost.kt:56</code></summary>

```kotlin
    content: @Composable () -> Unit,
) {
    val gate = koinInject<AppLockGate>()
    val cover by gate.state.collectAsStateWithLifecycle()

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, gate) {
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/applock/AppLockRepository.kt`

```kotlin
sealed interface PasscodeCheck
```
The outcome of a passcode entered on the lock screen or in Change passcode.

<details><summary>Used in the template — <code>feature/applock/src/commonMain/kotlin/kpt/feature/applock/ui/AppLockViewModel.kt:148</code></summary>

```kotlin
    private fun check(entry: String, onCorrect: () -> Unit) {
        when (val result = repository.check(entry)) {
            PasscodeCheck.Correct -> {
                setDigits("")
                mutableStateFlow.value = state.copy(message = null)
                onCorrect()
            }
```

</details>

```kotlin
class AppLockRepository(
```
The app lock's passcode, attempts and settings (feature appLock, business_logic `crud`).

<details><summary>Used in the template — <code>feature/applock/src/commonMain/kotlin/kpt/feature/applock/ui/AppLockViewModel.kt:42</code></summary>

```kotlin
class AppLockViewModel(
    mode: LockMode,
    private val repository: AppLockRepository,
    private val gate: AppLockGate,
    private val biometric: BiometricUnlock,
    private val auth: AuthCommandRepository,
    private val signOutNotice: SignOutNotice,
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/applock/BiometricUnlock.kt`

```kotlin
enum class BiometricMethod
```
The platform's biometric, which names the unlock button (appLock ui.yaml#unlock_button.label_by_platform).

<details><summary>Used in the template — <code>feature/applock/src/commonMain/kotlin/kpt/feature/applock/ui/AppLockPreviews.kt:82</code></summary>

```kotlin
@Preview(widthDp = 720, heightDp = 1024)
@Composable
internal fun AppLockLockedMediumPreview() = Frame(unlock.copy(method = BiometricMethod.TOUCH_ID), 720.dp, 1024.dp)

@Preview(widthDp = 1280, heightDp = 1024)
@Composable
internal fun AppLockLockedExpandedPreview() = Frame(unlock.copy(method = BiometricMethod.TOUCH_ID), 1280.dp, 1024.dp)
```

</details>

```kotlin
enum class BiometricOutcome
```
The end of one biometric prompt, as the app lock treats it.

<details><summary>Used in the template — <code>feature/applock/src/commonMain/kotlin/kpt/feature/applock/ui/AppLockViewModel.kt:173</code></summary>

```kotlin
    private fun unlockWithBiometric(reason: String) = viewModelScope.launch {
        when (biometric.authenticate(reason)) {
            BiometricOutcome.Success -> unlocked()
            // u_bio_fail: a refused biometric is an attempt, and the pad takes over.
            BiometricOutcome.Rejected -> mutableStateFlow.value = state.copy(step = LockStep.Passcode)
            // u_bio_cancel: dismissed or unavailable is not an attempt (FR-LOCK-07).
            BiometricOutcome.Cancelled, BiometricOutcome.Unavailable -> Unit
```

</details>

```kotlin
interface BiometricUnlock
```
The device biometric the app lock uses — the seam a test replaces.

<details><summary>Used in the template — <code>feature/applock/src/commonMain/kotlin/kpt/feature/applock/ui/AppLockViewModel.kt:44</code></summary>

```kotlin
    private val repository: AppLockRepository,
    private val gate: AppLockGate,
    private val biometric: BiometricUnlock,
    private val auth: AuthCommandRepository,
    private val signOutNotice: SignOutNotice,
    session: SessionRepository,
    serverConfig: ServerConfigRepository,
```

</details>

- `val method: BiometricMethod` — What the platform calls it.
- `fun isAvailable(): Boolean` — A biometric is enrolled and can be checked.
- `suspend fun authenticate(reason: String): BiometricOutcome` — Shows the system prompt with `reason`.
- `fun rememberEnrollment()` — Notes the enrolled biometrics when biometric unlock is turned on.
- `fun enrollmentChanged(): Boolean` — A fingerprint or face was added since `rememberEnrollment`.

```kotlin
class DeviceBiometricUnlock(private val authenticator: BiometricAuthenticator) : BiometricUnlock
```
`BiometricUnlock` over core-base/security's `BiometricAuthenticator`.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/di/ForkRepositoryModule.kt:73</code></summary>

```kotlin
        AppLockRepository(store = get<AppLockStore>(), hasher = PasscodeHasher(randomBytes = random::nextBytes))
    }
    single<BiometricUnlock> { DeviceBiometricUnlock(get<BiometricAuthenticator>()) }
    single { SignOutNotice() }
    single {
        val scope = get<CoroutineScope>()
        val user = get<ForkPreferencesRepository>().fineractUser
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/applock/PasscodeHasher.kt`

```kotlin
class PasscodeHasher(
```
Turns a passcode into a `PasscodeRecord`: a random salt and `iterations` rounds of HMAC-SHA256 keyed by it (MIFOSAC-718).

<details><summary>Used in the template — <code>feature/applock/src/commonTest/kotlin/kpt/feature/applock/ui/AppLockViewModelTest.kt:89</code></summary>

```kotlin
    private val repository = AppLockRepository(
        SettingsAppLockStore(plain, secure),
        PasscodeHasher(randomBytes = Random.Default::nextBytes, iterations = 2),
    )
    private val signedIn = MutableStateFlow(true)
    private val gate by lazy { AppLockGate(repository, signedIn, gateScope) }
    private val biometric = FakeBiometric()
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/applock/SignOutNotice.kt`

```kotlin
class SignOutNotice
```
Why the app lock signed the officer out, for sign-in to say so (FR-LOCK-04, signin `signed_out_notice`).

<details><summary>Used in the template — <code>feature/applock/src/commonMain/kotlin/kpt/feature/applock/ui/AppLockViewModel.kt:46</code></summary>

```kotlin
    private val biometric: BiometricUnlock,
    private val auth: AuthCommandRepository,
    private val signOutNotice: SignOutNotice,
    session: SessionRepository,
    serverConfig: ServerConfigRepository,
    dashboard: DashboardRepository,
) : BaseViewModel<AppLockState, AppLockEvent, AppLockAction>(
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/auth/AuthCommandRepository.kt`

```kotlin
interface AuthCommandRepository
```
Every auth write, as an explicit outcome.

<details><summary>Used in the template — <code>feature/applock/src/commonMain/kotlin/kpt/feature/applock/ui/AppLockViewModel.kt:45</code></summary>

```kotlin
    private val gate: AppLockGate,
    private val biometric: BiometricUnlock,
    private val auth: AuthCommandRepository,
    private val signOutNotice: SignOutNotice,
    session: SessionRepository,
    serverConfig: ServerConfigRepository,
    dashboard: DashboardRepository,
```

</details>

- `suspend fun authenticate(` — Sign in. On a granted sign-in the session is already persisted when this returns `Applied`.
- `suspend fun resumeStoredSession(): MutationResult<Unit>` — Mark the stored session unlocked again (after a biometric check).
- `suspend fun signOut(clearLocalData: Boolean): MutationResult<Unit>` — End the session. With `clearLocalData` false only the session goes — cached data and unsynced work stay for the next sign-in.
- `suspend fun changePassword(newPassword: String, repeatPassword: String): MutationResult<Unit>` — Change the signed-in user's own password, then sign in again with it so the stored session key (derived from the old password) is replaced and the next request is not a 401.

```kotlin
class PasswordChangedSignInFailed(cause: Throwable? = null) : Exception(
```
The password changed, but signing in with it failed; the session was ended (data kept).

<details><summary>Used in the template — <code>feature/profile/src/commonMain/kotlin/kpt/feature/profile/identity/ProfileViewModel.kt:157</code></summary>

```kotlin
                    sendEvent(ProfileEvent.PasswordChanged)
                }
                is MutationResult.Failed -> if (result.cause is PasswordChangedSignInFailed) {
                    // Signed out (data kept) — the root graph is already moving to sign-in.
                    updateState { copy(password = null) }
                } else {
                    updatePassword {
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/center/CenterCommandRepository.kt`

```kotlin
interface CenterCommandRepository
```
Every center write, as an explicit outcome.

<details><summary>Used in the template — <code>feature/activate/src/commonMain/kotlin/kpt/feature/activate/ui/ActivateViewModel.kt:57</code></summary>

```kotlin
internal class ActivateViewModel(
    private val clients: ClientCommandRepository,
    private val centers: CenterCommandRepository,
    private val groups: GroupCommandRepository,
    dashboard: DashboardRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel<ActivateState, ActivateEvent, ActivateAction>(
```

</details>

- `suspend fun activate2(` — Runs a Fineract `command` (close, activate, …) on a centre.
- `suspend fun saveCollectionSheet(` — Saves a centre's collection sheet.
- `suspend fun saveCollectionSheetAsync(` — Saves a centre's collection sheet through the endpoint that returns the raw response.
- `suspend fun createCenter(centerPayload: CenterPayload?): MutationResult<SaveResponse>` — Creates a centre.
- `suspend fun activateCenter(centerId: Int, activatePayload: ActivatePayload?): MutationResult<GenericResponse>` — Activates a centre.

### `core/data/src/commonMain/kotlin/kpt/core/data/center/CenterRepository.kt`

```kotlin
interface CenterRepository
```
Reads centres, their groups and accounts, from the cache and the server.

<details><summary>Used in the template — <code>feature/center/src/commonMain/kotlin/kpt/feature/center/detail/CenterDetailViewModel.kt:58</code></summary>

```kotlin
 */
internal class CenterDetailViewModel(
    centerRepository: CenterRepository,
    savedStateHandle: SavedStateHandle,
    private val recents: RecentRecordsRepository,
) : BaseViewModel<Unit, CenterDetailEvent, CenterDetailAction>(Unit) {
```

</details>

- `fun centersStream(scope: CoroutineScope): ScreenDataStream<List<Center>>` — Centers the officer services. Replaces the legacy CenterList + CenterDetails pair.
- `fun centerWithMeetingStream(centerId: Int, scope: CoroutineScope): ScreenDataStream<CenterWithAssociations>` — One center with its group members and collection-meeting calendar — the detail's meeting rows (next meeting, frequency) and activation date.
- `fun centreLocationStream(centerId: Int, scope: CoroutineScope): ScreenDataStream<List<CentreLocation>>` — The centre's saved meeting place (`centre_pinpoint_location`); empty when none is saved.
- `fun centerSummaryStream(centerId: Int, scope: CoroutineScope): ScreenDataStream<List<CenterInfo>>` — The center's summary counts (`runreports/GroupSummaryCounts`) — active clients, loans and borrowers, overdue loans. Its own stream: a role without report access (Fineract 403) fails this section only, never the center's details.
- `suspend fun collectionSheet(centerId: Long, payload: Payload): CollectionSheet?` — The center's collection sheet for the meeting `payload` selects. Fineract's `?command=generateCollectionSheet` is POST-shaped but a read; it was misfiled as a command. Network first; offline, the last sheet generated for that meeting.

### `core/data/src/commonMain/kotlin/kpt/core/data/charge/ChargeCommandRepository.kt`

```kotlin
interface ChargeCommandRepository
```
Every charge write, for any `ChargeResource`, as an explicit outcome.

<details><summary>Used in the template — <code>feature/charge/src/commonMain/kotlin/kpt/feature/charge/form/ChargeFormViewModel.kt:63</code></summary>

```kotlin
internal class ChargeFormViewModel(
    private val repository: ChargeRepository,
    private val commands: ChargeCommandRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel<ChargeFormState, ChargeFormEvent, ChargeFormAction>(
    ChargeFormState(
        resource = savedStateHandle.chargeResource(),
```

</details>

- `suspend fun createCharge(` — Levy a charge on a resource. `Unit`, not `HttpResponse`: the endpoint's Ktorfit signature returns a raw response, and a FEATURE cannot name a Ktor type.
- `suspend fun deleteCharge(resource: ChargeResource, resourceId: Int, chargeId: Int): MutationResult<Unit>` — Deletes one charge of a resource.
- `suspend fun updateCharge(` — Edit a levied charge. Only where `ChargeResource.canUpdate` — Fineract has no PUT for a client charge, so for `ChargeResource.CLIENT` the server refuses it and this reports `Failed`.

### `core/data/src/commonMain/kotlin/kpt/core/data/charge/ChargeRepository.kt`

```kotlin
interface ChargeRepository
```
Every charge READ, for any `ChargeResource` — the one surface `feature/charge` reads through.

<details><summary>Used in the template — <code>feature/charge/src/commonMain/kotlin/kpt/feature/charge/detail/ChargeDetailViewModel.kt:42</code></summary>

```kotlin
 */
internal class ChargeDetailViewModel(
    repository: ChargeRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel<Unit, ChargeDetailEvent, ChargeDetailAction>(Unit) {

    private val resource: ChargeResource = savedStateHandle.chargeResource()
```

</details>

- `fun chargesStream(` — Charges levied on one resource. An owner with no charges is an empty LIST (Content), so a caller maps it to Empty with `emptyIfContent` — and a deleted last charge leaves the screen.
- `suspend fun chargeTemplate(resource: ChargeResource, resourceId: Int): ChargeTemplate?` — Which charges the tenant allows on this resource, and their default amounts. A suspend one-shot: the add-charge form asks once when it opens. `null` on failure.
- `suspend fun charge(resource: ChargeResource, resourceId: Int, chargeId: Int): Charges?` — One charge as the server has it now — fetched through the store, so the table is updated first — falling back to the cached row offline. The edit form prefills from it; `null` when neither is available.

### `core/data/src/commonMain/kotlin/kpt/core/data/checkerinbox/CheckerInboxCommandRepository.kt`

```kotlin
interface CheckerInboxCommandRepository
```
Every checkerinbox write, as an explicit outcome.

<details><summary>Used in the template — <code>feature/checkerinbox/src/commonMain/kotlin/kpt/feature/checkerinbox/ui/CheckerInboxViewModel.kt:55</code></summary>

```kotlin
internal class CheckerInboxViewModel(
    repository: CheckerInboxRepository,
    private val commands: CheckerInboxCommandRepository,
    private val accessControl: AccessControl,
) : BaseViewModel<CheckerInboxState, CheckerInboxEvent, CheckerInboxAction>(
    inboxStateFor(accessControl.access.value),
) {
```

</details>

- `suspend fun approveCheckerEntry(auditId: Int): MutationResult<GenericResponse>` — Approves a maker-checker entry.
- `suspend fun rejectCheckerEntry(auditId: Int): MutationResult<GenericResponse>` — Rejects a maker-checker entry.
- `suspend fun deleteCheckerEntry(auditId: Int): MutationResult<GenericResponse>` — Deletes a maker-checker entry.

### `core/data/src/commonMain/kotlin/kpt/core/data/checkerinbox/CheckerInboxRepository.kt`

```kotlin
interface CheckerInboxRepository
```
Reads the maker-checker inbox and its filter template.

<details><summary>Used in the template — <code>feature/checkerinbox/src/commonMain/kotlin/kpt/feature/checkerinbox/ui/CheckerInboxViewModel.kt:54</code></summary>

```kotlin
 */
internal class CheckerInboxViewModel(
    repository: CheckerInboxRepository,
    private val commands: CheckerInboxCommandRepository,
    private val accessControl: AccessControl,
) : BaseViewModel<CheckerInboxState, CheckerInboxEvent, CheckerInboxAction>(
    inboxStateFor(accessControl.access.value),
```

</details>

- `fun checkerTasksStream(scope: CoroutineScope): ScreenDataStream<List<CheckerTask>>` — Maker-checker tasks awaiting this user's approval.
- `fun rescheduleRequestsStream(scope: CoroutineScope): ScreenDataStream<List<RescheduleLoansTask>>` — Loan reschedule requests awaiting approval. Deciding one is the loan's own reschedule screen.
- `suspend fun searchTemplate(): CheckerInboxSearchTemplate?` — The action and entity names the inbox can be filtered by; null when they could not be read.

### `core/data/src/commonMain/kotlin/kpt/core/data/client/ClientCommandRepository.kt`

```kotlin
interface ClientCommandRepository
```
Every client write, as an explicit outcome.

<details><summary>Used in the template — <code>feature/activate/src/commonMain/kotlin/kpt/feature/activate/ui/ActivateViewModel.kt:56</code></summary>

```kotlin
 */
internal class ActivateViewModel(
    private val clients: ClientCommandRepository,
    private val centers: CenterCommandRepository,
    private val groups: GroupCommandRepository,
    dashboard: DashboardRepository,
    savedStateHandle: SavedStateHandle,
```

</details>

- `suspend fun activate1(` — Runs a Fineract `command` (close, reject, withdraw, …) on a client.
- `suspend fun uploadClientImage(clientId: Int, image: DocumentUpload): MutationResult<Unit>` — The photo as bytes + name + MIME type; the multipart encoding is core/data's job, not the caller's.
- `suspend fun deleteClientImage(clientId: Int): MutationResult<Unit>` — Deletes the client's photo.
- `suspend fun createClient(clientPayload: ClientPayload?): MutationResult<Client>` — Creates a client.
- `suspend fun updateClient(clientId: Int, clientPayload: ClientPayload?): MutationResult<Client>` — Updates a client's details.
- `suspend fun addClientPinpointLocation(` — Adds a pinpoint location to a client.
- `suspend fun deleteClientPinpointLocation(` — Deletes a client's pinpoint location.
- `suspend fun updateClientPinpointLocation(` — Updates a client's pinpoint location.
- `suspend fun activateClient(clientId: Int, clientActivate: ActivatePayload?): MutationResult<GenericResponse>` — Activates a client.
- `suspend fun createClientAddress(` — Adds an address of one type to a client.
- `suspend fun assignStaff(clientId: Int, payload: AssignStaffRequest): MutationResult<Unit>` — Assigns a loan officer to a client.
- `suspend fun unassignStaff(clientId: Int, payload: AssignStaffRequest): MutationResult<Unit>` — Removes the client's loan officer.
- `suspend fun proposeTransfer(clientId: Int, payload: ProposeTransferRequest): MutationResult<Unit>` — Proposes transferring the client to another office.
- `suspend fun updateSavingsAccount(clientId: Int, payload: UpdateSavingsAccountRequest): MutationResult<Unit>` — Sets the client's default savings account.
  _…more members; read the file._

### `core/data/src/commonMain/kotlin/kpt/core/data/client/ClientRepository.kt`

```kotlin
interface ClientRepository
```
Reads clients and everything shown on them, from the cache and the server.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/addaddress/ClientAddAddressViewModel.kt:84</code></summary>

```kotlin
 */
internal class ClientAddAddressViewModel(
    repository: ClientRepository,
    private val commands: ClientCommandRepository,
    savedStateHandle: SavedStateHandle,
    drafts: FormDraftRepository,
) : BaseViewModel<ClientAddAddressState, ClientAddAddressEvent, ClientAddAddressAction>(
```

</details>

- `fun clientsStream(scope: CoroutineScope): ScreenDataStream<List<Client>>` — The officer's client roster.
- `fun clientStream(clientId: Int, scope: CoroutineScope): ScreenDataStream<Client>` — One client, by id — backs the detail screen.
- `fun clientAccountsStream(clientId: Int, scope: CoroutineScope): ScreenDataStream<ClientAccounts>` — A client's loan and savings accounts.
- `fun clientIdentifiersStream(clientId: Long, scope: CoroutineScope): ScreenDataStream<List<Identifier>>` — The client's identity documents (passport, national id, …). The STORE for this read already existed (`clientGetClientListIdentifiers`) and nothing exposed it — the identifiers screen could not be ported without this line.
- `fun clientIdentifierTemplateStream(clientId: Long, scope: CoroutineScope): ScreenDataStream<IdentifierTemplate>` — The document TYPES this client may be identified by. The store behind it (`@StoreProvider(id = "clientGetClientIdentifierTemplate")`) already existed and was unexposed — the add-identifier form is its first reader.
- `suspend fun clientImage(clientId: Int): String?` — The client's profile photo as the `data:image/...;base64,...` URL Fineract returns, or `null` when there isn't one.
- `fun clientAddressesStream(clientId: Int, scope: CoroutineScope): ScreenDataStream<List<ClientAddressEntity>>` — The client's postal addresses.
- `fun clientsTemplateStream(scope: CoroutineScope): ScreenDataStream<ClientsTemplate>` — The TENANT's client template — gender / client-type / classification / legal-form code values, and the tenant's configured data tables. NOT the same read as `clientTemplateStream`, which is per-client.
- `fun addressConfigurationStream(scope: CoroutineScope): ScreenDataStream<AddressConfiguration>` — Whether this tenant collects client ADDRESSES at all, and how. The store behind this (`@StoreProvider(id = "addressConfiguration")`) already existed and was unexposed — the create-client form is its first reader.
- `fun addressTemplateStream(scope: CoroutineScope): ScreenDataStream<AddressTemplate>` — The address template: address types and the fields each one takes.
- `fun pinpointLocationsStream(clientId: Int, scope: CoroutineScope): ScreenDataStream<List<ClientAddressResponse>>` — Where the officer has recorded this client — the pinpoint map/list.
- `fun clientCollateralStream(clientId: Int, scope: CoroutineScope): ScreenDataStream<List<CollateralItemResult>>` — Collateral the client has already pledged.
- `fun collateralItemsStream(scope: CoroutineScope): ScreenDataStream<List<CollateralItem>>` — The collateral TYPES the tenant offers — a catalog, not client data, which is why it is keyed `Unit` and shared across clients. Backs the type picker on the add-collateral form.
- `fun clientCloseTemplateStream(scope: CoroutineScope): ScreenDataStream<ClientCloseTemplateResponse>` — Closure reasons for the close-client form. Also a tenant-level catalog.
  _…more members; read the file._

### `core/data/src/commonMain/kotlin/kpt/core/data/collectionsheet/CollectionRunDataProviders.kt`

```kotlin
fun provideCollectionRunOutbox(dao: DraftDao): SubmitOutbox<CollectionRunDraft> = RoomSubmitOutbox(
```
Collection runs kept on the phone.

```kotlin
fun provideCollectionRunSyncer(
```
Sends kept runs through `CollectionSheetCommandRepository.submitRun` — the same call a live Save makes, which reads the server's sheet first and leaves out what was collected elsewhere since, so a late send never posts twice.

### `core/data/src/commonMain/kotlin/kpt/core/data/collectionsheet/CollectionRunException.kt`

```kotlin
sealed class CollectionRunException(message: String, cause: Throwable? = null) : Exception(message, cause)
```
Why a collection run did not reach Fineract.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/run/CollectionRunViewModel.kt:261</code></summary>

```kotlin
                    copy(saving = false, stage = RunStage.DONE, outcome = RunOutcome.SavedOnPhone)
                } else {
                    val reason = (s.error as? CollectionRunException.Rejected)?.cause?.message ?: s.error.message
                    copy(saving = false, rejection = reason.orEmpty())
                }
            }
        }
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/collectionsheet/CollectionSheetCommandRepository.kt`

```kotlin
interface CollectionSheetCommandRepository
```
Every collectionsheet write, as an explicit outcome.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/run/CollectionRunViewModel.kt:58</code></summary>

```kotlin
    args: RunArgs,
    private val sheets: CollectionSheetRepository,
    private val commands: CollectionSheetCommandRepository,
    private val outbox: SubmitOutbox<CollectionRunDraft>,
    accessControl: AccessControl,
    private val dashboard: DashboardRepository,
) : BaseViewModel<CollectionRunState, Nothing, CollectionRunAction>(
```

</details>

- `suspend fun saveIndividualCollectionSheet(` — `request` is the generate request the sheet came from: the save body carries no office or staff, so without it the saved sheet could not be found again to record the outcome against.
- `suspend fun submitProductiveSheet(` — Submits a centre's productive collection sheet.
- `suspend fun submitCollectionSheet(groupId: Int, payload: CollectionSheetPayload?): MutationResult<GenericResponse>` — Submits a group's collection sheet.
- `suspend fun submitRun(draft: CollectionRunDraft): CollectionRunResult` — Sends a collection run through the sheet it belongs to — the same call for a live Save and for a late send from the outbox.
- `fun visitsOn(date: String): Flow<List<RunRepayment>>` — What this phone has sent for `date` (`yyyy-MM-dd`): one entry per loan — what was posted, and amount 0 for people marked Not paid. Emits again after every send, so the Today list shows Collected / Partly at once.

### `core/data/src/commonMain/kotlin/kpt/core/data/collectionsheet/CollectionSheetRepository.kt`

```kotlin
interface CollectionSheetRepository
```
Reads collection sheets and the offices, officers and centres that select them.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/run/CollectionRunViewModel.kt:57</code></summary>

```kotlin
class CollectionRunViewModel(
    args: RunArgs,
    private val sheets: CollectionSheetRepository,
    private val commands: CollectionSheetCommandRepository,
    private val outbox: SubmitOutbox<CollectionRunDraft>,
    accessControl: AccessControl,
    private val dashboard: DashboardRepository,
```

</details>

- `fun centerDetailsStream(` — The centre sheet for one (office, staff, meeting date). A sheet is only meaningful for that triple, so all three are part of the address — a date change must re-fetch rather than serve the previous meeting's sheet.
- `fun individualCollectionSheetStream(` — The individual collection sheet for one (office, staff, date) request — network first, and offline the last sheet generated for it.
- `suspend fun individualCollectionSheet(request: RequestCollectionSheetPayload): IndividualCollectionSheet?` — Generates the individual collection sheet for `request`, or null when there is none.
- `suspend fun productiveSheet(centerId: Int, request: CollectionSheetRequestPayload): CollectionSheetResponse?` — Generates a centre's productive collection sheet, or null when there is none.
- `suspend fun groupCollectionSheet(groupId: Int, request: CollectionSheetRequestPayload): CollectionSheetResponse?` — Generates a group's collection sheet, or null when there is none.

### `core/data/src/commonMain/kotlin/kpt/core/data/dashboard/DashboardRepository.kt`

```kotlin
interface DashboardRepository
```
Home dashboard reads — each its own stream, so one failing card never blanks the rest.

<details><summary>Used in the template — <code>feature/activate/src/commonMain/kotlin/kpt/feature/activate/ui/ActivateViewModel.kt:59</code></summary>

```kotlin
    private val centers: CenterCommandRepository,
    private val groups: GroupCommandRepository,
    dashboard: DashboardRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel<ActivateState, ActivateEvent, ActivateAction>(
    ActivateState(
        id = savedStateHandle.get<Int>(ID_KEY) ?: -1,
```

</details>

- `fun userStream(userId: Long, scope: CoroutineScope): ScreenDataStream<DashboardUser>` — The signed-in user's own record: first name and the staff link that scopes the book.
- `fun businessDateStream(scope: CoroutineScope): ScreenDataStream<String>` — Fineract's business date as `yyyy-MM-dd` — the "today" every card means.
- `fun loansStream(status: Int, scope: CoroutineScope): ScreenDataStream<List<DashboardLoan>>` — Loans in one status (100 submitted, 200 approved, 300 active), unfiltered by officer.
- `fun clientCountStream(officeId: Long, status: String, scope: CoroutineScope): ScreenDataStream<Int>` — How many clients of `officeId` are in `status` (`pending`, `active`).
- `fun clientsStream(officeId: Long, status: String, scope: CoroutineScope): ScreenDataStream<List<DashboardClient>>` — The office's clients in `status` (`pending`) — the list behind `clientCountStream`.
- `fun savingsStream(scope: CoroutineScope): ScreenDataStream<List<DashboardSavings>>` — The officer's savings accounts.
- `fun dueTodayStream(date: String, loanIds: List<Long>, scope: CoroutineScope): ScreenDataStream<List<DueTodayLoan>>` — Installments of `loanIds` due on `date` (`yyyy-MM-dd`) — Today's collections without the collection sheet.
- `fun missingKycStream(officeId: Long, staffId: Long?, scope: CoroutineScope): ScreenDataStream<List<DashboardClient>>` — The active clients in the officer's book (`staffId`; the office's when null) with no client identifier, from the records downloaded to the device — offline, never from the server.
- `fun portfolioStream(` — A loan book from the Active Loans - Summary report (needs READ_ followed by that report's name): the officer's (`staffId`) or, when null, the whole of `officeId`'s — one `PortfolioBook` per currency in `currencies` (one report run each; empty runs it once and names currencies by symbol only).
- `const val STATUS_SUBMITTED = 100` — Submitted, waiting for approval.
- `const val STATUS_APPROVED = 200` — Approved, waiting for disbursal.
- `const val STATUS_ACTIVE = 300` — Active.

### `core/data/src/commonMain/kotlin/kpt/core/data/datatable/DataTableCommandRepository.kt`

```kotlin
interface DataTableCommandRepository
```
Every datatable write, as an explicit outcome.

<details><summary>Used in the template — <code>feature/datatable/src/commonMain/kotlin/kpt/feature/datatable/rows/DataTableRowsViewModel.kt:57</code></summary>

```kotlin
internal class DataTableRowsViewModel(
    repository: DataTableRepository,
    private val commands: DataTableCommandRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel<DataTableRowsState, DataTableRowsEvent, DataTableRowsAction>(
    DataTableRowsState(
        tableName = savedStateHandle.get<String>(TABLE_NAME_KEY).orEmpty(),
```

</details>

- `suspend fun deleteDatatableEntry(` — Deletes an entity's rows in a data table.
- `suspend fun createEntryInDataTable(` — Adds a row for an entity to a data table.
- `suspend fun deleteEntryOfDataTableManyToMany(` — Deletes one row of a multi-row data table.
- `suspend fun addUserPathTracking(userId: Int, userLocation: UserLocation?): MutationResult<GenericResponse>` — Records a tracked path for a user.

### `core/data/src/commonMain/kotlin/kpt/core/data/datatable/DataTableRepository.kt`

```kotlin
interface DataTableRepository
```
Reads data tables and their rows.

<details><summary>Used in the template — <code>feature/datatable/src/commonMain/kotlin/kpt/feature/datatable/list/DataTableListViewModel.kt:44</code></summary>

```kotlin
 */
internal class DataTableListViewModel(
    repository: DataTableRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel<Unit, DataTableListEvent, DataTableListAction>(Unit) {

    /**
```

</details>

- `fun dataTablesStream(appTable: String, scope: CoroutineScope): ScreenDataStream<List<DataTable>>` — Registered datatables for one application table (m_client, m_loan, ...).
- `fun dataTableDataStream(` — One datatable's ROWS for one entity. A raw `JsonArray`: a datatable's columns are configured per DEPLOYMENT, so there is no DTO to deserialize into and the screen renders whatever keys the tenant defined.

### `core/data/src/commonMain/kotlin/kpt/core/data/datatable/DatatableForms.kt`

```kotlin
fun DataTable.toForm(foreignKeyColumn: String): DatatableForm?
```
The form an officer fills in for this datatable, or null when it has no registered name. Leaves out the primary key, `foreignKeyColumn` (e.g.

```kotlin
fun DatatableForm.validate(values: Map<String, String>): Map<String, DatatableFieldError> = buildMap
```
The refused fields by field name; empty when every value is acceptable.

```kotlin
fun DatatableForm.toEntry(values: Map<String, String>): DatatableEntry = DatatableEntry(
```
The row to send for this form, from raw `values` in the format `validate` reads. Always carries `locale` and `dateFormat`, and leaves out empty or unparseable values.

```kotlin
sealed interface DatatableReconcile
```
The outcome of re-checking saved datatable rows against the product's datatables as they are NOW.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/draft/CreateDraftSubmitter.kt:116</code></summary>

```kotlin
        } else {
            when (val reconciled = reconcileDatatables(input.datatables, forms)) {
                is DatatableReconcile.Ready -> input.copy(datatables = reconciled.entries)
                is DatatableReconcile.NeedsReview -> throw DatatableSchemaChanged(reconciled.reason)
            }
        }
        return loans.createLoanAccount(toSend)
```

</details>

```kotlin
fun reconcileDatatables(stored: List<DatatableEntry>, forms: List<DatatableForm>): DatatableReconcile
```
Re-check datatable rows `stored` in a kept application against `forms` — the product's required datatables as the server reports them NOW, re-fetched at send time (an officer may have changed the product's entity checks while the application waited offline). - A column that no longer exists is DROPPED (the server rejects an unknown column). - A datatable that is new since the draft was saved is added as a blank row when it has no required field, or is a `NeedsReview` when it does. - A column that has BECOME required but carries no saved value is a `NeedsReview`. `NeedsReview` is not a failure — the kept application simply needs the officer to open it (which re-fetches the template and re-renders the datatable pages) and fill what the new schema asks.

### `core/data/src/commonMain/kotlin/kpt/core/data/debts/DebtRepository.kt`

```kotlin
interface DebtRepository
```
Local-only debts & payoff (F4). Read side is offline-local Store5 (`ScreenDataStream`); payoff is folded from each debt's balance vs original. Writes are per-item mutations through the store.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/debts/impl/DebtRepositoryImpl.kt:45</code></summary>

```kotlin
 * the sole dependency on another feature's data, injected as the [AccountRepository] contract.
 */
@RepositoryBinding(binds = DebtRepository::class)
internal class DebtRepositoryImpl(
    @FromStore(AppStoreIds.Debts) private val debtsStore: Store<Unit, List<Debt>>,
    @FromStore(AppStoreIds.DebtsMutable) private val debtsWriteStore: MutableStore<String, Debt>,
    @FromStore(AppStoreIds.DebtPaymentsMutable)
```

</details>

- `fun debts(scope: CoroutineScope): ScreenDataStream<List<Debt>>` — Reactive stream of all debts (the list screen reorders by payoff strategy in-domain).
- `fun debtDetail(id: String, scope: CoroutineScope): ScreenDataStream<Debt>` — Reactive stream of a single debt (the detail screen); Empty when the id is absent/deleted.
- `fun totalOwed(): Flow<Double>` — Total owed across every debt (the list hero).
- `fun payments(debtId: String): Flow<List<DebtPayment>>` — Payment history for one debt, newest first (the detail list).
- `suspend fun upsert(debt: Debt)` — Insert or update a debt.
- `suspend fun delete(debtId: String)` — Delete a debt and all its payments.
- `suspend fun recordPayment(payment: DebtPayment)` — Record a payment toward a debt: inserts the `DebtPayment`, reduces the debt's balance by the amount (floored at 0), and — when `DebtPayment.accountId` is set — debits the linked F1 account by the amount (the cross-feature seam).

### `core/data/src/commonMain/kotlin/kpt/core/data/devtools/DatabaseMaintenance.kt`

```kotlin
data class DatabaseHealth(
```
What a maintenance pass over the local database found — the raw-SQL showcase (KMPPT-128): every number here comes from a `PRAGMA`, which no DAO can declare.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/devtools/impl/RoomDatabaseMaintenance.kt:29</code></summary>

```kotlin
) : DatabaseMaintenance {

    override suspend fun inspect(): DatabaseHealth = database.withRawConnection { health() }

    override suspend fun optimize(): DatabaseHealth = database.withRawConnection {
        execute("PRAGMA optimize")
        // Fold the write-ahead log back into the main file so the size reported below is the real one.
```

</details>

```kotlin
interface DatabaseMaintenance
```
Maintenance a DAO cannot express, run on the open Room connection from common code. The developer tools screen in Settings is its home; a fork's backup or diagnostics flow is the real consumer.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/devtools/impl/RoomDatabaseMaintenance.kt:24</code></summary>

```kotlin
 * writer connection — exactly what [withRawConnection] provides and what no DAO can declare.
 */
@RepositoryBinding(binds = DatabaseMaintenance::class)
class RoomDatabaseMaintenance(
    private val database: AppDatabase,
) : DatabaseMaintenance {
```

</details>

- `suspend fun inspect(): DatabaseHealth` — Reads the health pragmas without changing anything.
- `suspend fun optimize(): DatabaseHealth` — Runs `PRAGMA optimize` and checkpoints the write-ahead log, then re-reads the health pragmas so the caller sees the effect.

### `core/data/src/commonMain/kotlin/kpt/core/data/devtools/FineractSandbox.kt`

```kotlin
sealed interface FineractSignIn
```
What signing in to the Fineract sandbox produced.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/devtools/impl/SandboxFineractSession.kt:30</code></summary>

```kotlin
) : FineractSandbox {

    override suspend fun signIn(username: String, password: String): FineractSignIn = runCatching {
        val auth = api.authenticate(mapOf("username" to username, "password" to password))
        val key = auth.base64EncodedAuthenticationKey
        if (!auth.authenticated || key.isNullOrBlank()) return FineractSignIn.Rejected(NOT_AUTHENTICATED)
        preferences.setAuthToken(key)
```

</details>

```kotlin
interface FineractSandbox
```
The auth-header showcase (KMPPT-128): sign in to the public Fineract sandbox, store the credential where the network layer's `AuthTokenSource` reads it, and prove the runtime `Authorization` header reached the server with the smallest authenticated call. The developer tools screen in Settings is its home.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/devtools/impl/SandboxFineractSession.kt:24</code></summary>

```kotlin
 * that follows is the proof the header pipeline works with no client rebuild in between.
 */
@RepositoryBinding(binds = FineractSandbox::class)
class SandboxFineractSession(
    private val api: FineractApi,
    private val preferences: UserPreferencesRepository,
) : FineractSandbox {
```

</details>

- `suspend fun signIn(username: String, password: String): FineractSignIn` — Authenticates, stores the returned key as the app's auth token, then reads the offices.
- `suspend fun signOut()` — Clears the stored token; the next authenticated call goes out without a header again.

### `core/data/src/commonMain/kotlin/kpt/core/data/devtools/ServerSwitcher.kt`

```kotlin
data class ServerOption(val id: String, val baseUrl: String, val active: Boolean)
```
One backend the main access point can be pointed at (the runtime-network-config showcase).

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/devtools/impl/NetworkConfigServerSwitcher.kt:27</code></summary>

```kotlin
) : ServerSwitcher {

    override fun servers(): List<ServerOption> {
        val mainKind = repository.declaredMain?.kind ?: return emptyList()
        val activeId = repository.mainId
        return repository.all()
            .filter { it.kind == mainKind }
```

</details>

```kotlin
interface ServerSwitcher
```
The feature-facing port over `core-base/network`'s `NetworkConfigRepository`: list the servers the main access point can switch between, make one of them main, or clear the override. Settings → Developer tools is its home.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/devtools/impl/NetworkConfigServerSwitcher.kt:22</code></summary>

```kotlin
 * `DynamicBaseUrlPlugin` with no client rebuild, which is the whole point of the capability.
 */
@RepositoryBinding(binds = ServerSwitcher::class)
class NetworkConfigServerSwitcher(
    private val repository: NetworkConfigRepository,
) : ServerSwitcher {
```

</details>

- `fun servers(): List<ServerOption>` — The configs the main slot can switch between (same kind as the declared main), the active one marked.
- `fun select(id: String)` — Point the main access point at the config `id`; a later `servers` reflects it.
- `fun reset()` — Clear every runtime network override — back to the app-profile declared main.
- `val changed: Boolean` — Whether a non-declared main is in effect (the declared main is the first server listed).

### `core/data/src/commonMain/kotlin/kpt/core/data/devtools/impl/NetworkConfigServerSwitcher.kt`

```kotlin
class NetworkConfigServerSwitcher(
```
`ServerSwitcher` over `core-base/network`'s `NetworkConfigRepository` — the runtime-network-config showcase.

### `core/data/src/commonMain/kotlin/kpt/core/data/devtools/impl/RoomDatabaseMaintenance.kt`

```kotlin
class RoomDatabaseMaintenance(
```
`DatabaseMaintenance` over the Room database through `core-base/database`'s `RawSqlConnection`: the raw-SQL showcase (KMPPT-128).

### `core/data/src/commonMain/kotlin/kpt/core/data/devtools/impl/SandboxFineractSession.kt`

```kotlin
class SandboxFineractSession(
```
`FineractSandbox` over the generated `FineractApi` binding (`@ApiBinding("fineract")`, `auth: basic` in app-profile).

<details><summary>Used in the template — <code>core/data/src/commonTest/kotlin/kpt/core/data/devtools/SandboxFineractSessionTest.kt:83</code></summary>

```kotlin
        override suspend fun clearUserData() = unused()

        private fun unused(): Nothing = throw AssertionError("SandboxFineractSession must not touch this member")
    }

    private val accepted = FineractAuthResponseDto(
        username = "mifos",
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/di/ForkRepositoryModule.kt`

```kotlin
val ForkRepositoryModule = module
```
THE FORK'S repository DI seam. Empty on the neutral template — this is yours to fill.

<details><summary>Example</summary>

```kotlin
single<MyRepository> { MyRepositoryImpl(get(), get()) }
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/di/OutboxQualifiers.kt`

```kotlin
object OutboxQualifiers
```
Named qualifiers for the app's `SubmitOutbox<*>` bindings. Why qualifiers? Koin indexes `single<T>` definitions by `T::class` (the raw type), not by the full `KType`.

<details><summary>Example</summary>

```kotlin
val MyThing = named("outbox.myThing")
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/di/RepositoryModule.kt`

```kotlin
val DataModule = module
```
DataModule — the INFRA-ONLY (framework) data aggregator, `owner: template` (E1 / C1).

```kotlin
expect val platformModule: Module
```
Per-target repository bindings supplied by each `actual` — the pieces that cannot be expressed in common code.

### `core/data/src/commonMain/kotlin/kpt/core/data/document/DocumentCommandRepository.kt`

```kotlin
interface DocumentCommandRepository
```
Every document write, as an explicit outcome.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/addidentifier/ClientAddIdentifierViewModel.kt:84</code></summary>

```kotlin
    repository: ClientRepository,
    private val commands: ClientCommandRepository,
    private val documents: DocumentCommandRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel<ClientAddIdentifierState, ClientAddIdentifierEvent, ClientAddIdentifierAction>(
    ClientAddIdentifierState(clientId = savedStateHandle.get<Long>(CLIENT_ID_KEY) ?: -1L),
) {
```

</details>

- `suspend fun createDocument(entityType: String, entityId: Int, upload: DocumentUpload): MutationResult<SaveResponse>` — `SaveResponse.resourceId` is the new document's id.
- `suspend fun removeDocument(entityType: String, entityId: Int, documentId: Int): MutationResult<GenericResponse>` — Deletes a document of an entity.
- `suspend fun updateDocument(` — Replaces a document of an entity.

### `core/data/src/commonMain/kotlin/kpt/core/data/document/DocumentPreferencesRepository.kt`

```kotlin
interface DocumentPreferencesRepository
```
The documents list's remembered sort order and grid/list choice (per device).

<details><summary>Used in the template — <code>feature/documents/src/commonMain/kotlin/kpt/feature/documents/list/DocumentListViewModel.kt:57</code></summary>

```kotlin
    private val documents: DocumentRepository,
    private val commands: DocumentCommandRepository,
    private val preferences: DocumentPreferencesRepository,
    networkMonitor: NetworkMonitor,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel<DocumentListState, DocumentListEvent, DocumentListAction>(
    DocumentListState(
```

</details>

- `val listPreferences: StateFlow<DocumentListPreferences>` — The current preferences; updates on every `update`.
- `fun update(preferences: DocumentListPreferences)` — Remembers `preferences` for every documents list on this device.

### `core/data/src/commonMain/kotlin/kpt/core/data/document/DocumentRepository.kt`

```kotlin
interface DocumentRepository
```
Reads the documents of an entity and their content.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/documentpreview/ClientDocumentPreviewViewModel.kt:48</code></summary>

```kotlin
 */
internal class ClientDocumentPreviewViewModel(
    private val repository: DocumentRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel<ClientDocumentPreviewState, ClientDocumentPreviewEvent, ClientDocumentPreviewAction>(
    ClientDocumentPreviewState(
        title = savedStateHandle.get<String>(TITLE_KEY).orEmpty(),
```

</details>

- `fun documentsStream(` — Documents attached to any Fineract entity — clients, loans, groups all share this surface.
- `suspend fun downloadDocument(entityType: String, entityId: Int, documentId: Int): ByteArray?` — One document's bytes, or `null` when it cannot be fetched.
- `suspend fun fetchDocuments(entityType: String, entityId: Int): List<Document>?` — The entity's documents as the SERVER has them now — fetched through the store, so the database is updated first — falling back to the cached list offline; `null` only when neither is available.

### `core/data/src/commonMain/kotlin/kpt/core/data/draft/CreateDraftDataProviders.kt`

```kotlin
fun provideCreateDraftOutbox(dao: DraftDao): SubmitOutbox<FormDraft> =
```
The outbox holding the create forms' unsent submissions.

```kotlin
fun provideCreateDraftRepository(dao: DraftDao): FormDraftRepository =
```
The create forms' drafts — what each create form's `FormDraftSlot` and Sync & Drafts read.

```kotlin
fun provideCreateDraftSubmitter(
```
Sends a create-form draft through the repository for its form.

```kotlin
fun provideCreateDraftSyncer(
```
Eager, and gated on auth, for the note syncer's reasons (see `provideNoteSubmitSyncer`): a create kept offline must send when the officer is next online and signed in, with no screen open — and never before the auth header exists, or the first launch burns every draft to FAILED.

### `core/data/src/commonMain/kotlin/kpt/core/data/draft/CreateDraftSubmitter.kt`

```kotlin
class CreateDraftSubmitter(
```
Sends a kept create the way its form would have: decodes `FormDraft.payload` with the form's own payload type and calls the same command repository the form calls.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/draft/CreateDraftDataProviders.kt:58</code></summary>

```kotlin
/** Sends a create-form draft through the repository for its form. */
@DataProvider
fun provideCreateDraftSubmitter(
    clients: ClientCommandRepository,
    groups: GroupCommandRepository,
    centers: CenterCommandRepository,
    loans: LoanCommandRepository,
```

</details>

```kotlin
class DatatableSchemaChanged(message: String) : Exception(message)
```
A kept create could not be re-sent unchanged because the server-side form changed while it waited.

### `core/data/src/commonMain/kotlin/kpt/core/data/draft/FormDraftDataProviders.kt`

```kotlin
fun provideFormDraftRepository(dao: DraftDao): FormDraftRepository =
```
The one `FormDraftRepository` every form's `FormDraftSlot` is built over — resume-only ("Save & exit") and server-refused drafts, kept in the same `framework_submit_drafts` table the offline outboxes use, so Sync & Drafts lists them unchanged. `forms` is empty on purpose: `observeAll()` is the per-form lister a dedicated drafts screen would use, and the template's Sync & Drafts screen reads `DraftInventory` instead. A fork that wants a "My drafts" surface passes its form keys here.

### `core/data/src/commonMain/kotlin/kpt/core/data/goals/GoalRepository.kt`

```kotlin
interface GoalRepository
```
Local-only savings goals (F3). Read side is offline-local Store5 (`ScreenDataStream`); progress is folded from the summed contributions. Writes are per-item mutations through the store.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/goals/impl/GoalRepositoryImpl.kt:45</code></summary>

```kotlin
 * sole dependency on another feature's data, injected as the [AccountRepository] contract.
 */
@RepositoryBinding(binds = GoalRepository::class)
internal class GoalRepositoryImpl(
    @FromStore(AppStoreIds.Goals) private val goalsStore: Store<Unit, List<Goal>>,
    @FromStore(AppStoreIds.GoalsMutable) private val goalsWriteStore: MutableStore<String, Goal>,
    @FromStore(AppStoreIds.GoalContributionsMutable)
```

</details>

- `fun goals(scope: CoroutineScope): ScreenDataStream<List<Goal>>` — Reactive stream of all goals, newest first (the list screen).
- `fun goalDetail(id: String, scope: CoroutineScope): ScreenDataStream<Goal>` — Reactive stream of a single goal (the detail screen); Empty when the id is absent/deleted.
- `fun savedByGoal(): Flow<Map<String, Double>>` — Saved-so-far per goal id (goalId → summed contributions), for the list progress bars.
- `fun savedForGoal(goalId: String): Flow<Double>` — Saved-so-far for one goal (the detail hero).
- `fun totalSaved(): Flow<Double>` — Total saved across every goal (the list hero).
- `fun contributions(goalId: String): Flow<List<GoalContribution>>` — Contribution history for one goal, newest first (the detail list).
- `suspend fun upsert(goal: Goal)` — Insert or update a goal.
- `suspend fun delete(goalId: String)` — Delete a goal and all its contributions.
- `suspend fun addContribution(contribution: GoalContribution)` — Log a contribution. When `GoalContribution.accountId` is set, the linked F1 account's balance is debited by the amount (the cross-feature seam); otherwise it is a plain local record.

### `core/data/src/commonMain/kotlin/kpt/core/data/group/GroupCommandRepository.kt`

```kotlin
interface GroupCommandRepository
```
Every group write, as an explicit outcome.

<details><summary>Used in the template — <code>feature/activate/src/commonMain/kotlin/kpt/feature/activate/ui/ActivateViewModel.kt:58</code></summary>

```kotlin
    private val clients: ClientCommandRepository,
    private val centers: CenterCommandRepository,
    private val groups: GroupCommandRepository,
    dashboard: DashboardRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel<ActivateState, ActivateEvent, ActivateAction>(
    ActivateState(
```

</details>

- `suspend fun createGroup(groupPayload: GroupPayload?): MutationResult<SaveResponse>` — Creates a group.
- `suspend fun activateGroup(groupId: Int, activatePayload: ActivatePayload): MutationResult<Unit>` — Activates a group.

### `core/data/src/commonMain/kotlin/kpt/core/data/group/GroupRepository.kt`

```kotlin
interface GroupRepository
```
Reads groups, their members and accounts, from the cache and the server.

<details><summary>Used in the template — <code>feature/center/src/commonTest/kotlin/kpt/feature/center/testing/FakeCenterRepositories.kt:78</code></summary>

```kotlin
internal class FakeGroupRepository(
    initial: ScreenState<List<Group>> = ScreenState.Loading,
) : GroupRepository {
    val state = MutableStateFlow(initial)
    private val refreshes = MutableSharedFlow<Unit>(extraBufferCapacity = 4)

    fun emit(vararg groups: Group) {
```

</details>

- `fun groupsStream(scope: CoroutineScope): ScreenDataStream<List<Group>>` — Groups the officer services.
- `fun groupWithMembersStream(groupId: Int, scope: CoroutineScope): ScreenDataStream<GroupWithAssociations>` — One group with its member clients (`groups/{id}?associations=all`) — the detail's Clients section.
- `fun groupAccountsStream(groupId: Int, scope: CoroutineScope): ScreenDataStream<GroupAccounts>` — The group's loan and savings accounts (`groups/{id}/accounts`) — the detail's Accounts section.

### `core/data/src/commonMain/kotlin/kpt/core/data/household/HouseholdDataProviders.kt`

```kotlin
fun provideHouseholdSyncRemote(): HouseholdSyncRemote = HouseholdSyncRemote()
```
The household cloud-sync demo remote (F8), provided as a singleton so its in-memory "server" state survives for the session — a replayed write must reach the same remote, not a fresh one.

### `core/data/src/commonMain/kotlin/kpt/core/data/household/HouseholdRepository.kt`

```kotlin
interface HouseholdRepository
```
A shared household, local-first with optional cloud sync (F8 — the MUTABLE write-sync archetype).

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/household/impl/HouseholdRepositoryImpl.kt:68</code></summary>

```kotlin
 * amount) for the user to resolve keep-mine / keep-theirs. No network, no secrets, no sign-in.
 */
@RepositoryBinding(binds = HouseholdRepository::class)
internal class HouseholdRepositoryImpl(
    @FromStore(AppStoreIds.Households) private val householdsStore: Store<Unit, List<Household>>,
    @FromStore(AppStoreIds.HouseholdMembers) private val membersStore: Store<String, List<HouseholdMember>>,
    @FromStore(AppStoreIds.SharedExpenses) private val expensesStore: Store<String, List<SharedExpense>>,
```

</details>

- `fun home(scope: CoroutineScope): ScreenDataStream<HouseholdHome>` — The composed home read-model (household + members + balances + activity + sync status).
- `fun members(scope: CoroutineScope): Flow<List<HouseholdMember>>` — Plain members flow of the current household — the paid-by picker options behind `home`, for a FORM that needs the values rather than a screen's load/empty/error states.
- `fun conflicts(scope: CoroutineScope): ScreenDataStream<List<SharedExpenseConflict>>` — The current unresolved conflicts — the sync-settings list.
- `suspend fun createHousehold(name: String)` — Create the local household (with the current user as its OWNER member).
- `suspend fun addMember(name: String)` — Add a member to the current household.
- `suspend fun addSharedExpense(description: String, amount: Double, paidByMemberId: String, split: SplitKind)` — Log a shared expense via the MutableStore; mirrors to the remote when cloud sync is on.
- `suspend fun setCloudSync(enabled: Boolean)` — Turn cloud sync on (queues the local backlog + syncs) or off (back to local-only).
- `suspend fun syncNow()` — Mirror every pending expense to the remote now.
- `suspend fun resolveConflict(expenseId: String, keepMine: Boolean)` — Resolve one conflict: keep the local ("mine") value, or adopt the remote ("theirs") one.
- `suspend fun currentExpenses(): List<SharedExpense>` — Current shared expenses of the household, one-shot (test + drain helper).

### `core/data/src/commonMain/kotlin/kpt/core/data/insights/InsightsRepository.kt`

```kotlin
interface InsightsRepository
```
Read-only analytics over the F1–F6 money data (F7).

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/insights/impl/InsightsRepositoryImpl.kt:51</code></summary>

```kotlin
 * refresh — local data has nothing to refetch).
 */
@RepositoryBinding(binds = InsightsRepository::class)
internal class InsightsRepositoryImpl(
    private val transactionRepository: TransactionRepository,
    private val accountRepository: AccountRepository,
) : InsightsRepository {
```

</details>

- `fun overview(period: Flow<InsightsPeriod>, scope: CoroutineScope): ScreenDataStream<InsightsOverview>` — The overview read-model (summary + spending trend + top categories + net-worth points).
- `fun overviewFlow(period: Flow<InsightsPeriod>, scope: CoroutineScope): Flow<InsightsOverview>` — Plain `InsightsOverview` flow for the selected period — the values behind `overview`, for a caller (e.g.
- `fun cashflowFlow(period: Flow<InsightsPeriod>, scope: CoroutineScope): Flow<CashflowSeries>` — Plain `CashflowSeries` flow for the selected period — the values behind `cashflow`.
- `fun categoryBreakdown(period: Flow<InsightsPeriod>, scope: CoroutineScope): ScreenDataStream<CategoryBreakdown>` — Period spending split by category, highest-first — the spending-by-category screen.
- `fun cashflow(period: Flow<InsightsPeriod>, scope: CoroutineScope): ScreenDataStream<CashflowSeries>` — Income vs expense per month across the period, oldest-first — the cash-flow screen.

### `core/data/src/commonMain/kotlin/kpt/core/data/investments/HoldingRepository.kt`

```kotlin
interface HoldingRepository
```
Investments & watchlist (F6). Holdings + the watchlist are local (OFFLINE_LOCAL_ONLY Room); live prices come from a NETWORK_WITH_CACHE feed (`quotes`) that caches to Room so the portfolio values offline from last-known prices.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/investments/impl/HoldingRepositoryImpl.kt:41</code></summary>

```kotlin
 * portfolio value — this repository stays single-feature (no cross-feature seam).
 */
@RepositoryBinding(binds = HoldingRepository::class)
internal class HoldingRepositoryImpl(
    @FromStore(AppStoreIds.Holdings) private val holdingsStore: Store<Unit, List<Holding>>,
    @FromStore(AppStoreIds.HoldingsMutable) private val holdingsWriteStore: MutableStore<String, Holding>,
    @FromStore(AppStoreIds.WatchSymbolsMutable)
```

</details>

- `fun holdings(scope: CoroutineScope): ScreenDataStream<List<Holding>>` — Reactive stream of all holdings (local).
- `fun holdingDetail(id: String, scope: CoroutineScope): ScreenDataStream<Holding>` — Reactive stream of a single holding (the detail screen); Empty when absent/deleted.
- `fun watchlist(): Flow<List<WatchSymbol>>` — The watchlist, newest first (local).
- `fun quotes(symbols: List<String>, scope: CoroutineScope): ScreenDataStream<List<Quote>>` — Networked live quotes for `symbols` (NETWORK_WITH_CACHE). Empty list key → no fetch. Offline yields last-cached quotes with a stale `Quote.asOfMs`.
- `suspend fun upsert(holding: Holding)` — Insert or update a holding.
- `suspend fun delete(holdingId: String)` — Delete a holding.
- `suspend fun addToWatchlist(watch: WatchSymbol)` — Add a symbol to the watchlist.
- `suspend fun removeFromWatchlist(id: String)` — Remove a watchlist symbol by id.

### `core/data/src/commonMain/kotlin/kpt/core/data/ledger/BudgetRepository.kt`

```kotlin
interface BudgetRepository
```
Monthly per-category budgets and the computed spent-vs-limit read (F2). Purely local, no sync. `budgetsForMonth` is the store-backed `ScreenDataStream` that drives the budgets screen's state (empty = no budgets set this month).

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/ledger/impl/BudgetRepositoryImpl.kt:48</code></summary>

```kotlin
 * `(category, yearMonth)` index is never violated.
 */
@RepositoryBinding(binds = BudgetRepository::class)
internal class BudgetRepositoryImpl(
    @FromStore(AppStoreIds.Budgets) private val budgetsStore: Store<String, List<Budget>>,
    @FromStore(AppStoreIds.BudgetsMutable) private val budgetsWriteStore: MutableStore<String, Budget>,
    private val budgetDao: BudgetDao,
```

</details>

- `fun budgetsForMonth(yearMonth: String, scope: CoroutineScope): ScreenDataStream<List<Budget>>` — Reactive stream of a month's budgets (store-backed) — drives the budgets screen state.
- `fun categorySpend(yearMonth: String): Flow<List<CategorySpend>>` — Reactive budget-vs-actual rows for the month: one `CategorySpend` per category that has a budget OR any spend, newest-spend first. A category with spend but no budget has `limit = null`.
- `fun budgetSummary(yearMonth: String): Flow<BudgetSummary>` — Reactive total-budgeted vs total-spent for the month (the budgets header).
- `suspend fun upsertBudget(category: TransactionCategory, yearMonth: String, amountLimit: Double)` — Set (or overwrite) the monthly limit for a category. Reuses the existing row's id when a budget for `category` + `yearMonth` already exists, so the unique index is never violated.
- `suspend fun deleteBudget(id: String)` — Delete a budget by id. No-op if absent.

### `core/data/src/commonMain/kotlin/kpt/core/data/ledger/TransactionRepository.kt`

```kotlin
interface TransactionRepository
```
Local-only ledger of income/expense transactions (F2). Read side is offline-local Store5 (`ScreenDataStream`); writes are per-item mutations. Every read is scoped to a `YYYY-MM` month.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/insights/impl/InsightsRepositoryImpl.kt:53</code></summary>

```kotlin
@RepositoryBinding(binds = InsightsRepository::class)
internal class InsightsRepositoryImpl(
    private val transactionRepository: TransactionRepository,
    private val accountRepository: AccountRepository,
) : InsightsRepository {

    override fun overviewFlow(period: Flow<InsightsPeriod>, scope: CoroutineScope): Flow<InsightsOverview> =
```

</details>

- `fun transactionsForMonth(yearMonth: String, scope: CoroutineScope): ScreenDataStream<List<Transaction>>` — Reactive stream of a month's transactions, newest first (the list screen).
- `fun transactionDetail(id: String, scope: CoroutineScope): ScreenDataStream<Transaction>` — Reactive stream of a single transaction (the detail screen); Empty when the id is absent.
- `fun monthSummary(yearMonth: String): Flow<MonthSummary>` — Reactive income/expense/net totals for the month (the list header).
- `suspend fun upsert(transaction: Transaction, adjustLinkedAccount: Boolean = true)` — Insert or update a transaction.
- `suspend fun delete(id: String, adjustLinkedAccount: Boolean = true)` — Delete a transaction by id. When `adjustLinkedAccount` is true and it was linked to an account, that account's balance is reverted by the transaction's signed amount.

### `core/data/src/commonMain/kotlin/kpt/core/data/loan/LoanCommandRepository.kt`

```kotlin
interface LoanCommandRepository
```
Every loan write, as an explicit outcome.

<details><summary>Used in the template — <code>feature/loan/src/commonMain/kotlin/kpt/feature/loan/approval/LoanApprovalViewModel.kt:83</code></summary>

```kotlin
internal class LoanApprovalViewModel(
    repository: LoanRepository,
    private val commands: LoanCommandRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel<LoanApprovalState, LoanApprovalEvent, LoanApprovalAction>(
    LoanApprovalState(loanId = savedStateHandle.get<Int>(LOAN_ID_KEY) ?: -1),
) {
```

</details>

- `suspend fun approveLoanApplication(loanId: Int, approval: LoanApproval): MutationResult<GenericResponse>` — Approves a loan application.
- `suspend fun rejectLoan(loanId: Int, request: RejectLoanRequestDto): MutationResult<RejectLoanResponseDto>` — Rejects a loan application.
- `suspend fun disburse(loanId: Int, request: LoanDisburseInput): MutationResult<Unit>` — Disburse an approved loan. Takes `LoanDisburseInput` — a `core/model` type — rather than the network DTO, because `feature/loan` must not depend on `core:network`.
- `suspend fun submitPayment(` — Records a loan repayment.
- `suspend fun chargeOff(loanId: Int, request: LoanChargeOffRequestDto): MutationResult<LoanChargeOffResponseDto>` — Charges off a loan.
- `suspend fun closeLoanAsRescheduled(` — Closes an active loan as rescheduled.
- `suspend fun assignLoanOfficer(` — Assigns or changes a loan's officer.
- `suspend fun createLoanAccount(input: LoanApplicationInput): MutationResult<Int?>` — Submit a new INDIVIDUAL loan application. `MutationResult<Int?>`, not `MutationResult<HttpResponse>`: a feature module must not depend on `core:network`.
- `suspend fun modifyApplication(loanId: Int, input: LoanApplicationInput): MutationResult<Unit>` — Modifies a Submitted-&-pending loan application (UPDATE_LOAN) — the same offline-resilient write path as `createLoanAccount`.
- `suspend fun deleteApplication(loanId: Int): MutationResult<Unit>` — Deletes a Submitted-&-pending loan application (DELETE_LOAN). Valid ONLY while pending (same gating as `modifyApplication`); evicts the loan from the cache on success so the detail and list stop showing it.
- `suspend fun createGroupLoanAccount(payload: GroupLoanPayload): MutationResult<Loan>` — Opens a group loan account.
- `suspend fun calculateLoanSchedule(input: LoanApplicationInput): MutationResult<RepaymentSchedule>` — Preview the repayment schedule for an application that has NOT been submitted. Returns the schedule itself — the preview page renders it, so handing back an `HttpResponse` would make the one caller parse a body from a feature module.
- `suspend fun createGuarantor(loanId: Int, request: GuarantorRequestDto): MutationResult<CreateGuarantorResponseDto>` — Adds a guarantor to a loan.
- `suspend fun submitAccountTransfer(request: AccountTransferRequest): MutationResult<Unit>` — Move money between two accounts.
  _…more members; read the file._

### `core/data/src/commonMain/kotlin/kpt/core/data/loan/LoanDatatables.kt`

```kotlin
fun LoanTemplate.requiredDatatables(): List<DatatableForm> = dataTables.mapNotNull { it.toForm(LOAN_FOREIGN_KEY) }
```
The forms for the datatables this template's product requires at loan creation, in server order.

```kotlin
fun List<DataTable>.forProduct(checks: List<EntityDatatableCheck>, productId: Int): List<DataTable>
```
Keep only the `m_loan` datatables that apply to `productId`, by the tenant's entity-datatable `checks` — the mobile twin of the web-app's `filterDatatablesByProduct`.

### `core/data/src/commonMain/kotlin/kpt/core/data/loan/LoanRepository.kt`

```kotlin
interface LoanRepository
```
Reads loans, their schedules, transactions and templates, from the cache and the server.

<details><summary>Used in the template — <code>feature/loan/src/commonMain/kotlin/kpt/feature/loan/approval/LoanApprovalViewModel.kt:82</code></summary>

```kotlin
 */
internal class LoanApprovalViewModel(
    repository: LoanRepository,
    private val commands: LoanCommandRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel<LoanApprovalState, LoanApprovalEvent, LoanApprovalAction>(
    LoanApprovalState(loanId = savedStateHandle.get<Int>(LOAN_ID_KEY) ?: -1),
```

</details>

- `fun loanStream(loanId: Int, scope: CoroutineScope): ScreenDataStream<LoanWithAssociations>` — One loan with its full associations — summary, timeline, schedule, transactions.
- `fun loanTemplateStream(clientId: Int, productId: Int?, scope: CoroutineScope): ScreenDataStream<LoanTemplate>` — The loan-application template for a (client, product). Cached: the officer fills this form in the field, so it has to render with no signal — otherwise the offline capture queue has nothing to capture.
- `fun repaymentTemplateStream(loanId: Int, scope: CoroutineScope): ScreenDataStream<LoanRepaymentTemplate>` — Payment-type options a repayment form needs, per loan.
- `fun disburseTemplateStream(loanId: Int, scope: CoroutineScope): ScreenDataStream<LoanDisburseTemplate>` — Expected amounts, payment types and dates for a disbursement, per loan.
- `suspend fun accountTransferTemplate(` — The account-transfer template: which offices, clients, account types and accounts the officer may transfer TO, given what they have chosen so far. ## A suspend one-shot, not a `ScreenDataStream` This is a cascading QUERY, not a subscription.
- `fun loanProductsStream(scope: CoroutineScope): ScreenDataStream<List<LoanProducts>>` — The tenant's loan PRODUCTS — a catalog, shared across every loan, hence no key.
- `suspend fun prefetchProductTemplates(clientId: Int): Int` — Warm the offline cache with EVERY loan product's application template for this client, so the whole new-loan wizard — the product choice AND the chosen product's terms (and its required datatables) — works with no signal for ANY product the officer might pick, not just the one selected first. Reads the products catalog (`NETWORK_WITH_CACHE`), then fetches + caches each `(client, product)` template through the per-key template store (same path as `loanTemplate`). Best-effort: a product whose template read fails is skipped so the rest still cache. Returns the number of templates successfully warmed.
- `suspend fun groupLoanTemplate(groupId: Int, productId: Int): GroupLoanTemplate?` — The group-loan template for one (group, product) pair. A suspend one-shot: the create screen asks again each time the officer picks a different product, which is the same cascading shape as `accountTransferTemplate`.
- `suspend fun loanTemplate(clientId: Int, productId: Int): LoanTemplate?` — The INDIVIDUAL loan-application template for one (client, product) pair.
- `fun loanReschedulesStream(loanId: Int, scope: CoroutineScope): ScreenDataStream<List<LoanRescheduleResponse>>` — Every reschedule proposed on one loan, with its status and timeline. A STREAM, unlike the two template reads: the list is the screen's subject and changes when the officer approves or rejects a row, so it has to re-read.
- `suspend fun loanRescheduleReasons(): LoanRescheduleTemplate?` — The tenant's reschedule REASONS — a catalog, shared across loans, hence no key. A suspend one-shot like the other two templates: the propose form asks once when it opens.

### `core/data/src/commonMain/kotlin/kpt/core/data/money/AccountRepository.kt`

```kotlin
interface AccountRepository
```
User's manual accounts and their balance history — purely local persistence, no remote sync. Backs the F1 Accounts & net worth feature (Money Toolkit).

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/debts/impl/DebtRepositoryImpl.kt:53</code></summary>

```kotlin
    private val debtDao: DebtDao,
    private val paymentDao: DebtPaymentDao,
    private val accountRepository: AccountRepository,
) : DebtRepository {

    override fun debts(scope: CoroutineScope): ScreenDataStream<List<Debt>> = debtsStore.asScreenStream(
        key = Unit,
```

</details>

- `fun accountsStream(scope: CoroutineScope): ScreenDataStream<List<Account>>` — Observe all accounts as a Store5-backed `ScreenDataStream` (offline-local) for the list screen.
- `fun accountDetailStream(id: String, scope: CoroutineScope): ScreenDataStream<Account>` — Observe a single account as a `ScreenDataStream` (absent id → Empty) for the detail screen.
- `fun accounts(): Flow<List<Account>>` — Plain list flow of all accounts — for a FORM's account picker, where the caller needs the values (not a screen's loading/empty/error states).
- `fun netWorth(): Flow<Double>` — Net worth: assets add their balance, liabilities subtract it. Reactive, computed in SQL.
- `fun totalAssets(): Flow<Double>` — Sum of asset balances (every kind that is not a liability).
- `fun totalLiabilities(): Flow<Double>` — Sum of liability balances.
- `fun accountCount(): Flow<Int>` — Reactive account count.
- `fun accountSnapshots(accountId: String): Flow<List<BalanceSnapshot>>` — Observe one account's balance snapshots, newest first — the detail trend + history.
- `fun netWorthTrend(): Flow<List<Double>>` — The net-worth trend as a chronological series of points, oldest first — folded from every account's balance snapshots (liabilities subtract). Drives the Home net-worth sparkline.
- `suspend fun upsert(account: Account)` — Insert-or-replace an account by `Account.id`. Idempotent.
- `suspend fun delete(id: String)` — Delete an account by id and remove its balance snapshots. No-op if absent.
- `suspend fun recordBalance(accountId: String, amount: Double, recordedAtMs: Long)` — Record a new balance for an account: append a `BalanceSnapshot` and update the account's current balance. `recordedAtMs` defaults to now at the call site.
- `suspend fun adjustBalance(accountId: String, delta: Double, atMs: Long)` — Move an account's current balance by `delta` (signed: positive raises it, negative lowers it) without recording a history snapshot. The cross-feature seam the F2 ledger uses when a linked transaction is added, edited or removed.

### `core/data/src/commonMain/kotlin/kpt/core/data/note/NoteCommandRepository.kt`

```kotlin
interface NoteCommandRepository
```
Every note write, as an explicit outcome.

<details><summary>Used in the template — <code>feature/note/src/commonMain/kotlin/kpt/feature/note/ui/AddEditNoteViewModel.kt:64</code></summary>

```kotlin
internal class AddEditNoteViewModel(
    private val repository: NoteRepository,
    private val commands: NoteCommandRepository,
    outbox: SubmitOutbox<NoteDraft>,
    savedStateHandle: SavedStateHandle,
) : BaseMutationViewModel<NoteDraft, Unit>(
    MutationMode.Draft(
```

</details>

- `suspend fun addNewNote(` — Adds a note to a resource.
- `suspend fun deleteNote(resourceType: String, resourceId: Long, noteId: Long): MutationResult<DeleteNoteResponseDto>` — Deletes a note of a resource.
- `suspend fun updateNote(` — Updates a note of a resource.
- `suspend fun submitDraft(draft: NoteDraft)` — Send one `NoteDraft` — create or update, decided by `noteId`. The single entry point the OUTBOX replays against.

### `core/data/src/commonMain/kotlin/kpt/core/data/note/NoteDataProviders.kt`

```kotlin
fun provideNoteOutbox(dao: DraftDao): SubmitOutbox<NoteDraft> =
```
Durable outbox for notes — `RoomSubmitOutbox` writes to `framework_submit_drafts`. The qualifier is not optional.

```kotlin
fun provideNoteSubmitSyncer(
```
Eager: watches connectivity from Koin start and replays pending notes once the app is BOTH online and authenticated. `createdAtStart` because the point is to drain drafts the user cannot see.

### `core/data/src/commonMain/kotlin/kpt/core/data/note/NoteRepository.kt`

```kotlin
interface NoteRepository
```
Reads the notes of a resource.

<details><summary>Used in the template — <code>feature/note/src/commonMain/kotlin/kpt/feature/note/ui/AddEditNoteViewModel.kt:63</code></summary>

```kotlin
 */
internal class AddEditNoteViewModel(
    private val repository: NoteRepository,
    private val commands: NoteCommandRepository,
    outbox: SubmitOutbox<NoteDraft>,
    savedStateHandle: SavedStateHandle,
) : BaseMutationViewModel<NoteDraft, Unit>(
```

</details>

- `fun notesStream(resourceType: String, resourceId: Long, scope: CoroutineScope): ScreenDataStream<List<Note>>` — One owner's notes — `resourceType` is Fineract's path (`clients`, `groups`).

### `core/data/src/commonMain/kotlin/kpt/core/data/note/NoteSubmitException.kt`

```kotlin
sealed class NoteSubmitException(message: String, cause: Throwable? = null) :
```
Why a note submission failed, as a THROWN signal. `SubmitHandler` and `OfflineSubmitSyncer` are built on throw-to-fail: a block that returns is a success and its draft is marked SUBMITTED.

<details><summary>Used in the template — <code>feature/note/src/commonTest/kotlin/kpt/feature/note/ui/AddEditNoteViewModelTest.kt:130</code></summary>

```kotlin
        // THE regression this whole change exists for. Before it, this path showed "you are
        // offline", kept the text on screen, and lost it the moment the user navigated away.
        commands.failWith = NoteSubmitException.Offline("OFFLINE")
        val vm = viewModel(clientId = 7)
        vm.onTextChange("client was not at the shop; will revisit Thursday")
        vm.submitForm()
        runCurrent()
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/notification/NotificationRepository.kt`

```kotlin
interface NotificationRepository
```
The bell's notifications (unread first, then recent history) and the one write it offers.

<details><summary>Used in the template — <code>feature/notification/src/commonMain/kotlin/kpt/feature/notification/ui/NotificationsViewModel.kt:28</code></summary>

```kotlin
 */
internal class NotificationsViewModel(
    private val repository: NotificationRepository,
) : BaseViewModel<NotificationsState, NotificationsEvent, NotificationsAction>(NotificationsState()) {

    private val stream = repository.notificationsStream(viewModelScope)
```

</details>

- `fun notificationsStream(scope: CoroutineScope): ScreenDataStream<List<AppNotification>>` — The user's notifications.
- `suspend fun markAllRead(): MutationResult<Unit>` — Marks every notification read on the server. Online only — the list it changes is the server's.

### `core/data/src/commonMain/kotlin/kpt/core/data/office/OfficeRepository.kt`

```kotlin
interface OfficeRepository
```
Reads the offices.

<details><summary>Used in the template — <code>feature/center/src/commonMain/kotlin/kpt/feature/center/create/CreateCenterViewModel.kt:54</code></summary>

```kotlin
@OptIn(ExperimentalTime::class)
internal class CreateCenterViewModel(
    offices: OfficeRepository,
    private val commands: CenterCommandRepository,
    drafts: FormDraftRepository,
) : BaseViewModel<CreateCenterState, CreateCenterEvent, CreateCenterAction>(
    CreateCenterState(activationDateMillis = Clock.System.now().toEpochMilliseconds()),
```

</details>

- `fun officesStream(scope: CoroutineScope): ScreenDataStream<List<Office>>` — Every office in the tenant. Reference data — the officer's whole hierarchy picker depends on it.

### `core/data/src/commonMain/kotlin/kpt/core/data/offline/DeviceStorage.kt`

```kotlin
fun interface DeviceStorage
```
Free space where the app keeps its data — the Sync & offline sheet warns when it is low (D6), because a full phone is what makes a download fail.

```kotlin
fun isLowStorage(freeBytes: Long?): Boolean = freeBytes != null && freeBytes < LOW_STORAGE_BYTES
```
Whether `freeBytes` is known and under `LOW_STORAGE_BYTES`.

### `core/data/src/commonMain/kotlin/kpt/core/data/offline/LastSentTracker.kt`

```kotlin
class LastSentTracker(
```
Records when this phone last sent a change (the Sync & offline sheet's "Last sent 10:42", D6).

<details><summary>Used in the template — <code>feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/di/OfflineSyncModule.kt:45</code></summary>

```kotlin
            offline = get(),
            networkMonitor = get(),
            lastSentAtMs = get<LastSentTracker>().lastSentAtMs,
            storage = get(),
        )
    }
    viewModel { SyncDraftsViewModel(inventory = get(), conflicts = get(), networkMonitor = get()) }
```

</details>

```kotlin
fun provideLastSentTracker(
```
Starts the `LastSentTracker` with the app, so a send with no screen open is still recorded.

### `core/data/src/commonMain/kotlin/kpt/core/data/offline/OfflineSyncRepository.kt`

```kotlin
interface OfflineSyncRepository
```
Settings → Offline sync: the officer chooses centres, groups or clients and a durable background job downloads each one's whole tree, so every screen of those records opens with no network.

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomeViewModel.kt:96</code></summary>

```kotlin
    private val reportRepository: ReportRepository,
    private val draftInventory: DraftInventory,
    private val offlineSyncRepository: OfflineSyncRepository,
    private val networkMonitor: NetworkMonitor,
    private val serverConfigRepository: ServerConfigRepository,
    private val recentRecordsRepository: RecentRecordsRepository,
    private val accessControl: AccessControl,
```

</details>

- `val records: Flow<List<OfflineRecord>>` — Everything held on the device, at all three levels, for the signed-in officer.
- `val latestJob: Flow<SyncJob?>` — The running job, else the last one (its result card), else null.
- `val refresh: StateFlow<RefreshSettings>` — The current refresh settings.
- `suspend fun download(targets: List<SyncTarget>)` — Keep `targets` on the device and download them now (picker, list long-press).
- `suspend fun syncNow()` — Re-download every chosen record.
- `suspend fun refreshRecord(target: SyncTarget)` — Re-download one chosen record.
- `suspend fun retryFailed()` — Re-download the records whose last download had refused reads.
- `suspend fun cancel()` — Stop the running job; what it already finished stays on the device.
- `suspend fun remove(target: SyncTarget)` — Stop keeping `target` (and what came in only through it) on the device.
- `suspend fun setRefresh(settings: RefreshSettings)` — Save Manual / Automatic and (re)schedule — or cancel — the one periodic job.
- `suspend fun runPending(refreshAll: Boolean)` — The background job's body: download every chosen record waiting for it, until none is left. `refreshAll` (the periodic run) first marks every chosen record for re-download.

```kotlin
interface OfflineSyncScheduler
```
Where the work runs — the background scheduler, so a download survives the screen and the process.

<details><summary>Used in the template — <code>feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/di/OfflineSyncModule.kt:26</code></summary>

```kotlin
val OfflineSyncModule = module {
    // Settings → Offline sync scheduling, routed through the sync/ WorkScheduler façade.
    single<OfflineSyncScheduler> { DefaultOfflineSyncScheduler(workScheduler = get()) }
    viewModel {
        OfflineSyncViewModel(
            repository = get(),
            centers = get(),
```

</details>

- `suspend fun runNow()` — Starts a sync now, unless one is already running.
- `suspend fun cancelRun()` — Cancels the running sync.
- `suspend fun schedule(settings: RefreshSettings)` — Schedules, reschedules or cancels the periodic sync for `settings`.

### `core/data/src/commonMain/kotlin/kpt/core/data/offline/work/OfflineSyncWorker.kt`

```kotlin
public class OfflineSyncWorker(
```
The background body of Settings → Offline sync.

<details><summary>Used in the template — <code>feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/sync/DefaultOfflineSyncScheduler.kt:38</code></summary>

```kotlin

    override suspend fun runNow() {
        workScheduler.enqueueUniqueData<OfflineSyncWorker>(
            uniqueName = RUN_NAME,
            constraints = WorkConstraints(network = WorkNetwork.CONNECTED),
            policy = UniqueWorkPolicy.KEEP,
        )
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/owner/DemoAccountRepository.kt`

```kotlin
interface DemoAccountRepository
```
The demo "signed-in" account — the feature-facing port over `core/datastore`'s `DemoAccountStore`.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/owner/impl/DemoAccountRepositoryImpl.kt:19</code></summary>

```kotlin

/** Thin adapter over the `Settings`-backed [DemoAccountStore]; the one place a feature reaches it. */
@RepositoryBinding(binds = DemoAccountRepository::class)
class DemoAccountRepositoryImpl(
    private val store: DemoAccountStore,
) : DemoAccountRepository {
    override val accountIds: IntRange = DEMO_ACCOUNT_IDS
```

</details>

- `val accountIds: IntRange` — The selectable demo accounts (jsonplaceholder users).
- `val accountId: StateFlow<Int>` — The selected demo account id, re-emitted on every change.
- `fun select(id: Int)` — Switch the demo account; owner-scoped stores re-stream for it.

### `core/data/src/commonMain/kotlin/kpt/core/data/owner/DemoCurrentOwnerProviders.kt`

```kotlin
fun provideCurrentOwner(demoAccounts: DemoAccountStore): CurrentOwner = CurrentOwner
```
The template's `CurrentOwner` — the `owner-scoped-store` showcase's identity half.

### `core/data/src/commonMain/kotlin/kpt/core/data/owner/impl/DemoAccountRepositoryImpl.kt`

```kotlin
class DemoAccountRepositoryImpl(
```
Thin adapter over the `Settings`-backed `DemoAccountStore`; the one place a feature reaches it.

### `core/data/src/commonMain/kotlin/kpt/core/data/pathtracking/PathTrackingRepository.kt`

```kotlin
interface PathTrackingRepository
```
Ported from `6b66e8a43:core/data/…/PathTrackingRepository.kt` — one read, now a stream.

<details><summary>Used in the template — <code>feature/pathtracking/src/commonMain/kotlin/kpt/feature/pathtracking/ui/PathTrackingViewModel.kt:40</code></summary>

```kotlin
internal class PathTrackingViewModel(
    session: SessionRepository,
    private val repository: PathTrackingRepository,
) : ViewModel() {

    private var stream: ScreenDataStream<List<UserLocation>>? = null
```

</details>

- `fun userPathsStream(userId: Int, scope: CoroutineScope): ScreenDataStream<List<UserLocation>>` — Every path recorded for `userId`, as Fineract's datatable returns them.

### `core/data/src/commonMain/kotlin/kpt/core/data/recent/RecentRecordsRepository.kt`

```kotlin
interface RecentRecordsRepository
```
The signed-in officer's recently-opened records — written by the profile screens, read by Home.

<details><summary>Used in the template — <code>feature/center/src/commonMain/kotlin/kpt/feature/center/detail/CenterDetailViewModel.kt:60</code></summary>

```kotlin
    centerRepository: CenterRepository,
    savedStateHandle: SavedStateHandle,
    private val recents: RecentRecordsRepository,
) : BaseViewModel<Unit, CenterDetailEvent, CenterDetailAction>(Unit) {

    /**
     * The route argument, read by the SAME key the `@Serializable` route property is named with —
```

</details>

- `val recent: Flow<List<RecentRecord>>` — The user's recently opened records, newest first.
- `suspend fun record(record: RecentRecord)` — Records that `record` was opened now.

```kotlin
class RecentRecordsRepositoryImpl(
```
Room-backed and keyed by the signed-in user, so a shared device never mixes officers' histories.

### `core/data/src/commonMain/kotlin/kpt/core/data/recurringdeposit/RecurringDepositCommandRepository.kt`

```kotlin
interface RecurringDepositCommandRepository
```
Every recurringdeposit write, as an explicit outcome.

<details><summary>Used in the template — <code>feature/savings/src/commonMain/kotlin/kpt/feature/savings/recurring/RecurringDepositViewModel.kt:90</code></summary>

```kotlin
internal class RecurringDepositViewModel(
    repository: RecurringDepositRepository,
    private val commands: RecurringDepositCommandRepository,
    savedStateHandle: SavedStateHandle,
    drafts: FormDraftRepository,
) : BaseViewModel<RecurringDepositState, RecurringDepositEvent, RecurringDepositAction>(
    RecurringDepositState(clientId = savedStateHandle.get<Int>(CLIENT_ID_KEY) ?: -1),
```

</details>

- `suspend fun createRecurringDepositAccount(` — Submit a new recurring-deposit application. Takes a `core/model` input and returns `MutationResult<Unit>`: a feature module must not depend on `core:network`, and no caller needs the raw response.

### `core/data/src/commonMain/kotlin/kpt/core/data/recurringdeposit/RecurringDepositRepository.kt`

```kotlin
interface RecurringDepositRepository
```
Reads the recurring-deposit template.

<details><summary>Used in the template — <code>feature/savings/src/commonMain/kotlin/kpt/feature/savings/recurring/RecurringDepositViewModel.kt:89</code></summary>

```kotlin
@OptIn(ExperimentalTime::class)
internal class RecurringDepositViewModel(
    repository: RecurringDepositRepository,
    private val commands: RecurringDepositCommandRepository,
    savedStateHandle: SavedStateHandle,
    drafts: FormDraftRepository,
) : BaseViewModel<RecurringDepositState, RecurringDepositEvent, RecurringDepositAction>(
```

</details>

- `fun templateStream(clientId: Int, scope: CoroutineScope): ScreenDataStream<RecurringDepositAccountTemplate>` — The account-creation template for one client.

### `core/data/src/commonMain/kotlin/kpt/core/data/report/ReportRepository.kt`

```kotlin
interface ReportRepository
```
Reads reports, their parameters and their results.

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomeViewModel.kt:94</code></summary>

```kotlin
    private val collectionSheetRepository: CollectionSheetRepository,
    private val centerRepository: CenterRepository,
    private val reportRepository: ReportRepository,
    private val draftInventory: DraftInventory,
    private val offlineSyncRepository: OfflineSyncRepository,
    private val networkMonitor: NetworkMonitor,
    private val serverConfigRepository: ServerConfigRepository,
```

</details>

- `fun reportTypesStream(scope: CoroutineScope): ScreenDataStream<List<ClientReportTypeItem>>` — The runnable report catalogue.
- `fun reportParametersStream(reportName: String, scope: CoroutineScope): ScreenDataStream<List<ReportParameter>>` — What `reportName` asks for — its parameters, in the server's order.
- `suspend fun parameterOptions(parameterName: String, parentValues: Map<String, String>): List<ReportOption>?` — A SELECT parameter's options. `parentValues` narrow them (`R_officeId` for a loan-officer list); null when they could not be read.
- `suspend fun runReport(reportName: String, values: Map<String, String>): Result<FullParameterListResponse>` — Runs `reportName` with `values` (`R_*` keys). Always from the server — a report is not cached data.

### `core/data/src/commonMain/kotlin/kpt/core/data/sample/ShowcaseSampleSeeder.kt`

```kotlin
class ShowcaseSampleSeeder internal constructor()
```
The template's showcase sample data — one coherent dataset laid across EVERY data-bearing Money Toolkit feature so each demonstrates its UI populated, consistently, rather than one feature carrying hand-added rows and the rest blank.

```kotlin
fun provideShowcaseSampleSeeder(
```
Eager (`createdAtStart`): the seed runs on app start with nothing injecting it, exactly as the submit syncers do. `data-ksp` aggregates this `@DataProvider` with no central edit.

### `core/data/src/commonMain/kotlin/kpt/core/data/savings/SavingsAccountRepository.kt`

```kotlin
interface SavingsAccountRepository
```
Reads savings accounts, their transactions and templates, from the cache and the server.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/fixeddepositapplication/FixedDepositApplicationViewModel.kt:89</code></summary>

```kotlin
 */
internal class FixedDepositApplicationViewModel(
    repository: SavingsAccountRepository,
    private val commands: SavingsCommandRepository,
    savedStateHandle: SavedStateHandle,
    drafts: FormDraftRepository,
) : BaseViewModel<
```

</details>

- `fun savingsAccountStream(` — One savings account with its transactions.
- `suspend fun transactionTemplate(` — The transaction template for one (account, command) pair — its payment-type options.
- `fun savingsProductsStream(scope: CoroutineScope): ScreenDataStream<List<ProductSavings>>` — The tenant's savings products — what the create wizard opens on.
- `fun shareTemplateStream(` — The share-account application template for one client, optionally narrowed to one product. `productId = null` is the FIRST read — it returns the product options to choose from.
- `fun fixedDepositTemplateStream(` — The fixed-deposit application template for one client, optionally narrowed to one product.
- `suspend fun savingsApplicationTemplate(` — The savings-application template for one (owner, product) pair. `isGroup` selects Fineract's GROUP endpoint over the client one.

### `core/data/src/commonMain/kotlin/kpt/core/data/savings/SavingsCommandRepository.kt`

```kotlin
interface SavingsCommandRepository
```
Every savings write, as an explicit outcome.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/fixeddepositapplication/FixedDepositApplicationViewModel.kt:90</code></summary>

```kotlin
internal class FixedDepositApplicationViewModel(
    repository: SavingsAccountRepository,
    private val commands: SavingsCommandRepository,
    savedStateHandle: SavedStateHandle,
    drafts: FormDraftRepository,
) : BaseViewModel<
    FixedDepositApplicationState,
```

</details>

- `suspend fun createFixedDepositAccount(fixedDepositPayload: FixedDepositPayload): MutationResult<HttpResponse>` — Opens a fixed-deposit account.
- `suspend fun processTransaction(` — Deposit or withdraw on one savings account. `savingsAccountType` is Fineract's path segment for the deposit kind, so the same numeric id under a different type is a different account.
- `suspend fun activateSavings(` — Activate an approved savings account. Typed, not a `HashMap<String, String>`.
- `suspend fun approveSavingsApplication(` — Approve a submitted savings application.
- `suspend fun createSavingsAccount(input: SavingsApplicationInput): MutationResult<Unit>` — Submit a new savings application for a client or a group.
- `suspend fun createShareAccount(shareAccountPayload: ShareAccountPayload): MutationResult<HttpResponse>` — Opens a share account.

### `core/data/src/commonMain/kotlin/kpt/core/data/search/RecentSearchesRepository.kt`

```kotlin
interface RecentSearchesRepository
```
Global search's Recent searches (D5): the signed-in officer's last five queries on this device, kept per scope — the place search was opened from (`kpt.core.model.search.SearchScope.id`).

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/search/SearchViewModel.kt:54</code></summary>

```kotlin
    private val scope: SearchScope,
    private val search: SearchRepository,
    private val recentSearches: RecentSearchesRepository,
    recentRecords: RecentRecordsRepository,
    accessControl: AccessControl,
) : BaseViewModel<SearchState, SearchEvent, SearchAction>(SearchState()) {
```

</details>

- `fun recent(scope: String): Flow<List<String>>` — The saved queries in `scope`, newest first.
- `suspend fun save(scope: String, query: String)` — Saves `query` as the newest; the same query (case and spaces aside) moves up instead of repeating.
- `suspend fun remove(scope: String, query: String)` — Removes one saved query.
- `suspend fun clear(scope: String)` — Removes every saved query in `scope`.

### `core/data/src/commonMain/kotlin/kpt/core/data/search/SearchRepository.kt`

```kotlin
interface SearchRepository
```
Fineract resource search — the read behind the Home tab. `SearchApi`, `SearchKeyedReadStores` and `SearchedEntity` all existed; only this repository was missing, which is why S2 could not start (`feature/home/MIGRATION.md` §3).

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/search/SearchViewModel.kt:53</code></summary>

```kotlin
class SearchViewModel(
    private val scope: SearchScope,
    private val search: SearchRepository,
    private val recentSearches: RecentSearchesRepository,
    recentRecords: RecentRecordsRepository,
    accessControl: AccessControl,
) : BaseViewModel<SearchState, SearchEvent, SearchAction>(SearchState()) {
```

</details>

- `fun searchStream(key: GlobalSearchKey, scope: CoroutineScope): ScreenDataStream<List<SearchHit>>` — Global search (D5) for `key`, over the `globalSearch` store (NETWORK_WITH_CACHE): content at once from the records downloaded on this device, `isRefreshing` while `GET /search` is asked, the merged rows when it answers, and `lastError` on the content when the server could not be reached or failed — the device rows stay.

### `core/data/src/commonMain/kotlin/kpt/core/data/searchrecord/SearchRecordRepository.kt`

```kotlin
interface SearchRecordRepository
```
Search over the client addresses / identifiers already cached on this device — no network.

<details><summary>Used in the template — <code>feature/searchrecord/src/commonMain/kotlin/kpt/feature/searchrecord/ui/SearchRecordViewModel.kt:49</code></summary>

```kotlin
internal class SearchRecordViewModel(
    savedStateHandle: SavedStateHandle,
    repository: SearchRecordRepository,
) : BaseViewModel<SearchRecordInput, SearchRecordEvent, SearchRecordAction>(
    initialState = SearchRecordInput(
        recordType = RecordType.valueOf(requireNotNull(savedStateHandle.get<String>("type"))),
    ),
```

</details>

- `fun searchStream(keys: Flow<SearchRecordKey>, scope: CoroutineScope): ScreenDataStream<List<GenericSearchRecord>>` — Search results for each query `keys` emits.

### `core/data/src/commonMain/kotlin/kpt/core/data/security/DeviceIntegrity.kt`

```kotlin
data class DeviceIntegritySnapshot(
```
What the platform's tamper detection found, read once per screen: the integrity facts a feature may show the user.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/security/impl/TamperDeviceIntegrity.kt:26</code></summary>

```kotlin
    private val detector: TamperDetector,
) : DeviceIntegrity {
    override fun snapshot(): DeviceIntegritySnapshot = DeviceIntegritySnapshot(
        compromised = detector.isDeviceCompromised(),
        debuggerAttached = detector.isDebuggerAttached(),
    )
}
```

</details>

```kotlin
fun interface DeviceIntegrity
```
The feature-facing port over the template-managed `core-base/security` tamper detection. Features ask for a `snapshot` and render it; they never reach the detector itself.

### `core/data/src/commonMain/kotlin/kpt/core/data/security/VaultRepository.kt`

```kotlin
interface VaultRepository
```
The local document vault + net-new privacy settings (F9) — purely local (OFFLINE_LOCAL_ONLY). App lock / biometric / auto-lock are NOT here; they live in the app-lock feature, which this feature links to rather than duplicating.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/security/impl/VaultRepositoryImpl.kt:47</code></summary>

```kotlin
 * derived reactive reads. The demo persists document metadata only.
 */
@RepositoryBinding(binds = VaultRepository::class)
internal class VaultRepositoryImpl(
    @FromStore(AppStoreIds.VaultDocuments) private val documentsStore: Store<Unit, List<VaultDocument>>,
    @FromStore(AppStoreIds.VaultDocumentsMutable) private val documentWriteStore: MutableStore<String, VaultDocument>,
    @FromStore(AppStoreIds.SecuritySettingsMutable)
```

</details>

- `fun documents(scope: CoroutineScope): ScreenDataStream<List<VaultDocument>>` — The document list (the vault screen).
- `fun summary(): Flow<VaultSummary>` — The vault roll-up (count + total size) for the security-home entry card.
- `fun analyticsConsent(): Flow<Boolean>` — The analytics-consent flag.
- `suspend fun addDocument(title: String, type: DocumentType, sizeBytes: Long, note: String?)` — Add a document (metadata) via the MutableStore.
- `suspend fun deleteDocument(id: String)` — Delete one document.
- `suspend fun setAnalyticsConsent(enabled: Boolean)` — Set the analytics-consent flag.
- `suspend fun wipeAllData()` — Wipe all local vault data + settings (the destructive data-wipe action).
- `suspend fun exportData(): String` — A plain-text export of the vault contents, for the platform share sheet.

### `core/data/src/commonMain/kotlin/kpt/core/data/security/impl/TamperDeviceIntegrity.kt`

```kotlin
class TamperDeviceIntegrity(
```
`DeviceIntegrity` over the `core-base/security` `TamperDetector`: root / jailbreak indicators and an attached debugger, per platform `actual`.

### `core/data/src/commonMain/kotlin/kpt/core/data/serverconfig/ServerConfigRepository.kt`

```kotlin
interface ServerConfigRepository
```
The Fineract server configuration, read and written through `core/data` like every other value a screen shows — never by a ViewModel reaching into `core/datastore` itself.

<details><summary>Used in the template — <code>feature/applock/src/commonMain/kotlin/kpt/feature/applock/ui/AppLockViewModel.kt:48</code></summary>

```kotlin
    private val signOutNotice: SignOutNotice,
    session: SessionRepository,
    serverConfig: ServerConfigRepository,
    dashboard: DashboardRepository,
) : BaseViewModel<AppLockState, AppLockEvent, AppLockAction>(
    initialState(mode, repository, biometric),
) {
```

</details>

- `val defaultConfig: ServerConfig` — The server the app ships pointed at — what "Use defaults" restores. Derived from app-profile.
- `fun instancesStream(scope: CoroutineScope): ScreenDataStream<List<ServerInstance>>` — The named servers to pick from — Supabase `app_server_config` (this app's rows) through the `serverInstances` store; demo instances carry their published sign-ins.
- `fun serverConfigStream(scope: CoroutineScope): ScreenDataStream<ServerConfig>` — Local-only (`CACHE_ONLY`): the configuration is a device preference with no network source.
- `suspend fun updateServerConfig(config: ServerConfig): MutationResult<Unit>` — Persists `config`; the stream re-emits it.
- `val ownServers: Flow<List<ServerInstance>>` — The servers the officer added on this device (D2a "Your servers"), oldest first, as `ServerInstance`s with no demo accounts and their `ServerInstance.testedAtMs`. Local only; no credential is ever stored with them.
- `suspend fun saveOwnServer(server: ServerInstance): MutationResult<Unit>` — Saves `server` (a new id adds, an existing id edits). Only call after a passing `testConnection`.
- `suspend fun deleteOwnServer(id: String): MutationResult<Unit>` — Deletes the saved server `id` from this device. The caller refuses it for the server in use while signed in.
- `suspend fun testConnection(config: ServerConfig): ConnectionTestResult` — Test connection: is a Mifos X server at `config`, and does it know its tenant? Sends no credentials.

### `core/data/src/commonMain/kotlin/kpt/core/data/serverconfig/SignInPrefill.kt`

```kotlin
class SignInPrefill
```
"Try as {role}" (D2a): server configuration hands a demo instance's PUBLISHED sign-in to the sign-in form.

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/serverconfig/ServerConfigViewModel.kt:64</code></summary>

```kotlin
    drafts: DraftInventory,
    networkMonitor: NetworkMonitor,
    private val prefill: SignInPrefill,
) : BaseViewModel<ServerConfigEdits, ServerConfigEvent, ServerConfigAction>(ServerConfigEdits()) {

    private val stored: StateFlow<ServerConfig?> = repository.serverConfigStream(viewModelScope).state
        .map { (it as? ScreenState.Content<ServerConfig>)?.data }
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/session/SessionRepository.kt`

```kotlin
interface SessionRepository
```
The stored Fineract session, read through core/data — never by a feature reaching into core/datastore.

<details><summary>Used in the template — <code>feature/applock/src/commonMain/kotlin/kpt/feature/applock/ui/AppLockViewModel.kt:47</code></summary>

```kotlin
    private val auth: AuthCommandRepository,
    private val signOutNotice: SignOutNotice,
    session: SessionRepository,
    serverConfig: ServerConfigRepository,
    dashboard: DashboardRepository,
) : BaseViewModel<AppLockState, AppLockEvent, AppLockAction>(
    initialState(mode, repository, biometric),
```

</details>

- `fun sessionStream(scope: CoroutineScope): ScreenDataStream<User>` — Local-only (`CACHE_ONLY`). An empty `User` means no stored session.

### `core/data/src/commonMain/kotlin/kpt/core/data/staff/StaffRepository.kt`

```kotlin
interface StaffRepository
```
Reads staff and loan officers.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/today/CollectTodayViewModel.kt:70</code></summary>

```kotlin
    private val outbox: SubmitOutbox<CollectionRunDraft>,
    private val offices: OfficeRepository,
    private val staff: StaffRepository,
    private val commands: CollectionSheetCommandRepository,
) : BaseViewModel<CollectTodayState, CollectTodayEvent, CollectTodayAction>(CollectTodayState()) {

    private val streams = mutableListOf<ScreenDataStream<*>>()
```

</details>

- `fun staffStream(officeId: Int, scope: CoroutineScope): ScreenDataStream<List<Staff>>` — Loan officers attached to one office.

### `core/data/src/commonMain/kotlin/kpt/core/data/subscriptions/SubscriptionRepository.kt`

```kotlin
interface SubscriptionRepository
```
Local-only bills & subscriptions (F5). Read side is offline-local Store5 (`ScreenDataStream`); the monthly-cost roll-up normalizes each item's cadence. Writes are per-item mutations through the store.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/sample/ShowcaseSampleSeeder.kt:70</code></summary>

```kotlin
    debts: DebtRepository,
    holdings: HoldingRepository,
    subscriptions: SubscriptionRepository,
): ShowcaseSampleSeeder {
    if (!preferences.isSampleDataSeeded) {
        scope.launch {
            seedTransactionsAndBudgets(transactions, budgets)
```

</details>

- `fun subscriptions(scope: CoroutineScope): ScreenDataStream<List<Subscription>>` — Reactive stream of all items (the list screen buckets by due date in-domain).
- `fun subscriptionDetail(id: String, scope: CoroutineScope): ScreenDataStream<Subscription>` — Reactive stream of a single item (the detail screen); Empty when the id is absent/deleted.
- `fun totalMonthlyCost(): Flow<Double>` — Total normalized monthly cost across every item (the list hero).
- `fun payments(subscriptionId: String): Flow<List<SubscriptionPayment>>` — Payment history for one item, newest first (the detail list).
- `suspend fun upsert(subscription: Subscription)` — Insert or update an item.
- `suspend fun delete(subscriptionId: String)` — Delete an item and all its payments.
- `suspend fun markPaid(payment: SubscriptionPayment)` — Mark an item paid: inserts the `SubscriptionPayment`, advances the item's next-due date by its cadence, and — when `SubscriptionPayment.accountId` is set — debits the linked F1 account by the amount (the cross-feature seam).

### `core/data/src/commonMain/kotlin/kpt/core/data/survey/SurveyCommandRepository.kt`

```kotlin
interface SurveyCommandRepository
```
Every survey write, as an explicit outcome.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/survey/impl/SurveyCommandRepositoryImpl.kt:21</code></summary>

```kotlin
import kpt.core.network.mifos.survey.api.SurveyApi

@RepositoryBinding(binds = SurveyCommandRepository::class)
internal class SurveyCommandRepositoryImpl(
    private val surveyApi: SurveyApi,
    private val gateway: MutationGateway,
) : SurveyCommandRepository {
```

</details>

- `suspend fun submitScore(surveyId: Int, scorecardPayload: Scorecard?): MutationResult<Scorecard>` — Submits a scorecard for a survey.

### `core/data/src/commonMain/kotlin/kpt/core/data/survey/SurveyRepository.kt`

```kotlin
interface SurveyRepository
```
Reads surveys.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/survey/impl/SurveyRepositoryImpl.kt:25</code></summary>

```kotlin
import org.mobilenativefoundation.store.store5.Store

@RepositoryBinding(binds = SurveyRepository::class)
internal class SurveyRepositoryImpl(
    @FromStore(AppStoreIds.Surveys) private val store: Store<Unit, List<Survey>>,
) : SurveyRepository {
```

</details>

- `fun surveysStream(scope: CoroutineScope): ScreenDataStream<List<Survey>>` — Surveys the officer can administer in the field.

### `core/data/src/commonMain/kotlin/kpt/core/data/sync/OfflineQueueRepository.kt`

```kotlin
interface OfflineQueueRepository
```
Work captured with no connectivity, and the queue the sync screen drains. Enqueue is `MutationPolicy.Optimistic` by construction — capture happens against Room and MUST succeed offline, which is the entire point of the app.

<details><summary>Used in the template — <code>feature/loan/src/commonMain/kotlin/kpt/feature/loan/repayment/LoanRepaymentViewModel.kt:78</code></summary>

```kotlin
    private val repository: LoanRepository,
    private val commands: LoanCommandRepository,
    private val queue: OfflineQueueRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel<LoanRepaymentState, LoanRepaymentEvent, LoanRepaymentAction>(
    LoanRepaymentState(loanId = savedStateHandle.get<Int>(LOAN_ID_KEY) ?: -1),
) {
```

</details>

- `fun pendingClientsStream(scope: CoroutineScope): ScreenDataStream<List<ClientPayload>>` — The client creations waiting to be sent.
- `fun pendingCentersStream(scope: CoroutineScope): ScreenDataStream<List<CenterPayload>>` — The centre creations waiting to be sent.
- `fun pendingGroupsStream(scope: CoroutineScope): ScreenDataStream<List<GroupPayload>>` — The group creations waiting to be sent.
- `fun pendingLoanRepaymentsStream(scope: CoroutineScope): ScreenDataStream<List<LoanRepaymentRequest>>` — The loan repayments waiting to be sent.
- `fun pendingSavingsTransactionsStream(` — The savings transactions waiting to be sent.
- `suspend fun enqueueClient(id: Int, payload: ClientPayload): MutationResult<ClientPayload>` — Queues a client creation to send when online.
- `suspend fun enqueueCenter(id: Int, payload: CenterPayload): MutationResult<CenterPayload>` — Queues a centre creation to send when online.
- `suspend fun enqueueGroup(id: Int, payload: GroupPayload): MutationResult<GroupPayload>` — Queues a group creation to send when online.
- `suspend fun enqueueLoanRepayment(loanId: Int, request: LoanRepaymentRequest): MutationResult<LoanRepaymentRequest>` — Queues a loan repayment to send when online.
- `suspend fun enqueueSavingsTransaction(` — Queues a savings transaction to send when online.
- `suspend fun discardClient(id: Int)` — Drop a queued row — the sync accepted it, or the officer discarded it.
- `suspend fun discardCenter(id: Int)` — Drops a queued centre creation.
- `suspend fun discardGroup(id: Int)` — Drops a queued group creation.
- `suspend fun discardLoanRepayment(loanId: Int)` — Drops a queued loan repayment.
  _…more members; read the file._

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/ExperimentalDataTestingApi.kt`

```kotlin
annotation class ExperimentalDataTestingApi
```
Opt-in marker for `core/data` test doubles that ship in commonMain so consuming modules can use them.

<details><summary>Used in the template — <code>feature/activate/src/commonTest/kotlin/kpt/feature/activate/ui/ActivateViewModelTest.kt:10</code></summary>

```kotlin
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
@file:OptIn(kpt.core.data.testing.ExperimentalDataTestingApi::class)

package kpt.feature.activate.ui

import androidx.lifecycle.SavedStateHandle
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeAccessControl.kt`

```kotlin
class FakeAccessControl(vararg granted: String) : AccessControl
```
Access control for tests: grant exactly the codes a test needs, or `ALL_FUNCTIONS`, and change them mid-test to check that a screen follows sign-in and sign-out.

<details><summary>Used in the template — <code>feature/checkerinbox/src/commonTest/kotlin/kpt/feature/checkerinbox/ui/CheckerInboxViewModelTest.kt:66</code></summary>

```kotlin
        inbox: FakeCheckerInboxRepository = FakeCheckerInboxRepository(tasks),
        commands: FakeCheckerInboxCommandRepository = FakeCheckerInboxCommandRepository(inbox),
        access: FakeAccessControl = FakeAccessControl.admin(),
    ) = CheckerInboxViewModel(inbox, commands, access).also { vm ->
        backgroundScope.launch { vm.inbox.collect {} }
        backgroundScope.launch { vm.reschedules.collect {} }
        runCurrent()
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeAuthCommandRepository.kt`

```kotlin
class FakeAuthCommandRepository : AuthCommandRepository
```
Records sign-outs (the clearLocalData flag of each) and password changes; sign-in is not scripted.

<details><summary>Used in the template — <code>feature/applock/src/commonTest/kotlin/kpt/feature/applock/ui/AppLockViewModelTest.kt:94</code></summary>

```kotlin
    private val gate by lazy { AppLockGate(repository, signedIn, gateScope) }
    private val biometric = FakeBiometric()
    private val auth = FakeAuthCommandRepository()
    private val notice = SignOutNotice()
    private val officer = User(username = "fieldofficer", userId = 7, isAuthenticated = true)

    // As the gateway stores this officer: upper-case (device-found 2026-12-09: "Welcome back, IRVING").
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeCenterRepository.kt`

```kotlin
class FakeCenterRepository(
```
Scripted centres: `centers` is the list; `withMeeting` holds each centre's calendar by id.

<details><summary>Used in the template — <code>feature/center/src/commonTest/kotlin/kpt/feature/center/detail/CenterDetailViewModelTest.kt:50</code></summary>

```kotlin

    private fun viewModel(
        centers: FakeCenterRepository,
        centerId: Int = 7,
    ) = CenterDetailViewModel(centers, SavedStateHandle(mapOf("centerId" to centerId)), FakeRecentRecordsRepository())

    /** The centre's own read, carrying [groups] as its `groupMembers`. */
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeChargeCommandRepository.kt`

```kotlin
class FakeChargeCommandRepository(
```
Test double for `ChargeCommandRepository` — beside the interface it fakes, same reasoning as `FakeClientCommandRepository`. RECORDS every write and replays one scripted outcome.

<details><summary>Used in the template — <code>feature/charge/src/commonTest/kotlin/kpt/feature/charge/ChargeFormViewModelTest.kt:81</code></summary>

```kotlin
        resource: ChargeResource,
        repository: FakeChargeRepository = FakeChargeRepository(template = { catalogue }),
        commands: FakeChargeCommandRepository = FakeChargeCommandRepository(),
        chargeId: Int = -1,
    ) = ChargeFormViewModel(
        repository,
        commands,
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeChargeRepository.kt`

```kotlin
class FakeChargeRepository(
```
Test double for `ChargeRepository` — beside the interface it fakes, so a new read breaks ONE fake.

<details><summary>Used in the template — <code>feature/charge/src/commonTest/kotlin/kpt/feature/charge/ChargeDetailViewModelTest.kt:44</code></summary>

```kotlin
    private val rows = listOf(Charges(id = 4, name = "Other"), Charges(id = 5, name = "Fee", penalty = true))

    private fun viewModel(repository: FakeChargeRepository, resource: ChargeResource = ChargeResource.LOAN) =
        ChargeDetailViewModel(
            repository,
            SavedStateHandle(mapOf("resourceType" to resource.path, "resourceId" to 7, "chargeId" to 5)),
        )
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeCheckerInboxCommandRepository.kt`

```kotlin
class FakeCheckerInboxCommandRepository(
```
Records every decision; `result` answers per task. An APPLIED decision is removed from `inbox`, as the real command clears the row through the store.

<details><summary>Used in the template — <code>feature/checkerinbox/src/commonTest/kotlin/kpt/feature/checkerinbox/ui/CheckerInboxViewModelTest.kt:65</code></summary>

```kotlin
    private fun TestScope.started(
        inbox: FakeCheckerInboxRepository = FakeCheckerInboxRepository(tasks),
        commands: FakeCheckerInboxCommandRepository = FakeCheckerInboxCommandRepository(inbox),
        access: FakeAccessControl = FakeAccessControl.admin(),
    ) = CheckerInboxViewModel(inbox, commands, access).also { vm ->
        backgroundScope.launch { vm.inbox.collect {} }
        backgroundScope.launch { vm.reschedules.collect {} }
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeCheckerInboxRepository.kt`

```kotlin
class FakeCheckerInboxRepository(
```
Scripted inbox. `tasks` and `reschedules` stream; `FakeCheckerInboxCommandRepository` removes decided tasks from `tasks`.

<details><summary>Used in the template — <code>feature/checkerinbox/src/commonTest/kotlin/kpt/feature/checkerinbox/ui/CheckerInboxViewModelTest.kt:64</code></summary>

```kotlin

    private fun TestScope.started(
        inbox: FakeCheckerInboxRepository = FakeCheckerInboxRepository(tasks),
        commands: FakeCheckerInboxCommandRepository = FakeCheckerInboxCommandRepository(inbox),
        access: FakeAccessControl = FakeAccessControl.admin(),
    ) = CheckerInboxViewModel(inbox, commands, access).also { vm ->
        backgroundScope.launch { vm.inbox.collect {} }
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeClientCommandRepository.kt`

```kotlin
class FakeClientCommandRepository(
```
Test double for `ClientCommandRepository`, owned by the module that owns the CONTRACT.

<details><summary>Used in the template — <code>feature/activate/src/commonTest/kotlin/kpt/feature/activate/ui/ActivateViewModelTest.kt:57</code></summary>

```kotlin
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private val clients = FakeClientCommandRepository()
    private val centers = FakeCenterCommands()
    private val groups = FakeGroupCommands()

    private fun viewModel(id: Int = 7, type: String = Constants.ACTIVATE_GROUP) =
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeClientRepository.kt`

```kotlin
class FakeClientRepository(
```
Test double for `ClientRepository`, owned by the module that owns the CONTRACT — same reasoning as `FakeClientCommandRepository` (see its KDoc for why `core/data` and why `commonMain`).

<details><summary>Used in the template — <code>feature/client/src/commonTest/kotlin/kpt/feature/client/address/ClientAddressViewModelTest.kt:43</code></summary>

```kotlin

    private val addresses = MutableStateFlow<ScreenState<List<ClientAddressEntity>>>(ScreenState.Loading)
    private val repository = FakeClientRepository(addresses = addresses)

    private fun viewModel(clientId: Int = 42) =
        ClientAddressViewModel(repository, SavedStateHandle(mapOf("clientId" to clientId)))
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeCollectionSheetCommandRepository.kt`

```kotlin
class FakeCollectionSheetCommandRepository(
```
Records each individual-sheet save — what was sent, for which request — and answers `result`.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonTest/kotlin/kpt/feature/collectionsheet/ui/run/CollectionRunViewModelTest.kt:85</code></summary>

```kotlin

    private val outbox = MemoryOutbox()
    private val commands = FakeCollectionSheetCommandRepository()

    // Loan 3 is 45 days late on 2026-12-10 (overdue since 2026-10-26); its currency takes amounts in steps of 10.
    private val dashboard = FakeDashboardRepository(
        loansByStatus = mapOf(
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeCollectionSheetRepository.kt`

```kotlin
class FakeCollectionSheetRepository(
```
The individual sheet a test drives through `sheet`; `requested` records every request streamed. The center/group reads are not exercised by any feature yet and answer "nothing".

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonTest/kotlin/kpt/feature/collectionsheet/ui/run/CollectionRunViewModelTest.kt:116</code></summary>

```kotlin
        val vm = CollectionRunViewModel(
            args = RunArgs(RunRequest(RunKind.INDIVIDUAL, null, null, 1, null, "2026-12-10", "")),
            sheets = FakeCollectionSheetRepository(ScreenState.Content(sheet)),
            commands = commands,
            outbox = outbox,
            accessControl = access,
            dashboard = dashboard,
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeDashboardRepository.kt`

```kotlin
class FakeDashboardRepository(
```
Scripted dashboard sources; every stream is a `MutableStateFlow` a test can move. `requested` records each call.

<details><summary>Used in the template — <code>feature/activate/src/commonTest/kotlin/kpt/feature/activate/ui/ActivateViewModelTest.kt:66</code></summary>

```kotlin
            centers,
            groups,
            FakeDashboardRepository(),
            SavedStateHandle(mapOf("id" to id, "type" to type)),
        )

    private fun payload(millis: Long = 1_760_000_000_000L) = ActivatePayload(
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeFormDraftRepository.kt`

```kotlin
class FakeFormDraftRepository : FormDraftRepository
```
In-memory form drafts: `saved` is what a test asserts on.

<details><summary>Used in the template — <code>feature/center/src/commonTest/kotlin/kpt/feature/center/create/CreateCenterViewModelTest.kt:86</code></summary>

```kotlin
    }

    private val drafts = FakeFormDraftRepository()

    private fun vm(
        result: () -> MutationResult<SaveResponse> = { MutationResult.Applied(SaveResponse(), synced = true) },
    ) =
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeGroupRepository.kt`

```kotlin
class FakeGroupRepository(groups: List<Group> = emptyList()) : GroupRepository
```
Scripted group list; the per-group reads return an empty record for the id asked.

<details><summary>Used in the template — <code>feature/center/src/commonTest/kotlin/kpt/feature/center/testing/FakeCenterRepositories.kt:76</code></summary>

```kotlin
}

internal class FakeGroupRepository(
    initial: ScreenState<List<Group>> = ScreenState.Loading,
) : GroupRepository {
    val state = MutableStateFlow(initial)
    private val refreshes = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeLoanCommandRepository.kt`

```kotlin
class FakeLoanCommandRepository(
```
Test double for `LoanCommandRepository` — the loan-side twin of `FakeClientCommandRepository`, for the same reason (the interface names `core/network` DTOs, so the fake belongs beside it).

<details><summary>Used in the template — <code>feature/loan/src/commonTest/kotlin/kpt/feature/loan/approval/LoanApprovalViewModelTest.kt:53</code></summary>

```kotlin

    private fun viewModel(
        commands: FakeLoanCommandRepository = FakeLoanCommandRepository(),
        repository: FakeLoanRepository = FakeLoanRepository(loan = loanState),
        loanId: Int = 7,
    ) = LoanApprovalViewModel(repository, commands, SavedStateHandle(mapOf("loanId" to loanId)))
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeLoanRepository.kt`

```kotlin
class FakeLoanRepository(
```
Test double for `LoanRepository` — same contract-owner reasoning as `FakeClientRepository`: the module that declares the interface owns its fake, so adding a stream breaks it in ONE place instead of in every anonymous `object : LoanRepository` scattered across feature tests. Three screens now share `loanStream` (profile, schedule, transactions) because the schedule and the transactions ARE part of `LoanWithAssociations` — so a fake that hands all three the same supplied flow is not a convenience here, it is the production shape. Unimplemented streams THROW. See `FakeClientRepository`'s KDoc for why that is deliberate.

<details><summary>Used in the template — <code>feature/loan/src/commonTest/kotlin/kpt/feature/loan/approval/LoanApprovalViewModelTest.kt:54</code></summary>

```kotlin
    private fun viewModel(
        commands: FakeLoanCommandRepository = FakeLoanCommandRepository(),
        repository: FakeLoanRepository = FakeLoanRepository(loan = loanState),
        loanId: Int = 7,
    ) = LoanApprovalViewModel(repository, commands, SavedStateHandle(mapOf("loanId" to loanId)))

    @Test
```

</details>

```kotlin
data class TransferTemplateQuery(
```
One `accountTransferTemplate` call, recorded so a test can assert the cascade's questions.

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeNetworkMonitor.kt`

```kotlin
class FakeNetworkMonitor(online: Boolean = true) : NetworkMonitor
```
A `NetworkMonitor` the test switches: set `online` to drive a screen into / out of its offline state.

<details><summary>Used in the template — <code>feature/center/src/commonTest/kotlin/kpt/feature/center/list/CenterListViewModelTest.kt:41</code></summary>

```kotlin
class CenterListViewModelTest {

    private val network = FakeNetworkMonitor()

    private fun repoWith() = FakeCenterRepository().also { it.emit(center(1), center(2)) }

    private val dispatcher = StandardTestDispatcher()
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeNoteRepository.kt`

```kotlin
class FakeNoteRepository(
```
In-memory `NoteRepository` for ViewModel- and screen-level tests.

<details><summary>Used in the template — <code>feature/note/src/commonTest/kotlin/kpt/feature/note/ui/AddEditNoteViewModelTest.kt:48</code></summary>

```kotlin
class AddEditNoteViewModelTest {

    private val repository = FakeNoteRepository()
    private val commands = FakeNoteCommandRepository()
    private val outbox = FakeSubmitOutbox<kpt.core.model.note.NoteDraft>()

    @BeforeTest fun setUp() = Dispatchers.setMain(Dispatchers.Unconfined)
```

</details>

```kotlin
class FakeNoteCommandRepository(
```
In-memory `NoteCommandRepository` that RECORDS every write and replays a scripted outcome.

<details><summary>Used in the template — <code>feature/note/src/commonTest/kotlin/kpt/feature/note/ui/AddEditNoteViewModelTest.kt:49</code></summary>

```kotlin

    private val repository = FakeNoteRepository()
    private val commands = FakeNoteCommandRepository()
    private val outbox = FakeSubmitOutbox<kpt.core.model.note.NoteDraft>()

    @BeforeTest fun setUp() = Dispatchers.setMain(Dispatchers.Unconfined)
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeNotificationRepository.kt`

```kotlin
class FakeNotificationRepository(
```
Scripted notifications; `markAllReadResult` is what the write answers, `markedRead` counts the calls.

<details><summary>Used in the template — <code>feature/notification/src/commonTest/kotlin/kpt/feature/notification/ui/NotificationsViewModelTest.kt:45</code></summary>

```kotlin
    @Test
    fun markAllReadClearsEveryUnreadRow() = runTest(dispatcher) {
        val repo = FakeNotificationRepository(listOf(n(1, "loan", 9, read = false), n(2, "client", 3, read = true)))
        val vm = NotificationsViewModel(repo)
        vm.trySendAction(NotificationsAction.MarkAllRead)
        advanceUntilIdle()
        assertEquals(1, repo.markedRead)
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeOfflineQueueRepository.kt`

```kotlin
class FakeOfflineQueueRepository(
```
Test double for `OfflineQueueRepository`, beside the interface it fakes — same reasoning as `FakeClientRepository`.

<details><summary>Used in the template — <code>feature/loan/src/commonTest/kotlin/kpt/feature/loan/repayment/LoanRepaymentViewModelTest.kt:88</code></summary>

```kotlin
    private fun viewModel(
        commands: FakeLoanCommandRepository = FakeLoanCommandRepository(),
        queue: FakeOfflineQueueRepository = FakeOfflineQueueRepository(pendingLoanRepayments = pending),
        repository: FakeLoanRepository = FakeLoanRepository(
            loan = loanState,
            repaymentTemplate = templateState,
        ),
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeOfflineSyncRepository.kt`

```kotlin
class FakeOfflineSyncRepository(
```
In-memory Offline sync. Every call is recorded in `calls` (`"download:CENTRE:10"`, `"syncNow"`, …) so a test asserts what the screen asked for; `records` / `latestJob` are set directly to drive the screen through its states.

<details><summary>Used in the template — <code>feature/home/src/commonTest/kotlin/kpt/feature/home/dashboard/HomeViewModelTest.kt:151</code></summary>

```kotlin
            reportRepository = reports,
            draftInventory = drafts,
            offlineSyncRepository = FakeOfflineSyncRepository(),
            networkMonitor = network,
            serverConfigRepository = FakeServerConfigRepository(),
            recentRecordsRepository = FakeRecentRecordsRepository(recent),
            clientRepository = clients,
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakePathTrackingRepository.kt`

```kotlin
class FakePathTrackingRepository(paths: List<UserLocation> = emptyList()) : PathTrackingRepository
```
Scripted paths; `requested` records the user id each stream was opened for.

<details><summary>Used in the template — <code>feature/pathtracking/src/commonTest/kotlin/kpt/feature/pathtracking/ui/PathTrackingViewModelTest.kt:43</code></summary>

```kotlin
    @Test
    fun readsTheSignedInUsersOwnPathsNotTheOffice() = runTest(dispatcher) {
        val repo = FakePathTrackingRepository(
            listOf(
                UserLocation(
                    staffId = 1,
                    latLng = """[{"lat":19.4,"lng":-99.1},{"lat":19.5,"lng":-99.2}]""",
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeRecentRecordsRepository.kt`

```kotlin
class FakeRecentRecordsRepository(initial: List<RecentRecord> = emptyList()) : RecentRecordsRepository
```
In-memory recents: `recorded` is everything written, most recent first.

<details><summary>Used in the template — <code>feature/center/src/commonTest/kotlin/kpt/feature/center/detail/CenterDetailViewModelTest.kt:52</code></summary>

```kotlin
        centers: FakeCenterRepository,
        centerId: Int = 7,
    ) = CenterDetailViewModel(centers, SavedStateHandle(mapOf("centerId" to centerId)), FakeRecentRecordsRepository())

    /** The centre's own read, carrying [groups] as its `groupMembers`. */
    private fun FakeCenterRepository.emitMembers(vararg groups: Group) {
        meetingState.value = ScreenState.Content(CenterWithAssociations(id = 7, groupMembers = groups.toList()))
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeRecentSearchesRepository.kt`

```kotlin
class FakeRecentSearchesRepository(initial: Map<String, List<String>> = emptyMap()) : RecentSearchesRepository
```
In memory, with the real rules: newest first, de-duplicated ignoring case, five kept.

<details><summary>Used in the template — <code>feature/home/src/commonTest/kotlin/kpt/feature/home/search/SearchViewModelTest.kt:73</code></summary>

```kotlin
    )
    private val rampur = SearchHit(SearchType.CENTRE, 3, "Rampur Centre", "000000003")
    private val recents = FakeRecentSearchesRepository(mapOf("all" to listOf("Rampur", "Meena Kumari")))
    private val opened = FakeRecentRecordsRepository(listOf(RecentRecord(RecentKind.CLIENT, 12, "Lakshmi Devi")))
    private val everything =
        FakeAccessControl("READ_CLIENT", "READ_GROUP", "READ_CENTER", "READ_LOAN", "READ_SAVINGSACCOUNT")
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeRecurringDepositRepository.kt`

```kotlin
class FakeRecurringDepositRepository(
```
Test double for `RecurringDepositRepository`.

<details><summary>Used in the template — <code>feature/savings/src/commonTest/kotlin/kpt/feature/savings/recurring/RecurringDepositViewModelTest.kt:88</code></summary>

```kotlin
    private fun viewModel(
        commands: FakeRecurringDepositCommandRepository = FakeRecurringDepositCommandRepository(),
        repo: FakeRecurringDepositRepository = FakeRecurringDepositRepository(
            template = MutableStateFlow(ScreenState.Content(template())),
        ),
        clientId: Int = 55,
        drafts: kpt.core.data.testing.FakeFormDraftRepository = kpt.core.data.testing.FakeFormDraftRepository(),
```

</details>

```kotlin
class FakeRecurringDepositCommandRepository(
```
Test double for `RecurringDepositCommandRepository`.

<details><summary>Used in the template — <code>feature/savings/src/commonTest/kotlin/kpt/feature/savings/recurring/RecurringDepositViewModelTest.kt:87</code></summary>

```kotlin

    private fun viewModel(
        commands: FakeRecurringDepositCommandRepository = FakeRecurringDepositCommandRepository(),
        repo: FakeRecurringDepositRepository = FakeRecurringDepositRepository(
            template = MutableStateFlow(ScreenState.Content(template())),
        ),
        clientId: Int = 55,
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeReportRepository.kt`

```kotlin
class FakeReportRepository(
```
Scripted reports: `reports` and `parameters` stream; `options` answer by parameter name; `result` answers a run.

<details><summary>Used in the template — <code>feature/home/src/commonTest/kotlin/kpt/feature/home/dashboard/HomeViewModelTest.kt:132</code></summary>

```kotlin
        val clients: FakeClientRepository = FakeClientRepository(),
    ) {
        val reports = FakeReportRepository()
        val commands = FakeCheckerInboxCommandRepository(inbox)
        val vm = HomeViewModel(
            sessionRepository = FakeSessionRepository(
                User(
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeSavingsAccountRepository.kt`

```kotlin
class FakeSavingsAccountRepository(
```
Test double for `SavingsAccountRepository` — the savings-side twin of `FakeLoanRepository`.

<details><summary>Used in the template — <code>feature/savings/src/commonTest/kotlin/kpt/feature/savings/application/SavingsApplicationViewModelTest.kt:81</code></summary>

```kotlin
    private fun viewModel(
        commands: FakeSavingsCommandRepository = FakeSavingsCommandRepository(),
        repo: FakeSavingsAccountRepository = FakeSavingsAccountRepository(
            savingsProducts = MutableStateFlow(ScreenState.Content(products)),
            applicationTemplate = { template() },
        ),
        ownerId: Int = 31,
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeSavingsCommandRepository.kt`

```kotlin
class FakeSavingsCommandRepository(
```
Test double for `SavingsCommandRepository` — the savings-side twin of `FakeLoanCommandRepository`.

<details><summary>Used in the template — <code>feature/savings/src/commonTest/kotlin/kpt/feature/savings/application/SavingsApplicationViewModelTest.kt:80</code></summary>

```kotlin

    private fun viewModel(
        commands: FakeSavingsCommandRepository = FakeSavingsCommandRepository(),
        repo: FakeSavingsAccountRepository = FakeSavingsAccountRepository(
            savingsProducts = MutableStateFlow(ScreenState.Content(products)),
            applicationTemplate = { template() },
        ),
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeSearchRecordRepository.kt`

```kotlin
class FakeSearchRecordRepository(
```
Test double for `SearchRecordRepository`: `records` is the cached data, `matches` decides which of it a key finds (default: name or description contains the query). `requested` records every key.

<details><summary>Used in the template — <code>feature/searchrecord/src/commonTest/kotlin/kpt/feature/searchrecord/ui/SearchRecordViewModelTest.kt:64</code></summary>

```kotlin
    )

    private val repository = FakeSearchRecordRepository(listOf(home, office, passport))

    private fun viewModel(type: RecordType = RecordType.ADDRESS) =
        SearchRecordViewModel(SavedStateHandle(mapOf("type" to type.name)), repository)
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeSearchRepository.kt`

```kotlin
class FakeSearchRepository : SearchRepository
```
Test double for `SearchRepository`, owned by the module that owns the CONTRACT.

<details><summary>Used in the template — <code>feature/home/src/commonTest/kotlin/kpt/feature/home/search/SearchViewModelTest.kt:52</code></summary>

```kotlin
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private val search = FakeSearchRepository()
    private val lakshmi = SearchHit(
        SearchType.CLIENT,
        12,
        "Lakshmi Devi",
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeServerConfigRepository.kt`

```kotlin
class FakeServerConfigRepository(
```
Test double for `ServerConfigRepository`: `saved` is the persisted preference, so a test reads what a submit actually wrote. `failSaves` models the write failing.

<details><summary>Used in the template — <code>feature/applock/src/commonTest/kotlin/kpt/feature/applock/ui/AppLockViewModelTest.kt:109</code></summary>

```kotlin
        signOutNotice = notice,
        session = FakeSessionRepository(officer),
        serverConfig = FakeServerConfigRepository(),
        dashboard = FakeDashboardRepository(user = record),
    ).also { runCurrent() }

    private fun TestScope.type(model: AppLockViewModel, digits: String) {
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FakeSessionRepository.kt`

```kotlin
class FakeSessionRepository(initial: User = User()) : SessionRepository
```
Test double for `SessionRepository`: `session` is the stored user; an empty `User` is "signed out".

<details><summary>Used in the template — <code>feature/applock/src/commonTest/kotlin/kpt/feature/applock/ui/AppLockViewModelTest.kt:108</code></summary>

```kotlin
        auth = auth,
        signOutNotice = notice,
        session = FakeSessionRepository(officer),
        serverConfig = FakeServerConfigRepository(),
        dashboard = FakeDashboardRepository(user = record),
    ).also { runCurrent() }
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/testing/FineractRejection.kt`

```kotlin
fun fineractRejection(userMessage: String, status: Int = 403): Throwable = RuntimeException(
```
A failed write as it really arrives: Ktor's exception, whose `message` is the request line followed by Fineract's JSON body carrying `userMessage` as the field error.

### `core/data/src/commonMain/kotlin/kpt/core/data/user/AuthTokenBridge.kt`

```kotlin
fun provideAuthTokenSource(preferences: UserPreferencesRepository): AuthTokenSource =
```
Binds the network's `AuthTokenSource` port to where the credential actually lives.

```kotlin
fun provideAuthHeaderBridge(
```
Eager: starts collecting the credential at graph construction. `createdAtStart` is load-bearing. Built lazily, this would construct on first injection — and nothing injects it, because its whole job is a side effect.

### `core/data/src/commonMain/kotlin/kpt/core/data/user/LogoutEvent.kt`

```kotlin
data class LogoutEvent(
```
Result class to share the `loggedOutUserId` of a user that was successfully logged out.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/user/UserLogoutManager.kt:24</code></summary>

```kotlin
     * Observable flow of [LogoutEvent]s
     */
    val logoutEventFlow: SharedFlow<LogoutEvent>

    /**
     * Completely logs out the given [userId], removing all data. The [reason] indicates why the
     * user is being logged out.
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/user/LogoutReason.kt`

```kotlin
sealed class LogoutReason
```
Indicates the reason that the user is being logged out.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/user/UserLogoutManager.kt:30</code></summary>

```kotlin
     * user is being logged out.
     */
    fun logout(userId: Long, reason: LogoutReason)

    /**
     * Partially logs out the given [userId]. All data for the given [userId] will be removed with
     * the exception of basic account data. The [reason] indicates why the user is being logged out.
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/user/UserDataRepository.kt`

```kotlin
interface UserDataRepository
```
Repository interface for managing user preferences with reactive capabilities. This interface provides reactive access to user preferences including theme settings, dark mode configuration, and dynamic color preferences.

<details><summary>Used in the template — <code>feature/onboarding/src/commonMain/kotlin/kpt/feature/onboarding/ui/OnboardingViewModel.kt:40</code></summary>

```kotlin
 */
class OnboardingViewModel(
    private val userDataRepository: UserDataRepository,
    platform: OnboardingPlatform,
) : BaseViewModel<OnboardingState, Nothing, OnboardingAction>(OnboardingState(platform = platform)) {

    override fun handleAction(action: OnboardingAction) {
```

</details>

- `val userData: StateFlow<UserData>` — The whole preference aggregate as hot state, so a screen has a value at first composition.
- `fun userDataStream(scope: CoroutineScope): ScreenDataStream<UserData>` — Store5-backed read of the same preferences, as a `ScreenDataStream`. `userData` stays for the many call sites that just want the current value (auth, theme bootstrap).
- `val authToken: String?` — The stored credential, or null when signed out. Synchronous read; prefer a stream when the value can change under you.
- `val hasPasscode: Boolean` — Whether an app-lock passcode is set. The passcode itself is never readable — see `verifyPasscode`.
- `suspend fun verifyPasscode(candidate: String): Boolean` — True when `candidate` is the app-lock passcode. Slow on purpose; runs off the main thread.
- `val observeLanguage: Flow<LanguageConfig>` — Selected language, re-emitting on change.
- `val observeDarkThemeConfig: Flow<DarkThemeConfig>` — Dark-mode preference as a stream.
- `val observeDynamicColorPreference: Flow<Boolean>` — Whether to derive the palette from platform dynamic colour.
- `val observeScreenCapturePreference: Flow<Boolean>` — Whether screenshots and screen recording are permitted.
- `val observeAnalyticsConsent: Flow<Boolean>` — The user's consent to share usage analytics.
- `val observeCrashReportingConsent: Flow<Boolean>` — The user's consent to send crash reports.
- `suspend fun setAnalyticsConsent(granted: Boolean)` — Records the user's analytics consent — given or withdrawn.
- `suspend fun setCrashReportingConsent(granted: Boolean)` — Records the user's crash-reporting consent — given or withdrawn.
- `suspend fun setLanguage(language: LanguageConfig)` — Persists the app language.
  _…more members; read the file._

### `core/data/src/commonMain/kotlin/kpt/core/data/user/UserLogoutManager.kt`

```kotlin
interface UserLogoutManager
```
Coordinates logout across the app: wipes local state and notifies observers. Centralised so "what must be cleared on logout" is answered once. A feature clearing its own slice is how one gets missed.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/di/RepositoryModule.kt:62</code></summary>

```kotlin
    single<CoroutineScope> { CoroutineScope(SupervisorJob() + Dispatchers.Default) }

    single<UserLogoutManager> { UserLogoutManagerImpl(get(), get(), get()) }

    // KMPPT-107 F1: turn on at-rest encryption for the Room database by keying its SQLCipher driver
    // off the SecureVault data key. The template-owned platformDatabaseModule<T> resolves this with
    // getOrNull(), so BINDING it here is the whole opt-in — no platform builder changes. In the
```

</details>

- `val logoutEventFlow: SharedFlow<LogoutEvent>` — Observable flow of `LogoutEvent`s
- `fun logout(userId: Long, reason: LogoutReason)` — Completely logs out the given `userId`, removing all data. The `reason` indicates why the user is being logged out.
- `fun softLogout(userId: Long, reason: LogoutReason)` — Partially logs out the given `userId`. All data for the given `userId` will be removed with the exception of basic account data. The `reason` indicates why the user is being logged out.

### `core/data/src/commonMain/kotlin/kpt/core/data/user/impl/UserDataRepositoryImpl.kt`

```kotlin
class UserDataRepositoryImpl(
```
Default `UserDataRepository`.

### `core/data/src/commonMain/kotlin/kpt/core/data/user/impl/UserLogoutManagerImpl.kt`

```kotlin
class UserLogoutManagerImpl(
```
Default `UserLogoutManager`: clears every Store cache and draft row, then emits the logout event. Cache-clearing is the load-bearing half — a Store that survives logout would serve the previous user's data to the next one.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/di/RepositoryModule.kt:62</code></summary>

```kotlin
    single<CoroutineScope> { CoroutineScope(SupervisorJob() + Dispatchers.Default) }

    single<UserLogoutManager> { UserLogoutManagerImpl(get(), get(), get()) }

    // KMPPT-107 F1: turn on at-rest encryption for the Room database by keying its SQLCipher driver
    // off the SecureVault data key. The template-owned platformDatabaseModule<T> resolves this with
    // getOrNull(), so BINDING it here is the whole opt-in — no platform builder changes. In the
```

</details>

### `core/data/src/commonMain/kotlin/kpt/core/data/util/SharedFlowExtensions.kt`

```kotlin
fun <T> bufferedMutableSharedFlow(replay: Int = 0): MutableSharedFlow<T> = MutableSharedFlow(
```
Creates a `MutableSharedFlow` with a buffer of `Int.MAX_VALUE` and the given `replay` count.

---

_135 type(s), 338 function(s)/property(ies); 473 carry KDoc at source; 2 authored example(s); 125 live call site(s)._
<!-- api-docs:end -->
