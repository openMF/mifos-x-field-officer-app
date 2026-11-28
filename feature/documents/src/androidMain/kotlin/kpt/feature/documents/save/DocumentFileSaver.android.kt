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
import io.github.vinceglb.filekit.dialogs.openFileSaver
import io.github.vinceglb.filekit.write

/** System save dialog (Storage Access Framework); FileKit is initialised in MainActivity. */
internal actual suspend fun saveDocumentFile(bytes: ByteArray, fileName: String): SaveOutcome = runCatching {
    val (name, extension) = splitFileName(fileName)
    val target = FileKit.openFileSaver(suggestedName = name, extension = extension)
    target?.write(bytes)
    if (target == null) SaveOutcome.Cancelled else SaveOutcome.Saved
}.getOrDefault(SaveOutcome.Failed)
