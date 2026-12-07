/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.onboarding.ui

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import kpt.core.base.ui.viewmodel.BaseViewModel
import kpt.core.data.user.UserDataRepository

/**
 * First-run onboarding (idea-layer/screens/onboarding, D1 redesign MIFOSAC-857).
 *
 * The page set depends on the platform ([pagesFor]): mobile shows four intro pages, Before you start and privacy;
 * desktop and web show three steps and privacy. The page is STATE and the screen renders a `when` over it — the
 * same choice the fork's other paged flows made (`NewLoanApplicationScreen`): a pager kept in sync both ways can
 * disagree mid-swipe.
 *
 * Device permissions are asked by the SCREEN (Calf's permission state is composition-bound); it reports each
 * answer back with [OnboardingAction.PermissionChanged]. Onboarding stores nothing about permissions — the OS
 * keeps the answers and each feature asks again just in time — and a refusal never blocks moving on.
 *
 * Consent is held in memory and written only by a finishing action, never by flipping a switch:
 * - [OnboardingAction.AllowAll] is the one-tap affirmative consent — both ON. A pre-ticked switch, or "turn it off
 *   later in Settings", is not valid consent under GDPR/ePrivacy, UK GDPR/PECR or India's DPDP Act; a tap on
 *   "Allow" is (operator decision 2026-11-05).
 * - [OnboardingAction.ContinueWithChoices] saves the switches exactly as shown (both OFF unless turned on).
 *
 * Either one writes the two choices FIRST and `setFirstTimeState(false)` LAST: RootNavViewModel moves on as soon
 * as first run is marked done, so consent must already be stored when it does. `PrivacyConsentApplier` then
 * applies the stored choice on every platform — onboarding has no Firebase dependency of its own.
 */
class OnboardingViewModel(
    private val userDataRepository: UserDataRepository,
    platform: OnboardingPlatform,
) : BaseViewModel<OnboardingState, Nothing, OnboardingAction>(OnboardingState(platform = platform)) {

    override fun handleAction(action: OnboardingAction) {
        when (action) {
            OnboardingAction.Next -> updateState { copy(pageIndex = (pageIndex + 1).coerceAtMost(pages.lastIndex)) }
            OnboardingAction.Previous -> updateState { copy(pageIndex = (pageIndex - 1).coerceAtLeast(0)) }
            // Skip lands on the privacy page, never past it: the intro and permission pages are optional, the
            // choice is not. Continue / Not now on Before you start go to the same place.
            OnboardingAction.Skip, OnboardingAction.PermissionsDone -> updateState { copy(pageIndex = privacyIndex) }
            is OnboardingAction.PermissionChanged -> updateState {
                copy(permissions = permissions + (action.permission to action.status))
            }
            is OnboardingAction.SetAnalytics -> updateState { copy(analytics = action.granted) }
            is OnboardingAction.SetCrashReports -> updateState { copy(crashReports = action.granted) }
            OnboardingAction.AllowAll -> {
                if (state.saving) return
                updateState { copy(analytics = true, crashReports = true) }
                finish()
            }
            OnboardingAction.ContinueWithChoices -> finish()
            OnboardingAction.DismissSaveError -> updateState { copy(saveFailed = false) }
        }
    }

    private fun finish() {
        if (state.saving) return
        val analytics = state.analytics
        val crashReports = state.crashReports
        updateState { copy(saving = true, saveFailed = false) }
        viewModelScope.launch {
            val saved = runCatching {
                userDataRepository.setAnalyticsConsent(analytics)
                userDataRepository.setCrashReportingConsent(crashReports)
                userDataRepository.setFirstTimeState(false)
            }
            // On failure the officer stays on the privacy page; first run is NOT marked done, so a partial
            // write is never treated as a finished onboarding.
            updateState { copy(saving = false, saveFailed = saved.isFailure) }
        }
    }
}

/** Every onboarding page; [pagesFor] picks the platform's set and order. */
enum class OnboardingPage {
    /** Mobile 1 — "Work anywhere, even offline". */
    Offline,

    /** Mobile 2 — "Your day, planned". */
    Planned,

    /** Mobile 3 — "Capture on the spot". */
    Capture,

    /** Mobile 4 — "Only what your role needs"; its button reads Get started. */
    Role,

    /** Mobile 5 — "Before you start": location, camera, notifications. */
    Permissions,

    /** Desktop 1 — "Your branch at a glance". */
    DeskGlance,

    /** Desktop 2 — "Review and approve faster". */
    DeskApprove,

    /** Desktop 3 — "Works offline too", with the optional notifications row. */
    DeskOffline,

    /** Web 1 — "Open from any browser". */
    WebBrowser,

    /** Web 2 — "Your role, your tools". */
    WebRole,

    /** Web 3 — "In the field? Use the app", with store badges and the install QR code. */
    WebApp,

    /** The consent choices — always the last page, on every platform. */
    Privacy,
}

/** The pages [platform] shows, in order (ui.yaml#platform_page_sets). */
fun pagesFor(platform: OnboardingPlatform): List<OnboardingPage> = when (platform) {
    OnboardingPlatform.Mobile -> listOf(
        OnboardingPage.Offline,
        OnboardingPage.Planned,
        OnboardingPage.Capture,
        OnboardingPage.Role,
        OnboardingPage.Permissions,
        OnboardingPage.Privacy,
    )
    OnboardingPlatform.Desktop -> listOf(
        OnboardingPage.DeskGlance,
        OnboardingPage.DeskApprove,
        OnboardingPage.DeskOffline,
        OnboardingPage.Privacy,
    )
    OnboardingPlatform.Web -> listOf(
        OnboardingPage.WebBrowser,
        OnboardingPage.WebRole,
        OnboardingPage.WebApp,
        OnboardingPage.Privacy,
    )
}

/** The pages that close onboarding — reached through "Get started"; they carry their own buttons. */
private val ClosingPages = setOf(OnboardingPage.Permissions, OnboardingPage.Privacy)

/** A device permission onboarding asks for. */
enum class OnboardingPermission {
    /** Route and distance to each meeting. */
    Location,

    /** KYC photos and documents. */
    Camera,

    /** Approvals and sync. */
    Notifications,
}

/** The answer a permission row shows. */
enum class OnboardingPermissionStatus {
    /** Not asked yet on this device — the row offers Allow. */
    NotAsked,

    /** Allowed — the row shows a check. */
    Granted,

    /** Refused but askable again — the row says how to enable it later. */
    Denied,

    /** Refused for good — only the system settings can undo it, so the row offers Settings. */
    DeniedPermanently,
}

/** What the onboarding screen renders. */
data class OnboardingState(
    /** Which onboarding this build shows. */
    val platform: OnboardingPlatform = OnboardingPlatform.Mobile,
    /** Position in [pages]. */
    val pageIndex: Int = 0,
    /** Each permission row's answer; absent means not asked. */
    val permissions: Map<OnboardingPermission, OnboardingPermissionStatus> = emptyMap(),
    /** "Share usage analytics" — OFF until the officer turns it on or taps Allow. */
    val analytics: Boolean = false,
    /** "Send crash reports" — OFF until the officer turns it on or taps Allow. */
    val crashReports: Boolean = false,
    /** A finishing write is in flight; both finishing buttons are disabled. */
    val saving: Boolean = false,
    /** The last finishing write failed; the privacy page shows the error. */
    val saveFailed: Boolean = false,
) {
    /** The platform's page set. */
    val pages: List<OnboardingPage> get() = pagesFor(platform)

    /** The page on screen. */
    val page: OnboardingPage get() = pages[pageIndex.coerceIn(0, pages.lastIndex)]

    /** Where the privacy page sits — the last page on every platform. */
    val privacyIndex: Int get() = pages.lastIndex

    /** Whether this is the first page; system back there leaves the app without saving. */
    val isFirstPage: Boolean get() = pageIndex == 0

    /** The last intro page — its button reads "Get started" instead of "Next". */
    val isLastIntro: Boolean get() = page !in ClosingPages &&
        pageIndex < pages.lastIndex &&
        pages[pageIndex + 1] in ClosingPages

    /** Whether either switch is on — picks the secondary button's label. */
    val anyShared: Boolean get() = analytics || crashReports

    /** The answer [permission]'s row shows. */
    fun statusOf(permission: OnboardingPermission): OnboardingPermissionStatus =
        permissions[permission] ?: OnboardingPermissionStatus.NotAsked
}

/** Intents accepted by [OnboardingViewModel]. */
sealed interface OnboardingAction {
    /** Move to the next page. */
    data object Next : OnboardingAction

    /** Move to the previous page. */
    data object Previous : OnboardingAction

    /** Jump to the privacy page. */
    data object Skip : OnboardingAction

    /** Continue / Not now on Before you start — on to privacy, whatever the answers. */
    data object PermissionsDone : OnboardingAction

    /**
     * A permission row's answer changed (read on entry, after a dialog, or on return from settings).
     *
     * @property permission the row
     * @property status its new answer
     */
    data class PermissionChanged(
        val permission: OnboardingPermission,
        val status: OnboardingPermissionStatus,
    ) : OnboardingAction

    /**
     * Turn usage analytics on or off (in memory until a finishing action).
     *
     * @property granted the switch value
     */
    data class SetAnalytics(val granted: Boolean) : OnboardingAction

    /**
     * Turn crash reports on or off (in memory until a finishing action).
     *
     * @property granted the switch value
     */
    data class SetCrashReports(val granted: Boolean) : OnboardingAction

    /** "Allow and get started" — consent to both, save, finish onboarding. */
    data object AllowAll : OnboardingAction

    /** "Continue without sharing" / "Continue with my choices" — save the switches as shown, finish. */
    data object ContinueWithChoices : OnboardingAction

    /** Hide the save-failed message. */
    data object DismissSaveError : OnboardingAction
}
