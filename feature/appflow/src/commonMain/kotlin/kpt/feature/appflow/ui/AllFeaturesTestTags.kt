/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.appflow.ui

import kpt.core.model.access.AppFeature

/** Test tags of the All features screen. */
internal object AllFeaturesTestTags {
    const val SCREEN: String = "appflow:screen"
    const val EMPTY: String = "appflow:empty"
    const val SUMMARY: String = "appflow:summary"
    const val LIST: String = "appflow:list"

    fun feature(feature: AppFeature): String = "appflow:feature:${feature.name}"

    fun available(feature: AppFeature): String = "appflow:available:${feature.name}"

    fun comingSoon(feature: AppFeature): String = "appflow:coming-soon:${feature.name}"

    fun webApp(feature: AppFeature): String = "appflow:web-app:${feature.name}"

    fun actions(feature: AppFeature): String = "appflow:actions:${feature.name}"

    fun filter(filter: AllFeaturesFilter): String = "appflow:filter:${filter.name}"

    fun open(feature: AppFeature): String = "appflow:open:${feature.name}"
}
