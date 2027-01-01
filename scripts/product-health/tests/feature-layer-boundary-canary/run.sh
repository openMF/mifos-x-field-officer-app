#!/usr/bin/env bash
# feature-layer-boundary-canary — checks/feature-layer-boundary.sh catches a feature that re-implements infra.
#
#   B-1 GREEN: a feature depending on core.data + core.store, importing kpt.core.data → PASS (0)
#   B-2 RED:   build.gradle.kts depends on projects.core.datastore → FAIL (1), names FB-1
#   B-3 RED:   a ViewModel imports com.russhwolf.settings.Settings and constructs Settings() → FAIL (1), names FB-2 + FB-3
#   B-4 GREEN: the same import with a `// layer-boundary: <reason>` waiver on each line → PASS (0)
# Every RED leg asserts the CHECK ID (CI-1).
set -uo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "$HERE/../../../.." && pwd)"
CHECK="$ROOT/scripts/product-health/checks/feature-layer-boundary.sh"
rc=0; ok() { echo "   ✅ $1"; }; bad() { echo "   ❌ $1"; rc=1; }

sandbox() { # sandbox <gradle-deps> <vm-body-imports-and-code>
  local sb; sb="$(mktemp -d)"
  mkdir -p "$sb/feature/alpha/src/commonMain/kotlin/kpt/feature/alpha"
  printf 'kotlin {\n    sourceSets {\n        commonMain.dependencies {\n%s\n        }\n    }\n}\n' "$1" > "$sb/feature/alpha/build.gradle.kts"
  printf 'package kpt.feature.alpha\n\n%s\n' "$2" > "$sb/feature/alpha/src/commonMain/kotlin/kpt/feature/alpha/AlphaViewModel.kt"
  echo "$sb"
}
run() { HEALTH_ROOT="$1" bash "$CHECK" 2>&1; }

sb=$(sandbox '            implementation(projects.core.data)
            implementation(projects.core.store)' 'import kpt.core.data.alpha.AlphaRepository

class AlphaViewModel(repository: AlphaRepository)')
out=$(run "$sb"); code=$?
if [ "$code" = 0 ]; then ok "B-1 clean feature passes"; else bad "B-1 clean feature should pass (exit $code): $out"; fi
rm -rf "$sb"

sb=$(sandbox '            implementation(projects.core.data)
            implementation(projects.core.datastore)' 'class AlphaViewModel')
out=$(run "$sb"); code=$?
if [ "$code" = 1 ] && printf '%s' "$out" | grep -q 'FB-1'; then ok "B-2 direct datastore dependency fails naming FB-1"; else bad "B-2 should fail with FB-1 (exit $code): $out"; fi
rm -rf "$sb"

sb=$(sandbox '            implementation(projects.core.data)' 'import com.russhwolf.settings.Settings

class AlphaViewModel {
    private val prefs = Settings()
}')
out=$(run "$sb"); code=$?
if [ "$code" = 1 ] && printf '%s' "$out" | grep -q 'FB-2' && printf '%s' "$out" | grep -q 'FB-3'; then ok "B-3 hand-rolled Settings fails naming FB-2 + FB-3"; else bad "B-3 should fail with FB-2 + FB-3 (exit $code): $out"; fi
rm -rf "$sb"

sb=$(sandbox '            implementation(projects.core.data)' 'import com.russhwolf.settings.Settings // layer-boundary: migration shim, removed in v3

class AlphaViewModel {
    private val prefs = Settings() // layer-boundary: migration shim, removed in v3
}')
out=$(run "$sb"); code=$?
if [ "$code" = 0 ]; then ok "B-4 waived lines pass"; else bad "B-4 waived lines should pass (exit $code): $out"; fi
rm -rf "$sb"

[ "$rc" = 0 ] && echo "feature-layer-boundary-canary: PASS" || echo "feature-layer-boundary-canary: FAIL"
exit $rc
