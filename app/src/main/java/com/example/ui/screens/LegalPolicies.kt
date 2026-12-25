package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Copyright
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

object LegalConstants {
    const val OWNER_EMAIL = "analyistai@gmail.com"
    const val OWNER_CONTROLLER_LABEL = "Owner & Controller: $OWNER_EMAIL"
    const val COPYRIGHT_NOTICE = "© 2026 LinguaLink. All rights reserved."
    const val POLICY_VERSION = "2026-12-v2"
    const val CONTACT_EMAIL = OWNER_EMAIL
}

enum class LegalSection(
    val shortTitle: String,
    val fullTitle: String,
    val icon: ImageVector,
    val summary: String,
    val paragraphs: List<Pair<String, String>>
) {
    LICENSE(
        shortTitle = "License ©",
        fullTitle = "Proprietary License & Copyright ©",
        icon = Icons.Outlined.Copyright,
        summary = "${LegalConstants.COPYRIGHT_NOTICE} ${LegalConstants.OWNER_CONTROLLER_LABEL}",
        paragraphs = listOf(
            "Ownership & Copyright" to
                "LinguaLink—including its source code, compiled binaries, UI designs, branding, original artwork, database schemas, security rules, and documentation—is the exclusive intellectual property of the registered Owner & Controller (${LegalConstants.OWNER_EMAIL}, © 2026). All rights are reserved.",
            "Limited Personal Use Grant" to
                "You receive a limited, revocable, non-exclusive, non-transferable license to use the official app for personal, non-commercial language learning and global communication.",
            "Strictly Prohibited Acts" to
                "You may not copy, resell, redistribute, sublicense, scrape, clone, rebrand, reverse engineer, decompile, or remove copyright/trademark notices from any part of LinguaLink without written permission from the Creator.",
            "Third-Party Libraries" to
                "Open-source components (AndroidX, Jetpack Compose, Material 3, Coil, Kotlin Coroutines, Firebase SDKs) remain covered by their respective open-source licenses."
        )
    ),
    PRIVACY(
        shortTitle = "Privacy",
        fullTitle = "Privacy Policy",
        icon = Icons.Outlined.PrivacyTip,
        summary = "100% ad-free • No data-broker selling • Transparent third-party disclosures.",
        paragraphs = listOf(
            "What We Collect" to
                "Google Sign-In ID and display name via Android Credential Manager (never passwords); optional profile fields (country/city, bio, interests, languages, and optional social media links you choose to connect); posts, reposts, chats, translations, uploaded cloud media, saved phrases, bookmarked posts, saved profiles, and friends list; Google Play subscription receipts (never card numbers); moderation reports/ban status; and local app preferences.",
            "Zero Ads & Least-Privilege Permissions" to
                "LinguaLink includes no ad SDKs and does not sell or rent personal data to advertisers or third-party data brokers. Microphone (voice coaching), Camera (video study rooms), and Notifications are optional. Media selection uses the zero-permission Android Photo Picker.",
            "Third-Party Service Providers & External Links" to
                "To operate LinguaLink, limited data is processed by trusted third-party infrastructure governed by their own privacy policies and terms: Google Firebase (Authentication, Cloud Firestore, Cloud Storage, App Check, and AI Logic / Gemini) and Google Play Billing (for optional LinguaLink Plus). If you connect or tap external social media links (Instagram, X, TikTok, YouTube, LinkedIn, Facebook) or share a post via Android's share sheet, those external apps/websites operate independently outside LinguaLink.",
            "Sale or Transfer of the App" to
                "We do not sell user data separately to advertisers or data brokers. However, if LinguaLink itself is ever sold, merged, acquired, or transferred to a new owner/buyer, the data currently stored in the app (such as accounts, profiles, posts, library items, rooms, and moderation/service records) may be transferred to the buyer so they have access to operate the app—subject to this Privacy Policy, with notice and account-deletion options provided where required by law. Device-bound E2EE DM private keys remain on your device.",
            "Location Privacy & Offline Cache" to
                "We do not track GPS coordinates. Location filtering uses only the city/country label you enter. Enabling 'Only My Location (Posts)' restricts your new posts to matching locations. Recent activity and phrases are cached locally for offline viewing.",
            "Security Notice & Your Rights" to
                "Strong safeguards (HTTPS, App Check, E2EE DMs, zero-trust rules) are used, though no internet service or third-party provider can guarantee 100% absolute security. Depending on your region (e.g., GDPR, CCPA/CPRA), you have the right to access, correct, export, or delete your data—you can delete posts, links, or your account anytime in Profile → Legal, License & Privacy. Mandatory statutory rights are never waived. Contact: ${LegalConstants.CONTACT_EMAIL}."
        )
    ),
    TERMS(
        shortTitle = "Terms",
        fullTitle = "Terms of Service & Safety Rules",
        icon = Icons.Outlined.Gavel,
        summary = "Zero tolerance for explicit content • Third-party & liability limits • 1-week ban.",
        paragraphs = listOf(
            "Free Core App & Optional Plus" to
                "The open global writings feed, pictures & art sharing, reposts, bookmarks, friends, chats, shared invite-code rooms, unlimited translations, matchmaking, quizzes, voice practice, native rooms, and video study rooms are free and ad-free. Optional LinguaLink Plus ($4.99/mo via Google Play Billing, cancel anytime in Google Play) unlocks video posting.",
            "User Content, Reposts & External Social Links" to
                "You keep ownership of your original writings and media, while granting LinguaLink a limited royalty-free license to host, display, translate, cache, and moderate your content inside the app. Only post, repost, or share content and social links you own or have permission to share. You interact with other users and external links at your own risk.",
            "Zero-Tolerance Safety Rule (1-Week Ban)" to
                "Explicit sexual/NSFW content, severe profanity, hate speech, harassment, graphic violence, self-harm encouragement, and scams are strictly prohibited. Automated screening and user reports immediately hide violating content and apply a server-enforced 1-week posting ban.",
            "Third-Party Services, Outages & Force Majeure" to
                "To the maximum extent permitted by applicable law, LinguaLink is not responsible for outages, security incidents, pricing changes, policy changes, or data handling by third-party providers (including Google Firebase, Google Play, AI services, or external social media platforms), nor for failures caused by events outside our reasonable control (network failures, cloud outages, natural disasters, or regulatory actions).",
            "Warranties Disclaimer & Limitation of Liability" to
                "LinguaLink (including AI translations, coaching, user content, and third-party integrations) is provided \"AS IS\" and \"AS AVAILABLE\" without warranties of any kind. To the maximum extent permitted by applicable law, the Owner & Controller is not liable for indirect, incidental, special, consequential, or punitive damages, unauthorized third-party access beyond reasonable safeguards, loss of data, or user disputes. Where liability cannot be excluded, total cumulative liability is capped at the fees you paid in the 12 months before the claim (or $0 for free users).",
            "Indemnification, Severability & Statutory Rights" to
                "To the maximum extent permitted by law, you agree to indemnify and hold harmless the Creator from claims, damages, and legal expenses arising from your content, reposts, connected social links, misuse, or violation of these Terms or third-party rights. If any clause is held unenforceable, the remaining clauses remain in effect. Nothing in these Terms waives mandatory consumer or privacy rights that cannot legally be waived in your jurisdiction.",
            "DMCA & Copyright Takedowns" to
                "To report copyright infringement, contact ${LegalConstants.CONTACT_EMAIL} with proof of ownership, the content location, and a good-faith statement under penalty of perjury."
        )
    ),
    SECURITY(
        shortTitle = "Protection",
        fullTitle = "Creator & Security Protocols",
        icon = Icons.Outlined.Shield,
        summary = "Hardware-backed E2EE direct messages, App Check & zero-trust rules.",
        paragraphs = listOf(
            "End-to-End Encrypted Direct Messages" to
                "Private 1-on-1 Direct Messages use AES-256-GCM authenticated encryption with a fresh random key and IV per message, wrapped with each participant's non-exportable Android Keystore RSA-2048-OAEP key pair and bound to room/sender metadata. Only the message recipients' devices can decrypt ciphertext—stored message previews stay '[Encrypted message]'.",
            "Safety Number Verification & Strict Private Mode" to
                "Tap the lock/shield icon in any Direct Chat to compare pairwise SHA-256 Safety Numbers and detect key changes. Enable 'Strict Private (No Cloud AI)' to pause cloud translation and AI safety checks so plaintext never leaves your device unencrypted.",
            "Identity, Recovery Vault & App Integrity" to
                "Google Sign-In via Jetpack Credential Manager establishes every session (no anonymous auth), paired with Firebase App Check to block unauthorized API abuse. Optional Account Recovery Vaults use salted PBKDF2 hashing (120,000 iterations) and AES-256-GCM encrypted backups—no plaintext codes or passwords are stored, and vault listings are blocked to prevent scraping.",
            "Zero-Trust Backend Rules & Controller Access" to
                "Cloud Firestore enforces default-deny security rules, strict owner-only profile, library, friends, and key edits (public key directory blocks scraping), HTTPS-only social link validation, bounded field validation, immutable audit timestamps, and server-side ban checks. The verified controller account (${LegalConstants.OWNER_EMAIL}) has moderation-only oversight for content reports and public posts—and cannot access private E2EE plaintext or user recovery vaults.",
            "Transport & Device Hardening" to
                "HTTPS-only network traffic (cleartext HTTP disabled), unencrypted Android device backups disabled (allowBackup=false), optional 'Block Screenshots & Recording' (FLAG_SECURE) in Profile, zero hardcoded API keys in source code, and non-deletable moderation/ban audit records to prevent ban evasion. Note: hardware-bound keys are non-exportable; reinstalling on a new device prevents decrypting older device-encrypted envelopes.",
            "Policy Template Notice" to
                "Policy version ${LegalConstants.POLICY_VERSION}. No in-app policy provides absolute legal immunity. These in-app texts and repository legal files are protective starting templates—consult a licensed attorney and consider a business entity (e.g., LLC) and liability insurance before commercial release."
        )
    )
}

@Composable
fun LegalDocumentDialog(
    initialSection: LegalSection = LegalSection.LICENSE,
    showAcceptButton: Boolean = false,
    acceptedVersion: String = "",
    onAccept: () -> Unit = {},
    onDismiss: () -> Unit
) {
    var activeSection by remember(initialSection) { mutableStateOf(initialSection) }
    val scrollState = rememberScrollState()

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = activeSection.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = activeSection.fullTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Version ${LegalConstants.POLICY_VERSION}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Section switcher chips
                androidx.compose.foundation.lazy.LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(LegalSection.entries.size) { index ->
                        val sec = LegalSection.entries[index]
                        FilterChip(
                            selected = activeSection == sec,
                            onClick = { activeSection = sec },
                            label = {
                                Text(
                                    text = sec.shortTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier.testTag("legal_tab_${sec.name.lowercase()}")
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = activeSection.summary,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 310.dp)
                        .verticalScroll(scrollState)
                ) {
                    activeSection.paragraphs.forEachIndexed { idx, (heading, body) ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = heading,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (idx < activeSection.paragraphs.lastIndex) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = LegalConstants.COPYRIGHT_NOTICE,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            if (showAcceptButton && acceptedVersion != LegalConstants.POLICY_VERSION) {
                Button(
                    onClick = {
                        onAccept()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("accept_legal_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("I Agree")
                }
            } else {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_legal_button")
                ) {
                    Text("Close")
                }
            }
        },
        dismissButton = {
            if (showAcceptButton && acceptedVersion != LegalConstants.POLICY_VERSION) {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}
