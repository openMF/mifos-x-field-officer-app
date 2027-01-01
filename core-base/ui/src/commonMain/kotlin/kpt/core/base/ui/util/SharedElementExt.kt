/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
@file:OptIn(ExperimentalSharedTransitionApi::class)

package kpt.core.base.ui.util

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier

/**
 * CompositionLocal that provides access to an [AnimatedVisibilityScope] within the composition.
 * Default value is null, requiring an explicit provider upstream in the composition. The
 * `composableWith*Transitions` nav helpers provide it for every destination they register.
 */
val LocalAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * CompositionLocal that provides access to a [SharedTransitionScope] within the composition.
 * Used for creating shared element transitions between composables.
 * Default value is null, requiring an explicit provider upstream in the composition —
 * [KptSharedTransitionLayout] around a `NavHost` is that provider.
 *
 * Note: Uses experimental API [ExperimentalSharedTransitionApi].
 */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

/**
 * A [SharedTransitionLayout] that publishes its scope as [LocalSharedTransitionScope], so any
 * screen inside the `NavHost` it wraps can share an element with another screen through
 * [sharedElementModifier] alone — no scope plumbing through screen signatures.
 *
 * ```kotlin
 * KptSharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
 *     NavHost(navController, startDestination = …) { … }
 * }
 * ```
 */
@Composable
fun KptSharedTransitionLayout(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    SharedTransitionLayout(modifier = modifier) {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
            content()
        }
    }
}

/**
 * The modifier that marks a composable as the shared element [key] — the same key on a list
 * row's title and on the detail screen's title makes the title travel between the two during the
 * navigation transition. Chain it with `then`:
 *
 * ```kotlin
 * Text(loan.name, modifier = Modifier.weight(1f).then(sharedElementModifier("loan-name-${loan.id}")))
 * ```
 *
 * Reads both scopes from the composition locals. When either is absent (a `@Preview`, a UI test,
 * a screen hosted outside [KptSharedTransitionLayout]) it returns the empty [Modifier], so a
 * screen pair can adopt it without conditionals and renders unchanged wherever shared transitions
 * are not set up.
 */
@Composable
fun sharedElementModifier(key: String): Modifier {
    val shared = LocalSharedTransitionScope.current
    val visibility = LocalAnimatedVisibilityScope.current
    if (shared == null || visibility == null) return Modifier
    return with(shared) {
        Modifier.sharedElement(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = visibility,
        )
    }
}
