/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.offlinesync.firstrun

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kpt.core.base.designsystem.layout.AdaptivePreview
import kpt.core.designsystem.theme.KptTheme

/* @Preview siblings of the D2 first-run Stitch frames 07–09 (mockups/offlineSync/stitch), each at its frame's size. */

private val offer = FirstRunState(office = "CENTRAL", clientCount = 312)
private val downloading = offer.copy(step = FirstRunStep.Downloading, done = 131, total = 312)

@Composable
private fun Frame(state: FirstRunState, width: Dp = 412.dp, height: Dp = 884.dp) {
    AdaptivePreview(width = width, height = height) {
        KptTheme(darkTheme = false) { FirstRunContent(state = state, onAction = {}) }
    }
}

@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun FirstRunOfferPreview() = Frame(offer)

@Preview(widthDp = 1280, heightDp = 1024)
@Composable
internal fun FirstRunOfferExpandedPreview() = Frame(offer, 1280.dp, 1024.dp)

@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun FirstRunDownloadingPreview() = Frame(downloading)

@Preview(widthDp = 1280, heightDp = 1024)
@Composable
internal fun FirstRunDownloadingExpandedPreview() = Frame(downloading, 1280.dp, 1024.dp)

@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun FirstRunPausedPreview() = Frame(downloading.copy(online = false))
