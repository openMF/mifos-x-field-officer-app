/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.network

import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.CertificatePinner
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import java.net.InetAddress
import javax.net.ssl.SSLPeerUnverifiedException
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * KMPPT-105 (M5): an access point's pins are enforced on a real TLS handshake. The client trusts the
 * test's own CA, so the only thing that can fail the connection is the pin.
 */
class CertificatePinningTest {

    private val ca = HeldCertificate.Builder().certificateAuthority(0).build()
    private val serverCert = HeldCertificate.Builder().addSubjectAlternativeName("localhost").signedBy(ca).build()
    private val otherKey = HeldCertificate.Builder().build()
    private val trustCa = HandshakeCertificates.Builder().addTrustedCertificate(ca.certificate).build()
    private val server = MockWebServer().apply {
        useHttps(HandshakeCertificates.Builder().heldCertificate(serverCert).build().sslSocketFactory())
        start(InetAddress.getByName("127.0.0.1"), 0)
    }

    // One route only (127.0.0.1): with IPv4 + IPv6, OkHttp retries the next address after the pin fails,
    // and the second route's connect error would hide the pinning failure this test exists to see.
    private val trustTestCaOnLoopback: okhttp3.OkHttpClient.Builder.() -> Unit = {
        sslSocketFactory(trustCa.sslSocketFactory(), trustCa.trustManager)
        dns { listOf(InetAddress.getByName("127.0.0.1")) }
    }

    @AfterTest
    fun stop() = server.close()

    private fun client(pins: List<String>) = pinnedOkHttpClient(
        host = "localhost",
        pins = pins,
        okHttp = trustTestCaOnLoopback,
        config = {},
    )

    private fun fetch(pins: List<String>): String = runBlocking {
        client(pins).use { it.get(server.url("/").toString()).bodyAsText() }
    }

    @Test
    fun theServersKeyAmongThePinsConnects() {
        server.enqueue(MockResponse.Builder().body("ok").build())
        val pins = listOf(CertificatePinner.pin(otherKey.certificate), CertificatePinner.pin(serverCert.certificate))
        assertEquals("ok", fetch(pins), "the backup pin may be listed first")
    }

    @Test
    fun aTrustedCertificateWithAnUnpinnedKeyIsRefused() {
        server.enqueue(MockResponse.Builder().body("ok").build())
        val anotherKey = HeldCertificate.Builder().build()
        val pins = listOf(CertificatePinner.pin(otherKey.certificate), CertificatePinner.pin(anotherKey.certificate))
        val failure = assertFailsWith<SSLPeerUnverifiedException> { fetch(pins) }
        assert("Certificate pinning failure" in failure.message.orEmpty()) { failure.message.orEmpty() }
    }

    @Test
    fun pinsBindToTheDeclaredHostOnly() {
        // Pins declared for another host do not apply to localhost: the request goes through.
        server.enqueue(MockResponse.Builder().body("ok").build())
        val unpinned = pinnedOkHttpClient(
            host = "api.example.com",
            pins = listOf(CertificatePinner.pin(otherKey.certificate)),
            okHttp = trustTestCaOnLoopback,
            config = {},
        )
        assertEquals("ok", runBlocking { unpinned.use { it.get(server.url("/").toString()).bodyAsText() } })
    }
}
