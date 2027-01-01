### Module Graph

```mermaid
%%{
  init: {
    'theme': 'neutral'
  }
}%%

graph LR
  subgraph :core-base
    :core-base:datastore["datastore"]
    :core-base:common["common"]
    :core-base:security["security"]
  end
  :core-base:datastore --> :core-base:common
  :core-base:datastore --> :core-base:security
```

## Two Settings instances + the sync bookkeeping primitive

`core-base/datastore` provides the raw key-value substrate (`multiplatform-settings`) that
`core/datastore`'s `UserPreferencesRepository` is built on:

- **`DatastoreBaseModule`** binds two Koin-qualified `Settings` instances — `named("plain")` for
  ordinary UI/UX prefs, `named("secure")` for anything sensitive (tokens, passcodes).
- **`SecureSettingsFactory`** (expect/actual) builds the `named("secure")` instance per platform:
  Android plain SharedPreferences with values AES-256-GCM encrypted via `core-base/crypto`'s
  `FieldEncryptor` (Keystore key) — the `EncryptingSettings` decorator; it migrates the retired
  `androidx.security.crypto` `EncryptedSharedPreferences` store once on upgrade (KMPPT-99). iOS
  Keychain, Desktop AES-encrypted properties, Web AES-GCM via WebCrypto.
- **`ChangeListVersions`** + **`SyncStatePersister`** — the persisted half of the
  `core-base/data` `Synchronizer` contract: a per-feature `Map<String, Long>` of last-synced
  versions/timestamps, read/written through the `named("plain")` `Settings` instance.

Nothing here is fork-branded — a fork's own preference groups live in `core/datastore`'s
`UserPreferencesRepository`, built on top of the `plain`/`secure` `Settings` this module provides.
