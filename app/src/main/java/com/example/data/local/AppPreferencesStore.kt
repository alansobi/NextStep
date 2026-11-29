package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.nextStepDataStore: DataStore<Preferences> by preferencesDataStore(name = "nextstep_prefs")

data class AppPreferencesSnapshot(
    val isDeadlineBannerCollapsed: Boolean = false,
    val hasSeededDefaults: Boolean = false,
    val hasSeededAcademics: Boolean = false,
)

class AppPreferencesStore(private val context: Context) {

    private object Keys {
        val IS_DEADLINE_COLLAPSED = booleanPreferencesKey("is_deadline_collapsed")
        val HAS_SEEDED_DEFAULTS = booleanPreferencesKey("has_seeded_defaults")
        val HAS_SEEDED_ACADEMICS = booleanPreferencesKey("has_seeded_academics")
    }

    val snapshot: Flow<AppPreferencesSnapshot> = context.nextStepDataStore.data.map { prefs ->
        AppPreferencesSnapshot(
            isDeadlineBannerCollapsed = prefs[Keys.IS_DEADLINE_COLLAPSED] ?: false,
            hasSeededDefaults = prefs[Keys.HAS_SEEDED_DEFAULTS] ?: false,
            hasSeededAcademics = prefs[Keys.HAS_SEEDED_ACADEMICS] ?: false,
        )
    }

    suspend fun markDefaultsSeeded() {
        context.nextStepDataStore.edit { prefs ->
            prefs[Keys.HAS_SEEDED_DEFAULTS] = true
        }
    }

    suspend fun markAcademicsSeeded() {
        context.nextStepDataStore.edit { prefs ->
            prefs[Keys.HAS_SEEDED_ACADEMICS] = true
        }
    }

    suspend fun toggleDeadlineBannerCollapsed() {
        context.nextStepDataStore.edit { prefs ->
            val current = prefs[Keys.IS_DEADLINE_COLLAPSED] ?: false
            prefs[Keys.IS_DEADLINE_COLLAPSED] = !current
        }
    }
}
