package com.jobdeck.app.core.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.combine

data class PrivacyPreferences(
    val allowProfileForAi: Boolean = false,
    val allowResumeForAi: Boolean = false,
)

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

@Singleton
class SettingsRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val darkThemeKey = booleanPreferencesKey("dark_theme")
    private val allowProfileForAiKey = booleanPreferencesKey("allow_profile_for_ai")
    private val allowResumeForAiKey = booleanPreferencesKey("allow_resume_for_ai")

    val darkTheme: Flow<Boolean> = context.settingsDataStore.data.map { preferences ->
        preferences[darkThemeKey] ?: false
    }

    val privacyPreferences: Flow<PrivacyPreferences> = combine(
        context.settingsDataStore.data.map { it[allowProfileForAiKey] ?: false },
        context.settingsDataStore.data.map { it[allowResumeForAiKey] ?: false },
    ) { allowProfile, allowResume ->
        PrivacyPreferences(allowProfile, allowResume)
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.settingsDataStore.edit { it[darkThemeKey] = enabled }
    }

    suspend fun setAllowProfileForAi(enabled: Boolean) {
        context.settingsDataStore.edit { it[allowProfileForAiKey] = enabled }
    }

    suspend fun setAllowResumeForAi(enabled: Boolean) {
        context.settingsDataStore.edit { it[allowResumeForAiKey] = enabled }
    }
}
