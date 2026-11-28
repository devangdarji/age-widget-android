# Age Widget & Message Widget (Android — Realme 9 Pro+) — Project Handoff

Use this file as the starting context in the new Android workspace (e.g., `C:\Users\darji\Downloads\Proj\age-widget-android`).
**Execution style:** Work step-by-step with the user—explain each step clearly and confirm before moving to the next major phase.

---

## 1. Exact Goal
Create a lightweight native **Android app + home-screen widgets** for the user's **Realme 9 Pro+**, matching the features and minimal resource footprint of the existing Windows desktop app (`C:\Users\darji\Downloads\Proj\age-widget`).

- **Target Output:** A ready-to-install `.apk` compiled in the cloud via **GitHub Actions**.
- **Local PC Environment:** Windows PC with **no JDK, Gradle, or Android SDK installed** (keep the PC clean with zero local Android toolchain installs).
- **Git Workflow:** User already has **GitHub Desktop** installed and will use it to publish/push this project to a GitHub repository (private or public) and download the compiled `.apk` from the **Actions** tab.

---

## 2. What Has Already Been Built (Windows Reference)
The Windows version lives in `C:\Users\darji\Downloads\Proj\age-widget` (`dist\AgeWidget.exe`, verified working with 8 passing unit test groups in `tests\AgeCalculatorTests.cs`).

Key reference logic from the Windows app (`src\Models.cs`, `src\AgeCalculator.cs`):
- **Age Format (`year.month.day.hour`):** Displays e.g. `25.10.24.12`, with the **year** segment in **red** (`#FF3B30`, customizable) and the rest in white (`#FFFFFF`, customizable).
- **Calendar-Accurate Age Calculation:**
  1. Compute full calendar years (`birth.AddYears(years) <= now`).
  2. Compute remaining full calendar months (`cursor.AddMonths(months) <= now`).
  3. Compute remaining full days and hours (`now - cursor`).
  4. Clamp all values to `0` if `now <= birth`.
  5. Support `padTwoDigits` (e.g., `05` vs `5`) and customizable separator (default `.`).
- **Transparent Body:** Completely transparent widget background (no solid card/box behind text), optional subtle drop shadow for readability on bright wallpapers, and adjustable opacity (`20%–100%`).
- **4 Adaptable Layout Styles:**
  1. `Inline` — `25.10.24.12`
  2. `Stacked` — Large red year on top, `10.24.12` below
  3. `Grid2x2` — `25.10` on row 1, `24.12` on row 2
  4. `Labeled` — `Y . M . D . H` small labels under each segment
- **Update Modes:**
  - `Hourly` (Recommended — updates on the hour boundary)
  - `Daily` (Lowest wakeups — updates once per day at midnight / birth hour)
  - `EveryMinute` / frequent option (note Android battery/alarm limits below)
- **Simple Message Widgets:**
  - Ability to add one or more transparent custom text/reminder widgets to the home screen.
  - Per-widget customizable text, font size, bold, color, alignment (`Left`, `Center`, `Right`), opacity, drop shadow, and resizable width/height on the home screen.

---

## 3. Target Android Architecture & Features
1. **Native Home-Screen Widgets (`AppWidgetProvider` + `RemoteViews`):**
   - Rendered directly by the Realme launcher with **no always-running background UI or WebView**.
   - **Age Widget Provider:** Resizable (`resizeMode="horizontal|vertical"`), adapts cleanly in `onAppWidgetOptionsChanged()`, tapping opens the in-app Settings screen.
   - **Message Widget Provider:** Supports multiple independent message widgets on the home screen, each configured by `appWidgetId` in `SharedPreferences` (cleaned up in `onDeleted()`), tapping opens its editor.
2. **In-App Settings UI (Main Activity):**
   - Birth Date picker & Birth Hour (`0–23`) with live age preview.
   - Layout style selector (`Inline`, `Stacked`, `Grid2x2`, `Labeled`).
   - Update cadence (`Hourly`, `Daily`), separator, zero-pad toggle.
   - Appearance controls: Year color, other digits color, font size, bold, alignment, opacity slider, text shadow toggle.
   - Message Widgets list / editor (or configuration activity launched when placing a Message Widget).
   - Quick helper button/note for Realme UI battery settings (so background hourly/daily updates aren't restricted).

---

## 4. Key Precautions & Technical Gotchas to Handle
1. **GitHub Actions Without Local `gradle-wrapper.jar`:**
   - Because the PC has no Java/Gradle, we cannot run `gradle wrapper` locally to generate a binary `gradle-wrapper.jar`.
   - **Precaution:** In `.github/workflows/build-apk.yml`, use `actions/setup-java@v4` (JDK 17) + `gradle/actions/setup-gradle@v4` with an explicit `gradle-version` (e.g., `8.7` or `8.9`) and run `gradle test assembleDebug` directly (or generate/use wrapper in CI), rather than assuming `./gradlew` has a pre-committed `gradle-wrapper.jar`.
2. **Android 12–14 (`API 31–34+`) Alarm & Battery Rules:**
   - Do **not** crash if `SCHEDULE_EXACT_ALARM` is not granted. Use `WorkManager` or `AlarmManager.setAndAllowWhileIdle()` / `setWindow()` with a `canScheduleExactAlarms()` check and safe fallback.
   - Register manifest receivers for `ACTION_BOOT_COMPLETED`, `ACTION_TIME_CHANGED`, `ACTION_TIMEZONE_CHANGED`, and `ACTION_MY_PACKAGE_REPLACED` so the widget reschedules and updates reliably after reboot or time changes.
   - **Realme UI (ColorOS) Background Policy:** Realme UI may throttle background alarms for sideloaded apps unless the user enables **Allow background activity** in App Info → Battery usage. Include a brief, non-intrusive hint/shortcut in Settings.
3. **`RemoteViews` Rendering & Binder Limits:**
   - Standard `RemoteViews` `TextView`s have limited shadow/custom-opacity/kerning control across launchers; if rendering via `Bitmap` (`Canvas` + `StaticLayout` -> `setImageViewBitmap`), keep the bitmap dimensions strictly bounded to the widget's dp size (or capped max pixels) to stay well below Android's 1 MB `RemoteViews` Binder transaction limit (`TransactionTooLargeException`).
   - Alternatively, `TextView` + `SpannableString` (with `ForegroundColorSpan` for red year and `RelativeSizeSpan` for stacked/labeled) is ultra-lightweight and uses near-zero memory, with optional `setShadowLayer` via bitmap or XML `shadowColor`/`shadowRadius`. Choose the cleanest approach that guarantees crisp transparent rendering on Realme Launcher.
4. **Consistent `.apk` Signing for Updates:**
   - Building `assembleDebug` in GitHub Actions signs the `.apk` with Gradle's debug key. Note that if the user later switches to a different signing key (e.g., release keystore), Android will require uninstalling the old `.apk` before installing the new one. Keep using `assembleDebug` (or a consistent keystore) for seamless in-place updates.
5. **Unit Tests in CI:**
   - Port the 8 calendar/timer test cases from `tests\AgeCalculatorTests.cs` to JUnit in `app/src/test/...` and run `gradle test` in GitHub Actions before `assembleDebug` so every `.apk` build is verified.

---

## 5. Planned Step-by-Step Execution (Next Session)
1. **Step 1 — Scaffold Project & CI:** Create the Android project structure (`settings.gradle.kts`, `build.gradle.kts`, `app/build.gradle.kts`, `AndroidManifest.xml`, `.gitignore`, `.github/workflows/build-apk.yml`).
2. **Step 2 — Core Logic & Tests:** Implement `AgeCalculator` + `WidgetConfig` + JUnit unit tests.
3. **Step 3 — Widgets:** Implement `AgeWidgetProvider` (4 layouts, transparent body, red year, hourly/daily scheduler) and `MessageWidgetProvider` (multi-instance transparent text widgets).
4. **Step 4 — In-App Settings UI:** Build the clean Settings & Message Editor UI + Realme battery tip.
5. **Step 5 — Push via GitHub Desktop & Download `.apk`:** Guide the user step-by-step to commit & push with GitHub Desktop, wait for the GitHub Actions green check, download the `.apk` artifact, and install it on the Realme 9 Pro+.
