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

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kpt.core.base.data.infra.NetworkMonitor
import kpt.core.base.store.infra.DraftInventory
import kpt.core.base.store.mutation.MutationResult
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.submit.SubmitOutboxStatus
import kpt.core.base.ui.viewmodel.BaseViewModel
import kpt.core.data.auth.AuthCommandRepository
import kpt.core.data.serverconfig.ServerConfigRepository
import kpt.core.data.serverconfig.SignInPrefill
import kpt.core.data.session.SessionRepository
import kpt.core.domain.validation.ServerConfigRules
import kpt.core.domain.validation.ValidationFailure
import kpt.core.domain.validation.ValidationResult
import kpt.core.model.utils.ConnectionTestResult
import kpt.core.model.utils.ServerConfig
import kpt.core.model.utils.ServerInstance
import kpt.core.model.utils.sameServerAs
import kpt.core.model.utils.serverConfigOf
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Server configuration (D2a, MIFOSAC-877): the server in use, the officer's own servers, and the published demo
 * instances with "Try as {role}".
 *
 * Choosing a server writes the app's runtime network config ([ServerConfigRepository.updateServerConfig]), which the
 * very next request follows. Three rules keep that safe:
 *  - a server is saved only after Test connection passed for exactly the values being saved (and plain http only
 *    after its warning is acknowledged);
 *  - signed in, switching first asks — the session belongs to the old server — and signs out keeping local data;
 *  - while changes wait to sync, the switch is refused and the officer is sent to Sync & Drafts. Nothing is lost
 *    unless they discard it on purpose.
 *
 * The demo list is the existing `serverInstances` store (network with a Room cache); the officer's servers are the
 * local `own_servers` table. Neither stores a credential.
 */
@OptIn(ExperimentalUuidApi::class)
class ServerConfigViewModel(
    private val repository: ServerConfigRepository,
    private val auth: AuthCommandRepository,
    session: SessionRepository,
    drafts: DraftInventory,
    networkMonitor: NetworkMonitor,
    private val prefill: SignInPrefill,
) : BaseViewModel<ServerConfigEdits, ServerConfigEvent, ServerConfigAction>(ServerConfigEdits()) {

    // `onStart(null)` so the `ui` combine produces immediately (as the former `stateIn(Eagerly, null)`
    // did) — without it the combine waits for the config/session streams and the form never renders.
    private val stored: Flow<ServerConfig?> = repository.serverConfigStream(viewModelScope).state
        .map { (it as? ScreenState.Content<ServerConfig>)?.data }
        .onStart { emit(null) }

    private val signedInAs: Flow<String?> = session.sessionStream(viewModelScope).state
        .map { state -> (state as? ScreenState.Content)?.data?.takeIf { it.isAuthenticated }?.username }
        .onStart { emit(null) }

    private val demoStream = repository.instancesStream(viewModelScope)

    private val own: StateFlow<List<ServerInstance>> =
        repository.ownServers.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val waiting: StateFlow<Int> = drafts.observeAll()
        .map { rows -> rows.count { it.status == SubmitOutboxStatus.PENDING } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val online: StateFlow<Boolean> = networkMonitor.isOnline

    /** Everything the screen renders. */
    val ui: StateFlow<ServerConfigUiState> = combine(
        combine(stateFlow, stored, signedInAs) { edits, inUse, user -> Triple(edits, inUse, user) },
        combine(
            demoStream.state.onStart { emit(ScreenState.Loading) },
            demoStream.freshness.map { it.lastSyncedAt }.onStart { emit(null) },
            own,
        ) { list, updated, mine -> Triple(list, updated, mine) },
        online,
    ) { (edits, inUse, user), (list, updated, mine), isOnline ->
        ServerConfigUiState(
            inUse = inUse,
            inUseName = inUse?.let { config -> (mine + list.dataOrEmpty()).nameOf(config) },
            signedInAs = user,
            own = mine,
            demo = list,
            demoUpdatedAt = updated,
            demoExpanded = edits.demoExpanded ?: mine.isEmpty(),
            isOffline = !isOnline,
            form = edits.form?.copy(online = isOnline),
            dialog = edits.dialog,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ServerConfigUiState())

    override fun handleAction(action: ServerConfigAction) {
        if (!handleList(action) && !handleForm(action) && !handleField(action)) handleDelete(action)
    }

    private fun handleField(action: ServerConfigAction): Boolean {
        when (action) {
            is ServerConfigAction.FormName -> editForm { copy(name = action.value) }
            is ServerConfigAction.FormAddress -> editForm { copy(address = action.value, httpAcknowledged = false) }
            is ServerConfigAction.FormTenant -> editForm { copy(tenant = action.value) }
            is ServerConfigAction.FormPort -> editForm { copy(port = action.value) }
            is ServerConfigAction.FormApiPath -> editForm { copy(apiPath = action.value) }
            else -> return false
        }
        return true
    }

    private fun handleList(action: ServerConfigAction): Boolean {
        when (action) {
            ServerConfigAction.ToggleDemo -> update { copy(demoExpanded = !ui.value.demoExpanded) }
            ServerConfigAction.RetryDemo -> demoStream.retry()
            is ServerConfigAction.Use -> findServer(action.id)?.let { use(it, offerAfter = null) }
            is ServerConfigAction.TryAs -> tryAs(action.instanceId, action.role)
            ServerConfigAction.ConfirmSwitch -> confirmSwitch()
            ServerConfigAction.DismissDialog -> update { copy(dialog = null, pendingSwitch = null) }
            ServerConfigAction.OpenSyncAndDrafts -> {
                update { copy(dialog = null, pendingSwitch = null) }
                sendEvent(ServerConfigEvent.OpenSyncAndDrafts)
            }
            else -> return false
        }
        return true
    }

    private fun handleForm(action: ServerConfigAction): Boolean {
        when (action) {
            ServerConfigAction.AddServer -> update { copy(form = ServerFormState()) }
            is ServerConfigAction.ViewDemo -> ui.value.demo.dataOrEmpty().firstOrNull { it.id == action.id }
                ?.let { instance -> update { copy(form = ServerFormState.fromDemo(instance)) } }
            is ServerConfigAction.EditServer -> own.value.firstOrNull { it.id == action.id }?.let { server ->
                update { copy(form = ServerFormState.editing(server)) }
            }
            ServerConfigAction.CloseForm -> update { copy(form = null) }
            ServerConfigAction.ToggleAdvanced -> update { copy(form = form?.copy(advanced = !form.advanced)) }
            ServerConfigAction.AcknowledgeHttp -> update { copy(form = form?.copy(httpAcknowledged = true)) }
            ServerConfigAction.TestConnection -> state.form?.let(::testConnection)
            ServerConfigAction.SaveServer -> state.form?.let(::saveServer)
            else -> return false
        }
        return true
    }

    private fun handleDelete(action: ServerConfigAction) {
        when (action) {
            is ServerConfigAction.RequestDelete -> own.value.firstOrNull { it.id == action.id }
                ?.takeIf { ui.value.canDelete(it) }
                ?.let { update { copy(dialog = ServerDialog.DeleteConfirm(it.id, it.name)) } }
            ServerConfigAction.ConfirmDelete -> confirmDelete()
            else -> Unit
        }
    }

    private fun update(change: ServerConfigEdits.() -> ServerConfigEdits) {
        mutableStateFlow.value = state.change()
    }

    // Any edit invalidates the last test: Save needs a pass for exactly the values being saved.
    private fun editForm(change: ServerFormState.() -> ServerFormState) =
        update { copy(form = form?.change()?.copy(result = null, testedFor = null)) }

    private fun findServer(id: String): ServerInstance? =
        (own.value + ui.value.demo.dataOrEmpty()).firstOrNull { it.id == id }

    private fun use(server: ServerInstance, offerAfter: String?) {
        if (!online.value) return
        val inUse = ui.value.inUse
        val user = ui.value.signedInAs
        when {
            // Use on the server already in use changes nothing; a demo login on it (offerAfter) is a change of user.
            inUse != null && inUse.sameServerAs(server.config) && user != null && offerAfter == null -> Unit
            user == null -> apply(server, offerAfter, signOut = false)
            waiting.value > 0 -> update { copy(dialog = ServerDialog.SwitchBlocked(waiting.value)) }
            else -> update {
                copy(
                    dialog = ServerDialog.SwitchConfirm(server.name),
                    pendingSwitch = PendingSwitch(server.id, offerAfter),
                )
            }
        }
    }

    private fun tryAs(instanceId: String, role: String) {
        val instance = ui.value.demo.dataOrEmpty().firstOrNull { it.id == instanceId } ?: return
        use(instance, offerAfter = role)
    }

    private fun confirmSwitch() {
        val pending = state.pendingSwitch ?: return
        update { copy(dialog = null, pendingSwitch = null) }
        findServer(pending.serverId)?.let { apply(it, pending.offerRole, signOut = true) }
    }

    private fun apply(server: ServerInstance, offerRole: String?, signOut: Boolean) {
        viewModelScope.launch {
            if (signOut) auth.signOut(clearLocalData = false)
            if (repository.updateServerConfig(server.config) is MutationResult.Failed) {
                sendEvent(ServerConfigEvent.SaveFailed)
                return@launch
            }
            val offered = offerRole?.let { role -> server.demoAccounts.firstOrNull { it.role == role } }
            if (offered != null) {
                prefill.offer(offered)
                sendEvent(ServerConfigEvent.ReturnToSignIn)
            } else {
                sendEvent(ServerConfigEvent.NowUsing(server.name))
            }
        }
    }

    private fun testConnection(form: ServerFormState) {
        val config = form.config()?.takeIf { form.copy(online = online.value).canTest } ?: return
        // Not the server being edited, nor the demo these details came from — testing those is the point.
        val others = own.value.filterNot { it.id == form.editingId } +
            ui.value.demo.dataOrEmpty().filterNot { it.id == form.demoId }
        if (others.any { it.config.sameServerAs(config) }) {
            update { copy(form = form.copy(result = ConnectionTestResult.Duplicate, testedFor = config)) }
        } else {
            update { copy(form = form.copy(testing = true, result = null)) }
            viewModelScope.launch {
                val result = repository.testConnection(config)
                update { copy(form = this.form?.copy(testing = false, result = result, testedFor = config)) }
            }
        }
    }

    private fun saveServer(form: ServerFormState) {
        val config = form.config()?.takeIf { form.canSave } ?: return
        val server = ServerInstance(
            id = form.editingId ?: Uuid.random().toString(),
            name = form.name.trim(),
            config = config,
            testedAtMs = Clock.System.now().toEpochMilliseconds(),
        )
        viewModelScope.launch {
            when (repository.saveOwnServer(server)) {
                is MutationResult.Failed -> sendEvent(ServerConfigEvent.SaveFailed)
                else -> update { copy(form = null) }
            }
        }
    }

    private fun confirmDelete() {
        val dialog = state.dialog as? ServerDialog.DeleteConfirm ?: return
        update { copy(dialog = null) }
        viewModelScope.launch { repository.deleteOwnServer(dialog.id) }
    }
}

private fun List<ServerInstance>.nameOf(config: ServerConfig): String? =
    firstOrNull { it.config.sameServerAs(config) }?.name

private fun <T> ScreenState<List<T>>.dataOrEmpty(): List<T> = (this as? ScreenState.Content<List<T>>)?.data.orEmpty()

/** What the officer has changed on this screen; the rest of [ServerConfigUiState] comes from the repositories. */
data class ServerConfigEdits(
    /** The officer's own choice for the demo section; null follows the default (open only with no own servers). */
    val demoExpanded: Boolean? = null,
    /** The Add / Edit server form, or null when closed. */
    val form: ServerFormState? = null,
    /** The dialog showing, if any. */
    val dialog: ServerDialog? = null,
    /** The switch waiting for the officer's confirmation. */
    val pendingSwitch: PendingSwitch? = null,
)

/**
 * A switch waiting for confirmation.
 *
 * @property serverId the server to switch to
 * @property offerRole for "Try as {role}", the role whose published sign-in to hand to sign-in afterwards
 */
data class PendingSwitch(val serverId: String, val offerRole: String?)

/** Everything the server configuration screen renders. */
data class ServerConfigUiState(
    /** The server requests go to now. */
    val inUse: ServerConfig? = null,
    /** Its name when it is a saved or demo server; null shows the host. */
    val inUseName: String? = null,
    /** Who is signed in, or null when nobody is. */
    val signedInAs: String? = null,
    /** The officer's own servers, oldest first. */
    val own: List<ServerInstance> = emptyList(),
    /** The published demo instances. */
    val demo: ScreenState<List<ServerInstance>> = ScreenState.Loading,
    /** When the demo list was last fetched. */
    val demoUpdatedAt: Instant? = null,
    /** Whether the demo section is open. */
    val demoExpanded: Boolean = true,
    /** No connection: testing and switching are disabled. */
    val isOffline: Boolean = false,
    /** The Add / Edit server form, or null. */
    val form: ServerFormState? = null,
    /** The dialog showing, if any. */
    val dialog: ServerDialog? = null,
) {
    /** True when [server] is the server requests go to now. */
    fun isInUse(server: ServerInstance): Boolean = inUse?.sameServerAs(server.config) == true

    /** The server in use cannot be deleted while signed in to it. */
    fun canDelete(server: ServerInstance): Boolean = !(isInUse(server) && signedInAs != null)
}

/** The Add / Edit server form (full screen on phones, a dialog from 600dp). */
data class ServerFormState(
    /** The server being edited, or null when adding. */
    val editingId: String? = null,
    /** The officer's label for the server. */
    val name: String = "",
    /** `https://host` (protocol + host). */
    val address: String = "https://",
    /** The Fineract tenant identifier. */
    val tenant: String = "",
    /** The port (Advanced). */
    val port: String = DEFAULT_PORT,
    /** The API path (Advanced). */
    val apiPath: String = DEFAULT_API_PATH,
    /** Whether the Advanced fields are shown. */
    val advanced: Boolean = false,
    /** The officer accepted that a plain-http server is not encrypted. */
    val httpAcknowledged: Boolean = false,
    /** A connection test is running. */
    val testing: Boolean = false,
    /** The last test's outcome for [testedFor]; null when untested since the last edit. */
    val result: ConnectionTestResult? = null,
    /** The values [result] was measured for. */
    val testedFor: ServerConfig? = null,
    /** Whether the device is online (set by the ViewModel). */
    val online: Boolean = true,
    /** The shared demo instance these details came from; saving keeps a copy as the officer's own server. */
    val fromDemo: String? = null,
    /** That demo instance's id, so its own details don't count as a duplicate. */
    val demoId: String? = null,
) {
    /** The server these fields describe, or null while the address is not an http(s) URL. */
    fun config(): ServerConfig? = serverConfigOf(address, tenant)?.let {
        it.copy(port = port.trim(), apiPath = apiPath.trim())
    }

    /** Each invalid field and why. */
    val failures: Map<ServerFormField, ValidationFailure?> get() = buildMap {
        if (name.isBlank() || name.trim().length > NAME_MAX) put(ServerFormField.Name, null)
        val parsed = config()
        if (parsed == null) {
            put(ServerFormField.Address, ValidationFailure.MalformedHostname)
        } else {
            invalid(ServerConfigRules.endpoint(parsed.endPoint))?.let { put(ServerFormField.Address, it) }
        }
        invalid(ServerConfigRules.tenant(tenant))?.let { put(ServerFormField.Tenant, it) }
        invalid(ServerConfigRules.port(port))?.let { put(ServerFormField.Port, it) }
        invalid(ServerConfigRules.apiPath(apiPath))?.let { put(ServerFormField.ApiPath, it) }
    }

    /** The address is plain http — allowed only after the warning is acknowledged. */
    val showsHttpWarning: Boolean get() = address.trim().startsWith("http://")

    /** Test connection can run. */
    val canTest: Boolean get() = online && !testing && failures.isEmpty()

    /** Save is offered only after a passing test for exactly these values. */
    val canSave: Boolean
        get() = !testing && failures.isEmpty() && result == ConnectionTestResult.Ok &&
            testedFor == config() && (!showsHttpWarning || httpAcknowledged)

    /** Fixtures and defaults. */
    companion object {
        /** The default HTTPS port. */
        const val DEFAULT_PORT = "443"

        /** Fineract's default API path. */
        const val DEFAULT_API_PATH = "/fineract-provider/api/v1/"

        /** The longest name the list shows on one line. */
        const val NAME_MAX = 40

        /** The Add form filled with a demo [instance]'s details, to see them or save an edited copy, untested. */
        fun fromDemo(instance: ServerInstance) = ServerFormState(
            name = instance.name,
            address = "${instance.config.protocol}${instance.config.endPoint}",
            tenant = instance.config.tenant,
            port = instance.config.port,
            apiPath = instance.config.apiPath,
            fromDemo = instance.name,
            demoId = instance.id,
        )

        /** The form filled with a saved [server], untested. */
        fun editing(server: ServerInstance) = ServerFormState(
            editingId = server.id,
            name = server.name,
            address = "${server.config.protocol}${server.config.endPoint}",
            tenant = server.config.tenant,
            port = server.config.port,
            apiPath = server.config.apiPath,
        )
    }
}

private fun invalid(result: ValidationResult): ValidationFailure? = (result as? ValidationResult.Invalid)?.failure

/** The form's fields, so a failure can be shown on its own field. */
enum class ServerFormField {
    /** The label. */
    Name,

    /** Protocol + host. */
    Address,

    /** The tenant. */
    Tenant,

    /** The port. */
    Port,

    /** The API path. */
    ApiPath,
}

/** The dialogs this screen shows. */
sealed interface ServerDialog {
    /**
     * Signed in and choosing another server: confirm signing out.
     *
     * @property target the server's name
     */
    data class SwitchConfirm(val target: String) : ServerDialog

    /**
     * Signed in with changes waiting to sync: the switch is refused.
     *
     * @property waiting how many changes wait
     */
    data class SwitchBlocked(val waiting: Int) : ServerDialog

    /**
     * Delete a saved server after naming it.
     *
     * @property id the server's id
     * @property name the server's name
     */
    data class DeleteConfirm(val id: String, val name: String) : ServerDialog
}

/** What the officer did on the server configuration screen. */
sealed interface ServerConfigAction {
    /** Open or close the demo instances section. */
    data object ToggleDemo : ServerConfigAction

    /** Fetch the demo instance list again. */
    data object RetryDemo : ServerConfigAction

    /**
     * Use a saved or demo server.
     *
     * @property id the server's id
     */
    data class Use(val id: String) : ServerConfigAction

    /**
     * Try a demo instance as one of its published roles.
     *
     * @property instanceId the demo instance
     * @property role the role to sign in as
     */
    data class TryAs(val instanceId: String, val role: String) : ServerConfigAction

    /** Confirm signing out to switch. */
    data object ConfirmSwitch : ServerConfigAction

    /** Close the dialog without changing anything. */
    data object DismissDialog : ServerConfigAction

    /** Leave for Sync & Drafts from the blocked-switch dialog. */
    data object OpenSyncAndDrafts : ServerConfigAction

    /** Open the Add server form. */
    data object AddServer : ServerConfigAction

    /**
     * A demo instance's row: its details in the Add form, to look at or save an edited copy as the officer's own.
     *
     * @property id the demo instance
     */
    data class ViewDemo(val id: String) : ServerConfigAction

    /**
     * Open the form filled with a saved server.
     *
     * @property id the server's id
     */
    data class EditServer(val id: String) : ServerConfigAction

    /** Close the form without saving. */
    data object CloseForm : ServerConfigAction

    /**
     * The name field changed.
     *
     * @property value the new text
     */
    data class FormName(val value: String) : ServerConfigAction

    /**
     * The address field changed.
     *
     * @property value the new text
     */
    data class FormAddress(val value: String) : ServerConfigAction

    /**
     * The tenant field changed.
     *
     * @property value the new text
     */
    data class FormTenant(val value: String) : ServerConfigAction

    /**
     * The port field changed.
     *
     * @property value the new text
     */
    data class FormPort(val value: String) : ServerConfigAction

    /**
     * The API path field changed.
     *
     * @property value the new text
     */
    data class FormApiPath(val value: String) : ServerConfigAction

    /** Show or hide the Advanced fields. */
    data object ToggleAdvanced : ServerConfigAction

    /** Accept the plain-http warning. */
    data object AcknowledgeHttp : ServerConfigAction

    /** Run Test connection. */
    data object TestConnection : ServerConfigAction

    /** Save the tested server. */
    data object SaveServer : ServerConfigAction

    /**
     * Ask to delete a saved server.
     *
     * @property id the server's id
     */
    data class RequestDelete(val id: String) : ServerConfigAction

    /** Delete the server named in the dialog. */
    data object ConfirmDelete : ServerConfigAction
}

/** One-off effects of the server configuration screen. */
sealed interface ServerConfigEvent {
    /** Go back to sign-in — its form now holds the chosen role's published sign-in. */
    data object ReturnToSignIn : ServerConfigEvent

    /** Open Sync & Drafts. */
    data object OpenSyncAndDrafts : ServerConfigEvent

    /**
     * Requests now go to this server.
     *
     * @property name the server's name
     */
    data class NowUsing(val name: String) : ServerConfigEvent

    /** A write failed; nothing changed. */
    data object SaveFailed : ServerConfigEvent
}
