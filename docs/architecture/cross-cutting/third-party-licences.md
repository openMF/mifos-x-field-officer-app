# Third-party licences

How the template knows which third-party code it ships, under which licence, and how that stays true
as dependencies change.

## One source, three outputs

The source of truth is the **resolved dependency graph** — what Gradle actually puts in the app, direct
and transitive — not a list anyone maintains. The export is configured in
`cmp-navigation/build.gradle.kts`; the inventory tasks live in `build-logic`
(`ThirdPartyLicensesPlugin`).

| Output | Where | For whom | When it is produced |
|---|---|---|---|
| Licence data (name, copyright holders, licence text) | `cmp-navigation/src/commonMain/composeResources/files/aboutlibraries.json` — generated, gitignored | the app | every build (`exportLibraryDefinitions`) |
| In-app notices | Settings → Licenses (`feature/settings` `LicensesScreen`) | people using the app | reads the file above at run time |
| Inventory | `THIRD_PARTY_LICENSES.md` at the repo root — committed | maintainers and reviewers | `./gradlew thirdPartyLicenses`, also run by `./ci-prepush.sh` |

## Adding or changing a dependency

1. Add the dependency as usual. Nothing licence-specific to write.
2. The next build puts it in the in-app list.
3. `./ci-prepush.sh` regenerates the inventory as it runs. Every pull
   request runs `./gradlew checkThirdPartyLicenses` in the quality gate, and a push that changes a
   build file warns locally first. If the library set or any licence changed, it fails and
   names the fix: run `./gradlew thirdPartyLicenses` and commit `THIRD_PARTY_LICENSES.md`.
4. The diff of that file is the review point. A new row under a licence the project has not used
   before is visible in the "By licence" table at the top.

The inventory leaves versions out, so a version bump alone changes nothing; the file moves only when
a library is added or removed or its licence changes.

## What to look for in a review

- **Permissive (Apache-2.0, MIT, BSD)** — notice must travel with the app; the Licenses screen does that.
- **Dual-licensed** rows read "A or B": the project may take either.
- **LGPL and other copyleft** — need a decision, not just a notice. Rows that exist today are listed in
  the inventory; do not add another without agreement.
- **SDK terms (Android SDK, Play Core)** — terms of service rather than open-source licences.

## Limits

- The graph is the shared app graph (`cmp-navigation`). A library used only by a platform shell
  (`cmp-android`, `cmp-desktop`, `cmp-web`) is not listed; move the export if a shell gains one.
- Licence text comes from each library's published metadata. Where a publisher gives only a name and
  a link, the app shows those.
- The contents of Apache `NOTICE` files are not collected.
- Swift packages and npm packages pulled in outside Gradle are not covered.

## Forks

`THIRD_PARTY_LICENSES.md` is fork-owned: a fork's dependencies differ, so it regenerates its own. The
export and both tasks arrive through the synced `cmp-navigation/build.gradle.kts` and `build-logic`. The settings row is
optional — `SettingsBody(onLicensesClick = …)`; a fork that leaves it out publishes its notices another
way.
