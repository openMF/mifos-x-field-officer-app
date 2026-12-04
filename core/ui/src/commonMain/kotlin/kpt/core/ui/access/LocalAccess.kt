/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.ui.access

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import kpt.core.model.access.Access
import kpt.core.model.access.AppFeature
import kpt.core.model.access.GatedLink
import kpt.core.model.access.UserAction

/**
 * What the signed-in user may do, for composables. The app shell provides it once at the root from
 * `AccessControl.access`, so it changes with sign-in and sign-out and every reader recomposes.
 *
 * Defaults to [Access.NONE]: a composable outside the app shell (a preview, a screenshot test) is
 * treated as signed out unless it provides its own.
 */
val LocalAccess = compositionLocalOf { Access.NONE }

/** [GatedLink.open] when the user may use the link, otherwise null — so the caller hides its button. */
@Composable
@ReadOnlyComposable
fun <T> GatedLink<T>.ifAllowed(): T? = open.takeIf { LocalAccess.current.isAllowed(entry) }

/** True when the user may do [action] on [feature]. */
@Composable
@ReadOnlyComposable
fun isAllowed(feature: AppFeature, action: UserAction, asChecker: Boolean = false): Boolean =
    LocalAccess.current.isAllowed(feature, action, asChecker)
