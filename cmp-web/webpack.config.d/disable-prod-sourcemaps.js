// Drop source-map generation from the PRODUCTION web bundle.
//
// Root cause of the CI "The hosted runner lost communication with the server … starves it for
// CPU/Memory" failures at `:cmp-web:jsBrowserProductionWebpack`: the Kotlin/JS webpack integration
// pushes a webpack `SourceMapDevToolPlugin` with `noSources: false`, which embeds every source and
// emits a ~45 MB `cmp-web.js.map` for a full fork bundle (the "Cannot rewrite paths in JavaScript
// source maps: Too many sources" message is the same machinery straining). Building and holding
// that map in the Node webpack process, stacked on the Gradle (-Xmx6g) and Kotlin (-Xmx4g) daemons,
// pushes the 16 GB `ubuntu-latest` runner past its memory ceiling and the hosted VM is reclaimed
// mid-task. The bare template bundle is small enough to stay under the ceiling (upstream CI green);
// a full fork with many feature modules is not.
//
// IMPORTANT: `config.devtool = false` (already set by the generated base config) does NOT remove
// this — the Kotlin plugin adds `SourceMapDevToolPlugin` explicitly, independently of `devtool`, so
// the map is emitted regardless. We therefore strip the plugin itself (and the paired, now-pointless
// `source-map-loader` pre-rule) for production. A deployed production web app never serves these
// maps, so this costs nothing; the dev-server build (`config.mode === 'development'`) is untouched
// and keeps full source maps for debugging.
if (config.mode === 'production') {
    const webpack = require('webpack');
    config.plugins = (config.plugins || []).filter(
        (p) => !(p instanceof webpack.SourceMapDevToolPlugin),
    );
    config.module = config.module || {};
    config.module.rules = (config.module.rules || []).filter(
        (r) => !(r && Array.isArray(r.use) && r.use.indexOf('source-map-loader') !== -1),
    );
}
