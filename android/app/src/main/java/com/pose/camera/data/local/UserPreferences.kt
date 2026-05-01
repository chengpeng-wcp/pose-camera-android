package com.pose.camera.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

@Singleton
class UserPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val TOKEN_KEY = stringPreferencesKey("jwt_token")
    private val USER_ID_KEY = stringPreferencesKey("user_id")
    private val IS_PREMIUM_KEY = booleanPreferencesKey("is_premium")
    private val LAST_SYNC_KEY = stringPreferencesKey("last_sync_at")

    val token: Flow<String?> = context.dataStore.data.map { it[TOKEN_KEY] }
    val userId: Flow<String?> = context.dataStore.data.map { it[USER_ID_KEY] }
    val isPremium: Flow<Boolean> = context.dataStore.data.map { it[IS_PREMIUM_KEY] ?: false }
    val lastSyncAt: Flow<String?> = context.dataStore.data.map { it[LAST_SYNC_KEY] }

    suspend fun saveAuthToken(token: String, userId: String) {
        context.dataStore.edit { prefs ->
            prefs[TOKEN_KEY] = token
            prefs[USER_ID_KEY] = userId
        }
    }

    suspend fun savePremiumStatus(isPremium: Boolean) {
        context.dataStore.edit { prefs -> prefs[IS_PREMIUM_KEY] = isPremium }
    }

    suspend fun saveLastSyncAt(syncedAt: String) {
        context.dataStore.edit { prefs -> prefs[LAST_SYNC_KEY] = syncedAt }
    }

    suspend fun clearAll() {
        context.dataStore.edit { it.clear() }
    }
}
