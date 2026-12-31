---
phase: 3
plan: 02
completed_at: 2026-12-31T11:50:00Z
duration_minutes: 6
---

# Summary: Live Async Job Scrapers & Enrichment Pipeline

## Results
- 3/3 tasks completed in `backend/app/services/scrapers.py`
- All 3 plan `<verify>` commands and additional offline edge-case checks passed (exit code 0)
- Git commits intentionally deferred per Wave 2 parallel execution instruction (parent will commit cleanly after Wave 2)

## Tasks Completed
| Task | Description | Commit | Status |
|------|-------------|--------|--------|
| 1 | NormalizedJob enrichment, tagging, dedup helpers, and Remotive/Arbeitnow/RemoteOK scrapers | deferred (Wave 2 parallel) | ✅ |
| 2 | Greenhouse and Lever public board scrapers with strict slug validation and `is_hidden_job=True` | deferred (Wave 2 parallel) | ✅ |
| 3 | `SEED_JOBS`, `deduplicate_jobs`, idempotent `upsert_jobs`, `sync_all_jobs`, and `seed_jobs_if_empty` | deferred (Wave 2 parallel) | ✅ |

## Key Exports
`backend/app/services/scrapers.py` exports:
- `sanitize_job_text` (re-exported from `app.core.sanitizer`)
- `NormalizedJob`
- `make_external_id`, `compute_dedupe_key`, `infer_region_and_country`, `infer_global_perk`, `infer_type_and_level`, `format_salary`, `build_match_reason`, `normalize_raw_job`
- `fetch_remotive`, `fetch_arbeitnow`, `fetch_remoteok`, `fetch_greenhouse_board`, `fetch_lever_site`
- `deduplicate_jobs`, `upsert_jobs`, `sync_all_jobs`, `seed_jobs_if_empty`, `SEED_JOBS`

## Deviations Applied
- [Rule 2 - Missing Critical] Applied `html.unescape()` prior to `sanitize_job_text()` so HTML-entity-encoded payloads (e.g., Greenhouse `&lt;script&gt;` content) are decoded and stripped cleanly instead of leaking entities or bypassing tag/script stripping.
- [Rule 2 - Missing Critical] Added visa-negation guard (`no/not/unable to/without visa sponsorship`) in `infer_global_perk()` when `visa_flag=False` to prevent false `"Visa Sponsored"` tags.
- [Rule 2 - Missing Critical] Added multi-board failure isolation inside `_fetch_greenhouse_all()` / `_fetch_lever_all()` and collision-safe `taken_ids` check inside `upsert_jobs()` when `external_id[:20]` is used as `JobModel.id`.
- [Rule 2 - Missing Critical] Added `SEED_JOBS` with the 4 curated roles mirroring `Repositories.kt` (`Celer Commerce`, `Jstack`, `NordStack GmbH`, `Foundry Labs`) plus 2 India/US remote roles (`Kestrel Cloud`, `Verve Systems`).
- Process deviation: skipped per-task `git commit` as explicitly instructed by parent orchestrator while parallel Wave 2 executors run.

## Files Changed
- `backend/app/services/scrapers.py` - Created async httpx scrapers, sanitization/enrichment pipeline, `SEED_JOBS`, cross-feed deduplication, batch upsert, and concurrent sync orchestrator.
- `.gsd/phases/3/02-SUMMARY.md` - Recorded execution summary and verification evidence.

## Verification
All checks executed using `backend\.venv\Scripts\python.exe`:
- Task 1 `<verify>` (Remotive, Arbeitnow, RemoteOK mock transport, India/EU/Visa Sponsored tagging, RemoteOK metadata `[0]` skip, prompt-injection stripping): `Core scrapers OK` ✅
- Task 2 `<verify>` (Greenhouse & Lever mock transport, `is_hidden_job=True`, India/UK/Fellowship tagging, invalid `../evil` slug returns `[]`): `ATS scrapers OK` ✅
- Task 3 `<verify>` (concurrent `sync_all_jobs` offline error isolation, `SEED_JOBS` fallback on empty DB, `is_saved` preserved on repeated sync): `Sync OK: 6 jobs` ✅
- Extended offline suite (unique `SEED_JOBS` IDs, `seed_jobs_if_empty` idempotency, cross-feed dedup richness selection, `is_saved` preserved on live update, unchanged re-upsert skipped, zero HTTP calls on `../evil` and `foo?bar=1`, HTML-entity script stripping, `javascript:` URL rejection, visa-negation guard, literal `$500/mo` and `$40K - $60K / Yr` formatting, multi-board Greenhouse/Lever partial failure isolation): `ALL EXTRA CHECKS PASSED` & `LITERAL SALARY + MULTI-BOARD ISOLATION OK` ✅

## Security Check
- Strict `^[a-zA-Z0-9_-]+$` slug validation before calling fixed `boards-api.greenhouse.io` and `api.lever.co` origins (no SSRF vectors; zero requests fired on invalid slugs).
- All external text fields (`title`, `company`, `location`, `description`, `raw_salary`, `raw_type`, `source`, `tags`) pass through `html.unescape` + `sanitize_job_text`.
- `source_url` enforces `http://` or `https://` scheme, non-empty netloc, no whitespace/control chars, and max length 500.
- Error strings report only `{source}: {ExceptionClassName}` without leaking URLs, keys, or tokens.
- `JobModel.is_saved` is never overwritten during upsert.

## Deferred
- Note: `.gsd/STATE.md` still reflects Phase 2.2 because parallel Wave 2 executors must not modify shared state files; parent orchestrator should update `STATE.md` after merging/committing Wave 2.
- Live network smoke tests against external public APIs can be executed optionally when network access is desired (`sync_all_jobs` without mock client).
