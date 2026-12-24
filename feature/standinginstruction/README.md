# feature/standinginstruction

Open **Standing Instructions** from the overflow menu on a savings account summary.
The row menu shows Edit and Delete only when the officer has the corresponding permission.
Read-only users can view the list and pull down to refresh.

| Screen | Route | Reads and writes |
|---|---|---|
| `list/StandingInstructionListScreen` | `StandingInstructionListRoute` | `instructionsStream`, `updateStandingInstruction`, `deleteStandingInstruction` |

The app registry connects the Savings callback to the navigation helper through
`AppFlow.STANDING_INSTRUCTIONS`. It supplies the source account and its currency precision.

```kotlin
navController.navigateToStandingInstructions(
    clientId = clientId,
    accountId = accountId,
    accountType = StandingInstructionAccountType.SAVINGS,
    currencyCode = currencyCode,
    decimalPlaces = decimalPlaces,
)
```

`StandingInstructionRepository` exposes a Store5 stream backed by the shared Room response
cache. The first page holds up to 14 instructions and has a 15-minute freshness window.
`StandingInstructionCommandRepository` requires a connection for updates and deletions.
After a successful write it requests a fresh copy of the selected account's list.

See [the migration ledger](MIGRATION.md) for coverage and limitations.
