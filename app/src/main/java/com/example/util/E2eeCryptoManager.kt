package com.example.util

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import org.json.JSONObject
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.spec.MGF1ParameterSpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.OAEPParameterSpec
import javax.crypto.spec.PSource
import javax.crypto.spec.SecretKeySpec

private const val TAG = "E2eeCryptoManager"
private const val ANDROID_KEYSTORE = "AndroidKeyStore"
private const val RSA_KEY_SIZE = 2048
private const val AES_KEY_BYTES = 32 // 256-bit AES
private const val GCM_IV_BYTES = 12  // 96-bit GCM nonce
private const val GCM_TAG_BITS = 128 // 128-bit auth tag

const val E2EE_KEY_ALGORITHM = "RSA-2048-OAEP-SHA256"
const val E2EE_MESSAGE_ALGORITHM = "AES-256-GCM+RSA-OAEP-256"
const val ENCRYPTED_PLACEHOLDER = "[Encrypted message]"

data class UserIdentityKeyInfo(
    val publicKeyBase64: String,
    val fingerprint: String,
    val algorithm: String = E2EE_KEY_ALGORITHM
)

data class EncryptedMessageEnvelope(
    val ciphertextBase64: String,
    val ivBase64: String,
    val wrappedKeys: Map<String, String>,
    val algorithm: String = E2EE_MESSAGE_ALGORITHM,
    val senderKeyFingerprint: String
)

data class DecryptedMessagePayload(
    val englishText: String,
    val translatedText: String,
    val pronunciationNote: String
)

/**
 * Hardware-backed hybrid End-to-End Encryption (E2EE) manager using standard Android JCA
 * and AndroidKeyStore (no third-party crypto or DIY ciphers).
 *
 * - Identity keys: Non-exportable RSA-2048 OAEP key pair stored inside AndroidKeyStore (TEE/StrongBox where available).
 * - Per-message cipher: Fresh random 256-bit AES-GCM key + 96-bit IV + room/sender/language AAD binding.
 * - Key wrapping: RSA-2048 OAEP (SHA-256 main digest, MGF1-SHA1 for API 24+ AndroidKeyStore compatibility).
 */
object E2eeCryptoManager {

    private val secureRandom = SecureRandom()

    // Explicit OAEP spec compatible with AndroidKeyStore across API 24–37
    private val oaepSpec = OAEPParameterSpec(
        "SHA-256",
        "MGF1",
        MGF1ParameterSpec.SHA1,
        PSource.PSpecified.DEFAULT
    )

    private fun keyAliasFor(uid: String): String {
        val safe = uid.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64)
        return "lingualink_e2ee_v1_$safe"
    }

    private fun loadKeyStore(): KeyStore =
        KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    fun ensureIdentityKeyPair(uid: String): UserIdentityKeyInfo {
        val alias = keyAliasFor(uid)
        val ks = loadKeyStore()
        if (!ks.containsAlias(alias)) {
            val kpg = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_RSA, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setKeySize(RSA_KEY_SIZE)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_RSA_OAEP)
                .setDigests(KeyProperties.DIGEST_SHA256, KeyProperties.DIGEST_SHA1)
                .build()
            kpg.initialize(spec)
            kpg.generateKeyPair()
        }
        val cert = ks.getCertificate(alias)
            ?: throw IllegalStateException("Missing identity certificate in Android Keystore.")
        val pubBytes = cert.publicKey.encoded
        val pubBase64 = Base64.encodeToString(pubBytes, Base64.NO_WRAP)
        return UserIdentityKeyInfo(
            publicKeyBase64 = pubBase64,
            fingerprint = computeFingerprint(pubBytes),
            algorithm = E2EE_KEY_ALGORITHM
        )
    }

    fun getPublicKeyInfo(uid: String): UserIdentityKeyInfo? = try {
        ensureIdentityKeyPair(uid)
    } catch (e: Exception) {
        Log.e(TAG, "Could not load identity key pair", e)
        null
    }

    fun computeFingerprintFromBase64(publicKeyBase64: String): String = try {
        val bytes = Base64.decode(publicKeyBase64, Base64.NO_WRAP)
        computeFingerprint(bytes)
    } catch (_: Exception) {
        "UNAVAILABLE"
    }

    fun computeFingerprint(publicKeyBytes: ByteArray): String {
        val hash = MessageDigest.getInstance("SHA-256").digest(publicKeyBytes)
        val hex = hash.joinToString("") { "%02X".format(it) }.take(48)
        return hex.chunked(4).joinToString(" ")
    }

    /**
     * Produces a deterministic pairwise Safety Number from two users' SHA-256 key fingerprints,
     * so both participants see the exact same verification code regardless of who opens the screen.
     */
    fun computeSafetyNumber(fingerprintA: String?, fingerprintB: String?): String {
        val a = fingerprintA?.replace(" ", "").orEmpty()
        val b = fingerprintB?.replace(" ", "").orEmpty()
        if (a.isBlank() || b.isBlank()) return "Waiting for partner key..."
        val ordered = listOf(a, b).sorted().joinToString(":")
        val digest = MessageDigest.getInstance("SHA-256").digest(ordered.toByteArray(Charsets.UTF_8))
        val digits = digest.take(20).map { (it.toInt() and 0xFF) % 100 }.joinToString("") { "%02d".format(it) }
        return digits.take(40).chunked(5).joinToString(" ")
    }

    private fun decodePublicKey(base64: String): PublicKey {
        val bytes = Base64.decode(base64, Base64.NO_WRAP)
        return KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(bytes))
    }

    private fun getPrivateKey(uid: String): PrivateKey? {
        val alias = keyAliasFor(uid)
        val ks = loadKeyStore()
        return ks.getKey(alias, null) as? PrivateKey
    }

    private fun buildAad(roomId: String, senderId: String, targetLanguage: String): ByteArray =
        "$roomId|$senderId|$targetLanguage".toByteArray(Charsets.UTF_8)

    fun encryptMessage(
        payload: DecryptedMessagePayload,
        roomId: String,
        senderId: String,
        targetLanguage: String,
        recipientPublicKeysBase64: Map<String, String>,
        senderFingerprint: String
    ): Result<EncryptedMessageEnvelope> {
        val dekBytes = ByteArray(AES_KEY_BYTES)
        return try {
            require(recipientPublicKeysBase64.isNotEmpty()) { "No recipient keys available." }
            val json = JSONObject().apply {
                put("e", payload.englishText)
                put("t", payload.translatedText)
                put("p", payload.pronunciationNote)
            }.toString()

            secureRandom.nextBytes(dekBytes)
            val iv = ByteArray(GCM_IV_BYTES)
            secureRandom.nextBytes(iv)

            val aesCipher = Cipher.getInstance("AES/GCM/NoPadding")
            aesCipher.init(
                Cipher.ENCRYPT_MODE,
                SecretKeySpec(dekBytes, "AES"),
                GCMParameterSpec(GCM_TAG_BITS, iv)
            )
            aesCipher.updateAAD(buildAad(roomId, senderId, targetLanguage))
            val ciphertext = aesCipher.doFinal(json.toByteArray(Charsets.UTF_8))

            val wrapped = buildMap<String, String> {
                for ((uid, pubKeyB64) in recipientPublicKeysBase64) {
                    if (pubKeyB64.isBlank()) continue
                    val pubKey = decodePublicKey(pubKeyB64)
                    val rsaCipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding")
                    rsaCipher.init(Cipher.ENCRYPT_MODE, pubKey, oaepSpec)
                    val wrappedKey = rsaCipher.doFinal(dekBytes)
                    put(uid, Base64.encodeToString(wrappedKey, Base64.NO_WRAP))
                }
            }
            require(wrapped.isNotEmpty()) { "Unable to wrap message key for participants." }

            Result.success(
                EncryptedMessageEnvelope(
                    ciphertextBase64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP),
                    ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP),
                    wrappedKeys = wrapped,
                    algorithm = E2EE_MESSAGE_ALGORITHM,
                    senderKeyFingerprint = senderFingerprint
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Message encryption failed", e)
            Result.failure(e)
        } finally {
            dekBytes.fill(0)
        }
    }

    fun decryptMessage(
        ciphertextBase64: String,
        ivBase64: String,
        wrappedKeyBase64: String,
        roomId: String,
        senderId: String,
        targetLanguage: String,
        recipientUid: String
    ): Result<DecryptedMessagePayload> {
        var dekBytes: ByteArray? = null
        return try {
            val privateKey = getPrivateKey(recipientUid)
                ?: return Result.failure(IllegalStateException("Device encryption key unavailable."))

            val wrappedBytes = Base64.decode(wrappedKeyBase64, Base64.NO_WRAP)
            val rsaCipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding")
            rsaCipher.init(Cipher.DECRYPT_MODE, privateKey, oaepSpec)
            dekBytes = rsaCipher.doFinal(wrappedBytes)

            val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
            val ciphertext = Base64.decode(ciphertextBase64, Base64.NO_WRAP)

            val aesCipher = Cipher.getInstance("AES/GCM/NoPadding")
            aesCipher.init(
                Cipher.DECRYPT_MODE,
                SecretKeySpec(dekBytes, "AES"),
                GCMParameterSpec(GCM_TAG_BITS, iv)
            )
            aesCipher.updateAAD(buildAad(roomId, senderId, targetLanguage))
            val plaintextBytes = aesCipher.doFinal(ciphertext)

            val obj = JSONObject(String(plaintextBytes, Charsets.UTF_8))
            Result.success(
                DecryptedMessagePayload(
                    englishText = obj.optString("e", ""),
                    translatedText = obj.optString("t", ""),
                    pronunciationNote = obj.optString("p", "")
                )
            )
        } catch (e: Exception) {
            Log.w(TAG, "Could not decrypt message envelope")
            Result.failure(e)
        } finally {
            dekBytes?.fill(0)
        }
    }
}
