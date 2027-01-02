#!/usr/bin/env bash
# core-base-utilization-canary — checks/core-base-utilization.sh keeps every public core-base type consumed or owned.
#
#   U-1 GREEN: a public core-base type a feature calls → PASS (0)
#   U-2 RED:   a public core-base type with no consumer and no owning row → FAIL (1), names CBU-1
#   U-3 WARN:  the same type's file claimed by an `api-only` row with `planned_in` → exit 2, names CBU-1 "owned gap"
#   U-4 RED:   the same file claimed by a `showcased` row → FAIL (1), names CBU-2 (stale claim)
#   U-5 GREEN: the same file matched by an `internal_surface` glob → PASS (0)
#   U-6 REPORT: --report prints the per-module table with the module's counts
# Every RED leg asserts the CHECK ID (CI-1).
set -uo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "$HERE/../../../.." && pwd)"
CHECK="$ROOT/scripts/product-health/checks/core-base-utilization.sh"
rc=0; ok() { echo "   ✅ $1"; }; bad() { echo "   ❌ $1"; rc=1; }

GAP='core-base/zeta/src/commonMain/kotlin/ZetaGap.kt'
sandbox() { # sandbox <feature-body> <registry-tail>
  local sb; sb="$(mktemp -d)"
  mkdir -p "$sb/core-base/zeta/src/commonMain/kotlin" "$sb/feature/beta/src/commonMain/kotlin" "$sb/core"
  printf 'class ZetaUsed\n' > "$sb/core-base/zeta/src/commonMain/kotlin/ZetaUsed.kt"
  printf 'class ZetaGap\n' > "$sb/$GAP"
  printf '%s\n' "$1" > "$sb/feature/beta/src/commonMain/kotlin/BetaScreen.kt"
  printf 'capabilities:\n%s\n' "$2" > "$sb/core/CAPABILITIES.yaml"
  echo "$sb"
}
ROW_FOR_GAP() { # ROW_FOR_GAP <status> [<extra line>]
  printf '  - id: zeta-gap\n    need: "x"\n    module: core-base/zeta\n    entry: %s\n    symbol: ZetaGap\n    docs: d.md\n    status: %s\n%s\n' "$GAP" "$1" "${2:-}"
}
run() { HEALTH_ROOT="$1" bash "$CHECK" "${2:-}" 2>&1; }

sb=$(sandbox 'val a = ZetaUsed(); val b = ZetaGap()' '')
out=$(run "$sb"); code=$?
if [ "$code" = 0 ]; then ok "U-1 consumed types pass"; else bad "U-1 should pass (exit $code): $out"; fi
rm -rf "$sb"

sb=$(sandbox 'val a = ZetaUsed()' '')
out=$(run "$sb"); code=$?
if [ "$code" = 1 ] && printf '%s' "$out" | grep -q 'CBU-1.*ZetaGap'; then ok "U-2 unconsumed, unowned type fails naming CBU-1"; else bad "U-2 should fail with CBU-1 (exit $code): $out"; fi
rm -rf "$sb"

sb=$(sandbox 'val a = ZetaUsed()' "$(ROW_FOR_GAP api-only '    reason: "later"
    planned_in: KMPPT-1')")
out=$(run "$sb"); code=$?
if [ "$code" = 2 ] && printf '%s' "$out" | grep -q 'CBU-1.*owned gap.*KMPPT-1'; then ok "U-3 owned api-only gap warns (exit 2)"; else bad "U-3 should warn with exit 2 (exit $code): $out"; fi
rm -rf "$sb"

sb=$(sandbox 'val a = ZetaUsed()' "$(ROW_FOR_GAP showcased '    showcases:
      - feature/beta/src/commonMain/kotlin/BetaScreen.kt')")
out=$(run "$sb"); code=$?
if [ "$code" = 1 ] && printf '%s' "$out" | grep -q 'CBU-2.*ZetaGap'; then ok "U-4 showcased row whose file has no consumer fails naming CBU-2"; else bad "U-4 should fail with CBU-2 (exit $code): $out"; fi
rm -rf "$sb"

sb=$(sandbox 'val a = ZetaUsed()' "")
printf '\ninternal_surface:\n  - "core-base/*/src/commonMain/kotlin/ZetaGap.kt"\n' >> "$sb/core/CAPABILITIES.yaml"
out=$(run "$sb"); code=$?
if [ "$code" = 0 ]; then ok "U-5 internal_surface plumbing passes"; else bad "U-5 should pass (exit $code): $out"; fi
rm -rf "$sb"

sb=$(sandbox 'val a = ZetaUsed()' '')
out=$(run "$sb" --report); code=$?
if [ "$code" = 0 ] && printf '%s' "$out" | grep -Eq 'zeta +2 +1 +0 +1'; then ok "U-6 --report prints the module table (zeta: 2 public, 1 feature, 0 core/cmp, 1 unused)"; else bad "U-6 report table wrong (exit $code): $out"; fi
rm -rf "$sb"

[ "$rc" = 0 ] && echo "core-base-utilization-canary: PASS" || echo "core-base-utilization-canary: FAIL"
exit $rc
