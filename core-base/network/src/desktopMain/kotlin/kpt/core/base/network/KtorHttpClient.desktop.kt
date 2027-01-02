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
import io.ktor.client.engine.okhttp.OkHttp
import kpt.core.base.security.CertificatePinConfig
import okhttp3.CertificatePinner
import okhttp3.OkHttpClient

/** `httpClient` on Desktop (JVM). */
actual fun httpClient(config: HttpClientConfig<*>.() -> Unit) = HttpClient(OkHttp) {
    config(this)
}

/** `pinnedHttpClient` on desktop: OkHttp rejects a chain for [host] that carries none of [pins]. */
actual fun pinnedHttpClient(host: String, pins: List<String>, config: HttpClientConfig<*>.() -> Unit) =
    pinnedOkHttpClient(host, pins, okHttp = {}, config = config)

/**
 * [pinnedHttpClient] with an [okHttp] hook applied before the pinner — for tests, which must trust their
 * own local CA so that a handshake fails on the pin rather than on an untrusted certificate.
 */
internal fun pinnedOkHttpClient(
    host: String,
    pins: List<String>,
    okHttp: OkHttpClient.Builder.() -> Unit,
    config: HttpClientConfig<*>.() -> Unit,
) = HttpClient(OkHttp) {
    engine {
        config {
            okHttp()
            certificatePinner(CertificatePinner.Builder().apply { pins.forEach { add(host, it) } }.build())
        }
    }
    config(this)
}

internal actual fun HttpClientConfig<*>.installProxyPlugin(
    proxiedHosts: List<String>,
    corsProxyBaseUrl: String,
) = Unit

/**
 * Creates an OkHttp-based [HttpClient] with TLS certificate pinning applied.
 */
fun httpClient(
    pinConfig: CertificatePinConfig,
    config: HttpClientConfig<*>.() -> Unit,
) = HttpClient(OkHttp) {
    if (pinConfig.pins.isNotEmpty()) {
        engine {
            config {
                certificatePinner(
                    CertificatePinner.Builder().apply {
                        pinConfig.pins.forEach { (host, hashes) ->
                            hashes.forEach { hash -> add(host, "sha256/$hash") }
                        }
                    }.build(),
                )
            }
        }
    }
    config(this)
}
