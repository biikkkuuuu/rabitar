# Changelog

All notable changes to **Rabitar** will be documented in this file.

## [0.1.0] - 2026-12-22
### Added
- Initial Android project setup with Kotlin & Jetpack Compose (`com.rabitar.app`, Android 7.0+ / API 24–35).
- Gradle Wrapper `8.11.1` and Play Store release build configuration (R8/ProGuard).
- Dribbble-matched UI theme (`#D4F637` Lime, `#121310` Dark, `#F3F4F0` Background).
- Welcome screen (`OnboardingScreen`) and chat-style Onboarding Questions + Resume Upload/Parsing flow (`OnboardingFlowScreen`).
- Home feed (`HomeScreen`) with matched & hidden job cards (`Components.kt`).
- Live Auto-Apply form-filling sheet (`AutoApplySheet`) with background mini progress bar and live badge count on `Applications`.
- `TrackerScreen` (Applications), `ReferralsScreen`, `SearchScreen`, and `ProfileScreen`.
- Domain models (`Models.kt`) and interactive repository (`Repositories.kt`).
- Project documentation (`README.md`, `PLAN.md`, `CONTEXT.md`, `PRIVACY_POLICY.md`, `CONTRIBUTING.md`, `SECURITY.md`) and GitHub Actions CI.

### Fixed & Verified
- Fixed Material `ArrowOutward` icon imports across `Components.kt`, `SearchScreen.kt`, and `TrackerScreen.kt`.
- Verified `./gradlew assembleDebug` compiles cleanly (`BUILD SUCCESSFUL`).
