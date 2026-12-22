# Rabitar

> **Smart Job & Internship Discovery for Students and Early-Career Talent in India.**

Rabitar is a mobile-first Android application (Android 7.0+ / API 24+) built with **Kotlin** and **Jetpack Compose**, designed to surface curated jobs, hidden off-campus openings, and internships with a clean, conversational experience.

---

## Current Progress (`v0.1.0` — UI Complete & Build Verified)
- **Welcome & Conversational Onboarding:** Pre-resume preference questions (Role, Field, Location, Stage) + dashed resume upload + live parsing animation + extracted skills box.
- **Home Feed & Hidden Jobs:** Clean chat-style feed with matched job cards, hidden job badges, and `Auto apply` / `Show link` / `Referral` actions.
- **Live Auto-Apply Experience:** Interactive form-filling progress sheet (`0 of 7` ring, `From your resume` auto-filled fields) + floating background mini progress bar.
- **Applications, Referrals & Profile:** 4-tab bottom navigation with live application badge count, referral drafts, and resume/skills profile screen.
- **Verified Build:** `./gradlew assembleDebug` builds cleanly with Gradle `8.11.1`.

---

## Tech Stack
| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin |
| **UI Framework** | Jetpack Compose (Material 3) |
| **Backend (Planned)** | Firebase (Auth, Firestore, Storage, FCM) |
| **Build & CI** | Gradle 8.11.1 (KTS), ProGuard/R8, GitHub Actions |
| **Compatibility** | Android 7.0+ (Min SDK 24, Target SDK 35) |

---

## Project Structure
```text
app/src/main/java/com/rabitar/app/
├── MainActivity.kt                  # Entry point, 4-tab nav & auto-apply overlay
├── data/
│   ├── model/Models.kt              # Job, ApplicationItem, ReferralDraft, UserProfile
│   └── repository/Repositories.kt   # Interactive job, application & referral state
├── navigation/Routes.kt             # Route definitions
└── ui/
    ├── components/Components.kt     # Chat bubbles, dashed cards, job cards, mini progress bar
    ├── theme/Theme.kt               # Color palette & typography
    └── screens/
        ├── OnboardingScreen.kt      # Welcome ("Get Start >>>") screen
        ├── OnboardingFlowScreen.kt  # Questions + Resume upload + parsing + skills
        ├── HomeScreen.kt            # Chat-style job & hidden job feed
        ├── AutoApplySheet.kt        # Live form-filling sheet
        ├── TrackerScreen.kt         # Applications timeline & featured card
        ├── ReferralsScreen.kt       # Referral message drafts
        ├── SearchScreen.kt          # Profile match & platform discovery
        └── ProfileScreen.kt         # Resume PDF, skills, experience & education
```

---

## Getting Started
1. Clone the repository:
   ```bash
   git clone https://github.com/biikkkuuuu/rabitar.git
   ```
2. Open the `rabitar` folder in **Android Studio** (or build via `./gradlew assembleDebug`).
3. To connect Firebase later: add `google-services.json` into `app/` and uncomment `id("com.google.gms.google-services")` in `app/build.gradle.kts`.

---

## Roadmap & Version
- **Roadmap:** See [PLAN.md](PLAN.md) for Phase 1–5 progress.
- **Version:** `0.1.0` — See [CHANGELOG.md](CHANGELOG.md) for details.
