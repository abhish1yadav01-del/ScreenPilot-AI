# ScreenPilot AI

Native Android voice-to-gesture assistant. It listens for explicit spoken commands and uses Android Accessibility metadata to identify visible controls. It does not connect to Gemini, access Gemini's private reasoning, or require an AI API key.

## Features in this build
- Kotlin Android app, min SDK 26 / target SDK 35.
- Android SpeechRecognizer with configurable language and on-device preference.
- Configurable 4×4 to 12×12 coordinate grid for fallback gestures.
- Accessibility-based visible UI discovery: visible clickable/focusable/text nodes receive temporary UI01, UI02… labels.\n- Optional on-device ML Kit OCR while the user-approved preview is running; visible text receives short-lived TXT01, TXT02… IDs and can be tapped by label or ID.
- Semantic commands: tap ID UI01, long press ID UI02, tap button Save, click element Search.
- UI labels and bounding boxes displayed over the screen when accessible.
- User-approved MediaProjection preview, movable by dragging, with configurable width.
- Animated pointer and drag path, action history, accessibility-tree-change signals, emergency stop.
- Settings for grid size, speech language, offline preference, gesture sensitivity and preview width.
- Unit tests, lint and debug APK artifact workflow.

## Limits and permissions
Microphone permission is used for voice recognition. Overlay permission displays the grid, labels, pointer and preview. Accessibility permission reads visible UI labels/bounds and dispatches explicit gestures. Screen capture requires Android's own approval each session. Speech providers may process audio according to their own policies; offline availability depends on installed language models.

Accessibility metadata is not exposed by every app or control. Games, canvas-based interfaces, protected windows and custom views may have no usable labels. OCR is local on-device text recognition, not semantic visual understanding; it can misread small, animated, rotated, stylized or low-contrast text. OCR coordinate taps require the screen preview and accessibility service to be active. This is not a universal visual AI model. A click accepted by Android or an accessibility-tree change is not proof that the intended task succeeded. Coordinate accuracy can still be affected by cutouts, system bars, keyboard, split-screen, display scaling and OEM behavior. Gemini playback may conflict with microphone recognition. No physical-device validation has been performed.

## Build and release
GitHub Actions runs unit tests, Android lint and assembleDebug, then uploads the ScreenPilot-AI-debug artifact. This is a debug APK, not a production-signed Play Store release. A production release requires an owner-controlled signing key; no signing secret is stored in this repository.

## Google Play policy preparation

ScreenPilot Full is a general-purpose user-directed screen-control utility, not an accessibility tool for disability assistance. The Accessibility service is optional and has an in-app prominent disclosure before Android Settings is opened. Users must affirmatively continue. The disclosure explains that the active app may expose visible text and labels, including sensitive information, and advises against use on banking, payment, password, health or other sensitive screens. The service is declared with `android:isAccessibilityTool="false"`.

Before a Play Store submission, the maintainer must complete the current Play Console Accessibility API declaration and any required demonstration video, Data safety form, app-content declarations and store-listing disclosures. Review current Google policy; approval is not guaranteed. A proper signature does not override Play Protect. Do not disguise the app's purpose or claim it is a disability aid.

## Optional release signing
To make the release artifact installable as a production-signed APK, create and keep your own Android signing keystore. Add these repository Actions secrets: ANDROID_KEYSTORE_BASE64 (the keystore file encoded as Base64), ANDROID_KEYSTORE_PASSWORD, ANDROID_KEY_ALIAS and ANDROID_KEY_PASSWORD. Never commit the keystore or passwords. Without those owner-controlled secrets, the workflow produces an unsigned release APK; the debug APK remains available for testing.


## Play Protect and sensitive permissions

This app uses Android AccessibilityService to read visible UI labels and dispatch user-requested gestures. Android/Google may block APKs installed from file managers or other internet-sideloading sources when they declare Accessibility access. A successful APK build or APK signature does not override Play Protect. The app now shows an in-app disclosure before opening Accessibility settings and before starting microphone listening. The maintainer must review Google's current Play Protect guidance and, if appropriate, submit a Play Protect appeal. Do not disable Play Protect to install this app. See [Google's developer guidance](https://developers.google.com/android/play-protect/warning-dev-guidance) and the [privacy policy](PRIVACY.md).


## Separate Lite and Full editions (0.4.0)

- **ScreenPilot Lite** uses a separate package ID (`com.screenpilot.ai.lite`) and excludes the Accessibility service and microphone voice-command service from its merged Android manifest. It provides the user-approved screen preview and on-device OCR; it does not dispatch screen gestures or provide voice automation.
- **ScreenPilot Full** retains the existing user-directed voice and Accessibility-based gesture features. It requires explicit Android permissions and remains subject to Play Protect and Google Play policy review.
- CI builds both debug and release variants independently. Debug APKs are for testing; release APKs are production-installable only when signed with the maintainer's stable private keystore. Keep that key and its passwords private and backed up.

Removing Accessibility from Lite reduces one important sensitive capability; it cannot guarantee that Play Protect will never display a warning. Full cannot be made warning-free by changing its name, signing it, or hiding its behaviour. Install only builds from this repository and review any Android warning rather than disabling device protection.
