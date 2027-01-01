#!/usr/bin/env bash
# legal/generate.sh — regenerate every legal output from app-profile.
#
# You rarely need to run this by hand. The same generator runs:
#   • in `./gradlew syncForkConfig`, beside every other file derived from app-profile;
#   • in the pre-commit hook, whenever a commit stages app-profile/** or legal/** (outputs re-staged);
# and product-health's privacy-inventory check (PI-10) fails CI when an output is not a fresh render.
#
# Usage (from repo root):  bash legal/generate.sh [--quiet]
#
# Reads:
#   app-profile/app.yaml        identity, org and the legal: block (company, jurisdiction, effective date)
#   app-profile/privacy.yaml    the data inventory — when absent, legal/privacy-policy/template.md is used
#   legal/terms/template.md     the terms (fork-owned text; ${VAR} identity placeholders)
#
# Writes:
#   legal/output/privacy-policy.md          publish it at org.privacy_url
#   legal/output/terms.md
#   legal/output/play-data-safety.csv       Play Console → Data safety → Import from CSV
#   legal/output/store-privacy-answers.md   the Play and App Store privacy answers, in words
#   app-profile/platforms/android/app-content/data-safety.csv   the copy the Play deploy reads
#
# CI override: APP_NAME, COMPANY_NAME, JURISDICTION, EFFECTIVE_DATE, LEGAL_CONTACT_EMAIL, … in the
# environment take precedence over app-profile.
set -euo pipefail

LEGAL_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "$LEGAL_DIR/.." && pwd)"

command -v ruby &>/dev/null || {
  echo "ERROR: ruby is required (the same Ruby the deployment lanes use — see .ruby-version)" >&2
  exit 1
}

if [[ "${1:-}" == "--quiet" ]]; then
  ruby "$LEGAL_DIR/privacy/inventory.rb" sync "$ROOT" >/dev/null
  exit 0
fi

echo "📄 Regenerating legal outputs from app-profile"
ruby "$LEGAL_DIR/privacy/inventory.rb" sync "$ROOT"
echo ""
echo "Next: commit the changes, publish legal/output/privacy-policy.md at org.privacy_url, and import"
echo "      legal/output/play-data-safety.csv in Play Console (see store-privacy-answers.md)."
