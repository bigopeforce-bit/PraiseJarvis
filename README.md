# PraiseJarvis

Standalone native Android AI assistant. Minimum Android 10 (API 29).

## Current implementation (1.0.0 development line)

- Kotlin + Jetpack Compose command-center interface.
- Animated OpenGL ES robotic avatar with improved mesh geometry and armor detailing, in-app and draggable floating overlay (requires Android's display-over-other-apps permission).
- Android speech recognition and text-to-speech. Language availability and voice quality depend on the device's installed speech services.
- Language selector: English (UK), Nigerian English, Yoruba, Igbo, Hausa and Nigerian Pidgin. Speech recognition for every language is not guaranteed by every Android provider.
- Free anonymous AI chat through the community-run AI Horde OpenAI-compatible endpoint. No user account, API key, payment or separate backend deployment is required.
- AI Horde anonymous requests have the lowest queue priority. Volunteer model availability and response times vary; requests can be delayed or unavailable. Do not send sensitive or confidential information to this public service.
- Up to 20 recent conversation messages are stored locally on the device. A Clear Memory control erases this chat history.
- Optional screen-text awareness uses Android Accessibility only after the user enables it in Android settings and switches on Screen Text in the app. A short snapshot is stored locally. A fresh snapshot is required and it is sent to the AI only after the user taps Ask About Screen. Turning the switch off clears the snapshot.
- Accessibility screen reading is read-only: it does not click, type, or execute actions in other apps. Local shortcuts can open common Android settings, camera, dialler, and installed apps by display name where Android package visibility permits.
- No claim is made that a detailed cinematic humanoid avatar, unrestricted offline LLM, automatic phone control, or full screen-image understanding is implemented.

## Build

Open this repository in Android Studio and build the app debug variant, or use the GitHub Actions workflow. The workflow uploads `app-debug.apk` as the `PraiseJarvis-debug-apk` artifact.

## Remaining development

- Replace the procedural avatar with a detailed, rigged humanoid 3D asset and richer animation/expression states.
- Add permission-led MediaProjection image capture for visual screen understanding; current screen awareness reads accessible text only.
- Expand the scoped Android action system and add explicit confirmation workflows for consequential actions. Current local shortcuts only open apps/screens and never place calls or send messages.
- Improve voice activity feedback, interruption handling, and language fallback.
- Add automated tests and physical-device compatibility testing across Android 10+.
- Add an on-device/offline assistant fallback beyond basic UI behavior. The current AI conversation requires an internet connection.


## 1.0.0 screen capture and OCR update

- Added a user-consented Android MediaProjection flow for a single screen-frame capture.
- Capture runs in a foreground service with the system's screen-sharing consent dialog and visible notification.
- The captured PNG is stored in PraiseJarvis app-private storage; it is not automatically uploaded or sent to the AI provider.
- The existing Accessibility service remains a separate opt-in text snapshot feature. Visual image understanding and sending a captured frame to a vision model are not included yet.
- This release does not yet include a production-grade rigged humanoid character, comprehensive phone automation, or a bundled offline language model.


## 1.0.0 implementation note

The screen-capture pipeline now performs on-device Latin-script OCR with ML Kit after the system consent prompt. The user explicitly initiates the capture and then separately requests that extracted text be sent to the community AI service. This is real screen-text extraction, not a claim of complete visual intelligence. The model and avatar/automation work remain separate outstanding milestones.
