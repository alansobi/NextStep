package com.example

import com.example.data.ai.AiProvider
import com.example.data.ai.MultiProviderAiClient
import com.example.data.local.ApiKeyCipherProvider
import com.example.data.local.ApiKeyProtector
import com.example.data.local.AppPreferencesSnapshot
import com.example.data.local.Base64Codec
import com.example.data.local.CURRENT_PRIVACY_POLICY_VERSION
import java.util.Base64
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import okhttp3.CookieJar
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private class InMemoryAesKeyProvider : ApiKeyCipherProvider {
    private val key: SecretKey by lazy {
        KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    }

    override fun getOrCreateKey(): SecretKey = key
}

private object JvmBase64Codec : Base64Codec {
    override fun encode(bytes: ByteArray): String = Base64.getEncoder().encodeToString(bytes)
    override fun decode(encoded: String): ByteArray = Base64.getDecoder().decode(encoded)
}

class PrivacyAndSecurityTest {

    @Test
    fun `apiKeyProtector encrypts with AES-GCM and decrypts cleanly`() {
        val protector = ApiKeyProtector(InMemoryAesKeyProvider(), JvmBase64Codec)
        val keys = listOf(
            "AIzaSyExampleKey123456789",
            "sk-proj-testkey999",
            "sk-or-v1-abc123",
            "gsk_groqkey456",
            "sk-ant-api03-xyz",
        )

        keys.forEach { rawKey ->
            val encryptedA = protector.encrypt(rawKey)
            val encryptedB = protector.encrypt(rawKey)
            assertTrue(protector.isEncryptedPayload(encryptedA))
            assertNotEquals(rawKey, encryptedA)
            // Random IV ensures unique ciphertexts on repeated encryptions
            assertNotEquals(encryptedA, encryptedB)
            assertEquals(rawKey, protector.decrypt(encryptedA))
            assertEquals(rawKey, protector.decrypt(encryptedB))
        }
    }

    @Test
    fun `apiKeyProtector preserves legacy plaintext keys and rejects corrupted payloads gracefully`() {
        val protector = ApiKeyProtector(InMemoryAesKeyProvider(), JvmBase64Codec)
        val legacyKey = "  AIzaLegacyPlaintextKey999  "

        assertFalse(protector.isEncryptedPayload(legacyKey))
        assertEquals("AIzaLegacyPlaintextKey999", protector.decrypt(legacyKey))
        assertEquals("", protector.decrypt("enc_v1:corrupted"))
        assertEquals("", protector.decrypt("enc_v1:invalid:invalid"))
        assertEquals("", protector.encrypt("   "))
        assertEquals("", protector.decrypt("   "))
    }

    @Test
    fun `default preferences require privacy consent and first-chat ai disclosure`() {
        val defaults = AppPreferencesSnapshot()
        assertFalse(defaults.hasAcceptedPrivacyPolicy)
        assertFalse(defaults.hasAcceptedAiDataDisclosure)
        assertEquals(0, defaults.acceptedPrivacyPolicyVersion)

        val accepted = defaults.copy(
            acceptedPrivacyPolicyVersion = CURRENT_PRIVACY_POLICY_VERSION,
            privacyPolicyAcceptedAtEpochMs = 1_700_000_000_000L,
            hasAcceptedAiDataDisclosure = true,
        )
        assertTrue(accepted.hasAcceptedPrivacyPolicy)
        assertTrue(accepted.hasAcceptedAiDataDisclosure)
    }

    @Test
    fun `multiProviderAiClient explicitly configures NO_COOKIES CookieJar`() {
        val client = MultiProviderAiClient()
        val field = MultiProviderAiClient::class.java.getDeclaredField("httpClient")
        field.isAccessible = true
        val okHttpClient = field.get(client) as OkHttpClient
        assertEquals(CookieJar.NO_COOKIES, okHttpClient.cookieJar)
    }

    @Test
    fun `legacy provider key auto-detection preserves all supported key prefixes`() {
        assertEquals(AiProvider.GEMINI, AiProvider.detectFromKey("AIzaSyTest12345"))
        assertEquals(AiProvider.OPENROUTER, AiProvider.detectFromKey("sk-or-v1-test123"))
        assertEquals(AiProvider.ANTHROPIC, AiProvider.detectFromKey("sk-ant-api03-test"))
        assertEquals(AiProvider.GROQ, AiProvider.detectFromKey("gsk_testkey1234"))
        assertEquals(AiProvider.OPENAI, AiProvider.detectFromKey("sk-proj-testkey123"))
        assertEquals(AiProvider.OPENAI, AiProvider.detectFromKey("sk-1234567890"))
    }
}
