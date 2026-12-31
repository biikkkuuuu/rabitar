---
phase: 3
plan: 04
completed_at: 2026-12-31T12:00:00Z
duration_minutes: 6
---

# Summary: Plan 3.04 — FastAPI v1 Routers, Resume Upload, Telegram Webhook & App Entrypoint

## Results
- 3/3 tasks completed
- All 7 planned files created
- All 12 OpenAPI routes registered and empirically verified end-to-end via `TestClient` (exit code 0)
- Zero secret values exposed in `/health`, responses, or logs
- Commits intentionally deferred per orchestrator instruction (parallel Wave 3 executors running — no `git commit`/`git push` executed)

## Tasks Completed
| Task | Description | Commit | Status |
|------|-------------|--------|--------|
| 1 | Implement jobs, profile, and secure resume upload routers (`jobs.py`, `profile.py`) | Deferred (parallel Wave 3) | ✅ |
| 2 | Implement AI, approval-first applications, and outreach routers (`ai.py`, `applications.py`, `outreach.py`) | Deferred (parallel Wave 3) | ✅ |
| 3 | Implement Telegram webhook router and FastAPI `main.py` entrypoint (`telegram.py`, `main.py`) | Deferred (parallel Wave 3) | ✅ |

## Deviations Applied
- [Rule 2 - Missing Critical] Gated `allow_paid_fallback` in `POST /api/v1/ai/chat` by `payload.allow_paid_fallback and settings.allow_paid_fallback` so clients cannot force paid-tier API spend when disabled server-side.
- [Rule 2 - Missing Critical] Added strict DOCX zip-bomb entry count (`<= 200`), per-entry uncompressed size (`<= 256 KB`), and total uncompressed size (`<= 2 MB`) caps, plus `dest_path.parent == upload_root` path-traversal assertion, and empty-file rejection in `POST /api/v1/resumes/upload`.
- [Rule 2 - Missing Critical] Escaped SQL `LIKE` wildcards (`\`, `%`, `_`) in `GET /api/v1/jobs?q=...` and bounded `job_id`/`app_id` length (`<= 64`).
- [Rule 3 - Verification Note] Installed `fastapi==0.170.8` stores included routers lazily as `_IncludedRouter` objects in `app.routes` without a `.path` attribute, so route registration was verified via `app.openapi()["paths"]` plus live `TestClient` HTTP calls covering every route.
- [Rule 3 - Environment] Used `backend\.venv\Scripts\python.exe` because `fastapi` is installed inside the project virtualenv rather than the global Python interpreter.

## Files Changed
- `backend/app/api/v1/jobs.py` - Added `GET /jobs` (filtered, LIKE-escaped, live rubric scoring via `score_job`, sorted by `match_score desc, updated_at desc`), `GET /jobs/{job_id}`, and `POST /jobs/sync` (delegating to `sync_all_jobs`), all with `response_model_by_alias=True`.
- `backend/app/api/v1/profile.py` - Added `GET /profile` (neutral empty PII defaults), `PUT /profile` (sanitized upsert), and hardened `POST /resumes/upload` (extension allowlist, bounded size check returning 413, PDF/DOCX magic-byte validation, zip-bomb-safe DOCX XML extraction, bounded zlib PDF stream decompression, UUID server-side storage path, `ResumeVersionModel` creation, and `"default"` profile update).
- `backend/app/api/v1/ai.py` - Added `load_profile_dict` helper, `POST /ai/chat` (top 15 jobs context + `generate_chat_reply`), and `POST /ai/cv-critic` (job resolution from `job` or `job_id` with 404 handling + `critique_cv`).
- `backend/app/api/v1/applications.py` - Added `GET /applications`, `POST /applications` (201, dedup by `job_id`, `filled_count` clamping), and `PATCH /applications/{app_id}` (404 when missing, `filled_count` clamping), both enforcing HTTP 400 when setting `stage="Applied"` without explicit approval.
- `backend/app/api/v1/outreach.py` - Added `POST /outreach/generate` resolving profile/job, invoking `generate_outreach_drafts`, persisting `ReferralDraftModel`, and returning `OutreachDraftOut`.
- `backend/app/api/v1/telegram.py` - Added `POST /telegram/webhook` with constant-time `hmac.compare_digest` check on `X-Telegram-Bot-Api-Secret-Token` (403 on mismatch when configured), `TelegramUserModel` upsert, `/start`/`/jobs`/`/status`/`/help`/fallback handlers, and token-safe `httpx.AsyncClient` reply delivery.
- `backend/app/main.py` - Assembled FastAPI `app` with lifespan (`init_db()` + conditional `seed_jobs_if_empty`), `CORSMiddleware` from `settings.cors_origins_list()`, `GET /health` (DB probe, job count, boolean config flags only), and all six `/api/v1` routers.

## Verification
- Task 1 router import & route check (`backend\.venv\Scripts\python.exe`): ✅ Passed (`['/jobs', '/jobs/{job_id}', '/jobs/sync']`, `['/profile', '/profile', '/resumes/upload']`)
- Task 2 router import & route check (`backend\.venv\Scripts\python.exe`): ✅ Passed (`['/ai/chat', '/ai/cv-critic']`, `['/applications', '/applications', '/applications/{app_id}']`, `['/outreach/generate']`)
- Task 3 OpenAPI route check (`fastapi 0.170.8`): ✅ Passed — 12 routes registered: `['/api/v1/ai/chat', '/api/v1/ai/cv-critic', '/api/v1/applications', '/api/v1/applications/{app_id}', '/api/v1/jobs', '/api/v1/jobs/sync', '/api/v1/jobs/{job_id}', '/api/v1/outreach/generate', '/api/v1/profile', '/api/v1/resumes/upload', '/api/v1/telegram/webhook', '/health']`
- End-to-end `TestClient` suite (isolated temp SQLite DB & temp upload dir): ✅ Passed
  - `/health`: 200, `jobsCount=6`, `geminiConfigured=false`, `telegramConfigured=false`, CORS `Access-Control-Allow-Origin` echoed, secret token absent
  - `/api/v1/jobs`, `/api/v1/jobs/{id}`, `/api/v1/jobs/sync`: 200 / 404 / filters (`region`, `hidden_only`, `min_score`, `q`)
  - `/api/v1/profile` GET/PUT: neutral empty PII defaults, live rubric `tier=Good Match` reflected on `/api/v1/jobs`
  - `/api/v1/resumes/upload`: `.exe` -> 400, bad `.pdf` magic -> 400, bad `.docx` magic -> 400, oversized `.txt` -> 413, `../../evil_cv.txt` saved as UUID `.txt` inside `upload_dir` with `kotlin`/`fastapi` extracted, valid `.docx` -> 200 with `python`/`react`, valid `.pdf` -> 200 with `kotlin`, 2.2 MB zip-bomb `.docx` -> 400
  - `/api/v1/ai/chat`: 200 (`LOCAL_RUBRIC`); `/api/v1/ai/cv-critic`: 200 (`overallScore=78`), missing `jobId` -> 404, inline `job` -> 200
  - `/api/v1/applications`: unapproved `POST` `stage="Applied"` -> 400; `Filling` -> 201 with `filledCount` clamped to `5`; dedup by `jobId`; unapproved `PATCH` to `Applied` -> 400; approved `PATCH` to `Applied` -> 200; missing id -> 404
  - `/api/v1/outreach/generate`: 200 with 4 personas (`Recruiter`, `HR`, `HiringManager`, `Referral`) persisted in `referral_drafts`; missing `jobId` -> 404
  - `/api/v1/telegram/webhook`: missing/wrong secret -> 403; valid secret with `/start`, `/jobs`, `/status`, `/help`, fallback text -> 200 (`handled=true`); non-message update -> 200 (`handled=false`); `telegram_users` persisted (`chat_id='42'`)

## Deferred / Out-of-Scope Notes
- Run `git add`/`git commit` for Plan 3.04 files once parallel Wave 3 executors finish.
- Starlette emits a deprecation warning that `TestClient` with `httpx` prefers `httpx2` (pre-existing dependency choice in `backend/requirements.txt`).
- `.gsd/STATE.md` was left untouched to avoid write conflicts with parallel Wave 3 executors.
