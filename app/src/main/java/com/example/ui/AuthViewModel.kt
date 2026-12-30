package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.MagicTvApplication
import com.example.data.local.IptvAccountEntity
import com.example.data.remote.RemoteServerGroup
import com.example.data.repository.LoginFailure
import com.example.data.repository.SyncResult
import com.example.data.repository.SyncStage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LoginTab {
    XTREAM,
    M3U
}

data class AuthFormState(
    val selectedTab: LoginTab = LoginTab.XTREAM,
    val profileName: String = "",
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val m3uUrl: String = "",
    val rememberCredentials: Boolean = true,
    val autoLogin: Boolean = true,
    val showPassword: Boolean = false,
    val useCustomServer: Boolean = false,
    val remoteServers: List<RemoteServerGroup> = emptyList(),
    val selectedServerIndex: Int = 0,
    val isAddingAccount: Boolean = false,
    val syncStage: SyncStage = SyncStage.Idle,
    val failure: LoginFailure? = null,
    val pendingDeleteAccount: IptvAccountEntity? = null
) {
    val isBusy: Boolean get() = syncStage != SyncStage.Idle
}

data class AccountsUiState(
    val accounts: List<IptvAccountEntity> = emptyList(),
    val activeAccount: IptvAccountEntity? = null,
    val form: AuthFormState = AuthFormState()
)

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as MagicTvApplication).container
    private val repository = container.iptvRepository
    private val remoteConfigRepository = container.remoteConfigRepository
    private val preferences = container.preferences
    private val formState = MutableStateFlow(AuthFormState())

    val uiState: StateFlow<AccountsUiState> = combine(
        repository.accountsFlow,
        repository.activeAccountFlow,
        formState
    ) { accounts, active, form ->
        AccountsUiState(
            accounts = accounts,
            activeAccount = active,
            form = form
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AccountsUiState()
    )

    init {
        refreshRemoteConfigSilently()
    }

    private fun refreshRemoteConfigSilently() {
        viewModelScope.launch {
            val config = remoteConfigRepository.loadConfig(forceRefresh = false)
            if (!config.isEmpty) {
                formState.update { current ->
                    val safeIndex = current.selectedServerIndex.coerceIn(0, (config.servers.size - 1).coerceAtLeast(0))
                    current.copy(remoteServers = config.servers, selectedServerIndex = safeIndex)
                }
            }
        }
    }

    fun selectTab(tab: LoginTab) {
        formState.update { it.copy(selectedTab = tab, failure = null) }
    }

    fun updateProfileName(value: String) {
        formState.update { it.copy(profileName = value, failure = null) }
    }

    fun updateServerUrl(value: String) {
        formState.update { it.copy(serverUrl = value, failure = null) }
    }

    fun updateUsername(value: String) {
        formState.update { it.copy(username = value, failure = null) }
    }

    fun updatePassword(value: String) {
        formState.update { it.copy(password = value, failure = null) }
    }

    fun updateM3uUrl(value: String) {
        formState.update { it.copy(m3uUrl = value, failure = null) }
    }

    fun togglePasswordVisibility() {
        formState.update { it.copy(showPassword = !it.showPassword) }
    }

    fun toggleCustomServer() {
        formState.update { it.copy(useCustomServer = !it.useCustomServer, failure = null) }
    }

    fun selectRemoteServer(index: Int) {
        formState.update { current ->
            if (index in current.remoteServers.indices) {
                current.copy(selectedServerIndex = index, failure = null)
            } else {
                current
            }
        }
    }

    fun setRememberCredentials(remember: Boolean) {
        formState.update { it.copy(rememberCredentials = remember) }
    }

    fun setAutoLogin(auto: Boolean) {
        formState.update { it.copy(autoLogin = auto) }
    }

    fun openAddAccountForm() {
        formState.update {
            it.copy(
                isAddingAccount = true,
                useCustomServer = false,
                failure = null,
                password = "",
                m3uUrl = "",
                profileName = "",
                username = "",
                serverUrl = ""
            )
        }
        refreshRemoteConfigSilently()
    }

    fun closeAddAccountForm() {
        formState.update { it.copy(isAddingAccount = false, failure = null) }
    }

    fun clearError() {
        formState.update { it.copy(failure = null) }
    }

    fun connectCurrentForm() {
        val current = formState.value
        if (current.isBusy) return

        viewModelScope.launch {
            formState.update { it.copy(failure = null, syncStage = SyncStage.Authenticating) }
            var resolvedGroupNameForSave = ""
            val result = when (current.selectedTab) {
                LoginTab.XTREAM -> {
                    if (current.useCustomServer) {
                        repository.connectAndSyncXtream(
                            profileName = current.profileName,
                            rawServerUrl = current.serverUrl,
                            rawUsername = current.username,
                            rawPassword = current.password,
                            rememberCredentials = current.rememberCredentials,
                            autoLogin = current.autoLogin,
                            onProgress = { stage -> formState.update { it.copy(syncStage = stage) } }
                        )
                    } else {
                        val trimmedUser = current.username.trim()
                        if (trimmedUser.isEmpty() || current.password.isEmpty()) {
                            SyncResult.Error(LoginFailure.EmptyCredentials)
                        } else {
                            val config = remoteConfigRepository.loadConfig(forceRefresh = true)
                            if (!config.isEmpty) {
                                val safeIndex = current.selectedServerIndex
                                    .coerceIn(0, (config.servers.size - 1).coerceAtLeast(0))
                                formState.update {
                                    it.copy(remoteServers = config.servers, selectedServerIndex = safeIndex)
                                }
                                val selectedGroup = config.servers.getOrNull(safeIndex)
                                resolvedGroupNameForSave = selectedGroup?.name.orEmpty()
                                val candidateHosts = if (config.servers.size > 1 && selectedGroup != null) {
                                    selectedGroup.hosts
                                } else {
                                    config.allHosts
                                }
                                val safeProfileName = current.profileName.trim()
                                    .ifBlank { selectedGroup?.name?.takeIf { it.isNotBlank() } ?: trimmedUser }
                                repository.connectAndSyncXtreamWithFailover(
                                    profileName = safeProfileName,
                                    candidateHosts = candidateHosts,
                                    rawUsername = trimmedUser,
                                    rawPassword = current.password,
                                    rememberCredentials = current.rememberCredentials,
                                    autoLogin = current.autoLogin,
                                    onProgress = { stage -> formState.update { it.copy(syncStage = stage) } }
                                )
                            } else {
                                SyncResult.Error(LoginFailure.RemoteConfigUnavailable)
                            }
                        }
                    }
                }
                LoginTab.M3U -> repository.connectAndSyncM3u(
                    profileName = current.profileName,
                    rawPlaylistUrl = current.m3uUrl,
                    autoLogin = current.autoLogin,
                    onProgress = { stage -> formState.update { it.copy(syncStage = stage) } }
                )
            }

            when (result) {
                is SyncResult.Success -> {
                    preferences.setAccountServerGroup(result.account.id, resolvedGroupNameForSave)
                    formState.update {
                        it.copy(
                            syncStage = SyncStage.Idle,
                            failure = null,
                            password = "",
                            m3uUrl = "",
                            isAddingAccount = false
                        )
                    }
                }
                is SyncResult.Error -> {
                    formState.update {
                        it.copy(
                            syncStage = SyncStage.Idle,
                            failure = result.failure
                        )
                    }
                }
            }
        }
    }

    fun importM3uFile(uri: android.net.Uri, sourceLabel: String) {
        val current = formState.value
        if (current.isBusy) return
        val appContext = getApplication<Application>()

        viewModelScope.launch {
            formState.update { it.copy(failure = null, syncStage = SyncStage.DownloadingPlaylist) }
            val result = repository.importLocalM3u(
                profileName = current.profileName,
                sourceLabel = sourceLabel,
                streamProvider = { appContext.contentResolver.openInputStream(uri) },
                autoLogin = current.autoLogin,
                onProgress = { stage -> formState.update { it.copy(syncStage = stage) } }
            )
            when (result) {
                is SyncResult.Success -> formState.update {
                    it.copy(syncStage = SyncStage.Idle, failure = null, isAddingAccount = false)
                }
                is SyncResult.Error -> formState.update {
                    it.copy(syncStage = SyncStage.Idle, failure = result.failure)
                }
            }
        }
    }

    fun resyncAccount(accountId: Long) {
        if (formState.value.isBusy) return
        viewModelScope.launch {
            formState.update { it.copy(failure = null, syncStage = SyncStage.Authenticating) }
            val result = repository.resyncAccount(
                accountId = accountId,
                fallbackHostsProvider = { account ->
                    val config = remoteConfigRepository.loadConfig(forceRefresh = true)
                    val savedGroup = preferences.getAccountServerGroup(account.id)
                    config.hostsForAccount(
                        savedServerUrl = account.serverUrl,
                        savedGroupName = savedGroup,
                        accountName = account.name
                    )
                },
                onProgress = { stage -> formState.update { it.copy(syncStage = stage) } }
            )
            when (result) {
                is SyncResult.Success -> {
                    formState.update { it.copy(syncStage = SyncStage.Idle, failure = null) }
                }
                is SyncResult.Error -> {
                    formState.update { it.copy(syncStage = SyncStage.Idle, failure = result.failure) }
                }
            }
        }
    }

    fun switchToAccount(accountId: Long) {
        viewModelScope.launch {
            repository.activateAccountLocally(accountId)
            formState.update { it.copy(isAddingAccount = false, failure = null) }
        }
    }

    fun toggleAccountAutoLogin(account: IptvAccountEntity) {
        viewModelScope.launch {
            repository.setAutoLogin(account.id, !account.autoLogin)
        }
    }

    fun requestDeleteAccount(account: IptvAccountEntity) {
        formState.update { it.copy(pendingDeleteAccount = account) }
    }

    fun cancelDeleteAccount() {
        formState.update { it.copy(pendingDeleteAccount = null) }
    }

    fun confirmDeleteAccount() {
        val target = formState.value.pendingDeleteAccount ?: return
        viewModelScope.launch {
            repository.deleteAccount(target.id)
            preferences.setAccountServerGroup(target.id, "")
            formState.update { it.copy(pendingDeleteAccount = null) }
        }
    }

    fun startDemoMode() {
        if (formState.value.isBusy) return
        viewModelScope.launch {
            formState.update { it.copy(failure = null, syncStage = SyncStage.SavingLibrary) }
            when (val result = repository.openDemoPreviewAccount()) {
                is SyncResult.Success -> formState.update {
                    it.copy(syncStage = SyncStage.Idle, failure = null, isAddingAccount = false)
                }
                is SyncResult.Error -> formState.update {
                    it.copy(syncStage = SyncStage.Idle, failure = result.failure)
                }
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOutActiveAccount()
            formState.update { it.copy(isAddingAccount = false, failure = null) }
        }
    }
}
