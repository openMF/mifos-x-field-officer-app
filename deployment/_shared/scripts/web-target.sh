#!/usr/bin/env bash
# deployment/_shared/scripts/web-target.sh — resolve the web build TARGET → Gradle task + dist dir.
#
# Kotlin offers two web backends for a Compose Multiplatform UI (see kotlinlang.org/docs/web-overview):
#   • Kotlin/JS   — the app runs as JavaScript (universal browser reach, slower).
#   • Kotlin/Wasm — the app runs as WebAssembly/WasmGC (modern browsers only, near-JVM speed).
# "Compatibility mode" ships BOTH + a loader that picks wasm on modern browsers and falls back to js
# on the rest — Kotlin's recommended setup for a shared Compose UI. This is the SINGLE place that maps
# the chosen target to its Gradle task and output directory; every web deploy target (cloudflare-pages,
# netlify, vercel, gh-pages) and /idea-deploy resolve through here instead of hardcoding one task.
#
# The target is a fork value: app-profile/platforms/web/web.yaml#web.target → gradle/fork.properties
# (web.target, via deployment/_shared/config.rb) → read at run time with fork-identity.sh. deployment/
# is template-owned and byte-identical in every fork, so nothing fork-specific is committed here.
#
#   web-target.sh target   → the resolved target name  (compatibility | wasmJs | js)
#   web-target.sh task      → the Gradle task to build it  (e.g. :cmp-web:composeCompatibilityBrowserDistribution)
#   web-target.sh dist      → the dist directory the build emits  (repo-relative)
#   web-target.sh resolve   → all three as TARGET<TAB>TASK<TAB>DIST (one line)
#
# Override for a one-off without touching app-profile: WEB_TARGET=wasmJs web-target.sh task
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd)"
HERE="$(dirname "${BASH_SOURCE[0]}")"

DEFAULT_TARGET="compatibility"

resolve_target() {
  local t="${WEB_TARGET:-}"
  if [ -z "$t" ]; then
    t="$(bash "$HERE/fork-identity.sh" get web.target 2>/dev/null || true)"
  fi
  t="${t:-$DEFAULT_TARGET}"
  case "$t" in
    compatibility|wasmJs|js) echo "$t" ;;
    *)
      echo "web-target: unknown web.target '$t' (expected compatibility|wasmJs|js); using $DEFAULT_TARGET" >&2
      echo "$DEFAULT_TARGET" ;;
  esac
}

task_for() {
  case "$1" in
    compatibility) echo ":cmp-web:composeCompatibilityBrowserDistribution" ;;
    wasmJs)        echo ":cmp-web:wasmJsBrowserDistribution" ;;
    js)            echo ":cmp-web:jsBrowserDistribution" ;;
  esac
}

dist_for() {
  case "$1" in
    compatibility) echo "cmp-web/build/dist/composeWebCompatibility/productionExecutable" ;;
    wasmJs)        echo "cmp-web/build/dist/wasmJs/productionExecutable" ;;
    js)            echo "cmp-web/build/dist/js/productionExecutable" ;;
  esac
}

TARGET="$(resolve_target)"
case "${1:-resolve}" in
  target)  echo "$TARGET" ;;
  task)    task_for "$TARGET" ;;
  dist)    dist_for "$TARGET" ;;
  resolve) printf '%s\t%s\t%s\n' "$TARGET" "$(task_for "$TARGET")" "$(dist_for "$TARGET")" ;;
  *) echo "usage: web-target.sh {target|task|dist|resolve}" >&2; exit 2 ;;
esac
