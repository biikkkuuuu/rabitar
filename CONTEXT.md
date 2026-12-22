# Project Context & Design Rules

Use this file to keep architecture, UI, and product decisions consistent across sessions.

## Identity
- **App Name:** Rabitar
- **Package Name:** `com.rabitar.app`
- **Target Platform:** Android (Play Store)
- **Language / UI:** Kotlin + Jetpack Compose (Material 3)

## Strict Design Rules
- **No extra bloat:** Keep the UI minimal, clean, and true to the approved Dribbble reference (`Job search mobile app`). Do not add unrequested widgets, banners, or cluttered menus.
- **Color Palette (`Theme.kt`):**
  - Primary Accent (Lime): `#D4F637`
  - Soft Lime Gradient: `#E7F98B`
  - Dark Accent / Buttons / Featured Cards: `#121310`
  - Background: `#F3F4F0`
  - Card Surface: `#FFFFFF`
  - Muted Surface / Chips: `#E9EBE6`
  - Text Primary: `#121310`
  - Text Secondary: `#6E706B`

## Architecture Notes
- Backend is **Firebase** (Auth, Firestore, Storage, FCM).
- `app/google-services.json` is intentionally not committed; add it locally before enabling the `google-services` plugin in `app/build.gradle.kts`.
