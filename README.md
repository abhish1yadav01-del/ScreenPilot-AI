# ScreenPilot AI

Native Android coordinate-gesture controller. The project is still an MVP and is **not yet device-verified**.

## Workflow
1. Grant microphone and overlay permissions and enable ScreenPilot's Accessibility service in Android Settings.
2. Start the ID grid. Optionally start the live preview; Android will show its own screen-capture approval dialog for every capture session.
3. Start voice listening, then switch to Gemini while Gemini is sharing the screen.
4. Gemini must speak an explicit supported command aloud. ScreenPilot hears it through Android SpeechRecognizer, parses it locally and asks AccessibilityService to dispatch the gesture.

There is no Gemini API, API key, account linking, or access to Gemini's private reasoning. Only audible speech is available to this app.

## Implemented in source
- Kotlin native Android app, min SDK 26, target SDK 35.
- Accessibility gestures: tap, long press, drag and directional swipe.
- Explicit command parser with basic spoken digit normalization and duplicate suppression.
- Non-touchable 8×8 coordinate grid (A01–H08).
- User-approved MediaProjection live preview in a small floating window, with a foreground notification and visible stop control in the app.
- Bounded local action history: heard, parsed, dispatched, completed, rejected, cancelled and failed.
- Animated touch ripple and drag trail overlay.
- Emergency stop for ScreenPilot's voice, preview and grid services.
- GitHub Actions debug APK build and artifact upload.

## Supported commands
- Tap ID A01 / Click ID A01
- Long press ID B02 / Hold ID B02
- Drag ID B02 to ID C03
- Swipe up, down, left or right

Only rows A–H and columns 01–08 are accepted. Unsupported or ambiguous commands are rejected. Destructive actions are intentionally not supported.

## Important limits
- The grid uses uniform display coordinates. Status/navigation bars, cutouts, keyboards, rotation, display scaling, split-screen and app-specific layouts can shift targets. The preview helps the user inspect the screen but does not automatically detect semantic UI elements.
- Gesture dispatch/completion is not proof that the target app accepted the action. There is no robust visual state verification or automatic retry.
- Gemini audio playback and microphone recognition may conflict because of audio focus, echo cancellation, microphone privacy, Bluetooth routing or OEM firmware. Test on the actual phone.
- The app prefers Android's on-device recognizer when available, but offline models and language availability vary. The fallback recognizer may use network services. No zero-data or fully offline guarantee.
- Secure/protected windows and restricted system surfaces may not be capturable or controllable.
- Android requires the user to explicitly enable Accessibility, grant overlay access and approve each screen-capture session. ScreenPilot cannot bypass those controls.
- No real-device test on Realme GT 6T has been performed by the development environment. The app still needs manual installation and validation.

## Build and APK
GitHub Actions runs `gradle assembleDebug` and uploads `app-debug.apk` as the artifact named `ScreenPilot-AI-debug` when the build succeeds. Open the latest successful run under Actions and download the artifact. This is a debug APK, not a signed Play Store release.

## Privacy
No AI API is called by ScreenPilot. Speech recognition is performed by the Android recognition provider selected by the device. The app stores a bounded local text action history; it does not intentionally save microphone recordings or screen frames to disk.
