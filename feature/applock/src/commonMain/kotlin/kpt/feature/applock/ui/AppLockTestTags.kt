/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.applock.ui

/** The app lock's test tags — ui.yaml#components testTag, verbatim. */
object AppLockTestTags {
    /** brand_band (and the expanded start pane). */
    const val BRAND_BAND = "applock_brand_band"

    /** powered_by. */
    const val POWERED_BY = "applock_powered_by"

    /** avatar. */
    const val AVATAR = "applock_avatar"

    /** welcome_title. */
    const val WELCOME = "applock_welcome"

    /** account_line. */
    const val ACCOUNT = "applock_account"

    /** unlock_button. */
    const val UNLOCK_BIOMETRIC = "applock_unlock_biometric"

    /** use_passcode_button. */
    const val USE_PASSCODE = "applock_use_passcode"

    /** switch_account_link. */
    const val SWITCH_ACCOUNT = "applock_switch_account"

    /** passcode_title. */
    const val PASSCODE_TITLE = "applock_passcode_title"

    /** passcode_message. */
    const val PASSCODE_MESSAGE = "applock_passcode_message"

    /** passcode_dots. */
    const val PASSCODE_DOTS = "applock_passcode_dots"

    /** number_pad. */
    const val NUMBER_PAD = "applock_number_pad"

    /** One key of the pad: `applock_key_0` … `applock_key_9`. */
    fun key(digit: Int) = "applock_key_$digit"

    /** passcode_length: the chip for a [length]-digit passcode on Create. */
    fun length(length: Int) = "applock_length_$length"

    /** The pad's backspace. */
    const val BACKSPACE = "applock_key_backspace"

    /** forgot_passcode_link. */
    const val FORGOT = "applock_forgot_passcode"

    /** data_wiped: the inline notice on Create after the wipe threshold was reached. */
    const val DATA_WIPED = "applock_data_wiped"

    /** biometric_offer_title. */
    const val BIOMETRIC_TITLE = "applock_biometric_title"

    /** biometric_offer_body. */
    const val BIOMETRIC_BODY = "applock_biometric_body"

    /** turn_on_biometric_button. */
    const val TURN_ON = "applock_biometric_turn_on"

    /** not_now_button. */
    const val NOT_NOW = "applock_biometric_not_now"

    /** biometric_changed_notice. */
    const val BIOMETRIC_CHANGED = "applock_biometric_changed"

    /** top_app_bar (security mode). */
    const val SECURITY_TOP_BAR = "applock_security_top_bar"

    /** autolock_list. */
    const val AUTOLOCK = "applock_autolock"

    /** One row of the auto-lock list: `applock_autolock_IMMEDIATELY` … */
    fun autolock(name: String) = "applock_autolock_$name"

    /** policy_note. */
    const val POLICY_NOTE = "applock_policy_note"

    /** biometric_switch. */
    const val BIOMETRIC_SWITCH = "applock_biometric_switch"

    /** change_passcode_row. */
    const val CHANGE_PASSCODE = "applock_change_passcode"

    /** progress_overlay. */
    const val PROGRESS = "applock_progress"
}
