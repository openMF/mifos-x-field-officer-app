#!/usr/bin/env bash
# Canary for privacy-inventory.sh — GREEN passes; each RED leg breaks one rule and must fail on THAT
# rule id; a fork with no inventory is a WARN. Fixtures are built at run time from a small app, with the
# repo's own legal/privacy renderer, so the canary does not depend on any fork's real app-profile.
set -uo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"; REPO="$(cd "$HERE/../../../.." && pwd)"
CHECK="$HERE/../../checks/privacy-inventory.sh"
T="$(mktemp -d)"; trap 'rm -rf "$T"' EXIT; rc=0

mk() {  # mk <dir> — a consistent little app: one public API, opt-in analytics, INTERNET only
  local d="$T/$1"
  mkdir -p "$d/app-profile/platforms/android/app-content" "$d/cmp-android/src/main" "$d/cmp-ios/iosApp" \
           "$d/legal/terms" "$d/core/analytics"
  cp -R "$REPO/legal/privacy" "$REPO/legal/privacy-policy" "$d/legal/"
  cat > "$d/app-profile/app.yaml" <<'YAML'
identity: { app_id: com.example.canary, app_name: Canary }
org: { name: Canary Org, email: privacy@example.com, privacy_url: https://example.com/privacy }
legal: { company_name: Canary Org, jurisdiction: Testland, effective_date: January 1, 2026, contact_email: privacy@example.com }
privacy: { analytics_enabled_by_default: false }
network:
  logging: { release: none }
  web_cors: { mode: relay, relay: /cors }
  access_points:
    - { id: rates, type: rest, base_url: "https://rates.example.com/" }
YAML
  cat > "$d/app-profile/privacy.yaml" <<'YAML'
schema: 1
minimum_age: 18
accounts: none
categories:
  - { id: entries, name: Entries, examples: notes, purpose: To show them, storage: device, location: device, basis: not_applicable, retention: Until deleted }
  - id: analytics
    name: Usage analytics
    examples: screens used
    purpose: To improve the app
    storage: service
    services: [vendor]
    basis: consent
    consent_setting: analytics_enabled_by_default
    how_to_change: Settings → Privacy
    retention: 2 months
    play: { data_types: [PSL_USER_INTERACTION], purposes: [PSL_ANALYTICS] }
    apple: { data_types: [Product Interaction], purposes: [Analytics] }
services:
  - { id: rates, access_point: rates, name: Rates API, used_for: Rates, sends: Your IP address, privacy_url: "https://rates.example.com/privacy" }
  - { id: vendor, name: Analytics Vendor, used_for: Analytics, sends: See above, privacy_url: "https://vendor.example.com" }
web: { relay: /cors, relay_note: Relayed by the site itself. }
permissions:
  android: [ { id: android.permission.INTERNET, reason: To download rates } ]
  ios: [ { id: NSPhotoLibraryAddUsageDescription, reason: To save an image you choose } ]
security_controls:
  - { id: https, text: All connections use HTTPS. }
  - { id: release_logging, text: Release builds log no request contents. }
  - { id: consent-off, text: Analytics starts off., evidence: core/analytics/Consent.kt }
YAML
  : > "$d/core/analytics/Consent.kt"
  printf '# Terms — ${APP_NAME}\nBy ${COMPANY_NAME}, effective ${EFFECTIVE_DATE}.\n' > "$d/legal/terms/template.md"
  cat > "$d/app-profile/platforms/android/app-content/app-content.yaml" <<'YAML'
data_safety: { collects_or_shares_data: true }
target_audience: { age_groups: ["18 and over"], appeals_to_children: false }
YAML
  cat > "$d/app-profile/platforms/android/app-content/data-safety.csv" <<'CSV'
Question ID (machine readable),Response ID (machine readable),Response value,Answer requirement,Human-friendly question label
PSL_DATA_COLLECTION_COLLECTS_PERSONAL_DATA,,true,REQUIRED,Collects data?
PSL_DATA_COLLECTION_ENCRYPTED_IN_TRANSIT,,,MAYBE_REQUIRED,Encrypted in transit?
PSL_SUPPORTED_ACCOUNT_CREATION_METHODS,PSL_ACM_NONE,,MULTIPLE_CHOICE,No accounts
PSL_SUPPORT_DATA_DELETION_BY_USER,DATA_DELETION_YES,,SINGLE_CHOICE,Deletion / Yes
PSL_DATA_DELETION_URL,,,MAYBE_REQUIRED,Delete data URL
PSL_DATA_TYPES_APP_ACTIVITY,PSL_USER_INTERACTION,,MULTIPLE_CHOICE,App interactions
PSL_DATA_USAGE_RESPONSES:PSL_USER_INTERACTION:PSL_DATA_USAGE_COLLECTION_AND_SHARING,PSL_DATA_USAGE_ONLY_COLLECTED,,MULTIPLE_CHOICE,Collected
PSL_DATA_USAGE_RESPONSES:PSL_USER_INTERACTION:PSL_DATA_USAGE_EPHEMERAL,,,MAYBE_REQUIRED,Ephemeral?
PSL_DATA_USAGE_RESPONSES:PSL_USER_INTERACTION:DATA_USAGE_USER_CONTROL,PSL_DATA_USAGE_USER_CONTROL_OPTIONAL,,SINGLE_CHOICE,Optional
PSL_DATA_USAGE_RESPONSES:PSL_USER_INTERACTION:DATA_USAGE_USER_CONTROL,PSL_DATA_USAGE_USER_CONTROL_REQUIRED,,SINGLE_CHOICE,Required
PSL_DATA_USAGE_RESPONSES:PSL_USER_INTERACTION:DATA_USAGE_COLLECTION_PURPOSE,PSL_ANALYTICS,,MULTIPLE_CHOICE,Analytics
CSV
  cat > "$d/cmp-android/src/main/AndroidManifest.xml" <<'XML'
<manifest xmlns:android="http://schemas.android.com/apk/res/android" xmlns:tools="http://schemas.android.com/tools">
    <uses-permission android:name="android.permission.INTERNET" />
    <!-- <uses-permission android:name="android.permission.CAMERA" /> -->
    <uses-permission android:name="com.google.android.gms.permission.AD_ID" tools:node="remove" />
</manifest>
XML
  printf '<plist><dict>\n<key>NSPhotoLibraryAddUsageDescription</key>\n<string>Save images.</string>\n</dict></plist>\n' \
    > "$d/cmp-ios/iosApp/Info.plist"
  ruby "$d/legal/privacy/inventory.rb" sync "$d" >/dev/null
}
edit() {  # edit <dir> <file> <ruby-expr on s> — mutate one fixture file, then re-render unless told not to
  ruby -e 'p = ARGV[0]; s = File.read(p); eval(ARGV[1]); File.write(p, s)' "$T/$1/$2" "$3"
  [ "${4:-render}" = norender ] || ruby "$T/$1/legal/privacy/inventory.rb" sync "$T/$1" >/dev/null
}
red() {  # red <dir> <rule-id> <description>
  local out r; out="$(bash "$CHECK" "$T/$1" 2>&1)"; r=$?
  if [ $r -eq 1 ] && echo "$out" | grep -q "✗ $2 "; then echo "  ✓ $1 failed on $2 ($3)"
  else echo "  ✗ $1 did not fail on $2 (exit $r)"; echo "$out" | sed 's/^/      /'; rc=1; fi
}

mk green
for leg in pi0 pi1 pi2 pi3 pi4 pi5 pi6 pi7-https pi7-evidence pi7-logging pi8 pi9 pi10 pi10-csv; do mk "$leg"; done
edit pi0  app-profile/privacy.yaml   's.sub!("storage: service", "storage: cloud")'
edit pi1  app-profile/app.yaml       's << "    - { id: maps, type: rest, base_url: \"https://maps.example.com/\" }\n"'
edit pi2  app-profile/privacy.yaml   's.sub!("web: {", "not_contacted: [ { id: ghost, reason: gone } ]\nweb: {")'
edit pi3  app-profile/privacy.yaml   's.sub!("relay: /cors", "relay: https://corsproxy.io")'
edit pi4  app-profile/privacy.yaml   's.sub!("consent_setting: analytics_enabled_by_default", "consent_setting: tracking_on")'
edit pi5  cmp-android/src/main/AndroidManifest.xml 's.sub!("<!-- <uses-permission android:name=\"android.permission.CAMERA\" /> -->", "<uses-permission android:name=\"android.permission.CAMERA\" />")'
edit pi6  cmp-ios/iosApp/Info.plist  's.sub!("</dict>", "<key>NSContactsUsageDescription</key>\n<string>x</string>\n</dict>")'
edit pi7-https    app-profile/app.yaml     's.sub!("https://rates.example.com/", "http://rates.example.com/")'
edit pi7-evidence app-profile/privacy.yaml 's.sub!("core/analytics/Consent.kt", "core/analytics/Missing.kt")'
edit pi7-logging  app-profile/app.yaml     's.sub!("release: none", "release: body")'
edit pi8  app-profile/platforms/android/app-content/app-content.yaml 's.sub!("collects_or_shares_data: true", "collects_or_shares_data: false")'
edit pi9  app-profile/platforms/android/app-content/app-content.yaml 's.sub!("[\"18 and over\"]", "[\"13-15\", \"18 and over\"]")'
edit pi10 legal/output/privacy-policy.md 's << "\nA hand edit the inventory does not know about.\n"' norender
edit pi10-csv app-profile/platforms/android/app-content/data-safety.csv 's.sub!(",true,REQUIRED", ",false,REQUIRED")' norender

red pi0 PI-0 "unknown storage kind"
red pi1 PI-1 "new access point not in the inventory"
red pi2 PI-2 "inventory names an undeclared access point"
red pi3 PI-3 "policy names a third-party relay the web build no longer uses"
red pi4 PI-4 "consent default points at no app.yaml switch"
red pi5 PI-5 "manifest requests CAMERA, inventory silent"
red pi6 PI-6 "Info.plist declares contacts, inventory silent"
red pi7-https PI-7 "HTTPS claimed for an http:// endpoint"
red pi7-evidence PI-7 "control's evidence file does not exist"
red pi7-logging PI-7 "no-body-logging claimed while release logs bodies"
red pi8 PI-8 "Play says no data collected"
red pi9 PI-9 "18+ policy, Play audience includes 13-15"
red pi10 PI-10 "rendered policy hand-edited"
red pi10-csv PI-10 "Play CSV the deploy reads hand-edited to 'no data collected'"

if out="$(bash "$CHECK" "$T/green" 2>&1)" && echo "$out" | grep -q "✓ privacy inventory matches"; then
  echo "  ✓ GREEN passed"
else echo "  ✗ GREEN failed"; echo "$out" | sed 's/^/      /'; rc=1; fi
# An inventory that names no grievance officer (as every fork's seeded copy does) names the APP's own
# legal identity — never another organisation's contact.
if grep -q 'privacy contact: Privacy team, Canary Org — \*\*privacy@example.com\*\*' "$T/green/legal/output/privacy-policy.md"; then
  echo "  ✓ undeclared grievance officer falls back to the app's own legal contact"
else echo "  ✗ grievance officer did not fall back to app.yaml"; rc=1; fi
# The fix is automatic: `sync` (what syncForkConfig and the pre-commit hook run) heals every stale output.
ruby "$T/pi10-csv/legal/privacy/inventory.rb" sync "$T/pi10-csv" >/dev/null
ruby "$T/pi10/legal/privacy/inventory.rb" sync "$T/pi10" >/dev/null
if bash "$CHECK" "$T/pi10" 2>&1 | grep -q "✓ privacy inventory matches" && bash "$CHECK" "$T/pi10-csv" 2>&1 | grep -q "✓ privacy inventory matches"; then
  echo "  ✓ sync regenerated the stale outputs (pi10, pi10-csv now pass)"
else echo "  ✗ sync did not heal the stale outputs"; rc=1; fi
rm -f "$T/green/app-profile/privacy.yaml"
out="$(bash "$CHECK" "$T/green" 2>&1)"; r=$?
if [ $r -eq 2 ] && echo "$out" | grep -q "no app-profile/privacy.yaml"; then echo "  ✓ no inventory → WARN"
else echo "  ✗ no inventory did not WARN (exit $r)"; rc=1; fi

[ $rc = 0 ] && echo "CANARY: ✅ PASS" || echo "CANARY: ❌ FAIL"; exit $rc
