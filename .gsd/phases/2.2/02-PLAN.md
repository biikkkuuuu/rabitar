---
phase: 2.2
plan: 02
wave: 1
depends_on: []
files_modified:
  - app/src/main/AndroidManifest.xml
  - app/src/main/res/values/strings.xml
  - app/src/main/java/com/rabitar/app/data/network/NetworkMonitor.kt
  - app/src/main/java/com/rabitar/app/RabitarApp.kt
autonomous: true
gap_closure: false
must_haves:
  truths:
    - "AndroidManifest.xml declares android.permission.ACCESS_NETWORK_STATE."
    - "NetworkMonitor uses ConnectivityManager.NetworkCallback (API 24+) to expose a live StateFlow<Boolean> (isOnline)."
    - "Switching between Wi-Fi and cellular re-evaluates activeNetwork capabilities before marking the app offline."
    - "RabitarApp initializes an application-scoped NetworkMonitor instance safely without leaking Activity context."
  artifacts:
    - "app/src/main/AndroidManifest.xml"
    - "app/src/main/java/com/rabitar/app/data/network/NetworkMonitor.kt"
    - "app/src/main/java/com/rabitar/app/RabitarApp.kt"
  key_links:
    - "RabitarApp.onCreate() creates and starts NetworkMonitor with application context"
    - "strings.xml defines concise offline pill copy referenced by the UI layer"
---

# Plan 2.2.02: Live ConnectivityManager Network Monitor

## Objective
Add `ACCESS_NETWORK_STATE` permission and build an API 24+ `ConnectivityManager.NetworkCallback` monitor (`NetworkMonitor.kt`) exposing `StateFlow<Boolean>` (`isOnline`), initialized once on `RabitarApp` so the ViewModel, `DataStateView`, offline status pill, and AI router react automatically to connectivity changes.

## Context
Load these files for context:
- `.gsd/TODO.md`
- `app/build.gradle.kts` (confirm `minSdk = 24`)
- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/rabitar/app/RabitarApp.kt`
- `app/src/main/res/values/strings.xml`

## Tasks

<task type="auto">
  <name>Add ACCESS_NETWORK_STATE permission and offline status string</name>
  <files>
    app/src/main/AndroidManifest.xml
    app/src/main/res/values/strings.xml
  </files>
  <action>
    Update manifest permissions and minimal UI copy for offline detection.

    Steps:
    1. In `app/src/main/AndroidManifest.xml`, add `<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />` next to `INTERNET`.
    2. In `app/src/main/res/values/strings.xml`, add concise human-crafted strings:
       - `<string name="status_offline">Offline</string>`
       - `<string name="action_load_more">Load more</string>`
       (Keep existing `state_offline` `"No internet connection"` untouched.)

    AVOID: Adding verbose banners or marketing-style offline copy.
  </action>
  <verify>
    `.\gradlew.bat processDebugManifest` exits 0 and `AndroidManifest.xml` contains `ACCESS_NETWORK_STATE`.
  </verify>
  <done>
    Manifest declares `ACCESS_NETWORK_STATE` and `strings.xml` contains `status_offline` and `action_load_more`.
  </done>
</task>

<task type="auto">
  <name>Create API 24+ NetworkMonitor and wire it into RabitarApp</name>
  <files>
    app/src/main/java/com/rabitar/app/data/network/NetworkMonitor.kt
    app/src/main/java/com/rabitar/app/RabitarApp.kt
  </files>
  <action>
    Implement `NetworkMonitor.kt` using `ConnectivityManager.NetworkCallback` (API 24+) and initialize it on `RabitarApp`.

    Steps:
    1. Create `app/src/main/java/com/rabitar/app/data/network/NetworkMonitor.kt` (`package com.rabitar.app.data.network`):
       - Expose `interface ConnectivityObserver` with `val isOnline: StateFlow<Boolean>` and `fun refresh(): Boolean` so `MainViewModel` can be unit-tested cleanly on JVM without Android framework classes.
       - Implement `class NetworkMonitor(context: Context) : ConnectivityObserver` using `context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager`.
       - Check connectivity via `computeIsOnline()`: query `connectivityManager.activeNetwork`, get `getNetworkCapabilities(activeNetwork)`, and return `true` when `NET_CAPABILITY_INTERNET` is present (and `NET_CAPABILITY_VALIDATED` when reported — note: handle `NET_CAPABILITY_INTERNET && NET_CAPABILITY_VALIDATED` safely so captive portals don't falsely look online).
       - Register `NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build()` callback wrapped in `runCatching` (guards against OEM `SecurityException` or callback limit errors).
       - On `onAvailable`, `onCapabilitiesChanged`, `onLost`, and `onUnavailable`: re-evaluate `computeIsOnline()` and update `_isOnline.value` rather than blindly setting `false` on `onLost` (prevents flicker during Wi-Fi -> cellular handover).
       - Add `fun unregister()` wrapped in `runCatching` with an `isRegistered` guard so double-unregister never throws.
       - Initialize `_isOnline` synchronously using `computeIsOnline()`.
    2. In `RabitarApp.kt`, add `lateinit var networkMonitor: NetworkMonitor` (`private set`) and initialize `networkMonitor = NetworkMonitor(this)` inside `onCreate()`.

    AVOID: Deprecated `activeNetworkInfo` / `isConnected` APIs.
    AVOID: Passing `Activity` context into `NetworkMonitor` (always use `applicationContext`).
    AVOID: Setting `_isOnline.value = false` unconditionally inside `onLost` because handing off Wi-Fi to mobile data fires `onLost` for the old network while the new network is already active.
  </action>
  <verify>
    `.\gradlew.bat compileDebugKotlin` exits 0 with zero deprecation errors in `NetworkMonitor.kt`.
  </verify>
  <done>
    `NetworkMonitor` exposes `ConnectivityObserver.isOnline: StateFlow<Boolean>`, safely registers/unregisters `NetworkCallback` on API 24+, and initializes inside `RabitarApp.onCreate()`.
  </done>
</task>

## Must-Haves
After all tasks complete, verify:
- [ ] `ACCESS_NETWORK_STATE` permission is present in `AndroidManifest.xml`
- [ ] `NetworkMonitor` implements `ConnectivityObserver` with `StateFlow<Boolean>` `isOnline` and safe `refresh()`/`unregister()`
- [ ] `RabitarApp` owns the singleton `networkMonitor` using application context
- [ ] `.\gradlew.bat compileDebugKotlin` passes cleanly

## Success Criteria
- [ ] All tasks verified passing
- [ ] Must-haves confirmed
- [ ] No regressions in tests
