# PraiseJarvis

Standalone native Android AI assistant. Minimum Android 10 (API 29).

## Current implementation (1.5.0 development line)

- Kotlin + Jetpack Compose command-center interface.
- Imported PraiseJarvis armored humanoid GLB rendered with SceneView/Filament on OpenGL ES 3 devices in both the main screen and floating overlay. The bundled compact model has a 56-node articulated hierarchy, reusable metallic armor meshes, four PBR materials and separate looping idle/listening/thinking/speaking animation clips. On devices without OpenGL ES 3, both surfaces fall back to the existing OpenGL ES 2 procedural avatar. The floating overlay uses a user-enabled special-use foreground service with an ongoing notification and an in-app on/off control. This is a stylised original armored robot, not a photorealistic Iron Man replica; its parts are node-rigged rather than a deforming skinned character.
- Animated OpenGL ES robotic avatar with improved mesh geometry and armor detailing, in-app and draggable floating overlay (requires Android's display-over-other-apps permission). The avatar now responds to idle, listening, processing and speaking states with eye illumination, body bob, arm/forearm gestures and a speech-reactive jaw. Sphere geometry is cached to reduce frame-time allocations. This remains a procedural articulated approximation, not an imported skeletal humanoid or phoneme-accurate lip-sync.
- Android speech recognition and text-to-speech. Language availability and voice quality depend on the device's installed speech services.
- Language selector: English (UK), Nigerian English, Yoruba, Igbo, Hausa and Nigerian Pidgin. Speech recognition for every language is not guaranteed by every Android provider.
- Free anonymous AI chat through the community-run AI Horde OpenAI-compatible endpoint. No user account, API key, payment or separate backend deployment is required.
- AI Horde anonymous requests have the lowest queue priority. Volunteer model availability and response times vary; requests can be delayed or unavailable. Do not send sensitive or confidential information to this public service.
- Up to 20 recent conversation messages are stored locally on the device. A Clear Memory control erases this chat history.
- Optional screen awareness combines Android Accessibility text snapshots, user-consented MediaProjection capture, on-device Latin OCR, and on-device ML Kit image labels (up to eight coarse categories). The captured PNG and analysis remain in app-private storage. Text and labels are sent to the AI only after the user taps Ask About Screen; disabling Screen Text clears the stored capture and analysis. Image labels are approximate categories, not full visual reasoning or a vision-language model.
- Accessibility actions support user-confirmed steps: tap or long-press a visible labelled control, fill a visible non-password field, scroll once, or invoke Android Back, Home, Notifications, Quick Settings and Recents. The user can chain supported steps with the word `then`; PraiseJarvis presents and requires confirmation for each step separately. Each accessibility request expires after 30 seconds and targets another app; the feature requires the user to enable the PraiseJarvis Accessibility service. The result is shown when the user returns to PraiseJarvis. Many custom controls do not expose usable labels, so actions can fail safely. Local shortcuts can open common Android settings, camera, dialler, and installed apps by display name where Android package visibility permits.
- Optional on-device text AI integration uses LiteRT-LM 0.18.0 and the Apache-2.0 Qwen3-0.6B model. The app offers a user-triggered model download (about 614 MB), verifies the pinned SHA-256 checksum, stores the model in app-private storage, and initialises inference on a background executor. Once initialised, chat is routed locally and spoken through Android TTS; otherwise the existing anonymous AI Horde path remains available. This text model is not a vision model. Device RAM, storage, CPU performance and Android/OEM compatibility affect whether it can initialise and respond.

## Build

Open this repository in Android Studio and build the app debug variant, or use the GitHub Actions workflow. The workflow uploads `app-debug.apk` as the `PraiseJarvis-debug-apk` artifact.

## Remaining development

- Improve the stylised node-rigged avatar toward a higher-detail skinned humanoid, and bring the imported 3D renderer into the floating overlay with robust low-memory lifecycle handling.
- Extend coarse on-device image labels into fuller visual screen understanding; the offline Qwen text model does not accept images.
- Scoped Android action intents: confirmed dialler prefill, SMS composer prefill, alarm editor and calendar event draft. These hand off to Android system apps; the user reviews and completes calls, messages, alarms and events. Local shortcuts also open apps and settings screens.
- Improve voice activity feedback, interruption handling, and language fallback.
- Add automated tests and physical-device compatibility testing across Android 10+.
- Validate LiteRT-LM model download and inference on physical Android devices, including lower-memory Android 10+ phones. Until a device test is completed, offline runtime support is implemented in source but not certified across devices.


## 1.0.0 screen capture and OCR update

- Added a user-consented Android MediaProjection flow for a single screen-frame capture.
- Capture runs in a foreground service with the system's screen-sharing consent dialog and visible notification.
- The captured PNG is stored in PraiseJarvis app-private storage; it is not automatically uploaded or sent to the AI provider.
- The existing Accessibility service remains a separate opt-in text snapshot feature. Visual image understanding and sending a captured frame to a vision model are not included yet.
- This release does not yet include a production-grade rigged humanoid character, comprehensive phone automation, or a bundled offline language model.


## 1.0.0 implementation note

The screen-capture pipeline now performs on-device Latin-script OCR with ML Kit after the system consent prompt. The user explicitly initiates the capture and then separately requests that extracted text be sent to the community AI service. This is real screen-text extraction, not a claim of complete visual intelligence. The model and avatar/automation work remain separate outstanding milestones.


## 1.1.0 confirmed device actions

The command console and speech path recognise `call <number>`, `text <number> saying <message>`, `set alarm for HH:MM`, and `add calendar event <title>`. PraiseJarvis shows an in-app confirmation before handing each request to Android. Calling opens the dialler only; texting opens a prefilled composer and never taps Send; alarm and calendar actions open system editors for user review. Device/OEM support varies. This is a safe intent hand-off layer, not unrestricted background control of other apps.


When Screen Text is switched off, PraiseJarvis now deletes its last captured PNG and clears the local OCR text and timestamps. Screen captures are not retained after the user disables the feature.


## 1.3.0 visual awareness and confirmed accessibility update

- Adds on-device ML Kit image labeling alongside OCR after a user-consented screen capture. Coarse labels are shared with AI only after the explicit Ask About Screen action.
- Adds explicitly confirmed single-step accessibility actions for visible controls, non-password text fields and scrolling. Actions expire after 30 seconds and are never run against PraiseJarvis itself.
- Improves procedural avatar assembly and whole-body rotation; the avatar remains a placeholder, not a detailed rigged humanoid.

## 1.2.0 offline AI development update

- Adds LiteRT-LM Android runtime 0.18.0 and an optional download of the pinned Qwen3-0.6B dynamic INT8 model (614 MB; Apache-2.0).
- The model download is user initiated, reports progress, checks the expected size and verifies SHA-256 before saving it in private app storage.
- Engine and conversation are owned by a single background executor. When ready, text chat is routed locally and replies are spoken using Android text-to-speech. If the model is absent or cannot initialise, PraiseJarvis continues to use its anonymous community AI route.
- This is a text-only offline model. It does not provide image understanding, and actual download/inference must still be verified on supported physical devices.


## 1.3.1 avatar feedback update

- Adds live idle, listening and processing animation states to the in-app avatar, including responsive body motion and eye illumination.
- Connects the animation state to the assistant's live status. This is procedural feedback animation; it is not skeletal animation, speech-synchronised lip movement or a detailed humanoid model.


## 1.4.0 interaction and avatar update

- Adds partial speech-to-text display while Android speech recognition is listening, with live listening/processing/speaking status feedback.
- The avatar responds to those states in the main screen and floating overlay. Speaking state animates the jaw procedurally; this is not phoneme-accurate lip-sync.
- Adds procedural shoulder, elbow, wrist and jaw movement, and caches sphere geometry rather than rebuilding meshes every rendered frame.
- Expands explicitly confirmed accessibility actions to include long-press, Android Back, Home, Notifications, Quick Settings and Recents in addition to tap, text entry and scrolling.
- Displays the accessibility action result when the user returns to PraiseJarvis. Device/OEM accessibility-tree differences may prevent an action from succeeding.
- These changes do not deliver an imported rigged humanoid, complete visual-language understanding, unrestricted autonomous multi-app workflows or verified device-wide support. Physical Android testing is still required.
