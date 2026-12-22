# Rabitar

A clean, mobile-first job and internship discovery app built for students and early-career candidates in India.

## Tech Stack
- **Language:** Kotlin
- **UI:** Jetpack Compose (Material 3)
- **Navigation:** Jetpack Navigation Compose
- **Backend:** Firebase (Auth, Cloud Firestore, Storage, Cloud Messaging)
- **Target:** Android (Min SDK 24, Target SDK 35)

## Project Structure
```text
app/src/main/java/com/rabitar/app/
├── MainActivity.kt              # Entry point, bottom navigation & tab host
└── ui/
    ├── theme/
    │   └── Theme.kt             # Color palette & typography
    └── screens/
        ├── OnboardingScreen.kt  # Get Started screen
        ├── HomeScreen.kt        # Job feed, filters & categories
        ├── SearchScreen.kt      # Profile match, sources & recommendations
        ├── TrackerScreen.kt     # Application timeline & saved jobs
        └── ProfileScreen.kt     # Resume PDF, skills, experience & education
```

## Setup
1. Open the `rabitar` folder in Android Studio.
2. Add your `google-services.json` from Firebase Console into `app/`.
3. Uncomment `id("com.google.gms.google-services")` in `app/build.gradle.kts`.
4. Sync Gradle and run on an Android device or emulator.

## Release Build (Play Store)
- ProGuard / R8 minification and resource shrinking are enabled in `app/build.gradle.kts` (`release` buildType).
- Configure your signing keystore in `local.properties` or Android Studio **Generate Signed Bundle / APK** before uploading `.aab` to Google Play Console.
