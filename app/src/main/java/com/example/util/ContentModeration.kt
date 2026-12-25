package com.example.util

import com.example.data.ModerationResult

/**
 * Fast, offline-safe explicit content screening applied before any post, message,
 * room title, or profile text is submitted. Paired with Gemini AI safety screening
 * when online and community reporting + 1-week ban enforcement.
 */
object ContentModeration {
    const val BAN_DURATION_MILLIS: Long = 7L * 24L * 60L * 60L * 1000L // 1 week

    val REPORT_REASONS = listOf(
        "Explicit or adult content",
        "Harassment or hate speech",
        "Graphic violence or gore",
        "Spam, scam, or unsafe link"
    )

    private val EXPLICIT_PATTERNS = listOf(
        Regex("\\b(porn|pornography|xxx|nsfw|nudes?|naked\\s+pics?|sex\\s+tape|hentai|erotica|camgirl|onlyfans)\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(blowjob|handjob|fuck(?:ing|er|ed)?|cocksucker|motherfucker|pussy|dickpic|cumshot|orgasm)\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(kill\\s+yourself|kys|commit\\s+suicide|self[-\\s]?harm)\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(beheading|dismember(?:ed|ment)?|gore\\s+video|snuff\\s+film)\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(nigger|faggot|kike|spic|chink|wetback|retard(?:ed)?)\\b", RegexOption.IGNORE_CASE)
    )

    fun checkLocal(text: String): ModerationResult {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return ModerationResult(allowed = true)
        val matched = EXPLICIT_PATTERNS.any { it.containsMatchIn(trimmed) }
        return if (matched) {
            ModerationResult(
                allowed = false,
                reason = "Explicit or abusive language is prohibited on LinguaLink."
            )
        } else {
            ModerationResult(allowed = true)
        }
    }

    fun isBanActive(bannedUntilMillis: Long?, nowMillis: Long = System.currentTimeMillis()): Boolean =
        bannedUntilMillis != null && bannedUntilMillis > nowMillis

    fun formatRemainingBan(bannedUntilMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val remainingMs = (bannedUntilMillis - nowMillis).coerceAtLeast(0L)
        val totalHours = (remainingMs + 3_599_999L) / 3_600_000L
        val days = totalHours / 24L
        val hours = totalHours % 24L
        return when {
            days >= 1L && hours > 0L -> "${days}d ${hours}h"
            days >= 1L -> "${days} day${if (days == 1L) "" else "s"}"
            hours >= 1L -> "${hours} hour${if (hours == 1L) "" else "s"}"
            else -> "less than 1 hour"
        }
    }
}
