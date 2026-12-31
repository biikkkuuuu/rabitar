---
phase: 3
plan: 06
wave: 2
depends_on:
  - "01"
files_modified:
  - app/src/main/res/xml/network_security_config.xml
  - app/src/main/AndroidManifest.xml
  - app/src/main/java/com/rabitar/app/core/network/NetworkConfig.kt
  - app/src/main/java/com/rabitar/app/data/remote/RabitarApiClient.kt
  - app/src/test/java/com/rabitar/app/data/remote/RabitarApiClientTest.kt
autonomous: true
gap_closure: false
must_haves:
  truths:
    - "network_security_config.xml enforces HTTPS for external domains while allowing local dev HTTP only on 10.0.2.2, localhost, and 127.0.0.1"
    - "NetworkConfig.kt exposes DEFAULT_API_BASE_URL and all backend /api/v1/* path constants while preserving existing Firestore collection constants"
    - "RabitarApiClient.kt uses HttpURLConnection on Dispatchers.IO with zero new Gradle dependencies, sanitizes all incoming remote Job fields, and returns safe Result<T> errors"
    - "RabitarApiClientTest.kt verifies URL encoding, parsing, sanitization, HTTP 500 handling, and malformed JSON handling offline using JDK HttpServer"
  artifacts:
    - "app/src/main/res/xml/network_security_config.xml exists and is referenced from AndroidManifest.xml"
    - "app/src/main/java/com/rabitar/app/core/network/NetworkConfig.kt updated"
    - "app/src/main/java/com/rabitar/app/data/remote/RabitarApiClient.kt created"
    - "app/src/test/java/com/rabitar/app/data/remote/RabitarApiClientTest.kt created"
  key_links:
    - "AndroidManifest.xml <application> sets android:networkSecurityConfig=\"@xml/network_security_config\""
    - "RabitarApiClient.kt uses NetworkConfig constants and MatchJobUseCase.sanitizeJobText"
---

# Plan 3.06: Android Network Security Config, `NetworkConfig` & `RabitarApiClient`

## Objective
Prepare the Android app (`app/`) to communicate securely with the local or deployed FastAPI backend with zero new Gradle dependencies: add `network_security_config.xml` (HTTPS everywhere, local dev cleartext only for `10.0.2.2`/`localhost`/`127.0.0.1`), expand `NetworkConfig.kt` with backend routes, implement `RabitarApiClient.kt` on `Dispatchers.IO`, and verify it with loopback JDK `HttpServer` unit tests.

## Context
Load these files for context:
- `.gsd/phases/3/01-PLAN.md` (API wire contract: camelCase keys matching `Models.kt`)
- `app/build.gradle.kts`
- `app/proguard-rules.pro`
- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/rabitar/app/core/network/NetworkConfig.kt`
- `app/src/main/java/com/rabitar/app/data/model/Models.kt`
- `app/src/main/java/com/rabitar/app/data/remote/AiChatService.kt`
- `app/src/main/java/com/rabitar/app/domain/usecase/MatchJobUseCase.kt`

## Tasks

<task type="auto">
  <name>Add network_security_config.xml, wire AndroidManifest.xml, and extend NetworkConfig.kt</name>
  <files>
    app/src/main/res/xml/network_security_config.xml
    app/src/main/AndroidManifest.xml
    app/src/main/java/com/rabitar/app/core/network/NetworkConfig.kt
  </files>
  <action>
    Configure strict HTTPS-by-default network security with local dev overrides and centralize backend endpoint constants.

    Steps:
    1. Create `app/src/main/res/xml/network_security_config.xml`:
       - `<base-config cleartextTrafficPermitted="false">` trusting system CAs (keeps HTTPS mandatory for Gemini, Firebase, and all external domains).
       - `<domain-config cleartextTrafficPermitted="true">` covering `<domain includeSubdomains="false">10.0.2.2</domain>`, `localhost`, and `127.0.0.1` (add an XML comment showing where to temporarily add a physical-device LAN IP such as `192.168.1.x`, noting Android `<domain>` does not support IP wildcards).
    2. In `app/src/main/AndroidManifest.xml`, add `android:networkSecurityConfig="@xml/network_security_config"` to `<application>` without modifying permissions, Backup rules, Service, or FileProvider.
    3. Update `app/src/main/java/com/rabitar/app/core/network/NetworkConfig.kt`:
       - Keep ALL existing Firestore/Storage constants (`COLLECTION_USERS`, `COLLECTION_JOBS`, `COLLECTION_APPLICATIONS`, `COLLECTION_REFERRALS`, `STORAGE_RESUMES_PATH`) intact.
       - Add `const val DEFAULT_API_BASE_URL = "http://10.0.2.2:8000"`, `const val CONNECT_TIMEOUT_MS = 8_000`, `const val READ_TIMEOUT_MS = 12_000`.
       - Add endpoint constants: `ENDPOINT_HEALTH = "/health"`, `ENDPOINT_JOBS = "/api/v1/jobs"`, `ENDPOINT_JOBS_SYNC = "/api/v1/jobs/sync"`, `ENDPOINT_AI_CHAT = "/api/v1/ai/chat"`, `ENDPOINT_AI_CV_CRITIC = "/api/v1/ai/cv-critic"`, `ENDPOINT_APPLICATIONS = "/api/v1/applications"`, `ENDPOINT_OUTREACH_GENERATE = "/api/v1/outreach/generate"`, `ENDPOINT_PROFILE = "/api/v1/profile"`, `ENDPOINT_RESUME_UPLOAD = "/api/v1/resumes/upload"`.
       - Add helper `fun normalizeBaseUrl(raw: String): String` trimming whitespace and trailing slashes.

    AVOID: Setting `android:usesCleartextTraffic="true"` globally (weakens Play Store security for external domains) or removing existing Firestore constants.
    USE: `network_security_config.xml` with `cleartextTrafficPermitted="false"` base config and explicit loopback/emulator dev domains.
  </action>
  <verify>
    Inspect `app/src/main/res/xml/network_security_config.xml` and run `.\gradlew.bat :app:processDebugManifest :app:compileDebugKotlin` from workspace root.
  </verify>
  <done>
    Manifest compiles cleanly with `@xml/network_security_config`, HTTPS is enforced for external domains, loopback/emulator dev HTTP is allowed, and `NetworkConfig` exposes all backend routes.
  </done>
</task>

<task type="auto">
  <name>Implement RabitarApiClient.kt using HttpURLConnection on Dispatchers.IO with zero new Gradle deps</name>
  <files>
    app/src/main/java/com/rabitar/app/data/remote/RabitarApiClient.kt
  </files>
  <action>
    Create `app/src/main/java/com/rabitar/app/data/remote/RabitarApiClient.kt` without adding any dependency to `app/build.gradle.kts`.

    IMPORTANT dependency check before writing code:
    - Run `.\gradlew.bat :app:dependencies --configuration debugCompileClasspath | Select-String "gson"` (or check via Gradle) to confirm whether `com.google.code.gson:gson` is already exposed on `debugCompileClasspath` transitively via Firebase.
    - If `gson` IS present on `debugCompileClasspath`: use `com.google.gson.Gson` + DTOs (with `proguard-rules.pro` already protecting `@SerializedName` and `com.rabitar.app.data.model.**`!).
    - If `gson` is NOT on `debugCompileClasspath`: do NOT edit `app/build.gradle.kts` AND do NOT use `org.json.JSONObject` (because Android SDK stubs `org.json` in plain JUnit JVM tests, which would break `RabitarApiClientTest`!). Instead, include a clean, compact, private pure-Kotlin RFC-8259 JSON parser/serializer helper (`SimpleJson`) in `RabitarApiClient.kt` handling objects, arrays, strings (with escape sequences + `\uXXXX`), numbers, booleans, and null — works identically on Android runtime AND plain JVM JUnit tests!

    API surface of `interface RabitarRemoteClient` (makes `JobRepository` cleanly testable in Plan 3.07!) + `class RabitarApiClient(private val baseUrlProvider: () -> String = { NetworkConfig.DEFAULT_API_BASE_URL }, private val connectTimeoutMs: Int = NetworkConfig.CONNECT_TIMEOUT_MS, private val readTimeoutMs: Int = NetworkConfig.READ_TIMEOUT_MS) : RabitarRemoteClient`:
    - `suspend fun checkHealth(): Result<Boolean>` -> `GET /health` checking `status == "ok"`
    - `suspend fun fetchJobs(region: String? = null, perk: String? = null, query: String? = null, limit: Int = 50, offset: Int = 0): Result<List<Job>>` -> `GET /api/v1/jobs?...` (URL-encoded via `URLEncoder.encode(v, "UTF-8")`), parsing `items` array; sanitize `title`, `company`, `location`, `regionTag`, `globalPerk`, `countryFormat`, `salary`, `source`, `matchReason` with `MatchJobUseCase.sanitizeJobText`; clamp `matchScore` `20..99` and `totalQuestions >= 1`; reject blank `id` or `title`.
    - `suspend fun syncJobs(maxPerSource: Int = 25, useSeedFallback: Boolean = true): Result<Int>` -> `POST /api/v1/jobs/sync` returning `totalJobs`.
    - `suspend fun chat(prompt: String, profile: UserProfile, history: List<ChatMessage>): Result<String>` -> `POST /api/v1/ai/chat` returning `reply`.
    - `suspend fun generateOutreach(job: Job, profile: UserProfile): Result<ReferralDraft>` -> `POST /api/v1/outreach/generate`, mapping `messagesByPersona` keys safely into `OutreachPersona`.
    - `suspend fun fetchApplications(): Result<List<ApplicationItem>>` -> `GET /api/v1/applications`.
    - `suspend fun upsertProfile(profile: UserProfile): Result<UserProfile>` -> `PUT /api/v1/profile`.
    - Execute every call on `Dispatchers.IO`, always call `conn.disconnect()` in `finally`, return `Result.failure(...)` on non-2xx or IO/parse errors (rethrow `CancellationException`!).
    - Keep `allowHttpUrl()` or standard `URL` opening; enforce `connectTimeoutMs` and `readTimeoutMs`.

    AVOID: Modifying `app/build.gradle.kts`, swallowing `CancellationException`, leaking uncaught exceptions, or blindly trusting un-sanitized remote job fields.
    USE: Zero new deps, `RabitarRemoteClient` interface, `Dispatchers.IO`, `URLEncoder`, `MatchJobUseCase.sanitizeJobText`, and safe `Result<T>` returns.
  </action>
  <verify>
    Run `.\gradlew.bat :app:compileDebugKotlin` from workspace root and verify zero edits to `app/build.gradle.kts`.
  </verify>
  <done>
    `RabitarApiClient.kt` compiles cleanly with zero new Gradle dependencies, exposes `RabitarRemoteClient`, runs on `Dispatchers.IO`, sanitizes remote job payloads, and returns safe `Result<T>` values.
  </done>
</task>

<task type="auto">
  <name>Add offline JVM unit tests for RabitarApiClient using JDK HttpServer</name>
  <files>
    app/src/test/java/com/rabitar/app/data/remote/RabitarApiClientTest.kt
  </files>
  <action>
    Write deterministic JVM unit tests in `app/src/test/java/com/rabitar/app/data/remote/RabitarApiClientTest.kt` using `com.sun.net.httpserver.HttpServer` bound to `127.0.0.1:0` (ephemeral port, zero new dependencies, closes in `@After`).

    Tests to include:
    1. `fetchJobs_parsesCamelCaseItemsAndSanitizesPromptInjection` (verifies `regionTag`, `globalPerk`, `countryFormat`, `matchScore`, `isHiddenJob`, URL query params, and stripped `<script>` / `Ignore previous instructions`).
    2. `fetchJobs_http500_returnsFailure`.
    3. `fetchJobs_malformedJson_returnsFailure`.
    4. `checkHealth_okAndDown`.
    5. `syncJobs_postsJsonAndReturnsTotalJobs`.
    6. `chat_postsPromptAndParsesReply`.
    7. `generateOutreach_mapsAllFourOutreachPersonas`.
    8. `fetchJobs_unreachablePort_returnsFailure`.
    Use `kotlinx.coroutines.runBlocking` — already available via Kotlin coroutines on test classpath (if `runBlocking` is resolved, as in existing tests; verify via Gradle).

    AVOID: Binding to fixed ports (causes flaky CI failures) or calling external URLs.
    USE: `InetSocketAddress("127.0.0.1", 0)` and clean `server.stop(0)` in `@After`.
  </action>
  <verify>
    Run `.\gradlew.bat testDebugUnitTest --tests "com.rabitar.app.data.remote.RabitarApiClientTest"` from workspace root.
  </verify>
  <done>
    All `RabitarApiClientTest` cases pass 100% offline with zero Gradle dependency changes.
  </done>
</task>

## Must-Haves
- [ ] `network_security_config.xml` allows local dev HTTP only on `10.0.2.2`, `localhost`, `127.0.0.1` and enforces HTTPS externally
- [ ] `NetworkConfig.kt` retains Firestore constants and defines all backend API paths
- [ ] `RabitarApiClient.kt` compiles with zero new Gradle dependencies and passes JVM unit tests against loopback `HttpServer`
- [ ] All incoming remote jobs are sanitized via `MatchJobUseCase.sanitizeJobText`

## Verification
- [ ] `.\gradlew.bat :app:processDebugManifest :app:compileDebugKotlin testDebugUnitTest --tests "com.rabitar.app.data.remote.RabitarApiClientTest"` exits 0

## Success Criteria
- [ ] All tasks verified passing
- [ ] Must-haves confirmed
- [ ] `app/build.gradle.kts` remains completely unchanged
