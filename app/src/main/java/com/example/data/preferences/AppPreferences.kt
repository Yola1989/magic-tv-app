package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.magicDataStore: DataStore<Preferences> by preferencesDataStore(name = "magic_tv_prefs")

enum class AppLanguage(val code: String, val isRtl: Boolean) {
    EN("en", false),
    FR("fr", false),
    AR("ar", true);

    companion object {
        fun fromCode(code: String?): AppLanguage = entries.firstOrNull { it.code == code } ?: EN
    }
}

enum class InterfaceMode(val key: String) {
    AUTO("auto"),
    MOBILE("mobile"),
    TV("tv");

    companion object {
        fun fromKey(key: String?): InterfaceMode = entries.firstOrNull { it.key == key } ?: AUTO
    }
}

enum class DefaultAspectPreference(val key: String) {
    FIT("FIT"),
    ZOOM("ZOOM"),
    FILL("FILL");

    companion object {
        fun fromKey(key: String?): DefaultAspectPreference =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: FIT
    }
}

enum class PreferredAudioLanguage(val code: String) {
    AUTO("auto"),
    AR("ar"),
    FR("fr"),
    EN("en");

    companion object {
        fun fromCode(code: String?): PreferredAudioLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: AUTO
    }
}

data class PlayerPreferences(
    val defaultAspectMode: DefaultAspectPreference = DefaultAspectPreference.FIT,
    val autoNextEpisode: Boolean = true,
    val subtitlesEnabledByDefault: Boolean = false,
    val preferredAudioLanguage: PreferredAudioLanguage = PreferredAudioLanguage.AUTO
)

class AppPreferences(private val context: Context) {
    private object Keys {
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val INTERFACE_MODE = stringPreferencesKey("interface_mode")
        val DEFAULT_ASPECT_MODE = stringPreferencesKey("default_aspect_mode")
        val AUTO_NEXT_EPISODE = booleanPreferencesKey("auto_next_episode")
        val SUBTITLES_DEFAULT_ON = booleanPreferencesKey("subtitles_default_on")
        val PREFERRED_AUDIO_LANG = stringPreferencesKey("preferred_audio_lang")
        val REMOTE_CONFIG_JSON = stringPreferencesKey("remote_config_json")
        val ACCOUNT_SERVER_GROUPS_JSON = stringPreferencesKey("account_server_groups_json")
    }

    val appLanguageFlow: Flow<AppLanguage> = context.magicDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE])
    }

    val interfaceModeFlow: Flow<InterfaceMode> = context.magicDataStore.data.map { prefs ->
        InterfaceMode.fromKey(prefs[Keys.INTERFACE_MODE])
    }

    val playerPreferencesFlow: Flow<PlayerPreferences> = context.magicDataStore.data.map { prefs ->
        PlayerPreferences(
            defaultAspectMode = DefaultAspectPreference.fromKey(prefs[Keys.DEFAULT_ASPECT_MODE]),
            autoNextEpisode = prefs[Keys.AUTO_NEXT_EPISODE] ?: true,
            subtitlesEnabledByDefault = prefs[Keys.SUBTITLES_DEFAULT_ON] ?: false,
            preferredAudioLanguage = PreferredAudioLanguage.fromCode(prefs[Keys.PREFERRED_AUDIO_LANG])
        )
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        context.magicDataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE] = language.code
        }
    }

    suspend fun setInterfaceMode(mode: InterfaceMode) {
        context.magicDataStore.edit { prefs ->
            prefs[Keys.INTERFACE_MODE] = mode.key
        }
    }

    suspend fun setDefaultAspectMode(mode: DefaultAspectPreference) {
        context.magicDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_ASPECT_MODE] = mode.key
        }
    }

    suspend fun setAutoNextEpisode(enabled: Boolean) {
        context.magicDataStore.edit { prefs ->
            prefs[Keys.AUTO_NEXT_EPISODE] = enabled
        }
    }

    suspend fun setSubtitlesEnabledByDefault(enabled: Boolean) {
        context.magicDataStore.edit { prefs ->
            prefs[Keys.SUBTITLES_DEFAULT_ON] = enabled
        }
    }

    suspend fun setPreferredAudioLanguage(language: PreferredAudioLanguage) {
        context.magicDataStore.edit { prefs ->
            prefs[Keys.PREFERRED_AUDIO_LANG] = language.code
        }
    }

    suspend fun getRemoteConfigJson(): String {
        return context.magicDataStore.data.first()[Keys.REMOTE_CONFIG_JSON].orEmpty()
    }

    suspend fun setRemoteConfigJson(rawJson: String) {
        context.magicDataStore.edit { prefs ->
            prefs[Keys.REMOTE_CONFIG_JSON] = rawJson
        }
    }

    suspend fun getAccountServerGroup(accountId: Long): String {
        val raw = context.magicDataStore.data.first()[Keys.ACCOUNT_SERVER_GROUPS_JSON].orEmpty()
        if (raw.isBlank()) return ""
        return runCatching {
            JSONObject(raw).optString(accountId.toString(), "")
        }.getOrDefault("")
    }

    suspend fun setAccountServerGroup(accountId: Long, groupName: String) {
        val cleanName = groupName.trim()
        context.magicDataStore.edit { prefs ->
            val current = prefs[Keys.ACCOUNT_SERVER_GROUPS_JSON].orEmpty()
            val obj = runCatching {
                if (current.isBlank()) JSONObject() else JSONObject(current)
            }.getOrDefault(JSONObject())
            if (cleanName.isEmpty()) {
                obj.remove(accountId.toString())
            } else {
                obj.put(accountId.toString(), cleanName)
            }
            prefs[Keys.ACCOUNT_SERVER_GROUPS_JSON] = obj.toString()
        }
    }
}
