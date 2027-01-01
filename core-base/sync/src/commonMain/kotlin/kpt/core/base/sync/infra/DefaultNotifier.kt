/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.sync.infra

import kpt.core.base.sync.NotificationContent
import kpt.core.base.sync.WorkHandle
import kpt.core.base.sync.WorkMode
import kpt.core.base.sync.WorkScheduler
import kotlin.time.Duration

/**
 * Default [Notifier] — a thin adapter over [WorkScheduler]. It builds the [NotificationContent] and maps
 * each verb onto the scheduler's existing notification primitives:
 *
 * | [Notifier] verb      | [WorkScheduler] call                                          |
 * |----------------------|---------------------------------------------------------------|
 * | [notifyNow]          | `scheduleNotification(delay = ZERO, mode = Foreground)`       |
 * | [scheduleAfter]      | `scheduleNotification(delay = delay, mode = Background)`      |
 * | [schedulePeriodic]   | `schedulePeriodicNotification(interval, uniqueName, …)`       |
 * | [cancel]             | `cancelWorkByTag(uniqueName)`                                 |
 *
 * A named schedule adds its [uniqueName] to the request's tags, so [cancel] (which cancels by tag) stops
 * exactly the notifications scheduled under that name.
 */
internal class DefaultNotifier(
    private val scheduler: WorkScheduler,
) : Notifier {

    override suspend fun notifyNow(
        title: String,
        body: String,
        channelId: String?,
        uniqueName: String?,
        tags: List<String>,
    ): WorkHandle = scheduler.scheduleNotification(
        content = NotificationContent(title = title, body = body, channelId = channelId),
        delay = Duration.ZERO,
        mode = WorkMode.Foreground,
        uniqueName = uniqueName,
        tags = tags.withName(uniqueName),
    )

    override suspend fun scheduleAfter(
        title: String,
        body: String,
        delay: Duration,
        uniqueName: String?,
        channelId: String?,
        tags: List<String>,
    ): WorkHandle = scheduler.scheduleNotification(
        content = NotificationContent(title = title, body = body, channelId = channelId),
        delay = delay,
        mode = WorkMode.Background,
        uniqueName = uniqueName,
        tags = tags.withName(uniqueName),
    )

    override suspend fun schedulePeriodic(
        title: String,
        body: String,
        interval: Duration,
        uniqueName: String,
        initialDelay: Duration,
        channelId: String?,
        tags: List<String>,
    ): WorkHandle = scheduler.schedulePeriodicNotification(
        content = NotificationContent(title = title, body = body, channelId = channelId),
        interval = interval,
        uniqueName = uniqueName,
        initialDelay = initialDelay,
        tags = tags.withName(uniqueName),
    )

    override suspend fun cancel(uniqueName: String): Unit = scheduler.cancelWorkByTag(uniqueName)

    /** Add [name] to the tag list (once) so a named schedule is cancellable by that name. */
    private fun List<String>.withName(name: String?): List<String> =
        if (name == null || name in this) this else this + name
}
