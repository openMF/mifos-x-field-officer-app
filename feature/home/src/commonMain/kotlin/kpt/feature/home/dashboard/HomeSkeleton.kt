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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kpt.core.base.designsystem.component.KptShimmerLoadingBox
import kpt.feature.home.generated.resources.Res
import kpt.feature.home.generated.resources.feature_home_d4_loading_cd
import org.jetbrains.compose.resources.stringResource

/*
 * The first-open shimmer (ui.yaml#loading_skeleton, "Home — Loading", NFR-PROG-02): shaped like Home — two greeting
 * bars, the Next stop card, a section label, 8 action circles with label bars, then 3 list rows. Never a spinner and
 * never the Mifos Lottie (that is the submit overlay only). Two columns from 600dp, exactly like content.
 */

private const val SKELETON_ACTIONS = 8
private const val SKELETON_ROWS = 3
private const val COLUMNS = 4

@Composable
private fun Bar(width: Float, height: Dp, modifier: Modifier = Modifier, shape: Shape = RoundedMd) {
    KptShimmerLoadingBox(
        modifier = modifier.fillMaxWidth(width).height(height),
        shape = shape,
        shimmerColor = MaterialTheme.colorScheme.surfaceContainer,
        highlightColor = MaterialTheme.colorScheme.surfaceContainerLow,
    )
}

@Composable
private fun Circle(size: Dp) {
    KptShimmerLoadingBox(
        modifier = Modifier.size(size),
        shape = CircleShape,
        shimmerColor = MaterialTheme.colorScheme.surfaceContainer,
        highlightColor = MaterialTheme.colorScheme.surfaceContainerLow,
    )
}

/** The start column's shimmer: greeting, Next stop, Your actions. */
@Composable
internal fun ColumnScope.SkeletonStart() {
    val description = stringResource(Res.string.feature_home_d4_loading_cd)
    Column(
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = description }.testTag(HomeTags.LOADING),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Bar(width = 0.55f, height = 32.dp)
            Bar(width = 0.7f, height = 20.dp)
        }
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedLg)
                .background(MaterialTheme.colorScheme.surfaceContainerLow).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Bar(width = 0.4f, height = 12.dp)
                    Bar(width = 0.7f, height = 20.dp)
                }
                KptShimmerLoadingBox(Modifier.size(64.dp), shape = RoundedMd)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Bar(width = 1f, height = 48.dp, modifier = Modifier.weight(2f), shape = CircleShape)
                Bar(width = 1f, height = 48.dp, modifier = Modifier.weight(1f), shape = CircleShape)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Bar(width = 0.3f, height = 16.dp, modifier = Modifier.padding(horizontal = 4.dp))
            repeat(SKELETON_ACTIONS / COLUMNS) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(COLUMNS) {
                        Column(
                            Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Circle(52.dp)
                            Bar(width = 0.6f, height = 10.dp)
                        }
                    }
                }
            }
        }
    }
}

/** The end column's shimmer (below the start on phones): three list rows. */
@Composable
internal fun ColumnScope.SkeletonEnd() {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Bar(width = 0.35f, height = 16.dp, modifier = Modifier.padding(horizontal = 4.dp))
        repeat(SKELETON_ROWS) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Circle(40.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Bar(width = 0.7f, height = 16.dp)
                    Bar(width = 0.45f, height = 12.dp)
                }
            }
        }
    }
}
