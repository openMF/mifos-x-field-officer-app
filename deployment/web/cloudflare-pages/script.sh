#!/usr/bin/env bash
# deployment/web/cloudflare-pages/script.sh — Tier-2 web target: Cloudflare Pages.
#
# Builds the web dist for THIS fork's web.target (compatibility | wasmJs | js), strips source maps
# (Pages rejects any file >25 MiB and a Compose wasm .map is ~34 MB), stages the Cloudflare config
# files (_headers for COOP/COEP, _redirects for SPA routing), and deploys. The Gradle task + dist dir
# come from deployment/_shared/scripts/web-target.sh — never hardcoded, so flipping web.target in
# app-profile is the only change needed to switch backend. Cloudflare serves application/wasm + brotli
# and honours _headers, so it supports all three targets (default: compatibility — wasm + js fallback).
#
# Needs CLOUDFLARE_API_TOKEN + CLOUDFLARE_ACCOUNT_ID in the environment (the deploy flow materializes
# them from the vault first). Override the production branch with CF_PAGES_BRANCH (default: main).
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd)"
cd "$ROOT"
HERE="deployment/web/cloudflare-pages"
SH="deployment/_shared/scripts"

read -r TARGET TASK DIST < <(bash "$SH/web-target.sh" resolve)
echo "web.target=$TARGET → task $TASK → dist $DIST"

# Flavor drives the web <title> suffix: demo → " (Demo)", prod → none. Unset KMP_FLAVOR builds the
# default (demo) — right for the template showcase; a production site sets KMP_FLAVOR=prod.
./gradlew "$TASK" ${KMP_FLAVOR:+-PkmpFlavor="$KMP_FLAVOR"}
[ -d "$DIST" ] || { echo "web dist not found at $DIST (build failed?)" >&2; exit 1; }

STAGE="cmp-web/build/web-cloudflare-stage"
rm -rf "$STAGE"; mkdir -p "$STAGE"
rsync -a --exclude='*.map' "$DIST/" "$STAGE/"
cp "$HERE/_headers"   "$STAGE/_headers"
cp "$HERE/_redirects" "$STAGE/_redirects"

PROJECT="$(bash "$SH/fork-identity.sh" get web.cloudflare.project)"
PROJECT="${PROJECT:-$(basename "$ROOT")}"
BRANCH="${CF_PAGES_BRANCH:-main}"

echo "→ wrangler pages deploy $STAGE --project-name=$PROJECT --branch=$BRANCH"
wrangler pages deploy "$STAGE" --project-name="$PROJECT" --branch="$BRANCH"
