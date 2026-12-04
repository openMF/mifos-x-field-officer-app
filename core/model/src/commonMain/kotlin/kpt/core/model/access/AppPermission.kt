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
 * One row of the Fineract permission catalogue (`GET /v1/permissions`), in the server's own shape.
 *
 * [code] is kept as the server sends it rather than derived from [action] and [feature]: most codes
 * are `ACTION_ENTITY`, but not all of them.
 */
data class AppPermission(
    /** The server's `grouping`. */
    val grouping: PermissionGrouping,
    /** The server's `entityName`: the feature this permission belongs to. */
    val feature: AppFeature,
    /** The server's `actionName`: what the user does. */
    val action: UserAction,
    /** The server's `code`, the value a user's permission list carries. */
    val code: String,
)

/**
 * The permission catalogue for every feature the app covers — the single source of truth for which
 * (feature, action) pairs exist and which permission each needs. Generated from the server's
 * catalogue; see `core/model/permission-catalogue/`.
 */
object PermissionCatalogue {

    /** Every row, as the server lists them. */
    val rows: List<AppPermission> = GENERATED_PERMISSIONS

    private val byPair: Map<Pair<AppFeature, UserAction>, AppPermission> =
        rows.associateBy { it.feature to it.action }

    /** The row for [action] on [feature], or null when the server defines no such permission. */
    fun find(feature: AppFeature, action: UserAction): AppPermission? = byPair[feature to action]
}
