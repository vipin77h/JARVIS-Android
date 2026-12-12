package com.vipin77h.jarvis.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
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
    val autoDetectLanguage: Boolean = true,
    val speakResponses: Boolean = true,
    val voiceSpeechRate: Float = 1.05f,
    val voicePitch: Float = 1.0f,
    val preferredTtsVoiceName: String = "",
    val voiceSoundFeedbackEnabled: Boolean = true,
    val liveInactivityTimeoutSec: Int = 20,
    val wakePhraseAssistEnabled: Boolean = false,
    val wakeWordEnabled: Boolean = false,
    val wakeWordSensitivity: Float = 0.65f,
    val wakeWordTemplateJson: String = "",
    val cloudAiConsentGranted: Boolean = false,
    val saveConversationsEnabled: Boolean = true,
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
        val AUTO_DETECT_LANGUAGE = booleanPreferencesKey("auto_detect_language")
        val SPEAK_RESPONSES = booleanPreferencesKey("speak_responses")
        val VOICE_SPEECH_RATE = floatPreferencesKey("voice_speech_rate")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val PREFERRED_TTS_VOICE = stringPreferencesKey("preferred_tts_voice")
        val VOICE_SOUND_FEEDBACK = booleanPreferencesKey("voice_sound_feedback")
        val LIVE_INACTIVITY_TIMEOUT_SEC = stringPreferencesKey("live_inactivity_timeout_sec")
        val WAKE_PHRASE = booleanPreferencesKey("wake_phrase_assist")
        val WAKE_WORD_ENABLED = booleanPreferencesKey("wake_word_enabled")
        val WAKE_WORD_SENSITIVITY = floatPreferencesKey("wake_word_sensitivity")
        val WAKE_WORD_TEMPLATE_JSON = stringPreferencesKey("wake_word_template_json")
        val CLOUD_AI_CONSENT = booleanPreferencesKey("cloud_ai_consent_granted")
        val SAVE_CONVERSATIONS = booleanPreferencesKey("save_conversations_enabled")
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
            autoDetectLanguage = prefs[Keys.AUTO_DETECT_LANGUAGE] ?: true,
            speakResponses = prefs[Keys.SPEAK_RESPONSES] ?: true,
            voiceSpeechRate = (prefs[Keys.VOICE_SPEECH_RATE] ?: 1.05f).coerceIn(0.75f, 1.45f),
            voicePitch = (prefs[Keys.VOICE_PITCH] ?: 1.0f).coerceIn(0.80f, 1.25f),
            preferredTtsVoiceName = prefs[Keys.PREFERRED_TTS_VOICE] ?: "",
            voiceSoundFeedbackEnabled = prefs[Keys.VOICE_SOUND_FEEDBACK] ?: true,
            liveInactivityTimeoutSec = (prefs[Keys.LIVE_INACTIVITY_TIMEOUT_SEC]?.toIntOrNull() ?: 20).coerceIn(10, 45),
            wakePhraseAssistEnabled = prefs[Keys.WAKE_PHRASE] ?: false,
            wakeWordEnabled = prefs[Keys.WAKE_WORD_ENABLED] ?: false,
            wakeWordSensitivity = (prefs[Keys.WAKE_WORD_SENSITIVITY] ?: 0.65f).coerceIn(0.35f, 0.95f),
            wakeWordTemplateJson = prefs[Keys.WAKE_WORD_TEMPLATE_JSON] ?: "",
            cloudAiConsentGranted = prefs[Keys.CLOUD_AI_CONSENT] ?: false,
            saveConversationsEnabled = prefs[Keys.SAVE_CONVERSATIONS] ?: true,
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

    suspend fun setAutoDetectLanguage(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.AUTO_DETECT_LANGUAGE] = enabled }
    }

    suspend fun setSpeakResponses(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.SPEAK_RESPONSES] = enabled }
    }

    suspend fun setVoiceSpeechRate(rate: Float) {
        context.jarvisDataStore.edit { it[Keys.VOICE_SPEECH_RATE] = rate.coerceIn(0.75f, 1.45f) }
    }

    suspend fun setVoicePitch(pitch: Float) {
        context.jarvisDataStore.edit { it[Keys.VOICE_PITCH] = pitch.coerceIn(0.80f, 1.25f) }
    }

    suspend fun setPreferredTtsVoiceName(voiceName: String) {
        context.jarvisDataStore.edit { it[Keys.PREFERRED_TTS_VOICE] = voiceName }
    }

    suspend fun setVoiceSoundFeedbackEnabled(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.VOICE_SOUND_FEEDBACK] = enabled }
    }

    suspend fun setLiveInactivityTimeoutSec(seconds: Int) {
        context.jarvisDataStore.edit { it[Keys.LIVE_INACTIVITY_TIMEOUT_SEC] = seconds.coerceIn(10, 45).toString() }
    }

    suspend fun setWakePhraseAssist(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.WAKE_PHRASE] = enabled }
    }

    suspend fun setWakeWordEnabled(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.WAKE_WORD_ENABLED] = enabled }
    }

    suspend fun setWakeWordSensitivity(value: Float) {
        context.jarvisDataStore.edit { it[Keys.WAKE_WORD_SENSITIVITY] = value.coerceIn(0.35f, 0.95f) }
    }

    suspend fun setWakeWordTemplateJson(json: String) {
        context.jarvisDataStore.edit { it[Keys.WAKE_WORD_TEMPLATE_JSON] = json }
    }

    suspend fun setCloudAiConsentGranted(granted: Boolean) {
        context.jarvisDataStore.edit { it[Keys.CLOUD_AI_CONSENT] = granted }
    }

    suspend fun setSaveConversationsEnabled(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.SAVE_CONVERSATIONS] = enabled }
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
