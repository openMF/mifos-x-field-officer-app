/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package cmp.navigation.splash

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Holding screen shown while `RootNavViewModel` resolves the real destination. */
@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
    Surface(
        // The holding frame before the first real screen: paint the theme's background, not a
        // literal white that flashes under a dark-mode app.
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(modifier = modifier.fillMaxSize())
    }
}
