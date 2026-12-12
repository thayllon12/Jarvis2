# Jarvis Desktop & TV Companion

The Android app remains Kotlin/native Android for Android 8.1 Go. Desktop is a separate Tauri 2 application: TypeScript UI + Rust host. It communicates with the phone over an authenticated local-network pairing protocol; it does not embed a browser UI in Android.

## Planned modules
- Windows: Tauri 2 + TypeScript frontend, Rust command host.
- Android: Kotlin UI, Android services and permissions, Rust core through JNI.
- TV: Android TV companion/receiver, controlled through explicit pairing and user approval.
- Shared protocol: versioned JSON messages, pairing token, device identity, capability negotiation and task status events.

## Security model
Pairing is opt-in. Every device has a revocable token. LAN transport uses TLS where possible; no unauthenticated remote shell, arbitrary command execution, or silent file access. File transfers require explicit selection and confirmation.

## Development status
Architecture specification only. The desktop Tauri executable and TV receiver are not implemented yet. They will be added as separate targets so their dependencies do not increase Android APK size or RAM use.
