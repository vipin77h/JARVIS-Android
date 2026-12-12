package com.vipin77h.jarvis.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.jarvisDataStore: DataStore<Preferences> by preferencesDataStore(name = "jarvis_settings")

data class JarvisSettingsState(
    val ownerName: String = "Vipin",
    val voiceLanguage: String = "en-IN",
    val speakResponses: Boolean = true,
    val wakePhraseAssistEnabled: Boolean = false,
    val biometricLockEnabled: Boolean = false,
    val backgroundMonitoringEnabled: Boolean = true,
    val briefingHour: Int = 7,
    val lastPortalSyncAt: Long = 0L,
    val lastPortalSyncStatus: String = "Never synced",
    val excludedNotificationPackages: Set<String> = emptySet(),
    val monitoredNotificationPackages: Set<String> = DEFAULT_MONITORED_PACKAGES
) {
    companion object {
        val DEFAULT_MONITORED_PACKAGES = setOf(
            "com.google.android.gm",
            "com.whatsapp",
            "com.google.android.apps.messaging",
            "com.android.mms",
            "com.google.android.calendar"
        )
    }
}

class JarvisPreferences(private val context: Context) {
    private object Keys {
        val OWNER_NAME = stringPreferencesKey("owner_name")
        val VOICE_LANGUAGE = stringPreferencesKey("voice_language")
        val SPEAK_RESPONSES = booleanPreferencesKey("speak_responses")
        val WAKE_PHRASE = booleanPreferencesKey("wake_phrase_assist")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
        val BG_MONITORING = booleanPreferencesKey("bg_monitoring")
        val BRIEFING_HOUR = stringPreferencesKey("briefing_hour")
        val LAST_SYNC_AT = longPreferencesKey("last_sync_at")
        val LAST_SYNC_STATUS = stringPreferencesKey("last_sync_status")
        val EXCLUDED_PACKAGES = stringSetPreferencesKey("excluded_packages")
        val MONITORED_PACKAGES = stringSetPreferencesKey("monitored_packages")
    }

    val settingsFlow: Flow<JarvisSettingsState> = context.jarvisDataStore.data.map { prefs ->
        JarvisSettingsState(
            ownerName = prefs[Keys.OWNER_NAME] ?: "Vipin",
            voiceLanguage = prefs[Keys.VOICE_LANGUAGE] ?: "en-IN",
            speakResponses = prefs[Keys.SPEAK_RESPONSES] ?: true,
            wakePhraseAssistEnabled = prefs[Keys.WAKE_PHRASE] ?: false,
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
            backgroundMonitoringEnabled = prefs[Keys.BG_MONITORING] ?: true,
            briefingHour = prefs[Keys.BRIEFING_HOUR]?.toIntOrNull() ?: 7,
            lastPortalSyncAt = prefs[Keys.LAST_SYNC_AT] ?: 0L,
            lastPortalSyncStatus = prefs[Keys.LAST_SYNC_STATUS] ?: "Not synced yet",
            excludedNotificationPackages = prefs[Keys.EXCLUDED_PACKAGES] ?: emptySet(),
            monitoredNotificationPackages = prefs[Keys.MONITORED_PACKAGES]
                ?: JarvisSettingsState.DEFAULT_MONITORED_PACKAGES
        )
    }

    suspend fun setVoiceLanguage(langTag: String) {
        context.jarvisDataStore.edit { it[Keys.VOICE_LANGUAGE] = langTag }
    }

    suspend fun setSpeakResponses(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.SPEAK_RESPONSES] = enabled }
    }

    suspend fun setWakePhraseAssist(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.WAKE_PHRASE] = enabled }
    }

    suspend fun setBiometricLock(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
    }

    suspend fun setBackgroundMonitoring(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.BG_MONITORING] = enabled }
    }

    suspend fun setBriefingHour(hour: Int) {
        context.jarvisDataStore.edit { it[Keys.BRIEFING_HOUR] = hour.coerceIn(0, 23).toString() }
    }

    suspend fun updateSyncMetadata(timestamp: Long, status: String) {
        context.jarvisDataStore.edit {
            it[Keys.LAST_SYNC_AT] = timestamp
            it[Keys.LAST_SYNC_STATUS] = status
        }
    }

    suspend fun toggleExcludedPackage(packageName: String, exclude: Boolean) {
        context.jarvisDataStore.edit { prefs ->
            val current = prefs[Keys.EXCLUDED_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            if (exclude) current.add(packageName) else current.remove(packageName)
            prefs[Keys.EXCLUDED_PACKAGES] = current
        }
    }
}
