# `core/sync`

> **Layer:** core — fork-owned; a codegen target
> **Corpus surface:** `CORE_SYNC.md`
> **Measured:** 3 Kotlin files, 1 test files

## Principal types

`DataSyncWorker`, `DraftDrainWorker`

<!-- scaffold:end -->
## Contract

**No codegen contract.** Nothing in this module is declared by annotation, so
there is no aggregate to generate and no propagation target. The emission idiom
lives in the corpus surface `CORE_SYNC.md`, which is the authoritative instruction for
generators writing here.

## Instruction surface

`CORE_SYNC.md` in `training-layer/instructions/stream-first/latest/` is the generator-facing
instruction for this module. This guide is the architecture SoT; that surface is how
it reaches codegen. They are kept in step by `/kmp-project-template-retrain`
(STEP CONTRACT-SCAN).

<!-- api-docs:begin module=core/sync sha=54acd083e2aafb39fbfc52d65a65d5b43b1ea698 -->
## API reference

_Generated from `core/sync` at tree `54acd083e2aa` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

### `core/sync/src/commonMain/kotlin/kpt/core/sync/infra/DataSyncWorker.kt`

```kotlin
public class DataSyncWorker(
```
The template's single data-sync worker — template-owned and **empty of any concrete repository**. It implements `Synchronizer` so each `Syncable` it runs can read + write `ChangeListVersions` through `this` without an extra abstraction.

<details><summary>Used in the template — <code>core/sync/src/commonTest/kotlin/kpt/core/sync/SyncableKoinDiscoveryTest.kt:78</code></summary>

```kotlin
        assertTrue(
            koin.getAll<Syncable>().isEmpty(),
            "with no Syncable bound, discovery is empty → DataSyncWorker is a no-op success",
        )
    }
}
```

</details>

### `core/sync/src/commonMain/kotlin/kpt/core/sync/infra/DraftDrainWorker.kt`

```kotlin
public class DraftDrainWorker(
```
The template's default, always-registered OFFLINE-DRAFT drain worker — the SCHEDULED counterpart to the connectivity-edge `OfflineSubmitSyncer` coroutine.

---

_2 type(s), 0 function(s)/property(ies); 2 carry KDoc at source; 0 authored example(s); 1 live call site(s)._
<!-- api-docs:end -->
