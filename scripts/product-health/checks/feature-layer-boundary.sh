#!/usr/bin/env bash
# feature-layer-boundary.sh — a feature module consumes capabilities, it never re-implements them.
#
# WHY THIS EXISTS
# The template provides key-value prefs (core/datastore), the Room SoT (core/database), the Ktor
# client + @ApiBinding (core/network), Store5 wiring (core/store) and the platform managers
# (core-base/platform). The failure this guards against is not "a feature uses them wrongly" — it is a
# feature that never LOOKED and hand-rolled its own: a `Settings()` in a ViewModel, an `HttpClient()`
# in a repository that lives under feature/, a `@Dao` beside a screen. Each compiles, each works on one
# platform, and each silently forks the architecture. `core/CAPABILITIES.yaml` is the "look here
# first" map; this check is what makes skipping it fail the build.
#
#   FB-1 no feature/<f>/build.gradle.kts depends on an infra module directly
#        (core.network · core.database · core.datastore · coreBase.network · coreBase.database ·
#         coreBase.datastore · coreBase.crypto) — features reach them THROUGH core/data + core/store
#   FB-2 no feature/<f>/src/*Main/**/*.kt imports an infra library or infra package directly
#        (test source sets are exempt: a Fake*Repository legitimately builds an in-memory Store5 to
#         stand in for core/data — that is the test seam, not a production layer violation)
#        (io.ktor.client · androidx.room · com.russhwolf.settings · org.mobilenativefoundation.store ·
#         dev.gitlive.firebase · com.google.firebase · kpt.core.network. · kpt.core.database. · kpt.core.datastore.)
#   FB-3 no feature/<f>/src/**/*.kt constructs infra itself (HttpClient( · Room.databaseBuilder( · Settings( )
#
# Waiver (rare, per line): `// layer-boundary: <reason>` on the offending line. A waiver with no reason
# is not a waiver.
#
# Exit 0 PASS · 1 FAIL. Pure bash + grep.
set -uo pipefail
: "${HEALTH_ROOT:?feature-layer-boundary: HEALTH_ROOT not set (run via product-health.sh)}"
ROOT="$HEALTH_ROOT"
FEATURES="${FB_FEATURE_DIR:-$ROOT/feature}"
fail=0
# Print a failing assertion and mark the run FAIL (exit 1), without stopping — every violation reports in one run.
bad() { printf '  ✗ %s\n' "$1"; fail=1; }

[ -d "$FEATURES" ] || { echo "  no feature/ — nothing to audit (ok)"; exit 0; }

INFRA_DEPS='projects\.(core\.(network|database|datastore)|coreBase\.(network|database|datastore|crypto))\b'
INFRA_IMPORTS='^import (io\.ktor\.client|androidx\.room|com\.russhwolf\.settings|org\.mobilenativefoundation\.store|dev\.gitlive\.firebase|com\.google\.firebase|kpt\.core\.network\.|kpt\.core\.database\.|kpt\.core\.datastore\.)'
INFRA_CTORS='\b(HttpClient|Room\.databaseBuilder|Settings)\('

n=0
for bf in "$FEATURES"/*/build.gradle.kts; do
  [ -f "$bf" ] || continue
  n=$((n + 1))
  rel="${bf#$ROOT/}"
  while IFS= read -r line; do
    printf '%s' "$line" | grep -q 'layer-boundary:' && continue
    bad "FB-1 $rel depends on an infra module directly: $(printf '%s' "$line" | sed 's/^[[:space:]]*//')"
    echo "       → features consume data through core/data (repositories) and core/store (streams); the infra module is theirs to depend on"
  done < <(grep -E "$INFRA_DEPS" "$bf" | grep -v '^\s*//')
done

while IFS= read -r f; do
  rel="${f#$ROOT/}"
  while IFS=: read -r ln line; do
    printf '%s' "$line" | grep -q 'layer-boundary:' && continue
    bad "FB-2 $rel:$ln imports infra directly: $(printf '%s' "$line" | sed 's/^[[:space:]]*//')"
    echo "       → see core/CAPABILITIES.yaml for the module that already provides this; consume it via core/data or core/store"
  done < <(grep -nE "$INFRA_IMPORTS" "$f")
  while IFS=: read -r ln line; do
    printf '%s' "$line" | grep -q 'layer-boundary:' && continue
    printf '%s' "$line" | grep -qE '^\s*(//|\*)' && continue
    bad "FB-3 $rel:$ln constructs infra inside a feature: $(printf '%s' "$line" | sed 's/^[[:space:]]*//')"
    echo "       → a feature never owns an HttpClient / database / Settings instance — the capability already exists (core/CAPABILITIES.yaml)"
  done < <(grep -nE "$INFRA_CTORS" "$f")
done < <(find "$FEATURES" -path '*/src/*Main/*' -name '*.kt' -not -path '*/build/*' 2>/dev/null)

[ "$fail" = 0 ] || exit 1
echo "feature layer boundary: $n feature module(s) consume core/data + core/store only; no infra dependency, import or constructor under feature/"
