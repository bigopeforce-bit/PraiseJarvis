# PraiseJarvis

Standalone native Android AI assistant. Minimum Android 10 (API 29).

## Current implementation (0.7.0 development line)

- Kotlin + Jetpack Compose command-center interface.
- Animated OpenGL ES robotic avatar in the app and a draggable floating avatar overlay (requires Android's display-over-other-apps permission).
- Android speech recognition and text-to-speech. Language availability and voice quality depend on the device's installed speech services.
- Language selector: English (UK), Nigerian English, Yoruba, Igbo, Hausa and Nigerian Pidgin. Speech recognition for every language is not guaranteed by every Android provider.
- Free anonymous AI chat through the community-run AI Horde OpenAI-compatible endpoint. No user account, API key, payment or separate backend deployment is required.
- AI Horde anonymous requests have the lowest queue priority. Volunteer model availability and response times vary; requests can be delayed or unavailable. Do not send sensitive or confidential information to this public service.
- Up to 20 recent conversation messages are stored locally on the device. A Clear Memory control erases this chat history.
- Optional screen-text awareness uses Android Accessibility only after the user enables it in Android settings and switches on Screen Text in the app. A short snapshot is stored locally. It is sent to the AI only after the user taps Ask About Screen. Turning the switch off clears the snapshot.
- Accessibility screen reading is read-only: it does not click, type, or execute actions in other apps.
- No claim is made that a detailed cinematic humanoid avatar, unrestricted offline LLM, automatic phone control, or full screen-image understanding is implemented.

## Build

Open this repository in Android Studio and build the app debug variant, or use the GitHub Actions workflow. The workflow uploads `app-debug.apk` as the `PraiseJarvis-debug-apk` artifact.

## Remaining development

- Replace the procedural avatar primitives with a detailed, rigged humanoid 3D model and richer animation/expression states.
- Add permission-led MediaProjection image capture for visual screen understanding; image capture is not implemented yet.
- Add a scoped, user-confirmed Android action system (for example, opening apps or composing a dialer intent), with confirmation for consequential actions.
- Improve voice activity feedback, interruption handling, and language fallback.
- Add automated tests and physical-device compatibility testing across Android 10+.
- Add an on-device/offline assistant fallback beyond basic UI behavior. The current AI conversation requires an internet connection.
