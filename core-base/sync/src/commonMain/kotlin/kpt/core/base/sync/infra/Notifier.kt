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

import kpt.core.base.sync.WorkHandle
import kotlin.time.Duration

/**
 * The single, discoverable local-notification surface — the notification-side façade that `SyncManager`
 * and `DraftSyncManager` are for the sync/draft worker groups. A consumer hands it the notification's
 * DETAILS (title + body) and picks WHEN: fire now, fire once after a delay, or repeat on an interval.
 * It is a thin wrapper over [kpt.core.base.sync.WorkScheduler] (which owns the actual `NotificationWorker`
 * enqueue) so a feature never constructs `NotificationContent`, names worker classes, or imports
 * `io.github.mobilebytelabs.worker.*`.
 *
 * Why a façade over the already-capable `WorkScheduler`: `scheduleNotification` / `schedulePeriodicNotification`
 * are the full-control surface (modes, unique slots, raw `NotificationContent`), but the common cases —
 * "notify the user NOW", "remind them in 2 hours", "every morning at 9" — were spread across those methods
 * and raw parameters. This names them.
 *
 * ### Template / fork wiring
 *
 * - **Init (once, at app start):** the host calls `initSyncNotifier()` from `cmp-shared`'s `initKoin()`,
 *   which configures the KMPNotifier backend (per-platform `syncNotifierConfiguration()` — on Android the
 *   notification CHANNEL is created here). A fork brands the channel/icon by editing that one actual.
 * - **Use (anywhere):** inject `Notifier`, or call the inject-nothing [kpt.core.base.sync.notifyNow]
 *   shortcut. Both resolve from the started Koin graph.
 *
 * ### A note on [channelId]
 *
 * The current KMPNotifier 2.0.2 local backend configures its Android channel ONCE at init
 * (`NotificationPlatformConfiguration`) and its `notify(...)` takes no per-call channel, so [channelId]
 * is carried end-to-end (into the worker's input data) but is ADVISORY on that backend — it does not
 * re-route a single notification to a different channel today. It is kept on the API so a fork that
 * swaps in a multi-channel backend, or a future KMPNotifier that accepts a per-notification channel, has
 * the value without an API change. Pass `null` unless you have such a backend.
 */
public interface Notifier {

    /**
     * Post a notification immediately (foreground/user-visible). Fire-and-forget by default; pass a
     * [uniqueName] to claim a replaceable slot (a later `notifyNow` under the same name replaces the
     * pending one) and to make it cancellable via [cancel].
     */
    public suspend fun notifyNow(
        title: String,
        body: String,
        channelId: String? = null,
        uniqueName: String? = null,
        tags: List<String> = emptyList(),
    ): WorkHandle

    /**
     * Post a notification once, after [delay]. [uniqueName] (when set) claims a replaceable slot — a
     * later schedule under the same name replaces the pending one (e.g. re-scheduling a reminder after an
     * edit) — and makes it cancellable via [cancel].
     */
    public suspend fun scheduleAfter(
        title: String,
        body: String,
        delay: Duration,
        uniqueName: String? = null,
        channelId: String? = null,
        tags: List<String> = emptyList(),
    ): WorkHandle

    /**
     * Post a notification every [interval], starting after [initialDelay], until [cancel]led. [uniqueName]
     * is REQUIRED: re-scheduling under the same name UPDATES the existing periodic work (keeps its timing,
     * takes the new content) instead of stacking a second one on every app start. The name is also added
     * as a tag, so [cancel] with the same name stops it.
     */
    public suspend fun schedulePeriodic(
        title: String,
        body: String,
        interval: Duration,
        uniqueName: String,
        initialDelay: Duration = Duration.ZERO,
        channelId: String? = null,
        tags: List<String> = emptyList(),
    ): WorkHandle

    /** Cancel every notification carrying [uniqueName] (scheduled with that name, which is also its tag). */
    public suspend fun cancel(uniqueName: String)
}
