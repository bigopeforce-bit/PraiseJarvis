# PraiseJarvis (Foundation)

Standalone native Android foundation for **PraiseJarvis** (Kotlin + Jetpack Compose + Android Gradle Plugin).

## What this foundation includes
- Android Studio-compatible Gradle project (`minSdk 29`, Android 10+)
- Premium Iron Man / JARVIS-inspired dark dashboard UI
- Navigation (Dashboard, Avatar, Voice, Tasks, Settings)
- Preserved avatar/design assets (`preserved/` and app drawable resources)
- Modular architecture stubs (voice, avatar, AI backend, memory, task planning)
- GitHub Actions workflow that runs lint and builds a debug APK artifact
- No hardcoded private API keys, no fake "working" feature controls

## Build locally (Android Studio / Gradle)
1. Open this folder in Android Studio.
2. Let Gradle sync.
3. Build > Build APK(s), or run:
   ```bash
   gradle :app:assembleDebug
   ```

## Download and install the APK from your Android phone (GitHub Actions)
1. Push this repository to GitHub (branch `main` or `work`).
2. On your phone, open the repo in Chrome and tap **Actions**.
3. Open the latest **Android CI** run (green check = build succeeded).
4. Scroll to **Artifacts** and tap **PraiseJarvis-debug-apk** to download the ZIP.
5. Unzip it (Files app or any ZIP app) to get `app-debug.apk`.
6. Tap `app-debug.apk` to install.
   - If Android blocks it, allow installs from your browser/Files app (Settings > Install unknown apps).
   - If an older debug build signed with a different key is installed, uninstall the old one first.

## Notes
- This is a foundation phase. Voice/AI/3D runtime/floating avatar/task execution are architecture stubs and will be implemented in later phases.
- Never commit real API keys. Use local/CI secrets when backend integration is added.
