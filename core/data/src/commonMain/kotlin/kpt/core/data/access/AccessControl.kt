/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.access

import kotlinx.coroutines.flow.StateFlow
import kpt.core.model.access.Access
import kpt.core.model.access.AppFeature
import kpt.core.model.access.FlowEntry
import kpt.core.model.access.UserAction

/**
 * The one place that decides what the signed-in user may see and do.
 *
 * It reads the permissions stored (encrypted) with the session at sign-in and answers yes/no per
 * feature and action; nothing else in the app reads the permission list. [access] is live: it
 * changes on sign-in and sign-out, so a screen that collects it hides and shows in step.
 */
interface AccessControl {
    /** What the current user may do. [Access.NONE] when nobody is signed in. */
    val access: StateFlow<Access>
}

/** True when the current user may do [action] on [feature]. */
fun AccessControl.isAllowed(feature: AppFeature, action: UserAction, asChecker: Boolean = false): Boolean =
    access.value.isAllowed(feature, action, asChecker)

/** True when the current user may use [entry]. */
fun AccessControl.isAllowed(entry: FlowEntry): Boolean = access.value.isAllowed(entry)

/** True when the current user may see [feature]. */
fun AccessControl.canView(feature: AppFeature): Boolean = access.value.canView(feature)
