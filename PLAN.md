# Rabitar — Product & Engineering Plan

## Phase 1: Core UI & Navigation (Completed)
- [x] Kotlin + Jetpack Compose project setup (`com.rabitar.app`)
- [x] Exact theme palette (`#D4F637` Lime, `#121310` Dark, `#F3F4F0` Background)
- [x] Onboarding, Home, Search, Tracker, and Profile screens
- [x] Bottom navigation bar with active lime highlight
- [x] Play Store release build configuration (R8/ProGuard)

## Phase 2: Firebase Integration
- [ ] Add `google-services.json` and enable `google-services` plugin
- [ ] Firebase Auth (Google Sign-In & Email/Phone)
- [ ] Firestore collections: `users`, `jobs`, `applications`
- [ ] Firebase Storage for PDF resume uploads

## Phase 3: Job Feed & Matching
- [ ] Live job feed from Firestore with category & search filters
- [ ] Profile-to-job match score calculation
- [ ] Save/bookmark jobs and track application status (`Applied`, `Interview`, `Task`, `Offer`)

## Phase 4: Alerts & Automation
- [ ] Firebase Cloud Messaging (FCM) push notifications for new matching jobs
- [ ] WhatsApp alert integration (opt-in)
- [ ] Resume tailoring & quick-apply email drafts

## Phase 5: Play Store Launch
- [ ] App icon, splash screen, and adaptive icon assets
- [ ] Privacy Policy & Terms links in Profile/Settings
- [ ] Internal testing track on Google Play Console
- [ ] Production `.aab` release
