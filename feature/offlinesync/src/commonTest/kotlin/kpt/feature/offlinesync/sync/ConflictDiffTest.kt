/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.offlinesync.sync

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** The Conflict screen shows only what differs (ui.yaml#conflict_diff). */
class ConflictDiffTest {

    @Test
    fun onlyTheFieldsThatDifferAreShown() {
        val diff = conflictDiff(
            localJson = """{"name":"Rekha Yadav","mobileNo":"98765 43210","dateOfBirth":"12 Mar 1988"}""",
            serverJson = """{"name":"Rekha Yadav","mobileNo":"91234 56780","dateOfBirth":"21 Mar 1988"}""",
        )

        assertIs<ConflictDiff.Fields>(diff)
        assertEquals(
            listOf(
                FieldDiff("mobileNo", "98765 43210", "91234 56780"),
                FieldDiff("dateOfBirth", "12 Mar 1988", "21 Mar 1988"),
            ),
            diff.fields,
        )
        assertEquals(listOf("Mobile no", "Date of birth"), diff.fields.map { it.label })
    }

    @Test
    fun aFieldOnOneSideOnlyIsShownWithTheOtherSideEmpty() {
        val diff = conflictDiff("""{"a":1}""", """{"a":1,"address_line":"Ward 7"}""")

        assertIs<ConflictDiff.Fields>(diff)
        assertEquals(listOf(FieldDiff("address_line", "", "Ward 7")), diff.fields)
        assertEquals("Address line", diff.fields.single().label)
    }

    @Test
    fun aPayloadThatIsNotAJsonObjectFallsBackToSummaries() {
        val diff = conflictDiff("[1,2]", """{"a":1}""")

        assertEquals(ConflictDiff.Summary("[1,2]", """{"a":1}"""), diff)
    }
}
