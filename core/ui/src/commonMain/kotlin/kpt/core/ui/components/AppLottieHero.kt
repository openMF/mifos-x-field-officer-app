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

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.alexzhirkevich.compottie.Compottie
import io.github.alexzhirkevich.compottie.LottieCompositionSpec
import io.github.alexzhirkevich.compottie.rememberLottieComposition
import io.github.alexzhirkevich.compottie.rememberLottiePainter

/**
 * An illustration with a calm Lottie overlay: the still [keyframe] is always drawn, and the [overlay] animation
 * (Compottie) plays on top of it, looping, while the app is in the foreground.
 *
 * The overlay is authored on the key frame's own canvas (same width and height), so drawing both with the same
 * [contentScale] and [alignment] keeps every moving accent on its spot in the art, whatever the crop.
 *
 * The key frame is what shows while the overlay loads, if it fails to parse, and always when [animate] is false —
 * pass the platform's reduce-motion setting there. It is never an empty box.
 *
 * ```
 * AppLottieHero(
 *     keyframe = painterResource(Res.drawable.onboarding_offline_hero),
 *     overlay = { LottieCompositionSpec.JsonString(Res.readBytes("files/onboarding/offline.json").decodeToString()) },
 *     animate = !reduceMotion,
 *     alignment = Alignment.BottomCenter,
 * )
 * ```
 *
 * @param keyframe the still illustration — the first frame of the motion and its reduce-motion fallback
 * @param overlay loads the transparent overlay composition, or null for a still-only illustration
 * @param modifier sizes the hero; the art fills it
 * @param animate false shows the key frame alone (reduce motion, previews, tests)
 * @param contentScale how both layers fit the hero — Crop for full-bleed heroes
 * @param alignment which part of the art stays in view when cropped
 * @param contentDescription null for decorative art (the default — the page text carries the meaning)
 */
@Composable
fun AppLottieHero(
    keyframe: Painter,
    overlay: (suspend () -> LottieCompositionSpec)?,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.Center,
    contentDescription: String? = null,
) {
    Box(modifier = modifier) {
        Image(
            painter = keyframe,
            contentDescription = contentDescription,
            contentScale = contentScale,
            alignment = alignment,
            modifier = Modifier.matchParentSize(),
        )
        if (animate && overlay != null) {
            val lifecycle = LocalLifecycleOwner.current.lifecycle
            val lifecycleState by lifecycle.currentStateFlow.collectAsState()
            val composition by rememberLottieComposition { overlay() }
            val painter = rememberLottiePainter(
                composition = composition,
                iterations = Compottie.IterateForever,
                // Pauses in the background and resumes where it left off.
                isPlaying = lifecycleState.isAtLeast(Lifecycle.State.RESUMED),
            )
            Image(
                painter = painter,
                contentDescription = null,
                contentScale = contentScale,
                alignment = alignment,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
