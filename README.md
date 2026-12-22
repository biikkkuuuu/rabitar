# Rabitar

> **Smart Job & Internship Discovery for Students and Early-Career Talent in India.**

Rabitar is a mobile-first Android application built with **Kotlin** and **Jetpack Compose**, designed to surface curated jobs, off-campus drives, and internships with a clean, distraction-free experience.

---

## Key Features
- **Curated Job Feed:** Discover internships, remote roles, and entry-level openings with category filters.
- **Smart Search & Match:** Profile-to-job match scoring and multi-source job discovery.
- **Application Tracker:** Keep track of interviews, tasks, and saved opportunities in one place.
- **Resume & Profile:** Manage your PDF resume, skills, work experience, and education.

---

## Tech Stack
| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin |
| **UI Framework** | Jetpack Compose (Material 3) |
| **Navigation** | Jetpack Navigation Compose |
| **Backend** | Firebase (Auth, Firestore, Storage, FCM) |
| **Build & CI** | Gradle (KTS), ProGuard/R8, GitHub Actions |
| **Target SDK** | Android 15 (API 35) / Min SDK 24 |

---

## Project Structure
```text
app/src/main/java/com/rabitar/app/
├── MainActivity.kt              # Entry point & bottom navigation host
├── data/
│   ├── model/                   # Data classes (Job, UserProfile, Application)
│   └── repository/              # Firebase Auth, Firestore & Storage repositories
├── navigation/                  # App routes & navigation graph
└── ui/
    ├── components/              # Reusable UI components (cards, chips, buttons)
    ├── theme/
    │   └── Theme.kt             # Color palette & typography
    └── screens/
        ├── OnboardingScreen.kt  # Get Started screen
        ├── HomeScreen.kt        # Job feed, filters & categories
        ├── SearchScreen.kt      # Profile match, sources & recommendations
        ├── TrackerScreen.kt     # Application timeline & saved jobs
        └── ProfileScreen.kt     # Resume PDF, skills, experience & education
```

---

## Getting Started
1. Clone the repository:
   ```bash
   git clone https://github.com/biikkkuuuu/rabitar.git
   ```
2. Open the `rabitar` folder in **Android Studio**.
3. Add your `google-services.json` from Firebase Console into `app/`.
4. Uncomment `id("com.google.gms.google-services")` in `app/build.gradle.kts`.
5. Sync Gradle and run on an Android device or emulator.

---

## Roadmap
See [PLAN.md](PLAN.md) for the full phase-wise product & engineering roadmap.

## Version
Current Version: **0.1.0** — See [CHANGELOG.md](CHANGELOG.md) for details.
