# `core/datastore`

> **Layer:** core — fork-owned; a codegen target
> **Corpus surface:** `CORE_DATASTORE.md`
> **Measured:** 22 Kotlin files, 8 test files

## Principal types

`AppLockStore`, `AppReviewPromptState`, `AppReviewPromptStore`, `CollectionLogStore`, `DemoAccountStore`, `DocumentListPreferencesStore`, `ForkPreferencesRepository`, `ForkPreferencesRepositoryImpl`, `LastSentStore`, `OfflineSyncSettingsStore`, `RecentSearchStore`, `SettingsAppLockStore`, `SettingsAppReviewPromptStore`, `SettingsCollectionLogStore`  …and 7 more

<!-- scaffold:end -->

## Notes

_Authored prose below this marker is preserved by the scaffolder._

### The passcode is the vault's credential (KMPPT-106)

`UserPreferencesRepositoryImpl` takes the `SecureVault` and delegates the passcode trio to it:
`hasPasscode` = the vault has a credential, `verifyPasscode` = `vault.unlock` (so it counts toward the
persisted lockout), `setPasscode` = `vault.setCredential`. The passcode is never stored — not even the
KMPPT-102 hash: on start the repository deletes any `passcode` left in the secure record, and a user
who had one sets it again. Signing out (`clearUserData`) removes the credential when the vault is
open, keeping the data key.

<!-- api-docs:begin module=core/datastore sha=b07d39cc8e2269c6c74211de9fc92bd0ede239e3 -->
## API reference

_Generated from `core/datastore` at tree `b07d39cc8e22` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

### `core/datastore/src/commonMain/kotlin/kpt/core/datastore/account/DemoAccountStore.kt`

```kotlin
interface DemoAccountStore
```
Which DEMO account the toolkit is "signed in" as — the template's stand-in for a session. The template has no login, yet `owner-scoped-store` needs a signed-in owner to partition by.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/owner/DemoCurrentOwnerProviders.kt:34</code></summary>

```kotlin
 */
@DataProvider
fun provideCurrentOwner(demoAccounts: DemoAccountStore): CurrentOwner = CurrentOwner {
    demoAccounts.accountId.map { id ->
        StoreReadResponse.Data(OwnerScope(id.toLong()), StoreReadResponseOrigin.SourceOfTruth)
    }
}
```

</details>

- `val accountId: StateFlow<Int>` — The selected demo account id; `DEFAULT_DEMO_ACCOUNT_ID` until the user picks another.
- `fun select(id: Int)` — Switch the demo account. Must be one of `DEMO_ACCOUNT_IDS`.

```kotlin
val DEMO_ACCOUNT_IDS: IntRange = 1..3
```
jsonplaceholder ships ten users; three are enough to show the partition moving.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/owner/impl/DemoAccountRepositoryImpl.kt:23</code></summary>

```kotlin
    private val store: DemoAccountStore,
) : DemoAccountRepository {
    override val accountIds: IntRange = DEMO_ACCOUNT_IDS
    override val accountId: StateFlow<Int> = store.accountId
    override fun select(id: Int) = store.select(id)
}
```

</details>

```kotlin
class SettingsDemoAccountStore(private val settings: Settings) : DemoAccountStore
```
`Settings`-backed, like the other non-secret preferences.

<details><summary>Used in the template — <code>core/datastore/src/commonMain/kotlin/kpt/core/datastore/di/DatastoreModule.kt:54</code></summary>

```kotlin
    // The demo "signed-in" account the owner-scoped stores partition by (Profile tab picks it).
    single<DemoAccountStore> {
        SettingsDemoAccountStore(settings = get<Settings>(named("plain")))
    }

    // Sync state persister — Settings-backed (same store as user prefs).
    // Read by Synchronizer at sync start; written on snapshot/changeList completion.
```

</details>

### `core/datastore/src/commonMain/kotlin/kpt/core/datastore/applock/AppLockStore.kt`

```kotlin
interface AppLockStore
```
_No KDoc at source._

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/applock/AppLockController.kt:107</code></summary>

```kotlin
    private val auth: SecureAuthManager,
    private val wiper: SecureWiper,
    private val store: AppLockStore,
    private val policy: SecurityPolicy,
    private val biometric: BiometricHooks,
) {
    private var wipeNoticePending = false
```

</details>

- `val settings: StateFlow<AppLockSettings>` — The current settings.
- `fun passcode(): PasscodeRecord?` — The stored passcode, or null when none is set.
- `fun setPasscode(record: PasscodeRecord, length: Int)` — Store `record` and the passcode's `length` (digits), so unlock knows it before a digit is typed.
- `fun setBiometricEnabled(enabled: Boolean)` — Turns biometric unlock on or off.
- `fun setAutoLock(timer: AutoLockTimer)` — Stores the auto-lock timer.
- `fun setFailedAttempts(count: Int)` — Stores the wrong-passcode count, so closing the app does not reset it.
- `fun clear()` — Forgets everything that belongs to the signed-in officer. The timer stays.

```kotlin
class SettingsAppLockStore(
```
`Settings`-backed: the same plain and encrypted stores as the other preferences.

<details><summary>Used in the template — <code>feature/applock/src/commonTest/kotlin/kpt/feature/applock/ui/AppLockViewModelTest.kt:88</code></summary>

```kotlin
    private val secure = MapSettings()
    private val repository = AppLockRepository(
        SettingsAppLockStore(plain, secure),
        PasscodeHasher(randomBytes = Random.Default::nextBytes, iterations = 2),
    )
    private val signedIn = MutableStateFlow(true)
    private val gate by lazy { AppLockGate(repository, signedIn, gateScope) }
```

</details>

### `core/datastore/src/commonMain/kotlin/kpt/core/datastore/collect/CollectionLogStore.kt`

```kotlin
interface CollectionLogStore
```
What this phone collected per day (FR-COL-01: Collected · Partly · N of M visited). The server's sheet stops listing a loan once it is paid, so the Today list reads who was visited, and for how much, from here.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/collectionsheet/impl/CollectionSheetCommandRepositoryImpl.kt:74</code></summary>

```kotlin
    private val groupStore: Store<GeneratedSheetKey, CollectionSheetResponse>,
    private val sheets: CollectionSheetRepository,
    private val log: CollectionLogStore,
) : CollectionSheetCommandRepository {

    /** Bumped after every send, so [visitsOn] re-reads the day's record. */
    private val logChanges = MutableStateFlow(0)
```

</details>

- `fun visits(date: String): List<RunRepayment>` — The visits sent for `date` (`yyyy-MM-dd`): one entry per loan, amount 0 for Not paid.
- `fun add(date: String, visits: List<RunRepayment>)` — Adds `visits` to `date`'s record and forgets days older than the last `KEEP_DAYS` recorded.
- `fun clear()` — Forgets every day — on sign-out, so the next officer starts clean.
- `const val KEEP_DAYS = 14` — Days of records kept.

```kotlin
class SettingsCollectionLogStore(private val plainSettings: Settings) : CollectionLogStore
```
`Settings`-backed: one JSON key per day, plus an index of the days kept.

<details><summary>Used in the template — <code>core/datastore/src/commonMain/kotlin/kpt/core/datastore/di/ForkDatastoreModule.kt:62</code></summary>

```kotlin
    }
    single<RecentSearchStore> { SettingsRecentSearchStore(plainSettings = get<Settings>(named("plain"))) }
    single<CollectionLogStore> { SettingsCollectionLogStore(plainSettings = get<Settings>(named("plain"))) }
    single<DocumentListPreferencesStore> {
        SettingsDocumentListPreferencesStore(plainSettings = get<Settings>(named("plain")))
    }
}
```

</details>

### `core/datastore/src/commonMain/kotlin/kpt/core/datastore/di/DatastoreModule.kt`

```kotlin
val DatastoreModule = module
```
Koin module for `core/datastore` — the fork's preference stores, over the plain and secure `Settings` instances that `DatastoreBaseModule` binds. Preferences only.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/di/RepositoryModule.kt:41</code></summary>

```kotlin
 */
val DataModule = module {
    includes(platformModule, CommonModule, DatabaseModule, DatastoreModule, NetworkModule)

    // Every repository's Koin binding, GENERATED from `@RepositoryBinding` on the implementation.
    // Emitted into this same package, so this file needs no import and keeps its zero-demo-reference
    // property — which is what lets a template sync blind-copy it. A stripped fork simply generates
```

</details>

### `core/datastore/src/commonMain/kotlin/kpt/core/datastore/di/ForkDatastoreModule.kt`

```kotlin
val ForkDatastoreModule = module
```
THE FORK'S datastore DI seam. Empty on the neutral template — this is yours to fill. `DatastoreModule` beside it is `owner: template` and FULL-COPIES on a sync, so a binding added there is replaced on the next adopt.

### `core/datastore/src/commonMain/kotlin/kpt/core/datastore/documents/DocumentListPreferencesStore.kt`

```kotlin
interface DocumentListPreferencesStore
```
_No KDoc at source._

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/document/impl/DocumentPreferencesRepositoryImpl.kt:21</code></summary>

```kotlin
@RepositoryBinding(binds = DocumentPreferencesRepository::class)
internal class DocumentPreferencesRepositoryImpl(
    private val store: DocumentListPreferencesStore,
) : DocumentPreferencesRepository {
    override val listPreferences: StateFlow<DocumentListPreferences> = store.preferences

    override fun update(preferences: DocumentListPreferences) = store.update(preferences)
```

</details>

- `val preferences: StateFlow<DocumentListPreferences>` — The stored preferences.
- `fun update(preferences: DocumentListPreferences)` — Stores `preferences`.

```kotlin
class SettingsDocumentListPreferencesStore(private val plainSettings: Settings) : DocumentListPreferencesStore
```
`Settings`-backed, on the same plain store as the other device preferences.

<details><summary>Used in the template — <code>core/datastore/src/commonMain/kotlin/kpt/core/datastore/di/ForkDatastoreModule.kt:64</code></summary>

```kotlin
    single<CollectionLogStore> { SettingsCollectionLogStore(plainSettings = get<Settings>(named("plain"))) }
    single<DocumentListPreferencesStore> {
        SettingsDocumentListPreferencesStore(plainSettings = get<Settings>(named("plain")))
    }
}
```

</details>

### `core/datastore/src/commonMain/kotlin/kpt/core/datastore/offline/LastSentStore.kt`

```kotlin
interface LastSentStore
```
When this phone last had nothing left to send (D6 "Last sent 10:42"). The outbox does not keep sent rows in its live feed, so the time is recorded here by the app-wide tracker the moment the outbox empties after a send.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/offline/LastSentTracker.kt:36</code></summary>

```kotlin
    private val scope: CoroutineScope,
    private val inventory: DraftInventory,
    private val store: LastSentStore,
    private val nowMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    /** The last time a change was sent, epoch millis; null before the first send. */
    val lastSentAtMs: StateFlow<Long?> get() = store.lastSentAtMs
```

</details>

- `val lastSentAtMs: StateFlow<Long?>` — The last time the outbox emptied after a send, epoch millis; null until the first send.
- `fun record(atMs: Long)` — Records `atMs` as the last time everything was sent.

```kotlin
class SettingsLastSentStore(private val plainSettings: Settings) : LastSentStore
```
`LastSentStore` on multiplatform-settings, like `SettingsOfflineSyncSettingsStore`.

<details><summary>Used in the template — <code>core/datastore/src/commonMain/kotlin/kpt/core/datastore/di/ForkDatastoreModule.kt:54</code></summary>

```kotlin
    }
    single<OfflineSyncSettingsStore> { SettingsOfflineSyncSettingsStore(plainSettings = get<Settings>(named("plain"))) }
    single<LastSentStore> { SettingsLastSentStore(plainSettings = get<Settings>(named("plain"))) }
    single<AppLockStore> {
        SettingsAppLockStore(
            plainSettings = get<Settings>(named("plain")),
            secureSettings = get<Settings>(named("secure")),
```

</details>

### `core/datastore/src/commonMain/kotlin/kpt/core/datastore/offline/OfflineSyncSettingsStore.kt`

```kotlin
interface OfflineSyncSettingsStore
```
_No KDoc at source._

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/offline/impl/OfflineSyncRepositoryImpl.kt:67</code></summary>

```kotlin
    private val engine: OfflineSyncEngine,
    private val scheduler: OfflineSyncScheduler,
    private val settingsStore: OfflineSyncSettingsStore,
    private val preferences: ForkPreferencesRepository,
    private val nowMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : OfflineSyncRepository {
```

</details>

- `val settings: StateFlow<RefreshSettings>` — The stored refresh settings.
- `fun update(settings: RefreshSettings)` — Stores `settings`.

```kotlin
class SettingsOfflineSyncSettingsStore(private val plainSettings: Settings) : OfflineSyncSettingsStore
```
`Settings`-backed, on the same plain store as the other device preferences.

<details><summary>Used in the template — <code>core/data/src/commonTest/kotlin/kpt/core/data/offline/OfflineSyncRepositoryTest.kt:168</code></summary>

```kotlin
        engine = engine,
        scheduler = scheduler,
        settingsStore = SettingsOfflineSyncSettingsStore(MapSettings()),
        preferences = preferences,
        nowMs = { NOW },
    )
```

</details>

### `core/datastore/src/commonMain/kotlin/kpt/core/datastore/prefs/AppReviewPromptStore.kt`

```kotlin
data class AppReviewPromptState(
```
What the review policy needs to know at app open, derived from `AppReviewPromptStore`.

```kotlin
interface AppReviewPromptStore
```
Persisted state behind the in-app review prompt — when it was last shown and whether the user already responded.

<details><summary>Used in the template — <code>core/datastore/src/commonMain/kotlin/kpt/core/datastore/di/DatastoreModule.kt:48</code></summary>

```kotlin
    // Review-prompt counters — Settings-backed, DEVICE-scoped (survives sign-out, unlike user prefs).
    // Read once per launch by the app shell, which asks AppReviewConfig whether they justify a prompt.
    single<AppReviewPromptStore> {
        SettingsAppReviewPromptStore(plainSettings = get<Settings>(named("plain")))
    }

    // The demo "signed-in" account the owner-scoped stores partition by (Profile tab picks it).
```

</details>

- `fun recordLaunch(): AppReviewPromptState` — Record an app launch and return the resulting state. Called once per launch from the app shell.
- `fun recordPromptShown()` — Stamp that a prompt was just requested, starting the cooldown. Recorded on REQUEST, not on a completed review, because neither Play nor StoreKit reports whether the user actually reviewed.

```kotlin
class SettingsAppReviewPromptStore(
```
`Settings`-backed `AppReviewPromptStore`, using the same plain store as user preferences.

<details><summary>Used in the template — <code>core/datastore/src/commonMain/kotlin/kpt/core/datastore/di/DatastoreModule.kt:49</code></summary>

```kotlin
    // Read once per launch by the app shell, which asks AppReviewConfig whether they justify a prompt.
    single<AppReviewPromptStore> {
        SettingsAppReviewPromptStore(plainSettings = get<Settings>(named("plain")))
    }

    // The demo "signed-in" account the owner-scoped stores partition by (Profile tab picks it).
    single<DemoAccountStore> {
```

</details>

### `core/datastore/src/commonMain/kotlin/kpt/core/datastore/prefs/ForkPreferencesRepository.kt`

```kotlin
interface ForkPreferencesRepository : UserPreferencesRepository
```
The fork's preference surface: everything the framework has no concept of. Inheritance is the contract — a framework preference cannot be dropped without a compile error, and anything declared here is additive.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/access/impl/AccessControlImpl.kt:29</code></summary>

```kotlin
@RepositoryBinding(binds = AccessControl::class)
internal class AccessControlImpl(
    preferences: ForkPreferencesRepository,
    dispatchers: DispatcherManager,
) : AccessControl {

    override val access: StateFlow<Access> = preferences.fineractUser
```

</details>

- `val fineractUser: StateFlow<User>` — The signed-in Fineract user. Distinct from `userData`, which is the framework's device-level preference record — this is the server's account object (office, staff, roles, permissions).
- `val authHeader: String` — `Basic <key>` for the current `fineractUser`, or empty when signed out. Derived rather than stored: Fineract returns the encoded key as part of authentication, so a second copy in preferences could disagree with the user record it came from.
- `suspend fun updateFineractUser(user: User)` — Stores the signed-in Fineract user.
- `suspend fun clearFineractUser()` — Sign out of Fineract, leaving device preferences (theme, language) intact.
- `val localDataOwner: String?` — Whose data the device holds — server, tenant and username — or null when it holds none.
- `suspend fun setLocalDataOwner(owner: String?)` — Records `localDataOwner`; null once the device's data is gone.

### `core/datastore/src/commonMain/kotlin/kpt/core/datastore/prefs/ForkPreferencesRepositoryImpl.kt`

```kotlin
class ForkPreferencesRepositoryImpl(
```
Fork preferences, delegating every framework preference to the template's implementation. The keys are namespaced `fineract.*` per the seam's contract, so a future framework preference cannot collide with one of these.

<details><summary>Used in the template — <code>core/data/src/commonTest/kotlin/kpt/core/data/access/AccessControlTest.kt:43</code></summary>

```kotlin
        val plain = MapSettings()
        val secure = MapSettings()
        ForkPreferencesRepositoryImpl(
            delegate = UserPreferencesRepositoryImpl(plain, secure, dispatchers),
            plainSettings = plain,
            secureSettings = secure,
            dispatcher = dispatchers,
```

</details>

### `core/datastore/src/commonMain/kotlin/kpt/core/datastore/prefs/UserPreferencesRepository.kt`

```kotlin
interface UserPreferencesRepository
```
Repository interface for managing user preferences with reactive capabilities. This interface provides reactive access to user preferences including theme settings, dark mode configuration, and dynamic color preferences.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/collectionsheet/CollectionRunDataProviders.kt:52</code></summary>

```kotlin
    @FromQualifier(COLLECTION_RUN_OUTBOX_QUALIFIER) outbox: SubmitOutbox<CollectionRunDraft>,
    networkMonitor: NetworkMonitor,
    userPreferences: UserPreferencesRepository,
    commands: CollectionSheetCommandRepository,
): OfflineSubmitSyncer<CollectionRunDraft, CollectionRunResult> =
    OfflineSubmitSyncer<CollectionRunDraft, CollectionRunResult>(
        scope = scope,
```

</details>

- `val userData: StateFlow<UserData>` — The whole preference aggregate as hot state. A StateFlow, not a Flow, because almost every screen reads it during composition and needs a value immediately.
- `val authToken: String?` — The stored credential, or null when signed out. Synchronous read for a caller that already has one in hand; prefer `observeAuthToken` when the value can change under you.
- `val observeAuthToken: Flow<String?>` — The credential as a stream, re-emitting on sign-in and sign-out.
- `val hasPasscode: Boolean` — Whether an app-lock passcode is set. The passcode itself is never readable — see `verifyPasscode`.
- `suspend fun verifyPasscode(candidate: String): Boolean` — True when `candidate` is the app-lock passcode. Only a salted one-way hash is stored (KMPPT-102), so this is the one way to check it. Deliberately slow; it runs off the main thread.
- `val observeLanguage: Flow<LanguageConfig>` — Selected language, re-emitting on change so the locale switch takes effect without a restart.
- `val observeDarkThemeConfig: Flow<DarkThemeConfig>` — Dark-mode preference as a stream.
- `val observeDynamicColorPreference: Flow<Boolean>` — Whether to derive the palette from platform dynamic colour.
- `val observeScreenCapturePreference: Flow<Boolean>` — Whether screenshots and screen recording are permitted.
- `val observeAnalyticsConsent: Flow<Boolean>` — The user's consent to share usage analytics.
- `val observeCrashReportingConsent: Flow<Boolean>` — The user's consent to send crash reports.
- `suspend fun setAuthToken(token: String?)` — Persist `token` into the ENCRYPTED store, or clear it when null. Call on sign-in with the value the auth endpoint returned (for Basic, the base64 of `user:password`; for OAuth, the access token) and on sign-out with null.
- `suspend fun setLanguage(language: LanguageConfig)` — Persists the app language.
- `suspend fun setThemeBrand(themeBrand: ThemeBrand)` — Persists the colour brand.
  _…more members; read the file._

### `core/datastore/src/commonMain/kotlin/kpt/core/datastore/prefs/UserPreferencesRepositoryImpl.kt`

```kotlin
class UserPreferencesRepositoryImpl(
```
Splits user data storage between plain (UI preferences) and secure (credentials/auth state) Settings backends.

<details><summary>Used in the template — <code>core/data/src/commonTest/kotlin/kpt/core/data/access/AccessControlTest.kt:44</code></summary>

```kotlin
        val secure = MapSettings()
        ForkPreferencesRepositoryImpl(
            delegate = UserPreferencesRepositoryImpl(plain, secure, dispatchers),
            plainSettings = plain,
            secureSettings = secure,
            dispatcher = dispatchers,
        )
```

</details>

### `core/datastore/src/commonMain/kotlin/kpt/core/datastore/search/RecentSearchStore.kt`

```kotlin
interface RecentSearchStore
```
Global search's Recent searches (D5), kept per signed-in user so a shared device never mixes officers'.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/search/impl/RecentSearchesRepositoryImpl.kt:25</code></summary>

```kotlin
@RepositoryBinding(binds = RecentSearchesRepository::class)
internal class RecentSearchesRepositoryImpl(
    private val store: RecentSearchStore,
    private val preferences: ForkPreferencesRepository,
) : RecentSearchesRepository {

    /** Bumped on every write: the store is not observable, so this is what makes [recent] re-read it. */
```

</details>

- `fun queries(userId: Long, scope: String): List<String>` — The saved queries for `userId` in `scope` (where search was opened), newest first.
- `fun setQueries(userId: Long, scope: String, queries: List<String>)` — Replaces `userId`'s saved queries in `scope` with `queries`, newest first.

```kotlin
class SettingsRecentSearchStore(private val plainSettings: Settings) : RecentSearchStore
```
`Settings`-backed: one plain key per user, the queries joined by a separator no one types.

<details><summary>Used in the template — <code>core/data/src/commonTest/kotlin/kpt/core/data/search/RecentSearchesRepositoryTest.kt:46</code></summary>

```kotlin
        )
    }
    private val repository = RecentSearchesRepositoryImpl(SettingsRecentSearchStore(plain), preferences)

    @Test
    fun theLastFiveDistinctQueriesNewestFirst() = runTest {
        preferences.updateFineractUser(User(userId = 7))
```

</details>

---

_21 type(s), 46 function(s)/property(ies); 64 carry KDoc at source; 0 authored example(s); 22 live call site(s)._
<!-- api-docs:end -->
