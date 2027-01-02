# Store privacy answers — MifosXDroid

Generated from `app-profile/privacy.yaml`. Do not edit: change the inventory and commit (the pre-commit
hook regenerates this), or run `./gradlew syncForkConfig`. The privacy policy URL for both stores: https://mifos-products.pages.dev/mobile/field-officer/privacy/

## Google Play — Data safety

Import `play-data-safety.csv` (beside this file) in Play Console → App content → Data safety → Import
from CSV. Summary of what it answers:

- Collects or shares user data: **Yes**
- Encrypted in transit: **Yes**
- Users can request deletion: **Yes** — by email to team@mifos.org, and in-app for consent-based data
- Account creation: **The app does not allow users to create an account**

| Data type | Collected / shared | Required or optional | Purposes |
|---|---|---|---|
| `PSL_USER_INTERACTION` | Collected (not shared) | Optional | `PSL_ANALYTICS` |
| `PSL_DEVICE_ID` | Collected (not shared) | Optional | `PSL_ANALYTICS`, `PSL_APP_FUNCTIONALITY` |
| `PSL_CRASH_LOGS` | Collected (not shared) | Optional | `PSL_APP_FUNCTIONALITY`, `PSL_ANALYTICS` |
| `PSL_PERFORMANCE_DIAGNOSTICS` | Collected (not shared) | Optional | `PSL_APP_FUNCTIONALITY`, `PSL_ANALYTICS` |

"Shared" in Play's sense means transferred to a third party for its own use. Services that process data
only on our behalf (for example Google Firebase) are not sharing.

## Apple App Store — App Privacy

`app-privacy-details.json` (beside this file, and in each Apple `app-content/`) is what fastlane's
`upload_app_privacy_details_to_app_store` uploads. By hand: App Store Connect → App Privacy → Get Started.

- Do you or your third-party partners collect data from this app? **Yes**

| Data type | Purposes | Linked to the user | Used for tracking |
|---|---|---|---|
| Product Interaction | Analytics | No | No |
| Device ID | Analytics, App Functionality | No | No |
| Crash Data | App Functionality, Analytics | No | No |
| Performance Data | App Functionality, Analytics | No | No |

## Age

- Intended for ages 18 and over. Play target audience: 18 and over.
