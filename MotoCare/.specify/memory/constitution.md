# MotoCare Constitution

## Core Principles

### I. Kotlin & Compose First
All UI and application code uses Kotlin with Jetpack Compose and Material 3, keeping existing visual design tokens (`Brand`, `White`, `Bg`, `Ink`, etc.) and navigation patterns (`Navigator`, `LocalNav`) consistent across screens.

### II. Version Catalog & Gradle Discipline
All dependencies and Gradle plugins are declared in `gradle/libs.versions.toml` and consumed via type-safe aliases (`libs.*`) in `build.gradle.kts` and `app/build.gradle.kts`. Never hardcode library versions inside module build scripts.

### III. Test-First for Pure Logic & Verification Gates
Pure domain logic (phone number normalization, validation, error mapping, state transitions) must be extracted into testable Kotlin units with JUnit unit tests written before or alongside implementation. Every change must pass `./gradlew testDebugUnitTest` and `./gradlew assembleDebug` before completion.

### IV. Incremental, Scoped Delivery
Features are delivered in thin, vertical slices matching the approved specification. Unrequested scope (such as Firestore persistence or profile editing during an Auth-only milestone) is explicitly deferred rather than mixed into the diff.

### V. Security & Configuration Hygiene
Never hardcode API keys, OTP secrets, or user credentials in source files. Firebase configuration relies solely on `app/google-services.json`, and user-facing auth errors are mapped to safe, actionable Vietnamese messages without leaking internal stack traces.

## Technical Constraints
- Target platform: Android (`minSdk = 30`, `compileSdk = 37`, `targetSdk = 37`), JVM target 11.
- Package namespace: `com.example.motocare`.
- Build & test commands (Windows): `.\gradlew.bat testDebugUnitTest` and `.\gradlew.bat assembleDebug`.

## Governance
This constitution governs specification, planning, and implementation in the MotoCare repository. Amendments require updating this file with a version increment.

**Version**: 1.0.0 | **Ratified**: 2026-11-30 | **Last Amended**: 2026-11-30
