# Vibe — Campus Social Network (Android)

Native **Kotlin + Jetpack Compose** Android application built with **Material Design 3**, **Cloud Firestore**, **Google Sign-In (Jetpack Credential Manager)**, **WorkManager**, and an optional **Cloudflare Worker + Telegram Media Relay**.

## Features
- **Five-Tab Campus Architecture**:
  - **Pulse**: Campus feed with topic filters (`For you`, `After-Dark 🌙`, `Blind match 💌`, `Confessions`, `Meetups`, `Study buddies`, etc.) and ephemeral 24-hour **Active Vibes**.
  - **Hubs**: Topic-based campus clubs with pinned events, membership toggles, custom hub creation, and quick posts.
  - **Discover**: Pseudonymous **Stage 1** matching with compatibility scores, intent/year filters, and a **Blind Match Deck**.
  - **Inbox**: Context-attached requests, zero-knowledge anonymous post/comment DM invites, and **3-stage mutual-consent identity reveal** (`Masked` -> `Partial` -> `Full profile`).
  - **Me**: Live campus profile editor, 18+ / sensitivity blur controls, discreet notification toggles, verified-admin moderation queue, and blocklist management.
- **Pan-India College Catalog**: 550+ built-in Indian colleges grouped by City Cluster, optional academic email badge verification, and custom college onboarding.
- **Privacy & Safety Guardrails**:
  - `FLAG_SECURE` screenshot/screen-recording blocking inside Stage 1–2, Blind Match, and After-Dark chats.
  - X-style sensitivity blur gates (`Sensitive media`, `18+ After-Dark`, `Mental health / heavy`).
  - Automatic hiding at **3 distinct reporters** and moderation finality restricted to verified campus admins (`request.auth.token.admin == true`).
  - Client-side safety filter blocking phone numbers, UPI IDs, and external links before submission.
- **Zero-Permission Media Picker & Cloud Relay**:
  - Uses Android Photo Picker (`PickVisualMedia`) with 10 MB photo / 20 MB video caps.
  - Supports a `$0` Cloudflare Worker proxy (`TELEGRAM_PROXY_URL`) so Telegram Bot tokens never ship inside client APKs.

## Setup

### 1. Prerequisites
- Android Studio (JDK 21, Android SDK 36)
- A Firebase project with **Cloud Firestore** (named database configured in `app/src/main/res/values/firebase_applet_config.xml`) and **Firebase Auth (Google Sign-In)** enabled
- `app/google-services.json` matching `com.aistudio.vibe.kmpvzx` and your signing SHA-1/SHA-256

### 2. Environment Secrets
Copy `.env.example` to `.env` (never commit `.env`):

```bash
cp .env.example .env
```

Recommended production configuration (keeps bot tokens off the APK):
- Set `TELEGRAM_PROXY_URL=https://<your-worker>.workers.dev` in `.env`
- Store `TELEGRAM_BOT_TOKEN` and `TELEGRAM_CHAT_ID` as runtime secrets inside your Cloudflare Worker

*(For local testing without a proxy, you may set `TELEGRAM_BOT_TOKEN` and `TELEGRAM_CHAT_ID` directly in `.env`.)*

## Build & Verification

```bash
# Build debug APK
./gradlew :app:assembleDebug

# Run JVM unit + Robolectric Compose UI tests
./gradlew :app:testDebugUnitTest

# Run Firestore Security Rules unit tests via Firebase Emulator Suite
firebase emulators:exec --only firestore "node --test firestore.test.js"
```
