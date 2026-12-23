/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.access

/**
 * What the signed-in user may do, as a set of yes/no questions.
 *
 * It wraps the user's permission list without exposing it: a caller passes a feature and an action
 * and gets true or false, so the list itself — sensitive, it maps out what the account can do —
 * never reaches a feature, a screen or a log line ([toString] prints only its size).
 */
class Access(private val granted: Set<String>) {

    /** True when the user may do [action] on [feature] (as the maker-checker checker when [asChecker]). */
    fun isAllowed(feature: AppFeature, action: UserAction, asChecker: Boolean = false): Boolean =
        PermissionRules.isAllowed(granted, feature, action, asChecker)

    /** True when the user may use [entry]. */
    fun isAllowed(entry: FlowEntry): Boolean = isAllowed(entry.feature, entry.action, entry.asChecker)

    /** True when the user may see [feature] at all. */
    fun canView(feature: AppFeature): Boolean = PermissionRules.canView(granted, feature)

    /** True when the user may decide someone else's maker-checker command [actionName] on [entityName]. */
    fun canCheck(actionName: String, entityName: String): Boolean =
        PermissionRules.canCheck(granted, actionName, entityName)

    /** True when the user can approve at least one kind of maker-checker request. */
    fun hasAnyCheckerRight(): Boolean = PermissionRules.hasAnyCheckerRight(granted)

    /** True when the user can run reports. */
    fun canRunReports(): Boolean = PermissionRules.canRunReports(granted)

    /** True when the user may run the report [reportName]. */
    fun canRunReport(reportName: String): Boolean = PermissionRules.canRunReport(granted, reportName)

    /** True when the user may do [action] on the data table [tableName]. */
    fun isAllowedOnDataTable(tableName: String, action: UserAction): Boolean =
        PermissionRules.isAllowedOnDataTable(granted, tableName, action)

    override fun equals(other: Any?): Boolean = other is Access && other.granted == granted

    override fun hashCode(): Int = granted.hashCode()

    override fun toString(): String = "Access(${granted.size} permissions)"

    /** Constants. */
    companion object {
        /** No session: nothing is allowed. */
        val NONE: Access = Access(emptySet())
    }
}

/**
 * One entry point of the app flow — a tab, a menu entry, a link between features or an action — and
 * the permission it needs, named by its feature and action from [PermissionCatalogue]. The app
 * shell (`cmp-navigation`'s `AppFlow`) declares every one.
 */
data class FlowEntry(
    /** The feature the entry belongs to. */
    val feature: AppFeature,
    /** What the user does through it; [UserAction.READ] for an entry that only opens a screen. */
    val action: UserAction = UserAction.READ,
    /** True for approving someone else's maker-checker request. */
    val asChecker: Boolean = false,
)

/**
 * A link from one feature to another, handed to a feature by the app shell: [open] runs it, and
 * [entry] is the permission it needs. The feature shows the link only when the user is allowed —
 * so it never names a permission itself; `cmp-navigation` decided it.
 */
class GatedLink<T>(
    /** The permission the link needs. */
    val entry: FlowEntry,
    /** Opens the link. */
    val open: T,
)
