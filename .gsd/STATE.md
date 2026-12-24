# STATE.md — Rabitar

**Current Phase:** Phase 2A Complete — Offline Intelligence, Real Country CV PDF & Local Persistence (Verified 8/8 by `gsd-verifier`)  
**Last updated:** 2026-12-24

## Recent Decisions
- Completed GSD Phase 2A via `gsd-planner` → `gsd-executor` (commits `81a6f09`, `08f60be`, `b9db197`) → `gsd-verifier` (`8/8` must-haves passed).
- Added `ResumeParser` (PDF/DOCX/UTF-8 skill extraction), hardened `MatchJobUseCase` (1–5 rubric + `sanitizeJobText` prompt-injection defense), `CvGenerator` (`PdfDocument` India/US/UK/EU PDF export + `FileProvider`), and full JSON persistence in `SessionManager` + `JobRepository`.
- All 11 JVM unit tests (`MatchJobUseCaseTest` 5/5 + `ResumeParserTest` 6/6) + `assembleDebug` passing with zero new Gradle dependencies.

## Next Action
- Test real PDF resume parsing, Country CV PDF export, and persistence on device, or start Phase 2B (Firebase Auth, Firestore & Cloud Storage) once user provides `google-services.json`.
