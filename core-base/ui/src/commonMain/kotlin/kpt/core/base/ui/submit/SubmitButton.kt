/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.ui.submit

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kpt.core.base.designsystem.component.KptButton
import kpt.core.base.store.submit.SubmitState

/**
 * The one submit button: its enabled flag and its in-flight progress are driven by [SubmitState],
 * so a form never hand-wires `enabled = !submitState.isSubmitting` or drops a spinner into a
 * `Button` content lambda.
 *
 * Wraps [KptButton]. While the state is [SubmitState.Submitting] the button is disabled and a
 * compact progress indicator (tagged [SubmitButtonTestTags.PROGRESS]) leads the content; the
 * optional [enabled] flag carries the form's own validity gate (`form.isValid`) and is ANDed in.
 *
 * ```kotlin
 * SubmitButton(state = submitState, enabled = form.isValid, onClick = viewModel::onSubmit) {
 *     Text("Save")
 * }
 * ```
 *
 * @param state   Current [SubmitState]. The button is enabled only when the state is not
 *   [SubmitState.Submitting] AND [enabled] is true.
 * @param onClick Called when the button is clicked (only fires when enabled).
 * @param enabled The form's own gate (validity, dirtiness). Defaults to true.
 */
@Composable
fun <R> SubmitButton(
    state: SubmitState<R>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val submitting = state is SubmitState.Submitting
    KptButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled && !submitting,
    ) {
        if (submitting) {
            CircularProgressIndicator(
                modifier = Modifier
                    .size(18.dp)
                    .testTag(SubmitButtonTestTags.PROGRESS),
                color = LocalContentColor.current,
                strokeWidth = 2.dp,
            )
            Spacer(Modifier.width(8.dp))
        }
        content()
    }
}

/**
 * Boolean-driven overload for callers that already compute the enabled flag externally
 * (e.g., `screenState.canInteract(submitState)`). Carries no progress indicator, since it has no
 * state to derive one from.
 */
@Composable
fun SubmitButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    KptButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        content = content,
    )
}

/** Test tags the stateful [SubmitButton] applies, for Compose UI tests and Maestro flows. */
object SubmitButtonTestTags {
    /** The in-flight progress indicator shown while the state is [SubmitState.Submitting]. */
    const val PROGRESS: String = "submit_button_progress"
}
