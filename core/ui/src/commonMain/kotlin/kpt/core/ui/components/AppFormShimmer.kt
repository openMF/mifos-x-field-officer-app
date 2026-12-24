/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kpt.core.base.designsystem.component.KptShimmerLoadingBox
import kpt.core.designsystem.theme.DesignToken

/**
 * A form-shaped shimmer placeholder: a column of field skeletons (a short label bar above a full-width
 * input box). Shown in place of a wizard form page while its data is still being fetched, so the page
 * shows its own shape rather than a bare spinner.
 */
@Composable
fun AppFormShimmer(
    modifier: Modifier = Modifier,
    fieldCount: Int = 5,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DesignToken.padding.large),
    ) {
        repeat(fieldCount) { index ->
            FieldShimmer(wide = index % 3 != 2)
        }
    }
}

@Composable
private fun FieldShimmer(wide: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(DesignToken.padding.small)) {
        KptShimmerLoadingBox(
            modifier = Modifier.fillMaxWidth(0.4f).height(12.dp),
            shape = RoundedCornerShape(4.dp),
        )
        KptShimmerLoadingBox(
            modifier = Modifier.fillMaxWidth(if (wide) 1f else 0.5f).height(56.dp),
            shape = RoundedCornerShape(8.dp),
        )
    }
}

/**
 * A table-shaped shimmer placeholder: a header bar above several evenly spaced rows. Shown while a
 * server-calculated table (such as a repayment schedule) is being fetched.
 */
@Composable
fun AppTableShimmer(
    modifier: Modifier = Modifier,
    rowCount: Int = 8,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DesignToken.padding.medium),
    ) {
        KptShimmerLoadingBox(
            modifier = Modifier.fillMaxWidth().height(40.dp),
            shape = RoundedCornerShape(8.dp),
        )
        repeat(rowCount) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DesignToken.padding.medium),
            ) {
                KptShimmerLoadingBox(
                    modifier = Modifier.weight(1f).height(20.dp),
                    shape = RoundedCornerShape(4.dp),
                )
                KptShimmerLoadingBox(
                    modifier = Modifier.weight(2f).height(20.dp),
                    shape = RoundedCornerShape(4.dp),
                )
                KptShimmerLoadingBox(
                    modifier = Modifier.weight(1f).height(20.dp),
                    shape = RoundedCornerShape(4.dp),
                )
            }
        }
    }
}
