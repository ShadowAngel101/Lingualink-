package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.CommunityPost

enum class SocialPlatform(
    val key: String,
    val label: String,
    val baseUrl: String,
    val allowedHosts: Set<String>,
    val placeholder: String
) {
    INSTAGRAM(
        key = "instagram",
        label = "Instagram",
        baseUrl = "https://instagram.com/",
        allowedHosts = setOf("instagram.com", "www.instagram.com"),
        placeholder = "@username or instagram.com/username"
    ),
    X(
        key = "x",
        label = "X (Twitter)",
        baseUrl = "https://x.com/",
        allowedHosts = setOf("x.com", "www.x.com", "twitter.com", "www.twitter.com"),
        placeholder = "@handle or x.com/handle"
    ),
    TIKTOK(
        key = "tiktok",
        label = "TikTok",
        baseUrl = "https://www.tiktok.com/@",
        allowedHosts = setOf("tiktok.com", "www.tiktok.com"),
        placeholder = "@username or tiktok.com/@username"
    ),
    YOUTUBE(
        key = "youtube",
        label = "YouTube",
        baseUrl = "https://www.youtube.com/@",
        allowedHosts = setOf("youtube.com", "www.youtube.com", "youtu.be"),
        placeholder = "@channel or youtube.com/@channel"
    ),
    LINKEDIN(
        key = "linkedin",
        label = "LinkedIn",
        baseUrl = "https://www.linkedin.com/in/",
        allowedHosts = setOf("linkedin.com", "www.linkedin.com"),
        placeholder = "username or linkedin.com/in/username"
    ),
    FACEBOOK(
        key = "facebook",
        label = "Facebook",
        baseUrl = "https://www.facebook.com/",
        allowedHosts = setOf("facebook.com", "www.facebook.com", "fb.com"),
        placeholder = "username or facebook.com/username"
    );

    companion object {
        fun fromKey(key: String): SocialPlatform? = entries.firstOrNull { it.key == key }
    }
}

/**
 * Validates and normalizes a user-provided social media handle or URL into a safe https:// URL
 * strictly bound to the target platform's official host. Returns null if invalid or unsafe.
 */
fun normalizeSocialUrl(platform: SocialPlatform, rawInput: String): String? {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) return null
    val lower = trimmed.lowercase()
    if (lower.startsWith("javascript:") || lower.startsWith("file:") || lower.startsWith("content:") || lower.startsWith("intent:")) {
        return null
    }

    val candidate = when {
        lower.startsWith("https://") -> trimmed
        lower.startsWith("http://") -> "https://" + trimmed.removePrefix("http://").removePrefix("HTTP://")
        trimmed.contains(".") && trimmed.contains("/") -> "https://$trimmed"
        else -> {
            val handle = trimmed.removePrefix("@").trim()
            if (!handle.matches(Regex("^[a-zA-Z0-9._\\-]{1,60}$"))) return null
            return platform.baseUrl + handle
        }
    }

    return try {
        val uri = Uri.parse(candidate)
        val scheme = uri.scheme?.lowercase() ?: return null
        val host = uri.host?.lowercase() ?: return null
        if (scheme != "https") return null
        if (host !in platform.allowedHosts) return null
        val path = uri.path.orEmpty().trim('/')
        if (path.isEmpty()) return null
        uri.toString().take(240)
    } catch (_: Exception) {
        null
    }
}

fun isSafeExternalSocialUrl(url: String): Boolean {
    return try {
        val uri = Uri.parse(url.trim())
        val scheme = uri.scheme?.lowercase() ?: return false
        val host = uri.host?.lowercase() ?: return false
        scheme == "https" && SocialPlatform.entries.any { host in it.allowedHosts }
    } catch (_: Exception) {
        false
    }
}

fun formatSocialHandlePreview(platform: SocialPlatform, url: String): String {
    return try {
        val uri = Uri.parse(url)
        val cleanPath = uri.path.orEmpty().trim('/').removePrefix("in/").removePrefix("@")
        if (cleanPath.isBlank()) platform.label else "@$cleanPath"
    } catch (_: Exception) {
        platform.label
    }
}

fun openSafeExternalSocialUrl(context: Context, url: String): Boolean {
    if (!isSafeExternalSocialUrl(url)) return false
    return runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.isSuccess
}

fun sharePostViaSystemSheet(context: Context, post: CommunityPost) {
    val body = buildString {
        append(post.caption.trim())
        if (post.translatedCaption.isNotBlank()) {
            append("\n\n(")
            append(post.translatedCaption.trim())
            append(")")
        }
        append("\n\n— ")
        append(post.authorName.ifBlank { "LinguaLink Learner" })
        if (post.repostedFromAuthorName.isNotBlank()) {
            append(" (reposted from ")
            append(post.repostedFromAuthorName)
            append(")")
        }
        append(" on LinguaLink")
    }
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Post on LinguaLink")
        putExtra(Intent.EXTRA_TEXT, body)
    }
    runCatching {
        context.startActivity(Intent.createChooser(sendIntent, "Share post via"))
    }
}
