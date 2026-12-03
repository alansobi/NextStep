package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.ai.AiModelTier
import com.example.data.ai.AiProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.nextStepDataStore: DataStore<Preferences> by preferencesDataStore(name = "nextstep_prefs")

data class AppPreferencesSnapshot(
    val isDeadlineBannerCollapsed: Boolean = true,
    val hasSeededDefaults: Boolean = false,
    val hasSeededAcademics: Boolean = false,
    val hasSeededFitness: Boolean = false,
    val hasSeededVault: Boolean = false,
    val hasCleanedDuplicateSeeds: Boolean = false,
    val hasPurgedTestData: Boolean = false,
    val activeSplitId: Int = -1,
    val vaultPin: String = "1234",
    val lastAutoScheduledDateKey: String = "",
    val aiPreferencesNote: String = "",
    val activeAiProvider: AiProvider = AiProvider.GEMINI,
    val providerApiKeys: Map<AiProvider, String> = emptyMap(),
    val aiModelTier: AiModelTier = AiModelTier.FAST,
) {
    val activeApiKey: String
        get() = providerApiKeys[activeAiProvider].orEmpty()

    fun hasApiKeyFor(provider: AiProvider): Boolean =
        !providerApiKeys[provider].isNullOrBlank()
}

class AppPreferencesStore(private val context: Context) {

    private object Keys {
        val IS_CRITICAL_BANNER_EXPANDED = booleanPreferencesKey("is_critical_banner_expanded")
        val HAS_SEEDED_DEFAULTS = booleanPreferencesKey("has_seeded_defaults")
        val HAS_SEEDED_ACADEMICS = booleanPreferencesKey("has_seeded_academics")
        val HAS_SEEDED_FITNESS = booleanPreferencesKey("has_seeded_fitness")
        val HAS_SEEDED_VAULT = booleanPreferencesKey("has_seeded_vault")
        val HAS_CLEANED_DUPLICATE_SEEDS = booleanPreferencesKey("has_cleaned_duplicate_seeds")
        val HAS_PURGED_TEST_DATA = booleanPreferencesKey("has_purged_test_data")
        val ACTIVE_SPLIT_ID = intPreferencesKey("active_split_id")
        val VAULT_PIN = stringPreferencesKey("vault_pin")
        val LAST_AUTO_SCHEDULED_DATE_KEY = stringPreferencesKey("last_auto_scheduled_date_key")
        val AI_PREFERENCES_NOTE = stringPreferencesKey("ai_preferences_note")
        val ACTIVE_AI_PROVIDER = stringPreferencesKey("active_ai_provider")
        val USER_GEMINI_API_KEY = stringPreferencesKey("user_gemini_api_key")
        val USER_OPENAI_API_KEY = stringPreferencesKey("user_openai_api_key")
        val USER_OPENROUTER_API_KEY = stringPreferencesKey("user_openrouter_api_key")
        val USER_GROQ_API_KEY = stringPreferencesKey("user_groq_api_key")
        val USER_ANTHROPIC_API_KEY = stringPreferencesKey("user_anthropic_api_key")
        val AI_MODEL_TIER = stringPreferencesKey("ai_model_tier")

        fun keyFor(provider: AiProvider): Preferences.Key<String> = when (provider) {
            AiProvider.GEMINI -> USER_GEMINI_API_KEY
            AiProvider.OPENAI -> USER_OPENAI_API_KEY
            AiProvider.OPENROUTER -> USER_OPENROUTER_API_KEY
            AiProvider.GROQ -> USER_GROQ_API_KEY
            AiProvider.ANTHROPIC -> USER_ANTHROPIC_API_KEY
        }
    }

    val snapshot: Flow<AppPreferencesSnapshot> = context.nextStepDataStore.data.map { prefs ->
        val isExpanded = prefs[Keys.IS_CRITICAL_BANNER_EXPANDED] ?: false
        val keysMap = AiProvider.entries.associateWith { provider ->
            prefs[Keys.keyFor(provider)].orEmpty()
        }
        AppPreferencesSnapshot(
            isDeadlineBannerCollapsed = !isExpanded,
            hasSeededDefaults = prefs[Keys.HAS_SEEDED_DEFAULTS] ?: false,
            hasSeededAcademics = prefs[Keys.HAS_SEEDED_ACADEMICS] ?: false,
            hasSeededFitness = prefs[Keys.HAS_SEEDED_FITNESS] ?: false,
            hasSeededVault = prefs[Keys.HAS_SEEDED_VAULT] ?: false,
            hasCleanedDuplicateSeeds = prefs[Keys.HAS_CLEANED_DUPLICATE_SEEDS] ?: false,
            hasPurgedTestData = prefs[Keys.HAS_PURGED_TEST_DATA] ?: false,
            activeSplitId = prefs[Keys.ACTIVE_SPLIT_ID] ?: -1,
            vaultPin = prefs[Keys.VAULT_PIN] ?: "1234",
            lastAutoScheduledDateKey = prefs[Keys.LAST_AUTO_SCHEDULED_DATE_KEY] ?: "",
            aiPreferencesNote = prefs[Keys.AI_PREFERENCES_NOTE] ?: "",
            activeAiProvider = AiProvider.fromStorage(prefs[Keys.ACTIVE_AI_PROVIDER]),
            providerApiKeys = keysMap,
            aiModelTier = AiModelTier.fromStorage(prefs[Keys.AI_MODEL_TIER]),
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

    suspend fun markFitnessSeeded(defaultSplitId: Int) {
        context.nextStepDataStore.edit { prefs ->
            prefs[Keys.HAS_SEEDED_FITNESS] = true
            if ((prefs[Keys.ACTIVE_SPLIT_ID] ?: -1) <= 0 && defaultSplitId > 0) {
                prefs[Keys.ACTIVE_SPLIT_ID] = defaultSplitId
            }
        }
    }

    suspend fun markVaultSeeded() {
        context.nextStepDataStore.edit { prefs ->
            prefs[Keys.HAS_SEEDED_VAULT] = true
        }
    }

    suspend fun markDuplicateSeedsCleaned() {
        context.nextStepDataStore.edit { prefs ->
            prefs[Keys.HAS_CLEANED_DUPLICATE_SEEDS] = true
        }
    }

    suspend fun markTestDataPurged() {
        context.nextStepDataStore.edit { prefs ->
            prefs[Keys.HAS_PURGED_TEST_DATA] = true
        }
    }

    suspend fun clearActiveSplitSelection() {
        context.nextStepDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_SPLIT_ID] = -1
            prefs[Keys.LAST_AUTO_SCHEDULED_DATE_KEY] = ""
        }
    }

    suspend fun setActiveSplitId(splitId: Int) {
        context.nextStepDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_SPLIT_ID] = splitId
        }
    }

    suspend fun setActiveSplitForDate(splitId: Int, dateKey: String) {
        context.nextStepDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_SPLIT_ID] = splitId
            prefs[Keys.LAST_AUTO_SCHEDULED_DATE_KEY] = dateKey
        }
    }

    suspend fun setLastAutoScheduledDateKey(dateKey: String) {
        context.nextStepDataStore.edit { prefs ->
            prefs[Keys.LAST_AUTO_SCHEDULED_DATE_KEY] = dateKey
        }
    }

    suspend fun setVaultPin(pin: String) {
        if (pin.length == 4 && pin.all { it.isDigit() }) {
            context.nextStepDataStore.edit { prefs ->
                prefs[Keys.VAULT_PIN] = pin
            }
        }
    }

    suspend fun toggleDeadlineBannerCollapsed() {
        context.nextStepDataStore.edit { prefs ->
            val currentExpanded = prefs[Keys.IS_CRITICAL_BANNER_EXPANDED] ?: false
            prefs[Keys.IS_CRITICAL_BANNER_EXPANDED] = !currentExpanded
        }
    }

    suspend fun setAiPreferencesNote(note: String) {
        context.nextStepDataStore.edit { prefs ->
            prefs[Keys.AI_PREFERENCES_NOTE] = note.trim()
        }
    }

    suspend fun setAiSettings(
        activeProvider: AiProvider,
        providerKeys: Map<AiProvider, String>,
        modelTier: AiModelTier,
        note: String,
    ) {
        context.nextStepDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_AI_PROVIDER] = activeProvider.storageKey
            AiProvider.entries.forEach { provider ->
                prefs[Keys.keyFor(provider)] = providerKeys[provider]?.trim().orEmpty()
            }
            prefs[Keys.AI_MODEL_TIER] = modelTier.storageKey
            prefs[Keys.AI_PREFERENCES_NOTE] = note.trim()
        }
    }

    suspend fun restoreNonAiPreferences(
        vaultPin: String,
        activeSplitId: Int,
        isDeadlineBannerCollapsed: Boolean,
        lastAutoScheduledDateKey: String,
    ) {
        context.nextStepDataStore.edit { prefs ->
            prefs[Keys.VAULT_PIN] = if (vaultPin.length == 4 && vaultPin.all { it.isDigit() }) {
                vaultPin
            } else {
                "1234"
            }
            prefs[Keys.ACTIVE_SPLIT_ID] = activeSplitId
            prefs[Keys.IS_CRITICAL_BANNER_EXPANDED] = !isDeadlineBannerCollapsed
            prefs[Keys.LAST_AUTO_SCHEDULED_DATE_KEY] = lastAutoScheduledDateKey
            prefs[Keys.HAS_SEEDED_DEFAULTS] = true
            prefs[Keys.HAS_SEEDED_ACADEMICS] = true
            prefs[Keys.HAS_SEEDED_FITNESS] = true
            prefs[Keys.HAS_SEEDED_VAULT] = true
            prefs[Keys.HAS_CLEANED_DUPLICATE_SEEDS] = true
            prefs[Keys.HAS_PURGED_TEST_DATA] = true
        }
    }
}
