# PraiseJarvis physical-device validation

This checklist is deliberately separate from the GitHub build and emulator smoke test. A successful CI build proves that the APK compiles; the emulator launch test checks that the activity can start. Neither proves that a particular phone's GPU, speech provider, AICore model, overlay implementation, or MediaProjection implementation works correctly.

## Record the device

- Manufacturer and exact model:
- Android version / security patch:
- RAM and free storage:
- OpenGL ES version (if available):
- Installed Android speech recognition provider:
- Installed text-to-speech engine and downloaded voices:
- PraiseJarvis version / APK build run:

## Test sequence

1. **Clean launch**
   - Install the debug APK and launch PraiseJarvis.
   - Confirm the main screen appears without crashing.
   - Rotate the phone and return from another app.

2. **3D humanoid avatar**
   - Confirm the skinned model loads rather than the fallback renderer.
   - Check idle, listening, thinking and speaking animation transitions.
   - Rotate/observe the model for missing materials, clipping, broken joints or frame drops.
   - Repeat with the floating avatar enabled.

3. **Multilingual speech**
   - Test English (UK), Nigerian English, Yoruba, Igbo, Hausa and Nigerian Pidgin separately.
   - Confirm partial transcription updates while speaking.
   - Confirm the selected locale is passed to Android speech recognition.
   - Confirm TTS uses the selected installed voice, or clearly reports the English (UK) fallback.
   - Record which locales are genuinely supported by the installed recognition and TTS engines; do not assume every Android device has all language packs.

4. **Visual AI and screen privacy**
   - Enable screen awareness and approve Android's MediaProjection prompt.
   - Capture a screen containing text and a distinct visual object.
   - On a supported device with Gemini Nano available, ask PraiseJarvis to describe the actual screenshot and verify that the result refers to visible content.
   - On unsupported devices, verify that the app reports the limitation and uses OCR/coarse labels only.
   - Turn screen awareness off during/after capture and confirm the saved screenshot and extracted data are cleared.
   - Verify that screenshots are not uploaded; online OCR fallback is only used after the explicit Ask About Screen action.

5. **Android automation**
   - Enable PraiseJarvis Accessibility only after reviewing the Android warning.
   - Test one harmless labelled tap, one scroll, Back/Home and opening Quick Settings.
   - Test a multi-step command and verify that every step asks for confirmation.
   - Verify password fields are not filled and failed/unavailable actions are reported honestly.
   - Test call and SMS handoffs and confirm Android opens the dialler or message composer without placing/sending anything automatically.

6. **Offline and online AI**
   - Test online AI with connectivity and with airplane mode.
   - If storage and RAM permit, download the optional offline model, wait for checksum verification, then test a conversation offline.
   - Confirm failed/incomplete model downloads are rejected.

## Results to return

For each test, mark PASS / FAIL / NOT AVAILABLE and include the exact device model and Android version. A short screen recording plus screenshots of any error is useful. Do not include private messages, passwords, account numbers or personal screen content in diagnostic captures.
