# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project status

A simple local D-Day (countdown/count-up) app. The KMP project is scaffolded (still the Compose Multiplatform template; no D-Day features yet).

- Target: Android first. iOS is undecided for now — keep shared logic in common code so iOS can be added later, but don't build iOS targets until decided.
- Stack: Kotlin Multiplatform (KMP), developed in Android Studio.
- Fully local: no server, no backend, no network. All data stays on device.

## Build & test

Run from the repo root with the PowerShell tool. **Unverified**: these task names are inferred from the Gradle config and have not been run yet. Fix them here once confirmed.

- Debug APK: `.\gradlew.bat :androidApp:assembleDebug`
- Install on device/emulator: `.\gradlew.bat :androidApp:installDebug`
- Shared host (JVM) tests: `.\gradlew.bat :shared:testAndroidHostTest`
- Single test class: `.\gradlew.bat :shared:testAndroidHostTest --tests "com.nis4newt.dday.SharedCommonTest"`

The build requires JDK 21 (`gradle/gradle-daemon-jvm.properties`). Running Gradle from the command line may try to auto-download it (Azul Zulu 21), which failed once. Prefer running builds from Android Studio, or point `JAVA_HOME` at its bundled JDK. Ask the user before triggering large downloads.

## Architecture

- Modules: `:androidApp` (thin Android shell) and `:shared` (KMP library). Package `com.nis4newt.dday`.
- `:androidApp` holds only `MainActivity`, which calls `App()`. No business logic here.
- `:shared/commonMain` holds the UI (Compose Multiplatform + Material3, entry point `App.kt`), domain and data logic. Keep it free of Android-only APIs so iOS can be added later.
- Platform-specific code goes through `expect`/`actual` (e.g. `Platform.kt` with `Platform.android.kt` in `androidMain`).
- Only an Android target exists in `:shared`. Do not add iOS targets until the user decides.
- Versions live in `gradle/libs.versions.toml` (AGP 9, Kotlin 2.5, Compose Multiplatform 1.13, minSdk 24, compileSdk/targetSdk 37).
- Template leftovers to remove when real features start: `Greeting.kt`, `GreetingUtil.kt`, the "Click me!" UI in `App.kt`, and `composeResources/drawable/compose-multiplatform.xml`.
- Local storage: Room (KMP-supported version) is the chosen approach. Not yet added to the build; it needs KSP and a bundled SQLite driver. Keep entities/DAOs in `shared/commonMain` so iOS can reuse them.
- Not decided yet: date library (kotlinx-datetime is the candidate). Record the decision here when made.

## Repository

- Remote: `origin` → `git@github.com:Nis4Newt/DDay.git` (public GitHub repo), default branch `main`.
- Platform: Windows; the user communicates in Korean.

## Shell

Use the PowerShell tool for all shell commands, not Bash. Permission allow/deny rules in `.claude/settings.local.json` are written only for PowerShell, so the same command run through Bash will prompt for approval.

## Git push

Never run `git push` on your own initiative — push only when the user explicitly asks for it in the current request. `main` branch protection exempts admins, and agents act with the owner's admin account, so GitHub will not stop a direct push to `main`; this rule is the safeguard.
