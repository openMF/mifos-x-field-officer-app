# deployment/web/netlify — Netlify

**Tier:** 2 (opt-in)
**Owning capability:** `web-netlify-publish`
**Output:** Compose web for `app-profile#web.target` (default `compatibility` = Kotlin/Wasm + Kotlin/JS fallback) → Netlify

## What this deploys

Web bundle deployed via `netlify-cli`. `netlify.toml` sets the COOP/COEP
response headers + SPA-fallback redirect required for Compose Multiplatform
Wasm features. The relay (`_worker.js`) needs its own Netlify Function — use
`../cloudflare-pages/` for the relay.

## Local deploy

`script.sh` resolves `web.target`, builds the right Gradle task, strips source maps, and deploys —
the task + dist dir are never hardcoded (`deployment/_shared/scripts/web-target.sh`):

```bash
NETLIFY_AUTH_TOKEN=… NETLIFY_SITE_ID=… bash deployment/web/netlify/script.sh
```

## Secrets required

| Alias                  | Env                   |
|------------------------|-----------------------|
| `netlify_auth_token`   | `NETLIFY_AUTH_TOKEN`  |
| `netlify_site_id`      | `NETLIFY_SITE_ID`     |
