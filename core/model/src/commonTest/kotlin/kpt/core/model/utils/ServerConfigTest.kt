/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ServerConfigTest {

    // Regression: the field gateway has no explicit port, so the old regex's optional port group did
    // not match. On Kotlin/Wasm that truncated MatchResult.destructured and component3()/component4()
    // threw "Empty list doesn't contain element at index 3" — crashing composition on the web app at
    // startup (AppServerConfig.DEFAULT). The parse must keep the host, the apiPath and a defaulted port.
    @Test
    fun portLessHttpsUrl_keepsHostAndPath_defaultsPort() {
        val config = serverConfigOf("https://apis.mifos.community/1.0/field/v1/", "mifos-bank-1")
        assertEquals(
            ServerConfig(
                protocol = "https://",
                endPoint = "apis.mifos.community",
                apiPath = "/1.0/field/v1/",
                port = "443",
                tenant = "mifos-bank-1",
            ),
            config,
        )
    }

    @Test
    fun explicitPortAndHttp_areParsed() {
        val config = serverConfigOf("http://localhost:8080/fineract-provider/api/v1/", "default")
        assertEquals(
            ServerConfig(
                protocol = "http://",
                endPoint = "localhost",
                apiPath = "/fineract-provider/api/v1/",
                port = "8080",
                tenant = "default",
            ),
            config,
        )
    }

    @Test
    fun urlWithoutPath_getsRootApiPath() {
        val config = serverConfigOf("https://example.com", "t")
        assertEquals("/", config?.apiPath)
        assertEquals("example.com", config?.endPoint)
        assertEquals("443", config?.port)
    }

    @Test
    fun nonHttpUrl_isNull() {
        assertNull(serverConfigOf("ftp://example.com/x", "t"))
        assertNull(serverConfigOf("example.com", "t"))
    }

    @Test
    fun nonNumericPort_isNull() {
        assertNull(serverConfigOf("https://host:abc/path", "t"))
    }

    @Test
    fun rebuiltBaseUrl_roundTripsThroughBaseUrl() {
        val config = serverConfigOf("https://apis.mifos.community/1.0/field/v1/", "t")
        assertEquals("https://apis.mifos.community/1.0/field/v1/", config?.baseUrl())
    }
}
