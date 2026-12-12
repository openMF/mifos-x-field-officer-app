/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.client.createnew

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import kpt.core.designsystem.theme.KptTheme
import kpt.core.ui.components.AppStatusDialogTestTags
import kotlin.test.Test

/**
 * The create-client failure dialog, which doubles as the OFFLINE-save confirmation.
 *
 * Offline is not a failure: the client is kept as a PENDING draft and syncs on reconnect. The red
 * "Could not create client" alarm shown over "Saved as a draft" told an officer in a no-signal
 * village their work was lost when it was not (device, 2026-12-12). These assert that the offline
 * case reads as a reassuring success and ONLY a genuine server refusal keeps the failure framing +
 * the "Save as draft" affordance.
 *
 * Desktop-only (not commonTest): it renders an AlertDialog, and the Android host unit test has no
 * Robolectric, so the dialog window's `android.os.Build.FINGERPRINT` read NPEs there. Desktop renders
 * the same Compose dialog with no Android `Build` dependency, so the behaviour is covered without it.
 */
@OptIn(ExperimentalTestApi::class)
class CreateNewClientFailedDialogTest {

    @Test
    fun offlineReadsAsSavedDraftNotAsAFailure() = runComposeUiTest {
        setContent {
            KptTheme {
                FailedDialog(
                    dialog = CreateClientDialog.Failed(offline = true, message = null, draftSaved = true),
                    onAction = {},
                )
            }
        }

        // Reassuring: "No connection. Saved as a draft — it will be sent when you are back online…"
        onNodeWithText("Saved as a draft", substring = true).assertIsDisplayed()
        // NOT the red alarm.
        onNodeWithText("Could not create client").assertDoesNotExist()
        // Already kept offline → no "Save as draft" action to offer.
        onNodeWithTag(AppStatusDialogTestTags.SECONDARY).assertDoesNotExist()
    }

    @Test
    fun aGenuineServerRefusalKeepsTheFailureTitleAndOffersSaveAsDraft() = runComposeUiTest {
        setContent {
            KptTheme {
                FailedDialog(
                    dialog = CreateClientDialog.Failed(offline = false, message = null, draftSaved = false),
                    onAction = {},
                )
            }
        }

        onNodeWithText("Could not create client").assertIsDisplayed()
        // A refusal the officer has not yet kept DOES offer "Save as draft".
        onNodeWithTag(AppStatusDialogTestTags.SECONDARY).assertIsDisplayed()
    }
}
