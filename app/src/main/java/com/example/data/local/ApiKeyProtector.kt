package com.example.data.local

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface ApiKeyCipherProvider {
    fun getOrCreateKey(): SecretKey?
}

interface Base64Codec {
    fun encode(bytes: ByteArray): String
    fun decode(encoded: String): ByteArray
}

object AndroidBase64Codec : Base64Codec {
    override fun encode(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)
    override fun decode(encoded: String): ByteArray = Base64.decode(encoded, Base64.NO_WRAP)
}

object AndroidKeyStoreCipherProvider : ApiKeyCipherProvider {
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "nextstep_byok_key_v1"

    override fun getOrCreateKey(): SecretKey? {
        return runCatching {
            val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply {
                load(null)
            }
            val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) {
                return@runCatching existing
            }
            val keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                KEYSTORE_PROVIDER,
            )
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGenerator.init(spec)
            keyGenerator.generateKey()
        }.getOrNull()
    }
}

class ApiKeyProtector(
    private val keyProvider: ApiKeyCipherProvider = AndroidKeyStoreCipherProvider,
    private val base64Codec: Base64Codec = AndroidBase64Codec,
) {
    fun isEncryptedPayload(raw: String): Boolean = raw.startsWith(PREFIX_V1)

    fun encrypt(plaintextKey: String): String {
        val clean = plaintextKey.trim()
        if (clean.isEmpty()) return ""
        val secretKey = keyProvider.getOrCreateKey() ?: return clean
        return runCatching {
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val encrypted = cipher.doFinal(clean.toByteArray(Charsets.UTF_8))
            val ivEncoded = base64Codec.encode(iv)
            val cipherEncoded = base64Codec.encode(encrypted)
            "$PREFIX_V1$ivEncoded$PART_SEPARATOR$cipherEncoded"
        }.getOrElse { clean }
    }

    fun decrypt(storedValue: String): String {
        if (storedValue.isBlank()) return ""
        if (!isEncryptedPayload(storedValue)) {
            // Preserve legacy plaintext keys seamlessly until migrated
            return storedValue.trim()
        }
        val payload = storedValue.removePrefix(PREFIX_V1)
        val parts = payload.split(PART_SEPARATOR)
        if (parts.size != 2) return ""
        val secretKey = keyProvider.getOrCreateKey() ?: return ""
        return runCatching {
            val iv = base64Codec.decode(parts[0])
            val ciphertext = base64Codec.decode(parts[1])
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8).trim()
        }.getOrDefault("")
    }

    companion object {
        private const val PREFIX_V1 = "enc_v1:"
        private const val PART_SEPARATOR = ":"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
    }
}
