/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import kpt.core.ui.generated.resources.Res
import kpt.core.ui.generated.resources.core_ui_powered_by
import org.jetbrains.compose.resources.stringResource

/**
 * "Powered by Mifos Initiative" — the one piece of branding a partner build cannot change (FR-BRAND-02).
 *
 * A built-in credit, never read from app-profile and never replaced by the partner's `org.name`: product branding
 * (logo, app name, organisation) is the partner's; this line is fixed. Plain body-small text in `onSurfaceVariant`,
 * centred — never a link or a logo. Used under the consent line on sign-in, and on app lock, onboarding and About.
 */
@Composable
fun PoweredByMifos(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(Res.string.core_ui_powered_by),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}
