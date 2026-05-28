# Rael PDF

Rael PDF is an Android application for reading, organizing and editing PDF files from a Compose-based interface.

## Features

- Open PDF files from Android file intents and shared documents.
- View recent documents and keep local operation history.
- Merge, split and organize PDF pages.
- Compress PDF files with selectable output quality.
- Convert images to PDF and export PDF pages as images.
- Extract text from PDF documents.
- Add watermarks, page numbers and signature placements.
- Protect PDF files and export generated results through Android sharing.

## Tech Stack

- Kotlin
- Android Gradle Plugin
- Jetpack Compose and Material 3
- Navigation Compose
- Room
- Koin
- DataStore Preferences
- PDFBox Android
- Coil
- Kotlin Coroutines

## Requirements

- Android Studio or a local Android SDK installation.
- JDK 17.
- Gradle wrapper included in this repository.
- Android device or emulator running API 28 or newer.

## Getting Started

Clone the repository:

```powershell
git clone https://github.com/RAELTO/rael-pdf.git
cd rael-pdf
```

Open the project in Android Studio, or build it from PowerShell:

```powershell
.\gradlew.bat assembleDebug
```

Install the debug build on a connected device:

```powershell
.\gradlew.bat installDebug
```

## Project Structure

```text
app/src/main/java/com/rael/pdfreadereditor/
  core/        Shared models, PDF helpers, preferences and UI pieces.
  data/        Room database, DAOs and repositories.
  di/          Dependency injection setup.
  feature/     Screens and ViewModels grouped by PDF workflow.
  navigation/  App routes and navigation host.
  pdf/         Android and PDFBox-backed PDF engines.
  ui/          Theme and reusable app components.
```

## Notes

- `local.properties`, Gradle build outputs and IDE files are intentionally ignored.
- The application id is `com.rael.pdfreadereditor`.
- Current app version is `0.1.0`.
