---
phase: 3
plan: 06
completed_at: 2026-12-31T11:48:30Z
duration_minutes: 5
---

# Summary: Android Network Security Config, `NetworkConfig` & `RabitarApiClient`

## Results
- 3/3 tasks completed
- All verifications passed (`:app:processDebugManifest`, `:app:compileDebugKotlin`, `RabitarApiClientTest`: **9/9 passed, 0 failed, 0 skipped**)
- `app/build.gradle.kts` remains completely unchanged (zero new Gradle dependencies)
- Per orchestrator instructions for parallel Wave 2 execution, **no git commit/push was executed**

## Tasks Completed
| Task | Description | Commit | Status |
|------|-------------|--------|--------|
| 1 | Add `network_security_config.xml`, wire `AndroidManifest.xml`, and extend `NetworkConfig.kt` | Deferred (Wave 2 parallel) | ✅ |
| 2 | Implement `RabitarApiClient.kt` (`RabitarRemoteClient` + pure-Kotlin `SimpleJson`) on `Dispatchers.IO` with zero new Gradle deps | Deferred (Wave 2 parallel) | ✅ |
| 3 | Add offline JVM unit tests in `RabitarApiClientTest.kt` bound to `127.0.0.1:0` | Deferred (Wave 2 parallel) | ✅ |

## Deviations Applied
- `[Rule 3 - Blocking]` `.\gradlew.bat :app:dependencies --configuration debugCompileClasspath | Select-String "gson"` returned empty (Gson is not exposed transitively on `debugCompileClasspath`). Per plan instructions, implemented a compact pure-Kotlin RFC-8259 parser/serializer (`SimpleJson`) inside `RabitarApiClient.kt` instead of adding a Gradle dependency or using Android-stubbed `org.json`.
- `[Rule 3 - Blocking]` `com.sun.net.httpserver.HttpServer` failed to resolve during `:app:compileDebugUnitTestKotlin` (`Unresolved reference 'sun'`) because AGP compiles Android unit tests against the Android SDK bootclasspath where `jdk.httpserver` is not visible. Replaced it inside `RabitarApiClientTest.kt` with a minimal, dependency-free `LoopbackHttpServer` built solely on `java.net.ServerSocket` bound to `127.0.0.1:0` with clean shutdown in `@After`.
- Added 1 extra unit test (`fetchApplications_andUpsertProfile_roundTripCamelCase`) to cover the remaining two `RabitarRemoteClient` endpoints (`GET /api/v1/applications` and `PUT /api/v1/profile`).

## Files Changed
- `app/src/main/res/xml/network_security_config.xml` - Created; enforces HTTPS (`cleartextTrafficPermitted="false"`) with system CAs globally and permits local dev HTTP only on `10.0.2.2`, `localhost`, and `127.0.0.1` (`includeSubdomains="false"`), with a comment explaining physical-device LAN IP testing.
- `app/src/main/AndroidManifest.xml` - Added `android:networkSecurityConfig="@xml/network_security_config"` to `<application>` without altering permissions, backup rules, service, or `FileProvider`.
- `app/src/main/java/com/rabitar/app/core/network/NetworkConfig.kt` - Preserved all existing Firestore/Storage constants and added `DEFAULT_API_BASE_URL`, `CONNECT_TIMEOUT_MS`, `READ_TIMEOUT_MS`, all 9 backend endpoint constants, and `normalizeBaseUrl(raw)`.
- `app/src/main/java/com/rabitar/app/data/remote/RabitarApiClient.kt` - Created `RabitarRemoteClient` interface, `RabitarApiClient` implementation on `Dispatchers.IO` (`HttpURLConnection`, URL encoding, bounded UTF-8 reading, `CancellationException` rethrow, `finally { conn?.disconnect() }`, `MatchJobUseCase.sanitizeJobText` sanitization, `matchScore` clamping `20..99`, `totalQuestions >= 1`, blank `id`/`title` rejection), and private pure-Kotlin RFC-8259 `SimpleJson` helper (depth limit 64, full escape/`\uXXXX` decoding).
- `app/src/test/java/com/rabitar/app/data/remote/RabitarApiClientTest.kt` - Created 9 deterministic offline JVM unit tests using `LoopbackHttpServer` on `127.0.0.1:0`.

## Verification
- `.\gradlew.bat :app:dependencies --configuration debugCompileClasspath | Select-String "gson"`: ✅ Exited 0, no output (confirmed Gson absent on `debugCompileClasspath`).
- `git diff --stat app/build.gradle.kts`: ✅ Exited 0, no output (`app/build.gradle.kts` untouched).
- `.\gradlew.bat :app:processDebugManifest :app:compileDebugKotlin testDebugUnitTest --tests "com.rabitar.app.data.remote.RabitarApiClientTest"`: ✅ `BUILD SUCCESSFUL in 38s` (24 actionable tasks: 3 executed, 21 up-to-date).
- Test XML report `app/build/test-results/testDebugUnitTest/TEST-com.rabitar.app.data.remote.RabitarApiClientTest.xml`: ✅ `tests="9" skipped="0" failures="0" errors="0" time="1.18"`:
  - `fetchJobs_parsesCamelCaseItemsAndSanitizesPromptInjection` (0.019s)
  - `fetchJobs_http500_returnsFailure` (0.833s)
  - `fetchJobs_malformedJson_returnsFailure` (0.025s)
  - `checkHealth_okAndDown` (0.04s)
  - `syncJobs_postsJsonAndReturnsTotalJobs` (0.017s)
  - `chat_postsPromptAndParsesReply` (0.041s)
  - `generateOutreach_mapsAllFourOutreachPersonas` (0.125s)
  - `fetchApplications_andUpsertProfile_roundTripCamelCase` (0.032s)
  - `fetchJobs_unreachablePort_returnsFailure` (0.04s)

## Deferred
- None. Ready for Plan 3.07 (`JobRepository` wiring against `RabitarRemoteClient`) and clean wave commit after parallel Wave 2 completes.
