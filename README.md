# PraiseJarvis

Standalone native Android AI assistant. Minimum Android 10 (API 29).

## Current build

- Kotlin + Jetpack Compose.
- Android speech recognition and text-to-speech (availability/language support depends on the device).
- Language selector: English, Nigerian English, Yoruba, Igbo, Hausa and Nigerian Pidgin. Actual speech recognition and voice quality depend on Android's installed speech services.
- Free anonymous AI chat through the community-run AI Horde OpenAI-compatible endpoint. No user account, API key, payment or separate backend deployment is required.
- AI Horde anonymous requests use the shared anonymous identity and have the lowest queue priority. Volunteer model availability and response time vary; requests may be delayed or unavailable during busy periods. Do not send sensitive or confidential information to this public service.
- Chat context is kept in app memory for the current app session.

## Build

Open this repository in Android Studio and build the app debug variant, or use the GitHub Actions workflow. The workflow uploads app-debug.apk as the PraiseJarvis-debug-apk artifact.

## Roadmap

The full live 3D avatar, always-visible overlay, screen understanding, secure device automation, richer conversation history, and broader offline intelligence are not yet implemented. The current command console is a development foundation, not a completed JARVIS replacement.