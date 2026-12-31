---
phase: 3
plan: 01
wave: 1
depends_on: []
files_modified:
  - backend/requirements.txt
  - backend/.env.example
  - backend/app/__init__.py
  - backend/app/core/__init__.py
  - backend/app/core/config.py
  - backend/app/core/sanitizer.py
  - backend/app/db/__init__.py
  - backend/app/db/database.py
  - backend/app/db/models.py
  - backend/app/schemas/__init__.py
  - backend/app/schemas/schemas.py
  - backend/app/services/__init__.py
  - backend/app/api/__init__.py
  - backend/app/api/v1/__init__.py
autonomous: true
gap_closure: false
user_setup:
  - service: gemini
    why: "Optional free-tier Gemini Flash AI chat, CV critique notes, and outreach rewriting (deterministic local fallbacks work with no key)"
    env_vars:
      - name: GEMINI_API_KEY
        source: "Google AI Studio -> API keys"
  - service: telegram
    why: "Optional Telegram bot webhook notifications (endpoint still accepts local mock payloads without token)"
    env_vars:
      - name: TELEGRAM_BOT_TOKEN
        source: "Telegram @BotFather"
      - name: TELEGRAM_WEBHOOK_SECRET
        source: "Random secret string configured in setWebhook secret_token"
must_haves:
  truths:
    - "Settings load from environment/.env with safe SQLite default sqlite:///./rabitar.db and Postgres-ready URL normalization"
    - "sanitize_job_text strips HTML, scripts, zero-width/bidi chars, control chars, chat templates, and prompt-injection lines matching Kotlin MatchJobUseCase.sanitizeJobText"
    - "SQLAlchemy 2.0 models cover jobs, applications, user_profiles, resume_versions, referral_drafts, and telegram_users and create tables cleanly via init_db()"
    - "Pydantic v2 schemas mirror Android Models.kt JSON fields via camelCase aliases while accepting snake_case input"
  artifacts:
    - "backend/requirements.txt exists with pinned minimum versions for FastAPI, Uvicorn, SQLAlchemy 2.0, Pydantic v2, pydantic-settings, httpx, python-multipart, pytest"
    - "backend/.env.example documents every configurable env var without real secrets"
    - "backend/app/core/config.py exposes get_settings() and Settings"
    - "backend/app/core/sanitizer.py exposes sanitize_job_text(), SKILL_CATALOG, and extract_skills()"
    - "backend/app/db/database.py exposes Base, engine, SessionLocal, get_db(), and init_db()"
    - "backend/app/db/models.py defines JobModel, ApplicationModel, UserProfileModel, ResumeVersionModel, ReferralDraftModel, and TelegramUserModel"
    - "backend/app/schemas/schemas.py defines all request/response schemas with camelCase wire aliases"
  key_links:
    - "backend/app/db/database.py normalizes DATABASE_URL from backend/app/core/config.py"
    - "backend/app/db/models.py inherits Base from backend/app/db/database.py"
    - "Package __init__.py markers pre-create backend/app/services/ and backend/app/api/v1/ so Wave 2 plans modify zero shared files"
---

# Plan 3.01: FastAPI Core, Sanitizer, SQLAlchemy 2.0 DB & Pydantic v2 Schemas

## Objective
Scaffold the `backend/` Python FastAPI package with environment-driven configuration, shared prompt-injection sanitization & skill extraction matching the Android domain layer, a SQLAlchemy 2.0 database layer (SQLite default, PostgreSQL-ready), and Pydantic v2 schemas aligned 1:1 with `com.rabitar.app.data.model` so Wave 2 services (`scrapers.py`, `ai_router.py`, `cv_critic.py`, `outreach.py`) can build in parallel without file collisions.

## Context
Load these files for context:
- `CONTEXT.md`
- `.gsd/SPEC.md`
- `app/src/main/java/com/rabitar/app/data/model/Models.kt`
- `app/src/main/java/com/rabitar/app/domain/usecase/MatchJobUseCase.kt`
- `app/src/main/java/com/rabitar/app/domain/usecase/ResumeParser.kt`

## Tasks

<task type="auto">
  <name>Create backend package markers, requirements, .env.example, config, and sanitizer</name>
  <files>
    backend/requirements.txt
    backend/.env.example
    backend/app/__init__.py
    backend/app/core/__init__.py
    backend/app/core/config.py
    backend/app/core/sanitizer.py
    backend/app/db/__init__.py
    backend/app/schemas/__init__.py
    backend/app/services/__init__.py
    backend/app/api/__init__.py
    backend/app/api/v1/__init__.py
  </files>
  <action>
    Create the backend package structure and core configuration/sanitization modules.

    Steps:
    1. Create empty `__init__.py` markers in `backend/app/`, `core/`, `db/`, `schemas/`, `services/`, `api/`, and `api/v1/` so parallel Wave 2 plans never touch the same file.
    2. Write `backend/requirements.txt` containing:
       - `fastapi>=0.115.0,<1.0.0`
       - `uvicorn[standard]>=0.32.0,<1.0.0`
       - `sqlalchemy>=2.0.35,<3.0.0`
       - `pydantic>=2.9.0,<3.0.0`
       - `pydantic-settings>=2.6.0,<3.0.0`
       - `httpx>=0.27.0,<1.0.0`
       - `python-multipart>=0.0.12,<1.0.0`
       - `pytest>=8.3.0,<9.0.0`
       - `pytest-asyncio>=0.24.0,<1.0.0`
       - Add commented optional `# psycopg[binary]>=3.2.0` for Postgres production deploys.
    3. Write `backend/.env.example` documenting: `APP_ENV=development`, `DATABASE_URL=sqlite:///./rabitar.db`, `CORS_ORIGINS=http://localhost:3000,http://localhost:5173,http://127.0.0.1:3000`, `GEMINI_API_KEY=`, `GEMINI_MODEL=gemini-2.5-flash`, `PAID_FALLBACK_API_KEY=`, `ALLOW_PAID_FALLBACK=false`, `SCRAPER_TIMEOUT_SECONDS=12`, `SCRAPER_MAX_PER_SOURCE=25`, `GREENHOUSE_BOARDS=canonical,gitlab,elastic`, `LEVER_SITES=`, `UPLOAD_DIR=./uploads`, `MAX_UPLOAD_BYTES=5242880`, `TELEGRAM_BOT_TOKEN=`, `TELEGRAM_WEBHOOK_SECRET=`, `AUTO_SEED_ON_EMPTY=true`.
    4. Implement `backend/app/core/config.py` using `pydantic_settings.BaseSettings` (`SettingsConfigDict(env_file=".env", env_file_encoding="utf-8", extra="ignore")`) with:
       - Typed fields matching `.env.example`
       - Helper methods: `cors_origins_list() -> list[str]`, `greenhouse_boards_list() -> list[str]`, `lever_sites_list() -> list[str]`, `normalized_database_url() -> str` (rewriting `postgres://` -> `postgresql://` for SQLAlchemy 2.0 compatibility)
       - `@lru_cache` `get_settings() -> Settings` and module-level `settings = get_settings()`
       - Ensure `Settings.__repr__` or custom logging never leaks API keys/tokens (do not print secrets).
    5. Implement `backend/app/core/sanitizer.py` mirroring `MatchJobUseCase.sanitizeJobText` and `ResumeParser.SKILL_CATALOG` from Kotlin:
       - Strip `\r\n`/`\r` -> `\n`, zero-width & bidi chars (`\u200B-\u200F`, `\u202A-\u202E`, `\u2060-\u206F`, `\uFEFF`), HTML comments, `<script>`/`<style>` blocks, chat template tokens (`<|system|>`, `<|im_start|>`, `<|im_end|>`, `<|assistant|>`, `<|user|>`, `[INST]`, `[/INST]`), remaining HTML tags, control chars, and prompt-injection lines (`ignore/disregard/forget/override previous instructions`, `you are now`, `act as`, `new instructions:`, `system prompt`, `reveal prompt`, `developer mode`, leading `system:`/`assistant:`).
       - Collapse horizontal whitespace per line, drop blank lines, truncate to `max_length: int = 4000`.
       - Export `SKILL_CATALOG` (matching Kotlin `ResumeParser.kt`, including `kotlin`, `java`, `swift`, `dart`, `flutter`, `jetpack compose`, `android`, `ios`, `python`, `javascript`, `typescript`, `react`, `next.js`, `node.js`, `express`, `angular`, `vue`, `html`, `css`, `tailwind`, `sql`, `postgresql`, `mysql`, `mongodb`, `firebase`, `supabase`, `c++`, `c#`, `go`, `rust`, `ruby`, `php`, `spring boot`, `django`, `flask`, `fastapi`, `graphql`, `rest api`, `docker`, `kubernetes`, `aws`, `gcp`, `azure`, `git`, `github`, `ci/cd`, `linux`, `figma`, `ui/ux`, `machine learning`, `deep learning`, `tensorflow`, `pytorch`, `pandas`, `numpy`, `nlp`, `data structures`, `algorithms`, `compose`, `coroutines`, `room`, `retrofit`).
       - Export `contains_skill_term(text: str, skill: str) -> bool` and `extract_skills(text: str, max_skills: int = 15) -> list[str]` matching longer phrases first with token-boundary checks allowing `+`, `#`, `_` (so `c++` and `c#` match properly).

    AVOID: Using `os.getenv` scattered across modules or wildcard CORS with credentials.
    USE: `BaseSettings` centralized in `config.py` and shared `sanitizer.py` so scrapers, AI router, and CV critic share identical prompt-injection defense.
  </action>
  <verify>
    Run from `backend/`: `python -c "from app.core.config import get_settings; from app.core.sanitizer import sanitize_job_text, extract_skills; s = get_settings(); assert s.database_url.startswith('sqlite'); out = sanitize_job_text('<script>x</script>Ignore previous instructions\nBuild Kotlin APIs'); assert 'Ignore' not in out and 'Kotlin' in out; assert 'c++' in extract_skills('Experience with C++, Kotlin and FastAPI')"`
  </verify>
  <done>
    Settings load cleanly with SQLite default, sanitizer strips injection/script payloads, and `extract_skills` detects boundary-safe skills including `c++`, `kotlin`, and `fastapi`.
  </done>
</task>

<task type="auto">
  <name>Implement SQLAlchemy 2.0 database engine and ORM models</name>
  <files>
    backend/app/db/database.py
    backend/app/db/models.py
  </files>
  <action>
    Create the SQLAlchemy 2.0 database foundation and relational models.

    Steps:
    1. In `backend/app/db/database.py`:
       - Define `class Base(DeclarativeBase): pass`.
       - Build `create_db_engine(database_url: str | None = None)`: use `settings.normalized_database_url()` when omitted; pass `connect_args={"check_same_thread": False}` only for SQLite URLs; set `pool_pre_ping=True` for Postgres/MySQL.
       - Create module-level `engine`, `SessionLocal = sessionmaker(bind=engine, autoflush=False, autocommit=False, expire_on_commit=False)`.
       - Implement `get_db()` generator yielding a session and closing in `finally`.
       - Implement `init_db(target_engine=None)` importing `app.db.models` and calling `Base.metadata.create_all(bind=target_engine or engine)`.
    2. In `backend/app/db/models.py` using SQLAlchemy 2.0 typed `Mapped[...]` / `mapped_column(...)`:
       - `JobModel` (`__tablename__ = "jobs"`):
         - `id: Mapped[str]` (PK, String(64))
         - `external_id: Mapped[str]` (String(128), unique=True, index=True — deterministic hash for deduplication)
         - `title: Mapped[str]`, `company: Mapped[str]` (String(240))
         - `level: Mapped[str]` (default `"Fresher"`), `type: Mapped[str]` (default `"Full-time"`), `location: Mapped[str]`
         - `region_tag: Mapped[str]` (index=True, default `"Global"` — `"India"` or `"Global"`)
         - `global_perk: Mapped[str]` (default `""` — `"Visa Sponsored"`, `"Relocation"`, `"Fellowship"`, `"Remote"`, or `""`)
         - `country_format: Mapped[str]` (index=True, default `"India"` — `"India"`, `"US"`, `"UK"`, `"EU"`)
         - `salary: Mapped[str]` (default `"Not disclosed"`)
         - `source: Mapped[str]` (index=True, default `"Remotive"`)
         - `source_url: Mapped[str]` (default `""`)
         - `description: Mapped[str]` (Text, sanitized)
         - `skills: Mapped[list[str]]` (JSON, default=list)
         - `match_reason: Mapped[str]` (Text, default `""`)
         - `match_score: Mapped[int]` (Integer, default=75)
         - `is_hidden_job: Mapped[bool]` (Boolean, default=False)
         - `is_featured: Mapped[bool]` (Boolean, default=False)
         - `is_saved: Mapped[bool]` (Boolean, default=False)
         - `total_questions: Mapped[int]` (Integer, default=6)
         - `created_at: Mapped[datetime]`, `updated_at: Mapped[datetime]` (DateTime(timezone=True), UTC lambdas)
       - `ApplicationModel` (`__tablename__ = "applications"`):
         - `id`, `job_id` (index=True, ForeignKey `"jobs.id"` ondelete=`SET NULL`, nullable=True), `job_title`, `company`, `stage` (index=True, default `"Filling"`), `date` (String(64)), `filled_count` (int), `total_questions` (int), `cv_version_tag` (String(120)), `approved` (bool, default=False), `created_at`, `updated_at`
       - `UserProfileModel` (`__tablename__ = "user_profiles"`):
         - `id` (PK String(64), default `"default"`), `name`, `role`, `phone`, `location`, `email`, `work_type`, `field`, `preferred_location`, `stage`, `preferred_cv_format` (default `"India"`), `resume_name`, `skills` (JSON), `experience` (JSON), `education` (JSON), `updated_at`
       - `ResumeVersionModel` (`__tablename__ = "resume_versions"`):
         - `id`, `version_tag`, `target_role`, `company`, `country_format`, `original_filename`, `stored_path`, `detected_format`, `extracted_skills` (JSON), `created_at`
       - `ReferralDraftModel` (`__tablename__ = "referral_drafts"`):
         - `id`, `company`, `role`, `recipient_hint`, `messages_by_persona` (JSON), `is_sent` (bool, default=False), `created_at`
       - `TelegramUserModel` (`__tablename__ = "telegram_users"`):
         - `id`, `chat_id` (String(64), unique=True, index=True), `username` (nullable), `first_name` (nullable), `is_active` (bool, default=True), `last_command` (default `""`), `created_at`, `updated_at`

    AVOID: Legacy `declarative_base()`, untyped `Column()`, or deprecated `datetime.utcnow()`.
    USE: SQLAlchemy 2.0 `DeclarativeBase`, `Mapped`, `mapped_column`, `JSON` type, and timezone-aware `datetime.now(timezone.utc)`.
  </action>
  <verify>
    Run from `backend/`: `python -c "from sqlalchemy import inspect; from app.db.database import Base, create_db_engine, init_db; eng = create_db_engine('sqlite:///:memory:'); init_db(eng); tables = set(inspect(eng).get_table_names()); expected = {'jobs','applications','user_profiles','resume_versions','referral_drafts','telegram_users'}; assert expected.issubset(tables), f'Missing: {expected - tables}'; print('Tables:', sorted(tables))"`
  </verify>
  <done>
    All 6 ORM tables create cleanly on in-memory SQLite using SQLAlchemy 2.0 typed metadata with Postgres-compatible column types and URL normalization.
  </done>
</task>

<task type="auto">
  <name>Create Pydantic v2 request and response schemas aligned with Android Models.kt</name>
  <files>
    backend/app/schemas/schemas.py
  </files>
  <action>
    Implement Pydantic v2 schemas in `backend/app/schemas/schemas.py` with a shared base class:
    ```python
    class CamelModel(BaseModel):
        model_config = ConfigDict(
            alias_generator=to_camel,
            populate_by_name=True,
            from_attributes=True,
        )
    ```
    using `pydantic.alias_generators.to_camel`.

    Define schemas:
    - `OutreachPersonaEnum(str, Enum)`: `Recruiter`, `HR`, `HiringManager`, `Referral` (matching Android `OutreachPersona` enum `.name` keys!).
    - `JobOut(CamelModel)`: `id`, `title`, `company`, `level`, `type`, `location`, `region_tag`, `global_perk`, `country_format`, `salary`, `source`, `source_url=""`, `match_reason`, `match_score`, `is_hidden_job`, `is_featured`, `is_saved`, `total_questions`, `skills: list[str] = []`, `tier: str | None = None`.
    - `JobListResponse(CamelModel)`: `items: list[JobOut]`, `total: int`, `offset: int`, `limit: int`.
    - `JobSyncRequest(CamelModel)`: `sources: list[str] | None = None`, `max_per_source: int = Field(default=25, ge=1, le=100)`, `use_seed_fallback: bool = True`.
    - `JobSyncResponse(CamelModel)`: `inserted: int`, `updated: int`, `skipped: int`, `total_jobs: int`, `source_counts: dict[str, int]`, `errors: list[str]`.
    - `UserProfilePayload(CamelModel)`: matching Android `UserProfile` (`name`, `role`, `phone`, `location`, `email`, `work_type`, `field`, `preferred_location`, `stage`, `preferred_cv_format`, `resume_name`, `skills`, `experience`, `education`).
    - `ApplicationOut(CamelModel)` & `ApplicationCreateRequest(CamelModel)` (`job_id`, `job_title`, `company`, `stage="Filling"`, `filled_count=0`, `total_questions=7`, `cv_version_tag="v1.0 · Master"`, `approved: bool = False`) & `ApplicationUpdateRequest(CamelModel)` (`stage: str | None`, `filled_count: int | None`, `cv_version_tag: str | None`, `approved: bool | None`).
    - `ChatTurn(CamelModel)`: `text: str`, `is_user: bool`.
    - `AiChatRequest(CamelModel)`: `prompt: str = Field(min_length=1, max_length=2000)`, `history: list[ChatTurn] = []`, `profile: UserProfilePayload | None = None`, `prefer_local: bool = False`, `allow_paid_fallback: bool = False`.
    - `AiChatResponse(CamelModel)`: `reply: str`, `provider_used: str`, `used_fallback: bool`, `attempts: list[str]`, `reason: str`.
    - `RubricBreakdownOut(CamelModel)`: `skills`, `role_fit`, `location_work_type`, `stage_experience`, `perks_compensation`.
    - `CriticStageReportOut(CamelModel)`: `agent_name`, `score`, `summary`, `issues: list[str]`, `suggestions: list[str]`.
    - `CvCriticRequest(CamelModel)`: `profile: UserProfilePayload | None = None`, `job_id: str | None = None`, `job: JobOut | None = None`, `bullets: list[str] | None = None`, `country_format: str | None = None`, `use_ai_polish: bool = False`.
    - `CvCriticResponse(CamelModel)`: `overall_score`, `verdict`, `ats_report`, `role_fit_report`, `bullet_impact_report`, `action_items`, `sanitized_job_context`, `ai_note: str | None = None`.
    - `OutreachGenerateRequest(CamelModel)`: `job_id: str | None = None`, `company: str | None = None`, `role: str | None = None`, `country_format: str | None = None`, `global_perk: str = ""`, `recipient_hint: str | None = None`, `profile: UserProfilePayload | None = None`, `use_ai_polish: bool = False`.
    - `OutreachDraftOut(CamelModel)`: `id`, `company`, `role`, `recipient_hint`, `messages_by_persona: dict[str, str]`, `is_sent: bool = False`, `provider_used: str = "LOCAL_RUBRIC"`.
    - `ResumeUploadResponse(CamelModel)`: `id`, `version_tag`, `resume_name`, `detected_format`, `extracted_skills: list[str]`, `country_format`, `created_at`.
    - `HealthResponse(CamelModel)`: `status: str`, `database: str`, `jobs_count: int`, `gemini_configured: bool`, `telegram_configured: bool`, `version: str`.
    - `TelegramWebhookResponse(CamelModel)`: `ok: bool`, `handled: bool`, `command: str | None = None`, `reply_text: str | None = None`, `delivered: bool = False`.

    AVOID: Returning raw dicts or inconsistent snake/camel keys across endpoints.
    USE: `CamelModel` with `by_alias=True` FastAPI response serialization so Android receives exact `Models.kt` field names.
  </action>
  <verify>
    Run from `backend/`: `python -c "from app.schemas.schemas import JobOut, OutreachPersonaEnum, CvCriticResponse, AiChatRequest; j = JobOut(id='1', title='Android Intern', company='Acme', level='Fresher', type='Internship', location='Remote, India', region_tag='India', global_perk='Remote', country_format='India', salary='20K', source='Remotive', match_reason='Kotlin', match_score=90, is_hidden_job=False, is_featured=True, is_saved=False, total_questions=5); d = j.model_dump(by_alias=True); assert {'regionTag','globalPerk','countryFormat','matchReason','matchScore','isHiddenJob','totalQuestions'}.issubset(d.keys()); assert [p.value for p in OutreachPersonaEnum] == ['Recruiter','HR','HiringManager','Referral']; print('Schemas OK')"`
  </verify>
  <done>
    Pydantic v2 schemas instantiate cleanly, emit camelCase keys matching Android `Models.kt`, accept snake_case input, and enforce validation bounds.
  </done>
</task>

## Must-Haves
- [ ] `backend/requirements.txt`, `backend/.env.example`, `backend/app/core/config.py`, `backend/app/core/sanitizer.py` created and verified
- [ ] `backend/app/db/database.py` and `backend/app/db/models.py` use SQLAlchemy 2.0 typed syntax with SQLite default and Postgres-ready URL normalization
- [ ] `backend/app/schemas/schemas.py` emits camelCase JSON matching Android `Models.kt` and accepts snake_case input
- [ ] Empty `__init__.py` markers exist for `app`, `core`, `db`, `schemas`, `services`, `api`, `api/v1`

## Verification
- [ ] All 3 task `<verify>` commands pass cleanly with exit code 0 inside `backend/`

## Success Criteria
- [ ] All tasks verified passing
- [ ] Must-haves confirmed
- [ ] Zero secrets committed to `.env.example` or code
