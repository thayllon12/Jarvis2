# Jarvis V2 — Architecture

## Targets
- Android 8.1 Go: Kotlin + native Android UI/services, min API 26, target API 28.
- Shared agent core: Rust library through JNI on Android and native Rust commands on desktop.
- Windows companion: Tauri 2, TypeScript frontend, Rust backend (separate desktop target).
- Android TV: separate lightweight receiver target; phone and TV pair explicitly.

## Agent runtime
1. Intent router classifies the request and selects a specialist (research, files, documents, device automation, memory).
2. Planner creates a bounded plan of up to 12 steps.
3. Skill registry validates every requested skill against an allowlist.
4. Executor asks for confirmation for consequential actions and executes one step at a time.
5. Verifier records evidence (opened activity, accessibility state, selected file URI, HTTP status) and reports attempted versus confirmed outcomes.
6. Memory stores only local conversation context, explicit user memories and aggregate usage patterns. No model training is performed on private content.

## Providers
Any HTTPS endpoint implementing OpenAI-compatible /chat/completions can be configured. Provider/model selection is per profile. API secrets remain in Android Keystore. Provider adapters for native Gemini, Anthropic and local OpenAI-compatible servers are separate planned adapters.

## Skills
- Research: browser search/deep links, with provider/network availability.
- Files: Android Storage Access Framework; user selects each document.
- Documents and attachments: content resolver URIs, size limits and explicit share/import.
- Device automation: AccessibilityService, bounded visible-node actions and confirmation.
- PC/Windows: Tauri companion and paired LAN protocol.
- TV: paired Android TV receiver.
- Voice: speech recognition with offline preference, foreground wake-word service and TTS.

## Resource constraints
No always-loaded local LLM on 1 GB RAM devices. Wake phrase recognition is opt-in and uses Android's installed speech recognition service with offline preference; actual offline operation depends on an installed pt-BR offline language pack. Android 8 does not expose the newer on-device recognizer API. Camera/OCR and file processing must be bounded and run off the UI thread.

## Safety
No arbitrary shell, hidden control, credential extraction, or unattended financial/security-sensitive actions. Require user approval for sending messages, deleting or uploading files, purchases, account changes, and remote-device actions.
