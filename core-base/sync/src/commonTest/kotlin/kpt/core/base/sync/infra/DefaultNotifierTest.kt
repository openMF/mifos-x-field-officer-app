/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
@file:OptIn(ExperimentalUuidApi::class)

package kpt.core.base.sync.infra

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kpt.core.base.sync.NotificationContent
import kpt.core.base.sync.UniqueWorkPolicy
import kpt.core.base.sync.WorkConstraints
import kpt.core.base.sync.WorkHandle
import kpt.core.base.sync.WorkMode
import kpt.core.base.sync.WorkScheduler
import kpt.core.base.sync.WorkStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Verifies the [DefaultNotifier] façade maps each verb onto the right [WorkScheduler] primitive — the
 * contract a consumer relies on without touching the scheduler directly.
 */
class DefaultNotifierTest {

    private data class OneShot(
        val content: NotificationContent,
        val delay: Duration,
        val mode: WorkMode,
        val uniqueName: String?,
        val tags: List<String>,
    )

    private data class Periodic(
        val content: NotificationContent,
        val interval: Duration,
        val uniqueName: String,
        val initialDelay: Duration,
        val tags: List<String>,
    )

    private class RecordingScheduler : WorkScheduler {
        val oneShots = mutableListOf<OneShot>()
        val periodics = mutableListOf<Periodic>()
        val cancelledTags = mutableListOf<String>()
        private val fixedId = Uuid.random()

        override suspend fun scheduleNotification(
            content: NotificationContent,
            delay: Duration,
            mode: WorkMode,
            uniqueName: String?,
            tags: List<String>,
        ): WorkHandle {
            oneShots += OneShot(content, delay, mode, uniqueName, tags)
            return WorkHandle(id = fixedId, uniqueName = uniqueName)
        }

        override suspend fun schedulePeriodicNotification(
            content: NotificationContent,
            interval: Duration,
            uniqueName: String,
            initialDelay: Duration,
            tags: List<String>,
        ): WorkHandle {
            periodics += Periodic(content, interval, uniqueName, initialDelay, tags)
            return WorkHandle(id = fixedId, uniqueName = uniqueName)
        }

        override fun observeWork(handle: WorkHandle): Flow<WorkStatus> = flowOf(WorkStatus.Pending)
        override suspend fun cancelWork(handle: WorkHandle) = Unit
        override suspend fun cancelWorkByTag(tag: String) {
            cancelledTags += tag
        }

        override suspend fun enqueueUniqueData(
            workerClassName: String,
            uniqueName: String,
            constraints: WorkConstraints,
            input: Map<String, Any?>,
            policy: UniqueWorkPolicy,
            tags: List<String>,
        ): WorkHandle = WorkHandle(id = fixedId, uniqueName = uniqueName)

        override suspend fun schedulePeriodicData(
            workerClassName: String,
            uniqueName: String,
            interval: Duration,
            constraints: WorkConstraints,
            input: Map<String, Any?>,
            tags: List<String>,
        ): WorkHandle = WorkHandle(id = fixedId, uniqueName = uniqueName)
    }

    @Test
    fun notifyNow_schedules_immediate_foreground_notification() = runTest {
        val scheduler = RecordingScheduler()
        DefaultNotifier(scheduler).notifyNow(title = "Hi", body = "There", channelId = "alerts")

        assertEquals(1, scheduler.oneShots.size)
        val call = scheduler.oneShots.single()
        assertEquals(Duration.ZERO, call.delay, "notifyNow fires immediately")
        assertEquals(WorkMode.Foreground, call.mode, "notifyNow is user-visible")
        assertEquals("Hi", call.content.title)
        assertEquals("There", call.content.body)
        assertEquals("alerts", call.content.channelId, "channelId is carried end-to-end")
    }

    @Test
    fun scheduleAfter_passes_delay_as_background() = runTest {
        val scheduler = RecordingScheduler()
        DefaultNotifier(scheduler).scheduleAfter(title = "T", body = "B", delay = 2.hours, uniqueName = "r1")

        val call = scheduler.oneShots.single()
        assertEquals(2.hours, call.delay)
        assertEquals(WorkMode.Background, call.mode)
        assertEquals("r1", call.uniqueName)
        assertTrue("r1" in call.tags, "uniqueName is added as a tag so cancel(name) stops it")
    }

    @Test
    fun schedulePeriodic_uses_periodic_primitive_and_tags_the_name() = runTest {
        val scheduler = RecordingScheduler()
        DefaultNotifier(scheduler).schedulePeriodic(
            title = "Daily",
            body = "Digest",
            interval = 15.minutes,
            uniqueName = "digest",
            initialDelay = 1.hours,
        )

        val call = scheduler.periodics.single()
        assertEquals(15.minutes, call.interval)
        assertEquals("digest", call.uniqueName)
        assertEquals(1.hours, call.initialDelay)
        assertTrue("digest" in call.tags, "uniqueName is added as a tag so cancel(name) stops it")
        assertTrue(scheduler.oneShots.isEmpty(), "periodic must NOT fall back to a one-shot")
    }

    @Test
    fun cancel_cancels_by_the_unique_name_tag() = runTest {
        val scheduler = RecordingScheduler()
        DefaultNotifier(scheduler).cancel("digest")
        assertEquals(listOf("digest"), scheduler.cancelledTags)
    }
}
