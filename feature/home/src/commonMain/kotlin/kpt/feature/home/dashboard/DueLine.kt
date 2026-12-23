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
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle

internal fun buildDueLine(
    dueText: String,
    due: String,
    separator: String,
    amountStyle: SpanStyle,
): AnnotatedString {
    if (dueText.isEmpty()) return AnnotatedString("")

    return buildAnnotatedString {
        append(separator)
        val amountStart = dueText.indexOf(due)
        if (amountStart >= 0) {
            append(dueText.take(amountStart))
            withStyle(amountStyle) {
                append(due)
            }
            append(dueText.drop(amountStart + due.length))
        } else {
            append(dueText)
        }
    }
}
