/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package cmp.navigation.registry

import kpt.core.model.access.Access
import org.junit.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The shell's Create (rail and drawer, D4) follows the user's create permissions. Device-found 2026-12-09: the
 * registry's `canCreate` called itself instead of Home's — a StackOverflowError on the first frame after sign-in.
 */
class ShellCreateTest {

    @Test
    fun createShowsForAnyCreatePermission() = assertTrue(ForkBackboneRegistry.canCreate(Access(setOf("CREATE_CLIENT"))))

    @Test
    fun createIsHiddenWithoutOne() = assertFalse(ForkBackboneRegistry.canCreate(Access(setOf("READ_CLIENT"))))
}
