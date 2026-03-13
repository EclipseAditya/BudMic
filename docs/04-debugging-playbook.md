# Debugging Playbook

Use this guide when BudMic does not behave as expected.

## Step 1: Confirm Environment
- `adb devices`
- `adb shell getprop ro.build.version.sdk`
- `adb shell getprop ro.product.model`

If device is not `device` (for example `unauthorized`), fix that first.

## Step 2: Capture Focused Logs
- `adb logcat -c`
- Launch app and reproduce the issue
- `adb logcat -s EarbudRecorder EarbudUi AudioRouter RecorderController`

Optional process-only logs:
1. `adb shell pidof com.earbudrecorder.app`
2. `adb logcat --pid <pid>`

## Step 3: Map Log to Failure Stage
### Stage A: Startup
Look for:
- `Runtime Android release`
- `Runtime Android API`
- `Running on Android ...`

If missing, app may not have launched properly.

### Stage B: Device Discovery
Look for:
- `Discovered X BT mic device(s)`
- `BT candidate id=...`

If X is 0, no usable communication BT input is visible.

### Stage C: Route Attempt
Look for:
- `routeToMic requested`
- `Using modern communication device routing` or legacy SCO lines
- `setCommunicationDevice success=...`

If success is false, routing failed before recorder start.

### Stage D: Recorder Lifecycle
Look for:
- `Preparing MediaRecorder`
- `Recording started`
- `Stopping recording`
- `MediaStore insert complete`

If start fails, check exception stack trace after `startRecording failed`.

## Common Fixes by Symptom
- Earbuds connected but no mic device listed:
  - Re-pair earbuds, reconnect, wait 2-5 seconds, retry.
- Start button does nothing:
  - Confirm permissions granted.
  - Confirm a BT device is selected.
- Saved file exists but wrong mic used:
  - Verify route success line and current communication device in logs.
- App records but fails on stop:
  - Check `stopRecording failed` and MediaStore URI insert lines.

## Reporting Template (for Issues)
Please include:
1. Phone model and Android version.
2. Earbud model.
3. What you expected.
4. What happened.
5. Focused logs from relevant tags.
6. Whether music was playing during the test.

Clear reports help us improve support for your exact setup.
