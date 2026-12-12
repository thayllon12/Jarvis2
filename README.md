# JARVIS V2

A native, resource-conscious Android personal agent designed for Android 8.0+ (API 26), including Android Go devices.

## Architecture
- Android application: Kotlin + native Android Views (no WebView).
- Agent core: Rust via JNI; the Rust layer handles lightweight deterministic planning primitives.
- AI providers: configurable OpenAI-compatible chat-completions endpoint.
- Voice: Android SpeechRecognizer and TextToSpeech.
- Automation foundation: opt-in AccessibilityService, with user-visible enablement and bounded actions.
- Storage: local SQLite/SharedPreferences; credentials protected with Android Keystore AES-GCM.
- CI: GitHub Actions builds ARMv7 and ARM64 APKs.

## Build
The GitHub Actions workflow installs Android SDK/NDK and Rust targets, builds the Rust shared library, then assembles the debug APK.

## Device profile
Minimum API 26. The default target is API 28 for compatibility with Android 8.1-era devices. The UI avoids heavy rendering frameworks and large bundled models.

## Important limits
Android does not grant unrestricted control of the device. The user must explicitly enable Accessibility, microphone, and notification access where applicable. Some apps and games expose no accessible UI or prohibit automation. Jarvis asks for confirmation before consequential actions.

## Configure AI
Open Settings in the app and enter an OpenAI-compatible base URL and API key. Keys are encrypted with an Android Keystore key. Never commit credentials.

## License
Project source is licensed under Apache-2.0. Third-party dependencies retain their own licenses.
