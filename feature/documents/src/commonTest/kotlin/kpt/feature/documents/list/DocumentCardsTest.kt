/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.documents.list

import kotlin.test.Test
import kotlin.test.assertEquals

class DocumentCardsTest {

    @Test
    fun longestFittingSuffixFindsTheBoundary() {
        assertEquals(12, longestFittingSuffix(40) { it <= 12 })
        assertEquals(40, longestFittingSuffix(40) { true })
        assertEquals(0, longestFittingSuffix(40) { it == 0 })
    }

    @Test
    fun sizesAreHumanReadable() {
        assertEquals("", formatSize(0))
        assertEquals("900 B", formatSize(900))
        assertEquals("470 KB", formatSize(482_133))
        assertEquals("1.2 MB", formatSize(1_302_551))
    }
}
