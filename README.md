# Age Widget & Message Widget (Android)

A lightweight, transparent, native Android app and home-screen widget suite built in Kotlin with zero third-party runtime dependencies (`< 1 MB` APK).

---

## What This App Is & Purpose

**Age Widget** displays your exact live age in **`year.month.day.hour`** format (for example, `25.10.24.12`) directly on your Android home screen with a **100% transparent background**—no solid cards, no ads, and no always-running background UI.

### Why It Was Created
- **Time Awareness at a Glance:** Seeing your age progress by the hour is a quiet, motivating reminder to make each day count.
- **Minimalist Aesthetic:** Designed to blend seamlessly over any wallpaper using transparent rendering, customizable colors (e.g., red year, white digits), drop shadows, and multiple font styles.
- **Ultra-Lightweight Footprint:** Built purely on native Android `AppWidgetProvider`, `RemoteViews`, and `AlarmManager` without heavy UI libraries (`AppCompat`/`Material`), keeping the APK under `1 MB` and letting the launcher render the widget with near-zero background battery or RAM usage.

---

## Features

- **Calendar-Accurate Age Calculation:** Computes exact years, months, days, and hours (handling leap years and month lengths accurately).
- **4 Age Widget Layouts:**
  - `Inline` — `25.10.24.12`
  - `Stacked` — large year on top, `10.24.12` below
  - `Grid 2x2` — `25.10` / `24.12`
  - `Labeled` — `Y`, `M`, `D`, `H` labels under each segment
- **Multiple Font Styles:** `System Default`, `Clean Light`, `Medium`, `Condensed`, `Serif`, `Monospace`, `Casual`, and `Cursive`.
- **Full Visual Customization:** Year & digit hex colors, custom separator, zero-padding toggle, bold, font size, alignment (`Left` / `Center` / `Right`), opacity (`20%–100%`), and drop shadow.
- **Multi-Instance Message Widgets:** Add as many transparent custom text/reminder widgets to your home screen as you want, each with its own text, font, size, color, and alignment.
- **Smart Update Cadence:** Choose `Hourly` (recommended), `Daily`, or `Every Minute`, with automatic rescheduling after device reboot or time/timezone changes.

---

## Download & Install

1. Go to the **[Releases](../../releases)** page and download the latest `.apk` file on your Android phone.
2. Tap the `.apk` to install (enable **Install from unknown sources** if prompted).
3. Open **Age Widget**, set your **Birth Date & Hour**, choose your layout/font/colors, and tap **Save & Update Age Widget**.
4. Long-press your home screen → **Widgets** → add **Age Widget** (and/or **Message Widget**).

> **Tip for Realme UI / ColorOS / MIUI / HyperOS users:**
> For reliable hourly/daily background updates, tap **App Battery Settings** inside the app → **Battery usage** → enable **Allow background activity**.

---

## Project Structure

```text
├── .github/workflows/
│   └── build-apk.yml              # GitHub Actions CI: runs unit tests & builds debug APK
├── app/
│   ├── build.gradle.kts           # App module config (minSdk 26, targetSdk 34, zero runtime deps)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/agewidget/android/
│       │   │   ├── MainActivity.kt              # In-app Age Widget settings & live preview
│       │   │   ├── core/AgeCalculator.kt        # Calendar-accurate age & alarm timing logic
│       │   │   ├── model/WidgetConfig.kt        # Config models & SharedPreferences store
│       │   │   ├── ui/MessageEditorActivity.kt  # Per-widget Message Widget editor
│       │   │   └── widget/
│       │   │       ├── AgeWidgetProvider.kt     # Resizable Age home-screen widget
│       │   │       ├── MessageWidgetProvider.kt # Multi-instance Message home-screen widget
│       │   │       ├── WidgetRenderer.kt        # Binder-safe transparent bitmap renderer
│       │   │       ├── WidgetScheduler.kt       # AlarmManager scheduler (API 31+ safe)
│       │   │       └── WidgetBootReceiver.kt    # Boot, time, and package-update receiver
│       │   └── res/                             # Layouts, XML widget metadata, themes, strings
│       └── test/java/com/agewidget/android/
│           └── AgeCalculatorTest.kt             # JUnit 4 unit tests
├── build.gradle.kts
├── gradle.properties
└── settings.gradle.kts
```

---

## Building & Testing

Every push to `main` automatically runs unit tests and compiles the `.apk` via [GitHub Actions](.github/workflows/build-apk.yml):

```bash
gradle test assembleDebug --stacktrace
```
