package com.example.applogger

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class LoggerSettings(
    val isPaused: Boolean = false,
    val logScreenTransitions: Boolean = true,
    val ignoreSystemNoise: Boolean = false,
    val accessibilityConsentAccepted: Boolean = false,
    val usageConsentAccepted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM
)

class LoggerPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<LoggerSettings> = _settings.asStateFlow()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        _settings.value = readSettings()
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    private fun readSettings(): LoggerSettings {
        val themeName = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        val themeMode = runCatching { ThemeMode.valueOf(themeName ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM)
        return LoggerSettings(
            isPaused = prefs.getBoolean(KEY_IS_PAUSED, false),
            logScreenTransitions = prefs.getBoolean(KEY_LOG_SCREEN, true),
            ignoreSystemNoise = prefs.getBoolean(KEY_IGNORE_SYSTEM, false),
            accessibilityConsentAccepted = prefs.getBoolean(KEY_ACCESSIBILITY_CONSENT, false),
            usageConsentAccepted = prefs.getBoolean(KEY_USAGE_CONSENT, false),
            themeMode = themeMode
        )
    }

    fun setPaused(paused: Boolean) {
        prefs.edit().putBoolean(KEY_IS_PAUSED, paused).apply()
        _settings.value = readSettings()
    }

    fun setLogScreenTransitions(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LOG_SCREEN, enabled).apply()
        _settings.value = readSettings()
    }

    fun setIgnoreSystemNoise(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_IGNORE_SYSTEM, enabled).apply()
        _settings.value = readSettings()
    }

    fun setAccessibilityConsentAccepted(accepted: Boolean) {
        prefs.edit().putBoolean(KEY_ACCESSIBILITY_CONSENT, accepted).apply()
        _settings.value = readSettings()
    }

    fun setUsageConsentAccepted(accepted: Boolean) {
        prefs.edit().putBoolean(KEY_USAGE_CONSENT, accepted).apply()
        _settings.value = readSettings()
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _settings.value = readSettings()
    }

    fun getLastPackage(): String = prefs.getString(KEY_LAST_PACKAGE, "") ?: ""

    fun setLastPackage(pkg: String) {
        prefs.edit().putString(KEY_LAST_PACKAGE, pkg).apply()
    }

    fun clearLastPackage() {
        prefs.edit().remove(KEY_LAST_PACKAGE).apply()
    }

    fun snapshot(): LoggerSettings = readSettings()

    companion object {
        private const val PREFS_NAME = "applogger_prefs"
        private const val KEY_IS_PAUSED = "is_paused"
        private const val KEY_LOG_SCREEN = "log_screen_transitions"
        private const val KEY_IGNORE_SYSTEM = "ignore_system_noise"
        private const val KEY_ACCESSIBILITY_CONSENT = "accessibility_consent_accepted"
        private const val KEY_USAGE_CONSENT = "usage_consent_accepted"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_LAST_PACKAGE = "last_package"

        @Volatile
        private var instance: LoggerPreferences? = null

        fun getInstance(context: Context): LoggerPreferences {
            return instance ?: synchronized(this) {
                instance ?: LoggerPreferences(context.applicationContext).also { instance = it }
            }
        }
    }
}
