# Role-based access — who sees which feature and action

A user without the permission for a feature or an action does not see it: no tab, no menu row, no
button. This folder holds the source of truth that decision is made from, and this page explains the
whole path so a new feature is wired the same way.

Jira: MIFOSAC-735 (epic), MIFOSAC-792 (rules).

## The pieces

| Piece | Where | What it is |
|---|---|---|
| Server catalogue snapshot | `fineract-permissions.json` | `GET /v1/permissions`, taken with an admin login (a field officer gets 403). Every row: `grouping`, `entityName`, `actionName`, `code`. |
| Covered features | `features.txt` | The `entityName`s the app has screens for. |
| Generated catalogue | `core/model/.../access/PermissionCatalogueGenerated.kt` | `PermissionGrouping`, `AppFeature` (= `entityName`), `UserAction` (= `actionName`) and one `AppPermission` per server row of a covered feature. Generated — do not edit. |
| Rules | `core/model/.../access/PermissionRules.kt` | Fineract's own rules: an action needs its code or `ALL_FUNCTIONS`; READ also passes with `ALL_FUNCTIONS_READ`; a maker-checker approval needs `<code>_CHECKER`, `CHECKER_SUPER_USER` or `ALL_FUNCTIONS`. A pair the catalogue does not define is always denied. |
| `Access` | `core/model/.../access/Access.kt` | The user's permissions as yes/no questions. The list itself is private and `toString()` prints only its size. |
| `AccessControl` | `core/data/.../access/` | The one reader of the stored session. `access: StateFlow<Access>` changes on sign-in and sign-out. |
| `LocalAccess` | `core/ui/.../access/LocalAccess.kt` | The same `Access` for composables; the app shell provides it at the root. `GatedLink.ifAllowed()` and `isAllowed(feature, action)` read it. |
| App flow | `cmp-navigation/.../registry/AppFlow.kt` | Every entry point the shell wires — tab, cross-feature link — with the feature and action it needs. |

```
POST /v1/authentication ──► AuthCommandRepository ──► encrypted secure settings (User: roles, permissions)
                                                              │
                                     AccessControl.access ◄───┘   (core/data — the only reader)
                                         │            │
                  ViewModels (inject it) ┘            └► LocalAccess (cmp-navigation ForkAppShell.wrap)
                                                              │
                         tabs (ForkTabRegistry.visibleTabs), links (GatedLink.ifAllowed), actions (isAllowed)
```

## Roles and permissions are sensitive

They map out what an account can do. They are stored only in the encrypted secure settings (Keystore,
Keychain, AES-GCM on desktop, WebCrypto on web), never logged, never sent to analytics, and cleared on
sign-out or a 401. Feature code never sees the list: it passes a feature and an action and gets a
boolean. `User.toString()` and `Access.toString()` print no permission, role or key.

## How each kind of entry is gated

**A tab** — add its `AppFlow` entry and map its `testTag` in `ForkTabRegistry.tabAccess`.

**A link to another feature** — the feature's `XLinks` field is a `GatedLink<…>`; `ForkFeatureRegistry`
builds it with `AppFlow.ENTRY.gate { … }`; the feature's navigation file passes
`links.x.ifAllowed()` to the screen, which draws the control only when the callback is not null.

**An action inside the feature** — the navigation file passes the screen a callback only when
`isAllowed(AppFeature.X, UserAction.Y)`; a ViewModel injects `AccessControl` instead. Rows drawn from
a list (the loan profile's details, its primary button) filter that list by the same check.

Screens stay plain: they take nullable callbacks and draw nothing for a null one, so previews and UI
tests are unaffected.

## Adding a feature

1. Its `entityName` not in `features.txt`? Add it and run
   `python3 core/model/permission-catalogue/generate.py`.
2. Add an `AppFlow` entry for each tab and link the shell wires.
3. Gate every control as above. Use `AppFeature` + `UserAction` — never a permission string.

## Refreshing the snapshot (a Fineract upgrade)

Sign in as an administrator, save `GET /v1/permissions` over `fineract-permissions.json` (keep
`grouping`, `entityName`, `actionName`, `code`), regenerate, and run
`./gradlew :core:model:desktopTest :cmp-navigation:desktopTest`.

## Product scope: what the app offers at all

The catalogue says *who may do what*; the scope list says *what the app offers*. Every catalogue
permission of a covered feature has exactly one status — see **[SCOPE.md](SCOPE.md)** (generated).

| Status | Meaning | Where it comes from |
|---|---|---|
| Implemented | offered, behind its permission check | **derived from the code** (the access checks it asks) — never written down |
| Built, not gated | offered, but the permission check is not wired yet | `scope.tsv`, with the command that sends it |
| Planned | scheduled | `scope.tsv`, with a Jira ticket or PR |
| Backlog | belongs in the field app, not scheduled | `scope.tsv` |
| Not in this app | belongs in the web back office | `scope.tsv`, with a reason |

Workflow:

1. Build a feature and gate it as above (`AppFlow` entry, `GatedLink`, or `isAllowed(feature, action)`).
2. Delete its row from `scope.tsv` — the code now implements it. (Planning something: change its row
   to `planned` with the ticket.)
3. Run `python3 core/model/permission-catalogue/scope.py` to regenerate `SCOPE.md`.

`ProductScopeTest` (cmp-navigation) fails the build when a row is not a real permission, a `planned`
row has no ticket, a row claims something the code already implements, a permission has no status,
or `SCOPE.md` was not regenerated. `scope.py --check` applies the same rules locally.

## The guards

- `PermissionCatalogueTest` — every app row matches the server row field for field, and no server row
  of a covered feature is missing.
- `PermissionRulesTest` — the rules above, case by case.
- `AppFlowTest` — every `AppFlow` entry is a real catalogue row, every fork tab is gated, and no file
  under `feature/` or `cmp-navigation/` names a raw permission code.
- `generate-permission-catalogue.py --check` — the generated file is up to date.

## Known server quirks

- `UPDATE_SHAREACCOUNT` is listed with `actionName: CREATE`. Where a pair repeats, the generator keeps
  the row whose code is `ACTION_ENTITY` and skips the other.
- Loan charges have no `READ_LOANCHARGE`; they are read with the loan (`READ_LOAN`).
- Data-table permissions (`CREATE_<table>` …) are created per registered table, so they differ per
  server and are checked by name with `Access.isAllowedOnDataTable`.
