/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.onboarding.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import kpt.core.designsystem.icon.AppIcons
import kpt.core.designsystem.theme.spacing
import kpt.feature.onboarding.generated.resources.Res
import kpt.feature.onboarding.generated.resources.feature_onboarding_agreement
import kpt.feature.onboarding.generated.resources.feature_onboarding_analytics_body
import kpt.feature.onboarding.generated.resources.feature_onboarding_analytics_label
import kpt.feature.onboarding.generated.resources.feature_onboarding_connect_instance
import kpt.feature.onboarding.generated.resources.feature_onboarding_crash_body
import kpt.feature.onboarding.generated.resources.feature_onboarding_crash_label
import kpt.feature.onboarding.generated.resources.feature_onboarding_no_client_data
import kpt.feature.onboarding.generated.resources.feature_onboarding_privacy_lead
import kpt.feature.onboarding.generated.resources.feature_onboarding_privacy_policy
import kpt.feature.onboarding.generated.resources.feature_onboarding_privacy_title
import kpt.feature.onboarding.generated.resources.feature_onboarding_settings_later
import kpt.feature.onboarding.generated.resources.feature_onboarding_terms
import org.jetbrains.compose.resources.stringResource

// ─────────────────────────────── privacy ───────────────────────────────

/** "Your privacy": the two consent switches (both OFF until chosen) and the agreement line. */
@Composable
internal fun ColumnScope.PrivacyPage(state: OnboardingState, callbacks: OnboardingCallbacks, expanded: Boolean) {
    Text(
        text = stringResource(Res.string.feature_onboarding_privacy_title),
        style = if (expanded) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.testTag(OnboardingTestTags.PRIVACY_TITLE).semantics { heading() },
    )
    Text(
        text = stringResource(Res.string.feature_onboarding_privacy_lead),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Column {
        OnboardingConsentRow(
            title = stringResource(Res.string.feature_onboarding_analytics_label),
            description = stringResource(Res.string.feature_onboarding_analytics_body),
            checked = state.analytics,
            enabled = !state.saving,
            onCheckedChange = { callbacks.onAction(OnboardingAction.SetAnalytics(it)) },
            modifier = Modifier.testTag(OnboardingTestTags.ANALYTICS_SWITCH),
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        OnboardingConsentRow(
            title = stringResource(Res.string.feature_onboarding_crash_label),
            description = stringResource(Res.string.feature_onboarding_crash_body),
            checked = state.crashReports,
            enabled = !state.saving,
            onCheckedChange = { callbacks.onAction(OnboardingAction.SetCrashReports(it)) },
            modifier = Modifier.testTag(OnboardingTestTags.CRASH_REPORTS_SWITCH),
        )
    }
    NoClientDataNote()
    AgreementText(onOpenPrivacyPolicy = callbacks.onOpenPrivacyPolicy, onOpenTerms = callbacks.onOpenTerms)
    Text(
        text = stringResource(Res.string.feature_onboarding_settings_later),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    TextButton(
        onClick = callbacks.onOpenServerConfig,
        enabled = !state.saving,
        modifier = Modifier.testTag(OnboardingTestTags.CONNECT_INSTANCE),
    ) {
        Text(stringResource(Res.string.feature_onboarding_connect_instance))
    }
}

/**
 * One consent: label and what it sends, with a switch. The whole row toggles with the switch role, so it is one
 * large touch target and reads as one control to a screen reader (FEATURE_LAYER "Settings sub-surface shape").
 */
@Composable
internal fun OnboardingConsentRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val sp = MaterialTheme.spacing
    Row(
        modifier = modifier
            .fillMaxWidth()
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = sp.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sp.md),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(sp.xs)) {
            // Explicit colours: there is no Surface behind this row, so the inherited content colour would be
            // wrong in dark theme.
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // onCheckedChange = null: the row owns the toggle, so the switch never double-fires.
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

/** "Nothing about your clients, loans or savings is ever sent." */
@Composable
internal fun NoClientDataNote(modifier: Modifier = Modifier) {
    val sp = MaterialTheme.spacing
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(sp.lg),
            horizontalArrangement = Arrangement.spacedBy(sp.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = AppIcons.ShielOutlined,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
                text = stringResource(Res.string.feature_onboarding_no_client_data),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

/** "By using our service you accept our Terms & Conditions and Privacy Policy." — both as in-app links. */
@Composable
internal fun AgreementText(onOpenPrivacyPolicy: () -> Unit, onOpenTerms: () -> Unit, modifier: Modifier = Modifier) {
    val policy = stringResource(Res.string.feature_onboarding_privacy_policy)
    val terms = stringResource(Res.string.feature_onboarding_terms)
    val sentence = stringResource(Res.string.feature_onboarding_agreement, terms, policy)
    val linkStyle = TextLinkStyles(
        style = SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline),
    )
    val text = buildAnnotatedString {
        // Locate each link inside the LOCALIZED sentence, so a locale that orders them differently still links
        // the right words.
        var cursor = 0
        listOf(policy to onOpenPrivacyPolicy, terms to onOpenTerms)
            .map { (label, open) -> Triple(sentence.indexOf(label), label, open) }
            .filter { it.first >= 0 }
            .sortedBy { it.first }
            .forEach { (start, label, open) ->
                append(sentence.substring(cursor, start))
                withLink(LinkAnnotation.Clickable(tag = label, styles = linkStyle) { open() }) { append(label) }
                cursor = start + label.length
            }
        append(sentence.substring(cursor))
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.testTag(OnboardingTestTags.AGREEMENT),
    )
}
