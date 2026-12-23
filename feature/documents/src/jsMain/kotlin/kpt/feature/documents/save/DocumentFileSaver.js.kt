/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.documents.save

import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.download

/** Browsers have no save dialog to await: the file downloads through the browser. */
internal actual suspend fun saveDocumentFile(bytes: ByteArray, fileName: String): SaveOutcome =
    runCatching { FileKit.download(bytes = bytes, fileName = fileName) }
        .fold(onSuccess = { SaveOutcome.Saved }, onFailure = { SaveOutcome.Failed })
