# ScreenPilot AI

Native Android voice-command screen gesture controller. This is an early MVP scaffold, **not a finished or device-verified APK**.

## Intended workflow

1. The user starts ScreenPilot's visible listening session.
2. The user opens Gemini (or another assistant) and shares the screen.
3. The assistant speaks a short command containing a ScreenPilot ID.
4. Android speech recognition returns the audible words.
5. A strict local allow-list parser accepts only supported commands.
6. The enabled Android Accessibility Service dispatches the gesture.
7. ScreenPilot displays the heard command and dispatch/gesture status.

There is no direct connection to Gemini, no access to Gemini's private reasoning, and no API key/account linking. The assistant must actually speak the command aloud.

## Current implementation in this repository

- Kotlin native Android project, min SDK 26, target SDK 35.
- Main screen with permission/setup shortcuts.
- User-enabled Accessibility Service with tap, long-press, drag and swipe gesture dispatch.
- Voice foreground service using Android SpeechRecognizer, preferring on-device recognition when Android reports it is available.
- Strict command parser and duplicate-command suppression.
- Floating overlay with a non-touchable 8×8 coordinate grid (A01–H08) and a status badge.
- GitHub Actions compile workflow.

## Supported speech grammar

- `tap ID A01` or `click ID A01`
- `long press ID B02` or `hold ID B02`
- `drag ID B02 to ID C03`
- `swipe up`, `swipe down`, `swipe left`, `swipe right`

Only rows A–H and columns 01–08 are valid in this initial grid. Commands outside the grammar are rejected. Destructive commands (delete, publish, send, purchase, share, sign out, account/security changes) are not supported.

## Honest status semantics

- **Heard**: speech recognizer returned text.
- **Parsed**: the text matched the allow-listed grammar.
- **Dispatched**: Android accepted the request to dispatch a gesture.
- **Gesture completed/cancelled**: Accessibility reported its gesture callback.
- **Verified**: not implemented yet. A completed gesture does not prove the target app accepted the action or that the intended UI changed.

## Known gaps — do not mistake these for completed features

- True live screen preview / MediaProjection capture is not implemented.
- Per-action animated touch pointer and drag trail are not implemented yet.
- Screen-state verification and semantic target detection are not implemented.
- Grid currently maps display coordinates uniformly; status bars, navigation areas, cutouts, keyboards, app chrome, rotation, multi-window and changing layouts can make a cell target inaccurate.
- The grid overlay is non-touchable, but may visually cover content; hide it if it interferes.
- No full test suite or real-device test results are claimed yet.
- A Gradle wrapper is not checked in yet; Android Studio can generate it, or run `gradle wrapper` in a Gradle-enabled environment.

## Permissions and setup

1. Install a debug build.
2. Grant microphone permission.
3. Grant display-over-other-apps permission.
4. Enable ScreenPilot's Accessibility Service manually in Android Settings.
5. Start listening while ScreenPilot is visible, then switch to the target app.
6. First test on a harmless screen with simple taps/swipes.

Android requires explicit user consent for Accessibility and overlay access. Android 13+ may show a notification permission prompt. The microphone foreground service has Android version and while-in-use restrictions; start it from the visible app.

## Audio and offline limitations

ScreenPilot receives audible speech; it does not receive Gemini's internal command stream. Simultaneous Gemini playback and microphone recognition may fail or be unreliable because of audio focus, echo cancellation, microphone privacy controls, OEM firmware, Bluetooth routing, or the recognition provider. This must be tested on the target phone.

The app prefers Android's on-device recognizer where available, but offline recognition availability depends on the device, installed recognition service, language model and language. If the on-device recognizer is unavailable, Android's default provider may use a network service. This app does not guarantee fully offline recognition or zero data usage.

## Compatibility and reliability constraints

- Designed as a general coordinate-gesture helper, not a universal app automation guarantee.
- Secure windows, protected content, permission dialogs, restricted system surfaces and app-specific custom controls may not be controllable.
- Gesture dispatch can fail or be interrupted. Even successful completion does not mean the target app performed the intended operation.
- Rotation, display size changes, foldables, screen zoom, keyboards and dynamic app layouts can invalidate positional IDs.
- OEM battery optimization can stop background services; users may need to adjust battery settings.
- Android 14+ enforces foreground-service type and microphone restrictions.
- Speech recognition accuracy varies by accent, language, noise and playback volume. The current locale is en-IN; multilingual command parsing needs further work.
- A future MediaProjection preview requires a separate explicit screen-capture consent flow and foreground service. It must not be hidden or silently captured.

## Privacy and safety requirements

- No server or paid AI API is required for local parsing and gesture dispatch.
- Speech is processed by the Android recognition provider selected by the device. Its privacy/network behavior may vary.
- Do not save raw microphone recordings. Keep only a short, bounded action history unless the user explicitly chooses otherwise.
- Show listening state, transcript, parsed action, gesture status and failures.
- Provide a prominent stop/pause control and fail closed when permissions/services disappear.
- Reject unknown, ambiguous, stale and duplicate commands.
- Require confirmation for high-impact actions in any future extension; never add silent destructive automation.

## Build

Requirements: JDK 17, Android SDK platform 35, Android Gradle Plugin 8.7.3, Gradle 8.9.

Open in Android Studio and run the `app` debug configuration. A local Gradle wrapper can be generated with `gradle wrapper` before using `./gradlew assembleDebug`. The GitHub Actions workflow runs `gradle assembleDebug`; check its result before treating the code as build-verified.

## Roadmap

- [x] Native Android project scaffold
- [x] Accessibility gesture service
- [x] Speech command parser and listener
- [x] Floating ID grid and status badge
- [ ] MediaProjection screen preview with explicit consent
- [ ] Visible pointer, tap ripple and drag path animation
- [ ] Bounded event log and richer status timeline
- [ ] Screen-state verification / safe retry policy
- [ ] Rotation/insets-aware coordinate mapping and adjustable grid
- [ ] Unit/instrumentation tests and CI verification
- [ ] Real-device validation on Realme GT 6T / Android 16
- [ ] Signed release APK
