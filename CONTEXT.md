# Project Context & Design Rules

Use this file to keep architecture, UI, and product decisions consistent across sessions.

## Identity
- **App Name:** Rabitar
- **Package Name:** `com.rabitar.app`
- **Target Platforms:** Android (Play Store, Min SDK 24 / Android 7.0+), Web App, Telegram Bot
- **Android Stack:** Kotlin + Jetpack Compose (Material 3)

## Core Product Pillars (Locked)
1. **Job Discovery:** India + International opportunities.
2. **Global Opportunities:** Visa sponsorship, relocation, fellowships, and remote jobs.
3. **Resume Intelligence & Country-Specific CV:** One master resume generates customized CVs formatted per country/employer (India, US, UK, EU).
4. **Personalized Outreach:** Distinct templates/tones for Recruiter, HR, Hiring Manager, and Referral.
5. **Approval-First Auto-Apply:** Always show preview and require explicit user approval before submission.
6. **Communication:** Android app + Web app + Telegram bot.
7. **Security:** Private storage, encryption, strict access control.
8. **Hybrid AI Routing:** Traditional matching algorithms + hosted free models (e.g., Gemini Flash) + selective paid APIs.
9. **Full Tracking:** Applications, referrals, and resume version history.

## Strict UI & Design Rules
- **Clean, Native Craft:** Follow `ui-ux-designer` (`.agents/skills/ui-ux-designer/SKILL.md`), `ui-ux-pro-max` (`pro-rules.md`), and `ui-skills` (`baseline-ui`) on every UI task — `>=48dp` touch targets, `>=4.5:1` contrast, `tabular-nums`, no unnecessary gradients, custom thin-stroke bottom nav icons.
- **Unified Light & Dark Modes:** Every screen uses `MaterialTheme.colorScheme` tokens (`Theme.kt`) with crisp `1dp` outline borders in Dark Mode (`#151513` bg, `#1E1F1D` surface, `#2E302C` outline).
- **Current Phase:** Phase 1.5 Complete; Phase 2+ will integrate Firebase and adapt patterns from `career-ops-hq/career-ops` (Map/scrapers/scoring) and `ai-job-search-dev/ai-job-search` (multi-agent CV critic loop/prompt-injection defense).
