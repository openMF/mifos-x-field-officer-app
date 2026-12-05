/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.designsystem

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import kotlinx.coroutines.runBlocking
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * coil is built against an older Skiko than the Compose Multiplatform release the template ships, so
 * the root build excludes coil from Compose's dependency-compatibility check. This is the evidence the
 * exclusion rests on: coil's Skia decoder still decodes a real image on the Skiko actually resolved.
 * If a Compose upgrade breaks coil on desktop, this fails instead of an image silently not loading.
 */
class CoilSkikoDecodeTest {

    @Test
    fun coilDecodesAnImageOnTheResolvedSkiko() = runBlocking {
        val context = PlatformContext.INSTANCE
        val png = Base64.getDecoder().decode(ONE_BY_ONE_PNG)

        val result = ImageLoader(context).execute(ImageRequest.Builder(context).data(png).build())

        assertTrue(result is SuccessResult, "coil failed to decode on this Skiko: $result")
        assertEquals(1, result.image.width)
        assertEquals(1, result.image.height)
    }

    private companion object {
        // A 1x1 RGBA PNG.
        const val ONE_BY_ONE_PNG =
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg=="
    }
}
