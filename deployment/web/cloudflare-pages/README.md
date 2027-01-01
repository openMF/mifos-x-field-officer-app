# deployment/web/cloudflare-pages — Cloudflare Pages

**Tier:** 2 (opt-in)
**Owning capability:** `web-cloudflare-pages-publish`
**Output:** Compose web for `app-profile#web.target` (default `compatibility` = Kotlin/Wasm + Kotlin/JS fallback) → Cloudflare Pages. Full Wasm parity: `_headers` + the `_worker.js` relay.

## Why Cloudflare Pages

The native `_headers` file sets `Cross-Origin-Embedder-Policy: require-corp` +
`Cross-Origin-Opener-Policy: same-origin` so SharedArrayBuffer works
(required for Compose Multiplatform Wasm + Room/SQLite-on-wasm). GitHub Pages
cannot do this — see `../gh-pages/README.md`.

## Local deploy

One command — `script.sh` resolves `web.target`, builds the right Gradle task, strips source maps,
stages `_headers`/`_redirects`, and deploys to the fork's Pages project:

```bash
CLOUDFLARE_API_TOKEN=… CLOUDFLARE_ACCOUNT_ID=… bash deployment/web/cloudflare-pages/script.sh
```

The build task + dist dir are never hardcoded — they come from
`deployment/_shared/scripts/web-target.sh` (see `cmp-web/CONSUMPTION.md`). Override the production
branch with `CF_PAGES_BRANCH` (default `main`).

## Secrets required

| Alias                          | Env                          |
|--------------------------------|------------------------------|
| `cloudflare_pages_api_token`   | `CLOUDFLARE_PAGES_API_TOKEN` |
| `cloudflare_account_id`        | `CLOUDFLARE_ACCOUNT_ID`      |
