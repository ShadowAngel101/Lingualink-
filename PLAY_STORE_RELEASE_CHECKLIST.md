# LinguaLink Google Play Release Checklist

**Owner & Data Controller:** `analyistai@gmail.com`  
**Application ID:** `com.aistudio.lingualink.qrmtvk`  
**Current Patch Version:** `1.0.1` (`versionCode = 2`)  
**Subscription Product ID:** `lingualink_plus_monthly` (`$4.99 / mo`)  
**Policy Version:** `2026-12-v2` (Effective December 22, 2026)

## Patch Update `v1.0.1` (`versionCode = 2`) — Ready-to-Paste Release Notes
- **New Game — The Architect's Language Archive:** Meet our serene bookkeeper for **Flashcards** and back-and-forth **Speaking Practice** in any language, complete with real **Kanji/Hanzi/Hanja** and writing tips.
- **Calm Voice Pitch Coaching & Brush Up Later:** Live microphone recording analyzes your real vocal pitch curve so The Architect lets conversations flow naturally and quietly saves gentle pitch and syllable cues to brush up on later.
- **Clearer, Natural AI Voice:** Upgraded to neural voice synthesis with smooth everyday phrasing and high-quality on-device voice fallback.
- **Dual-Alphabet Learning Keypad:** In-app keypad pairing familiar sound labels with target-script letters (plus extra pages for accents, vowels, Kanji/Hanzi/Hanja, runes, hieroglyphs, and cuneiform) in Chats, Lingua Guide AI, Archive Scholar AI, and The Architect.
- **Strict Accuracy Promise:** Added 71+ categorized languages (Common, Less Spoken, Ancient/Dead), **Archive Scholar AI**, and a rule preventing fabricated words, characters, or spoken sounds when no verified spoken record exists.
- **Social, Library & Policy Refresh (`2026-12-v2`):** Added Friends, My Library & Friends under Profile, Repost/Bookmark/Share/Like, Connected Social Accounts, Quick Guide & Disclaimer, and Sale/Transfer of App disclosure.

## Verified Current 2026 Build & Compliance Versions
- **Compile & Target SDK:** API **37** (`compileSdk = 37`, `targetSdk = 37`, `minSdk = 24`) — already satisfies and exceeds Google Play's 2026 target API requirements.
- **Google Play Billing Library:** **`billing-ktx:8.3.0`** — exceeds Google Play's required `>= 8.0.0` minimum.
- **Android / Kotlin / Compose / Firebase Stack:** AGP `9.1.1`, Kotlin `2.4.21`, Compose BOM `2026.06.01`, Firebase BOM `35.1.0`, Core KTX `1.18.0`, Google Services `4.5.0`, Credentials `1.5.0`.
- **Policy & Legal Pack:** `LICENSE`, `PRIVACY_POLICY.md`, `TERMS_OF_SERVICE.md`, and in-app `LegalPolicies.kt` all synced to **`2026-12-v2`** (© 2026).

> *Note: There are no newer stable 2027 SDK/billing releases required right now. Do not change working library versions unnecessarily without compatibility testing.*

## Completed In Code
- Google Play Billing (`billing-ktx:8.3.0`) wired for `lingualink_plus_monthly` with purchase acknowledgment, Restore Purchases, and receipt logging to `/users/{uid}/subscriptionReceipts/{hash}`.
- Client-side `plusMember` self-escalation **blocked** in `firestore.rules` (only verified server/Admin SDK webhooks or the verified controller can set `plusMember: true`).
- Real **Firebase Storage** cloud upload pipeline (`communityMedia/{uid}/{postId}.{ext}`) with size caps (10 MB images, 50 MB videos) and MIME checks, plus `storage.rules`.
- Zero ad SDKs, zero broad storage permissions (Android Photo Picker), `allowBackup="false"`, `usesCleartextTraffic="false"`, explicit-content moderation with server-enforced 1-week bans, E2EE direct messages, account recovery vaults, and in-app account/data deletion.
- Social & library features: **Add Friends** (owner-only), **My Library & Friends** under Profile (Saved Posts, Saved Profiles, Friends), **Like / Repost / Bookmark / Share** on Feed posts, **Connected Social Accounts** (validated HTTPS-only URLs), and **How to Use & Disclaimer** quick guide.
- ProGuard / R8 keep rules prepared for `@Keep` Firestore models, crypto helpers, and Play Billing.
- Legal templates (`LICENSE`, `PRIVACY_POLICY.md`, `TERMS_OF_SERVICE.md`) synced to **`2026-12-v2`** with `analyistai@gmail.com`, `$4.99/mo` video-only Plus, third-party service disclosures, **Sale or Transfer of the App** disclosure, force majeure, liability caps, indemnification, severability, and statutory rights notices.

## External Steps Required Before Publishing
1. **Firebase Console & Ownership (`analyistai@gmail.com`):**
   - Add `analyistai@gmail.com` as **Owner** in Firebase Console / Google Cloud IAM.
   - Enable **Firebase Storage** for bucket `gen-lang-client-0784527240.firebasestorage.app` and deploy `storage.rules` (`firebase deploy --only storage`).
   - Add your **release SHA-1 and SHA-256** signing fingerprints under Firebase Project Settings (required for Google Sign-In in Play builds).
   - Enable production **Firebase App Check** (configure `recaptcha_site_key` string resource or Play Integrity provider) and enforce it on Firestore, Storage, and AI Logic.
   - Add a small Cloud Function / backend webhook receiving Google Play **Real-Time Developer Notifications (RTDN)** to verify `subscriptionReceipts/{hash}` tokens via the Play Developer API and set `users/{uid}.plusMember` server-side.
2. **Release Signing Keystore:**
   - Generate your upload keystore (`my-upload-key.jks`) and supply `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` as build secrets (never commit the keystore or passwords to source control).
   - After testing a signed release AAB locally, you may set `isMinifyEnabled = true` in the `release` build type using the prepared `proguard-rules.pro`.
3. **Google Play Console (`analyistai@gmail.com`):**
   - Create the app with package name `com.aistudio.lingualink.qrmtvk`.
   - Under **Monetize → Subscriptions**, create product ID **`lingualink_plus_monthly`** with base plan **$4.99 / month**, and complete your **Payments profile** (bank/tax verification) to receive payouts.
   - Complete the EU DSA **Trader / Non-Trader** declaration (paid subscriptions generally require **Trader** status).
   - Host `PRIVACY_POLICY.md` and `TERMS_OF_SERVICE.md` at public HTTPS URLs and link the Privacy Policy URL in Play Console.
   - Complete **Data Safety** (declare Google Sign-In ID, optional user location text, optional social links, UGC/media uploads, friends/library items, audio/camera optional use, E2EE DMs, no ads, no data-broker selling, Sale/Transfer of App disclosure, and account deletion path), **Content Rating**, and **User-Generated Content** declarations (in-app report + 1-week ban + deletion are already implemented).
4. **Legal & Business Finalization:**
   - Have a licensed attorney review `LICENSE`, `PRIVACY_POLICY.md`, and `TERMS_OF_SERVICE.md`, and specify your governing state/country and legal entity name (consider forming an LLC and carrying cyber/tech liability insurance).

