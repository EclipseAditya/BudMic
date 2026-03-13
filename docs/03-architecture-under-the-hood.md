# How BudMic Works Under The Hood

## Core Idea
Recording quality and mic availability are not just about `MediaRecorder`.
The routing decision before recorder start is the critical part.

BudMic does this sequence:
1. Detect runtime Android API level.
2. Discover communication-capable Bluetooth input devices.
3. Route audio to selected earbud mic.
4. Start `MediaRecorder` only after routing attempt.
5. On stop/failure, clear routing and return audio mode to normal.

## Why Runtime API Branching Exists
Android audio APIs changed significantly across versions.

### Android 12+ (API 31+)
Uses modern communication routing APIs:
- `setCommunicationDevice(...)`
- `clearCommunicationDevice()`

### Android 8-11 (API 26-30)
Uses legacy SCO fallback:
- `startBluetoothSco()`
- `stopBluetoothSco()`

This is why behavior is checked at runtime, not only compile time.

## Main Components
- `AudioRouter`: discovers devices, applies route, clears route, logs all route decisions.
- `RecorderController`: owns `MediaRecorder` lifecycle, file creation, MediaStore insertion.
- `EarbudRecorderApp` UI: permissions, explicit device selection, user actions, state transitions.
- `RecordingRepository`: query/delete recordings from MediaStore.

## Data and Storage
Current output path is app-specific music directory, then copied into MediaStore.
Saved media appears in shared storage as audio items with metadata.

## Reliability Design Choices
- Explicit earbud selection before record (prevents accidental phone mic recording).
- Guarded cleanup on failure (`cleanupOnFailure`).
- Route reset after stop.
- Device disconnect handling in UI flow.
- Tagged logs to isolate failures quickly by stage.

## Known Tradeoffs
- MP3 output is not in MVP without adding conversion/encoder dependency.
- BLE/SCO behavior may differ by firmware and vendor audio stack.
- Some devices need routing warm-up delay before mic is really active.
