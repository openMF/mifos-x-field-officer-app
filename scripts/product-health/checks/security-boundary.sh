#!/usr/bin/env bash
# checks/security-boundary.sh — all security stays in core-base; modules above only get and set (KMPPT-108).
#
# The vault, the ciphers, the OS secure stores and their keys live in `core-base/**`. A module above it
# (`core/`, `feature/`, `cmp-*`) that imports a crypto API, or builds its own Settings store, has opened a
# second security path that no audit knows about — the exact shape the KMPPT-102/105/106/107 work closed.
# This gate keeps it closed: a new leak fails the build the moment it is written, not at the next audit.
#
#   SB-1  no crypto/keychain import OUTSIDE core-base/** — `javax.crypto`, `platform.CoreCrypto`
#         (CommonCrypto), `dev.whyoleg.cryptography`, `kpt.core.base.crypto`
#   SB-2  no Settings FACTORY constructed OUTSIDE core-base/datastore/** — `PropertiesSettings(`,
#         `SharedPreferencesSettings(`, `NSUserDefaultsSettings(`, `KeychainSettings(`. (The `Settings`
#         INTERFACE is injected freely; only building a store outside the one owner is the leak.)
#
# SB-3 (secret-named value written to a plain store) and SB-4 (a catch around encryption that writes the
# plaintext) are the fuzzier half and are deliberately not grep-enforced here — a best-effort regex would
# false-positive on honest code; they stay human-reviewed until a sound check exists.
#
# ALLOWLIST: `core/database/.../ChargeTypeConverters.kt` imports core-base/crypto for the per-field Room
# crypto that KMPPT-107 (encrypted storage) removes — until then it is a KNOWN, tracked exception. Delete
# the allowlist line when that lands; the gate will then hold the whole tree.
#
# Testable: set SB_ROOT to a fixture tree (the canary does). exit 0 PASS / 1 FAIL. Pure bash.
set -uo pipefail
: "${HEALTH_ROOT:?security-boundary: HEALTH_ROOT not set (run via product-health.sh)}"
ROOT="${SB_ROOT:-$HEALTH_ROOT}"
[ -d "$ROOT" ] || { echo "security-boundary: no root at $ROOT (skip)"; exit 0; }

ALLOW_SB1='core/database/src/commonMain/kotlin/kpt/core/database/currency/converter/ChargeTypeConverters.kt'

# Source files, repo-relative. Prefer git (real tree); fall back to find (fixture tree).
list_src() {
  if [ -z "${SB_ROOT:-}" ] && git -C "$ROOT" rev-parse --is-inside-work-tree >/dev/null 2>&1; then
    git -C "$ROOT" ls-files '*.kt' '*.swift'
  else
    (cd "$ROOT" && find . \( -name '*.kt' -o -name '*.swift' \) | sed 's|^\./||')
  fi
}

# Everything ABOVE core-base, excluding tests + product-health fixtures.
above_core_base() {
  grep -vE '^core-base/|/src/[a-zA-Z]*[Tt]est/|Test\.kt$|^tests/|^scripts/product-health/tests/'
}

fail=0

sb1="$(list_src | above_core_base | while IFS= read -r f; do
  printf '%s\n' "$f" | grep -qE "$ALLOW_SB1" && continue
  grep -qE '^import (javax\.crypto|platform\.CoreCrypto|dev\.whyoleg\.cryptography|kpt\.core\.base\.crypto)' \
    "$ROOT/$f" 2>/dev/null && printf '  %s\n' "$f"
done)"
if [ -n "$sb1" ]; then
  echo "SB-1 FAIL — crypto/keychain import outside core-base (security must live in core-base):"
  echo "$sb1"
  fail=1
fi

sb2="$(list_src | grep -vE '^core-base/datastore/' | above_core_base | while IFS= read -r f; do
  grep -qE '(PropertiesSettings|SharedPreferencesSettings|NSUserDefaultsSettings|KeychainSettings)\(' \
    "$ROOT/$f" 2>/dev/null && printf '  %s\n' "$f"
done)"
if [ -n "$sb2" ]; then
  echo "SB-2 FAIL — Settings factory built outside core-base/datastore (route storage through core-base):"
  echo "$sb2"
  fail=1
fi

[ "$fail" = 0 ] && echo "security boundary intact — crypto + settings factories stay in core-base"
exit "$fail"
