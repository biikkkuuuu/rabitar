# TODO.md — Pending Items

> Saved backlog split into autonomous work (can be executed without user setup) and user-dependent work (requires Firebase/Google/Telegram/Play Console credentials).
>
> Use `/add-todo` to add items, `/check-todos` to view.

## Format

```markdown
- [ ] Description `priority` — YYYY-MM-DD
- [x] Completed item `priority` — YYYY-MM-DD ✓ YYYY-MM-DD
```

## Priority Levels

| Level | Use For |
|-------|---------|
| `high` 🔴 | Blocking issues, urgent fixes |
| `medium` 🟡 | Normal priority (default) |
| `low` 🟢 | Nice-to-have, future ideas |

---

## Part A — Autonomous (No User Involvement Required)

- [x] Add live `ConnectivityManager` network monitor + automatic `Offline` state in `DataStateView` `high` — 2026-12-25 ✓ 2026-12-25
- [x] Add pull-to-refresh & list pagination scaffolding on `HomeScreen` / `BatchJobsSheet` `medium` — 2026-12-25 ✓ 2026-12-25
- [x] Add Android Keystore / encrypted local storage for sensitive session data (replacing plain `SharedPreferences` for API keys) `high` — 2026-12-25 ✓ 2026-12-25
- [x] Add Compose UI tests (`androidTest`) for Onboarding, Auth validation, Tinder swipe, and Auto-Apply preview `medium` — 2026-12-25 ✓ 2026-12-25
- [x] Add `HybridAiRouter` client/domain scaffolding + multi-agent CV critic prompt pipeline (`ai-job-search` & `career-ops` patterns) `medium` — 2026-12-25 ✓ 2026-12-25
- [x] Verify full `.\gradlew.bat assembleRelease` (R8/ProGuard + `lintVitalAnalyzeRelease`) `high` — 2026-12-25 ✓ 2026-12-25

## Part B — Requires User Involvement (Credentials / Console Setup)

- [ ] Add Firebase Console `google-services.json` + enable `com.google.gms.google-services` plugin `high` — 2026-12-25
- [ ] Configure real Firebase Auth (Google Sign-In SHA-1, Phone OTP, Email/Password) `high` — 2026-12-25
- [ ] Configure Cloud Firestore & encrypted Firebase Storage rules for Master CV `high` — 2026-12-25
- [ ] Configure Gmail OAuth client ID for real email sending `medium` — 2026-12-25
- [ ] Configure Telegram Bot token (`BotFather`) + Web App companion hosting `medium` — 2026-12-25
- [ ] Set up Google Play Console developer account, release signing keystore (`.jks`), Data Safety form, Privacy Policy URL, and `.aab` upload `high` — 2026-12-25

---

*Last updated: 2026-12-25*
