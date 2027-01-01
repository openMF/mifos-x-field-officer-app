# `legal/`

> **Kind:** Generated legal documents  
> **Measured:** 11 tracked files — 5× `.md`, 2× `.erb`, 1× `.sh`, 1× `.json`, 1× `.csv`

## Shape

| Path | Files |
|---|---:|
| `legal/output/` | 5 |
| `legal/privacy-policy/` | 2 |
| `legal/privacy/` | 2 |
| (files at the root) | 1 |
| `legal/terms/` | 1 |

## Docs in the tree

_Authored beside the code, where the module's own consumers read them._

| Path | |
|---|---|
| `legal/output/privacy-policy.md` | Privacy Policy — MifosXDroid |
| `legal/output/store-privacy-answers.md` | Store privacy answers — MifosXDroid |
| `legal/output/terms.md` | Terms of Service — MifosXDroid |
| `legal/privacy-policy/template.md` | Privacy Policy — ${APP_NAME} |
| `legal/terms/template.md` | Terms of Service — ${APP_NAME} |

<!-- tree-scaffold:end -->
## Significance

The privacy policy, the terms and both stores' privacy answers, **generated** from `app-profile`
rather than written per fork. A store rejects a listing whose policy names no legal entity, and a
hand-written policy drifts from the app the moment a data-collection answer changes.

Nobody has to remember to regenerate them. One generator (`legal/privacy/inventory.rb sync`) runs in
three places:

| When | What runs it |
|---|---|
| `./gradlew syncForkConfig` | step 6d2, before the store answers are copied into `deployment/` |
| a commit that stages `app-profile/**` or `gradle.properties` | the pre-commit hook (`scripts/ci/kotlin-checks.sh`) runs `syncForkConfig` — so every derived file, not only the legal ones — and stages what it regenerated |
| a commit that stages only `legal/privacy*/**` or `legal/terms/**` | the same hook, through the Ruby generator alone (no Gradle) |
| by hand, rarely | `bash legal/generate.sh` |

Two CI checks catch a commit that skipped the hook (`--no-verify`, no Ruby): product-health's PI-10
fails on any legal output that is not a fresh render, and quality-gate's **Derived files match
app-profile** job runs `syncForkConfig` and fails on any tracked file it changes — the Kotlin config,
version catalog and `Config.xcconfig` included.

`${VAR}` placeholders in the fork-owned `legal/*/template.md` texts are replaced only for the known
identity names. A blanket substitution would also expand anything else in the legal text that
happens to look like a variable — which in a document full of `$` and braces is a real risk.

## The data inventory

The privacy policy is rendered from **`app-profile/privacy.yaml`**, the app's data inventory: every
category of data (what, why, where it is kept, legal basis, retention), every service the app talks
to, the permissions it requests, the security measures it may claim, and the contacts each law asks
for. `legal/privacy/inventory.rb` is the one reader of it, and everything below comes from it, so
none of it can disagree:

| Output | For |
|---|---|
| `legal/output/privacy-policy.md` | publish at `org.privacy_url` |
| `legal/output/play-data-safety.csv` | Play Console → Data safety → Import from CSV; also written to `app-profile/platforms/android/app-content/data-safety.csv` and its `deployment/android/` copy |
| `legal/output/app-privacy-details.json` | the App Store privacy labels, in the format fastlane's `upload_app_privacy_details_to_app_store` reads; also written to both Apple `app-content/app_privacy_details.json` files and their `deployment/` copies |
| `legal/output/store-privacy-answers.md` | the Play and App Store privacy answers, in words |

The policy's legal structure (`legal/privacy-policy/policy.md.erb`: GDPR and UK GDPR, US state laws,
India's DPDP Act 2023, children, breach notification, changes) is template-owned and improves by sync.
Every fact is fork-owned, in the inventory. A fork with no inventory keeps rendering its own
`legal/privacy-policy/template.md` as before.

### Kept true by a check

`scripts/product-health/checks/privacy-inventory.sh` compares the inventory with the code, so the
policy cannot quietly fall behind it:

| Id | Fails when |
|---|---|
| PI-0 | the inventory is malformed (unknown storage or legal basis, a category naming an unknown service) |
| PI-1 | an access point in `app.yaml` is in neither `services` nor `not_contacted` |
| PI-2 | the inventory names an access point `app.yaml` no longer declares |
| PI-3 | the web relay it names is not the one `app.yaml#network.web_cors` uses |
| PI-4 | a consent-based category does not name its `app.yaml#privacy` default switch |
| PI-5 / PI-6 | the Android permissions or iOS usage descriptions differ from the manifest / `Info.plist` |
| PI-7 | a security claim is unbacked: `https` and `release_logging` are read from `app.yaml`; any other control names an `evidence` file that must exist |
| PI-8 | the Play Data safety answers in `app-profile` disagree with it |
| PI-9 | its minimum age disagrees with the Play target audience |
| PI-10 | `legal/output/` is not a fresh render |

Both incidents it was written for were statements that were true when made: the hosted policy named a
third-party CORS relay after the web build moved to its own, and the Play answers said "no data
collected" for an app that sends analytics once the user agrees.

Write only what the app does today. Add a security control when the code that implements it is
merged, not before — PI-7 refuses a claim whose evidence is not in the repository. The demo's rows sit
inside `# showcase:begin … # showcase:end`, so `scripts/remove-showcase.sh` strips them with the demo.

The generated text is a template, not legal advice: have it reviewed for the places you publish in.
