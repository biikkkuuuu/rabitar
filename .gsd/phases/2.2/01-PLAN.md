---
phase: 2.2
plan: 01
wave: 1
depends_on: []
files_modified:
  - app/src/main/java/com/rabitar/app/data/local/SecureStorage.kt
  - app/src/main/java/com/rabitar/app/data/local/SessionManager.kt
  - app/src/main/res/xml/backup_rules.xml
  - app/src/main/res/xml/data_extraction_rules.xml
  - app/src/test/java/com/rabitar/app/SecureStorageTest.kt
autonomous: true
gap_closure: false
must_haves:
  truths:
    - "Sensitive session values (Gemini API key, auth/Gmail tokens, user email, user phone) are encrypted with AES/GCM/NoPadding via Android Keystore (API 24+) and never stored as plaintext in SharedPreferences."
    - "Existing plaintext gemini_api_key, email, and phone entries in rabitar_session are migrated transparently to SecureStorage and stripped from plaintext storage."
    - "Every encryption call generates a fresh random 12-byte GCM IV, and tampered or corrupted ciphertext returns null safely without crashing."
    - "Encrypted prefs file rabitar_secure_prefs.xml is excluded from Android Auto Backup and data extraction."
  artifacts:
    - "app/src/main/java/com/rabitar/app/data/local/SecureStorage.kt"
    - "app/src/main/java/com/rabitar/app/data/local/SessionManager.kt"
    - "app/src/test/java/com/rabitar/app/SecureStorageTest.kt"
  key_links:
    - "SessionManager delegates sensitive reads/writes to SecureStorage"
    - "backup_rules.xml and data_extraction_rules.xml exclude rabitar_secure_prefs.xml alongside rabitar_session.xml"
---

# Plan 2.2.01: Android Keystore Encrypted Local Storage

## Objective
Add lightweight, dependency-free API 24+ encryption (`KeyGenParameterSpec` + `AES/GCM/NoPadding`) via `SecureStorage.kt` and integrate it into `SessionManager.kt` so sensitive fields (API keys, future OAuth/auth tokens, user email, and phone number) are no longer written as plaintext `SharedPreferences`, with transparent migration and JVM unit tests.

## Context
Load these files for context:
- `.gsd/SPEC.md`
- `.gsd/TODO.md`
- `app/build.gradle.kts` (confirm `minSdk = 24`)
- `app/src/main/java/com/rabitar/app/data/local/SessionManager.kt`
- `app/src/main/java/com/rabitar/app/RabitarApp.kt`
- `app/src/main/res/xml/backup_rules.xml`
- `app/src/main/res/xml/data_extraction_rules.xml`

## Tasks

<task type="auto">
  <name>Create API 24+ SecureStorage helper with AES/GCM/NoPadding</name>
  <files>
    app/src/main/java/com/rabitar/app/data/local/SecureStorage.kt
  </files>
  <action>
    Create `SecureStorage.kt` in `package com.rabitar.app.data.local` using standard Android Keystore + `javax.crypto.Cipher` (zero extra dependencies, `minSdk = 24`).

    Steps:
    1. Define a minimal `KeyValueStore` interface (`getString`, `putString`, `remove`, `contains`, `clear`) backed by `SharedPreferences` (`"rabitar_secure_prefs"`, `Context.MODE_PRIVATE`) in the primary Android constructor `SecureStorage(context: Context)`.
    2. Add an internal secondary/primary constructor accepting `store: KeyValueStore` and `keyProvider: () -> SecretKey` so pure JVM unit tests can supply an in-memory map store and a software AES-256 `SecretKey` without AndroidKeyStore or Robolectric.
    3. Implement `AesGcmCrypto` helper inside `SecureStorage.kt`:
       - Transformation: `"AES/GCM/NoPadding"`, GCM tag length: `128` bits, IV length: `12` bytes.
       - On encrypt: initialize `Cipher.getInstance("AES/GCM/NoPadding")` in `ENCRYPT_MODE` with `keyProvider()` and NO hardcoded IV so Keystore enforces randomized encryption (`setRandomizedEncryptionRequired(true)`). Read `cipher.iv` and `cipher.doFinal(plaintextBytes)`.
       - Encode envelope as `"v1:${hex(iv)}:${hex(ciphertext)}"` using a small pure-Kotlin hex encoder/decoder (100% API 24+ and JVM-safe; no `java.util.Base64` which requires API 26, and no `android.util.Base64` which breaks pure JUnit tests).
       - On decrypt: verify `"v1:"` prefix and 3 parts, hex-decode IV (must be 12 bytes) and ciphertext, decrypt with `GCMParameterSpec(128, iv)`. Catch `GeneralSecurityException` / `IllegalArgumentException` and return `null` (never throw on corrupted data and never log plaintext/keys).
    4. Implement Android Keystore key provider using `KeyStore.getInstance("AndroidKeyStore")`:
       - Alias: `"rabitar_secure_key_v1"`.
       - If missing, generate via `KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")` and `KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).setRandomizedEncryptionRequired(true).build()`.
    5. Expose `putString(key: String, value: String?)` (removes entry if `null`), `getString(key: String): String?` (removes unreadable/corrupted entry on decrypt failure and returns `null`), `remove(key: String)`, `contains(key: String): Boolean`, `clear()`.
    6. Keep `const val PREFS_NAME = "rabitar_secure_prefs"` in `companion object`.

    AVOID: `androidx.security:security-crypto` because it is deprecated and pulls heavy Tink transitive dependencies.
    AVOID: `java.util.Base64` because `minSdk = 24` and `java.util.Base64` requires API 26.
    AVOID: `setUserAuthenticationRequired(true)` because background session reads must work without biometric prompts.
  </action>
  <verify>
    `.\gradlew.bat compileDebugKotlin` exits 0 with zero errors in `SecureStorage.kt`.
  </verify>
  <done>
    `SecureStorage.kt` compiles cleanly on `minSdk = 24`, uses Keystore-backed `AES/GCM/NoPadding` with randomized IVs, and exposes a pure-JVM-testable constructor.
  </done>
</task>

<task type="auto">
  <name>Integrate SecureStorage into SessionManager and exclude encrypted prefs from backup</name>
  <files>
    app/src/main/java/com/rabitar/app/data/local/SessionManager.kt
    app/src/main/res/xml/backup_rules.xml
    app/src/main/res/xml/data_extraction_rules.xml
  </files>
  <action>
    Update `SessionManager.kt` to encrypt sensitive fields via `SecureStorage` while keeping existing public constructor call sites (`SessionManager(context)` in `RabitarApp.kt`) intact.

    Steps:
    1. Change constructor signature to `class SessionManager(context: Context, private val secureStorage: SecureStorage = SecureStorage(context))`.
    2. Migrate `geminiApiKey`:
       - Getter checks `secureStorage.getString(KEY_GEMINI_API_KEY)` first. If null/blank and legacy plaintext `prefs.contains(KEY_GEMINI_API_KEY)` exists, read legacy value, write it encrypted into `secureStorage` (if non-blank), call `prefs.edit().remove(KEY_GEMINI_API_KEY).apply()`, and return it.
       - Setter writes trimmed value to `secureStorage.putString(KEY_GEMINI_API_KEY, trimmed.ifEmpty { null })` and removes `KEY_GEMINI_API_KEY` from plaintext `prefs`.
    3. Add encrypted slots ready for Phase 2B OAuth/Firebase:
       - `var authToken: String` (`KEY_AUTH_TOKEN`, backed by `secureStorage`)
       - `var gmailRefreshToken: String` (`KEY_GMAIL_REFRESH_TOKEN`, backed by `secureStorage`)
    4. Encrypt `UserProfile.email` and `UserProfile.phone`:
       - On `userProfile` setter: write `email` to `secureStorage` (`KEY_USER_EMAIL`) and `phone` to `secureStorage` (`KEY_USER_PHONE`), and omit/blank `"email"` and `"phone"` from the JSON written to plaintext `rabitar_session` `KEY_USER_PROFILE_JSON`.
       - On `userProfile` getter: read `email` and `phone` from `secureStorage`; if missing and legacy JSON still contains non-empty `"email"` or `"phone"`, migrate them to `secureStorage` and immediately rewrite `KEY_USER_PROFILE_JSON` with those fields removed.
    5. Exclude `rabitar_secure_prefs.xml` in both `backup_rules.xml` (`<exclude domain="sharedpref" path="rabitar_secure_prefs.xml" />`) and `data_extraction_rules.xml` (`<cloud-backup>` and `<device-transfer>` both excluding `rabitar_session.xml` and `rabitar_secure_prefs.xml`).

    AVOID: Breaking `SessionManager(context)` default call site in `RabitarApp.kt`.
    AVOID: Storing plaintext email, phone, or API keys in `rabitar_session.xml` after write or migration.
  </action>
  <verify>
    `.\gradlew.bat compileDebugKotlin` exits 0 and both XML backup files contain `rabitar_secure_prefs.xml`.
  </verify>
  <done>
    `SessionManager` encrypts API key, tokens, email, and phone in `SecureStorage`, migrates legacy plaintext entries on read, and backup/extraction rules exclude both `rabitar_session.xml` and `rabitar_secure_prefs.xml`.
  </done>
</task>

<task type="auto">
  <name>Add JVM unit tests for SecureStorage encryption and corruption handling</name>
  <files>
    app/src/test/java/com/rabitar/app/SecureStorageTest.kt
  </files>
  <action>
    Write focused JUnit 4 unit tests in `app/src/test/java/com/rabitar/app/SecureStorageTest.kt` using an in-memory `KeyValueStore` and a 256-bit AES `KeyGenerator` secret key (no Android framework needed).

    Test cases:
    1. Round-trip encrypt/decrypt returns original ASCII, Unicode/Devanagari, and empty strings while raw stored value does not contain plaintext.
    2. Encrypting the same plaintext twice produces two distinct ciphertext envelopes (proves random IV per write).
    3. Tampering with a single byte/character in the ciphertext or IV causes `getString` to return `null` and clean up the corrupted entry.
    4. `putString(key, null)`, `remove(key)`, and `clear()` behave consistently with `contains(key)`.
    5. Non-`v1:` legacy/malformed strings stored directly in the backing store return `null` safely without throwing.
  </action>
  <verify>
    `.\gradlew.bat testDebugUnitTest --tests "com.rabitar.app.SecureStorageTest"` passes all tests.
  </verify>
  <done>
    All `SecureStorageTest` cases pass on JVM with zero failures and zero skipped tests.
  </done>
</task>

## Must-Haves
After all tasks complete, verify:
- [ ] `SecureStorage.kt` uses API 24+ `KeyGenParameterSpec` + `AES/GCM/NoPadding` with zero extra libraries
- [ ] `SessionManager.kt` stores `geminiApiKey`, `authToken`, `gmailRefreshToken`, `email`, and `phone` exclusively via `SecureStorage` with legacy migration
- [ ] `backup_rules.xml` and `data_extraction_rules.xml` exclude `rabitar_secure_prefs.xml`
- [ ] `SecureStorageTest` passes via `.\gradlew.bat testDebugUnitTest`

## Success Criteria
- [ ] All tasks verified passing
- [ ] Must-haves confirmed
- [ ] No regressions in existing `MatchJobUseCaseTest` or other unit tests
