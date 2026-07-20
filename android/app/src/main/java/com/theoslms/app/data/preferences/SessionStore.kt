package com.theoslms.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.theoslms.app.core.model.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "theos_preferences")

class SessionStore(private val context: Context) {
    private object Keys {
        val userId = stringPreferencesKey("session_user_id")
        val theme = stringPreferencesKey("theme_mode")
        val accessToken = stringPreferencesKey("access_token")
        val refreshToken = stringPreferencesKey("refresh_token")
        val tenantId = stringPreferencesKey("tenant_id")
        val tenantSlug = stringPreferencesKey("tenant_slug")
        val onboardingDone = booleanPreferencesKey("onboarding_done")
    }

    val userId: Flow<String?> = context.dataStore.data.map { it[Keys.userId] }
    val themeMode: Flow<AppThemeMode> = context.dataStore.data.map {
        runCatching { AppThemeMode.valueOf(it[Keys.theme] ?: AppThemeMode.SYSTEM.name) }
            .getOrDefault(AppThemeMode.SYSTEM)
    }
    val onboardingDone: Flow<Boolean> = context.dataStore.data.map { it[Keys.onboardingDone] ?: false }
    val accessToken: Flow<String?> = context.dataStore.data.map { it[Keys.accessToken] }
    val refreshToken: Flow<String?> = context.dataStore.data.map { it[Keys.refreshToken] }
    val tenantId: Flow<String?> = context.dataStore.data.map { it[Keys.tenantId] }
    val tenantSlug: Flow<String?> = context.dataStore.data.map { it[Keys.tenantSlug] }

    suspend fun saveSession(userId: String) {
        context.dataStore.edit { it[Keys.userId] = userId }
    }

    suspend fun saveRemoteSession(
        userId: String,
        tenantId: String,
        tenantSlug: String,
        accessToken: String,
        refreshToken: String
    ) {
        context.dataStore.edit {
            it[Keys.userId] = userId
            it[Keys.tenantId] = tenantId
            it[Keys.tenantSlug] = tenantSlug
            it[Keys.accessToken] = accessToken
            it[Keys.refreshToken] = refreshToken
        }
    }

    suspend fun updateTokens(accessToken: String, refreshToken: String) {
        context.dataStore.edit {
            it[Keys.accessToken] = accessToken
            it[Keys.refreshToken] = refreshToken
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit {
            it.remove(Keys.userId)
            it.remove(Keys.accessToken)
            it.remove(Keys.refreshToken)
            it.remove(Keys.tenantId)
            it.remove(Keys.tenantSlug)
        }
    }

    suspend fun setTheme(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.theme] = mode.name }
    }

    suspend fun finishOnboarding() {
        context.dataStore.edit { it[Keys.onboardingDone] = true }
    }
}
