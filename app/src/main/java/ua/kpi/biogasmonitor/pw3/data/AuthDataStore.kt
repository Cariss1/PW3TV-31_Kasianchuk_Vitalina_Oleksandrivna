package ua.kpi.biogasmonitor.pw3.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.authDataStore by preferencesDataStore(name = "biogas_auth_prefs")

/**
 * Локальне сховище для токена автентифікації, ролі та часу життя сесії (ПЗ №11).
 */
class AuthDataStore(private val context: Context) {

    private val dataStore = context.authDataStore

    companion object {
        private val KEY_TOKEN = stringPreferencesKey("token")
        private val KEY_ROLE = stringPreferencesKey("role")
        private val KEY_EXPIRES_AT = longPreferencesKey("expires_at")
    }

    val tokenFlow: Flow<String?> = dataStore.data.map { it[KEY_TOKEN] }
    val roleFlow: Flow<String?> = dataStore.data.map { it[KEY_ROLE] }
    val expiresAtFlow: Flow<Long> = dataStore.data.map { it[KEY_EXPIRES_AT] ?: 0L }

    suspend fun saveSession(token: String, role: String, expiresAt: Long) {
        dataStore.edit { prefs ->
            prefs[KEY_TOKEN] = token
            prefs[KEY_ROLE] = role
            prefs[KEY_EXPIRES_AT] = expiresAt
        }
    }

    suspend fun clearSession() {
        dataStore.edit { prefs ->
            prefs.remove(KEY_TOKEN)
            prefs.remove(KEY_ROLE)
            prefs.remove(KEY_EXPIRES_AT)
        }
    }
}