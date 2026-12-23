/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.settings.serverconfig

/**
 * Test tags of the server configuration screen (ui.yaml#components testTag), shared by previews, UI tests and Maestro.
 */
object ServerConfigTestTags {
    /** The top app bar. */
    const val TOP_BAR = "server_config_top_bar"

    /** The list-shaped shimmer while the first data loads. */
    const val LOADING = "server_config_loading"

    /** "You're offline…" banner. */
    const val OFFLINE = "server_config_offline"

    /** The server in use. */
    const val IN_USE = "server_config_in_use"

    /** One of the officer's own servers. */
    const val OWN_ROW = "server_config_own_row"

    /** An own server's ⋮ menu. */
    const val OWN_MENU = "server_config_own_menu"

    /** "No servers of your own yet". */
    const val OWN_EMPTY = "server_config_own_empty"

    /** Add server. */
    const val ADD = "server_config_add"

    /** Use on a row. */
    const val USE = "server_config_use"

    /** The Try a demo header (collapsed or open). */
    const val DEMO_HEADER = "server_config_demo_header"

    /** "Updated …". */
    const val DEMO_UPDATED = "server_config_demo_updated"

    /** One demo instance. */
    const val DEMO_ROW = "server_config_demo_row"

    /** A demo instance's name and address: tap to see its details. */
    const val DEMO_DETAILS = "server_config_demo_details"

    /** The Add form's line saying its details came from a shared demo instance. */
    const val FROM_DEMO_NOTICE = "server_config_from_demo_notice"

    /** "Try as {role}". */
    const val TRY_AS = "server_config_try_as"

    /** The demo list could not be loaded. */
    const val ERROR = "server_config_error"

    /** Retry the demo list. */
    const val RETRY = "server_config_retry"

    /** The Add / Edit server form. */
    const val FORM = "server_config_form"

    /** Name. */
    const val NAME = "server_config_name"

    /** Server address. */
    const val ADDRESS = "server_config_address"

    /** Tenant ID. */
    const val TENANT = "server_config_tenant"

    /** Advanced. */
    const val ADVANCED = "server_config_advanced"

    /** Port. */
    const val PORT = "server_config_port"

    /** API path. */
    const val API_PATH = "server_config_api_path"

    /** The plain-http warning. */
    const val HTTP_WARNING = "server_config_http_warning"

    /** Test connection. */
    const val TEST = "server_config_test"

    /** The passing test row. */
    const val TEST_OK = "server_config_test_ok"

    /** The failing test message. */
    const val TEST_ERROR = "server_config_test_error"

    /** Save. */
    const val SAVE = "server_config_save"

    /** Cancel / close the form. */
    const val CANCEL = "server_config_cancel"

    /** The switch confirmation dialog. */
    const val SWITCH_DIALOG = "server_config_switch_dialog"

    /** Sign out and switch. */
    const val SWITCH_CONFIRM = "server_config_switch_confirm"

    /** The switch-blocked dialog. */
    const val SWITCH_BLOCKED = "server_config_switch_blocked"

    /** Open Sync & Drafts. */
    const val OPEN_SYNC = "server_config_open_sync"

    /** The delete confirmation dialog. */
    const val DELETE_DIALOG = "server_config_delete_dialog"
}
