/*
 * Copyright 2024 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.objects.collectionsheets

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kpt.core.model.utils.DateConstants

/**
 * Created by Tarun on 25-07-2017.
 */
// dateFormat/locale are always sent: the client Json has no encodeDefaults, and Fineract refuses a date
// without its format ("transactionDate requires a dateFormat").
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class CollectionSheetRequestPayload(
    /** The server id of the meeting calendar. */
    var calendarId: Int? = null,

    /** The pattern Fineract parses this request's dates with (e.g. `dd MMMM yyyy`). */
    @EncodeDefault var dateFormat: String = DateConstants.DATE_FORMAT,

    /** The locale Fineract parses the dates and numbers in this request with (e.g. `en`). */
    @EncodeDefault var locale: String = DateConstants.LOCALE,

    /** The date of the transaction. */
    var transactionDate: String? = null,
)
