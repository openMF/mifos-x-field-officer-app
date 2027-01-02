#!/usr/bin/env bash
# apk-size-hygiene-canary — checks/apk-size-hygiene.sh catches every regression class it names.
#
#   H-1 GREEN: a small PNG, a WebP, no dataBinding, no bubble, shrink on → PASS (0)
#   H-2 RED:   a 100 KB PNG under composeResources → FAIL (1), names SH-1
#   H-3 GREEN: the same PNG with a sibling .size-ok waiver → PASS (0)
#   H-4 RED:   `dataBinding = true` in cmp-android → FAIL (1), names SH-2
#   H-5 RED:   `api(libs.cmp.bubble)` in a module build file → FAIL (1), names SH-3
#   H-6 RED:   release block without isShrinkResources → FAIL (1), names SH-4
#   H-7 WARN:  six static font files → WARN (2), names SH-5
# Every RED leg asserts the CHECK ID (CI-1).
set -uo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "$HERE/../../../.." && pwd)"
CHECK="$ROOT/scripts/product-health/checks/apk-size-hygiene.sh"
rc=0; ok() { echo "   ✅ $1"; }; bad() { echo "   ❌ $1"; rc=1; }

sandbox() { # sandbox [png-kb] [databinding] [bubble] [shrink: on|off] [fonts]
  local sb; sb="$(mktemp -d)"
  mkdir -p "$sb/cmp-android" "$sb/core/ui/src/commonMain/composeResources/drawable" "$sb/gradle" "$sb/core-base/platform"
  head -c $(( ${1:-1} * 1024 )) /dev/zero > "$sb/core/ui/src/commonMain/composeResources/drawable/hero.png"
  head -c 2048 /dev/zero > "$sb/core/ui/src/commonMain/composeResources/drawable/mark.webp"
  { echo "android {"; echo "    buildFeatures {"; [ "${2:-no}" = yes ] && echo "        dataBinding = true"; echo "        buildConfig = true"; echo "    }"
    echo "    buildTypes {"; echo "        release {"; [ "${4:-on}" = on ] && echo "            isShrinkResources = true"; echo "        }"; echo "    }"; echo "}"; } > "$sb/cmp-android/build.gradle.kts"
  { echo "dependencies {"; [ "${3:-no}" = yes ] && echo "    api(libs.cmp.bubble)"; echo "}"; } > "$sb/core-base/platform/build.gradle.kts"
  echo "[libraries]" > "$sb/gradle/libs.versions.toml"
  if [ -n "${5:-}" ]; then mkdir -p "$sb/core/ds/src/commonMain/composeResources/font"; for i in $(seq 1 "$5"); do : > "$sb/core/ds/src/commonMain/composeResources/font/f$i.ttf"; done; fi
  echo "$sb"
}
run() { HEALTH_ROOT="$1" bash "$CHECK" 2>&1; }

sb=$(sandbox);                 out=$(run "$sb"); c=$?; [ "$c" = 0 ] && ok "H-1 clean tree passes" || bad "H-1 expected 0 got $c: $out"
sb=$(sandbox 100);             out=$(run "$sb"); c=$?; [ "$c" = 1 ] && grep -q SH-1 <<<"$out" && ok "H-2 100 KB PNG fails SH-1" || bad "H-2 expected SH-1: $out"
sb=$(sandbox 100); : > "$sb/core/ui/src/commonMain/composeResources/drawable/hero.size-ok"; out=$(run "$sb"); c=$?; [ "$c" = 0 ] && ok "H-3 .size-ok waiver passes" || bad "H-3 expected 0 got $c: $out"
sb=$(sandbox 1 yes);           out=$(run "$sb"); c=$?; [ "$c" = 1 ] && grep -q SH-2 <<<"$out" && ok "H-4 dataBinding fails SH-2" || bad "H-4 expected SH-2: $out"
sb=$(sandbox 1 no yes);        out=$(run "$sb"); c=$?; [ "$c" = 1 ] && grep -q SH-3 <<<"$out" && ok "H-5 cmp-bubble fails SH-3" || bad "H-5 expected SH-3: $out"
sb=$(sandbox 1 no no off);     out=$(run "$sb"); c=$?; [ "$c" = 1 ] && grep -q SH-4 <<<"$out" && ok "H-6 no shrinkResources fails SH-4" || bad "H-6 expected SH-4: $out"
sb=$(sandbox 1 no no on 6);    out=$(run "$sb"); c=$?; [ "$c" = 2 ] && grep -q SH-5 <<<"$out" && ok "H-7 six fonts warns SH-5" || bad "H-7 expected WARN SH-5 (exit $c): $out"

[ "$rc" = 0 ] && echo "apk-size-hygiene-canary: PASS" || echo "apk-size-hygiene-canary: FAIL"
exit $rc
