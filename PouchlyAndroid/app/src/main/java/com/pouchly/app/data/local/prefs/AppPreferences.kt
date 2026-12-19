package com.pouchly.app.data.local.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pouchly.app.core.config.AppConfig
import com.pouchly.app.domain.model.AppSettings
import com.pouchly.app.domain.model.AppThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = AppConfig.PREFS_NAME)

@Singleton
class AppPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val DEFAULT_MODEL = stringPreferencesKey("default_model")
        val LANGUAGE = stringPreferencesKey("language_code")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val COMPACT_SIDEBAR = booleanPreferencesKey("compact_sidebar")
        val SAVE_HISTORY = booleanPreferencesKey("save_history")
        val STREAMING = booleanPreferencesKey("streaming_enabled")
        val SHOW_TOKENS = booleanPreferencesKey("show_token_usage")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val themeName = prefs[Keys.THEME_MODE] ?: AppThemeMode.WARM_CHARCOAL.name
        val theme = runCatching { AppThemeMode.valueOf(themeName) }
            .getOrDefault(AppThemeMode.WARM_CHARCOAL)
        AppSettings(
            defaultModelName = prefs[Keys.DEFAULT_MODEL] ?: "Claude Sonnet 5.5",
            languageCode = prefs[Keys.LANGUAGE] ?: "id",
            themeMode = theme,
            compactSidebar = prefs[Keys.COMPACT_SIDEBAR] ?: false,
            saveHistory = prefs[Keys.SAVE_HISTORY] ?: true,
            streamingEnabled = prefs[Keys.STREAMING] ?: true,
            showTokenUsage = prefs[Keys.SHOW_TOKENS] ?: true,
            onboardingDone = prefs[Keys.ONBOARDING_DONE] ?: false
        )
    }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.dataStore.edit { prefs ->
            val currentTheme = runCatching {
                AppThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: AppThemeMode.WARM_CHARCOAL.name)
            }.getOrDefault(AppThemeMode.WARM_CHARCOAL)
            val current = AppSettings(
                defaultModelName = prefs[Keys.DEFAULT_MODEL] ?: "Claude Sonnet 5.5",
                languageCode = prefs[Keys.LANGUAGE] ?: "id",
                themeMode = currentTheme,
                compactSidebar = prefs[Keys.COMPACT_SIDEBAR] ?: false,
                saveHistory = prefs[Keys.SAVE_HISTORY] ?: true,
                streamingEnabled = prefs[Keys.STREAMING] ?: true,
                showTokenUsage = prefs[Keys.SHOW_TOKENS] ?: true,
                onboardingDone = prefs[Keys.ONBOARDING_DONE] ?: false
            )
            val updated = transform(current)
            prefs[Keys.DEFAULT_MODEL] = updated.defaultModelName
            prefs[Keys.LANGUAGE] = updated.languageCode
            prefs[Keys.THEME_MODE] = updated.themeMode.name
            prefs[Keys.COMPACT_SIDEBAR] = updated.compactSidebar
            prefs[Keys.SAVE_HISTORY] = updated.saveHistory
            prefs[Keys.STREAMING] = updated.streamingEnabled
            prefs[Keys.SHOW_TOKENS] = updated.showTokenUsage
            prefs[Keys.ONBOARDING_DONE] = updated.onboardingDone
        }
    }
}
