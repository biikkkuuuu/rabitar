---
phase: 3
plan: 03
completed_at: 2026-12-31T11:50:00Z
duration_minutes: 6
---

# Summary: Hybrid AI Router, 3-Stage CV Critic & 4-Persona Outreach Services

## Results
- 3 tasks completed
- All 3 plan `<verify>` commands and extended offline verification checks passed using `backend/.venv/Scripts/python.exe`
- Git commit deferred per parent Wave 2 parallel execution instruction (no `git commit`/`git push` executed)

## Tasks Completed
| Task | Description | Commit | Status |
|------|-------------|--------|--------|
| 1 | Implement deterministic 1–5 scoring rubric and Hybrid AI Router with Gemini Flash HTTP client (`backend/app/services/ai_router.py`) | deferred (Wave 2 batch commit) | ✅ |
| 2 | Implement 3-stage CV Critic service (`backend/app/services/cv_critic.py`) | deferred (Wave 2 batch commit) | ✅ |
| 3 | Implement 4-persona outreach draft generator (`backend/app/services/outreach.py`) | deferred (Wave 2 batch commit) | ✅ |

## Deviations Applied
- [Rule 1 - Bug] Used exact integer hundredths half-up rounding (`(hundredths + 5) // 10` and `(weighted + 50) // 100`) and `math.floor(x + 0.5)` instead of Python's banker's `round()` so boundary scores match Kotlin JVM `roundToInt()` (verified case: `1.25 -> 1.3`, `26%`).
- [Rule 1 - Bug] Explicitly treated undisclosed salary placeholders (`"Not disclosed"`, `"n/a"`, `"tbd"`, etc.) as non-disclosed in `_score_perks_compensation` (matching the plan's "salary disclosed" criterion) and stripped stale camelCase keys after sanitizing job dicts in `cv_critic.py` before calling `score_job`.
- [Rule 2 - Missing Critical] Added `api_key` scrubbing (`_scrub_secret`), strict model-name validation (`^[A-Za-z0-9._-]+$`), `from None` exception chaining on `httpx.HTTPError`, and explicit `if api_key is None` handling so callers passing `api_key=""` never leak or accidentally pick up environment keys.
- [Rule 2 - Missing Critical] Accepted both `snake_case` and `camelCase` input keys on profile/job dicts and defaulted `recipient_hint` to `""` in `outreach.py` to align cleanly with `OutreachDraftOut`, `CvCriticResponse`, and `AiChatResponse` in `backend/app/schemas/schemas.py`.
- [Rule 2 - Missing Critical] Added `clean_description` and sanitized `job["skills"]` tokens to `skill_search_surface` in `score_job` when present (preserving exact Kotlin parity when absent).

## Files Changed
- `backend/app/services/ai_router.py` - Created `AiProviderTier`, `AiTaskType`, `RubricBreakdown`, `JobMatchResult`, `RouteDecision`, `AiRouterResult`, `score_job()`, `decide_route()`, `call_gemini_flash()`, and `generate_chat_reply()`.
- `backend/app/services/cv_critic.py` - Created `CriticStageReport`, `CvCritiqueReport`, `_run_ats_compliance_critic()`, `_run_role_fit_rubric_critic()`, `_run_bullet_impact_critic()`, and `critique_cv()` with optional Gemini `ai_note` polish and silent fallback.
- `backend/app/services/outreach.py` - Created `PERSONAS` and `generate_outreach_drafts()` with distinct `Recruiter`, `HR`, `HiringManager`, and `Referral` templates tuned for `India`/`US`/`UK`/`EU` formats and optional validated Gemini JSON rewriting.

## Verification
- Task 1 `<verify>` (`backend/.venv/Scripts/python.exe`): ✅ Passed — `AI Router OK: 4.8 Strong Match`
- Task 2 `<verify>` (`backend/.venv/Scripts/python.exe`): ✅ Passed — `CV Critic OK: 97 35`
- Task 3 `<verify>` (`backend/.venv/Scripts/python.exe`): ✅ Passed — `Outreach OK`
- Extended offline `httpx.MockTransport` & Pydantic schema check: ✅ Passed — verified route precedence, half-up rounding (`1.3 / 26%`), `c++` boundary matching, prompt-injection stripping in Gemini system prompt / CV context / outreach fields, secret redaction on 403 (`Bad key [REDACTED]`) and `ConnectError`, `generationConfig` (`temperature: 0.7`, `maxOutputTokens: 320`), `ai_note` success/fallback, outreach JSON fence parsing & mismatched-key fallback, and `AiChatResponse`/`CvCriticResponse`/`OutreachDraftOut` validation (`ALL EXTENDED CHECKS PASSED`).

## Deferred
- Note: System `python` lacks `pydantic`; verification ran under `backend/.venv/Scripts/python.exe`.
- Paid fallback remote provider client is intentionally unconfigured (no vendor selected yet); `generate_chat_reply` logs safely and falls through to `LOCAL_RUBRIC` if `PAID_FALLBACK` is selected.
