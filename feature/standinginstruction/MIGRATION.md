# feature/standinginstruction — migration ledger

## 1. What moved

| Previous implementation | Current implementation |
|---|---|
| `feature/standing-instruction` | `feature/standinginstruction` with the shared feature convention |
| Account navigation | Savings summary overflow action wired by `ForkFeatureRegistry` |
| Screen data and actions | `StandingInstructionListViewModel` observes a single `ScreenDataStream` and owns the row menu and dialogs |
| API access | `StandingInstructionApi` in core/network, a cached Store5 read in core/store and read and command repositories in core/data |

## 2. Behavior

The list filters by client and source savings account (type 2). It displays the instruction
ID and keeps raw amounts separate from currency labels. Reads use Fineract year, month and
day arrays. Edits send the selected date in ISO format with an explicit date pattern.

Only regular savings summaries with valid account and client IDs expose the action.
Creation, pagination beyond the first 14 records, and client and loan entry points remain
outside this migration. If a refresh fails after a successful write, the dialog offers a read-only retry.

## 3. Verification

The network suite checks query parameters and update bodies. Repository tests cover cache
isolation, offline behavior and refresh after writes. Savings summary and navigation tests
cover entry and route arguments. The list ViewModel suite covers row actions and validation,
and the desktop screenshot suite captures the list previews.
