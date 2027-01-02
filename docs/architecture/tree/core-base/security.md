# `core-base/security`

> **Layer:** core-base — framework-shared; generators CONSUME, never write
> **Corpus surface:** `CORE_BASE_SECURITY.md`
> **Measured:** 50 Kotlin files, 12 test files

## Principal types

`AttemptLedger`, `BiometricAuthenticator`, `BiometricKeyBinding`, `BiometricOpenResult`, `BiometricResult`, `BiometricSealResult`, `BiometricUnlockResult`, `CertificatePinConfig`, `DeepLinkValidator`, `FailedAttemptTracker`, `FailureAction`, `ForegroundActivity`, `InMemoryAttemptLedger`, `PasscodeHasher`  …and 16 more

<!-- scaffold:end -->

## Notes

_Authored prose below this marker is preserved by the scaffolder._

### Deep links are denied by default (KMPPT-105)

Inbound links reach the app through cmp-deep-link's `DeepLinkHandler`; `RootNavScreen` passes each one
through `SecureNavHandler` **before** `ForkDeepLinkRegistry.route` sees it, and drops what it refuses.
The app shell binds `DeepLinkValidator(AppSecurityConfig.DEEP_LINK_SCHEMES, AppSecurityConfig.DEEP_LINK_HOSTS)`
over this module's deny-all default, from `app-profile/app.yaml#security.deep_links`:

```yaml
security:
  deep_links:
    schemes: [myapp, https]          # myapp://… and verified App Links / Universal Links
    hosts: [example.com, "*.example.com"]   # https only; *.x = subdomains, not x itself
```

Both lists empty (the template) = no deep link is routed. The parse is strict and refuses anything it
would have to guess about: user info (`https://trusted@evil/`), percent-encoded or IP or non-DNS hosts,
whitespace, control characters, backslashes, a non-numeric port, links over 2048 characters. A refusal
is logged with its reason only, never the link, which can carry tokens. `syncForkConfig` fails on a
malformed scheme or host, and on hosts declared without `https`.

### `SensitiveString` never hands out a `String`

Read a secret inside `read { chars -> }` or take `toUtf8Bytes()` (a copy the caller wipes); compare
with `matches()`, which takes the same time wherever the values differ. `close()` zeroes the buffer and
every read after it throws. `fromChars()` copies a password field's buffer and zeroes the original.
`value()` is deprecated: it returns a `String`, which cannot be wiped.

### The vault holds the data key (KMPPT-106)

`SecureVault` owns one random 256-bit data key per install; local data is encrypted under it (the
database adopts it in KMPPT-107). Modules above `core-base` observe `vault.state` and call the vault;
none of them ever sees the key.

- **With a credential** — the app-lock passcode in the template, the account password in a fork with
  sign-in — the key is stored only as `dataKey XOR PBKDF2(credential, salt)`, next to a check value
  (HMAC of the key), inside the `secure` Settings, which the platform encrypts and authenticates with a
  non-exportable device key. `unlock()` accepts a credential only if the derived key reproduces the
  check value, so a wrong credential never yields the data key, and the credential is never stored.
- **Without a credential** (app lock off) the key is held by the device key alone and the vault is
  always open (`VaultState.NoCredential`). `setCredential` adds one without changing the key;
  `removeCredential` (needs an unlocked vault) drops it, again keeping the key.
- **Lockout survives a restart.** `FailedAttemptTracker` keeps its count and the end of the current
  delay in a `AttemptLedger`; the app binds `VaultAttemptLedger`, stored beside the vault record. From
  `SecurityPolicy.lockAfterFailedAttempts` each failure starts a delay (`lockoutDelaysSeconds`, default
  30 s → 1 min → 5 min → 15 min); an attempt during a delay is refused unchecked. At
  `wipeAfterFailedAttempts` every `WipeTarget` is destroyed — the vault registers one, so the data key
  goes with them.
- **Forgotten credential:** `reset()` wipes every target and the app starts over. A fork re-syncs from
  its server after sign-in; anything only stored locally is lost. After any wipe the app must restart.
- **Biometric unlock** seals a copy of the data key with a key the OS releases only after a match
  (`BiometricKeyBinding`, implemented by `BiometricAuthenticator`): Android — a Keystore AES-GCM key
  with `setUserAuthenticationRequired` + `setInvalidatedByBiometricEnrollment`, used through
  `BiometricPrompt.CryptoObject`; Apple — a Keychain item with `biometryCurrentSet` access control.
  Adding or removing a fingerprint or face destroys that key: `unlockWithBiometric` then returns
  `Invalidated`, biometric unlock turns off, and the credential is required.
- **`SecurityGate`** is mounted by `cmp-navigation`'s `ComposeApp` around the whole app. An unlock starts
  the session; idling past `sessionTimeoutMinutes` locks the vault (the key is zeroed in memory), and
  root navigation shows the lock screen (`cmp-navigation/applock`).

<!-- api-docs:begin module=core-base/security sha=8e9d9f3a712bb2fa8673b3194f12482f22b166a7 -->
## API reference

_Generated from `core-base/security` at tree `8e9d9f3a712b` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

This module is **framework-shared and read-only to generators** (D9). Everything below is
something a feature CALLS; re-declaring one of these in `core/**` is the duplicate-the-
framework defect. A change here is a TEMPLATE change and flows upstream as a draft PR
(RULE-TEMPLATE-MODULE-FIX-UPSTREAM-001), never a local fix.

### `core-base/security/src/commonMain/kotlin/kpt/core/base/security/BiometricAuthenticator.kt`

```kotlin
expect class BiometricAuthenticator() : BiometricKeyBinding
```
Platform-agnostic biometric authentication interface.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/applock/BiometricUnlock.kt:67</code></summary>

```kotlin

/** [BiometricUnlock] over core-base/security's [BiometricAuthenticator]. */
class DeviceBiometricUnlock(private val authenticator: BiometricAuthenticator) : BiometricUnlock {
    override val method: BiometricMethod = platformBiometricMethod

    override fun isAvailable(): Boolean = authenticator.isAvailable()
```

</details>

```kotlin
sealed class BiometricResult
```
The outcome of one biometric prompt.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/applock/BiometricUnlock.kt:73</code></summary>

```kotlin

    override suspend fun authenticate(reason: String): BiometricOutcome = when (authenticator.authenticate(reason)) {
        BiometricResult.Success -> BiometricOutcome.Success
        is BiometricResult.Failure -> BiometricOutcome.Rejected
        BiometricResult.Cancelled -> BiometricOutcome.Cancelled
        BiometricResult.Unavailable -> BiometricOutcome.Unavailable
    }
```

</details>

### `core-base/security/src/commonMain/kotlin/kpt/core/base/security/BiometricKeyBinding.kt`

```kotlin
interface BiometricKeyBinding
```
Seals a secret with a key the OS releases only after a biometric match, and invalidates when the enrolled biometrics change.

<details><summary>Used in the template — <code>core/data/src/commonTest/kotlin/kpt/core/data/applock/AppLockControllerTest.kt:163</code></summary>

```kotlin

/** No biometric on the test device. */
private object NoBiometric : BiometricKeyBinding {
    override fun canBindKey(): Boolean = false
    override suspend fun seal(secret: ByteArray, reason: String): BiometricSealResult = BiometricSealResult.Unavailable
    override suspend fun open(sealed: ByteArray, reason: String): BiometricOpenResult = BiometricOpenResult.Unavailable
    override fun forget() = Unit
```

</details>

- `fun canBindKey(): Boolean` — Whether a biometric strong enough to bind a key is enrolled now.
- `suspend fun seal(secret: ByteArray, reason: String): BiometricSealResult` — Seals `secret` with the biometric-bound key, creating the key (and replacing any earlier one). `secret` is zeroed. Android prompts to do this; iOS does not.
- `suspend fun open(sealed: ByteArray, reason: String): BiometricOpenResult` — Prompts for a biometric and returns the secret `sealed` holds.
- `fun forget()` — Deletes the biometric-bound key. Whatever it sealed can no longer be opened.

```kotlin
sealed interface BiometricSealResult
```
The outcome of `BiometricKeyBinding.seal`.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/applock/AppLockController.kt:212</code></summary>

```kotlin
    /** Turns biometric unlock on after sealing the data key; returns whether it succeeded. */
    suspend fun enableBiometric(reason: String): Boolean {
        val sealed = vault.enableBiometric(reason) is kpt.core.base.security.BiometricSealResult.Sealed
        if (sealed) biometric.rememberEnrollment()
        return sealed
    }
```

</details>

```kotlin
sealed interface BiometricOpenResult
```
The outcome of `BiometricKeyBinding.open`.

<details><summary>Used in the template — <code>core/data/src/commonTest/kotlin/kpt/core/data/applock/AppLockControllerTest.kt:166</code></summary>

```kotlin
    override fun canBindKey(): Boolean = false
    override suspend fun seal(secret: ByteArray, reason: String): BiometricSealResult = BiometricSealResult.Unavailable
    override suspend fun open(sealed: ByteArray, reason: String): BiometricOpenResult = BiometricOpenResult.Unavailable
    override fun forget() = Unit
}

private class InMemoryAppLockStore : AppLockStore {
```

</details>

### `core-base/security/src/commonMain/kotlin/kpt/core/base/security/BuildInfo.kt`

```kotlin
fun declareReleaseBuild(isRelease: Boolean)
```
Records whether this is a release build, from a BUILD-TIME flag the app knows and a library does not (Android `BuildConfig.DEBUG`). Called once at startup by `initKoin`; from then on it is the answer `isReleaseBuild` gives on every platform.

```kotlin
fun isReleaseBuild(): Boolean = declaredRelease ?: platformIsReleaseBuild()
```
Whether this is a release build: the value declared at startup (`declareReleaseBuild`), else the platform's own signal.

### `core-base/security/src/commonMain/kotlin/kpt/core/base/security/CertificatePinConfig.kt`

```kotlin
data class CertificatePinConfig(
```
Configuration for TLS certificate pinning per hostname. Consumer apps must configure pins for their API domains.

<details><summary>Used in the template — <code>core-base/network/src/androidMain/kotlin/kpt/core/base/network/KtorHttpClient.android.kt:46</code></summary>

```kotlin
 */
fun httpClient(
    pinConfig: CertificatePinConfig,
    config: HttpClientConfig<*>.() -> Unit,
) = HttpClient(OkHttp) {
    if (pinConfig.pins.isNotEmpty()) {
        engine {
```

</details>

### `core-base/security/src/commonMain/kotlin/kpt/core/base/security/DeepLinkValidator.kt`

```kotlin
class DeepLinkValidator(
```
Decides whether an inbound deep link may be routed. **Deny by default**: a link is accepted only when its scheme is in `allowedSchemes` and, for `http`/`https` links (App Links, Universal Links), its host is in `allowedHosts`.

<details><summary>Used in the template — <code>core-base/security/src/commonMain/kotlin/kpt/core/base/security/SecureNavHandler.kt:21</code></summary>

```kotlin
 */
class SecureNavHandler(
    private val validator: DeepLinkValidator,
) {
    /** Returns true if the deep link URI passes validation. */
    fun isDeepLinkSafe(uri: String): Boolean = validator.isValid(uri)
```

</details>

### `core-base/security/src/commonMain/kotlin/kpt/core/base/security/FailedAttemptTracker.kt`

```kotlin
class FailedAttemptTracker(
```
Tracks failed authentication attempts, imposes an increasing delay once the lockout threshold is reached, and wipes local data at the wipe threshold. The count and the end of the current delay live in `ledger`.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/applock/AppLockController.kt:104</code></summary>

```kotlin
class AppLockController(
    private val vault: SecureVault,
    private val tracker: FailedAttemptTracker,
    private val auth: SecureAuthManager,
    private val wiper: SecureWiper,
    private val store: AppLockStore,
    private val policy: SecurityPolicy,
```

</details>

```kotlin
interface AttemptLedger
```
Where `FailedAttemptTracker` keeps its state. A real ledger must survive an app restart and resist editing, or the attempt limit can be reset from outside the app.

<details><summary>Used in the template — <code>core-base/security/src/commonMain/kotlin/kpt/core/base/security/SecureVault.kt:486</code></summary>

```kotlin
 * so killing the app does not reset the count and editing the file does not either.
 */
class VaultAttemptLedger(private val store: VaultStore) : AttemptLedger {
    override val failedCount: Int get() = read().first
    override val lockedUntilMillis: Long get() = read().second

    override fun save(failedCount: Int, lockedUntilMillis: Long) {
```

</details>

- `val failedCount: Int` — Consecutive failed attempts.
- `val lockedUntilMillis: Long` — End of the current lockout delay in epoch milliseconds, or 0.
- `fun save(failedCount: Int, lockedUntilMillis: Long)` — Replaces both values in one write.

```kotlin
class InMemoryAttemptLedger : AttemptLedger
```
A ledger that forgets everything when the process ends. For tests; the app uses `VaultAttemptLedger`.

<details><summary>Used in the template — <code>core/data/src/commonTest/kotlin/kpt/core/data/applock/AppLockControllerTest.kt:59</code></summary>

```kotlin
        val session = SessionManager(policy, clock = { now })
        val wiper = SecureWiper(listOf(WipeTarget("vault-store") { store.clear() }))
        val tracker = FailedAttemptTracker(policy, wiper, ledger = InMemoryAttemptLedger(), clock = { now })
        val vault = SecureVault(
            store = store,
            tracker = tracker,
            biometric = NoBiometric,
```

</details>

```kotlin
enum class FailureAction
```
What the tracker did in response to a failed attempt — the caller's cue for what to show next. Escalates in order: the attempt was counted, a lockout delay started, or the local data was wiped after the final permitted attempt.

<details><summary>Used in the template — <code>core-base/security/src/commonMain/kotlin/kpt/core/base/security/SecureAuthManager.kt:48</code></summary>

```kotlin
     * or [FailureAction.DATA_WIPED].
     */
    fun onAuthFailure(): FailureAction =
        failedAttemptTracker.recordFailure()

    /** True if the user has exceeded the lockout threshold. */
    val isLockedOut: Boolean get() = failedAttemptTracker.isLockedOut
```

</details>

### `core-base/security/src/commonMain/kotlin/kpt/core/base/security/PasscodeHasher.kt`

```kotlin
class PasscodeHasher(
```
One-way hashing for the app-lock passcode. The passcode itself is never stored: only `pbkdf2-sha256$<iterations>$<salt>$<hash>` (Base64), with a fresh random salt per passcode.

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

### `core-base/security/src/commonMain/kotlin/kpt/core/base/security/SecureAuthManager.kt`

```kotlin
class SecureAuthManager(
```
Unified authentication manager that coordinates failure tracking, session lifecycle, and biometric authentication.

<details><summary>Example</summary>

```kotlin
val authManager: SecureAuthManager = koinInject()
// on wrong password:
val action = authManager.onAuthFailure()
// on correct password:
authManager.onAuthSuccess()
```

</details>

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/applock/AppLockController.kt:105</code></summary>

```kotlin
    private val vault: SecureVault,
    private val tracker: FailedAttemptTracker,
    private val auth: SecureAuthManager,
    private val wiper: SecureWiper,
    private val store: AppLockStore,
    private val policy: SecurityPolicy,
    private val biometric: BiometricHooks,
```

</details>

### `core-base/security/src/commonMain/kotlin/kpt/core/base/security/SecureNavHandler.kt`

```kotlin
class SecureNavHandler(
```
Deep link security handler wrapping `DeepLinkValidator`. Provides a clean API for navigation code to validate incoming deep links before processing them.

<details><summary>Used in the template — <code>core-base/security/src/commonMain/kotlin/kpt/core/base/security/di/SecurityModule.kt:70</code></summary>

```kotlin
    single { SessionManager(get()) }
    single { DeepLinkValidator() }
    single { SecureNavHandler(get()) }
    single { SecureAuthManager(get(), get(), get()) }
    single { PasscodeHasher(randomBytes = get<SecureRandom>()::nextBytes) }
}
```

</details>

### `core-base/security/src/commonMain/kotlin/kpt/core/base/security/SecureVault.kt`

```kotlin
class SecureVault(
```
_No KDoc at source._

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/applock/AppLockController.kt:103</code></summary>

```kotlin
 */
class AppLockController(
    private val vault: SecureVault,
    private val tracker: FailedAttemptTracker,
    private val auth: SecureAuthManager,
    private val wiper: SecureWiper,
    private val store: AppLockStore,
```

</details>

```kotlin
sealed interface VaultState
```
What the vault is doing now.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/applock/AppLockController.kt:120</code></summary>

```kotlin
        val state = vault.state.value
        return AppLockSettings(
            hasPasscode = state !is VaultState.NoCredential,
            biometricEnabled = when (state) {
                is VaultState.Locked -> state.biometricEnabled
                is VaultState.Unlocked -> state.biometricEnabled
                VaultState.NoCredential -> false
```

</details>

```kotlin
sealed interface UnlockResult
```
The outcome of `SecureVault.unlock`.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/applock/AppLockController.kt:179</code></summary>

```kotlin
        }
        return when (result) {
            UnlockResult.Unlocked -> {
                auth.onAuthSuccess()
                PasscodeCheck.Correct
            }
            UnlockResult.Wiped -> {
```

</details>

```kotlin
sealed interface BiometricUnlockResult
```
The outcome of `SecureVault.unlockWithBiometric`.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/applock/AppLockController.kt:199</code></summary>

```kotlin
    /** Opens the vault with biometric. [EnrollmentChanged][BiometricOutcome.EnrollmentChanged] when it was reset. */
    suspend fun unlockBiometric(reason: String): BiometricOutcome = when (vault.unlockWithBiometric(reason)) {
        BiometricUnlockResult.Unlocked -> {
            biometric.rememberEnrollment()
            auth.onAuthSuccess()
            BiometricOutcome.Success
        }
```

</details>

```kotlin
class VaultLockedException : IllegalStateException("The vault is locked")
```
The vault holds a credential and has not been unlocked.

<details><summary>Used in the template — <code>core-base/security/src/commonTest/kotlin/kpt/core/base/security/SecureVaultTest.kt:97</code></summary>

```kotlin
        val key = vault.databaseKey()
        vault.lock()
        assertFailsWith<VaultLockedException> { vault.databaseKey() }
        assertEquals(UnlockResult.Unlocked, vault.unlock("2580"))
        assertContentEquals(key, vault.databaseKey(), "the same key is available again after unlock")
    }
```

</details>

```kotlin
interface VaultStore
```
Where the vault keeps its record and attempt ledger. Must be encrypted and integrity-protected by a device key — in the app it is the secure settings (`SettingsVaultStore`).

<details><summary>Used in the template — <code>core/data/src/commonTest/kotlin/kpt/core/data/applock/AppLockControllerTest.kt:149</code></summary>

```kotlin

/** A vault store in a map; `clear()` is its wipe. */
private class InMemoryVaultStore : VaultStore {
    private val values = mutableMapOf<String, String>()
    val isEmpty: Boolean get() = values.isEmpty()
    override fun get(key: String): String? = values[key]
    override fun put(key: String, value: String) {
```

</details>

- `fun get(key: String): String?` — The value stored under `key`, or null.
- `fun put(key: String, value: String)` — Stores `value` under `key`, replacing any earlier value.
- `fun remove(key: String)` — Deletes `key`.

```kotlin
class VaultAttemptLedger(private val store: VaultStore) : AttemptLedger
```
The attempt ledger kept in the `VaultStore`, beside the vault record. Persisted and integrity-protected, so killing the app does not reset the count and editing the file does not either.

<details><summary>Used in the template — <code>core/datastore/src/commonTest/kotlin/kpt/core/datastore/prefs/TestVault.kt:35</code></summary>

```kotlin
    return SecureVault(
        store = store,
        tracker = FailedAttemptTracker(SecurityPolicy(), wiper, ledger = VaultAttemptLedger(store)),
        biometric = NoBiometric,
        secureWiper = wiper,
        randomBytes = Random::nextBytes,
        iterations = 10,
```

</details>

### `core-base/security/src/commonMain/kotlin/kpt/core/base/security/SecureWiper.kt`

```kotlin
class SecureWiper(private val targets: List<WipeTarget>)
```
Destroys local sensitive data: the encryption key, the secure settings and the database files. It runs every `WipeTarget` registered in Koin.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/applock/AppLockController.kt:106</code></summary>

```kotlin
    private val tracker: FailedAttemptTracker,
    private val auth: SecureAuthManager,
    private val wiper: SecureWiper,
    private val store: AppLockStore,
    private val policy: SecurityPolicy,
    private val biometric: BiometricHooks,
) {
```

</details>

```kotlin
class WipeIncompleteException(
```
A wipe did not destroy everything it was asked to. `failedTargets` names what may still hold data; empty means nothing was registered to wipe, which is itself a failure.

<details><summary>Used in the template — <code>core-base/security/src/commonTest/kotlin/kpt/core/base/security/SecureWiperTest.kt:55</code></summary>

```kotlin
        )

        val failure = assertFailsWith<WipeIncompleteException> { wiper.wipeSecureStorage() }

        assertEquals(listOf("field encryption key"), failure.failedTargets)
        assertTrue(databaseDeleted, "one failing target must not leave the rest unwiped")
    }
```

</details>

### `core-base/security/src/commonMain/kotlin/kpt/core/base/security/SecurityGate.kt`

```kotlin
fun SecurityGate(
```
Root security composable that auto-wires all runtime security behavior. `cmp-navigation`'s `ComposeApp` mounts it around the whole app (KMPPT-106); before that it was used nowhere.

<details><summary>Example</summary>

```kotlin
@Composable
fun App() {
    SecurityGate {
        AppTheme { NavHost(...) }
    }
}
```

</details>

<details><summary>Used in the template — <code>core-base/security/src/commonMain/kotlin/kpt/core/base/security/SecurityState.kt:44</code></summary>

```kotlin
 */
val LocalSecurityState = staticCompositionLocalOf<SecurityState> {
    error("No SecurityState provided - wrap your app with SecurityGate")
}
```

</details>

### `core-base/security/src/commonMain/kotlin/kpt/core/base/security/SecurityPolicy.kt`

```kotlin
data class SecurityPolicy(
```
Configurable security policy. Consumer apps can adjust thresholds based on their risk profile.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/applock/AppLockController.kt:108</code></summary>

```kotlin
    private val wiper: SecureWiper,
    private val store: AppLockStore,
    private val policy: SecurityPolicy,
    private val biometric: BiometricHooks,
) {
    private var wipeNoticePending = false
```

</details>

### `core-base/security/src/commonMain/kotlin/kpt/core/base/security/SecurityState.kt`

```kotlin
class SecurityState
```
Observable security state exposed to the UI layer via `LocalSecurityState`. Updated automatically by `SecurityGate`.

<details><summary>Used in the template — <code>core-base/security/src/commonMain/kotlin/kpt/core/base/security/SecurityGate.kt:65</code></summary>

```kotlin
    val sessionManager = koinInject<SessionManager>()
    val vault = koinInject<SecureVault>()
    val securityState = remember { SecurityState() }

    val isSessionActive by sessionManager.isSessionActive.collectAsState()
    val vaultState by vault.state.collectAsState()
    securityState.isSessionActive = isSessionActive
```

</details>

```kotlin
val LocalSecurityState = staticCompositionLocalOf<SecurityState>
```
CompositionLocal providing `SecurityState` to the composable tree. Provided by `SecurityGate`. Throws if accessed outside of a SecurityGate.

<details><summary>Used in the template — <code>core-base/security/src/commonMain/kotlin/kpt/core/base/security/SecurityGate.kt:121</code></summary>

```kotlin
        },
    ) {
        CompositionLocalProvider(LocalSecurityState provides securityState) {
            content()
        }
    }
}
```

</details>

### `core-base/security/src/commonMain/kotlin/kpt/core/base/security/SensitiveString.kt`

```kotlin
class SensitiveString(private val chars: CharArray) : AutoCloseable
```
A secret (password, passcode, token) held in a `CharArray` that `close` overwrites with zeros.

<details><summary>Example</summary>

```kotlin
SensitiveString.fromChars(passwordField).use { secret ->
    val bytes = secret.toUtf8Bytes()
    try { vault.unlock(bytes) } finally { bytes.fill(0) }
}
```

</details>

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/applock/AppLockController.kt:155</code></summary>

```kotlin

    /** Stores [passcode] as the credential and closes it; the vault wraps the data key, the digits are never stored. */
    suspend fun setPasscode(passcode: SensitiveString) {
        val bytes = passcode.toUtf8Bytes()
        try {
            vault.setCredential(bytes)
            store.setPasscodeLength(bytes.size)
```

</details>

### `core-base/security/src/commonMain/kotlin/kpt/core/base/security/SessionManager.kt`

```kotlin
class SessionManager(
```
Manages user session lifecycle with inactivity timeout. Call `touch` on every user interaction to reset the inactivity timer. Call `checkTimeout` periodically (e.g., on app foreground) to verify the session hasn't expired.

<details><summary>Used in the template — <code>core/data/src/commonTest/kotlin/kpt/core/data/applock/AppLockControllerTest.kt:57</code></summary>

```kotlin
        var now = 1_000_000L
        val store = InMemoryVaultStore()
        val session = SessionManager(policy, clock = { now })
        val wiper = SecureWiper(listOf(WipeTarget("vault-store") { store.clear() }))
        val tracker = FailedAttemptTracker(policy, wiper, ledger = InMemoryAttemptLedger(), clock = { now })
        val vault = SecureVault(
            store = store,
```

</details>

### `core-base/security/src/commonMain/kotlin/kpt/core/base/security/SettingsVaultStore.kt`

```kotlin
class SettingsVaultStore(private val settings: Settings) : VaultStore
```
The `VaultStore` over the app's `secure` `Settings` — plain SharedPreferences with values AES-GCM encrypted by `FieldEncryptor` under a Keystore key on Android (KMPPT-99), the Keychain on Apple, an AES-GCM file on desktop, WebCrypto on the web. Each of those encrypts and authenticates what it stores with a device key the app cannot export, which is what puts the vault record "under the device key" and makes the attempt ledger tamper-evident. The secure settings are a wipe target of their own, so a wipe clears the vault record twice over.

<details><summary>Used in the template — <code>core/datastore/src/commonTest/kotlin/kpt/core/datastore/prefs/TestVault.kt:31</code></summary>

```kotlin
 */
internal fun testVault(secure: Settings): SecureVault {
    val store = SettingsVaultStore(secure)
    val wiper = SecureWiper(listOf(WipeTarget("secure settings") { secure.clear() }))
    return SecureVault(
        store = store,
        tracker = FailedAttemptTracker(SecurityPolicy(), wiper, ledger = VaultAttemptLedger(store)),
```

</details>

### `core-base/security/src/commonMain/kotlin/kpt/core/base/security/TamperDetector.kt`

```kotlin
expect class TamperDetector()
```
Detects runtime environment tampering such as root/jailbreak, debugger attachment, and signature mismatch. Each platform provides its own detection heuristics via `expect/actual`.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/security/impl/TamperDeviceIntegrity.kt:24</code></summary>

```kotlin
@RepositoryBinding(binds = DeviceIntegrity::class)
class TamperDeviceIntegrity(
    private val detector: TamperDetector,
) : DeviceIntegrity {
    override fun snapshot(): DeviceIntegritySnapshot = DeviceIntegritySnapshot(
        compromised = detector.isDeviceCompromised(),
        debuggerAttached = detector.isDebuggerAttached(),
```

</details>

### `core-base/security/src/commonMain/kotlin/kpt/core/base/security/di/SecurityModule.kt`

```kotlin
val SecurityModule = module
```
Zero-config security Koin module. Auto-detects build type via platform-specific `kpt.core.base.security.isReleaseBuild` and registers all security components with sensible defaults.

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

```kotlin
expect val platformSecurityModule: Module
```
Per-target security bindings supplied by each `actual` — the keystore/keychain backing and the platform biometric prompt.

---

_29 type(s), 16 function(s)/property(ies); 44 carry KDoc at source; 3 authored example(s); 32 live call site(s)._
<!-- api-docs:end -->
