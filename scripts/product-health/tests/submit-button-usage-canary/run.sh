#!/usr/bin/env bash
# submit-button-usage-canary — checks/submit-button-usage.sh keeps form submits on SubmitButton.
#
#   S-1 GREEN: a form that submits through SubmitButton(state = …) → PASS (0)
#   S-2 RED:   a raw Button whose `enabled =` reads `SubmitState.Submitting` → FAIL (1), names SB-1
#   S-3 RED:   the same, gated on an `isSubmitting` flag → FAIL (1), names SB-1
#   S-4 GREEN: a raw Button with the `submit-button-ok:` marker on the line above → PASS (0)
#   S-5 GREEN: a TextButton reading the submit state (secondary action) → PASS (0)
# Every RED leg asserts the CHECK ID (CI-1).
set -uo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "$HERE/../../../.." && pwd)"
CHECK="$ROOT/scripts/product-health/checks/submit-button-usage.sh"
rc=0; ok() { echo "   ✅ $1"; }; bad() { echo "   ❌ $1"; rc=1; }

sandbox() { # sandbox <screen-body>
  local sb; sb="$(mktemp -d)"
  mkdir -p "$sb/feature/beta/src/commonMain/kotlin"
  printf '%s\n' "$1" > "$sb/feature/beta/src/commonMain/kotlin/BetaFormScreen.kt"
  echo "$sb"
}
run() { HEALTH_ROOT="$1" bash "$CHECK" 2>&1; }

sb=$(sandbox '
SubmitButton(
    state = submit,
    enabled = form.isValid,
    onClick = viewModel::onSubmit,
) { Text("Save") }')
out=$(run "$sb"); code=$?
if [ "$code" = 0 ]; then ok "S-1 SubmitButton form passes"; else bad "S-1 should pass (exit $code): $out"; fi
rm -rf "$sb"

sb=$(sandbox '
Button(
    onClick = viewModel::onSubmit,
    modifier = Modifier.fillMaxWidth(),
    enabled = form.isValid && submit !is SubmitState.Submitting,
) {
    Text("Save")
}')
out=$(run "$sb"); code=$?
if [ "$code" = 1 ] && printf '%s' "$out" | grep -q 'SB-1'; then ok "S-2 Button gated on SubmitState.Submitting fails naming SB-1"; else bad "S-2 should fail with SB-1 (exit $code): $out"; fi
rm -rf "$sb"

sb=$(sandbox '
val isSubmitting = submit is SubmitState.Submitting
Button(
    onClick = onSubmit,
    enabled = !isSubmitting && form.canSubmit,
) { Text("Save") }')
out=$(run "$sb"); code=$?
if [ "$code" = 1 ] && printf '%s' "$out" | grep -q 'SB-1'; then ok "S-3 Button gated on an isSubmitting flag fails naming SB-1"; else bad "S-3 should fail with SB-1 (exit $code): $out"; fi
rm -rf "$sb"

sb=$(sandbox '
// submit-button-ok: destructive confirm needs the error colour scheme the framework button lacks
Button(
    onClick = onSubmit,
    enabled = submit !is SubmitState.Submitting,
) { Text("Delete") }')
out=$(run "$sb"); code=$?
if [ "$code" = 0 ]; then ok "S-4 marked exception passes"; else bad "S-4 should pass (exit $code): $out"; fi
rm -rf "$sb"

sb=$(sandbox '
TextButton(
    onClick = onSaveAndExit,
    enabled = form.isDirty && submit !is SubmitState.Submitting,
) { Text("Save & exit") }')
out=$(run "$sb"); code=$?
if [ "$code" = 0 ]; then ok "S-5 secondary TextButton reading the submit state passes"; else bad "S-5 should pass (exit $code): $out"; fi
rm -rf "$sb"

exit $rc
