/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.ui.util

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertSame

/**
 * Locks [sharedElementModifier]'s two contracts: outside a shared-transition host it is the empty
 * modifier (so previews and tests render the screen unchanged), and inside [KptSharedTransitionLayout]
 * with a visibility scope it attaches the shared element and the composable still renders.
 */
@OptIn(ExperimentalTestApi::class)
class SharedElementExtUiTest {

    @Test
    fun withoutScopesItIsTheEmptyModifierAndRenders() = runComposeUiTest {
        var produced: Modifier? = null
        setContent {
            val m = sharedElementModifier("k")
            produced = m
            Text("Loan", modifier = Modifier.testTag(TAG).then(m))
        }
        onNodeWithTag(TAG).assertIsDisplayed()
        assertSame(Modifier, produced)
    }

    @Test
    fun insideTheHostItAttachesAndRenders() = runComposeUiTest {
        var produced: Modifier? = null
        setContent {
            KptSharedTransitionLayout {
                AnimatedVisibility(visible = true) {
                    CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                        val m = sharedElementModifier("k")
                        produced = m
                        Text("Loan", modifier = Modifier.testTag(TAG).then(m))
                    }
                }
            }
        }
        onNodeWithTag(TAG).assertIsDisplayed()
        check(produced !== Modifier) { "inside the host the shared-element modifier must be attached" }
    }

    private companion object {
        const val TAG = "shared"
    }
}
