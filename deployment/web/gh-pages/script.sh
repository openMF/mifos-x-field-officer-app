#!/usr/bin/env bash
# deployment/web/gh-pages/script.sh
# Tier-1 web target — GitHub Pages.
#
# PINNED TO Kotlin/JS ON PURPOSE — do NOT swap to web-target.sh here. GitHub Pages cannot send custom
# response headers (no COOP/COEP), so it cannot host threaded Kotlin/Wasm or run the _worker.js relay
# (see github-pages#web_capabilities in core/registries/DEPLOYMENT_PROVIDER_REGISTRY.yaml:
# recommended_web_target: js). js is the universal-reach fallback that always works here. For the
# wasm/compatibility target with full feature parity, use deployment/web/cloudflare-pages/.
set -euo pipefail

# 1. Build the Kotlin/JS browser distribution (js is the only target GitHub Pages can serve properly).
#    Flavor drives the web <title> suffix: demo → " (Demo)", prod → none. Unset KMP_FLAVOR = default (demo).
./gradlew :cmp-web:jsBrowserDistribution ${KMP_FLAVOR:+-PkmpFlavor="$KMP_FLAVOR"}

# 2. Stage. actions/deploy-pages (CI) uploads from cmp-web/build/dist/js/productionExecutable/.
# Local-only: optionally push to gh-pages branch.
DIST="cmp-web/build/dist/js/productionExecutable"
[[ -d "$DIST" ]] || { echo "Web dist not found at $DIST"; exit 1; }

if [[ -n "${LOCAL_GH_PAGES_PUSH:-}" ]]; then
  npx gh-pages -d "$DIST" --message "deploy: $(git rev-parse --short HEAD)"
else
  echo "Built web dist at $DIST. CI uses actions/deploy-pages from this directory."
fi
