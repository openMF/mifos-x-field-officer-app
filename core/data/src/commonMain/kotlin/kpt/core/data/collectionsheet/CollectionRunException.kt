/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.collectionsheet

/**
 * Why a collection run did not reach Fineract. The two cases are handled oppositely, which is why they are types: the
 * outbox keeps an [Offline] run (its class name is what `categorize` reads as a network failure) and sends it later,
 * while a [Rejected] run is shown to the officer and never queued — sending it unchanged would be refused again.
 */
sealed class CollectionRunException(message: String, cause: Throwable? = null) : Exception(message, cause) {

    /** No usable connection. Kept on the phone and sent when back online. */
    class Offline(reason: String) : CollectionRunException("collection run not sent: $reason")

    /** The server refused it; [cause] carries its reason. */
    class Rejected(cause: Throwable?) : CollectionRunException("collection run rejected", cause)

    /**
     * A kept run with nothing left to send: every loan in it was paid elsewhere since. Thrown on the late send only,
     * so the run stays in Sync & drafts with this reason instead of leaving it as if sent.
     */
    class NothingLeft(loans: Int) :
        CollectionRunException("collection run not sent: its $loans loan(s) no longer owe these amounts")
}
