/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.standinginstruction.di

import kpt.feature.standinginstruction.list.StandingInstructionListViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** Registers the standing instruction list ViewModel. */
val StandingInstructionModule = module {
    viewModelOf(::StandingInstructionListViewModel)
}
