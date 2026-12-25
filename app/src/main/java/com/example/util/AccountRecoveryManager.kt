package com.example.util

import android.os.Build
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

const val RECOVERY_ALGO_SHA256 = "PBKDF2-HMAC-SHA256"
const val RECOVERY_ALGO_SHA1_LEGACY = "PBKDF2-HMAC-SHA1"
const val RECOVERY_KDF_ITERATIONS = 120_000
const val RECOVERY_BACKUP_ALGO = "AES-256-GCM"

private const val RECOVERY_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
private const val VAULT_ID_LEN = 8
private const val SECRET_CODE_LEN = 12
private const val SALT_BYTES = 16
private const val IV_BYTES = 12
private const val GCM_TAG_BITS = 128
private const val DERIVED_KEY_BITS = 256

private val recoveryRandom = SecureRandom()

data class AccountRecoverySnapshot(
    val displayName: String,
    val country: String,
    val bio: String,
    val nativeLanguage: String,
    val targetLanguage: String,
    val interests: List<String>,
    val locationOnlyPosts: Boolean,
    val themePreset: String,
    val darkMode: Boolean,
    val notificationsEnabled: Boolean,
    val savedPhrases: List<RecoveredPhrase>
)

data class RecoveredPhrase(
    val englishText: String,
    val translatedText: String,
    val targetLanguage: String,
    val phoneticHint: String
)

data class SealedRecoveryVault(
    val vaultId: String,
    val recoveryType: String, // "CODE" or "PASSWORD"
    val kdfAlgo: String,
    val kdfIterations: Int,
    val verifierSaltBase64: String,
    val verifierHashBase64: String,
    val backupSaltBase64: String,
    val backupIvBase64: String,
    val encryptedBackupBase64: String,
    val recoveryHint: String
)

data class PendingRecoveryRequest(
    val vaultId: String,
    val secret: String,
    val isGeneratedCode: Boolean
)

/**
 * Cryptographic account recovery vault manager using standard Android JCA APIs.
 * - Never stores plaintext recovery codes or passwords.
 * - Uses per-vault random salts + PBKDF2 (120k iterations) for both verification and AES-256-GCM key derivation.
 * - Uses constant-time hash comparison to avoid timing side channels.
 */
object AccountRecoveryManager {

    private fun resolveJcaKdfAlgo(schemaAlgo: String): String = when (schemaAlgo) {
        RECOVERY_ALGO_SHA256, "PBKDF2WithHmacSHA256" -> "PBKDF2WithHmacSHA256"
        RECOVERY_ALGO_SHA1_LEGACY, "PBKDF2WithHmacSHA1" -> "PBKDF2WithHmacSHA1"
        else -> throw IllegalArgumentException("Unsupported recovery algorithm: $schemaAlgo")
    }

    private fun selectAvailableKdfAlgo(): String {
        val candidates = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            listOf(RECOVERY_ALGO_SHA256, RECOVERY_ALGO_SHA1_LEGACY)
        } else {
            listOf(RECOVERY_ALGO_SHA1_LEGACY)
        }
        return candidates.firstOrNull { schemaAlgo ->
            runCatching { SecretKeyFactory.getInstance(resolveJcaKdfAlgo(schemaAlgo)) }.isSuccess
        } ?: throw IllegalStateException("Password encryption is unavailable on this device.")
    }

    fun generateVaultId(): String = randomChars(VAULT_ID_LEN)

    /**
     * Generates a 20-character recovery code formatted as XXXX-XXXX-XXXX-XXXX-XXXX.
     * The first 8 chars identify the vault; the last 12 chars (~60 bits) act as the secret entropy.
     */
    fun generateFullRecoveryCode(vaultId: String = generateVaultId()): String {
        val secret = randomChars(SECRET_CODE_LEN)
        return formatRecoveryCode(vaultId + secret)
    }

    fun normalizeCode(raw: String): String =
        raw.uppercase().replace(Regex("[^A-Z0-9]"), "")

    fun normalizeVaultId(raw: String): String =
        normalizeCode(raw).take(16)

    fun formatVaultId(raw: String): String {
        val clean = normalizeVaultId(raw)
        return if (clean.length == 8) "${clean.substring(0, 4)}-${clean.substring(4)}" else clean
    }

    fun formatRecoveryCode(raw: String): String {
        val clean = normalizeCode(raw)
        return clean.chunked(4).joinToString("-")
    }

    fun parsePendingRequest(
        useCodeMode: Boolean,
        fullCodeInput: String,
        vaultIdInput: String,
        passwordInput: String
    ): Result<PendingRecoveryRequest> {
        return if (useCodeMode) {
            val clean = normalizeCode(fullCodeInput)
            if (clean.length < 16) {
                Result.failure(IllegalArgumentException("Enter the full 20-character recovery code."))
            } else {
                val vid = clean.substring(0, VAULT_ID_LEN)
                val secret = clean.substring(VAULT_ID_LEN)
                Result.success(PendingRecoveryRequest(vaultId = vid, secret = secret, isGeneratedCode = true))
            }
        } else {
            val vid = normalizeVaultId(vaultIdInput)
            val pw = passwordInput
            when {
                vid.length < 6 -> Result.failure(IllegalArgumentException("Enter your 8-character Recovery ID."))
                pw.length < 8 -> Result.failure(IllegalArgumentException("Password must be at least 8 characters."))
                else -> Result.success(PendingRecoveryRequest(vaultId = vid, secret = pw, isGeneratedCode = false))
            }
        }
    }

    fun sealSnapshot(
        vaultId: String,
        recoveryType: String,
        secret: String,
        recoveryHint: String,
        snapshot: AccountRecoverySnapshot
    ): SealedRecoveryVault {
        val cleanVaultId = normalizeVaultId(vaultId)
        require(cleanVaultId.length in 6..16) { "Invalid Recovery ID" }
        val normalizedSecret = if (recoveryType == "CODE") normalizeCode(secret) else secret
        require(normalizedSecret.length >= 8) { "Recovery secret must be at least 8 characters." }

        val kdfAlgo = selectAvailableKdfAlgo()
        val verifierSalt = randomBytes(SALT_BYTES)
        val backupSalt = randomBytes(SALT_BYTES)
        val iv = randomBytes(IV_BYTES)

        val verifierHash = deriveBytes(
            secret = normalizedSecret,
            salt = verifierSalt,
            iterations = RECOVERY_KDF_ITERATIONS,
            algo = kdfAlgo,
            purpose = "verify:$cleanVaultId"
        )
        val encKeyBytes = deriveBytes(
            secret = normalizedSecret,
            salt = backupSalt,
            iterations = RECOVERY_KDF_ITERATIONS,
            algo = kdfAlgo,
            purpose = "encrypt:$cleanVaultId"
        )
        return try {
            val json = serializeSnapshot(snapshot).toByteArray(Charsets.UTF_8)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(encKeyBytes, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD("lingualink-recovery:$cleanVaultId".toByteArray(Charsets.UTF_8))
            val ciphertext = cipher.doFinal(json)
            SealedRecoveryVault(
                vaultId = cleanVaultId,
                recoveryType = recoveryType,
                kdfAlgo = kdfAlgo,
                kdfIterations = RECOVERY_KDF_ITERATIONS,
                verifierSaltBase64 = encodeB64(verifierSalt),
                verifierHashBase64 = encodeB64(verifierHash),
                backupSaltBase64 = encodeB64(backupSalt),
                backupIvBase64 = encodeB64(iv),
                encryptedBackupBase64 = encodeB64(ciphertext),
                recoveryHint = recoveryHint.trim().take(60)
            )
        } finally {
            encKeyBytes.fill(0)
        }
    }

    fun openSnapshot(
        vault: SealedRecoveryVault,
        secret: String
    ): Result<AccountRecoverySnapshot> {
        val cleanVaultId = normalizeVaultId(vault.vaultId)
        val normalizedSecret = if (vault.recoveryType == "CODE") normalizeCode(secret) else secret
        if (normalizedSecret.length < 8) {
            return Result.failure(IllegalArgumentException("Recovery code or password did not match."))
        }
        val expectedHash = decodeB64(vault.verifierHashBase64)
        val verifierSalt = decodeB64(vault.verifierSaltBase64)
        val computedHash = try {
            deriveBytes(
                secret = normalizedSecret,
                salt = verifierSalt,
                iterations = vault.kdfIterations.coerceIn(100_000, 500_000),
                algo = vault.kdfAlgo,
                purpose = "verify:$cleanVaultId"
            )
        } catch (e: Exception) {
            return Result.failure(IllegalArgumentException("Unsupported recovery algorithm on this device."))
        }

        if (!MessageDigest.isEqual(expectedHash, computedHash)) {
            return Result.failure(IllegalArgumentException("Recovery code or password did not match."))
        }

        val backupSalt = decodeB64(vault.backupSaltBase64)
        val iv = decodeB64(vault.backupIvBase64)
        val ciphertext = decodeB64(vault.encryptedBackupBase64)
        val encKeyBytes = deriveBytes(
            secret = normalizedSecret,
            salt = backupSalt,
            iterations = vault.kdfIterations.coerceIn(100_000, 500_000),
            algo = vault.kdfAlgo,
            purpose = "encrypt:$cleanVaultId"
        )
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(encKeyBytes, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD("lingualink-recovery:$cleanVaultId".toByteArray(Charsets.UTF_8))
            val plaintext = cipher.doFinal(ciphertext).toString(Charsets.UTF_8)
            Result.success(deserializeSnapshot(plaintext))
        } catch (_: Exception) {
            Result.failure(IllegalArgumentException("Recovery backup could not be decrypted."))
        } finally {
            encKeyBytes.fill(0)
        }
    }

    private fun deriveBytes(
        secret: String,
        salt: ByteArray,
        iterations: Int,
        algo: String,
        purpose: String
    ): ByteArray {
        val jcaAlgo = resolveJcaKdfAlgo(algo)
        val chars = "$purpose:$secret".toCharArray()
        val spec = PBEKeySpec(chars, salt, iterations, DERIVED_KEY_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(jcaAlgo)
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }

    private fun serializeSnapshot(s: AccountRecoverySnapshot): String {
        val obj = JSONObject()
        obj.put("displayName", s.displayName.take(60))
        obj.put("country", s.country.take(60))
        obj.put("bio", s.bio.take(240))
        obj.put("nativeLanguage", s.nativeLanguage.take(40))
        obj.put("targetLanguage", s.targetLanguage.take(40))
        obj.put("interests", JSONArray(s.interests.take(10)))
        obj.put("locationOnlyPosts", s.locationOnlyPosts)
        obj.put("themePreset", s.themePreset.take(20))
        obj.put("darkMode", s.darkMode)
        obj.put("notificationsEnabled", s.notificationsEnabled)
        val phrases = JSONArray()
        s.savedPhrases.take(30).forEach { p ->
            phrases.put(
                JSONObject().apply {
                    put("en", p.englishText.take(240))
                    put("tr", p.translatedText.take(240))
                    put("lang", p.targetLanguage.take(40))
                    put("ph", p.phoneticHint.take(120))
                }
            )
        }
        obj.put("savedPhrases", phrases)
        return obj.toString()
    }

    private fun deserializeSnapshot(json: String): AccountRecoverySnapshot {
        val obj = JSONObject(json)
        val interestsArr = obj.optJSONArray("interests") ?: JSONArray()
        val interests = buildList {
            for (i in 0 until interestsArr.length()) {
                val item = interestsArr.optString(i)
                if (item.isNotBlank()) add(item)
            }
        }
        val phrasesArr = obj.optJSONArray("savedPhrases") ?: JSONArray()
        val phrases = buildList {
            for (i in 0 until phrasesArr.length()) {
                val p = phrasesArr.optJSONObject(i) ?: continue
                val en = p.optString("en")
                val tr = p.optString("tr")
                if (en.isNotBlank() && tr.isNotBlank()) {
                    add(
                        RecoveredPhrase(
                            englishText = en,
                            translatedText = tr,
                            targetLanguage = p.optString("lang", "Spanish"),
                            phoneticHint = p.optString("ph", "")
                        )
                    )
                }
            }
        }
        return AccountRecoverySnapshot(
            displayName = obj.optString("displayName", "LinguaLink Learner"),
            country = obj.optString("country", "Global"),
            bio = obj.optString("bio", ""),
            nativeLanguage = obj.optString("nativeLanguage", "English"),
            targetLanguage = obj.optString("targetLanguage", "Spanish"),
            interests = interests,
            locationOnlyPosts = obj.optBoolean("locationOnlyPosts", false),
            themePreset = obj.optString("themePreset", "TEAL"),
            darkMode = obj.optBoolean("darkMode", false),
            notificationsEnabled = obj.optBoolean("notificationsEnabled", true),
            savedPhrases = phrases
        )
    }

    private fun randomChars(len: Int): String =
        buildString(len) {
            repeat(len) {
                append(RECOVERY_ALPHABET[recoveryRandom.nextInt(RECOVERY_ALPHABET.length)])
            }
        }

    private fun randomBytes(len: Int): ByteArray = ByteArray(len).also { recoveryRandom.nextBytes(it) }

    private fun encodeB64(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)

    private fun decodeB64(str: String): ByteArray = Base64.decode(str, Base64.NO_WRAP)
}
