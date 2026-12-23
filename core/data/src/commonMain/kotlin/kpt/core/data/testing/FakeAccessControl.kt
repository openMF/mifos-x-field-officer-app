/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.testing

import kotlinx.coroutines.flow.MutableStateFlow
import kpt.core.data.access.AccessControl
import kpt.core.model.access.Access

/**
 * Access control for tests: grant exactly the codes a test needs, or `ALL_FUNCTIONS`, and change
 * them mid-test to check that a screen follows sign-in and sign-out.
 */
@ExperimentalDataTestingApi
class FakeAccessControl(vararg granted: String) : AccessControl {
    override val access: MutableStateFlow<Access> = MutableStateFlow(Access(granted.toSet()))

    /** Replaces what the user may do. */
    fun grant(vararg codes: String) {
        access.value = Access(codes.toSet())
    }

    /** Constants. */
    companion object {
        /** An administrator: everything is allowed. */
        fun admin(): FakeAccessControl = FakeAccessControl("ALL_FUNCTIONS")
    }
}
