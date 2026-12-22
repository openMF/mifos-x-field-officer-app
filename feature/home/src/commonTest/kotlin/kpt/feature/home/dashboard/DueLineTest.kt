/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.home.dashboard

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import kotlin.test.Test
import kotlin.test.assertEquals

class DueLineTest {
    private val amount = "MX\$4,480"
    private val separator = " · "
    private val amountStyle = SpanStyle(fontWeight = FontWeight.Bold)

    @Test
    fun stylesOnlyTheAmountAtItsOffset() {
        val prefix = "Total\u00A0"
        val dueText = "$prefix$amount\u00A0due"

        val dueLine = buildDueLine(dueText, amount, separator, amountStyle)

        assertEquals(separator + dueText, dueLine.text)
        val amountStart = separator.length + prefix.length
        val expectedSpan = AnnotatedString.Range(
            amountStyle,
            amountStart,
            amountStart + amount.length,
        )
        assertEquals(listOf(expectedSpan), dueLine.spanStyles)
    }

    @Test
    fun showsLabelWithoutTheAmountAsPlainText() {
        val dueText = "Amount\u00A0due"

        val dueLine = buildDueLine(dueText, amount, separator, amountStyle)

        assertEquals(AnnotatedString(separator + dueText), dueLine)
    }

    @Test
    fun omitsTheSeparatorWhenTheLabelIsEmpty() {
        val dueLine = buildDueLine("", amount, separator, amountStyle)

        assertEquals(AnnotatedString(""), dueLine)
    }
}
