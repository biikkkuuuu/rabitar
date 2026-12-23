# Rabitar — Product & Engineering Plan

## Master Feature Matrix
| Feature | Rabitar Implementation |
| :--- | :--- |
| **Job discovery** | India + international opportunities |
| **Global opportunities** | Visa sponsorship, relocation, fellowships, remote jobs |
| **Resume intelligence** | Ek master resume se har job ka customized CV |
| **Country-specific CV** | Employer aur country ke according formatting (US, EU/Europass, UK, India) |
| **Personalized outreach** | Recruiter, HR, hiring manager aur referral ke liye alag messages |
| **Auto-apply** | Preview aur user approval ke baad submission |
| **Communication** | Telegram bot + web app (plus Android app) |
| **Security** | Private storage, encryption, access control |
| **AI routing** | Traditional algorithms + hosted free models + selective paid APIs |
| **Tracking** | Applications, referrals aur resume version history |

---

## Phase 1: Core UI & Interactive Experience (Current `v0.1.0`)
- [x] Kotlin + Jetpack Compose project setup (`com.rabitar.app`, Min SDK 24 / Android 7.0+, Target SDK 35)
- [x] Gradle wrapper (`8.11.1`), Play Store R8/ProGuard config, adaptive launcher icon
- [x] Light & Dark theme system (`Theme.kt`, `Appearance: Light | Dark` persisted in `SessionManager`)
- [x] Welcome screen (`OnboardingScreen`) + Chat-style Onboarding Questions & Resume Upload/Parsing (`OnboardingFlowScreen`)
- [x] Home chat feed (`HomeScreen`) with swipeable job deck, `BatchJobsSheet`, `ConnectGmailSheet`, and live `Gemini 2.5 Flash` AI chat (`AiChatService`)
- [x] Live Auto-Apply form-filling sheet (`AutoApplySheet`) + background mini progress bar
- [x] 4-tab bottom navigation (`Home`, `Applications`, `Referrals`, `Profile`) with custom icons & directional slide transitions
- [x] **UI Polish for Master Features:**
  - [x] Tinder-style swipeable match/skip job deck + accessible button alternatives
  - [x] Global opportunity badges & filters (`India`, `Global`, `Visa Sponsored`, `Fellowship`)
  - [x] Auto-Apply **Preview & User Approval** screen before submission
  - [x] Country-specific CV formatter & **Resume Version History** view
  - [x] Outreach persona selector (`Recruiter`, `HR`, `Hiring Manager`, `Referral`)

## Phase 2: Backend, Security & Storage
- [ ] Firebase Auth + Access Control + Firestore Security Rules
- [ ] Private encrypted storage for Master Resume & tailored CV versions
- [ ] Telegram Bot + Web App companion sync

## Phase 3: AI Routing & Job Aggregation Engine
- [ ] Hybrid AI Router: Traditional keyword/BM25 scoring → Hosted free models (Gemini Flash / Groq) → Selective paid APIs for complex tailoring
- [ ] India + International scraper (LinkedIn, Internshala, Wellfound, YC, Visa/Fellowship boards)

## Phase 4: Outreach, Auto-Apply & Alerts
- [ ] Gmail OAuth submission strictly after user preview & approval
- [ ] Telegram Bot instant alerts & conversational commands
- [ ] Resume version tracking per submitted application

## Phase 5: Play Store Launch
- [ ] Privacy Policy, Data Safety form & Play Console internal testing
- [ ] Production `.aab` release
