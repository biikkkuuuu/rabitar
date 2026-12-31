---
phase: 3
plan: 03
wave: 2
depends_on:
  - "01"
files_modified:
  - backend/app/services/ai_router.py
  - backend/app/services/cv_critic.py
  - backend/app/services/outreach.py
autonomous: true
gap_closure: false
must_haves:
  truths:
    - "Deterministic 1–5 scoring rubric mirrors Kotlin MatchJobUseCase weights (0.35/0.25/0.15/0.15/0.10), tiers, and 20–99% bounds"
    - "Hybrid AI Router routes deterministically between LOCAL_RUBRIC, FREE_GEMINI_FLASH, and PAID_FALLBACK with graceful fallback on missing key or HTTP error"
    - "3-stage CV critic evaluates ATS Compliance (0.30), Role-Fit Rubric (0.40), and Bullet Impact (0.30) returning verdict, per-stage issues/suggestions, and top 5 action items"
    - "Outreach generator produces distinct personalized drafts for all 4 personas: Recruiter, HR, HiringManager, and Referral"
  artifacts:
    - "backend/app/services/ai_router.py exposes AiProviderTier, AiTaskType, score_job(), decide_route(), call_gemini_flash(), and generate_chat_reply()"
    - "backend/app/services/cv_critic.py exposes critique_cv()"
    - "backend/app/services/outreach.py exposes generate_outreach_drafts()"
  key_links:
    - "backend/app/services/cv_critic.py imports score_job from ai_router.py and sanitize_job_text from app.core.sanitizer"
    - "backend/app/services/outreach.py imports sanitize_job_text from app.core.sanitizer and optionally uses call_gemini_flash from ai_router.py"
---

# Plan 3.03: Hybrid AI Router, 3-Stage CV Critic & 4-Persona Outreach Services

## Objective
Port and unify Rabitar's core intelligence layer into Python services (`ai_router.py`, `cv_critic.py`, `outreach.py`) matching the Android Kotlin domain logic (`MatchJobUseCase.kt`, `HybridAiRouter.kt`, `CvCriticUseCase.kt`) while adding optional server-side Gemini Flash HTTP execution via async `httpx` with strict prompt-injection defense and zero-crash local fallbacks.

## Context
Load these files for context:
- `.gsd/phases/3/01-PLAN.md`
- `backend/app/core/config.py`
- `backend/app/core/sanitizer.py`
- `app/src/main/java/com/rabitar/app/domain/usecase/MatchJobUseCase.kt`
- `app/src/main/java/com/rabitar/app/domain/usecase/HybridAiRouter.kt`
- `app/src/main/java/com/rabitar/app/domain/usecase/CvCriticUseCase.kt`
- `app/src/main/java/com/rabitar/app/data/remote/AiChatService.kt`

## Tasks

<task type="auto">
  <name>Implement deterministic 1–5 scoring rubric and Hybrid AI Router with Gemini Flash HTTP client</name>
  <files>
    backend/app/services/ai_router.py
  </files>
  <action>
    Implement `backend/app/services/ai_router.py` mirroring `MatchJobUseCase.kt`, `HybridAiRouter.kt`, and `AiChatService.kt`.

    Steps:
    1. Define enums `AiProviderTier(str, Enum)` (`LOCAL_RUBRIC`, `FREE_GEMINI_FLASH`, `PAID_FALLBACK`) and `AiTaskType(str, Enum)` (`JOB_MATCH_SCORE`, `CHAT_SIMPLE`, `CHAT_COMPLEX`, `CV_CRITIQUE`, `OUTREACH_DRAFT`).
    2. Define dataclasses `RubricBreakdown`, `JobMatchResult`, `RouteDecision`, `AiRouterResult`.
    3. Implement `score_job(profile: dict, job: dict) -> JobMatchResult` matching Kotlin `MatchJobUseCase.score` exactly:
       - Sanitize `title`, `match_reason`, `description`, `company`, `location`, `global_perk`, `source`, `level`, `type`, `region_tag` via `sanitize_job_text`.
       - Score `skills` (1–5: empty profile skills -> 3; 0 matched -> 1; 1 -> 3; 2 -> 4; 3+ -> 5) using `contains_skill_term`.
       - Score `role_fit` (1–5 token overlap against `field + role`, stop words removed).
       - Score `location_work_type` (1–5 base 3, +/-1 for preferred location/remote/global, +/-1 for work type).
       - Score `stage_experience` (1–5 matching early/junior profiles against intern/fresher/junior/senior jobs).
       - Score `perks_compensation` (1–5 base 2, +1 salary disclosed, +1 visa/relocation/fellowship/remote, +1 hidden/featured/referral).
       - Weighted overall: `round(skills*0.35 + role_fit*0.25 + location_work_type*0.15 + stage_experience*0.15 + perks_compensation*0.10, 1)` clamped `[1.0, 5.0]`; `match_percent = max(20, min(99, round(overall * 20)))`; tier: `>=4.2 "Strong Match"`, `>=3.4 "Good Match"`, `>=2.6 "Fair Match"`, else `"Stretch"`.
    4. Implement `decide_route(task_type, *, is_online=True, free_api_key="", paid_api_key="", prefer_local=False, allow_paid_fallback=False) -> RouteDecision` mirroring `HybridAiRouter.decideRoute`.
    5. Implement `async def call_gemini_flash(prompt: str, system_instruction: str, history: list[dict] | None = None, *, api_key: str | None = None, model: str | None = None, client: httpx.AsyncClient | None = None) -> str`:
       - POST to `https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent?key={key}` (matching `AiChatService.kt` JSON body with `system_instruction`, `contents`, `generationConfig: {temperature: 0.7, maxOutputTokens: 320}`).
       - Check status code, safely parse `candidates[0].content.parts[0].text`, raise `RuntimeError` with sanitized message (NEVER include the API key in exception text!).
    6. Implement `async def generate_chat_reply(prompt: str, profile: dict, jobs: list[dict], history: list[dict] | None = None, *, prefer_local: bool = False, allow_paid_fallback: bool = False, api_key: str | None = None, client: httpx.AsyncClient | None = None) -> AiRouterResult`:
       - Choose `CHAT_COMPLEX` if `len(prompt) > 80` else `CHAT_SIMPLE`.
       - Sanitize every job summary injected into the system instruction!
       - Execute route tiers in order; on missing key or remote error fall back to a concise helpful deterministic local response summarizing top matched jobs from `jobs` (using `score_job`), returning `used_fallback=True` when a remote call failed or was skipped after attempt.

    AVOID: Including `api_key` in error strings/logs, or passing raw scraped job descriptions un-sanitized into Gemini system prompts.
    USE: `sanitize_job_text` on untrusted job context, explicit timeout, and injectable `client: httpx.AsyncClient | None` for offline tests.
  </action>
  <verify>
    Run from `backend/`: `python -c "import asyncio; from app.services.ai_router import score_job, decide_route, AiTaskType, AiProviderTier, generate_chat_reply; res = score_job({'skills':['kotlin','python','java'],'field':'Android','role':'Developer','preferred_location':'Remote','work_type':'Internship','stage':'Fresher'}, {'title':'Kotlin Android Intern','company':'Acme','location':'Remote, India','region_tag':'India','global_perk':'Remote','salary':'20K','type':'Internship','level':'Fresher','match_reason':'Python Java','is_hidden_job':True}); assert res.overall_score >= 4.2 and res.tier == 'Strong Match'; d = decide_route(AiTaskType.JOB_MATCH_SCORE, free_api_key='x'); assert d.primary_tier == AiProviderTier.LOCAL_RUBRIC; out = asyncio.run(generate_chat_reply('Find me Android jobs', {'skills':['kotlin']}, [{'title':'Android Dev','company':'Acme','location':'Remote','region_tag':'India','salary':'20K'}], api_key='')); assert out.provider_used == AiProviderTier.LOCAL_RUBRIC and 'Acme' in out.reply; print('AI Router OK:', res.overall_score, res.tier)"`
  </verify>
  <done>
    Scoring rubric matches Kotlin weights/tiers, route decisions obey offline/local/free/paid precedence, and `generate_chat_reply` produces grounded local replies without requiring an API key.
  </done>
</task>

<task type="auto">
  <name>Implement 3-stage CV Critic service (ATS, Role-Fit, Bullet Impact)</name>
  <files>
    backend/app/services/cv_critic.py
  </files>
  <action>
    Implement `backend/app/services/cv_critic.py` mirroring `app/src/main/java/com/rabitar/app/domain/usecase/CvCriticUseCase.kt` with optional Gemini Flash summary polish.

    Steps:
    1. Define dataclasses `CriticStageReport(agent_name, score, summary, issues, suggestions)` and `CvCritiqueReport(overall_score, verdict, ats_report, role_fit_report, bullet_impact_report, action_items, sanitized_job_context, ai_note=None)`.
    2. Stage 1 — `_run_ats_compliance_critic(profile, bullets, country_format)`:
       - Exact rubric (max 100): name (+15), valid email regex (+15, invalid +5), phone >= 7 digits (+15, partial +5), valid country format in `{"INDIA","US","UK","EU"}` (+15), distinct skills >= 3 (+15, 1-2 +8), education non-empty (+10), bullets non-empty (+15).
       - Agent name: `"AtsComplianceCritic"`.
    3. Stage 2 — `_run_role_fit_rubric_critic(profile, sanitized_job)`:
       - Call `score_job(profile, sanitized_job)` from `ai_router.py`.
       - Flag weaknesses where rubric dimension `<= 2` (`skills`, `roleFit`, `locationWorkType`, `stageExperience`).
       - Agent name: `"RoleFitRubricCritic"`.
    4. Stage 3 — `_run_bullet_impact_critic(bullets)`:
       - Empty bullets -> score 35 with actionable suggestion.
       - Per bullet: base 40; weak opener (`responsible for`, `worked on`, `helped with`, `assisted in`) `-25`; strong action verb (`built`, `designed`, `shipped`, `implemented`, `reduced`, `improved`, `led`, `automated`, `created`, `launched`, `optimized`, `developed`) `+25`; quantifiable metric (`\d+|%|\$|₹|€|£|\bx\b`) `+25`; crisp length `8..28` words `+10`. Clamp each bullet `0..100`, average & round.
       - Agent name: `"BulletImpactCritic"`.
    5. Overall aggregation in `async def critique_cv(profile: dict, job: dict, bullets: list[str] | None = None, country_format: str | None = None, *, use_ai_polish: bool = False, api_key: str | None = None, client: httpx.AsyncClient | None = None) -> CvCritiqueReport`:
       - Sanitize all job fields first (`sanitize_job_text`).
       - `overall_score = round(ats*0.30 + role_fit*0.40 + bullet_impact*0.30)` clamped `0..100`.
       - Verdict: `>=80 "Strong"`, `>=60 "Ready to refine"`, else `"Needs work"`.
       - Sort stages ascending by score, flatten distinct non-empty suggestions, take top 5 as `action_items`.
       - Only call `call_gemini_flash` for `ai_note` when `use_ai_polish=True` and key present; silently fall back to `None` on failure so critique never fails.

    AVOID: Letting missing profile fields raise `KeyError` or `NoneType` errors.
    USE: Safe dict `.get()` defaults and identical scoring weights to Kotlin `CvCriticUseCase.kt`.
  </action>
  <verify>
    Run from `backend/`: `python -c "import asyncio; from app.services.cv_critic import critique_cv; strong = asyncio.run(critique_cv({'name':'Asha','email':'asha@example.com','phone':'+91 9876543210','skills':['kotlin','python','java'],'education':['B.Tech CS 2025'],'experience':['Built Kotlin Compose onboarding flow reducing load time by 40% across 10k users'],'field':'Android','role':'Android Developer','stage':'Fresher','preferred_location':'Remote','work_type':'Internship'}, {'title':'Android Kotlin Intern','company':'Acme','location':'Remote, India','country_format':'India','salary':'20K','type':'Internship','level':'Fresher','match_reason':'Python Java'})); weak = asyncio.run(critique_cv({'name':'','email':'bad','phone':'12','skills':[],'education':[],'experience':['Worked on stuff']}, {'title':'Senior Rust Lead','company':'X','country_format':'Mars'})); assert strong.overall_score >= 80 and strong.verdict == 'Strong'; assert weak.overall_score < 60 and weak.verdict == 'Needs work' and len(weak.action_items) <= 5; print('CV Critic OK:', strong.overall_score, weak.overall_score)"`
  </verify>
  <done>
    3-stage CV critic produces expected `Strong` vs `Needs work` scores, distinct per-stage issues/suggestions, sanitized job context, and capped top-5 action items.
  </done>
</task>

<task type="auto">
  <name>Implement 4-persona outreach draft generator</name>
  <files>
    backend/app/services/outreach.py
  </files>
  <action>
    Implement `backend/app/services/outreach.py` generating distinct tailored messages for all 4 Rabitar outreach personas: `Recruiter`, `HR`, `HiringManager`, and `Referral`.

    Steps:
    1. Build clean deterministic template generators tuned by persona tone AND country format (`India`, `US`, `UK`, `EU`):
       - `Recruiter`: crisp match pitch (top 2–3 matching skills, visa/relocation note if applicable, CV mention).
       - `HR`: polite formal application note referencing country-formatted CV (`India`, `US ATS`, `UK`, or `EU Europass`).
       - `HiringManager`: product/engineering value hook referencing role focus and candidate skills/project outcome.
       - `Referral`: concise peer-friendly referral ask with easy opt-out.
    2. Sanitize `company`, `role`, `global_perk`, and `recipient_hint` using `sanitize_job_text` before formatting or sending to AI.
    3. Implement `async def generate_outreach_drafts(company: str, role: str, profile: dict, *, country_format: str = "India", global_perk: str = "", recipient_hint: str | None = None, use_ai_polish: bool = False, api_key: str | None = None, client: httpx.AsyncClient | None = None) -> dict`:
       - Return keys: `id`, `company`, `role`, `recipient_hint`, `messages_by_persona` (exact keys `"Recruiter"`, `"HR"`, `"HiringManager"`, `"Referral"`), `is_sent=False`, `provider_used`.
       - When `use_ai_polish=True` and API key exists, ask Gemini Flash for a strict JSON object with those 4 keys; validate all 4 keys are non-empty strings before accepting, else fall back cleanly to deterministic drafts (`provider_used="LOCAL_RUBRIC"`).

    AVOID: Returning mismatched key names like `"hiring_manager"` instead of `"HiringManager"` (Android `OutreachPersona.valueOf(...)` requires exact enum names!).
    USE: Exact keys `Recruiter`, `HR`, `HiringManager`, `Referral` matching `OutreachPersona` in `Models.kt`.
  </action>
  <verify>
    Run from `backend/`: `python -c "import asyncio; from app.services.outreach import generate_outreach_drafts; d = asyncio.run(generate_outreach_drafts('NordStack GmbH', 'Junior Android Engineer', {'name':'Vikash','skills':['kotlin','compose','python'],'stage':'Junior'}, country_format='EU', global_perk='Visa Sponsored')); msgs = d['messages_by_persona']; assert set(msgs.keys()) == {'Recruiter','HR','HiringManager','Referral'}; assert len(set(msgs.values())) == 4; assert 'Europass' in msgs['HR'] or 'EU' in msgs['HR']; assert 'visa' in msgs['Recruiter'].lower(); print('Outreach OK')"`
  </verify>
  <done>
    Outreach generator returns 4 distinct persona messages keyed identically to Android `OutreachPersona`, adapts tone to country format & visa perk, and strips prompt-injection text.
  </done>
</task>

## Must-Haves
- [ ] `score_job` matches Kotlin `MatchJobUseCase` rubric math and tiers
- [ ] `HybridAiRouter` falls back safely offline or when `GEMINI_API_KEY` is absent without crashing or leaking keys
- [ ] `critique_cv` runs all 3 stages (`AtsComplianceCritic`, `RoleFitRubricCritic`, `BulletImpactCritic`)
- [ ] `generate_outreach_drafts` emits exact 4-persona keys (`Recruiter`, `HR`, `HiringManager`, `Referral`)

## Verification
- [ ] All 3 task `<verify>` commands pass cleanly with exit code 0 inside `backend/`

## Success Criteria
- [ ] All tasks verified passing
- [ ] Must-haves confirmed
- [ ] Zero secret leakage in logs or error strings
