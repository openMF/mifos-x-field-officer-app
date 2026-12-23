/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */

// settings.local.gradle.kts — the FORK-OWNED module-include seam (white-label, B1/T11).
//
// `settings.gradle.kts` (template-owned, synced) applies this file via `apply(from = ...)` if it exists,
// so a fork adds/removes its own Gradle module includes HERE without editing the template settings file —
// a template sync full-copies `settings.gradle.kts` while these includes survive. This is the
// settings-graph twin of `feature-deps.gradle.kts` (the dependency seam) and the `cmp.navigation.registry`
// runtime seams.
//
// The template ships its backbone + demo module includes in `settings.gradle.kts` itself; this file is the
// empty fork extension point (the customizer `--clean` leaves it empty). `include(...)` is valid here
// because an applied settings script runs in the same `Settings` scope.
//
// Example — add a consumer feature module:
//     include(":feature:my-feature")

// Fork module includes go below this line.

include(":feature:signin")
include(":feature:client")
include(":feature:activate")
include(":feature:center")
include(":feature:datatable")
include(":feature:documents")
include(":feature:groups")
include(":feature:loan")
include(":feature:savings")
include(":feature:note")
include(":feature:charge")
include(":feature:standinginstruction")
include(":feature:searchrecord")
include(":feature:about")
include(":feature:collectionsheet")
include(":feature:report")
include(":feature:checkerinbox")
include(":feature:notification")
include(":feature:appflow")
include(":feature:pathtracking")
include(":feature:offlinesync")
// feature/onboarding is template-owned now: settings.gradle.kts includes it (the module itself stays fork-owned).
// D3 app lock (MIFOSAC-859): set passcode, unlock, Settings › Security.
include(":feature:applock")
