#!/usr/bin/env bash
# capability-coverage.sh — core/CAPABILITIES.yaml stays TRUE: every capability the template claims
# has a real entry point and a demo that actually calls it.
#
# WHY THIS EXISTS
# The template already had a per-feature analytics tracker, a share manager, a toast dispatcher and
# a feature-tab aggregator — and NOT ONE demo called them. A sample that nothing invokes teaches a
# generator to emit code that nothing invokes. This check makes "provided" mean "proven".
#
#   CAP-1 every row's `entry` exists and declares its `symbol`
#   CAP-2 every `showcases[]` path exists and references the `symbol`
#   CAP-3 `status: showcased` → >= 1 showcase · `api-only` / `seam` → non-empty `reason`
#   CAP-4 every core/* and core-base/* module with commonMain source is claimed by >= 1 row
#   CAP-5 every id appears in docs/architecture/CAPABILITIES.md
#   CAP-6 every core-base/*/src/commonMain source FILE that declares a public top-level symbol is
#         claimed — as a row's `entry`, in a row's `also_covers[]`, or by an `internal_surface[]`
#         glob (DI modules, impls behind an interface, annotation internals). A module-level claim
#         (CAP-4) is not enough: core-base/store was "claimed" while 115 of its public symbols had
#         no caller anywhere. The unit of a capability is the file that declares it.
#   CAP-7 `api-only` carries `planned_in:` — a Jira key (KMPPT-nnn) for the story that gives it a
#         showcase, or the literal `structural` when the template cannot show it (no login). An
#         `api-only` without an owner is a gap that stays invisible; with one it is a backlog row.
#
# CAP-2 is the load-bearing one: it compares the CLAIM against the SOURCE, so a showcase that stops
# calling what it is listed for fails here, not in a reader's head six months later. CAP-6 is its
# twin on the other side: the SOURCE against the CLAIM, so a capability nobody mapped cannot ship.
#
# Exit 0 PASS · 1 FAIL · 2 WARN. Pure bash + awk/grep.
set -uo pipefail
: "${HEALTH_ROOT:?capability-coverage: HEALTH_ROOT not set (run via product-health.sh)}"
ROOT="$HEALTH_ROOT"
REG="${CAP_REGISTRY:-$ROOT/core/CAPABILITIES.yaml}"
DOC="${CAP_DOC:-$ROOT/docs/architecture/CAPABILITIES.md}"

# shellcheck source=../lib.sh
. "$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)/lib.sh"
stripped=0
wl_demos_stripped "$ROOT" && stripped=1

fail=0; warn=0
# Print a failing assertion and mark the run FAIL (exit 1), without stopping — every problem reports in one run.
bad()  { printf '  ✗ %s\n' "$1"; fail=1; }
# Print an advisory finding and mark the run WARN (exit 2) — a registry smell that does not block the build.
note() { printf '  ⚠ %s\n' "$1"; warn=1; }

[ -f "$REG" ] || { echo "  ✗ CAP-0 missing $REG — the capability map has no source of truth"; exit 1; }

# id<TAB>module<TAB>entry<TAB>symbol<TAB>status<TAB>has_reason<TAB>showcase,showcase<TAB>also,also<TAB>planned_in
# `list` tracks which 6-space list the `- ` items belong to (showcases | also_covers); the top-level
# `internal_surface:` list is 2-space and collected separately into GLOBS. Empty list/scalar fields
# print as "-": `read` with a TAB IFS collapses adjacent tabs, so a genuinely empty field would shift
# every later column left (planned_in would be read as a showcase).
ROWS=$(awk '
  function nz(v) { return v == "" ? "-" : v }
  function flush() { if (id != "") print id "\t" nz(mod) "\t" nz(entry) "\t" nz(sym) "\t" nz(status) "\t" reason "\t" nz(sc) "\t" nz(ac) "\t" nz(planned) }
  /^  - id:/           { flush(); id=$3; mod=""; entry=""; sym=""; status=""; reason=0; sc=""; ac=""; planned=""; list=""; next }
  /^    module:/       { mod=$2; next }
  /^    entry:/        { entry=$2; next }
  /^    symbol:/       { sym=$2; next }
  /^    status:/       { status=$2; next }
  /^    reason:/       { reason=1; next }
  /^    planned_in:/   { planned=$2; next }
  /^    showcases:/    { list="sc"; next }
  /^    also_covers:/  { list="ac"; next }
  /^      - /          { if (list == "ac") ac = ac (ac == "" ? "" : ",") $2; else sc = sc (sc == "" ? "" : ",") $2; next }
  END { flush() }
' "$REG")
GLOBS=$(awk '/^internal_surface:/ { on=1; next } /^[^ ]/ { on=0 } on && /^  - / { g=$2; gsub(/["'"'"']/, "", g); print g }' "$REG")

n=0
while IFS=$'\t' read -r id mod entry sym status reason sc ac planned; do
  [ -z "$id" ] && continue
  for v in mod entry sym status sc ac planned; do [ "${!v}" = "-" ] && printf -v "$v" ''; done
  n=$((n + 1))
  for k in module entry symbol status; do
    v=""; case $k in module) v=$mod;; entry) v=$entry;; symbol) v=$sym;; status) v=$status;; esac
    [ -z "$v" ] && bad "CAP-1 $id has no $k"
  done
  if [ ! -f "$ROOT/$entry" ]; then
    bad "CAP-1 $id entry missing on disk: $entry"
  elif ! grep -q "$sym" "$ROOT/$entry" 2>/dev/null; then
    bad "CAP-1 $id entry $entry does not declare '$sym'"
  fi
  if [ -n "$ac" ]; then
    IFS=',' read -ra acs <<< "$ac"
    for p in "${acs[@]}"; do [ -f "$ROOT/$p" ] || bad "CAP-1 $id also_covers missing on disk: $p"; done
  fi
  case "$status" in
    showcased)
      if [ -z "$sc" ]; then
        bad "CAP-3 $id is 'showcased' but lists no showcase — either add the demo that calls $sym or mark it api-only with a reason"
      fi
      ;;
    api-only|seam)
      [ "$reason" = "1" ] || bad "CAP-3 $id is '$status' with no reason — say why nothing calls $sym, or add a showcase"
      ;;
    *) bad "CAP-3 $id has unknown status '$status' (showcased | api-only | seam)" ;;
  esac
  if [ "$status" = "api-only" ]; then
    case "$planned" in
      KMPPT-[0-9]*|structural) : ;;
      "") bad "CAP-7 $id is 'api-only' with no planned_in — name the story (KMPPT-nnn) that gives $sym a showcase, or 'structural' with the reason the template cannot show it" ;;
      *)  bad "CAP-7 $id planned_in '$planned' is neither a KMPPT-nnn key nor 'structural'" ;;
    esac
  fi
  if [ -n "$sc" ]; then
    if [ "$stripped" = 1 ]; then
      :  # the demo is gone on this fork; CAP-2 has nothing to compare against
    else
      IFS=',' read -ra paths <<< "$sc"
      for p in "${paths[@]}"; do
        if [ ! -f "$ROOT/$p" ]; then
          bad "CAP-2 $id showcase missing on disk: $p"
        elif ! grep -q "$sym" "$ROOT/$p" 2>/dev/null; then
          bad "CAP-2 $id showcase $p never references '$sym' — it does not show this capability"
        fi
      done
    fi
  fi
  if [ -f "$DOC" ] && ! grep -q "\`$id\`" "$DOC" 2>/dev/null; then
    bad "CAP-5 $id is not listed in docs/architecture/CAPABILITIES.md"
  fi
done <<< "$ROWS"

[ -f "$DOC" ] || bad "CAP-5 missing $DOC — the registry has no human-readable twin"

# CAP-4 — a module that ships source but is claimed by no row is an undocumented capability.
for m in "$ROOT"/core/*/ "$ROOT"/core-base/*/; do
  [ -d "$m/src/commonMain" ] || continue
  rel="${m#$ROOT/}"; rel="${rel%/}"
  if ! printf '%s\n' "$ROWS" | awk -F'\t' -v mod="$rel" '$2 == mod { found=1 } END { exit found ? 0 : 1 }'; then
    bad "CAP-4 $rel ships commonMain source but no capability row claims it — what is it FOR, and which demo proves it?"
  fi
done

# CAP-6 — every core-base commonMain FILE with a public top-level declaration is claimed by a row
# (entry / also_covers) or by an internal_surface glob. A file is "public" when a column-0 line
# declares a non-private, non-internal class / object / interface / fun / val / typealias.
# A FILE, not a `printf | grep -q` pipe: grep exits on its first match, and under `pipefail` the
# printf's broken pipe then fails the pipeline — a CLAIMED path read as unclaimed on Linux (CI,
# 2026-12-25: DefaultValidator.kt flagged by CAP-6 while in a row's also_covers). macOS never raced.
CLAIMED_FILE=$(mktemp); trap 'rm -f "$CLAIMED_FILE"' EXIT
printf '%s\n' "$ROWS" | awk -F'\t' '{ if ($3 != "-") print $3; if ($8 != "-") { n=split($8, a, ","); for (i=1;i<=n;i++) print a[i] } }' | sort -u >"$CLAIMED_FILE"
is_claimed() { # is_claimed <repo-relative path>
  grep -qxF -- "$1" "$CLAIMED_FILE" && return 0
  local g
  while IFS= read -r g; do
    [ -z "$g" ] && continue
    # shellcheck disable=SC2254  # the glob MUST stay unquoted — it is the pattern
    case "$1" in $g) return 0 ;; esac
  done <<< "$GLOBS"
  return 1
}
unclaimed=0
while IFS= read -r f; do
  [ -z "$f" ] && continue
  rel="${f#$ROOT/}"
  if awk '
    /^(private|internal|protected)[[:space:]]/ { next }
    /^(@[A-Za-z]+(\([^)]*\))?[[:space:]]*)*(public[[:space:]]+)?((abstract|open|data|sealed|enum|value|inline|suspend|operator|infix|expect|actual|annotation)[[:space:]]+)*(class|object|interface|fun|val|var|typealias)[[:space:]]/ { found=1; exit }
    END { exit found ? 0 : 1 }' "$f"; then
    if ! is_claimed "$rel"; then
      bad "CAP-6 $rel declares a public symbol but no capability row claims it (entry / also_covers) and no internal_surface glob covers it — what is it FOR, and which demo proves it?"
      unclaimed=$((unclaimed + 1))
    fi
  fi
done < <(find "$ROOT"/core-base/*/src/commonMain -name '*.kt' -type f 2>/dev/null | sort)

[ "$stripped" = 1 ] && note "demo showcase is stripped on this fork — CAP-2 showcase checks skipped (entries, statuses and module coverage still verified)"
[ "$fail" = 0 ] || exit 1
echo "capability coverage: $n capabilities mapped; every entry declares its symbol, every showcase calls it, every module and every public core-base file is claimed, every api-only row has an owner"
[ "$warn" = 0 ] || exit 2
exit 0
