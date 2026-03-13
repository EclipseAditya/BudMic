# BudMic

BudMic is an Android recorder built for one promise: if your earbuds are connected, recording should use the earbud microphone.

Most stock recorder apps do not force Bluetooth communication routing, so they often fall back to the phone mic. BudMic explicitly routes first, then records.

## Why This Exists
- Earbud mic recording should be simple and reliable.
- Bluetooth behavior differs across Android versions and vendors.
- Users deserve a clear path to test and debug when devices behave differently.

## Current Status
- Kotlin + Jetpack Compose app.
- API-aware audio routing (modern communication APIs + legacy SCO fallback).
- Explicit device selection before recording.
- Recording controls: start, pause, resume, stop.
- Recordings screen: play, share, delete.
- Settings screen for format/quality preferences.
- Detailed logging for startup, routing, recorder lifecycle, and failures.

## Documentation
Start here:
- [docs/README.md](docs/README.md)

Recommended path:
1. [docs/01-for-everyone.md](docs/01-for-everyone.md)
2. [docs/02-developer-quickstart.md](docs/02-developer-quickstart.md)
3. [docs/03-architecture-under-the-hood.md](docs/03-architecture-under-the-hood.md)
4. [docs/04-debugging-playbook.md](docs/04-debugging-playbook.md)

Contributing:
- [docs/CONTRIBUTING.md](docs/CONTRIBUTING.md)

## Quick Run
1. Open project in Android Studio.
2. Connect Android device and earbuds.
3. Run app.
4. Grant permissions, choose earbud mic, tap Record.

## Standalone APK (Beta)
Non-developers can install BudMic directly from the APK in this repository:

- [releases/v0.1.0-beta/BudMic-v0.1.0-beta.apk](releases/v0.1.0-beta/BudMic-v0.1.0-beta.apk)
- [releases/v0.1.0-beta/README.md](releases/v0.1.0-beta/README.md)

Version label: `v0.1.0-beta`.

## Debug Log Tags
Use:
- `adb logcat -s EarbudRecorder EarbudUi AudioRouter RecorderController`

## Note on MP3
MP3 recording is intentionally out of MVP for reliability and dependency constraints. Current stable path is AAC in M4A.
