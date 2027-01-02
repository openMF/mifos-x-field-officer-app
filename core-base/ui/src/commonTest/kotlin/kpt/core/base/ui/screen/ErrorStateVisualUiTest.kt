/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.ui.screen

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlin.test.Test
import kotlin.test.assertFalse

/**
 * Locks how the error state picks and draws its visual and headline.
 *
 * With [ScreenStateError.visualFor] the visual can change between two errors while the same
 * [DefaultErrorContent] stays composed — every `ScreenState.Error` shares one `AnimatedContent`
 * slot — so the Lottie composition has to follow the spec. And [ScreenStateVisual.Lottie.fallback]
 * is for a file that FAILED to load; drawn while a healthy one loads, it would flash before every
 * animation.
 */
@OptIn(ExperimentalTestApi::class)
class ErrorStateVisualUiTest {

    @Test
    fun aNewLottieSpecIsLoaded_whenTheVisualChangesInPlace() = runComposeUiTest {
        val secondLoaded = CompletableDeferred<Unit>()
        val first = ScreenStateVisual.Lottie(spec = { awaitCancellation() })
        val second = ScreenStateVisual.Lottie(
            spec = {
                secondLoaded.complete(Unit)
                awaitCancellation()
            },
        )
        var visual: ScreenStateVisual by mutableStateOf(first)
        setContent { ScreenStateVisualRenderer(visual) }
        waitForIdle()

        visual = second

        waitUntil(timeoutMillis = 5_000) { secondLoaded.isCompleted }
    }

    @Test
    fun theFallbackIsDrawn_whenTheAnimationFailsToLoad() = runComposeUiTest {
        setContent {
            ScreenStateVisualRenderer(
                ScreenStateVisual.Lottie(spec = { error("broken file") }, fallback = Icons.Default.Error),
                modifier = Modifier.size(48.dp).testTag(VISUAL),
            )
        }
        waitUntil(timeoutMillis = 5_000) { hasInk() }
    }

    @Test
    fun theFallbackIsNotDrawn_whileTheAnimationIsStillLoading() = runComposeUiTest {
        setContent {
            ScreenStateVisualRenderer(
                ScreenStateVisual.Lottie(spec = { awaitCancellation() }, fallback = Icons.Default.Error),
                modifier = Modifier.size(48.dp).testTag(VISUAL),
            )
        }
        waitForIdle()
        assertFalse(hasInk(), "a loading animation must not flash the fallback icon")
    }

    @Test
    fun theCategoryHeadlineReplacesTheConfiguredTitle() = runComposeUiTest {
        setContent {
            DefaultErrorContent(
                error = RuntimeException("HTTP 404"),
                onRetry = {},
                config = ScreenStateError(
                    title = "Something went wrong",
                    titleFor = { if (it.message == "HTTP 404") "Not found" else null },
                ),
            )
        }
        onNodeWithText("Not found").assertExists()
        onNodeWithText("Something went wrong").assertDoesNotExist()
    }

    @Test
    fun aScreensOwnTitle_beatsTheAppCategoryTitle_throughWithScreenStateDefaults() = runComposeUiTest {
        val app = categorizedApp
        setContent {
            CompositionLocalProvider(LocalScreenStateDefaults provides app) {
                WithScreenStateDefaults(app.copy(error = app.error.copy(title = "Account unavailable"))) {
                    DefaultErrorContent(error = RuntimeException("HTTP 401"), onRetry = {})
                }
            }
        }
        onNodeWithText("Account unavailable").assertExists()
        onNodeWithText("Session expired").assertDoesNotExist()
    }

    @Test
    fun anExplicitConfigTitle_beatsTheAppCategoryTitle() = runComposeUiTest {
        val app = categorizedApp
        setContent {
            CompositionLocalProvider(LocalScreenStateDefaults provides app) {
                DefaultErrorContent(
                    error = RuntimeException("HTTP 401"),
                    onRetry = {},
                    config = app.error.copy(title = "Account unavailable"),
                )
            }
        }
        onNodeWithText("Account unavailable").assertExists()
        onNodeWithText("Session expired").assertDoesNotExist()
    }

    @Test
    fun theAppDefaultsAlone_stillShowTheCategoryTitle() = runComposeUiTest {
        val app = categorizedApp
        setContent {
            CompositionLocalProvider(LocalScreenStateDefaults provides app) {
                DefaultErrorContent(error = RuntimeException("HTTP 401"), onRetry = {})
            }
        }
        onNodeWithText("Session expired").assertExists()
    }

    /** App defaults whose error state has a per-category title, as `appScreenStateDefaults()` sets up. */
    private val categorizedApp = ScreenStateDefaults(
        error = ScreenStateError(title = "Something went wrong", titleFor = { "Session expired" }),
    )

    /** True once the tagged visual has drawn at least one non-transparent pixel. */
    private fun androidx.compose.ui.test.ComposeUiTest.hasInk(): Boolean {
        val pixels = onNodeWithTag(VISUAL).captureToImage().toPixelMap()
        for (x in 0 until pixels.width) {
            for (y in 0 until pixels.height) {
                if (pixels[x, y].alpha > 0f) return true
            }
        }
        return false
    }

    private companion object {
        const val VISUAL = "error-visual"
    }
}
