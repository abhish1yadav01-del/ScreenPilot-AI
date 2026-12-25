# ScreenPilot AI Privacy Policy

**Effective date:** 25 December 2026

ScreenPilot AI is an Android utility that can display a screen preview, identify visible interface labels, listen for user-started spoken commands, and perform the supported gestures that the user requests.

## Information processed

- **Visible interface content:** When the Android Accessibility service is enabled, ScreenPilot reads visible interface text, content descriptions, control labels and screen positions from the active window to create temporary UI IDs. This can include information displayed by other apps. Do not enable or use the service on banking, payment, password, health, or other sensitive screens.
- **Screen images:** Screen capture starts only after the user approves Android's MediaProjection prompt. Frames are processed in memory for the preview and on-device text recognition. OCR text and coordinates are cached locally for a short period to support text-target commands.
- **Voice:** The microphone is used only while the user starts the voice listener. Speech recognition is provided by Android's configured speech-recognition service. Depending on the installed provider, language model and device settings, audio may be processed locally or by that provider's online service. The provider's own privacy terms apply.
- **Action history:** The app stores up to 50 recent local log entries. Entries may contain recognized command text, target labels and action status.
- **Settings and target cache:** Grid, language and other preferences, plus current interface labels and coordinates, are stored in the app's private local preferences.

## How data is used and shared

ScreenPilot uses this information only to display the preview, identify visible targets, recognize the commands the user asks it to listen for, and perform the corresponding supported gesture. The app does not include an account system, advertising SDK or analytics SDK. The app does not itself upload screen frames, OCR results, accessibility labels or action history to a ScreenPilot server. The Accessibility service is a core app-control feature, not a disability-assistance feature. It is not used to bypass another app's security controls, capture credentials intentionally, or make decisions on behalf of the user. Speech recognition is handled by the Android provider selected on the device, which may have its own network processing and privacy practices.

The app manifest does not request the Android Internet permission. This does not prevent a separate Android speech-recognition provider from using its own network access.

## User controls and retention

The user must grant Android permissions and separately enable the Accessibility service. Screen capture requires Android's system approval. The user can stop the voice listener, stop screen preview, disable Accessibility access in Android Settings, clear the action history in the app, or clear app storage/uninstall the app to remove locally stored app data.

## Permissions

ScreenPilot may use microphone permission for voice recognition, Accessibility service access to inspect visible controls and perform explicitly requested gestures, overlay permission to display controls and preview, MediaProjection for user-approved screen capture, and notification permission for service notifications.

## Children's privacy

ScreenPilot is a general-purpose utility and is not designed to collect personal information from children. It should not be used to inspect or process another person's information without their permission.

## Contact

For privacy questions, contact the project maintainer through the [ScreenPilot AI GitHub profile](https://github.com/abhish1yadav01-del).


## Google Play and Accessibility API disclosure

ScreenPilot is a general-purpose user-directed screen-control utility. Accessibility access is optional and is used to read visible control labels and bounds, show temporary target IDs, and execute explicit tap, long-press and gesture commands spoken by the user. It is not marketed as an accessibility tool for users with disabilities. The app presents an in-app disclosure and requires affirmative consent before opening Android Accessibility settings. Users can decline, revoke the service in Android Settings, and stop listening at any time. The service does not intentionally collect credentials; however, Android may expose visible text from the active app, so users are warned not to use it on sensitive screens.

A Play Store release must complete the current Play Console Accessibility API declaration, provide the required demonstration video and store-listing disclosures, and accurately complete Data safety and app-content forms. These repository changes do not constitute Google's approval or guarantee that Play Protect will not warn about sideloaded APKs.
