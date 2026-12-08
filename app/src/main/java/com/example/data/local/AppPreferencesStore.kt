package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.ai.AiModelTier
import com.example.data.ai.AiProvider
import com.example.util.AcademicFormatters
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.nextStepDataStore: DataStore<Preferences> by preferencesDataStore(name = "nextstep_prefs")
private val Context.nextStepSecureKeysDataStore: DataStore<Preferences> by preferencesDataStore(name = "nextstep_secure_keys")

const val CURRENT_PRIVACY_POLICY_VERSION = 1

data class AppPreferencesSnapshot(
    val isDeadlineBannerCollapsed: Boolean = true,
    val isWaterTrackerEnabled: Boolean = false,
    val hasSeededDefaults: Boolean = false,
    val hasSeededAcademics: Boolean = false,
    val hasSeededFitness: Boolean = false,
    val hasSeededVault: Boolean = false,
    val hasCleanedDuplicateSeeds: Boolean = false,
    val hasPurgedTestData: Boolean = false,
    val hasClearedPrebuiltWishlistTags: Boolean = false,
    val wishlistTags: List<String> = emptyList(),
    val activeSplitId: Int = -1,
    val lastAutoScheduledDateKey: String = "",
    val aiPreferencesNote: String = "",
    val activeAiProvider: AiProvider = AiProvider.GEMINI,
    val providerApiKeys: Map<AiProvider, String> = emptyMap(),
    val aiModelTier: AiModelTier = AiModelTier.FAST,
    val acceptedPrivacyPolicyVersion: Int = 0,
    val privacyPolicyAcceptedAtEpochMs: Long = 0L,
    val hasAcceptedAiDataDisclosure: Boolean = false,
) {
    val activeApiKey: String
        get() = providerApiKeys[activeAiProvider].orEmpty()

    val hasAcceptedPrivacyPolicy: Boolean
        get() = acceptedPrivacyPolicyVersion >= CURRENT_PRIVACY_POLICY_VERSION

    fun hasApiKeyFor(provider: AiProvider): Boolean =
        !providerApiKeys[provider].isNullOrBlank()
}

class AppPreferencesStore(
    private val context: Context,
    private val apiKeyProtector: ApiKeyProtector = ApiKeyProtector(),
) {

    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val IS_CRITICAL_BANNER_EXPANDED = booleanPreferencesKey("is_critical_banner_expanded")
        val IS_WATER_TRACKER_ENABLED = booleanPreferencesKey("is_water_tracker_enabled")
        val HAS_SEEDED_DEFAULTS = booleanPreferencesKey("has_seeded_defaults")
        val HAS_SEEDED_ACADEMICS = booleanPreferencesKey("has_seeded_academics")
        val HAS_SEEDED_FITNESS = booleanPreferencesKey("has_seeded_fitness")
        val HAS_SEEDED_VAULT = booleanPreferencesKey("has_seeded_vault")
        val HAS_CLEANED_DUPLICATE_SEEDS = booleanPreferencesKey("has_cleaned_duplicate_seeds")
        val HAS_PURGED_TEST_DATA = booleanPreferencesKey("has_purged_test_data")
        val HAS_CLEARED_PREBUILT_WISHLIST_TAGS = booleanPreferencesKey("has_cleared_prebuilt_wishlist_tags")
        val WISHLIST_TAGS_JSON = stringPreferencesKey("wishlist_tags_json")
        val ACTIVE_SPLIT_ID = intPreferencesKey("active_split_id")
        val LAST_AUTO_SCHEDULED_DATE_KEY = stringPreferencesKey("last_auto_scheduled_date_key")
        val AI_PREFERENCES_NOTE = stringPreferencesKey("ai_preferences_note")
        val ACTIVE_AI_PROVIDER = stringPreferencesKey("active_ai_provider")
        val USER_GEMINI_API_KEY = stringPreferencesKey("user_gemini_api_key")
        val USER_OPENAI_API_KEY = stringPreferencesKey("user_openai_api_key")
        val USER_OPENROUTER_API_KEY = stringPreferencesKey("user_openrouter_api_key")
        val USER_GROQ_API_KEY = stringPreferencesKey("user_groq_api_key")
        val USER_ANTHROPIC_API_KEY = stringPreferencesKey("user_anthropic_api_key")
        val AI_MODEL_TIER = stringPreferencesKey("ai_model_tier")
        val ACCEPTED_PRIVACY_POLICY_VERSION = intPreferencesKey("accepted_privacy_policy_version")
        val PRIVACY_POLICY_ACCEPTED_AT_MS = longPreferencesKey("privacy_policy_accepted_at_ms")
        val HAS_ACCEPTED_AI_DATA_DISCLOSURE = booleanPreferencesKey("has_accepted_ai_data_disclosure")

        fun keyFor(provider: AiProvider): Preferences.Key<String> = when (provider) {
            AiProvider.GEMINI -> USER_GEMINI_API_KEY
            AiProvider.OPENAI -> USER_OPENAI_API_KEY
            AiProvider.OPENROUTER -> USER_OPENROUTER_API_KEY
            AiProvider.GROQ -> USER_GROQ_API_KEY
            AiProvider.ANTHROPIC -> USER_ANTHROPIC_API_KEY
        }
    }

    val snapshot: Flow<AppPreferencesSnapshot> = combine(
        context.nextStepDataStore.data,
        context.nextStepSecureKeysDataStore.data,
    ) { prefs, securePrefs ->
        val isExpanded = prefs[Keys.IS_CRITICAL_BANNER_EXPANDED] ?: false
        val keysMap = AiProvider.entries.associateWith { provider ->
            val prefKey = Keys.keyFor(provider)
            val secureRaw = securePrefs[prefKey].orEmpty()
            val legacyRaw = prefs[prefKey].orEmpty()
            when {
                secureRaw.isNotBlank() -> apiKeyProtector.decrypt(secureRaw)
                legacyRaw.isNotBlank() -> apiKeyProtector.decrypt(legacyRaw)
                else -> ""
            }
        }
        AppPreferencesSnapshot(
            isDeadlineBannerCollapsed = !isExpanded,
            isWaterTrackerEnabled = prefs[Keys.IS_WATER_TRACKER_ENABLED] ?: false,
            hasSeededDefaults = prefs[Keys.HAS_SEEDED_DEFAULTS] ?: false,
            hasSeededAcademics = prefs[Keys.HAS_SEEDED_ACADEMICS] ?: false,
            hasSeededFitness = prefs[Keys.HAS_SEEDED_FITNESS] ?: false,
            hasSeededVault = prefs[Keys.HAS_SEEDED_VAULT] ?: false,
            hasCleanedDuplicateSeeds = prefs[Keys.HAS_CLEANED_DUPLICATE_SEEDS] ?: false,
            hasPurgedTestData = prefs[Keys.HAS_PURGED_TEST_DATA] ?: false,
            hasClearedPrebuiltWishlistTags = prefs[Keys.HAS_CLEARED_PREBUILT_WISHLIST_TAGS] ?: false,
            wishlistTags = decodeTags(prefs[Keys.WISHLIST_TAGS_JSON]),
            activeSplitId = prefs[Keys.ACTIVE_SPLIT_ID] ?: -1,
            lastAutoScheduledDateKey = prefs[Keys.LAST_AUTO_SCHEDULED_DATE_KEY] ?: "",
            aiPreferencesNote = prefs[Keys.AI_PREFERENCES_NOTE] ?: "",
            activeAiProvider = AiProvider.fromStorage(prefs[Keys.ACTIVE_AI_PROVIDER]),
            providerApiKeys = keysMap,
            aiModelTier = AiModelTier.fromStorage(prefs[Keys.AI_MODEL_TIER]),
            acceptedPrivacyPolicyVersion = prefs[Keys.ACCEPTED_PRIVACY_POLICY_VERSION] ?: 0,
            privacyPolicyAcceptedAtEpochMs = prefs[Keys.PRIVACY_POLICY_ACCEPTED_AT_MS] ?: 0L,
            hasAcceptedAiDataDisclosure = prefs[Keys.HAS_ACCEPTED_AI_DATA_DISCLOSURE] ?: false,
        )
    }

    suspend fun migrateLegacyApiKeysIfNeeded() {
        val legacyPrefs = context.nextStepDataStore.data.first()
        val hasLegacyKeys = AiProvider.entries.any { provider ->
            !legacyPrefs[Keys.keyFor(provider)].isNullOrBlank()
        }
        val securePrefs = context.nextStepSecureKeysDataStore.data.first()
        val hasUnencryptedSecureKeys = AiProvider.entries.any { provider ->
            val raw = securePrefs[Keys.keyFor(provider)].orEmpty()
            raw.isNotBlank() && !apiKeyProtector.isEncryptedPayload(raw)
        }
        if (!hasLegacyKeys && !hasUnencryptedSecureKeys) return

        context.nextStepSecureKeysDataStore.edit { secureMutable ->
            AiProvider.entries.forEach { provider ->
                val prefKey = Keys.keyFor(provider)
                val existingSecure = secureMutable[prefKey].orEmpty()
                if (existingSecure.isNotBlank()) {
                    if (!apiKeyProtector.isEncryptedPayload(existingSecure)) {
                        val plain = apiKeyProtector.decrypt(existingSecure)
                        secureMutable[prefKey] = if (plain.isNotBlank()) apiKeyProtector.encrypt(plain) else ""
                    }
                } else {
                    val legacyRaw = legacyPrefs[prefKey].orEmpty()
                    val plain = apiKeyProtector.decrypt(legacyRaw)
                    if (plain.isNotBlank()) {
                        secureMutable[prefKey] = apiKeyProtector.encrypt(plain)
                    }
                }
            }
        }

        if (hasLegacyKeys) {
            context.nextStepDataStore.edit { prefs ->
                AiProvider.entries.forEach { provider ->
                    prefs.remove(Keys.keyFor(provider))
                }
            }
        }
    }

    suspend fun acceptPrivacyPolicy(acceptedAtEpochMs: Long = System.currentTimeMillis()) {
        context.nextStepDataStore.edit { prefs ->
            prefs[Keys.ACCEPTED_PRIVACY_POLICY_VERSION] = CURRENT_PRIVACY_POLICY_VERSION
            prefs[Keys.PRIVACY_POLICY_ACCEPTED_AT_MS] = acceptedAtEpochMs
        }
    }

    suspend fun acceptAiDataDisclosure() {
        context.nextStepDataStore.edit { prefs ->
            prefs[Keys.HAS_ACCEPTED_AI_DATA_DISCLOSURE] = true
        }
    }

    suspend fun clearAllApiKeys() {
        context.nextStepSecureKeysDataStore.edit { securePrefs ->
            AiProvider.entries.forEach { provider ->
                securePrefs.remove(Keys.keyFor(provider))
            }
        }
        context.nextStepDataStore.edit { prefs ->
            AiProvider.entries.forEach { provider ->
                prefs.remove(Keys.keyFor(provider))
            }
        }
    }

    suspend fun eraseAllLocalData() {
        context.nextStepSecureKeysDataStore.edit { it.clear() }
        context.nextStepDataStore.edit { it.clear() }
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

    suspend fun markPrebuiltWishlistTagsCleared() {
        context.nextStepDataStore.edit { prefs ->
            prefs[Keys.HAS_CLEARED_PREBUILT_WISHLIST_TAGS] = true
        }
    }

    suspend fun addWishlistTag(rawTag: String): String {
        val clean = AcademicFormatters.sanitizeWishlistTag(rawTag)
        if (clean.isEmpty()) return ""
        var canonical = clean
        context.nextStepDataStore.edit { prefs ->
            val existing = decodeTags(prefs[Keys.WISHLIST_TAGS_JSON]).toMutableList()
            val match = existing.firstOrNull { it.equals(clean, ignoreCase = true) }
            if (match != null) {
                canonical = match
            } else {
                existing.add(clean)
                prefs[Keys.WISHLIST_TAGS_JSON] = json.encodeToString(existing)
            }
        }
        return canonical
    }

    suspend fun removeWishlistTag(tag: String) {
        val clean = AcademicFormatters.sanitizeWishlistTag(tag)
        if (clean.isEmpty()) return
        context.nextStepDataStore.edit { prefs ->
            val updated = decodeTags(prefs[Keys.WISHLIST_TAGS_JSON])
                .filterNot { it.equals(clean, ignoreCase = true) }
            prefs[Keys.WISHLIST_TAGS_JSON] = json.encodeToString(updated)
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
        context.nextStepSecureKeysDataStore.edit { securePrefs ->
            AiProvider.entries.forEach { provider ->
                val prefKey = Keys.keyFor(provider)
                val cleanKey = providerKeys[provider]?.trim().orEmpty()
                if (cleanKey.isNotEmpty()) {
                    securePrefs[prefKey] = apiKeyProtector.encrypt(cleanKey)
                } else {
                    securePrefs.remove(prefKey)
                }
            }
        }
        context.nextStepDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_AI_PROVIDER] = activeProvider.storageKey
            prefs[Keys.AI_MODEL_TIER] = modelTier.storageKey
            prefs[Keys.AI_PREFERENCES_NOTE] = note.trim()
            AiProvider.entries.forEach { provider ->
                prefs.remove(Keys.keyFor(provider))
            }
        }
    }

    suspend fun setWaterTrackerEnabled(enabled: Boolean) {
        context.nextStepDataStore.edit { prefs ->
            prefs[Keys.IS_WATER_TRACKER_ENABLED] = enabled
        }
    }

    suspend fun restoreNonAiPreferences(
        activeSplitId: Int,
        isDeadlineBannerCollapsed: Boolean,
        isWaterTrackerEnabled: Boolean,
        lastAutoScheduledDateKey: String,
        wishlistTags: List<String> = emptyList(),
    ) {
        val sanitizedTags = sanitizeTagList(wishlistTags)
        context.nextStepDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_SPLIT_ID] = activeSplitId
            prefs[Keys.IS_CRITICAL_BANNER_EXPANDED] = !isDeadlineBannerCollapsed
            prefs[Keys.IS_WATER_TRACKER_ENABLED] = isWaterTrackerEnabled
            prefs[Keys.LAST_AUTO_SCHEDULED_DATE_KEY] = lastAutoScheduledDateKey
            prefs[Keys.WISHLIST_TAGS_JSON] = json.encodeToString(sanitizedTags)
            prefs[Keys.HAS_CLEARED_PREBUILT_WISHLIST_TAGS] = true
            prefs[Keys.HAS_SEEDED_DEFAULTS] = true
            prefs[Keys.HAS_SEEDED_ACADEMICS] = true
            prefs[Keys.HAS_SEEDED_FITNESS] = true
            prefs[Keys.HAS_SEEDED_VAULT] = true
            prefs[Keys.HAS_CLEANED_DUPLICATE_SEEDS] = true
            prefs[Keys.HAS_PURGED_TEST_DATA] = true
        }
    }

    private fun decodeTags(rawJson: String?): List<String> {
        if (rawJson.isNullOrBlank()) return emptyList()
        val parsed = runCatching { json.decodeFromString<List<String>>(rawJson) }.getOrNull().orEmpty()
        return sanitizeTagList(parsed)
    }

    private fun sanitizeTagList(raw: List<String>): List<String> {
        val seen = HashSet<String>()
        val result = mutableListOf<String>()
        raw.forEach { entry ->
            val clean = AcademicFormatters.sanitizeWishlistTag(entry)
            if (clean.isNotEmpty() && seen.add(clean.lowercase(Locale.US))) {
                result.add(clean)
            }
        }
        return result
    }
}
