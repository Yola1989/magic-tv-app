package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
import com.example.MagicTvApplication
import com.example.core.device.DeviceProfile
import com.example.data.preferences.AppLanguage
import com.example.data.preferences.DefaultAspectPreference
import com.example.data.preferences.InterfaceMode
import com.example.data.preferences.PlayerPreferences
import com.example.data.preferences.PreferredAudioLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed interface ActiveOverlay {
    data object None : ActiveOverlay
    data object ConnectionGuide : ActiveOverlay
    data object AboutApp : ActiveOverlay
}

enum class SettingsNotice {
    IMAGE_CACHE_CLEARED,
    EPG_CACHE_CLEARED,
    CACHE_CLEAR_FAILED
}

data class MainUiState(
    val language: AppLanguage = AppLanguage.EN,
    val interfaceMode: InterfaceMode = InterfaceMode.AUTO,
    val playerPreferences: PlayerPreferences = PlayerPreferences(),
    val deviceProfile: DeviceProfile,
    val showSplash: Boolean = true,
    val activeOverlay: ActiveOverlay = ActiveOverlay.None,
    val cacheSizeBytes: Long = 0L,
    val isClearingCache: Boolean = false,
    val settingsNotice: SettingsNotice? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val container = (application as MagicTvApplication).container
    private val preferences = container.preferences
    private val epgDao = container.database.epgDao()
    private val deviceProfile = DeviceProfile.detect(application)

    private val showSplash = MutableStateFlow(true)
    private val activeOverlay = MutableStateFlow<ActiveOverlay>(ActiveOverlay.None)
    private val cacheSizeBytes = MutableStateFlow(0L)
    private val isClearingCache = MutableStateFlow(false)
    private val settingsNotice = MutableStateFlow<SettingsNotice?>(null)

    private data class LocalShellState(
        val showSplash: Boolean,
        val activeOverlay: ActiveOverlay,
        val cacheSizeBytes: Long,
        val isClearingCache: Boolean,
        val settingsNotice: SettingsNotice?
    )

    private val localShellState = combine(
        showSplash,
        activeOverlay,
        cacheSizeBytes,
        isClearingCache,
        settingsNotice
    ) { splash, overlay, cacheBytes, clearing, notice ->
        LocalShellState(splash, overlay, cacheBytes, clearing, notice)
    }

    val uiState: StateFlow<MainUiState> = combine(
        preferences.appLanguageFlow,
        preferences.interfaceModeFlow,
        preferences.playerPreferencesFlow,
        localShellState
    ) { language, mode, playerPrefs, local ->
        MainUiState(
            language = language,
            interfaceMode = mode,
            playerPreferences = playerPrefs,
            deviceProfile = deviceProfile,
            showSplash = local.showSplash,
            activeOverlay = local.activeOverlay,
            cacheSizeBytes = local.cacheSizeBytes,
            isClearingCache = local.isClearingCache,
            settingsNotice = local.settingsNotice
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(deviceProfile = deviceProfile)
    )

    init {
        refreshCacheSize()
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            preferences.setAppLanguage(language)
        }
    }

    fun setInterfaceMode(mode: InterfaceMode) {
        viewModelScope.launch {
            preferences.setInterfaceMode(mode)
        }
    }

    fun setDefaultAspectMode(mode: DefaultAspectPreference) {
        viewModelScope.launch {
            preferences.setDefaultAspectMode(mode)
        }
    }

    fun setAutoNextEpisode(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAutoNextEpisode(enabled)
        }
    }

    fun setSubtitlesEnabledByDefault(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setSubtitlesEnabledByDefault(enabled)
        }
    }

    fun setPreferredAudioLanguage(language: PreferredAudioLanguage) {
        viewModelScope.launch {
            preferences.setPreferredAudioLanguage(language)
        }
    }

    fun refreshCacheSize() {
        viewModelScope.launch(Dispatchers.IO) {
            cacheSizeBytes.value = computeDirectorySize(appContext.cacheDir)
        }
    }

    @OptIn(ExperimentalCoilApi::class)
    fun clearImageCache() {
        if (isClearingCache.value) return
        viewModelScope.launch {
            isClearingCache.value = true
            settingsNotice.value = null
            val ok = runCatching {
                withContext(Dispatchers.IO) {
                    val loader = appContext.imageLoader
                    loader.memoryCache?.clear()
                    loader.diskCache?.clear()
                    appContext.cacheDir.listFiles()?.forEach { child ->
                        child.deleteRecursively()
                    }
                    cacheSizeBytes.value = computeDirectorySize(appContext.cacheDir)
                }
            }.isSuccess
            isClearingCache.value = false
            settingsNotice.value = if (ok) SettingsNotice.IMAGE_CACHE_CLEARED else SettingsNotice.CACHE_CLEAR_FAILED
        }
    }

    fun clearEpgCache() {
        if (isClearingCache.value) return
        viewModelScope.launch {
            isClearingCache.value = true
            settingsNotice.value = null
            val ok = runCatching {
                withContext(Dispatchers.IO) {
                    epgDao.clearAllPrograms()
                }
            }.isSuccess
            isClearingCache.value = false
            settingsNotice.value = if (ok) SettingsNotice.EPG_CACHE_CLEARED else SettingsNotice.CACHE_CLEAR_FAILED
        }
    }

    fun dismissSettingsNotice() {
        settingsNotice.value = null
    }

    fun completeSplash() {
        showSplash.value = false
    }

    fun replaySplash() {
        activeOverlay.value = ActiveOverlay.None
        showSplash.value = true
    }

    fun openConnectionGuide() {
        activeOverlay.value = ActiveOverlay.ConnectionGuide
    }

    fun openAboutApp() {
        activeOverlay.value = ActiveOverlay.AboutApp
    }

    fun dismissOverlay() {
        activeOverlay.value = ActiveOverlay.None
    }

    private fun computeDirectorySize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        var total = 0L
        dir.walkTopDown().forEach { file ->
            if (file.isFile) total += file.length()
        }
        return total
    }
}
