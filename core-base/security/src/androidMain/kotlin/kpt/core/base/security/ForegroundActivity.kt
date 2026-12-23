/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.security

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import java.lang.ref.WeakReference

/**
 * The resumed `FragmentActivity`, for the biometric prompt. Held weakly, so a finished activity is never kept alive.
 */
internal object ForegroundActivity : Application.ActivityLifecycleCallbacks {

    @Volatile
    private var resumed: WeakReference<FragmentActivity>? = null

    /** The application, once [register] ran. */
    @Volatile
    var application: Application? = null
        private set

    /** The activity on screen, or null. */
    val current: FragmentActivity? get() = resumed?.get()

    /** Starts tracking; idempotent. */
    fun register(app: Application) {
        if (application != null) return
        application = app
        app.registerActivityLifecycleCallbacks(this)
    }

    override fun onActivityResumed(activity: Activity) {
        if (activity is FragmentActivity) resumed = WeakReference(activity)
    }

    override fun onActivityPaused(activity: Activity) = Unit

    override fun onActivityDestroyed(activity: Activity) {
        if (resumed?.get() === activity) resumed = null
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        // The first activity can resume before anything else touches it; remember it from creation.
        if (activity is FragmentActivity) resumed = WeakReference(activity)
    }

    override fun onActivityStarted(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
}
