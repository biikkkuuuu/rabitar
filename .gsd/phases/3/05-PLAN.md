---
phase: 3
plan: 05
wave: 4
depends_on:
  - "01"
  - "02"
  - "03"
  - "04"
files_modified:
  - backend/pytest.ini
  - backend/tests/__init__.py
  - backend/tests/conftest.py
  - backend/tests/test_scrapers.py
  - backend/tests/test_ai_and_cv.py
  - backend/tests/test_api_endpoints.py
autonomous: true
gap_closure: false
must_haves:
  truths:
    - "All backend unit and FastAPI TestClient tests run fast and deterministically offline with zero real network requests"
    - "Tests isolate SQLite via per-test temp DB / StaticPool so real rabitar.db is never modified"
    - "Coverage spans sanitizer/scrapers, Hybrid AI Router/rubric/CV critic/outreach, and every required FastAPI endpoint including negative/security cases"
    - "python -m pytest -v passes 100% inside backend/"
  artifacts:
    - "backend/pytest.ini configures pythonpath and asyncio settings"
    - "backend/tests/conftest.py provides isolated db_session and client fixtures"
    - "backend/tests/test_scrapers.py, test_ai_and_cv.py, and test_api_endpoints.py exist and pass"
  key_links:
    - "conftest.py overrides get_db dependency on app imported from app.main"
    - "test_scrapers.py and test_api_endpoints.py mock external HTTP calls using httpx.MockTransport"
---

# Plan 3.05: Backend Pytest Suite (Unit + FastAPI Integration Tests)

## Objective
Create a comprehensive, fast, deterministic offline `pytest` suite in `backend/tests/` verifying prompt-injection sanitization, all 5 scraper adapters + deduplication/upsert, deterministic 1–5 scoring rubric, Hybrid AI Router + mocked Gemini Flash, 3-stage CV critic, 4-persona outreach, and every FastAPI endpoint (including security checks on resume upload, approval-first applications, and Telegram webhook secret verification).

## Context
Load these files for context:
- `.gsd/phases/3/01-PLAN.md`
- `.gsd/phases/3/02-PLAN.md`
- `.gsd/phases/3/03-PLAN.md`
- `.gsd/phases/3/04-PLAN.md`
- `backend/app/main.py`
- `backend/app/services/scrapers.py`
- `backend/app/services/ai_router.py`
- `backend/app/services/cv_critic.py`
- `backend/app/services/outreach.py`

## Tasks

<task type="auto">
  <name>Create pytest config, isolated DB/TestClient fixtures, and scraper unit tests</name>
  <files>
    backend/pytest.ini
    backend/tests/__init__.py
    backend/tests/conftest.py
    backend/tests/test_scrapers.py
  </files>
  <action>
    Configure offline deterministic pytest fixtures and thoroughly test sanitization and scrapers.

    Steps:
    1. Create `backend/pytest.ini`:
       ```ini
       [pytest]
       pythonpath = .
       testpaths = tests
       asyncio_mode = auto
       ```
    2. Create `backend/tests/conftest.py`:
       - Fixture `db_session` creating an isolated SQLite DB per test (`tmp_path / "test_rabitar.db"` with `check_same_thread=False`), calling `init_db(engine)`, yielding a session, closing/disposing cleanly.
       - Fixture `client(db_session, tmp_path, monkeypatch)`:
         - Point `settings.upload_dir` to `str(tmp_path / "uploads")`
         - Clear `settings.gemini_api_key`, `settings.telegram_bot_token`, `settings.telegram_webhook_secret` by default (tests that want secrets set them via `monkeypatch`)
         - Set `settings.auto_seed_on_empty = False` inside the test client fixture (so FastAPI lifespan never opens the default `./rabitar.db` via `SessionLocal()`!), patch `app.main.init_db` to a no-op during `TestClient(app)` startup, seed `SEED_JOBS` directly into `db_session` when needed, and override `app.dependency_overrides[get_db]` to yield `db_session` (cleaning up `app.dependency_overrides.clear()` on teardown so tests never leak state or touch `rabitar.db`!).
    3. Create `backend/tests/test_scrapers.py`:
       - `test_sanitize_job_text_strips_html_scripts_and_injections` (checks `<script>`, `<!-- -->`, `<|system|>`, zero-width chars, `Ignore previous instructions`, `You are now`, maxLength truncation).
       - `test_extract_skills_boundary_safe` (`c++`, `c#`, `jetpack compose`, `fastapi`, ignores `"java"` inside `"javascript"` when only `"javascript"` present).
       - `test_remotive_arbeitnow_remoteok_normalization` (using `httpx.MockTransport` — verifies India/Global/EU/US tagging, `Visa Sponsored`, RemoteOK `[0]` metadata skipping, safe `https://` URL filtering rejecting `javascript:` links).
       - `test_greenhouse_and_lever_hidden_job_and_slug_validation` (verifies `is_hidden_job=True`, rejects `../evil` and `https://evil.com`).
       - `test_deduplicate_prefers_richer_record_and_upsert_preserves_is_saved`.
       - `test_sync_all_jobs_isolates_source_failure_and_seeds_when_empty`.

    AVOID: Making any real external HTTP request or writing to `backend/rabitar.db`.
    USE: `httpx.MockTransport`, `tmp_path` SQLite DB, and `monkeypatch` for clean isolation.
  </action>
  <verify>
    Run from `backend/`: `python -m pytest tests/test_scrapers.py -v`
  </verify>
  <done>
    All scraper and sanitizer tests pass offline in under 2 seconds with zero external calls.
  </done>
</task>

<task type="auto">
  <name>Create unit tests for AI Router, scoring rubric, 3-stage CV critic, and outreach generator</name>
  <files>
    backend/tests/test_ai_and_cv.py
  </files>
  <action>
    Write focused unit tests in `backend/tests/test_ai_and_cv.py`.

    Steps:
    1. Scoring rubric tests:
       - `test_score_job_strong_match_india_fresher` (verifies exact weighted math, `overall_score >= 4.2`, `tier == "Strong Match"`, `match_percent` in `[20, 99]`).
       - `test_score_job_stretch_senior_mismatch` (fresher profile vs senior role scores low, `tier == "Stretch"`).
       - `test_score_job_sanitizes_injection_in_title_and_reason`.
    2. Hybrid AI Router tests:
       - `test_decide_route_matrix` (`JOB_MATCH_SCORE` always `LOCAL_RUBRIC`, offline -> `LOCAL_RUBRIC`, `prefer_local` -> `LOCAL_RUBRIC`, free key -> `FREE_GEMINI_FLASH` with local fallback, `allow_paid_fallback` + complex task includes `PAID_FALLBACK`).
       - `test_generate_chat_reply_mocked_gemini_success` (`httpx.MockTransport` verifies `system_instruction` received sanitized context and returns model text with `provider_used == FREE_GEMINI_FLASH`).
       - `test_generate_chat_reply_falls_back_on_http_500_without_leaking_key` (asserts secret key string is absent from reply).
    3. 3-stage CV critic tests:
       - `test_critique_cv_strong_profile_scores_high`.
       - `test_critique_cv_weak_profile_flags_all_three_stages_and_caps_action_items_at_5`.
       - `test_critique_cv_rejects_invalid_country_format_and_sanitizes_job_context`.
    4. Outreach tests:
       - `test_generate_outreach_returns_all_four_exact_persona_keys` (`Recruiter`, `HR`, `HiringManager`, `Referral`), all distinct strings, visa/country adaptation for `India`/`US`/`UK`/`EU`.
       - `test_generate_outreach_ai_polish_fallback_on_malformed_json`.

    AVOID: Calling the real Gemini API or requiring `GEMINI_API_KEY` to be set.
    USE: `httpx.MockTransport` for HTTP success/error simulation.
  </action>
  <verify>
    Run from `backend/`: `python -m pytest tests/test_ai_and_cv.py -v`
  </verify>
  <done>
    All scoring rubric, AI router, CV critic, and outreach tests pass deterministically offline.
  </done>
</task>

<task type="auto">
  <name>Create FastAPI TestClient integration tests covering all required endpoints and run full pytest suite</name>
  <files>
    backend/tests/test_api_endpoints.py
  </files>
  <action>
    Write FastAPI integration tests in `backend/tests/test_api_endpoints.py` and run the entire backend suite.

    Steps:
    1. `test_health_endpoint`: checks 200, `status == "ok"`, `database == "ok"`, boolean flags `geminiConfigured`/`telegramConfigured`, zero secret strings in JSON.
    2. `test_jobs_list_filters_and_detail`: seeds jobs, checks camelCase keys (`regionTag`, `globalPerk`, `countryFormat`, `matchScore`, `isHiddenJob`), tests `region=India`, `perk=Visa Sponsored`, `q=...`, `limit/offset`, and 404 on unknown ID.
    3. `test_jobs_sync_endpoint_mocked`: monkeypatches `httpx.AsyncClient` or `sync_all_jobs` source fetchers so `POST /api/v1/jobs/sync` returns `inserted/updated/totalJobs` cleanly offline.
    4. `test_profile_get_put_roundtrip`: checks neutral defaults, updates profile with `PUT /api/v1/profile`, verifies persistence on `GET`.
    5. `test_resume_upload_valid_txt_and_security_rejections`:
       - valid `.txt` upload containing `"Kotlin, Python, FastAPI"` returns 200, extracts skills, stores UUID filename under `tmp_path/uploads` (not original filename like `../../evil.txt`)
       - invalid `.exe` extension returns 400
       - fake `.pdf` missing `%PDF` magic bytes returns 400
       - oversized upload (> `max_upload_bytes`) returns 413.
    6. `test_ai_chat_and_cv_critic_endpoints`: verifies `POST /api/v1/ai/chat` returns grounded fallback reply and `POST /api/v1/ai/cv-critic` returns `overallScore`, `verdict`, `atsReport`, `roleFitReport`, `bulletImpactReport`, `actionItems`.
    7. `test_applications_approval_first_guard`:
       - `POST /api/v1/applications` with `stage="Applied", approved=False` returns 400
       - `POST /api/v1/applications` with `stage="Filling"` returns 201
       - `PATCH /api/v1/applications/{id}` with `stage="Applied", approved=False` returns 400
       - `PATCH /api/v1/applications/{id}` with `stage="Applied", approved=True` returns 200 with `stage == "Applied"`.
    8. `test_outreach_generate_endpoint`: returns all 4 persona keys in `messagesByPersona`.
    9. `test_telegram_webhook_secret_and_commands`:
       - When `TELEGRAM_WEBHOOK_SECRET` set, wrong/missing header returns 403.
       - Valid secret header handles `/start`, `/jobs`, `/status`, `/help` returning `ok=True, handled=True` and non-empty `replyText`.
       - Non-message update returns `ok=True, handled=False`.
    10. Run the full suite `python -m pytest -v`.

    AVOID: Skipping negative/security assertions (400 approval guard, 400/413 upload checks, 403 webhook secret check).
    USE: FastAPI `TestClient` with `db_session` override and clean teardown.
  </action>
  <verify>
    Run from `backend/`: `python -m pytest -v`
  </verify>
  <done>
    Entire `backend/tests/` suite passes (`0 failed`, `0 errors`) with every required endpoint, security guard, and service unit test green offline.
  </done>
</task>

## Must-Haves
- [ ] `pytest.ini`, `conftest.py`, `test_scrapers.py`, `test_ai_and_cv.py`, and `test_api_endpoints.py` created
- [ ] Every external HTTP call mocked offline; zero side effects on real DB or filesystem
- [ ] `python -m pytest -v` exits 0 inside `backend/`

## Verification
- [ ] Run `python -m pytest -v` from `backend/` and confirm all tests pass

## Success Criteria
- [ ] All tasks verified passing
- [ ] Must-haves confirmed
- [ ] No real network calls or real API keys needed to pass tests
