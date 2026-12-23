# STACK.md — Rabitar

**Last updated:** 2026-12-23

- **Platform:** Android (Min SDK 24 / Android 7.0+, Target SDK 35)
- **Language:** Kotlin 2.0.21
- **UI:** Jetpack Compose + Material 3 (Compose BOM `2024.12.01`)
- **Build System:** Gradle `8.11.1` (KTS), AGP `8.7.3`, R8/ProGuard enabled on `release`
- **Client AI:** Google Gemini REST API (`gemini-2.5-flash`) via `HttpURLConnection`
- **Local Persistence:** `SharedPreferences` (`SessionManager`)
- **Planned Backend:** Firebase (Auth, Cloud Firestore, Storage, FCM), Telegram Bot, Web Companion
