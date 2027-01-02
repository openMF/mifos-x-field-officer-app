#!/usr/bin/env bash
# submit-button-usage.sh — a form's submit button is driven by SubmitState, never hand-wired.
#
# WHY THIS EXISTS
# `core-base/ui` ships `SubmitButton(state = submitState, enabled = form.isValid) { … }`: it derives
# the disabled flag and the in-flight progress from `SubmitState`. Every demo form used to re-derive
# both by hand — `Button(enabled = form.isValid && submit !is SubmitState.Submitting) { if (submit is
# Submitting) CircularProgressIndicator(); Text(…) }` — three copies of the same wiring, each one
# place a fork could get subtly wrong (one form forgot the spinner, one gated on a stale flag).
# The framework button is the ONE place that logic lives; this check keeps forms from re-growing it.
#
# CONTRACT
#   SB-1 in feature/**/src/commonMain/**/*.kt, a raw Material `Button(` whose argument list (the next
#        eight lines) sets `enabled =` from `SubmitState.Submitting` or an `isSubmitting` flag is a
#        hand-wired submit → FAIL, pointing at the file:line and the replacement.
#        `TextButton` / `OutlinedButton` / `IconButton` are NOT matched: a secondary action (Save &
#        exit, Retry, Dismiss) may legitimately read the submit state without BEING the submit.
#
# ESCAPE HATCH: a deliberate exception carries a marker on the `Button(` line or the line above:
#     // submit-button-ok: <why the framework button does not fit here>
#
# Exit 0 = PASS · 1 = FAIL (blocks) · 2 = WARN.
set -uo pipefail

ROOT="${HEALTH_ROOT:-${1:-$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd)}}"
FAILED=0

[ -d "$ROOT/feature" ] || { echo "   ✅ SB-1 no feature/ tree — nothing to check"; exit 0; }

while IFS= read -r f; do
    hits=$(awk '
        { line[NR] = $0 }
        END {
            for (n = 1; n <= NR; n++) {
                t = line[n]
                sub(/^[[:space:]]+/, "", t)
                if (t !~ /^Button\(/) continue
                # escape hatch on the Button line or the line above
                if (t ~ /submit-button-ok:/) continue
                if (n > 1 && line[n-1] ~ /submit-button-ok:/) continue
                # the argument list: up to eight following lines, stop at the content lambda
                for (k = n + 1; k <= NR && k <= n + 8; k++) {
                    a = line[k]
                    if (a ~ /enabled[[:space:]]*=/ && (a ~ /SubmitState\.Submitting/ || a ~ /isSubmitting/)) {
                        printf "%d\n", n
                        break
                    }
                    if (a ~ /^[[:space:]]*\)[[:space:]]*\{/) break
                }
            }
        }' "$f")
    [ -z "$hits" ] && continue
    while IFS= read -r ln; do
        echo "   ❌ SB-1 ${f#"$ROOT/"}:$ln hand-wires a submit Button from SubmitState — use core-base/ui SubmitButton(state = …, enabled = <form gate>) { … }"
        FAILED=1
    done <<< "$hits"
done < <(find "$ROOT/feature" -path '*/src/commonMain/*' -name '*.kt' -not -path '*/build/*' | sort)

if [ "$FAILED" = 1 ]; then
    echo "   ❌ submit-button-usage: hand-wired submit button(s) found"
    exit 1
fi
echo "   ✅ SB-1 every form submit is the framework SubmitButton (or marked submit-button-ok)"
exit 0
