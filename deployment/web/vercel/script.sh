#!/usr/bin/env bash
# deployment/web/vercel/script.sh — Tier-2 web target: Vercel.
#
# Resolves THIS fork's web.target (compatibility | wasmJs | js) → builds → strips source maps → deploys.
# The Gradle task + dist dir come from deployment/_shared/scripts/web-target.sh — never hardcoded.
# Vercel honours custom headers via vercel.json, so it supports every target; the _worker.js relay needs
# its own Vercel Function (not provided) — use deployment/web/cloudflare-pages/ for the relay.
#
# Needs VERCEL_TOKEN in the environment (deploy flow materializes it).
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd)"
cd "$ROOT"
SH="deployment/_shared/scripts"

read -r TARGET TASK DIST < <(bash "$SH/web-target.sh" resolve)
echo "web.target=$TARGET → task $TASK → dist $DIST"

# Flavor drives the web <title> suffix: demo → " (Demo)", prod → none. Unset KMP_FLAVOR = default (demo).
./gradlew "$TASK" ${KMP_FLAVOR:+-PkmpFlavor="$KMP_FLAVOR"}
[ -d "$DIST" ] || { echo "web dist not found at $DIST (build failed?)" >&2; exit 1; }

STAGE="cmp-web/build/web-vercel-stage"
rm -rf "$STAGE"; mkdir -p "$STAGE"
rsync -a --exclude='*.map' "$DIST/" "$STAGE/"

echo "→ vercel deploy --prod $STAGE"
vercel deploy --prod --token "$VERCEL_TOKEN" "$STAGE"
