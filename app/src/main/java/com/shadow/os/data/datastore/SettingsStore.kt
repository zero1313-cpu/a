package com.shadow.os.data.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("shadow_settings")

class SettingsStore(private val context: Context) {
    private object K {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val APP_LOCK = booleanPreferencesKey("app_lock")
        val VOICE_SPEED = stringPreferencesKey("voice_speed")
        val VOICE_PITCH = stringPreferencesKey("voice_pitch")
        val THEME = stringPreferencesKey("theme")
        val USER_NAME = stringPreferencesKey("user_name")
        val LANGUAGE = stringPreferencesKey("language")
        val LIGHTWEIGHT_MODE = booleanPreferencesKey("lightweight_mode")
        val CLIPBOARD_CONSENT = booleanPreferencesKey("clipboard_consent")
        val NOTIF_CONSENT = booleanPreferencesKey("notif_consent")
        val INFERENCE_THREADS = intPreferencesKey("inference_threads")
        val CONTEXT_LENGTH = intPreferencesKey("context_length")
    }

    val onboardingDone: Flow<Boolean> = context.dataStore.data.map { it[K.ONBOARDING_DONE] ?: false }
    val appLockEnabled: Flow<Boolean> = context.dataStore.data.map { it[K.APP_LOCK] ?: false }
    val voiceSpeed: Flow<Float> = context.dataStore.data.map { (it[K.VOICE_SPEED] ?: "1.0").toFloatOrNull() ?: 1.0f }
    val voicePitch: Flow<Float> = context.dataStore.data.map { (it[K.VOICE_PITCH] ?: "1.0").toFloatOrNull() ?: 1.0f }
    val userName: Flow<String> = context.dataStore.data.map { it[K.USER_NAME] ?: "" }
    val language: Flow<String> = context.dataStore.data.map { it[K.LANGUAGE] ?: "hinglish" }
    val lightweightMode: Flow<Boolean> = context.dataStore.data.map { it[K.LIGHTWEIGHT_MODE] ?: false }
    val clipboardConsent: Flow<Boolean> = context.dataStore.data.map { it[K.CLIPBOARD_CONSENT] ?: false }
    val notifConsent: Flow<Boolean> = context.dataStore.data.map { it[K.NOTIF_CONSENT] ?: false }
    val inferenceThreads: Flow<Int> = context.dataStore.data.map { it[K.INFERENCE_THREADS] ?: 4 }
    val contextLength: Flow<Int> = context.dataStore.data.map { it[K.CONTEXT_LENGTH] ?: 2048 }

    suspend fun setOnboardingDone(v: Boolean) = context.dataStore.edit { it[K.ONBOARDING_DONE] = v }
    suspend fun setAppLock(v: Boolean) = context.dataStore.edit { it[K.APP_LOCK] = v }
    suspend fun setVoiceSpeed(v: Float) = context.dataStore.edit { it[K.VOICE_SPEED] = v.toString() }
    suspend fun setVoicePitch(v: Float) = context.dataStore.edit { it[K.VOICE_PITCH] = v.toString() }
    suspend fun setUserName(v: String) = context.dataStore.edit { it[K.USER_NAME] = v }
    suspend fun setLanguage(v: String) = context.dataStore.edit { it[K.LANGUAGE] = v }
    suspend fun setLightweightMode(v: Boolean) = context.dataStore.edit { it[K.LIGHTWEIGHT_MODE] = v }
    suspend fun setClipboardConsent(v: Boolean) = context.dataStore.edit { it[K.CLIPBOARD_CONSENT] = v }
    suspend fun setNotifConsent(v: Boolean) = context.dataStore.edit { it[K.NOTIF_CONSENT] = v }
    suspend fun setInferenceThreads(v: Int) = context.dataStore.edit { it[K.INFERENCE_THREADS] = v }
    suspend fun setContextLength(v: Int) = context.dataStore.edit { it[K.CONTEXT_LENGTH] = v }
}
