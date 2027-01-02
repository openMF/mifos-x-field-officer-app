/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.network

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.engine.darwin.certificates.CertificatePinner

/** `httpClient` on Apple/native. */
actual fun httpClient(config: HttpClientConfig<*>.() -> Unit) = HttpClient(Darwin) {
    config(this)
}

internal actual fun HttpClientConfig<*>.installProxyPlugin(
    proxiedHosts: List<String>,
    corsProxyBaseUrl: String,
) = Unit

/** `pinnedHttpClient` on Apple: Darwin's challenge handler rejects a chain for [host] carrying none of [pins]. */
actual fun pinnedHttpClient(host: String, pins: List<String>, config: HttpClientConfig<*>.() -> Unit) =
    HttpClient(Darwin) {
        engine {
            handleChallenge(CertificatePinner.Builder().apply { pins.forEach { add(host, it) } }.build())
        }
        config(this)
    }
