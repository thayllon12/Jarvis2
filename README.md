# JARVIS V2

Jarvis V2 is a modular personal assistant project with an Android-first runtime designed for older devices.

## Current Android implementation
- Native Kotlin Android application (no WebView), min API 26 / target API 28.
- Rust core loaded through JNI for ARMv7 and ARM64.
- Configurable OpenAI-compatible `/chat/completions` endpoint; API key encrypted with Android Keystore.
- Speech-to-text and text-to-speech in Brazilian Portuguese.
- Opt-in foreground wake phrase service. It requests offline recognition, but true offline operation depends on the installed Android speech recognition engine and a downloaded pt-BR offline language pack. Android 8 does not provide the newer on-device recognizer API.
- Opt-in AccessibilityService for reading visible accessible text.
- Local SQLite memory: explicit "lembre que..." facts, recent conversation and aggregate command-pattern counters.
- Initial allowlisted skills: open selected apps, navigate to approved Android settings, open browser searches, read accessible screen text, and execute confirmed multi-step plans.
- PDF extraction reads text from up to 20 pages, with a 30,000-character limit per attachment.
- Image OCR uses the bundled ML Kit Latin text-recognition model, with a 20,000-character limit per image.
- Text files are bounded to 64 KB read / 12,000 characters of conversation context.
- Web research queries DuckDuckGo, collects up to five results, attempts to read a short text extract from each HTTPS page, and can summarize the collected material with the configured AI provider.
- Web research and document extraction run off the UI thread. Scanned PDFs without an embedded text layer are not OCRed automatically yet.

## Additional targets
- `desktop/`: Tauri 2 + TypeScript + Rust Windows companion shell. The interface is scaffolded; secure phone pairing and device transport are not implemented yet.
- `ARCHITECTURE.md`: agent, skills, memory, verification and device protocol design.
- Android TV receiver is planned as a separate target and is not implemented yet.

## Build Android APK
GitHub Actions installs Android SDK/NDK and Rust targets, compiles the JNI library and assembles the debug APK:
https://github.com/thayllon12/Jarvis2/actions

## Build Windows companion
From `desktop/`:
1. Install Node.js LTS and Rust.
2. Install Tauri's Windows prerequisites (Microsoft C++ Build Tools and WebView2 Runtime).
3. Run `npm install`.
4. Run `npm run tauri build`.

## Device and safety limits
The J2 Core class of devices has very limited memory. Jarvis does not load a large local LLM by default; model inference is delegated to a configured provider. Always-on recognition is opt-in, can increase battery use, and may be stopped by device power management. The offline preference is not a guarantee that a third-party recognizer will remain offline.

Android does not grant unrestricted control. Accessibility must be enabled by the user. Apps using custom drawing or protected surfaces may not expose accessible controls. Sending messages, deleting files, purchases, account changes and remote-device control must require explicit confirmation.

## Licensing
Project source: Apache-2.0. Third-party components retain their own licenses.
