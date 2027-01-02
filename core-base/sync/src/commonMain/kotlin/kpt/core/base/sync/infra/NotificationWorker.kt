/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
@file:OptIn(io.github.mobilebytelabs.worker.ExperimentalWorkerApi::class)

package kpt.core.base.sync.infra

import io.github.mobilebytelabs.worker.CoroutineWorker
import io.github.mobilebytelabs.worker.WorkResult
import io.github.mobilebytelabs.worker.WorkerContext
import io.github.mobilebytelabs.worker.app.WorkerKmp
import kpt.core.base.sync.NotificationContent

/**
 * One-shot notification worker. Reads [NotificationContent] from `inputData`
 * + posts a local notification via [renderNotification] — backed by the
 * multiplatform KMPNotifier library. See [initSyncNotifier] for the one-time setup.
 *
 * Self-registers via [WorkerKmp] in THIS module (worker-kmp 4.0.15 cross-module aggregation) with NO tags
 * — it is a one-shot local notification, deliberately NOT in any `sync`/`draft` group, so a "refresh all
 * syncs" never sweeps it. No central `@WorkerKmpWorker` manifest edit in `cmp-shared`.
 */
@WorkerKmp
public class NotificationWorker(
    context: WorkerContext,
) : CoroutineWorker(context) {

    /** Input-data keys. */
    public companion object {
        /** Input-data key for the headline. */
        public const val KEY_TITLE: String = "kpt.sync.notification.title"

        /** Input-data key for the body text. */
        public const val KEY_BODY: String = "kpt.sync.notification.body"

        /** Input-data key for the Android channel id; ignored elsewhere. */
        public const val KEY_CHANNEL_ID: String = "kpt.sync.notification.channelId"
    }

    override suspend fun doWork(): WorkResult {
        val title = inputData.getString(KEY_TITLE)
        val body = inputData.getString(KEY_BODY)
        if (title == null || body == null) return WorkResult.failure("missing title or body")
        val channelId = inputData.getString(KEY_CHANNEL_ID)
        return runCatching {
            renderNotification(
                NotificationContent(title = title, body = body, channelId = channelId),
            )
            WorkResult.success()
        }.getOrElse { WorkResult.failure("renderNotification threw: ${it.message}") }
    }
}
