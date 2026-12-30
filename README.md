# Document Reader PDF Viewer

**A multi-module Android document reader and PDF viewer app supporting office document rendering, PDF processing, Jetpack Compose UI, and local storage access.**

![Java](https://img.shields.io/badge/Java-17-007396?style=flat-square&logo=openjdk&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/Android-API%2024%E2%80%9336-3DDC84?style=flat-square&logo=android&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM%202026.09.00-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)
![AGP](https://img.shields.io/badge/AGP-9.1.1-02303A?style=flat-square&logo=gradle&logoColor=white)

## Overview

**Document Reader PDF Viewer** (package `com.pdf.alldocument.office.pdfreaderapp`, version `6.0.21`) is a two-module Android application combining a modern Kotlin/Jetpack Compose `:app` module with a comprehensive Java `:allDocsReader` library module (`com.pdf.alldocument.office.reader`). It handles opening PDFs directly from file managers, messaging apps, browsers, and email clients via `ACTION_VIEW` intents, alongside bundled office document rendering engines (shapes, autoshapes, charts, smart art, backgrounds, borders, bookmarks, hyperlinks, bullets/numbering, and picture effects).

## Key Features

- **Multi-Module Architecture**: Separates the main application (`:app`) built with Jetpack Compose, Hilt, WorkManager, and Room from the bundled office reader engine (`:allDocsReader`) built with Java, ViewBinding, and DataBinding.
- **Direct PDF & Document Intent Handling**: Configured with `ACTION_VIEW` intent filters (e.g., `application/pdf`) and a `FileProvider` for secure URI sharing and print adapters.
- **Office Document Rendering Engine**: Extensive rendering primitives inside `:allDocsReader` including `BackgroundDrawer`, `PaintKit`, `Scrollbar`, `AutoShapeKit`, shape/path builders (`FlowChartDrawing`, `SmartArtPathBuilder`, `LineArrowPathBuilder`, `StarPathBuilder`, etc.), gradients/shaders, `BookmarkManage`, `HyperlinkManage`, `ListManage`, and picture effect/conversion threads.
- **PDF Processing Libraries**: Includes PDFBox (`2.0.27.0`) and iText (`5.5.13.6`) in the dependency catalog.
- **Background Work & Local Persistence**: Uses Hilt-aware WorkManager initialization (`androidx.startup` initializer overridden cleanly in the manifest), Room (`2.8.5`), and DataStore (`1.2.1`).
- **Optional AI Configuration**: Reads `GROQ_API_KEY` from `local.properties` into `BuildConfig.GROQ_API_KEY` (defaults to empty string if unset).
- **Monetization, Consent & Crash Reporting**: Uses Google Mobile Ads SDK (`1.5.0`) with test ad IDs in `debug` builds and production IDs in `release` builds, Unity Ads & Facebook mediation adapters, User Messaging Platform (`3.1.0`), Play Billing (`9.1.0`), Play App Update (`2.1.0`), and Firebase Crashlytics.

## Tech Stack

| Category | Technology / Library | Version |
| :--- | :--- | :--- |
| Languages | Kotlin / Java | `2.4.21` / `17` |
| Build System | Android Gradle Plugin (AGP) | `9.1.1` |
| UI Framework | Jetpack Compose (BOM) / Material 3 / Icons Extended | `2026.09.00` |
| Navigation & Activity | Navigation Compose / Activity Compose | `2.10.2` / `1.13.0` |
| Dependency Injection | Dagger Hilt / KSP / Hilt Navigation Compose | `2.60.1` / `2.2.10-2.0.2` / `1.4.0` |
| Concurrency & Background | Kotlin Coroutines / WorkManager | `1.11.0` / `2.12.0` |
| Storage & Persistence | Room / DataStore | `2.8.5` / `1.2.1` |
| PDF Engines | PDFBox / iText | `2.0.27.0` / `5.5.13.6` |
| Media & Animation | Coil / Lottie Compose / Reorderable | `3.6.3` / `6.7.1` / `3.1.0` |
| Serialization | Kotlinx Serialization | `1.11.0` |
| Office Module UI | AppCompat / Material / ConstraintLayout / `sdp-android` | `1.7.0` / `1.12.0` / `2.2.0` / `1.1.0` |
| Monetization & Billing | Play Billing / Ads Mobile SDK / UMP / Play App Update | `9.1.0` / `1.5.0` / `3.1.0` / `2.1.0` |
| Mediation & Telemetry | Unity Ads / Facebook Mediation / Firebase BOM | `4.16.2` / `6.22.0.1` / `35.0.0` |
| Testing | JUnit / AndroidX JUnit / Espresso | `4.13.2` / `1.3.0` / `3.7.0` |

## Project Structure

```text
DocumentReaderPDFViewer/
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       └── res/values/strings.xml
├── allDocsReader/
│   ├── build.gradle.kts
│   └── src/main/java/com/pdf/alldocument/office/reader/
│       ├── common/
│       │   ├── autoshape/           # AutoShapeKit, path builders (arrow, flowchart, math, smartArt, star, etc.)
│       │   ├── bg/                  # BackgroundAndFill, gradients, shaders
│       │   ├── bookmark/            # Bookmark & BookmarkManage
│       │   ├── borders/             # Border, Borders, BordersManage, Line
│       │   ├── bulletnumber/        # ListData, ListKit, ListLevel, ListManage
│       │   ├── hyperlink/           # Hyperlink & HyperlinkManage
│       │   ├── picture/             # Picture, converters, PictureKit, PictureManage
│       │   ├── pictureefftect/      # Cropping, stretch, and effect helpers
│       │   ├── shape/               # Shapes, tables, charts, TextBox, WatermarkShape
│       │   ├── BackgroundDrawer.java
│       │   ├── PaintKit.java
│       │   └── Scrollbar.java
│       └── constant/
│           └── AutoShapeConstant.java
├── gradle/libs.versions.toml
├── build.gradle.kts
└── settings.gradle.kts
```

## Permissions

Declared in `app/src/main/AndroidManifest.xml`:

| Permission | Scope / Notes | Purpose |
| :--- | :--- | :--- |
| `INTERNET` | Normal | Network requests (ads, updates, Firebase, optional AI key usage). |
| `ACCESS_NETWORK_STATE` | Normal | Checks connectivity state before network operations. |
| `CAMERA` | Optional hardware (`required="false"`) | Document capture / camera-based workflows. |
| `READ_EXTERNAL_STORAGE` | `maxSdkVersion="32"` | Reads local documents on Android 12L and earlier. |
| `WRITE_EXTERNAL_STORAGE` | `maxSdkVersion="29"` | Writes/saves documents on Android 10 and earlier. |
| `MANAGE_EXTERNAL_STORAGE` | Scoped storage access | Broad document browsing and management across device storage. |
| `POST_NOTIFICATIONS` | Runtime (Android 13+) | Displays notifications to the user. |

## Getting Started

### Prerequisites

- Android Studio (compatible with AGP `9.1.1`)
- JDK `17`
- Android SDK with `compileSdk 37`, `targetSdk 36`, and `minSdk 24`

### Setup & Run

1. **Clone the repository**
   ```bash
   git clone https://github.com/aliraza123456789/DocumentReaderPDFViewer.git
   cd DocumentReaderPDFViewer
   ```
2. **Configure `local.properties` & Firebase**
   - Add your `GROQ_API_KEY` to `local.properties` (optional; defaults to `""` if omitted):
     ```properties
     GROQ_API_KEY=your_key_here
     ```
   - Place a valid `google-services.json` inside `app/` for Google Services & Crashlytics.
   - Debug builds automatically use Google's test AdMob unit IDs; replace release `resValue` IDs in `app/build.gradle.kts` with your own before publishing.
3. **Open in Android Studio**
   - Sync both `:app` and `:allDocsReader` Gradle modules.
   - Run the `app` configuration on an emulator or physical device (API 24+).
4. **Build via CLI**
   ```bash
   ./gradlew assembleDebug
   ```
   *(On Windows, use `gradlew.bat assembleDebug`.)*

## Maintainer

Maintained by **[@aliraza123456789](https://github.com/aliraza123456789)**.

## License

Please refer to the repository or contact the maintainer **@aliraza123456789** regarding licensing and reuse terms.
