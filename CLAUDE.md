# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project status

A simple local D-Day (countdown/count-up) app. The basic D-Day features (list, add/edit/delete, repeat, lunar dates, local storage) are in place and being tested by the user.

- Target: Android first. iOS is undecided for now — keep shared logic in common code so iOS can be added later, but don't build iOS targets until decided.
- Stack: Kotlin Multiplatform (KMP), developed in Android Studio.
- Fully local: no server, no backend, no network. All data stays on device.

## Working with the user

The user is not experienced with Android development. They want me to decide the implementation structure myself, and to explain the relevant Android/KMP concepts briefly when I work on them (Room, ViewModel, navigation, etc.). Feature requirements live in `README.md`. Planning/design docs (Korean) live in `planning/`: `index.md` lists them and keeps the version history, with one doc per feature area. When a feature, rule or decision changes, update the matching `planning/` doc (and the version table in `index.md`) along with the code.

## Build & test

Run from the repo root with the PowerShell tool. **Unverified**: these task names are inferred from the Gradle config and have not been run yet. Fix them here once confirmed.

- Debug APK: `.\gradlew.bat :androidApp:assembleDebug`
- Install on device/emulator: `.\gradlew.bat :androidApp:installDebug`
- Shared host (JVM) tests: `.\gradlew.bat :shared:testAndroidHostTest`
- Single test class: `.\gradlew.bat :shared:testAndroidHostTest --tests "com.wandoo.dday.SharedCommonTest"`

The build requires JDK 21 (`gradle/gradle-daemon-jvm.properties`). Running Gradle from the command line may try to auto-download it (Azul Zulu 21), which failed once. Prefer running builds from Android Studio, or point `JAVA_HOME` at its bundled JDK. Ask the user before triggering large downloads.

## Architecture

- Modules: `:androidApp` (thin Android shell) and `:shared` (KMP library). Package and applicationId `com.wandoo.dday` (renamed from `com.nis4newt.dday` before release; the applicationId can never change once on Play).
- `:androidApp` holds `MainActivity` (calls `App()`) and the Android-only home-screen widget. No business logic here.
- App icon: the user's artwork, kept at `store/app-icon-source-1024.png` (solid `#0F4C81` background, white text). Adaptive icon = `@color/ic_launcher_background` + `mipmap-*/ic_launcher_foreground.png` (the text extracted to alpha, 56% of the 108dp canvas so it stays in the safe zone; also used as the Android 13 `monochrome` layer). `ic_launcher.png` / `ic_launcher_round.png` are the pre-Android 8 fallbacks. `store/play-icon-512.png` is the Play Store icon. Signing keys, `keystore.properties` and `androidApp/release/` are gitignored.
- Widget (`androidApp/.../widget`, Jetpack Glance 1.1.1): `DDayWidget` shows upcoming rows (days >= 0, nearest first, built with the shared `buildEventRows`) in a scrollable list. Top/bottom edges are faded by fixed gradient overlays (`widget_fade_*` drawables, tinted at runtime with the palette background; `widget_colors.xml` only holds the default-palette values), because a widget cannot know its scroll position. The scrollbar cannot be hidden or moved through RemoteViews, so side padding is on each row (`ROW_SIDE_PADDING`), not on the `LazyColumn`, which keeps the scrollbar at the widget's right edge instead of beside the text. Redraw triggers: `MainActivity` calls `updateAll` when the DB flow changes, `WidgetMidnightAlarm` (inexact RTC alarm, rescheduled on every draw), and TIME_SET/TIMEZONE_CHANGED. Tapping opens the app. Two picker entries with the same content: 2×2 (`DDayWidgetReceiver`, `dday_widget_info.xml`) and 2×4 (`DDayWidgetTallReceiver`, `dday_widget_tall_info.xml`); both are resizable. Glance's resource-id `ColorProvider(@ColorRes)` is `@RestrictTo`, so widget colors use `androidx.glance.color.ColorProvider(day, night)` built from the palette (`WidgetColors.from`).
- Color palettes (`planning/09-color-palette.md`): `ui/Palettes.kt` `ThemePalette` enum (DEFAULT = Material 3 baseline, plus OCEAN/FOREST/SUNSET/BLOSSOM/MONO). Non-default schemes are computed without a library: each palette is a hue + saturation, `toneColor` binary-searches HSL lightness to hit a CIE L* tone, and tones map to M3 roles. `PalettesTest` checks text contrast >= 4.5 for every palette/mode. The choice is stored by enum name in SharedPreferences via the common `SettingsStore` (`AndroidSettingsStore`, held by `AndroidAppContainer.settings`), not in Room, so never rename palette constants after release. "색상" button at top-right of the list opens `PalettePickerDialog` (tap applies immediately). The widget gets colors via `ThemePalette.widgetColors` (plain `Color`s, because `:androidApp` doesn't depend on material3). Background is `secondaryContainer` (same as the focused list row) with `onSecondaryContainer` text, the D-number uses `primary` (`accent`), and a D-Day (days == 0) row's D-number uses red (`today`: `error` in light mode, a stronger fixed `FF9C94` in dark mode, still >= 4.5 contrast). The fade drawables are tinted with the background. The palette is collected as state inside `provideContent`, not read once in `provideGlance`: while a Glance session is alive (~45 s after a draw), `updateAll` only recomposes and does not re-run `provideGlance`. `MainActivity` calls `updateAll` when the palette changes.
- Theme: `ui/Theme.kt` `DDayTheme(palette)` follows the system dark mode with the chosen palette's light/dark scheme. UI code must use `MaterialTheme.colorScheme` roles, never hard-coded colors. The Android window theme `Theme.DDay` (`values/` and `values-night/themes.xml`) avoids a white flash on launch in dark mode; `enableEdgeToEdge()` picks the status bar icon color. `MainActivity` declares `configChanges="uiMode"` so toggling dark mode recolors without recreating the activity (open dialogs and typed input survive, since `App`'s dialog state is a plain `remember`); `onConfigurationChanged` re-runs `enableEdgeToEdge()` to update the status bar icons.
- `:shared/commonMain` holds the UI (Compose Multiplatform + Material3, entry point `App.kt`), domain and data logic. Keep it free of Android-only APIs so iOS can be added later.
- Platform-specific code goes behind a common interface or `expect`/`actual`, with the Android side in `androidMain` (e.g. `LunarConverter` / `AndroidLunarConverter`).
- Only an Android target exists in `:shared`. Do not add iOS targets until the user decides.
- Versions live in `gradle/libs.versions.toml` (AGP 9, Kotlin 2.5, Compose Multiplatform 1.13, minSdk 24, compileSdk/targetSdk 37).
- UI (`shared/.../ui`): `EventListScreen` (scrolling list with focus/blur effect, FAB), `EventEditDialog` (add/edit), `DeleteConfirmDialog` (asks before 제거; repeating events warn that all occurrences go), `EventListViewModel` (state + actions), `EventForm.kt` (pure form validation/conversion, unit-tested). `App(repository, lunarConverter)` wires them. Android creates the shared DB/repository once via `AndroidAppContainer` and passes them from `MainActivity`.
- Dates are entered as year/month/day number fields. Solar date fields (one-time solar dates and every repeat start date, `FormInput.usesSolarDate`) also get a "달력" button that opens `SolarDatePickerDialog` (Material3 `DatePickerDialog`, 1900-2100, UTC-midnight millis converted via epoch days). Its title, headline and month label are forced to Korean (`KoreanDateFormatter`, custom title/headline) regardless of phone language; the text-input mode toggle is hidden. Weekday initials still follow the phone language. Lunar dates have no calendar on purpose (the picker is solar-only; user's choice).
- Local storage: Room (KMP-supported version). Keep entities/DAOs in `shared/commonMain` so iOS can reuse them.
- Add/edit dialog: tapping 양력/음력 fills today's date in that calendar (no conversion of the typed date). The 윤달 checkbox is always shown for lunar input (user's choice).
- Lunar calendar: no external library. A common `LunarConverter` interface; the Android implementation uses `android.icu.util.ChineseCalendar` (supports leap months, API 24+). Known caveat: it follows the Chinese calendar, which rarely differs by a day from the Korean lunar calendar. iOS would use `NSCalendar` (chinese) later.
- Rules: D-N for future, D+N for past; an event counts as completed once its date has passed, and the removal delay is counted from then (one-time events only; repeating events are never auto-removed).
- Repeat rules (`RepeatType` + `RepeatRule` in `Models.kt`; full list in README "날짜 설정 규칙"): weekly on one weekday; monthly on day n (skip months without it) / nth weekday 1-5 (skip if missing) / last weekday / last day; yearly m/d (Feb 29 -> Feb 28); every n days/weeks/months from the start date (n months clamps to month end); lunar yearly. "n째주" (calendar-row weeks) is intentionally not supported. Every repeat has a solar start date (`baseDate`).
- Lunar: one-time lunar dates and lunar yearly repeats only. If the leap month does not exist in a year, use the normal month; if day 30 does not exist, use day 29.
- List display: "매번 표기" repeats show the latest past occurrence plus at most 12 upcoming ones within 5 years (`DDayCalculator.MAX_UPCOMING` / `UPCOMING_YEARS`). The ViewModel recomputes at midnight (`todayFlow`). Focus is always the row nearest the viewport center, derived live while scrolling; when a scroll stops it snaps to exact center. Memo and 수정/제거 buttons show only after tapping a row (`expandedKey`), and collapse when focus moves away. Rows are borderless light-tinted cards. A bottom "홈" button refocuses the nearest upcoming row. The app version (`versionName` in `androidApp/build.gradle.kts`, passed in from `MainActivity`) is shown small at the top. Saving a one-time event already past its removal date is rejected with an error. The app is portrait-only.
- DB migrations (`data/Migrations.kt` holds the rules): version 2 is the release baseline (`RELEASE_BASELINE_DB_VERSION`) and its data is never wiped. Only the pre-release version 1 is recreated (`fallbackToDestructiveMigrationFrom`); any other version bump without a migration crashes on open, on purpose. For a schema change: bump `version`, commit the new `shared/schemas` JSON, use `autoMigrations` for added columns/tables (with `@RenameColumn`/`@DeleteColumn` specs) or add a `Migration` to `MANUAL_MIGRATIONS`. Enums are stored by name, so never rename or remove enum constants after release without a manual migration. Device test `DbMigrationTest` builds a v2 DB with raw SQL (copied from `2.json`) and checks the data survives opening with the current config.
- Date library: kotlinx-datetime. Pass "today" into domain functions instead of reading the clock inside them.
- Domain code lives in `shared/commonMain/.../domain` (`Models.kt`, `DDayCalculator.kt`, `LunarConverter.kt` interface). The Android implementation is `AndroidLunarConverter` in `androidMain`.
- Storage (`shared/.../data`): Room 2.8.5 + `BundledSQLiteDriver`, KSP 2.3.15. `EventEntity`/`EventDao`/`AppDatabase` in commonMain, `createAppDatabase(context)` in androidMain, `EventRepository` maps entity <-> `DDayEvent`. Room schema JSON goes to `shared/schemas` (commit it). With iOS later, add the matching `kspIos*` configurations.
- Status: builds and runs in Android Studio (v1.0.2). The user ran the manual checklist (`docs/manual-test-checklist.md`) on the repeat-rule redesign; the follow-up changes (removal-date error, 12/5-year display limit, midnight refresh, live center focus, tap-to-expand) were checked on the emulator. Device test `AndroidLunarConverterTest` has not been confirmed. To see code changes on the device, use Run (Assemble alone does not install).

## Repository

- Remote: `origin` → `git@github.com:Nis4Newt/DDay.git` (public GitHub repo), default branch `main`.
- Platform: Windows; the user communicates in Korean.

## Shell

Use the PowerShell tool for all shell commands, not Bash. Permission allow/deny rules in `.claude/settings.local.json` are written only for PowerShell, so the same command run through Bash will prompt for approval.

## Git push

Never run `git push` on your own initiative — push only when the user explicitly asks for it in the current request. `main` branch protection exempts admins, and agents act with the owner's admin account, so GitHub will not stop a direct push to `main`; this rule is the safeguard.
