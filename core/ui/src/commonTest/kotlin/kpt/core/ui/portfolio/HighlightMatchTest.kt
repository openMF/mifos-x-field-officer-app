/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.ui.portfolio

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HighlightMatchTest {

    @Test
    fun everyCaseInsensitiveMatchIsStyled() {
        val result = highlightMatch("Maria Elena maria", "MARIA", Color.Red)

        assertEquals("Maria Elena maria", result.text)
        assertEquals(listOf(0 to 5, 12 to 17), result.spanStyles.map { it.start to it.end })
    }

    @Test
    fun aBlankQueryLeavesTheTextUnstyled() {
        assertTrue(highlightMatch("Centro San Miguel", "  ", Color.Red).spanStyles.isEmpty())
    }

    @Test
    fun aQueryThatIsNotInTheNameStylesNothing() {
        assertTrue(highlightMatch("Grupo Esperanza", "arin", Color.Red).spanStyles.isEmpty())
    }
}
