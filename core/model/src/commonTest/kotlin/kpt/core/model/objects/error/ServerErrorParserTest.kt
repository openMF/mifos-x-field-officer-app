/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.objects.error

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ServerErrorParserTest {

    @Test
    fun confirmed4xxClientRejectionReturnsTrue() {
        val ktor403 = IllegalStateException(
            "Client request(POST https://example.test/loans/7/transactions?command=reAge) invalid: 403 Forbidden. " +
                "Text: \"{\"defaultUserMessage\":\"Validation errors exist.\"," +
                "\"errors\":[{\"defaultUserMessage\":\"Loan cannot be re-aged\"}]}\"",
        )
        val body400 = IllegalStateException(
            """{"httpStatusCode":"400","defaultUserMessage":"Invalid start date"}""",
        )

        assertTrue(ktor403.isClientRejectionError())
        assertTrue(body400.isClientRejectionError())
    }

    @Test
    fun fiveXxConflictAndTransportFailuresAreNotTreatedAsPreCommitRejections() {
        val server500WithBody = IllegalStateException(
            "Server error(POST https://example.test/loans/7/transactions?command=reAge): 500 Internal Server Error. " +
                "Text: \"{\"httpStatusCode\":\"500\",\"defaultUserMessage\":\"Unexpected server failure\"}\"",
        )
        val http409Conflict = IllegalStateException(
            """{"httpStatusCode":"409","defaultUserMessage":"Duplicate attempt"}""",
        )
        val lostResponse = IllegalStateException("Socket closed")

        assertFalse(server500WithBody.isClientRejectionError())
        assertFalse(http409Conflict.isClientRejectionError())
        assertFalse(lostResponse.isClientRejectionError())
        assertFalse((null as Throwable?).isClientRejectionError())
    }
}
