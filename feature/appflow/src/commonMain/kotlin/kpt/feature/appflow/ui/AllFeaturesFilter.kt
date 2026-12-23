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

import kpt.feature.appflow.VisibleFeature
import kpt.feature.appflow.generated.resources.Res
import kpt.feature.appflow.generated.resources.feature_appflow_available
import kpt.feature.appflow.generated.resources.feature_appflow_coming_soon
import kpt.feature.appflow.generated.resources.feature_appflow_filter_all
import kpt.feature.appflow.generated.resources.feature_appflow_filter_web_app
import org.jetbrains.compose.resources.StringResource

/** Which of the user's permissions the list shows. */
internal enum class AllFeaturesFilter(val label: StringResource) {
    ALL(Res.string.feature_appflow_filter_all),
    AVAILABLE(Res.string.feature_appflow_available),
    COMING_SOON(Res.string.feature_appflow_coming_soon),
    WEB_APP(Res.string.feature_appflow_filter_web_app),
    ;

    /** [feature] narrowed to this filter, or null when nothing of it is left. */
    fun apply(feature: VisibleFeature): VisibleFeature? = when (this) {
        ALL -> feature
        AVAILABLE -> feature.copy(comingSoon = emptyList(), webApp = emptyList())
        COMING_SOON -> feature.copy(available = emptyList(), webApp = emptyList())
        WEB_APP -> feature.copy(available = emptyList(), comingSoon = emptyList())
    }.takeIf { it.available.isNotEmpty() || it.comingSoon.isNotEmpty() || it.webApp.isNotEmpty() }
}
