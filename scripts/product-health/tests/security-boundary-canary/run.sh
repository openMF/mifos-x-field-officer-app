#!/usr/bin/env bash
# security-boundary-canary — the KMPPT-108 gate fires on a leak (RED) and passes a clean tree (GREEN).
# Per self-test-canaries CI-1, the RED leg asserts WHICH rule fired (greps for SB-1 / SB-2), so a gate
# that silently stops scanning cannot pass this canary.
set -uo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
CHECK="$HERE/../../checks/security-boundary.sh"
export HEALTH_ROOT="$HERE" # the check requires it to be set; SB_ROOT drives the actual scan

tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT

# ── GREEN: a crypto import INSIDE core-base is allowed; a clean module above it imports no crypto. ──
mkdir -p "$tmp/green/core-base/crypto/src/commonMain/kotlin" \
         "$tmp/green/feature/loans/src/commonMain/kotlin"
printf 'package a\nimport javax.crypto.Cipher\n' \
  > "$tmp/green/core-base/crypto/src/commonMain/kotlin/A.kt"
printf 'package b\nimport androidx.compose.runtime.Composable\n' \
  > "$tmp/green/feature/loans/src/commonMain/kotlin/B.kt"
if ! SB_ROOT="$tmp/green" bash "$CHECK" >/dev/null 2>&1; then
  echo "security-boundary-canary GREEN FAIL — a clean tree must pass"
  SB_ROOT="$tmp/green" bash "$CHECK"
  exit 1
fi

# ── RED: a crypto import above core-base (SB-1) + a Settings factory outside core-base/datastore (SB-2). ──
mkdir -p "$tmp/red/feature/loans/src/commonMain/kotlin" \
         "$tmp/red/core/data/src/commonMain/kotlin"
printf 'package c\nimport javax.crypto.Cipher\n' \
  > "$tmp/red/feature/loans/src/commonMain/kotlin/Leak.kt"
printf 'package d\nval s = PropertiesSettings(java.util.Properties())\n' \
  > "$tmp/red/core/data/src/commonMain/kotlin/Store.kt"

out="$(SB_ROOT="$tmp/red" bash "$CHECK" 2>&1)" && {
  echo "security-boundary-canary RED FAIL — a leak must fail the gate"
  echo "$out"
  exit 1
}
echo "$out" | grep -q "SB-1" || {
  echo "security-boundary-canary RED FAIL — SB-1 (crypto import) did not fire"
  echo "$out"
  exit 1
}
echo "$out" | grep -q "SB-2" || {
  echo "security-boundary-canary RED FAIL — SB-2 (settings factory) did not fire"
  echo "$out"
  exit 1
}

echo "security-boundary-canary OK — SB-1/SB-2 fire on a leak, a clean tree passes"
exit 0
