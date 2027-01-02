# `core/`

> **Kind:** Kotlin Multiplatform module group  
> **Measured:** 1650 tracked files — 1427× `.kt`, 75× `.xml`, 35× `.md`, 27× `.ttf`, 26× `.kts`

## Shape

| Path | Files |
|---|---:|
| `core/model/` | 486 |
| `core/data/` | 249 |
| `core/database/` | 248 |
| `core/ui/` | 171 |
| `core/store/` | 155 |
| `core/network/` | 127 |
| `core/designsystem/` | 110 |
| `core/datastore/` | 31 |
| `core/common/` | 30 |
| `core/firebase/` | 14 |
| `core/domain/` | 12 |
| `core/platform/` | 11 |
| `core/sync/` | 5 |
| (files at the root) | 1 |

## Modules

| | |
|---|---|
| `core:common` | 21 Kotlin files — [guide](core/common.md) |
| `core:data` | 240 Kotlin files — [guide](core/data.md) |
| `core:database` | 229 Kotlin files — [guide](core/database.md) |
| `core:datastore` | 22 Kotlin files — [guide](core/datastore.md) |
| `core:designsystem` | 71 Kotlin files — [guide](core/designsystem.md) |
| `core:domain` | 3 Kotlin files — [guide](core/domain.md) |
| `core:firebase` | 6 Kotlin files — [guide](core/firebase.md) |
| `core:model` | 466 Kotlin files — [guide](core/model.md) |
| `core:network` | 117 Kotlin files — [guide](core/network.md) |
| `core:platform` | 5 Kotlin files — [guide](core/platform.md) |
| `core:store` | 128 Kotlin files — [guide](core/store.md) |
| `core:sync` | 3 Kotlin files — [guide](core/sync.md) |
| `core:ui` | 116 Kotlin files — [guide](core/ui.md) |

## Docs in the tree

_Authored beside the code, where the module's own consumers read them._

| Path | |
|---|---|
| `core/common/CONSUMPTION.md` | Consuming `core/common` in a feature |
| `core/common/README.md` | :core:common module |
| `core/data/CONSUMPTION.md` | Consuming `core/data` in a feature |
| `core/data/README.md` |  |
| `core/database/CONSUMPTION.md` | Consuming `core/database` in a feature |
| `core/datastore/CONSUMPTION.md` | Consuming `core/datastore` in a feature |
| `core/datastore/README.md` |  |
| `core/designsystem/CONSUMPTION.md` | Consuming `core/designsystem` in a feature |
| `core/designsystem/README.md` |  |
| `core/domain/CONSUMPTION.md` | Consuming `core/domain` in a feature |
| `core/domain/README.md` |  |
| `core/firebase/CONSUMPTION.md` | Consuming `core/firebase` in a feature |
| `core/firebase/README.md` | :core:firebase module |
| `core/model/CONSUMPTION.md` | Consuming `core/model` in a feature |
| `core/model/README.md` | app-profile/app.yaml |
| `core/network/CONSUMPTION.md` | Consuming `core/network` in a feature |
| `core/network/README.md` |  |
| `core/platform/CONSUMPTION.md` | Consuming `core/platform` in a feature |
| `core/platform/README.md` |  |
| `core/store/CONSUMPTION.md` | Consuming `core/store` in a feature |
| `core/store/README.md` | `core/store` — Consumer Customization Seam |
| `core/ui/CONSUMPTION.md` | Consuming `core/ui` in a feature |
| `core/ui/README.md` |  |

## Guides

_Authored in depth, living in this area's own directory._

- [Store Implementation Guide](core/store-implementation.md)

## Deeper reading

_This page is the map; these are the depth. Both are authored, and linking them is what
stops two descriptions of one thing from drifting apart._

- [Customization surface](../../architecture/cross-cutting/customization-surface.md)
- [Style guide](../../architecture/cross-cutting/style-guide.md)

<!-- tree-scaffold:end -->
## Significance

The fork's own data and design layer, and the seam every feature reads through. It is the answer to
"where does my project's code go" — `core/model` for domain types, `core/network` for API clients,
`core/database` for Room entities and DAOs, `core/store` for the Store5 wiring, `core/data` for the
repositories a feature consumes, `core/designsystem` for brand tokens.

**The dependency order is the architecture.** `network` and `database` and `datastore` sit below
`store`; `store` is consumed by `data`; `data` is what a feature injects. A repository that reads a
DAO directly while its writes go through the store is the split-read defect product-health's Store5
checks exist to catch — the layers are not stylistic.

**What a fork touches:** all of it. `core/store/src/commonMain/kotlin/kpt/core/store/config/KptScreenStateDefaults.kt` brands every empty and
error state in one place, `KptErrorMapper` maps domain errors to copy, and a `@StoreProvider`
annotation is the whole registration — the KSP processors in `tools/` generate the registry, ids,
cache keys, Koin binding and logout purge, so there is no registry to edit and no DI module to
remember.

### Per-module detail

Each module has its own page with a generated API reference and authored notes:
[`docs/architecture/tree/core/`](core/).
