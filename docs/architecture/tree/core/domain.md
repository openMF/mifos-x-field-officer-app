# `core/domain`

> **Layer:** core — fork-owned; a codegen target
> **Corpus surface:** `CORE_DOMAIN.md`
> **Measured:** 3 Kotlin files, 1 test files

## Principal types

`CredentialRules`, `ServerConfigRules`, `ValidationFailure`, `ValidationResult`

<!-- scaffold:end -->

## Notes

_Authored prose below this marker is preserved by the scaffolder._

<!-- api-docs:begin module=core/domain sha=d49d02e942f0cfb8a5ecd48db81c86dd0d071735 -->
## API reference

_Generated from `core/domain` at tree `d49d02e942f0` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

### `core/domain/src/commonMain/kotlin/kpt/core/domain/validation/ValidationResult.kt`

```kotlin
sealed interface ValidationFailure
```
Why a value failed validation — a TYPED reason, never a message. The screen maps a failure to a localized string; the rule does not.

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/serverconfig/ServerConfigViewModel.kt:360</code></summary>

```kotlin

    /** Each invalid field and why. */
    val failures: Map<ServerFormField, ValidationFailure?> get() = buildMap {
        if (name.isBlank() || name.trim().length > NAME_MAX) put(ServerFormField.Name, null)
        val parsed = config()
        if (parsed == null) {
            put(ServerFormField.Address, ValidationFailure.MalformedHostname)
```

</details>

```kotlin
sealed interface ValidationResult
```
The outcome of one rule.

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/serverconfig/ServerConfigViewModel.kt:418</code></summary>

```kotlin
}

private fun invalid(result: ValidationResult): ValidationFailure? = (result as? ValidationResult.Invalid)?.failure

/** The form's fields, so a failure can be shown on its own field. */
enum class ServerFormField {
    /** The label. */
```

</details>

```kotlin
fun firstFailureOrNull(vararg results: ValidationResult): ValidationFailure? =
```
The first failure among `results`, or null when all are `ValidationResult.Valid`.

### `core/domain/src/commonMain/kotlin/kpt/core/domain/validation/ValidationRules.kt`

```kotlin
object CredentialRules
```
Sign-in credential rules.

<details><summary>Used in the template — <code>feature/signin/src/commonMain/kotlin/kpt/feature/signin/ui/SignInScreen.kt:378</code></summary>

```kotlin
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None),
                error = if (usernameInvalid) {
                    stringResource(Res.string.feature_signin_error_username_length, CredentialRules.MIN_USERNAME_LENGTH)
                } else {
                    null
                },
                errorIconDescription = stringResource(Res.string.feature_signin_cd_username_error),
```

</details>

- `const val MIN_USERNAME_LENGTH: Int = 4` — Fewest characters a username may have.
- `const val MIN_PASSWORD_LENGTH: Int = 6` — Fewest characters a password may have.
- `fun username(value: String): ValidationResult = when` — Checks a username: required, at least `MIN_USERNAME_LENGTH` characters.
- `fun password(value: String): ValidationResult = when` — Checks a password: required, at least `MIN_PASSWORD_LENGTH` characters.

```kotlin
object ServerConfigRules
```
Fineract server-configuration rules — the five fields the server-config screen edits.

<details><summary>Used in the template — <code>feature/settings/src/commonMain/kotlin/kpt/feature/settings/serverconfig/ServerConfigViewModel.kt:366</code></summary>

```kotlin
            put(ServerFormField.Address, ValidationFailure.MalformedHostname)
        } else {
            invalid(ServerConfigRules.endpoint(parsed.endPoint))?.let { put(ServerFormField.Address, it) }
        }
        invalid(ServerConfigRules.tenant(tenant))?.let { put(ServerFormField.Tenant, it) }
        invalid(ServerConfigRules.port(port))?.let { put(ServerFormField.Port, it) }
        invalid(ServerConfigRules.apiPath(apiPath))?.let { put(ServerFormField.ApiPath, it) }
```

</details>

- `val PORT_RANGE: IntRange = 1..65535` — The ports a server may listen on.
- `fun endpoint(value: String): ValidationResult = when` — Checks a server host name.
- `fun port(value: String): ValidationResult` — Checks a port: a number within `PORT_RANGE`.
- `val parsed = value.toIntOrNull()`
- `fun protocol(value: String): ValidationResult = when` — Checks a protocol: `http://` or `https://`.
- `fun apiPath(value: String): ValidationResult = when` — Checks an API path: it must start and end with `/`.
- `fun tenant(value: String): ValidationResult = when` — Checks a tenant id: letters, digits, `-` and `_` only.

---

_4 type(s), 12 function(s)/property(ies); 15 carry KDoc at source; 0 authored example(s); 4 live call site(s)._
<!-- api-docs:end -->
