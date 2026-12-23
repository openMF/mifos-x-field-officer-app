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

/**
 * Writes [bytes] to a file the officer chooses (Android / iOS / desktop: the system save dialog) or
 * downloads it (web). Replaces the ported Download, which fetched the bytes and discarded them while
 * reporting success (`document-download-saves-nothing`).
 */
internal expect suspend fun saveDocumentFile(bytes: ByteArray, fileName: String): SaveOutcome

/** `"Contrato.pdf"` → `"Contrato"` + `"pdf"`; a name without an extension keeps the whole name. */
internal fun splitFileName(fileName: String): Pair<String, String?> {
    val dot = fileName.lastIndexOf('.')
    return if (dot in 1 until fileName.lastIndex) {
        fileName.substring(0, dot) to fileName.substring(dot + 1)
    } else {
        fileName to null
    }
}
