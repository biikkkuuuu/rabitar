---
phase: 2.2
plan: 08
wave: 5
depends_on: ["07"]
files_modified:
  - app/proguard-rules.pro
autonomous: true
gap_closure: false
must_haves:
  truths:
    - "app/proguard-rules.pro safely preserves data models, annotations, Firestore @PropertyName fields, Gson reflection hooks, and Kotlin Coroutines service loaders under R8 minification."
    - "Full verification pipeline passes: testDebugUnitTest, compileDebugAndroidTestKotlin, assembleDebug, and assembleRelease (including R8/ProGuard and lintVitalAnalyzeRelease) with isMinifyEnabled = true and isShrinkResources = true."
  artifacts:
    - "app/proguard-rules.pro"
  key_links:
    - "app/build.gradle.kts release buildType applies proguard-rules.pro during assembleRelease"
---

# Plan 2.2.08: ProGuard/R8 Hardening & Full Release Build Verification

## Objective
Harden `app/proguard-rules.pro` for safe R8 shrinking/obfuscation across Rabitar's models, annotations, Coroutines, Compose, and future Gson/Firestore usage, then execute and verify the full Gradle test/build pipeline (`testDebugUnitTest`, `compileDebugAndroidTestKotlin`, `assembleDebug`, and `assembleRelease`).

## Context
Load these files for context:
- `app/proguard-rules.pro`
- `app/build.gradle.kts`
- `app/src/main/java/com/rabitar/app/data/model/Models.kt`
- `app/src/main/AndroidManifest.xml`

## Tasks

<task type="auto">
  <name>Harden app/proguard-rules.pro for R8 release safety</name>
  <files>
    app/proguard-rules.pro
  </files>
  <action>
    Expand `app/proguard-rules.pro` cleanly without overly broad `-keep class **` rules that defeat R8 shrinking.

    Include targeted rules:
    1. Attributes: `-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, SourceFile, LineNumberTable` (preserves crash stack traces and generic type signatures).
    2. Rabitar models & Firestore `@PropertyName`:
       - Keep existing `@com.google.firebase.firestore.PropertyName` rule.
       - `-keep class com.rabitar.app.data.model.** { *; }` (preserves data classes, enums, and fields used by serialization/reflection).
       - `-keep class androidx.annotation.Keep` and `-keep @androidx.annotation.Keep class * { *; }`.
    3. Gson defensive rules (for transitive/Phase 2B usage without breaking R8 if absent):
       - `-keepclassmembers,allowobfuscation class * { @com.google.gson.annotations.SerializedName <fields>; }`
       - `-dontwarn com.google.gson.**`
    4. Kotlin Coroutines safety:
       - `-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}`
       - `-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}`
       - `-dontwarn kotlinx.coroutines.**`
    5. Keystore / AndroidX / Compose: Rely on SDK & AndroidX consumer ProGuard rules (no broad Compose/AndroidX keep rules needed).

    AVOID: `-dontobfuscate` or `-keep class com.rabitar.app.** { *; }` (defeats R8 hardening and bloats APK).
    AVOID: Disabling `isMinifyEnabled` or `isShrinkResources` in `app/build.gradle.kts`.
  </action>
  <verify>
    `Select-String -Path app/proguard-rules.pro -Pattern "data\.model|PropertyName|SerializedName|MainDispatcherFactory|CoroutineExceptionHandler"` matches all 5 patterns, and `Select-String -Path app/proguard-rules.pro -Pattern "dontobfuscate"` returns no matches.
  </verify>
  <done>
    `app/proguard-rules.pro` is tightened for Play Store R8 builds without disabling shrinking or obfuscation.
  </done>
</task>

<task type="auto">
  <name>Run full unit test, androidTest compile, debug, and R8 release build verification</name>
  <files>
    app/proguard-rules.pro
  </files>
  <action>
    Run the full Gradle verification command from the repository root:

    `.\gradlew.bat testDebugUnitTest compileDebugAndroidTestKotlin assembleDebug assembleRelease`

    If R8 (`minifyReleaseWithR8`) or `lintVitalAnalyzeRelease` reports a concrete missing-class warning or lint error:
    - Inspect the exact diagnostic output.
    - Add only the minimal targeted `-dontwarn` rule in `app/proguard-rules.pro` (or fix the specific offending line if it is a real bug/lint error in project code).
    - Re-run `.\gradlew.bat testDebugUnitTest compileDebugAndroidTestKotlin assembleDebug assembleRelease` until all 4 tasks succeed cleanly.

    Confirm outputs exist:
    - `app/build/outputs/apk/debug/app-debug.apk`
    - `app/build/outputs/apk/release/app-release-unsigned.apk` (unsigned expected until Phase 2B/4 Play Console keystore setup).
  </action>
  <verify>
    `.\gradlew.bat testDebugUnitTest compileDebugAndroidTestKotlin assembleDebug assembleRelease` exits 0 with zero test failures, and both debug and release APKs exist.
  </verify>
  <done>
    Unit tests pass, Compose UI tests compile, debug APK builds, and R8/ProGuard release build (`assembleRelease` + `lintVitalAnalyzeRelease`) succeeds cleanly.
  </done>
</task>

## Must-Haves
After all tasks complete, verify:
- [ ] `app/proguard-rules.pro` keeps data models, annotations, Firestore `@PropertyName`, Gson `@SerializedName`, and Coroutines safely
- [ ] `isMinifyEnabled = true` and `isShrinkResources = true` remain enabled in `app/build.gradle.kts`
- [ ] `.\gradlew.bat testDebugUnitTest compileDebugAndroidTestKotlin assembleDebug assembleRelease` exits 0
- [ ] Release APK generated under `app/build/outputs/apk/release/`

## Success Criteria
- [ ] All tasks verified passing
- [ ] Must-haves confirmed
- [ ] Zero regressions across all Phase 2.2 unit tests and builds
