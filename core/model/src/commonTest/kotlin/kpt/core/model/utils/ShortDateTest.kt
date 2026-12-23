/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.utils

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * [shortDate] / [ApiDateFormatter.weekdayShort] are the single source of truth for the compact day
 * label on the Home dashboard and the collection sheet.
 *
 * Regression: the two features previously formatted the label with `stringArrayResource`, which returns
 * an EMPTY list on Kotlin/Wasm — indexing it by weekday/month ordinal threw
 * "Empty list doesn't contain element at index 3" and froze the entire web app. The SoT derives the
 * names from the kotlinx.datetime enums (pure Kotlin), so it renders identically on every platform.
 */
class ShortDateTest {

    @Test
    fun weekdayShort_buildsWeekdayDayMonth_noYear() {
        // 2026-12-06 is a Sunday.
        assertEquals("Sun 6 Dec", ApiDateFormatter.weekdayShort(LocalDate(2026, 12, 6)))
    }

    @Test
    fun weekdayShort_singleDigitDay_notZeroPadded() {
        // 2026-02-03 is a Tuesday.
        assertEquals("Tue 3 Feb", ApiDateFormatter.weekdayShort(LocalDate(2026, 2, 3)))
    }

    @Test
    fun shortDate_parsesIsoString() {
        // 2026-12-10 is a Thursday.
        assertEquals("Thu 10 Dec", shortDate("2026-12-10"))
    }

    @Test
    fun shortDate_badInput_returnsInputUnchanged_doesNotThrow() {
        assertEquals("not-a-date", shortDate("not-a-date"))
        assertEquals("", shortDate(""))
    }

    @Test
    fun apiDateMillis_roundTripsBackToTheSameCalendarDay() {
        // The inverse of formatDate(millis): seeding a date field from an ISO string and formatting it
        // back for the API must land on the same day (both read millis in the system zone).
        assertEquals("05 March 2026", formatDate(apiDateMillis("2026-03-05")))
    }
}
