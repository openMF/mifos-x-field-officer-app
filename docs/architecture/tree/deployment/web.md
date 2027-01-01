# `deployment/web/`

> Part of [`deployment/`](../deployment.md)  
> **Measured:** 25 tracked files — 8× `.yaml`, 4× `.md`, 4× `.sh`, 4× `.yml`, 2× `.toml`

### Contents

`cloudflare-pages/`, `gh-pages/`, `netlify/`, `vercel/`

### Docs in the tree

| Path | |
|---|---|
| `deployment/web/cloudflare-pages/README.md` | deployment/web/cloudflare-pages — Cloudflare Pages |
| `deployment/web/gh-pages/README.md` | deployment/web/gh-pages — GitHub Pages |
| `deployment/web/netlify/README.md` | deployment/web/netlify — Netlify |
| `deployment/web/vercel/README.md` | deployment/web/vercel — Vercel |

<!-- tree-scaffold:end -->
## Significance

Four web hosts for the shared Compose UI — `cloudflare-pages` (default, full-feature),
`gh-pages`, `netlify`, `vercel`. No signing and no review queue, so a web deploy is the
**fast feedback loop**: it proves the shared Compose code renders and the app boots without
waiting on a store. A UI regression here is in the shared code, not a platform shell.

### Build target (`web.target`) — the one knob

A Compose web app compiles through one of two Kotlin backends (see
[kotlinlang.org/docs/web-overview](https://kotlinlang.org/docs/web-overview.html)): **Kotlin/JS**
(app runs as JavaScript, universal reach, slower) or **Kotlin/Wasm** (app runs as WebAssembly/WasmGC,
modern browsers, near-JVM speed). `app-profile/platforms/web/web.yaml#web.target` picks:

| `web.target` | Gradle task | dist dir |
|---|---|---|
| `compatibility` *(default)* | `:cmp-web:composeCompatibilityBrowserDistribution` | `cmp-web/build/dist/composeWebCompatibility/productionExecutable` |
| `wasmJs` | `:cmp-web:wasmJsBrowserDistribution` | `cmp-web/build/dist/wasmJs/productionExecutable` |
| `js` | `:cmp-web:jsBrowserDistribution` | `cmp-web/build/dist/js/productionExecutable` |

`compatibility` is the default — Kotlin's recommendation for a shared Compose UI: wasm on modern
browsers, automatic Kotlin/JS fallback on the rest. **No deploy file hardcodes a Gradle task** —
every `config.yaml`/`script.sh`/`workflow-snippet.yml` resolves the task + dist from
[`deployment/_shared/scripts/web-target.sh`](../../../deployment/_shared/scripts/web-target.sh).

### Host ↔ target mapping

The host's capabilities bound which targets work. Cloudflare Pages sends `_headers` (COOP/COEP),
serves `application/wasm` + brotli, and runs the `_worker.js` relay, so it supports every target
(including threaded wasm). Netlify/Vercel honour headers but need their own relay function.
**GitHub Pages cannot send headers or run the relay, so it is pinned to `js`.** Each host's abilities
and `supported_web_targets` are declared in
`core/registries/DEPLOYMENT_PROVIDER_REGISTRY.yaml#<provider>.web_capabilities`; `/idea-deploy` gates
the chosen target against them before building.
