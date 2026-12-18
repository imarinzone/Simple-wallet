# One Wallet

[![Android Build & Release APK](https://github.com/imarinzone/Simple-wallet/actions/workflows/android-build.yml/badge.svg)](https://github.com/imarinzone/Simple-wallet/actions/workflows/android-build.yml)

One Wallet is a local-first Android wallet for keeping your cards in one place - payment cards, IDs, loyalty and transit cards. It scans physical cards with your camera using on-device ML Kit OCR (or reads NFC tags), organizes them into stacks, and stores everything locally on your device. No account, no cloud, no API keys.

## Features

- **Card scanning** - on-device ML Kit text recognition from camera captures, or images shared from the gallery / Android share sheet.
- **NFC support** - reads physical NFC cards and tags.
- **Card stacks** - group, reorder, and hide individual cards.
- **Biometric lock** - protects the app with device biometrics.
- **Tactile UI** - 3D card tilt physics, haptic feedback, Material 3 theming.
- **Local-first** - card data lives in a Room database on your device and is never uploaded.
- **Sync & backup** - dedicated screen for moving your wallet data between devices.
- **In-app updates** - checks GitHub releases for a newer APK.

## Tech stack

| Layer | Choice |
|---|---|
| Language | Kotlin 2.2 |
| UI | Jetpack Compose, Material 3, Navigation Compose |
| Storage | Room + KSP |
| Camera / OCR | CameraX, Google ML Kit text recognition |
| Images | Coil |
| Security | AndroidX Biometric |
| Async | Kotlin Coroutines |
| Build | Gradle 9.3.1 (wrapper), AGP 9.1.1 |

## Requirements

- Android Studio (or Android SDK command-line tools) with SDK 36
- JDK 21
- Device or emulator running Android 7.0 (API 24) or newer

## Getting started

```bash
git clone git@github.com:imarinzone/Simple-wallet.git
cd Simple-wallet
```

Create `local.properties` with your SDK path (Android Studio does this for you):

```properties
sdk.dir=/path/to/Android/Sdk
```

Optionally copy the env template - all keys are optional and the app works fully offline without any:

```bash
cp .env.example .env
```

Build and test:

```bash
./gradlew assembleDebug        # debug APK
./gradlew testDebugUnitTest    # unit + Robolectric tests
./gradlew assembleRelease      # release APK (see signing below)
```

## Signing release builds

The release build reads signing values from environment variables:

| Variable | Purpose |
|---|---|
| `KEYSTORE_PATH` | keystore file (default: `my-upload-key.jks`) |
| `STORE_PASSWORD` | keystore password |
| `KEY_ALIAS` | key alias (default: `upload`) |
| `KEY_PASSWORD` | key password |

CI restores them from GitHub Actions secrets (`KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`). Without them, the build falls back to `debug.keystore` if one exists.

## Versioning

`VERSION_NAME` / `VERSION_CODE` environment variables (or the `versionName` / `versionCode` Gradle properties) override the defaults; otherwise they are derived from the git tag or `GITHUB_RUN_NUMBER`.

## Project structure

```
app/src/main/java/com/example/
├── data/       # Room entities, DAOs, repository, update/backup services
├── nfc/        # NFC card reader
├── ocr/        # On-device ML Kit OCR and card parsing
├── security/   # Biometrics and haptics
├── ui/         # Compose screens, components, view model, theme
└── MainActivity.kt
```

## CI/CD

`.github/workflows/android-build.yml` runs on pushes to `main` / `master`, on `v*` tags, on GitHub releases and manually. It:

1. runs the unit + Robolectric test suite,
2. builds and signs the release APK,
3. verifies the APK signature and package metadata,
4. uploads it as a workflow artifact and publishes it to a GitHub Release.

## Privacy

One Wallet keeps your card data on your device. Network access is only used for optional card-art lookup and update checks against GitHub releases - there are no analytics or tracking SDKs.

## Contributing

Issues and pull requests are welcome. Please run `./gradlew testDebugUnitTest` before opening a PR.

## License

No license has been declared yet. Until a `LICENSE` file is added, all rights are reserved by the author.
