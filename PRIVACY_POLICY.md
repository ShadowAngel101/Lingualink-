# LinguaLink Privacy Policy

**Copyright © 2026 LinguaLink Owner & Controller (`analyistai@gmail.com`). All rights reserved.**  
**Policy Version:** `2026-12-v2`  
**Effective Date:** December 22, 2026  
**Main Owner & Data Controller:** `analyistai@gmail.com`

> *Note: This Privacy Policy is a protective starting template tailored to LinguaLink's actual data practices. No policy can provide absolute legal immunity—have a qualified attorney review it before publishing commercially.*

---

## 1. Overview & Free, Ad-Free Commitment
LinguaLink is designed to help learners worldwide read, write, chat, and translate languages safely. **The core app is free and ad-free** — we do not integrate advertising SDKs, sell or rent personal information separately to advertisers or data brokers, or track you across third-party apps.

## 2. Information We Collect
We collect only the minimum data required to operate LinguaLink:
- **Account Information (Google Sign-In):** Your Google account unique user ID (`uid`), display name, and sign-in credential token via Android Credential Manager. We never collect or store your password.
- **Profile, Social Links & Language Preferences:** Optional display name, bio, city/country string you type manually, native/target language selections, shared interests, theme preferences, your **Only My Location (Posts)** privacy choice, and optional external social media links you choose to connect (Instagram, X, TikTok, YouTube, LinkedIn, Facebook) along with your visibility toggle.
- **User-Generated Content (UGC), Library & Cloud Media:** Posts, reposts, chat messages, translations, saved phrases, bookmarked posts, saved profiles, friends list, public room titles/topics, and media selected via the zero-permission Android Photo Picker (`PickVisualMedia`) uploaded securely to Firebase Storage.
- **Subscription Receipts (Google Play Billing):** Purchase tokens and status for optional LinguaLink Plus (`lingualink_plus_monthly`)—card numbers and payment details are handled exclusively by Google Play and never reach LinguaLink.
- **Moderation & Safety Records:** Content reports you file and moderation status (such as active 1-week bans, reason, and timestamp) to keep the platform free of explicit content.
- **Local Device Preferences:** Dark mode, selected theme, auto-translate toggle, auto sign-in preference, screenshot protection, notification preference, and policy acknowledgment stored locally via Android DataStore.
- **Offline Cache:** Recent activity, phrases, and messages are cached on-device via Firestore persistent cache so you can review them offline.

## 3. Permissions We Use (Least-Privilege)
- **Internet & Network State:** Required to sync chats, posts, and translations securely over HTTPS.
- **Microphone (`RECORD_AUDIO` — optional):** Used only when you actively tap voice input or pronunciation practice.
- **Camera (`CAMERA` — optional):** Used only if you join a study video room.
- **Notifications (`POST_NOTIFICATIONS` — optional):** Used for local alerts about messages and post likes.
- **No Broad Storage Permissions:** Media selection uses the zero-permission Android Photo Picker.

## 4. Third-Party Service Providers & External Links
To operate LinguaLink, limited data is processed by third-party infrastructure governed by their own privacy policies and terms:
- **Google Firebase:** Authentication, Cloud Firestore, Cloud Storage, Firebase App Check, and Firebase AI Logic / Gemini (for requested translation, quiz, pronunciation coaching, and automated safety screening over HTTPS).
- **Google Play Billing:** Handles optional LinguaLink Plus subscriptions, payments, renewals, and refunds.
- **External Social Media & Share Destinations:** If you connect or tap external social links (Instagram, X, TikTok, YouTube, LinkedIn, Facebook) or share a post via Android's native share sheet, those external apps and websites operate independently outside LinguaLink's control.

## 5. Sale or Transfer of the App (Business Transfers)
We do **not** sell or rent your personal data separately to advertisers or data brokers. However, **if LinguaLink itself is ever sold, merged, acquired, or transferred to a new owner/buyer**, the data stored in the app at that time (such as accounts, profiles, posts, library items, rooms, moderation records, and service records needed to run the app) may be transferred to the buyer so they can access and continue operating LinguaLink. Hardware-bound E2EE direct message private keys remain on your device. Where required by law, users will be notified and given the option to delete their account data. We may also disclose information when strictly required by law, subpoena, court order, or to protect user safety and prevent fraud or abuse.

## 6. How We Protect Data & Security Limitations
- **Location Privacy:** LinguaLink does **not** track your GPS coordinates. Location filtering uses only the city/country label you optionally enter.
- **Technical Safeguards:** Google Sign-In authentication, Firebase App Check, HTTPS-only transport (`usesCleartextTraffic="false"`), disabled unencrypted device backups (`allowBackup="false"`), hardware-backed E2EE for 1-on-1 direct messages, PBKDF2/AES-256-GCM encrypted recovery vaults, and zero-trust Firestore security rules enforcing owner-only writes, HTTPS-only social links, and server-side ban checks.
- **No Absolute Guarantee:** While we use strong safeguards, no internet transmission, cloud platform, or third-party provider can guarantee 100% absolute security against every cyberattack, outage, or unauthorized access.

## 7. Content Moderation & 1-Week Ban Policy
To keep LinguaLink safe and family-friendly, explicit sexual content, severe profanity, hate speech, graphic violence, and self-harm encouragement are strictly prohibited. Posts, rooms, and messages are screened automatically and may be reported by users. Violations are immediately hidden and trigger a **1-week posting ban** enforced both in-app and in server-side Firestore rules.

## 8. Data Retention, Deletion & Your Privacy Rights
- You may **delete individual posts, bookmarks, friends, social links, or saved phrases** directly inside the app.
- You may **delete your profile and personal data** anytime using **Profile → Legal, License & Privacy → Delete My Data & Sign Out**. *(Note: Active moderation/ban records may be retained securely to prevent ban evasion and protect the community.)*
- Depending on where you live (including under **GDPR**, **UK GDPR**, or **CCPA/CPRA**), you may have rights to access, correct, export/port, restrict processing of, or delete your personal data, or lodge a complaint with your local data protection authority. Mandatory statutory rights are never waived where prohibited by law.
- Contact the Data Controller at `analyistai@gmail.com`.

## 9. Children's Privacy
LinguaLink is not directed to children under 13 (or the minimum age required in your jurisdiction). If we learn that a child under the required age has created an account, we will promptly remove it upon notification.

## 10. Changes to This Policy
Updates to this Privacy Policy will increment the **Policy Version** displayed inside the app and prompt you to re-acknowledge updated terms. Continued use after updates constitutes acceptance of the revised policy where permitted by law.
