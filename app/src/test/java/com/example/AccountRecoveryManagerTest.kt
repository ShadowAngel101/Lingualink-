package com.example

import com.example.util.AccountRecoveryManager
import com.example.util.AccountRecoverySnapshot
import com.example.util.RECOVERY_ALGO_SHA1_LEGACY
import com.example.util.RECOVERY_ALGO_SHA256
import com.example.util.RecoveredPhrase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AccountRecoveryManagerTest {

    private val sampleSnapshot = AccountRecoverySnapshot(
        displayName = "Test Learner",
        country = "Global",
        bio = "Practicing languages every day",
        nativeLanguage = "English",
        targetLanguage = "Japanese",
        interests = listOf("Travel", "Music"),
        locationOnlyPosts = false,
        themePreset = "TEAL",
        darkMode = false,
        notificationsEnabled = true,
        savedPhrases = listOf(
            RecoveredPhrase(
                englishText = "Hello",
                translatedText = "こんにちは",
                targetLanguage = "Japanese",
                phoneticHint = "Konnichiwa"
            )
        )
    )

    @Test
    fun `custom password seals and opens encrypted recovery vault`() {
        val vaultId = AccountRecoveryManager.generateVaultId()
        val password = "MySafePassword!26"
        val sealed = AccountRecoveryManager.sealSnapshot(
            vaultId = vaultId,
            recoveryType = "PASSWORD",
            secret = password,
            recoveryHint = "Favorite study year",
            snapshot = sampleSnapshot
        )

        assertTrue(
            "Expected schema algorithm name matching firestore.rules",
            sealed.kdfAlgo in listOf(RECOVERY_ALGO_SHA256, RECOVERY_ALGO_SHA1_LEGACY)
        )

        val opened = AccountRecoveryManager.openSnapshot(sealed, password)
        assertTrue("Expected decryption to succeed: ${opened.exceptionOrNull()}", opened.isSuccess)
        assertEquals(sampleSnapshot.displayName, opened.getOrThrow().displayName)
        assertEquals(sampleSnapshot.savedPhrases.size, opened.getOrThrow().savedPhrases.size)

        val wrong = AccountRecoveryManager.openSnapshot(sealed, "WrongPassword123")
        assertTrue("Expected wrong password to fail", wrong.isFailure)
    }

    @Test
    fun `generated recovery code seals and opens encrypted recovery vault`() {
        val vaultId = AccountRecoveryManager.generateVaultId()
        val fullCode = AccountRecoveryManager.generateFullRecoveryCode(vaultId)
        val clean = AccountRecoveryManager.normalizeCode(fullCode)
        val vid = clean.take(8)
        val secret = clean.drop(8)

        val sealed = AccountRecoveryManager.sealSnapshot(
            vaultId = vid,
            recoveryType = "CODE",
            secret = secret,
            recoveryHint = "",
            snapshot = sampleSnapshot
        )

        val opened = AccountRecoveryManager.openSnapshot(sealed, secret)
        assertTrue("Expected recovery code decryption to succeed: ${opened.exceptionOrNull()}", opened.isSuccess)
        assertEquals(sampleSnapshot.targetLanguage, opened.getOrThrow().targetLanguage)
    }
}
