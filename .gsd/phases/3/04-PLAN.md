---
phase: 3
plan: 04
wave: 3
depends_on:
  - "01"
  - "02"
  - "03"
files_modified:
  - backend/app/api/v1/jobs.py
  - backend/app/api/v1/profile.py
  - backend/app/api/v1/ai.py
  - backend/app/api/v1/applications.py
  - backend/app/api/v1/outreach.py
  - backend/app/api/v1/telegram.py
  - backend/app/main.py
autonomous: true
gap_closure: false
must_haves:
  truths:
    - "All required endpoints are mounted and return valid JSON matching Pydantic schemas: /health, /api/v1/jobs, /api/v1/jobs/sync, /api/v1/ai/chat, /api/v1/ai/cv-critic, /api/v1/applications, /api/v1/outreach/generate, /api/v1/profile, /api/v1/resumes/upload, /api/v1/telegram/webhook"
    - "Approval-first auto-apply is enforced: transitioning an application to stage 'Applied' requires approved=true"
    - "Resume upload validates extension, size (<= MAX_UPLOAD_BYTES), and magic bytes, stores files under UUID names preventing path traversal, and extracts skills"
    - "Telegram webhook validates X-Telegram-Bot-Api-Secret-Token when configured via hmac.compare_digest and handles /start, /jobs, /status, /help"
    - "FastAPI lifespan runs init_db() and seeds curated starter jobs when DB is empty and AUTO_SEED_ON_EMPTY=true"
  artifacts:
    - "backend/app/api/v1/jobs.py, profile.py, ai.py, applications.py, outreach.py, telegram.py exist"
    - "backend/app/main.py exposes app with CORS, lifespan, /health, and all /api/v1 routers"
  key_links:
    - "jobs.py calls sync_all_jobs from scrapers.py and score_job from ai_router.py"
    - "ai.py calls generate_chat_reply from ai_router.py and critique_cv from cv_critic.py"
    - "outreach.py calls generate_outreach_drafts from services/outreach.py and persists ReferralDraftModel"
    - "profile.py extracts skills via app.core.sanitizer and persists UserProfileModel & ResumeVersionModel"
    - "telegram.py persists TelegramUserModel and queries JobModel/ApplicationModel"
---

# Plan 3.04: FastAPI v1 Routers, Resume Upload, Telegram Webhook & App Entrypoint

## Objective
Wire all Wave 2 services and SQLAlchemy 2.0 models into clean FastAPI v1 routers (`/api/v1/*`), `/health`, safe resume upload parsing, approval-first application tracking, and a Telegram bot webhook inside `backend/app/main.py`.

## Context
Load these files for context:
- `.gsd/phases/3/01-PLAN.md`
- `.gsd/phases/3/02-PLAN.md`
- `.gsd/phases/3/03-PLAN.md`
- `backend/app/core/config.py`
- `backend/app/core/sanitizer.py`
- `backend/app/db/database.py`
- `backend/app/db/models.py`
- `backend/app/schemas/schemas.py`

## Tasks

<task type="auto">
  <name>Implement jobs, profile, and secure resume upload routers</name>
  <files>
    backend/app/api/v1/jobs.py
    backend/app/api/v1/profile.py
  </files>
  <action>
    Create `jobs.py` and `profile.py` FastAPI routers emitting `response_model_by_alias=True`.

    Steps:
    1. In `backend/app/api/v1/jobs.py` (`APIRouter(prefix="/jobs", tags=["jobs"])`):
       - Helper `_profile_dict(db)` loading `UserProfileModel` id `"default"` (or empty dict if absent) and `_job_to_out(model, profile)` computing live rubric `match_score` and `tier` via `score_job` when profile has skills/field (otherwise preserving stored `match_score`).
       - `GET ""` (`JobListResponse`): query params `region`, `perk`, `country_format`, `q` (case-insensitive substring over title/company/location/description), `min_score` (0–100), `hidden_only: bool = False`, `offset: int = 0`, `limit: int = Query(default=20, ge=1, le=100)`. Sort by `match_score desc, updated_at desc`.
       - `GET "/{job_id}"` (`JobOut`): return 404 if missing.
       - `POST "/sync"` (`JobSyncResponse`): accepts optional `JobSyncRequest` body (defaults cleanly if omitted), calls `await sync_all_jobs(db, sources=..., max_per_source=..., use_seed_fallback=...)`, returns summary counts and safe error strings.
    2. In `backend/app/api/v1/profile.py` (`APIRouter(tags=["profile"])`):
       - `GET "/profile"` (`UserProfilePayload`): returns saved `"default"` `UserProfileModel` or empty neutral defaults matching Android `UserProfile` (no personal PII defaults!).
       - `PUT "/profile"` (`UserProfilePayload`): upserts `"default"` `UserProfileModel`, sanitizing text fields.
       - `POST "/resumes/upload"` (`ResumeUploadResponse`): multipart `file: UploadFile`, optional `country_format: str = Form("India")`:
         - Check extension in `{".pdf", ".docx", ".doc", ".txt"}` (else HTTP `400`).
         - Read bounded bytes `<= settings.max_upload_bytes + 1`; reject oversized with HTTP `413`.
         - Validate magic bytes for `.pdf` (`b"%PDF"`) and `.docx` (`b"PK\x03\x04"`) -> else HTTP `400`.
         - Extract text safely: for `.docx`, open via `zipfile.ZipFile` inspecting `word/document.xml` / headers / footers with strict max uncompressed byte cap (256 KB per entry, 2 MB total to prevent zip bombs!) and strip XML tags; for `.pdf`, extract printable ASCII runs + bounded `zlib.decompressobj().decompress(chunk, max_length=262144)` streams wrapped in `try/except zlib.error`; for `.txt`/`.doc`, decode UTF-8 ignoring invalid bytes.
         - Extract skills via `extract_skills(text)` (fallback to `["kotlin","python","java","html","css"]` only if none matched).
         - Store file under `Path(settings.upload_dir).resolve() / f"{uuid4().hex}{ext}"` (never trusting client filename in the path!). Keep only `Path(file.filename or "resume").name` as display `resume_name`.
         - Create a `ResumeVersionModel` row, update `"default"` profile `resume_name` + extracted `skills` + `preferred_cv_format`, return `ResumeUploadResponse`.

    AVOID: Saving uploaded files using raw `file.filename` (path traversal) or unbounded zip inflation (zip bomb).
    USE: UUID server filenames, magic-byte validation, bounded reads, and `response_model_by_alias=True`.
  </action>
  <verify>
    Run from `backend/`: `python -c "from app.api.v1.jobs import router as jr; from app.api.v1.profile import router as pr; print('Jobs routes:', [r.path for r in jr.routes]); print('Profile routes:', [r.path for r in pr.routes]); assert '/jobs/sync' in [r.path for r in jr.routes]; assert '/resumes/upload' in [r.path for r in pr.routes]"`
  </verify>
  <done>
    Jobs router exposes filtered list/detail/sync endpoints and Profile router exposes GET/PUT profile + hardened multipart resume upload with safe skill extraction.
  </done>
</task>

<task type="auto">
  <name>Implement AI, approval-first applications, and outreach routers</name>
  <files>
    backend/app/api/v1/ai.py
    backend/app/api/v1/applications.py
    backend/app/api/v1/outreach.py
  </files>
  <action>
    Create `ai.py`, `applications.py`, and `outreach.py` FastAPI routers emitting camelCase JSON (`response_model_by_alias=True`).

    Steps:
    1. In `backend/app/api/v1/ai.py` (`APIRouter(prefix="/ai", tags=["ai"])`):
       - `POST "/chat"` (`AiChatResponse`): loads profile from request or DB `"default"`, loads up to 15 top jobs from DB as context, invokes `await generate_chat_reply(...)`, returns `AiChatResponse`.
       - `POST "/cv-critic"` (`CvCriticResponse`): loads profile from request or DB `"default"`, resolves target job from `payload.job` OR `db.get(JobModel, payload.job_id)` (404 if `job_id` supplied but missing; neutral empty job if neither supplied), calls `await critique_cv(...)`, returns `CvCriticResponse`.
    2. In `backend/app/api/v1/applications.py` (`APIRouter(prefix="/applications", tags=["applications"])`):
       - `GET ""` (`list[ApplicationOut]`): ordered newest first (`created_at desc`).
       - `POST ""` (`ApplicationOut`, status 201): enforce Rabitar's approval-first pillar! If `payload.stage.lower() == "applied"` and not `payload.approved`, raise `HTTPException(status_code=400, detail="Explicit user approval is required before submission.")`. Deduplicate by `job_id` (updating existing record or creating new `ApplicationModel`).
       - `PATCH "/{app_id}"` (`ApplicationOut`): 404 if missing; enforce same approval guard when setting `stage="Applied"` unless `payload.approved is True` or existing record was already `approved`. Clamp `filled_count` to `0..total_questions`.
    3. In `backend/app/api/v1/outreach.py` (`APIRouter(prefix="/outreach", tags=["outreach"])`):
       - `POST "/generate"` (`OutreachDraftOut`): resolves job from `job_id` (404 if supplied and missing) or request fields (`company`, `role`, `country_format`, `global_perk`), resolves profile from request or DB, invokes `await generate_outreach_drafts(...)`, persists `ReferralDraftModel`, returns `OutreachDraftOut`.

    AVOID: Allowing unapproved auto-submit transitions to `"Applied"` or leaking stack traces on malformed IDs.
    USE: Explicit HTTP 400 approval guard, HTTP 404 for unknown resource IDs, and `response_model_by_alias=True`.
  </action>
  <verify>
    Run from `backend/`: `python -c "from app.api.v1.ai import router as ar; from app.api.v1.applications import router as appr; from app.api.v1.outreach import router as orr; print('AI:', [r.path for r in ar.routes]); print('Apps:', [r.path for r in appr.routes]); print('Outreach:', [r.path for r in orr.routes]); assert '/ai/cv-critic' in [r.path for r in ar.routes]; assert '/outreach/generate' in [r.path for r in orr.routes]"`
  </verify>
  <done>
    AI chat, 3-stage CV critic, approval-first applications, and 4-persona outreach routers import cleanly with expected paths and response models.
  </done>
</task>

<task type="auto">
  <name>Implement Telegram webhook router and FastAPI main.py entrypoint</name>
  <files>
    backend/app/api/v1/telegram.py
    backend/app/main.py
  </files>
  <action>
    Create the Telegram bot webhook router and assemble the complete FastAPI application in `backend/app/main.py`.

    Steps:
    1. In `backend/app/api/v1/telegram.py` (`APIRouter(prefix="/telegram", tags=["telegram"])`):
       - `POST "/webhook"` (`TelegramWebhookResponse`):
         - If `settings.telegram_webhook_secret` is non-empty, read header `X-Telegram-Bot-Api-Secret-Token` and compare via `hmac.compare_digest` — return HTTP `403` on mismatch/missing.
         - Safely extract `message` (or `edited_message`), `chat.id`, `from.username`, `from.first_name`, and `text`. If no text/chat (e.g., non-message update), return `TelegramWebhookResponse(ok=True, handled=False)`.
         - Upsert `TelegramUserModel` in DB (`chat_id`, `username`, `first_name`, `last_command`, `updated_at`).
         - Handle commands:
           - `/start` -> welcome message explaining Rabitar alerts and listing `/jobs`, `/status`, `/help`.
           - `/jobs` -> top 5 jobs from `JobModel` (`title · company · region/perk · salary`).
           - `/status` -> application counts by stage from `ApplicationModel`.
           - `/help` -> command list.
           - Any other text -> concise fallback prompting `/jobs` or `/status`.
         - If `settings.telegram_bot_token` is configured, attempt async `httpx.AsyncClient.post(f"https://api.telegram.org/bot{token}/sendMessage", json={"chat_id": chat_id, "text": reply_text})` wrapped in safe try/except (never log token or crash webhook on transient Telegram failure) setting `delivered=True/False`.
    2. In `backend/app/main.py`:
       - Define `@asynccontextmanager async def lifespan(app: FastAPI)`: call `init_db()`; if `settings.auto_seed_on_empty` is True, open a short `SessionLocal()` session and call `seed_jobs_if_empty(db)`.
       - Instantiate `app = FastAPI(title="Rabitar API", version="0.1.0", lifespan=lifespan)`.
       - Attach `CORSMiddleware` with `allow_origins=settings.cors_origins_list()`, `allow_credentials=True`, `allow_methods=["GET","POST","PUT","PATCH","DELETE","OPTIONS"]`, `allow_headers=["*"]`.
       - Register `GET "/health"` (`HealthResponse`): execute `SELECT 1`, count `JobModel`, return `status="ok"`, `database="ok"`, `jobs_count`, `gemini_configured=bool(settings.gemini_api_key)`, `telegram_configured=bool(settings.telegram_bot_token)`, `version="0.1.0"`.
       - Mount `jobs`, `profile`, `ai`, `applications`, `outreach`, `telegram` routers under prefix `"/api/v1"`.

    AVOID: Returning `gemini_api_key` or `telegram_bot_token` values in `/health`, or skipping constant-time secret comparison on `/telegram/webhook`.
    USE: `hmac.compare_digest`, lifespan startup seeding, explicit CORS origins, and boolean config flags in `/health`.
  </action>
  <verify>
    Run from `backend/`: `python -c "from app.main import app; paths = {r.path for r in app.routes}; required = {'/health','/api/v1/jobs','/api/v1/jobs/sync','/api/v1/ai/chat','/api/v1/ai/cv-critic','/api/v1/applications','/api/v1/outreach/generate','/api/v1/profile','/api/v1/resumes/upload','/api/v1/telegram/webhook'}; missing = required - paths; assert not missing, f'Missing routes: {missing}'; print('All routes registered:', len(required))"`
  </verify>
  <done>
    FastAPI `app` mounts all 10 required endpoints cleanly with CORS, lifespan DB init/seeding, `/health` status probe, and secret-checked Telegram webhook.
  </done>
</task>

## Must-Haves
- [ ] All 10 required routes mounted and verified on `app.routes`
- [ ] Approval-first guard enforced on `POST /api/v1/applications` and `PATCH /api/v1/applications/{app_id}`
- [ ] Resume upload hardened against path traversal, invalid MIME/magic bytes, oversized files, and zip bombs
- [ ] Telegram webhook validates secret header via `hmac.compare_digest` and persists subscribers

## Verification
- [ ] All 3 task `<verify>` commands pass cleanly with exit code 0 inside `backend/`

## Success Criteria
- [ ] All tasks verified passing
- [ ] Must-haves confirmed
- [ ] Zero secret values exposed in `/health`, logs, or exceptions
