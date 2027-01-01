/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.config

import kpt.core.base.ui.screen.DefaultLottieAnimations
import kpt.core.base.ui.screen.ScreenStateDefaults
import kpt.core.base.ui.screen.ScreenStateEmpty
import kpt.core.base.ui.screen.ScreenStateError
import kpt.core.base.ui.screen.ScreenStateLoading
import kpt.core.base.ui.screen.ScreenStateNoNetwork
import kpt.core.base.ui.screen.ScreenStateVisual
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

/**
 * The two fork seams are NEUTRAL on the template.
 *
 * Both exist so a fork customizes without editing a template-owned file, which only works if the
 * un-customized template inherits the framework behaviour untouched. `ForkErrorMapper.message`
 * returning anything but null would shadow all nine categorised error messages;
 * `ForkScreenStateDefaults.customize` returning anything but its argument would silently replace
 * the framework's visuals for every fork that never asked for it.
 *
 * The neutral behaviour comes from the DEFAULT bodies on the template-owned
 * [ErrorMessageOverrides] / [ScreenStateOverrides] interfaces, which the fork-owned objects
 * inherit by declaring no override. That is what lets the template add a hook later without
 * breaking a fork on the sync that delivers it.
 *
 * NOTE what this does NOT cover: that `config/KptErrorMapper` and `config/KptScreenStateDefaults`
 * actually CALL these. Both call sites sit inside `@Composable` functions, and `core/store` does not
 * carry the Compose ui-test dependency (it comes from CMPFeatureConventionPlugin, which only the
 * feature modules apply). Deleting either call would leave every test here green, so the wiring is
 * guarded by `store-fork-seam-wiring.sh` (FS-1/FS-2) instead.
 */
class KptSeamContractTest {

    @Test
    fun project_error_message_declines_by_default() {
        // Declining is what lets the framework's categorised copy through.
        assertNull(ForkErrorMapper.message(RuntimeException("boom")))
        assertNull(ForkErrorMapper.message(IllegalStateException()))
        // Same for the headline: declining keeps the framework's per-category title.
        assertNull(ForkErrorMapper.title(RuntimeException("HTTP 404")))
    }

    @Test
    fun project_screen_state_overrides_are_identity_by_default() {
        val defaults = ScreenStateDefaults(
            loading = ScreenStateLoading.Skeleton(rowCount = 5),
            empty = ScreenStateEmpty(title = "t", message = "m"),
            error = ScreenStateError(title = "e", retryText = "r"),
            noNetwork = ScreenStateNoNetwork(message = "n", retryText = "r"),
        )
        // Same instance, not merely an equal copy: the template must not rebuild what it was handed.
        assertSame(defaults, ForkScreenStateDefaults.customize(defaults))
    }

    @Test
    fun a_fork_implementation_overrides_the_default() {
        // The extension contract itself: implement the template-owned interface, override one member,
        // inherit the other defaults. This is what a fork writes in its own copy of the seam files.
        val forkMapper = object : ErrorMessageOverrides {
            override fun message(error: Throwable): String? =
                if (error is IllegalArgumentException) "fork copy" else null
        }
        assertEquals("fork copy", forkMapper.message(IllegalArgumentException()))
        assertNull(forkMapper.message(RuntimeException()), "unhandled errors still fall through")

        val forkVisuals = object : ScreenStateOverrides {}
        val defaults = ScreenStateDefaults(
            loading = ScreenStateLoading.Skeleton(rowCount = 5),
            empty = ScreenStateEmpty(title = "t", message = "m"),
            error = ScreenStateError(title = "e", retryText = "r"),
            noNetwork = ScreenStateNoNetwork(message = "n", retryText = "r"),
        )
        // Declaring NO override inherits the identity default — the compile-compatibility guarantee.
        assertSame(defaults, forkVisuals.customize(defaults))
    }

    @Test
    fun overriding_one_field_inherits_the_rest() {
        // The inheritance contract a fork relies on — `copy` one thing, keep everything else.
        val defaults = ScreenStateDefaults(
            loading = ScreenStateLoading.Skeleton(rowCount = 5),
            empty = ScreenStateEmpty(title = "framework-empty", message = "m"),
            error = ScreenStateError(title = "framework-error", retryText = "r"),
            noNetwork = ScreenStateNoNetwork(message = "n", retryText = "r"),
        )
        val branded = defaults.copy(empty = defaults.empty.copy(title = "fork-empty"))

        assertEquals("fork-empty", branded.empty.title, "the fork's override must win")
        assertEquals("framework-error", branded.error.title, "everything else must be inherited")
        assertEquals("m", branded.empty.message, "untouched fields of an overridden block survive")
    }

    @Test
    fun a_fork_visual_or_title_wins_over_the_category_defaults() {
        val template = ScreenStateError(
            title = "framework-error",
            visualFor = { DefaultLottieAnimations.errorVisual },
            titleFor = { "Session expired" },
        )
        val defaults = ScreenStateDefaults(error = template)
        val forkVisual = ScreenStateVisual.Lottie(spec = DefaultLottieAnimations.empty)
        val err = RuntimeException("HTTP 401")

        assertSame(defaults, defaults.keepForkErrorOverrides(template), "no fork change keeps the category defaults")

        val visualOnly = defaults.copy(error = template.copy(visual = forkVisual)).keepForkErrorOverrides(template)
        assertNull(visualOnly.error.visualFor, "the fork visual must show")
        assertEquals("Session expired", visualOnly.error.titleFor?.invoke(err), "the title resolver stays")

        val titleOnly = defaults.copy(error = template.copy(title = "fork-error")).keepForkErrorOverrides(template)
        assertNull(titleOnly.error.titleFor, "the fork title must show")
        assertEquals(template.visualFor, titleOnly.error.visualFor, "the visual resolver stays")
    }

    @Test
    fun a_fork_that_builds_a_fresh_error_config_keeps_its_visual() {
        // Rebuilding instead of copy() drops the template's resolvers; both are off by default in
        // core-base, so the fork's visual and title show on every error rather than a library icon.
        val template = ScreenStateError(
            title = "framework-error",
            visualFor = { DefaultLottieAnimations.errorVisual },
            titleFor = { "Session expired" },
        )
        val forkVisual = ScreenStateVisual.Lottie(spec = DefaultLottieAnimations.empty)
        val fresh = ScreenStateDefaults(error = ScreenStateError(visual = forkVisual, title = "fork-error"))
            .keepForkErrorOverrides(template)

        assertNull(fresh.error.visualFor)
        assertNull(fresh.error.titleFor)
    }

    @Test
    fun each_known_category_gets_its_own_headline() {
        assertEquals(ErrorHeadline.Auth, errorHeadline(RuntimeException("HTTP 401")))
        assertEquals(ErrorHeadline.Forbidden, errorHeadline(RuntimeException("HTTP 403")))
        assertEquals(ErrorHeadline.NotFound, errorHeadline(RuntimeException("HTTP 404")))
        assertEquals(ErrorHeadline.Server, errorHeadline(RuntimeException("HTTP 502")))
        // A 408 means the server answered, and a 504 is slow rather than broken: neither is "No connection"
        // or "Server error".
        assertEquals(ErrorHeadline.Timeout, errorHeadline(RuntimeException("HTTP 408")))
        assertEquals(ErrorHeadline.Timeout, errorHeadline(RuntimeException("HTTP 504")))
    }

    @Test
    fun categories_without_a_headline_keep_the_configured_title() {
        assertNull(errorHeadline(RuntimeException("HTTP 422")))
        assertNull(errorHeadline(RuntimeException("HTTP 429")))
        assertNull(errorHeadline(IllegalStateException("boom")))
    }
}
