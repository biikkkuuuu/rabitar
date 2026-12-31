---
phase: 3
plan: 08
wave: 1
depends_on:
  - "04"
  - "06"
files_modified:
  - .gitignore
  - app/src/main/java/com/rabitar/app/data/remote/RabitarApiClient.kt
  - app/src/test/java/com/rabitar/app/data/remote/RabitarApiClientTest.kt
autonomous: true
gap_closure: true
must_haves:
  truths:
    - "Root .gitignore ignores backend/.venv/, **/__pycache__/, *.py[cod], backend/*.db, backend/*.db-*, backend/.env, backend/uploads/, and backend/.pytest_cache/"
    - "RabitarApiClient.fetchJobs sends query parameter 'q' matching FastAPI GET /api/v1/jobs and clamps limit to 1..100"
    - "RabitarApiClientTest verifies 'q=' encoding and full Android testDebugUnitTest + assembleDebug passes with 0 failures"
---

# Plan 3.08: Phase 3 Gap Closure (`.gitignore` Backend Rules & `fetchJobs` `q` Param Fix)

## Objective
Close the two gaps found by Phase 3 verification (`.gsd/phases/3/VERIFICATION.md`): add explicit Python/FastAPI ignore rules to the root `.gitignore` before committing backend artifacts, and align `RabitarApiClient.fetchJobs()` query parameter naming (`query` -> `q`) and `limit` upper bound (`1..100`) with `backend/app/api/v1/jobs.py`.

## Context
Load these files for context:
- `.gsd/phases/3/VERIFICATION.md`
- `.gitignore`
- `backend/app/api/v1/jobs.py`
- `app/src/main/java/com/rabitar/app/data/remote/RabitarApiClient.kt`
- `app/src/test/java/com/rabitar/app/data/remote/RabitarApiClientTest.kt`

## Tasks

<task type="auto">
  <name>Add Python/FastAPI backend exclusion rules to root .gitignore</name>
  <files>
    .gitignore
  </files>
  <action>
    Update the root `.gitignore` while keeping all existing Android/Gradle rules intact.

    Steps:
    1. Append a `# Python / FastAPI backend` section containing:
       - `backend/.venv/`
       - `backend/.pytest_cache/`
       - `**/__pycache__/`
       - `*.py[cod]`
       - `backend/*.db`
       - `backend/*.db-journal`
       - `backend/*.db-wal`
       - `backend/*.db-shm`
       - `backend/.env`
       - `backend/.env.*`
       - `!backend/.env.example`
       - `backend/uploads/`

    AVOID: Ignoring `backend/.env.example` (must remain committed as configuration documentation).
    USE: Root-level `.gitignore` rules with `!backend/.env.example` negation so virtualenvs, bytecode, local SQLite DBs, uploads, and secrets can never be committed.
  </action>
  <verify>
    Run from workspace root:
    `git check-ignore -v backend/.venv/ backend/app/__pycache__/ backend/rabitar.db backend/.env backend/uploads/ backend/.pytest_cache/`
    and confirm all 6 paths match `.gitignore`, and `git check-ignore backend/.env.example` returns exit code 1 (not ignored). Also confirm `git status --short backend/` shows zero `__pycache__/` directories.
  </verify>
  <done>
    All 6 runtime/artifact paths are ignored by root `.gitignore`, `backend/.env.example` remains tracked/unignored, and `git status` no longer lists any `__pycache__/` directory.
  </done>
</task>

<task type="auto">
  <name>Fix RabitarApiClient.fetchJobs search parameter ('query' -> 'q') and limit bound (1..100)</name>
  <files>
    app/src/main/java/com/rabitar/app/data/remote/RabitarApiClient.kt
    app/src/test/java/com/rabitar/app/data/remote/RabitarApiClientTest.kt
  </files>
  <action>
    Align `RabitarApiClient.fetchJobs()` with `backend/app/api/v1/jobs.py` (`q: str | None = Query(default=None)` and `limit: int = Query(default=20, ge=1, le=100)`).

    Steps:
    1. In `app/src/main/java/com/rabitar/app/data/remote/RabitarApiClient.kt`:
       - Change `add("query" to query.trim())` to `add("q" to query.trim())`.
       - Change `add("limit" to limit.coerceAtLeast(1).toString())` to `add("limit" to limit.coerceIn(1, 100).toString())`.
    2. In `app/src/test/java/com/rabitar/app/data/remote/RabitarApiClientTest.kt`:
       - Update assertions in `fetchJobs_parsesCamelCaseItemsAndSanitizesPromptInjection` from `query=Kotlin+%26+Compose` / `startsWith("query=")` / `removePrefix("query=")` to `q=Kotlin+%26+Compose` / `startsWith("q=")` / `removePrefix("q=")`.
       - Optionally assert that passing `limit = 250` encodes `limit=100`.
    3. Re-run `.\gradlew.bat testDebugUnitTest assembleDebug` from workspace root.

    AVOID: Renaming FastAPI's `q` parameter (would break `test_api_endpoints.py` and `04-PLAN.md` contract).
    USE: Update the Android client to send `q` and clamp `limit` to `1..100`, keeping the FastAPI contract intact.
  </action>
  <verify>
    Run from workspace root: `.\gradlew.bat testDebugUnitTest assembleDebug`
  </verify>
  <done>
    `RabitarApiClient.fetchJobs()` sends `q=` and `limit` in `1..100`, `RabitarApiClientTest` passes with the updated assertions, and `.\gradlew.bat testDebugUnitTest assembleDebug` exits 0 (`BUILD SUCCESSFUL`).
  </done>
</task>

## Must-Haves
After all tasks complete, verify:
- [ ] Root `.gitignore` excludes `backend/.venv/`, `**/__pycache__/`, `*.py[cod]`, `backend/*.db`, `backend/*.db-*`, `backend/.env`, `backend/uploads/`, `backend/.pytest_cache/` while keeping `backend/.env.example` unignored
- [ ] `RabitarApiClient.fetchJobs()` sends `q=` matching `backend/app/api/v1/jobs.py` and clamps `limit` to `1..100`
- [ ] `.\gradlew.bat testDebugUnitTest assembleDebug` exits 0 with all unit tests passing

## Success Criteria
- [ ] All tasks verified passing
- [ ] Must-haves confirmed
- [ ] Zero regressions in backend pytest (26/26) or Android unit tests (53/53)
