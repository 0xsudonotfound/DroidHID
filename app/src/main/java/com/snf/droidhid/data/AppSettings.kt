package com.snf.droidhid.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import com.snf.droidhid.hid.HidConstants
import com.snf.droidhid.hid.KeyboardLanguage

val Context.dataStore by preferencesDataStore(name = "droidhid_settings")

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class AppLanguage(val code: String, val displayName: String) {
    TURKISH("tr", "Türkçe"),
    AZERBAIJANI("az", "Azərbaycan Dili"),
    ENGLISH("en", "English"),
    RUSSIAN("ru", "Русский"),
    SPANISH("es", "Español"),
    GERMAN("de", "Deutsch"),
    FRENCH("fr", "Français")
}

data class UserPreferences(
    val isOnboardingCompleted: Boolean = false,
    val appLanguage: AppLanguage = AppLanguage.TURKISH,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicMonet: Boolean = true,
    val customPrimaryColorHex: String? = null,
    val keyboardLanguage: KeyboardLanguage = KeyboardLanguage.TURKISH_Q,
    val mouseSensitivity: Float = 1.8f,
    val pointerAcceleration: Boolean = false,
    val invertedScroll: Boolean = false,
    val tapToClick: Boolean = true,
    val hapticFeedback: Boolean = true,
    val keepScreenOn: Boolean = true,
    val splitRatio: Float = 0.5f,
    val keyboardDevice: String = HidConstants.DEFAULT_KEYBOARD_DEVICE,
    val mouseDevice: String = HidConstants.DEFAULT_MOUSE_DEVICE
)

class SettingsRepository(private val context: Context) {

    companion object {
        private val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        private val KEY_APP_LANG = stringPreferencesKey("app_language")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_MONET = booleanPreferencesKey("use_monet")
        private val KEY_CUSTOM_COLOR = stringPreferencesKey("custom_color")
        private val KEY_KB_LANG = stringPreferencesKey("keyboard_language")
        private val KEY_MOUSE_SENSITIVITY = floatPreferencesKey("mouse_sensitivity")
        private val KEY_POINTER_ACCEL = booleanPreferencesKey("pointer_acceleration")
        private val KEY_INVERTED_SCROLL = booleanPreferencesKey("inverted_scroll")
        private val KEY_TAP_TO_CLICK = booleanPreferencesKey("tap_to_click")
        private val KEY_HAPTIC = booleanPreferencesKey("haptic_feedback")
        private val KEY_KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        private val KEY_SPLIT_RATIO = floatPreferencesKey("split_ratio")
        private val KEY_KB_DEV = stringPreferencesKey("keyboard_device")
        private val KEY_MS_DEV = stringPreferencesKey("mouse_device")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            isOnboardingCompleted = prefs[KEY_ONBOARDING_COMPLETED] ?: false,
            appLanguage = prefs[KEY_APP_LANG]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() } ?: AppLanguage.TURKISH,
            themeMode = ThemeMode.valueOf(prefs[KEY_THEME_MODE] ?: ThemeMode.SYSTEM.name),
            useDynamicMonet = prefs[KEY_MONET] ?: true,
            customPrimaryColorHex = prefs[KEY_CUSTOM_COLOR],
            keyboardLanguage = KeyboardLanguage.valueOf(prefs[KEY_KB_LANG] ?: KeyboardLanguage.TURKISH_Q.name),
            mouseSensitivity = prefs[KEY_MOUSE_SENSITIVITY] ?: 1.8f,
            pointerAcceleration = prefs[KEY_POINTER_ACCEL] ?: false,
            invertedScroll = prefs[KEY_INVERTED_SCROLL] ?: false,
            tapToClick = prefs[KEY_TAP_TO_CLICK] ?: true,
            hapticFeedback = prefs[KEY_HAPTIC] ?: true,
            keepScreenOn = prefs[KEY_KEEP_SCREEN_ON] ?: true,
            splitRatio = prefs[KEY_SPLIT_RATIO] ?: 0.5f,
            keyboardDevice = prefs[KEY_KB_DEV] ?: HidConstants.DEFAULT_KEYBOARD_DEVICE,
            mouseDevice = prefs[KEY_MS_DEV] ?: HidConstants.DEFAULT_MOUSE_DEVICE
        )
    }

    suspend fun setAppLanguage(lang: AppLanguage) {
        context.dataStore.edit { it[KEY_APP_LANG] = lang.name }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[KEY_ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun setDynamicMonet(enabled: Boolean) {
        context.dataStore.edit { it[KEY_MONET] = enabled }
    }

    suspend fun setCustomColor(colorHex: String?) {
        context.dataStore.edit {
            if (colorHex == null) {
                it.remove(KEY_CUSTOM_COLOR)
            } else {
                it[KEY_CUSTOM_COLOR] = colorHex
            }
        }
    }

    suspend fun setKeyboardLanguage(lang: KeyboardLanguage) {
        context.dataStore.edit { it[KEY_KB_LANG] = lang.name }
    }

    suspend fun setMouseSensitivity(sens: Float) {
        context.dataStore.edit { it[KEY_MOUSE_SENSITIVITY] = sens }
    }

    suspend fun setPointerAcceleration(enabled: Boolean) {
        context.dataStore.edit { it[KEY_POINTER_ACCEL] = enabled }
    }

    suspend fun setInvertedScroll(inverted: Boolean) {
        context.dataStore.edit { it[KEY_INVERTED_SCROLL] = inverted }
    }

    suspend fun setTapToClick(enabled: Boolean) {
        context.dataStore.edit { it[KEY_TAP_TO_CLICK] = enabled }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.dataStore.edit { it[KEY_HAPTIC] = enabled }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.dataStore.edit { it[KEY_KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setSplitRatio(ratio: Float) {
        context.dataStore.edit { it[KEY_SPLIT_RATIO] = ratio.coerceIn(0.2f, 0.8f) }
    }

    suspend fun setDevices(kb: String, ms: String) {
        context.dataStore.edit {
            it[KEY_KB_DEV] = kb
            it[KEY_MS_DEV] = ms
        }
    }
}
