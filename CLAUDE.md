# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project status

A simple local D-Day (countdown/count-up) app. The basic D-Day features (list, add/edit/delete, repeat, lunar dates, local storage) are in place and being tested by the user.

- Target: Android first. iOS is undecided for now — keep shared logic in common code so iOS can be added later, but don't build iOS targets until decided.
- Stack: Kotlin Multiplatform (KMP), developed in Android Studio.
- Fully local: no server, no backend, no network. All data stays on device.

## Working with the user

The user is not experienced with Android development. They want me to decide the implementation structure myself, and to explain the relevant Android/KMP concepts briefly when I work on them (Room, ViewModel, navigation, etc.). Feature requirements live in `README.md`.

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
- Platform-specific code goes behind a common interface or `expect`/`actual`, with the Android side in `androidMain` (e.g. `LunarConverter` / `AndroidLunarConverter`).
- Only an Android target exists in `:shared`. Do not add iOS targets until the user decides.
- Versions live in `gradle/libs.versions.toml` (AGP 9, Kotlin 2.5, Compose Multiplatform 1.13, minSdk 24, compileSdk/targetSdk 37).
- UI (`shared/.../ui`): `EventListScreen` (scrolling list with focus/blur effect, FAB), `EventEditDialog` (add/edit), `EventListViewModel` (state + actions), `EventForm.kt` (pure form validation/conversion, unit-tested). `App(repository, lunarConverter)` wires them. Android creates the shared DB/repository once via `AndroidAppContainer` and passes them from `MainActivity`.
- Dates are entered as year/month/day number fields (no date picker yet).
- Local storage: Room (KMP-supported version). Keep entities/DAOs in `shared/commonMain` so iOS can reuse them.
- Add/edit dialog: tapping 양력/음력 fills today's date in that calendar (no conversion of the typed date). The 윤달 checkbox is always shown for lunar input (user's choice).
- Lunar calendar: no external library. A common `LunarConverter` interface; the Android implementation uses `android.icu.util.ChineseCalendar` (supports leap months, API 24+). Known caveat: it follows the Chinese calendar, which rarely differs by a day from the Korean lunar calendar. iOS would use `NSCalendar` (chinese) later.
- Rules: D-N for future, D+N for past; an event counts as completed once its date has passed, and the removal delay is counted from then. Repeat intervals: weekly/monthly/yearly.
- Lunar repeat rules: if the leap month does not exist in a year, use the normal month; if day 30 does not exist, use day 29. Lunar weekly repeat is treated as a plain 7-day solar interval.
- Date library: kotlinx-datetime. Pass "today" into domain functions instead of reading the clock inside them.
- Domain code lives in `shared/commonMain/.../domain` (`Models.kt`, `DDayCalculator.kt`, `LunarConverter.kt` interface). The Android implementation is `AndroidLunarConverter` in `androidMain`.
- Storage (`shared/.../data`): Room 2.8.5 + `BundledSQLiteDriver`, KSP 2.3.15. `EventEntity`/`EventDao`/`AppDatabase` in commonMain, `createAppDatabase(context)` in androidMain, `EventRepository` maps entity <-> `DDayEvent`. Room schema JSON goes to `shared/schemas` (commit it). With iOS later, add the matching `kspIos*` configurations.
- Status: domain and data layers build in Android Studio (Room schema JSON was generated and the app launches). The screens have been run by the user. The latest fixes (lunar year offset, hidden repeat events, calendar toggle) have not been confirmed by a build yet, and unit/device tests have not been confirmed.

## Repository

- Remote: `origin` → `git@github.com:Nis4Newt/DDay.git` (public GitHub repo), default branch `main`.
- Platform: Windows; the user communicates in Korean.

## Shell

Use the PowerShell tool for all shell commands, not Bash. Permission allow/deny rules in `.claude/settings.local.json` are written only for PowerShell, so the same command run through Bash will prompt for approval.

## Git push

Never run `git push` on your own initiative — push only when the user explicitly asks for it in the current request. `main` branch protection exempts admins, and agents act with the owner's admin account, so GitHub will not stop a direct push to `main`; this rule is the safeguard.
