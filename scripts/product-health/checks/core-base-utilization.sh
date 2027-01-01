#!/usr/bin/env bash
# core-base-utilization.sh — every public core-base symbol has a CONSUMER, or an owner for the gap.
#
# WHY THIS EXISTS
# core/CAPABILITIES.yaml says what each capability is FOR and which demo proves it (capability-coverage.sh
# keeps those claims true). This check asks the question from the source side: for every public
# top-level TYPE declared in core-base/*/src/commonMain, does anything outside its own module call it?
# Measured 2026-12-25 before this check existed: 649 of ~1456 public core-base symbols had no caller
# anywhere — 115 in store, 185 in designsystem, 89 in ui — while every module read "showcased",
# because the map was one row per module. A core-base design nothing calls is weight for every fork
# and teaches the generators nothing: the training corpus is folded from the template, so an API no
# demo uses is an API /kmp-implement never emits.
#
#   CBU-1 a public core-base type with zero references outside its declaring module is a GAP unless
#         the file is claimed by an `api-only` row with `planned_in:` (owned backlog) or by an
#         `internal_surface[]` glob (framework plumbing: DI modules, *Impl behind an interface,
#         annotation internals, builders). Owned gaps are reported, not failed.
#   CBU-2 a `showcased` row whose `symbol` itself has NO external consumer is a stale claim → FAIL
#         (the showcase was deleted or rewritten). Helper types declared beside a consumed symbol
#         (a result sealed class, a config data class) are not gaps on their own.
#
# Usage (via product-health.sh, or directly with HEALTH_ROOT set):
#   core-base-utilization.sh            # CBU-1 + CBU-2 (CI mode)
#   core-base-utilization.sh --report   # per-module table: public types · used by feature · used only by core/cmp · unused
#
# Consumers are every non-test *.kt under feature/, core/, cmp-*/ and the OTHER core-base modules.
# Tests never count: a type only a test calls is still unproven. References are whole-word matches
# against one concatenated corpus, so the whole run is a handful of greps, not one per symbol per file.
#
# Exit 0 PASS · 1 FAIL · 2 WARN (owned gaps present). Pure bash + awk/grep.
set -uo pipefail
: "${HEALTH_ROOT:?core-base-utilization: HEALTH_ROOT not set (run via product-health.sh)}"
ROOT="$HEALTH_ROOT"
REG="${CAP_REGISTRY:-$ROOT/core/CAPABILITIES.yaml}"
MODE="${1:-}"

fail=0; warn=0
# Print a failing assertion and mark the run FAIL (exit 1), without stopping — every gap reports in one run.
bad()  { printf '  ✗ %s\n' "$1"; fail=1; }
# Print an owned gap and mark the run WARN (exit 2) — a backlog row with a planned_in story, not a block.
note() { printf '  ⚠ %s\n' "$1"; warn=1; }

[ -d "$ROOT/core-base" ] || { echo "  (no core-base/ — nothing to measure)"; exit 0; }
[ -f "$REG" ] || { echo "  ✗ CBU-0 missing $REG"; exit 1; }

# ── registry: which files are owned gaps (api-only + planned_in) / showcased / internal plumbing ──
ROWS=$(awk '
  function flush() { if (id != "") print id "\t" entry "\t" status "\t" planned "\t" ac "\t" sym }
  /^  - id:/          { flush(); id=$3; entry=""; status=""; planned=""; ac=""; sym=""; list=""; next }
  /^    entry:/       { entry=$2; next }
  /^    symbol:/      { sym=$2; next }
  /^    status:/      { status=$2; next }
  /^    planned_in:/  { planned=$2; next }
  /^    showcases:/   { list="sc"; next }
  /^    also_covers:/ { list="ac"; next }
  /^      - /         { if (list == "ac") ac = ac (ac == "" ? "" : ",") $2; next }
  END { flush() }
' "$REG")
GLOBS=$(awk '/^internal_surface:/ { on=1; next } /^[^ ]/ { on=0 } on && /^  - / { g=$2; gsub(/["'"'"']/, "", g); print g }' "$REG")
# path<TAB>status<TAB>planned<TAB>id<TAB>symbol for every entry + also_covers path (the symbol belongs to the entry file)
TMP="$(mktemp -d)"; trap 'rm -rf "$TMP"' EXIT
FILE_ROWS="$TMP/file-rows.tsv"
printf '%s\n' "$ROWS" | awk -F'\t' '{ print $2 "\t" $3 "\t" $4 "\t" $1 "\t" $6; if ($5 != "") { n=split($5, a, ","); for (i=1;i<=n;i++) print a[i] "\t" $3 "\t" $4 "\t" $1 "\t-" } }' >"$FILE_ROWS"

# Reads the file directly: an awk that `exit`s on its first match closes a `printf |` pipe early,
# and under `pipefail` that surfaces as "printf: write error: Broken pipe" on Linux.
row_for() { awk -F'\t' -v p="$1" '$1 == p { print; exit }' "$FILE_ROWS"; }
is_internal() {
  local g
  while IFS= read -r g; do
    [ -z "$g" ] && continue
    # shellcheck disable=SC2254
    case "$1" in $g) return 0 ;; esac
  done <<< "$GLOBS"
  return 1
}

# ── corpora: one file per consumer group; tests excluded ────────────────────────────────────────
collect() { # collect <out> <dir>...
  local out=$1; shift
  : > "$out"
  for d in "$@"; do
    [ -d "$d" ] || continue
    find "$d" -name '*.kt' -type f -not -path '*/build/*' -not -path '*Test/*' -not -path '*/test/*' -print0 2>/dev/null \
      | xargs -0 cat >> "$out" 2>/dev/null
  done
}
collect "$TMP/feature.kt" "$ROOT/feature"
collect "$TMP/core.kt" "$ROOT/core"
cmpdirs=(); for d in "$ROOT"/cmp-*/; do [ -d "$d" ] && cmpdirs+=("$d"); done
collect "$TMP/cmp.kt" "${cmpdirs[@]}"
for m in "$ROOT"/core-base/*/; do
  [ -d "$m/src" ] || continue
  collect "$TMP/cb-$(basename "$m").kt" "$m/src"
done

# ── walk every public top-level TYPE in core-base commonMain ───────────────────────────────────
# module<TAB>file<TAB>type<TAB>name
TYPES=$(for m in "$ROOT"/core-base/*/; do
  m="${m%/}"; mod=$(basename "$m")
  [ -d "$m/src/commonMain" ] || continue
  find "$m/src/commonMain" -name '*.kt' -type f | sort | while IFS= read -r f; do
    awk -v mod="$mod" -v file="${f#$ROOT/}" '
      /^(private|internal|protected)[[:space:]]/ { next }
      {
        line=$0
        gsub(/^(@[A-Za-z]+(\([^)]*\))?[[:space:]]*)*/, "", line)
        gsub(/^public[[:space:]]+/, "", line)
        gsub(/^((abstract|open|data|sealed|enum|value|inline|expect|actual|annotation|fun)[[:space:]]+)*/, "", line)
        if (match(line, /^(class|object|interface|typealias)[[:space:]]+[A-Za-z_][A-Za-z0-9_]*/)) {
          split(substr(line, RSTART, RLENGTH), parts, /[[:space:]]+/)
          print mod "\t" file "\t" parts[1] "\t" parts[2]
        }
      }' "$f"
  done
done)

# Per-module tallies as a "module<TAB>bucket" line file (bash 3.2 has no associative arrays);
# `owned` files are a line set the same way. awk folds them for the report.
TALLY="$TMP/tally.tsv"; OWNED="$TMP/owned.txt"; : >"$TALLY"; : >"$OWNED"
gaps=0; owned=0
while IFS=$'\t' read -r mod file kind name; do
  [ -z "$name" ] && continue
  # A consumer that reaches a manager through its CompositionLocal (`LocalShareManager.current`)
  # never spells the interface name — count the `Local<Name>` form as consumption too.
  pat="\\b(${name}|Local${name})\\b"
  in_feature=0; in_other=0
  grep -qE -- "$pat" "$TMP/feature.kt" 2>/dev/null && in_feature=1
  if [ "$in_feature" = 0 ]; then
    grep -qE -- "$pat" "$TMP/core.kt" "$TMP/cmp.kt" 2>/dev/null && in_other=1
    if [ "$in_other" = 0 ]; then
      for cb in "$TMP"/cb-*.kt; do
        [ "$cb" = "$TMP/cb-$mod.kt" ] && continue
        grep -qE -- "$pat" "$cb" 2>/dev/null && { in_other=1; break; }
      done
    fi
  fi
  if [ "$in_feature" = 1 ]; then printf '%s\tfeature\n' "$mod" >>"$TALLY"
  elif [ "$in_other" = 1 ]; then printf '%s\tother\n' "$mod" >>"$TALLY"
  else
    printf '%s\tunused\n' "$mod" >>"$TALLY"
    if [ "$MODE" != "--report" ]; then
      row=$(row_for "$file")
      status=$(printf '%s' "$row" | cut -f2); planned=$(printf '%s' "$row" | cut -f3); rid=$(printf '%s' "$row" | cut -f4); rsym=$(printf '%s' "$row" | cut -f5)
      if is_internal "$file"; then
        :  # framework plumbing — consumed by generated code or by the same module's public surface
      elif [ "$status" = "api-only" ] && [ -n "$planned" ]; then
        if ! grep -qxF -- "$file" "$OWNED"; then
          printf '%s\n' "$file" >>"$OWNED"; owned=$((owned + 1))
          note "CBU-1 $file: $kind $name has no consumer — owned gap, $rid → $planned"
        fi
      elif [ "$status" = "seam" ]; then
        :  # a fork-owned extension point is empty on purpose
      elif [ "$status" = "showcased" ]; then
        if [ "$name" = "$rsym" ]; then
          gaps=$((gaps + 1)); bad "CBU-2 $file: $kind $name is row '$rid''s symbol but has no consumer outside core-base/$mod — the showcase no longer exercises it"
        fi  # a helper type beside a consumed symbol is part of that capability, not a gap of its own
      else
        gaps=$((gaps + 1)); bad "CBU-1 $file: $kind $name has no consumer outside core-base/$mod and no capability row owns the gap — add an api-only row with planned_in, prove it in a demo, or delete it"
      fi
    fi
  fi
done <<< "$TYPES"

if [ "$MODE" = "--report" ]; then
  printf '  %-14s %7s %9s %14s %7s\n' module public feature core/cmp unused
  sort "$TALLY" | awk -F'\t' '
    { pub[$1]++; if ($2 == "feature") f[$1]++; else if ($2 == "other") o[$1]++; else u[$1]++ }
    END {
      n = 0; for (m in pub) mods[++n] = m
      for (i = 1; i <= n; i++) for (j = i + 1; j <= n; j++) if (mods[j] < mods[i]) { t = mods[i]; mods[i] = mods[j]; mods[j] = t }
      for (i = 1; i <= n; i++) { m = mods[i]
        printf "  %-14s %7d %9d %14d %7d\n", m, pub[m], f[m]+0, o[m]+0, u[m]+0
        tp += pub[m]; tf += f[m]; to += o[m]; tu += u[m] }
      printf "  %-14s %7d %9d %14d %7d\n", "total", tp, tf, to, tu
    }'
  exit 0
fi

[ "$fail" = 0 ] || exit 1
total=$(wc -l <"$TALLY" | tr -d ' ')
echo "core-base utilization: $total public types measured; every unconsumed one is an owned gap ($owned) or declared plumbing"
[ "$warn" = 0 ] || exit 2
exit 0
