#!/usr/bin/env bash
# deployment/web/netlify/script.sh — Tier-2 web target: Netlify.
#
# Resolves THIS fork's web.target (compatibility | wasmJs | js) → builds → strips source maps → deploys.
# The Gradle task + dist dir come from deployment/_shared/scripts/web-target.sh — never hardcoded.
# Netlify reads the dist's `_headers` for COOP/COEP, so it supports every target; the _worker.js relay
# needs its own Netlify Function (not provided) — use deployment/web/cloudflare-pages/ for the relay.
#
# Needs NETLIFY_AUTH_TOKEN (+ optional NETLIFY_SITE_ID) in the environment (deploy flow materializes it).
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd)"
cd "$ROOT"
SH="deployment/_shared/scripts"

read -r TARGET TASK DIST < <(bash "$SH/web-target.sh" resolve)
echo "web.target=$TARGET → task $TASK → dist $DIST"

# Flavor drives the web <title> suffix: demo → " (Demo)", prod → none. Unset KMP_FLAVOR = default (demo).
./gradlew "$TASK" ${KMP_FLAVOR:+-PkmpFlavor="$KMP_FLAVOR"}
[ -d "$DIST" ] || { echo "web dist not found at $DIST (build failed?)" >&2; exit 1; }

STAGE="cmp-web/build/web-netlify-stage"
rm -rf "$STAGE"; mkdir -p "$STAGE"
rsync -a --exclude='*.map' "$DIST/" "$STAGE/"

echo "→ netlify deploy --prod --dir=$STAGE"
netlify deploy --prod --dir="$STAGE" ${NETLIFY_SITE_ID:+--site="$NETLIFY_SITE_ID"}
