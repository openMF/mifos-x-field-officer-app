#!/usr/bin/env bash
# checks/vm-stream-idiom.sh — a ViewModel EXPOSES the stream; it never re-wraps or copies it.
#
# WHY THIS EXISTS
# core-base/store hands a feature ONE object for a read: ScreenDataStream — state + freshness +
# refresh/retry. The template used to teach two ways to consume it, and forks copied the wrong one:
#   (a) expose the stream → `ScreenContent(stream = …)` owns Loading/Empty/Error, retry is wired and
#       freshness travels with it;
#   (b) `stream.state.mapContent { … }.stateIn(…)` → a `StateFlow<ScreenState<…>>` the screen renders
#       through `ScreenContent(state = …)`, plus a second `freshness.stateIn`, plus a hand-wired onRetry —
#       or worse, `stream.state.onEach { updateState { copy(x = it) } }`, copying the store's decision
#       into ViewModel state where it lags the stream and loses retry and freshness.
# Measured 2026-12-25, before this check: 11 of 32 template ViewModels did (b); a fork built on the
# template had 82 ViewModels, 9 of them on (a). The stream operators (`mapContent` / `combineContent` /
# `emptyIfContent` / `loadOnce` / `combineScreenStreams` / `switchScreenStream` on `ScreenDataStream`)
# exist precisely so (b) is never needed. This check makes (b) a build failure.
#
#   VS-1 FAIL  a feature ViewModel declares a `StateFlow<ScreenState<…>>` (the re-wrap)
#   VS-2 FAIL  a feature ViewModel applies `.stateIn(` to a stream's `.state` or `.freshness`
#   VS-3 FAIL  a feature ViewModel collects a stream's `.state` into its own state
#              (`.state` then `.onEach`/`.collect` then `updateState` / `mutableStateFlow` / `update {`)
#              — waiver `// stream-seed: <reason>` within the 3 lines above the `.state` line, for a
#              one-shot form prefill that the form, not the store, owns afterwards
#   VS-5 FAIL  a feature ViewModel launches its OWN collector on a stream (`.state` then `.launchIn(` /
#              `.collect {` within 8 lines) — an `init { … }` side-collector starts the read before any
#              screen subscribes; a one-shot reaction belongs on the stream: `.onFirstContent { … }`
#              — same `// stream-seed:` waiver as VS-3
#   VS-4 WARN  a core/data repository INTERFACE exposes a raw `Flow<…>` read beside its streams (the
#              S5-2 split-read path: a second DAO query over rows a stream already carries)
#              — waiver `// raw-flow: <reason>` on the line above the declaration
#
# Scope: `feature/**/src/commonMain/**/*ViewModel.kt` (flat or nested module layout) and
# `core/data/**/src/commonMain/**/*Repository.kt` (interfaces, not `*Impl.kt`). Fixtures under tests/
# are skipped. Pure bash + grep/awk — runs identically on every platform and in CI.
# exit 0 PASS · 1 FAIL (blocks) · 2 WARN.
set -uo pipefail
: "${HEALTH_ROOT:?vm-stream-idiom: HEALTH_ROOT not set (run via product-health.sh)}"
cd "$HEALTH_ROOT" || exit 0

fail=0; warn=0

vms="$(git ls-files 'feature/*ViewModel.kt' 2>/dev/null | grep '/src/commonMain/' | grep -vE '^(tests|scripts/product-health/tests)/' || true)"
repos="$(git ls-files 'core/data/*Repository.kt' 2>/dev/null | grep '/src/commonMain/' | grep -vE 'Impl\.kt$|^(tests|scripts/product-health/tests)/' || true)"

# ── VS-1: the re-wrap type ───────────────────────────────────────────────────────────────────────
for f in $vms; do
  while IFS= read -r hit; do
    [ -n "$hit" ] || continue
    echo "VS-1 FAIL — $f:$hit"
    echo "       → expose the ScreenDataStream (derive with mapContent/combineContent ON the stream); the screen renders it with ScreenContent(stream = …)"
    fail=1
  done < <(grep -nE 'StateFlow<ScreenState<' "$f" | grep -vE '^[0-9]+:[[:space:]]*(\*|//)' | cut -c1-160)   # code only — a KDoc line that NAMES the anti-pattern is not one
done

# ── VS-2: stateIn applied to a stream's state/freshness (≤4 lines apart) ────────────────────────
# ── VS-3: a stream's state collected into ViewModel state (≤8 lines, no stream-seed waiver) ─────
for f in $vms; do
  awk -v file="$f" '
    { lines[NR] = $0 }
    END {
      for (i = 1; i <= NR; i++) {
        if (lines[i] !~ /\.(state|freshness)([^A-Za-z_]|$)/) continue
        # VS-2 — the same line or the next 4 carry .stateIn(
        for (j = i; j <= i + 4 && j <= NR; j++) {
          if (lines[j] ~ /\.stateIn\(/) {
            printf "VS-2 FAIL — %s:%d: stream .state/.freshness re-wrapped with stateIn (line %d)\n", file, i, j
            printf "       → hand the stream itself to the screen; freshness is collected from stream.freshness where it is shown\n"
            vs2 = 1; break
          }
        }
        # VS-3 — collected into VM state within 8 lines, unless a stream-seed waiver sits above
        waived = 0
        for (k = i - 3; k < i; k++) if (k >= 1 && lines[k] ~ /stream-seed:/) waived = 1
        if (waived) continue
        sawCollector = 0
        for (j = i; j <= i + 8 && j <= NR; j++) {
          if (lines[j] ~ /\.(onEach|collect|collectLatest)[[:space:]]*\{/) sawCollector = 1
          if (sawCollector && lines[j] ~ /(updateState[[:space:]]*\{|mutableStateFlow|[^A-Za-z_]update[[:space:]]*\{)/) {
            printf "VS-3 FAIL — %s:%d: stream state copied into ViewModel state (line %d)\n", file, i, j
            printf "       → expose the stream (or combineScreenStreams / switchScreenStream it); for a one-shot form prefill add `// stream-seed: <reason>` above\n"
            break
          }
        }
      }
      if (vs2 || sawCollector) exit 0
    }' "$f" | while IFS= read -r line; do echo "$line"; done
done
# awk ran in a subshell pipeline — recover the verdict from the printed lines
if [ -n "$vms" ] && for f in $vms; do awk '
    { lines[NR] = $0 }
    END {
      for (i = 1; i <= NR; i++) {
        if (lines[i] !~ /\.(state|freshness)([^A-Za-z_]|$)/) continue
        for (j = i; j <= i + 4 && j <= NR; j++) if (lines[j] ~ /\.stateIn\(/) { bad = 1 }
        waived = 0
        for (k = i - 3; k < i; k++) if (k >= 1 && lines[k] ~ /stream-seed:/) waived = 1
        if (waived) continue
        saw = 0
        for (j = i; j <= i + 8 && j <= NR; j++) {
          if (lines[j] ~ /\.(onEach|collect|collectLatest)[[:space:]]*\{/) saw = 1
          if (saw && lines[j] ~ /(updateState[[:space:]]*\{|mutableStateFlow|[^A-Za-z_]update[[:space:]]*\{)/) { bad = 1; break }
        }
      }
      exit bad ? 1 : 0
    }' "$f" || exit 1; done; then :; else fail=1; fi

# ── VS-5: a side-collector on a stream inside the ViewModel (≤8 lines, no stream-seed waiver) ───
# `init { stream.state.onEach { track(it) }.launchIn(viewModelScope) }` copies nothing (so VS-3 is
# silent) but is still wrong: it is a SECOND subscriber that starts the read the moment the ViewModel
# exists, before any screen collects, and a hidden side-effect at construction. A one-shot reaction to
# data (an analytics event, a prefetch) is a TAP on the stream — `.onFirstContent { … }` — which fires
# when the SCREEN's collector reaches Content and keeps the stream the single subscriber.
for f in $vms; do
  awk -v file="$f" '
    { lines[NR] = $0 }
    END {
      for (i = 1; i <= NR; i++) {
        if (lines[i] !~ /\.state([^A-Za-z_]|$)/) continue
        if (lines[i] ~ /\.state[[:space:]]*$/ == 0 && lines[i] ~ /\.state\.(first|firstOrNull)/) continue   # one-shot read through the store, not a collector
        waived = 0
        for (k = i - 3; k < i; k++) if (k >= 1 && lines[k] ~ /stream-seed:/) waived = 1
        if (waived) continue
        for (j = i; j <= i + 8 && j <= NR; j++) {
          if (lines[j] ~ /\.launchIn\(|\.(collect|collectLatest)[[:space:]]*\{/) {
            printf "VS-5 FAIL — %s:%d: a side-collector on a stream inside the ViewModel (line %d)\n", file, i, j
            printf "       → tap the stream instead: `.onFirstContent { … }` fires when the SCREEN collects; the ViewModel never launches its own collector\n"
            bad = 1; break
          }
        }
      }
      exit bad ? 1 : 0
    }' "$f"
  [ $? -eq 1 ] && fail=1
done

# ── VS-4: raw Flow reads on a repository interface ──────────────────────────────────────────────
for f in $repos; do
  awk -v file="$f" '
    { lines[NR] = $0 }
    END {
      for (i = 1; i <= NR; i++) {
        if (lines[i] !~ /^[[:space:]]*fun [A-Za-z_][A-Za-z0-9_]*\(.*\)[[:space:]]*:[[:space:]]*Flow</) continue
        if (i > 1 && lines[i-1] ~ /raw-flow:/) continue
        printf "VS-4 WARN — %s:%d: %s\n", file, i, lines[i]
        printf "       → read it THROUGH the store stream (derive with mapContent) or waive with `// raw-flow: <reason>` on the line above\n"
        n++
      }
      exit n ? 2 : 0
    }' "$f"
  rc=$?
  [ "$rc" -eq 2 ] && warn=1
done

if [ "$fail" -eq 1 ]; then
  echo "vm-stream-idiom: FAIL — a ViewModel re-wraps, copies or side-collects a ScreenDataStream (VS-1/VS-2/VS-3/VS-5). Expose the stream; derive on it; tap it with onFirstContent."
  exit 1
fi
if [ "$warn" -eq 1 ]; then
  echo "vm-stream-idiom: WARN — a repository exposes a raw Flow read beside its streams (VS-4)"
  exit 2
fi
echo "vm-stream-idiom: every feature ViewModel exposes its ScreenDataStream (no re-wrap, no copy); repositories read through the store"
exit 0
