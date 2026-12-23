/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.search

/**
 * The kinds of record global search finds (D5, search ui.yaml#type_chips), in the order their groups show.
 *
 * @property resource the `GET /search` resource that returns this kind; centres come back under `groups`
 * @property entityType Fineract's `entityType` for a hit of this kind
 */
enum class SearchType(val resource: String, val entityType: String) {
    /** A client. */
    CLIENT("clients", "CLIENT"),

    /** A group. */
    GROUP("groups", "GROUP"),

    /** A centre — returned by the `groups` resource with entityType CENTER. */
    CENTRE("groups", "CENTER"),

    /** A loan account. */
    LOAN("loans", "LOAN"),

    /** A savings account. */
    SAVINGS("savings", "SAVING"),
    ;

    /** Lookups by wire value. */
    companion object {
        /** The kind a `GET /search` hit's [entityType] names, or null for a kind search does not show. */
        fun ofEntityType(entityType: String?): SearchType? =
            entries.firstOrNull { it.entityType.equals(entityType, ignoreCase = true) }
    }
}

/** The status chip on a search row (Active, Pending, Closed). */
enum class SearchStatus {
    /** Active. */
    ACTIVE,

    /** Submitted, waiting for approval or approved but not yet active. */
    PENDING,

    /** Closed, rejected or withdrawn. */
    CLOSED,
    ;

    /** Mapping from Fineract's status codes. */
    companion object {
        /**
         * The chip for a Fineract status code such as `clientStatusType.active`, `loanStatusType.approved` or
         * `savingsAccountStatusType.closed`; null when the code says none of these, so no chip is drawn.
         */
        fun of(code: String?): SearchStatus? {
            val c = code?.lowercase() ?: return null
            return when {
                CLOSED_WORDS.any { it in c } -> CLOSED
                PENDING_WORDS.any { it in c } -> PENDING
                "active" in c -> ACTIVE
                else -> null
            }
        }

        private val CLOSED_WORDS = listOf("closed", "rejected", "withdraw", "written", "transfer")
        private val PENDING_WORDS = listOf("pending", "submitted", "approved", "waiting")
    }
}

/**
 * One row of search results, from the device or from the server.
 *
 * @property type what kind of record it is
 * @property id the record's server id
 * @property name the client, group or centre name; for an account, its product name
 * @property accountNo the account number
 * @property parentName the centre or office for a client or group, the client for an account
 * @property officeName the office, known only for records on the device
 * @property status the status chip, or null when unknown
 * @property onDevice the record is downloaded on this device
 */
data class SearchHit(
    val type: SearchType,
    val id: Long,
    val name: String,
    val accountNo: String? = null,
    val parentName: String? = null,
    val officeName: String? = null,
    val status: SearchStatus? = null,
    val onDevice: Boolean = false,
)

/**
 * One global search: the text and the kinds of record to look in (the `globalSearch` store's key).
 *
 * @property query the text, 2+ characters
 * @property types the kinds of record — only the ones the user may read, narrowed by the screen's scope or chip
 */
data class GlobalSearchKey(val query: String, val types: Set<SearchType>) {
    /** The `GET /search` resource list for [types]; centres come back under `groups`. */
    val resource: String
        get() = SearchType.entries.filter { it in types }.map { it.resource }.distinct().joinToString(",")
}

/**
 * Where global search is opened from (D5): the kinds of record it may look in and whose Recent searches it keeps.
 * Home searches [Everything]; a section's search bar narrows to its own kind, e.g. `SearchScope.of(SearchType.CLIENT)`
 * on the Clients list. The user's permissions narrow it further.
 *
 * @property id names the scope's Recent searches ("all", "client", …)
 * @property types the kinds of record it looks in
 */
data class SearchScope(val id: String, val types: Set<SearchType>) {
    /** The scopes every screen shares. */
    companion object {
        /** Home: every kind the user may read. */
        val Everything = SearchScope("all", SearchType.entries.toSet())

        /** A section's own kind. */
        fun of(type: SearchType) = SearchScope(type.name.lowercase(), setOf(type))
    }
}
