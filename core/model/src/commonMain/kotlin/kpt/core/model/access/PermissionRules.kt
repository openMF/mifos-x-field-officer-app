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
 * How Fineract decides whether a permission list allows an action — the same rules the server
 * applies, so the app hides exactly what the server would refuse:
 *
 * - an action needs its own code, or `ALL_FUNCTIONS`;
 * - a READ also passes with `ALL_FUNCTIONS_READ`;
 * - approving someone else's request (maker-checker) needs `<code>_CHECKER`, `CHECKER_SUPER_USER`
 *   or `ALL_FUNCTIONS` — the maker code alone is not enough.
 *
 * A (feature, action) pair the catalogue does not define is always denied.
 *
 * The only caller holding a real permission list is `core/data`'s access control; features ask it
 * with a feature and an action and get a yes or no, never the list.
 */
object PermissionRules {

    private val ALL_FUNCTIONS = SpecialPermission.ALL_FUNCTIONS.code
    private val ALL_FUNCTIONS_READ = SpecialPermission.ALL_FUNCTIONS_READ.code
    private val CHECKER_SUPER_USER = SpecialPermission.CHECKER_SUPER_USER.code
    private val REPORTING_SUPER_USER = SpecialPermission.REPORTING_SUPER_USER.code
    private const val CHECKER_SUFFIX = "_CHECKER"

    /** True when [granted] allows [action] on [feature] (as the checker when [asChecker]). */
    fun isAllowed(
        granted: Set<String>,
        feature: AppFeature,
        action: UserAction,
        asChecker: Boolean = false,
    ): Boolean {
        val permission = PermissionCatalogue.find(feature, action) ?: return false
        return when {
            ALL_FUNCTIONS in granted -> true
            asChecker -> CHECKER_SUPER_USER in granted || permission.code + CHECKER_SUFFIX in granted
            action == UserAction.READ && ALL_FUNCTIONS_READ in granted -> true
            else -> permission.code in granted
        }
    }

    /**
     * True when [granted] lets the user see [feature] at all: its READ permission. A feature the
     * server gives no READ permission is not gated on reading.
     */
    fun canView(granted: Set<String>, feature: AppFeature): Boolean =
        PermissionCatalogue.find(feature, UserAction.READ) == null ||
            isAllowed(granted, feature, UserAction.READ)

    /** True when [granted] can approve at least one kind of maker-checker request. */
    fun hasAnyCheckerRight(granted: Set<String>): Boolean =
        ALL_FUNCTIONS in granted || CHECKER_SUPER_USER in granted || granted.any { it.endsWith(CHECKER_SUFFIX) }

    /**
     * True when [granted] can run reports: `READ_REPORT` plus at least one report to read (report
     * permissions are `READ_<report name>`, the only codes with a space) or `REPORTING_SUPER_USER`.
     */
    fun canRunReports(granted: Set<String>): Boolean =
        ALL_FUNCTIONS in granted || (
            isAllowed(granted, AppFeature.REPORT, UserAction.READ) &&
                (REPORTING_SUPER_USER in granted || granted.any { it.startsWith(READ_PREFIX) && ' ' in it })
            )

    /**
     * True when [granted] may approve, reject or delete someone else's maker-checker command
     * [actionName] on [entityName]: its `<ACTION>_<ENTITY>_CHECKER`, `CHECKER_SUPER_USER` or
     * `ALL_FUNCTIONS` — the same rule the server applies to `makercheckers`.
     */
    fun canCheck(granted: Set<String>, actionName: String, entityName: String): Boolean =
        ALL_FUNCTIONS in granted ||
            CHECKER_SUPER_USER in granted ||
            "${actionName.uppercase()}_${entityName.uppercase()}$CHECKER_SUFFIX" in granted

    /**
     * True when [granted] may run the report [reportName]: its own `READ_<report name>` (the report's
     * catalogue row, or the same code for a report this server added), `REPORTING_SUPER_USER`, or a
     * grant on every function. The same rule the server applies to `runreports`.
     */
    fun canRunReport(granted: Set<String>, reportName: String): Boolean =
        ALL_FUNCTIONS in granted ||
            ALL_FUNCTIONS_READ in granted ||
            REPORTING_SUPER_USER in granted ||
            READ_PREFIX + reportName in granted

    /**
     * True when [granted] allows [action] on the data table [tableName]. Fineract creates
     * `<ACTION>_<table>` for every registered data table, so these codes differ per server and are
     * not in the catalogue.
     */
    fun isAllowedOnDataTable(granted: Set<String>, tableName: String, action: UserAction): Boolean = when {
        ALL_FUNCTIONS in granted -> true
        action == UserAction.READ && ALL_FUNCTIONS_READ in granted -> true
        else -> "${action.actionName}_$tableName" in granted
    }

    private const val READ_PREFIX = "READ_"
}
