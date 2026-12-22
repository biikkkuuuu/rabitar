# Rabitar — Product & Engineering Plan

## Phase 1: Core UI, Interactive Flow & Build (Completed)
- [x] Kotlin + Jetpack Compose project setup (`com.rabitar.app`, Min SDK 24 / Android 7.0+, Target SDK 35)
- [x] Gradle wrapper (`8.11.1`) and Play Store release build configuration (R8/ProGuard)
- [x] Exact Dribbble theme palette (`#D4F637` Lime, `#121310` Dark, `#F3F4F0` Background)
- [x] Welcome screen (`OnboardingScreen`) with `Get Start >>>` pill CTA
- [x] Chat-style Onboarding Questions (Role, Field, Location, Current Stage) + Dashed Resume Upload + Live Parsing Animation + Extracted Skills Box (`OnboardingFlowScreen`)
- [x] Chat-style Home Feed with Resume Summary, Matched Job Cards, Hidden Job Cards, and 3-action bar (`Auto apply`, `Show link`, `Referral`)
- [x] Live Auto-Apply Form Filling Sheet (`0 of 7` progress ring, `From your resume` auto-filled fields) + Background Mini Progress Bar
- [x] 4-Tab Bottom Navigation (`Home`, `Applications` with live badge count, `Referrals`, `Profile`)
- [x] Interactive domain state (`JobRepository`, `Models.kt`) & verified Debug APK build (`assembleDebug` passing)

## Phase 2: Firebase Integration (Next)
- [ ] Add `google-services.json` and enable `google-services` plugin
- [ ] Firebase Auth (Google Sign-In & Email/Phone)
- [ ] Firestore collections: `users`, `jobs`, `applications`, `referrals`
- [ ] Firebase Storage for real PDF/DOCX resume uploads

## Phase 3: Job Feed & AI Matching
- [ ] Live job feed from Firestore with category & search filters
- [ ] Real resume parsing & profile-to-job match score calculation
- [ ] Live link opening & status sync (`Filling`, `Applied`, `Interview`, `Task`, `Offer`)

## Phase 4: Alerts & Automation
- [ ] Firebase Cloud Messaging (FCM) push notifications for new matching jobs
- [ ] WhatsApp alert & reminder integration (opt-in)
- [ ] AI resume tailoring & cold-email referral sending

## Phase 5: Play Store Launch
- [ ] App icon, splash screen, and adaptive icon assets
- [ ] Privacy Policy & Terms links in Profile/Settings
- [ ] Internal testing track on Google Play Console
- [ ] Production `.aab` release
