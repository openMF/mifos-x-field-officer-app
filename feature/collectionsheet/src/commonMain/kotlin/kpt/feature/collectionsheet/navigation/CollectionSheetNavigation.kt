/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.collectionsheet.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable
import kpt.core.base.ui.nav.composableWithPushTransitions
import kpt.core.model.collectionsheet.RunKind
import kpt.feature.collectionsheet.ui.run.CollectionRunScreen
import kpt.feature.collectionsheet.ui.run.RunArgs
import kpt.feature.collectionsheet.ui.run.RunRequest
import kpt.feature.collectionsheet.ui.today.CollectScope
import kpt.feature.collectionsheet.ui.today.CollectTodayScreen
import kpt.feature.collectionsheet.ui.today.MeetingStop

/** Collect's Today list: the Collect tab's start, and pushed from Home's "Start collection". */
@Serializable
data object CollectTodayRoute

/**
 * One collection run. Property names are the keys [kpt.feature.collectionsheet.ui.run.CollectionRunViewModel]
 * reads from its `SavedStateHandle`.
 */
@Serializable
data class CollectionRunRoute(
    /** [RunKind] name: INDIVIDUAL, CENTRE or GROUP. */
    val kind: String,
    /** The centre or group of a meeting run. */
    val id: Int? = null,
    /** The meeting's calendar. */
    val calendarId: Int? = null,
    /** The office of an individual run. */
    val officeId: Int,
    /** The officer an individual run is narrowed to; null for the whole office. */
    val staffId: Int? = null,
    /** The day, `yyyy-MM-dd`. */
    val date: String,
    /** The centre's name; empty for individual clients. */
    val place: String = "",
    /** Scroll to this person on open. */
    val focusClientId: Int? = null,
)

/**
 * Where Collect leads outside its own feature.
 *
 * @property openDrafts open Sync & drafts, where a run kept on this phone waits to send
 */
class CollectLinks(val openDrafts: () -> Unit)

/** Collect's pushed destinations: Today (from Home) and the run. Registered by the fork's feature registry. */
fun NavGraphBuilder.collectDestinations(navController: NavController, links: CollectLinks) {
    composableWithPushTransitions<CollectTodayRoute> {
        CollectTodayScreen(
            onBack = { navController.popBackStack() },
            onOpenRun = { navController.navigate(it.toRoute()) },
        )
    }
    composableWithPushTransitions<CollectionRunRoute> { entry ->
        val route = entry.toRoute<CollectionRunRoute>()
        CollectionRunScreen(
            args = route.toArgs(),
            onBack = { navController.popBackStack() },
            onOpenDrafts = links.openDrafts,
        )
    }
}

/** The run a route opens. */
fun CollectionRunRoute.toArgs() = RunArgs(
    request = RunRequest(RunKind.valueOf(kind), id, calendarId, officeId, staffId, date, place),
    focusClientId = focusClientId,
)

/** The route that opens [args]. */
fun RunArgs.toRoute() = CollectionRunRoute(
    kind = request.kind.name,
    id = request.id,
    calendarId = request.calendarId,
    officeId = request.officeId,
    staffId = request.staffId,
    date = request.date,
    place = request.place,
    focusClientId = focusClientId,
)

/** Open Collect's Today list. */
fun NavController.navigateToIndividualCollectionSheet() = navigate(CollectTodayRoute)

/** The run for a centre meeting on the scope's day. */
fun meetingRun(scope: CollectScope, stop: MeetingStop) = RunArgs(
    RunRequest(RunKind.CENTRE, stop.centreId, stop.calendarId, scope.officeId, null, scope.date, stop.name),
)

/** The individual clients' run for the scope, at [focusClientId] when one was tapped. */
fun individualRun(scope: CollectScope, focusClientId: Int?) = RunArgs(
    RunRequest(RunKind.INDIVIDUAL, null, null, scope.officeId, scope.staffId, scope.date, ""),
    focusClientId,
)
