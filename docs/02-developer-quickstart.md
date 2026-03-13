# Developer Quickstart

## Requirements
- Android Studio (latest stable recommended)
- Android SDK 35 installed
- Physical Android device preferred for Bluetooth testing
- ADB available in terminal

## Setup
1. Clone the repository.
2. Open the folder in Android Studio.
3. Let Gradle sync finish.
4. Connect a device and ensure `adb devices` shows `device` status.

## Run
1. Pair and connect Bluetooth earbuds to the phone.
2. Run the `app` module in debug mode.
3. In app: grant permissions, pick earbud device, and record.

## Key Runtime Checks
Use these ADB commands:
- `adb shell getprop ro.build.version.release`
- `adb shell getprop ro.build.version.sdk`
- `adb shell getprop ro.product.model`
- `adb shell dumpsys audio`

Compare with startup logs from app tags:
- `EarbudRecorder`
- `EarbudUi`
- `AudioRouter`
- `RecorderController`

## Useful Commands
- Build debug APK: `./gradlew assembleDebug`
- Install APK: `adb install -r app/build/outputs/apk/debug/app-debug.apk`
- Launch app: `adb shell am start -n com.earbudrecorder.app/.MainActivity`
- View focused logs: `adb logcat -s EarbudRecorder EarbudUi AudioRouter RecorderController`

## Testing Matrix (Recommended)
- Android 10 / 12 / 14 / 15
- Pixel + Samsung + OnePlus + low-cost TWS
- Record while music is playing
- Disconnect earbuds during recording
- Validate stop/save and route cleanup
