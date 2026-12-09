/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.serverconfig.impl

import kpt.core.model.utils.ServerConfig
import kpt.core.model.utils.ServerInstance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** The officer's own servers are stored as an address + tenant and read back as the same [ServerInstance]. */
class OwnServerMappingTest {

    private val server = ServerInstance(
        id = "a1",
        name = " Banco Arin (staging) ",
        config = ServerConfig(
            protocol = "https://",
            endPoint = " fineract.bancoarin.mx ",
            apiPath = "/fineract-provider/api/v1/",
            port = "443",
            tenant = " arin ",
        ),
        testedAtMs = 1_000L,
    )

    @Test
    fun aSavedServerReadsBackTrimmedAndWithNoDemoAccounts() {
        val back = server.toEntity().toModel()
        assertEquals("Banco Arin (staging)", back.name)
        assertEquals("fineract.bancoarin.mx", back.config.endPoint)
        assertEquals("arin", back.config.tenant)
        assertEquals(1_000L, back.testedAtMs)
        assertTrue(back.demoAccounts.isEmpty())
    }

    @Test
    fun theRowHasNoCredentialColumn() {
        // api.yaml#saveOwnServer excludes password / username / token — the entity cannot carry one.
        // A data class's toString lists every property, so a credential field would show up here.
        val columns = server.toEntity().toString()
        listOf("password", "username", "token").forEach { assertTrue(it !in columns.lowercase(), it) }
    }

    @Test
    fun anUntestedServerCannotBeSaved() {
        assertFailsWith<IllegalArgumentException> { server.copy(testedAtMs = null).toEntity() }
    }
}
