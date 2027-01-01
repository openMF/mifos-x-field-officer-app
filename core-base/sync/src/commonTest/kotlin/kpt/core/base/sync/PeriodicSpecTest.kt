/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.sync

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Unit tests for the declarative periodic-tag convention parsed by [PeriodicSpec.fromTags]. This is the logic
 * `WorkerBootstrap` relies on to decide WHICH workers are periodic and HOW often — so a worker becoming
 * periodic (or not) is fully determined here, with no scheduling code anywhere else.
 */
class PeriodicSpecTest {

    @Test
    fun `no every tag is not periodic`() {
        assertNull(PeriodicSpec.fromTags(setOf(SYNC_TAG)))
        assertNull(PeriodicSpec.fromTags(setOf(SYNC_TAG, "net:connected", WorkerTags.CHARGING_TAG)))
        assertNull(PeriodicSpec.fromTags(emptySet()))
    }

    @Test
    fun `every tag sets the interval and defaults network to connected`() {
        val spec = PeriodicSpec.fromTags(setOf(SYNC_TAG, "every:15m"))
        assertEquals(15.minutes, spec?.interval)
        assertEquals(WorkNetwork.CONNECTED, spec?.constraints?.network)
        assertEquals(false, spec?.constraints?.requiresCharging)
    }

    @Test
    fun `net and charge tags map onto constraints`() {
        val tags = setOf(WorkerTags.DRAFT_TAG, "every:6h", "net:unmetered", WorkerTags.CHARGING_TAG)
        val spec = PeriodicSpec.fromTags(tags)
        assertEquals(6.hours, spec?.interval)
        assertEquals(WorkNetwork.UNMETERED, spec?.constraints?.network)
        assertEquals(true, spec?.constraints?.requiresCharging)
    }

    @Test
    fun `every unit suffixes all parse`() {
        assertEquals(30.seconds, PeriodicSpec.fromTags(setOf("every:30s"))?.interval)
        assertEquals(45.minutes, PeriodicSpec.fromTags(setOf("every:45m"))?.interval)
        assertEquals(12.hours, PeriodicSpec.fromTags(setOf("every:12h"))?.interval)
        assertEquals(1.days, PeriodicSpec.fromTags(setOf("every:1d"))?.interval)
    }

    @Test
    fun `malformed every tag never silently schedules`() {
        assertNull(PeriodicSpec.fromTags(setOf("every:")))
        assertNull(PeriodicSpec.fromTags(setOf("every:abc")))
        assertNull(PeriodicSpec.fromTags(setOf("every:15x"))) // unknown unit
        assertNull(PeriodicSpec.fromTags(setOf("every:0m"))) // non-positive
        assertNull(PeriodicSpec.fromTags(setOf("every:-5m"))) // negative
    }

    @Test
    fun `unknown net kind falls back to connected`() {
        val spec = PeriodicSpec.fromTags(setOf("every:1h", "net:bogus"))
        assertEquals(WorkNetwork.CONNECTED, spec?.constraints?.network)
    }
}
