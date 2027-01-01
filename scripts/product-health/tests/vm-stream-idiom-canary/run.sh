#!/usr/bin/env bash
# vm-stream-idiom-canary — checks/vm-stream-idiom.sh catches every way a ViewModel leaves the stream.
#
#   S-1 GREEN: a ViewModel that EXPOSES its ScreenDataStream (derived with mapContent) → PASS (0)
#   S-2 RED:   `StateFlow<ScreenState<…>> = stream.state.mapContent{}.stateIn(…)` → FAIL (1), names VS-1 and VS-2
#   S-3 RED:   `stream.state.onEach { updateState { copy(x = it) } }` → FAIL (1), names VS-3
#   S-4 GREEN: the same collect with a `// stream-seed:` waiver above → PASS (0)
#   S-5 WARN:  a repository interface with a raw `fun observeTotal(): Flow<Double>` → WARN (2), names VS-4
#   S-6 GREEN: the same raw Flow with `// raw-flow:` on the line above → PASS (0)
#   S-7 RED:   `init { stream.state…onEach { track() }.launchIn(scope) }` (copies nothing) → FAIL (1), names VS-5
#   S-8 GREEN: the reaction as `.onFirstContent { }` + a one-shot `.state.firstOrNull` read → PASS (0)
# Every RED leg asserts the CHECK ID in the output (CI-1), not just the exit code.
set -uo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "$HERE/../../../.." && pwd)"
CHECK="$ROOT/scripts/product-health/checks/vm-stream-idiom.sh"
rc=0; ok() { echo "   ✅ $1"; }; bad() { echo "   ❌ $1"; rc=1; }

sandbox() { # sandbox <vm-body> [<repo-body>] -> prints sandbox dir
  local sb; sb="$(mktemp -d)"
  mkdir -p "$sb/feature/alpha/src/commonMain/kotlin/kpt/feature/alpha" "$sb/core/data/src/commonMain/kotlin/kpt/core/data/alpha"
  printf 'package kpt.feature.alpha\n\nclass AlphaViewModel(repository: AlphaRepository) : BaseViewModel<Unit, Nothing, AlphaAction>(Unit) {\n%s\n}\n' "$1" \
    > "$sb/feature/alpha/src/commonMain/kotlin/kpt/feature/alpha/AlphaViewModel.kt"
  printf 'package kpt.core.data.alpha\n\ninterface AlphaRepository {\n    fun itemsStream(scope: CoroutineScope): ScreenDataStream<List<Item>>\n%s\n}\n' "${2:-}" \
    > "$sb/core/data/src/commonMain/kotlin/kpt/core/data/alpha/AlphaRepository.kt"
  git -C "$sb" init -q && git -C "$sb" add -A
  echo "$sb"
}
run() { HEALTH_ROOT="$1" bash "$CHECK" 2>&1; }

# S-1 GREEN — exposes the stream, derives on it
sb=$(sandbox '    val items: ScreenDataStream<AlphaUi> = repository.itemsStream(viewModelScope)
        .mapContent { items, _ -> AlphaUi(items, total = items.sumOf { it.amount }) }
        .emptyIfContent { it.items.isEmpty() }')
out=$(run "$sb"); code=$?
if [ "$code" = 0 ] && ! printf '%s' "$out" | grep -q 'VS-'; then ok "S-1 exposed stream passes"; else bad "S-1 exposed stream should pass (exit $code): $out"; fi
rm -rf "$sb"

# S-2 RED — the re-wrap
sb=$(sandbox '    private val stream = repository.itemsStream(viewModelScope)
    val screenState: StateFlow<ScreenState<AlphaUi>> = stream.state
        .mapContent { items, _ -> AlphaUi(items) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ScreenState.Loading)')
out=$(run "$sb"); code=$?
if [ "$code" = 1 ] && printf '%s' "$out" | grep -q 'VS-1' && printf '%s' "$out" | grep -q 'VS-2'; then ok "S-2 re-wrap fails naming VS-1 + VS-2"; else bad "S-2 re-wrap should fail with VS-1 + VS-2 (exit $code): $out"; fi
rm -rf "$sb"

# S-3 RED — stream state copied into ViewModel state
sb=$(sandbox '    init {
        repository.itemsStream(viewModelScope).state
            .onEach { s -> updateState { copy(items = s) } }
            .launchIn(viewModelScope)
    }')
out=$(run "$sb"); code=$?
if [ "$code" = 1 ] && printf '%s' "$out" | grep -q 'VS-3'; then ok "S-3 collect-into-state fails naming VS-3"; else bad "S-3 collect-into-state should fail with VS-3 (exit $code): $out"; fi
rm -rf "$sb"

# S-4 GREEN — the same collect, waived as a one-shot form seed
sb=$(sandbox '    init {
        // stream-seed: one-shot form prefill from the source record; the form owns the values afterwards
        repository.itemsStream(viewModelScope).loadOnce().state
            .onEach { s -> updateState { copy(seed = s) } }
            .launchIn(viewModelScope)
    }')
out=$(run "$sb"); code=$?
if [ "$code" = 0 ]; then ok "S-4 stream-seed waiver passes"; else bad "S-4 stream-seed waiver should pass (exit $code): $out"; fi
rm -rf "$sb"

# S-5 WARN — raw Flow read on the repository interface
sb=$(sandbox '    val items: ScreenDataStream<List<Item>> = repository.itemsStream(viewModelScope)' \
            '    fun observeTotal(): Flow<Double>')
out=$(run "$sb"); code=$?
if [ "$code" = 2 ] && printf '%s' "$out" | grep -q 'VS-4'; then ok "S-5 raw Flow read warns naming VS-4"; else bad "S-5 raw Flow read should WARN with VS-4 (exit $code): $out"; fi
rm -rf "$sb"

# S-6 GREEN — the raw Flow, waived with a reason
sb=$(sandbox '    val items: ScreenDataStream<List<Item>> = repository.itemsStream(viewModelScope)' \
            '    // raw-flow: consumed by the home-screen widget, not a screen
    fun observeTotal(): Flow<Double>')
out=$(run "$sb"); code=$?
if [ "$code" = 0 ]; then ok "S-6 raw-flow waiver passes"; else bad "S-6 raw-flow waiver should pass (exit $code): $out"; fi
rm -rf "$sb"

# S-7 RED — a side-collector that copies nothing (analytics) is still a second subscriber started in init
sb=$(sandbox '    val items: ScreenDataStream<List<Item>> = repository.itemsStream(viewModelScope)

    init {
        items.state
            .filterIsInstance<ScreenState.Content<List<Item>>>()
            .take(1)
            .onEach { tracker.trackListViewed(it.data.size) }
            .launchIn(viewModelScope)
    }')
out=$(run "$sb"); code=$?
if [ "$code" = 1 ] && printf '%s' "$out" | grep -q 'VS-5'; then ok "S-7 init side-collector fails naming VS-5"; else bad "S-7 init side-collector should fail with VS-5 (exit $code): $out"; fi
rm -rf "$sb"

# S-8 GREEN — the same reaction as a tap on the stream; a one-shot read via .state.firstOrNull is not a collector
sb=$(sandbox '    val items: ScreenDataStream<List<Item>> = repository.itemsStream(viewModelScope)
        .onFirstContent { tracker.trackListViewed(it.size) }

    fun onDelete(id: String) = viewModelScope.launch {
        val settled = repository.itemStream(id, viewModelScope).state.firstOrNull { it !is ScreenState.Loading }
        repository.delete(id)
    }')
out=$(run "$sb"); code=$?
if [ "$code" = 0 ]; then ok "S-8 onFirstContent tap + one-shot read pass"; else bad "S-8 onFirstContent tap should pass (exit $code): $out"; fi
rm -rf "$sb"

[ "$rc" = 0 ] && echo "vm-stream-idiom CANARY PASS" || echo "vm-stream-idiom CANARY FAIL"
exit $rc
