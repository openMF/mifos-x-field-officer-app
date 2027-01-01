#!/usr/bin/env bash
# apk-size-hygiene.sh — the install size stays small by construction, not by a one-off audit.
#
# WHY THIS EXISTS
# Play ranks and recommends on install size, and users abandon large downloads. An audit on
# 2026-12-25 measured the template at ~8.0 MB per-device Play download (arm64) and found the weight
# was not the app: a 370 KB PNG where a 33 KB WebP looks identical, `dataBinding = true` in a Compose
# app, a draw-over-apps kit (`cmp-bubble`) nothing rendered but whose manifest merged
# SYSTEM_ALERT_WINDOW into every fork, a second Ktor engine, and stale keep rules. Each is the kind
# of thing that creeps back one PR at a time, so each has a static check here — against the INPUTS,
# which every PR can run, rather than against a built artifact only the release lane has.
#
#   SH-1 FAIL  a raster image >= 64 KB under */composeResources/** or */src/main/res/** that is not
#              WebP (PNG/JPG belong in WebP or a vector; the hero went 370 KB → 33 KB at q90)
#              — waiver: a sibling `<name>.size-ok` file naming the reason (a photo that must be PNG)
#   SH-2 FAIL  `dataBinding = true` in any android app module (Compose app — pure build cost)
#   SH-3 FAIL  a dependency on a permission-bearing kit the template deliberately excludes:
#              `cmp-bubble` (SYSTEM_ALERT_WINDOW) · `cmp-clipboard` (specialUse foreground service)
#              — waiver: `// size-ok: <reason>` on the same line (a fork that ships overlays)
#   SH-4 FAIL  the release build type lacks `isShrinkResources = true` (minify is set by the
#              flavors convention plugin and checked there)
#   SH-5 WARN  a font family with more than 5 static weights (consider a variable font)
#
# Exit 0 PASS · 1 FAIL · 2 WARN. Pure bash + find/grep.
set -uo pipefail
: "${HEALTH_ROOT:?apk-size-hygiene: HEALTH_ROOT not set (run via product-health.sh)}"
ROOT="$HEALTH_ROOT"
fail=0; warn=0
# Print a failing assertion and mark the run FAIL (exit 1), without stopping — every problem reports in one run.
bad()  { printf '  ✗ %s\n' "$1"; fail=1; }
# Print an advisory finding and mark the run WARN (exit 2) — a size smell that does not block the build.
note() { printf '  ⚠ %s\n' "$1"; warn=1; }

LIMIT=$((64 * 1024))

# SH-1 — raster assets
while IFS= read -r f; do
  case "$f" in */build/*|*/Test/*|*/test/*|*/screenshots/*) continue ;; esac
  sz=$(stat -f%z "$f" 2>/dev/null || stat -c%s "$f" 2>/dev/null || echo 0)
  [ "$sz" -ge "$LIMIT" ] || continue
  [ -f "${f%.*}.size-ok" ] && continue
  bad "SH-1 ${f#$ROOT/} is $((sz / 1024)) KB as $(printf '%s' "${f##*.}" | tr a-z A-Z) — ship it as WebP (cwebp -q 90) or a vector; a photo that must stay lossless gets a sibling <name>.size-ok naming why"
done < <(find "$ROOT" \( -path '*/composeResources/*' -o -path '*/src/main/res/*' \) -type f \( -iname '*.png' -o -iname '*.jpg' -o -iname '*.jpeg' \) -not -path '*/build/*' 2>/dev/null)

# SH-2 — dataBinding
while IFS=: read -r file ln line; do
  bad "SH-2 ${file#$ROOT/}:$ln enables dataBinding in a Compose app — remove it (databinding runtime + processing for nothing)"
done < <(grep -rnE '^\s*dataBinding\s*=\s*true' "$ROOT"/cmp-*/build.gradle.kts 2>/dev/null)

# SH-3 — permission-bearing kits
while IFS=: read -r file ln line; do
  printf '%s' "$line" | grep -q 'size-ok:' && continue
  bad "SH-3 ${file#$ROOT/}:$ln depends on a permission-bearing kit the template excludes: $(printf '%s' "$line" | sed 's/^[[:space:]]*//') — it merges a Play-reviewed permission into every app; a fork that needs it adds it in its own module with \`// size-ok: <reason>\`"
done < <(grep -rnE 'cmp[.-](bubble|clipboard)' "$ROOT"/*/build.gradle.kts "$ROOT"/*/*/build.gradle.kts 2>/dev/null | grep -vE '^[^:]+:[0-9]+:[[:space:]]*(//|#)')
# (the version-catalog ALIAS for cmp-clipboard is deliberately kept so a fork can opt in with
#  `libs.cmp.clipboard`; only a module that actually depends on it is the regression)

# SH-4 — resource shrinking on release
for bf in "$ROOT"/cmp-android/build.gradle.kts; do
  [ -f "$bf" ] || continue
  if ! awk '/release[[:space:]]*\{/{r=1} r && /isShrinkResources[[:space:]]*=[[:space:]]*true/{found=1} r && /^[[:space:]]*\}/{r=0} END{exit found?0:1}' "$bf"; then
    bad "SH-4 ${bf#$ROOT/}: release build type has no isShrinkResources = true"
  fi
done

# SH-5 — font weights
for d in $(find "$ROOT" -path '*/composeResources/font' -type d -not -path '*/build/*' 2>/dev/null); do
  n=$(find "$d" -maxdepth 1 \( -name '*.ttf' -o -name '*.otf' \) | wc -l | tr -d ' ')
  [ "$n" -gt 5 ] && note "SH-5 ${d#$ROOT/} ships $n static font files — a variable font is one file (~90 KB) for every weight"
done

[ "$fail" = 0 ] || exit 1
echo "apk-size hygiene: rasters are WebP/vector or waived, no dataBinding, no permission-bearing kits, resources shrink on release"
[ "$warn" = 0 ] || exit 2
exit 0
