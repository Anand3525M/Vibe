# Vibe — Campus Social Network (Android)

Native **Kotlin + Jetpack Compose** Android application rewritten from `Anand3525M/Vibe-demo` with **Material Design 3**, **Cloud Firestore**, **Google Sign-In**, **Firebase App Check**, and **Firebase AI Logic (Gemini)**.

## Features
- **Five-Tab Campus Architecture**: `Pulse` (feed + ephemeral 24h Vibes), `Hubs` (interest clubs), `Discover` (pseudonymous matching & progressive reveal requests), `Inbox` (messages, requests, and mutual 3-stage identity reveal), and `Me` (profile, moderation queue, and blocklist).
- **Google Sign-In & Zero-Trust Cloud Firestore**: Authenticated via Jetpack Credential Manager (`GetSignInWithGoogleOption`), storing per-user workspaces, posts, Vibes, conversations, reports, and blocks under strict owner-only Firestore security rules (`firestore.rules`).
- **Gemini AI Tools (Firebase AI Logic + App Check)**:
  - **AI Polish**: Refine campus posts and suggest tags cleanly.
  - **Suggest Hello**: Context-aware conversation icebreakers inside Inbox threads.
  - **Thread Recap**: Streaming discussion summaries on Pulse posts.
- **Safety & Privacy**: Progressive 3-stage identity reveal (`Masked` -> `Partial` -> `Full profile`), zero-permission Android Photo Picker (10 MB photo cap), and 3-distinct-reporter auto-hide moderation queue.

## Firestore Rules Testing
To verify `firestore.rules` locally with the Firebase Emulator Suite and Node.js:
```bash
firebase emulators:start --only firestore
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```
