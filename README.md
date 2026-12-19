# SHADOW OS

**Advanced Offline AI Personal Assistant for Android**

Shadow OS is a local-first, privacy-focused Android personal assistant. It is designed to run on-device without mandatory cloud services, accounts, or internet connectivity. Core features (reminders, notes/memory, file search, automations, app launching, dashboard) work without an AI model installed. When a compatible local GGUF model is imported, Shadow OS enables on-device chat and task planning through a controlled tool registry.

> **Status:** Production-oriented MVP source project. Build the APK via Android Studio or the included GitHub Actions workflow (requires Android SDK/JDK in CI). This repository does not bundle large model files.

## Core principles

- **Offline-first:** No mandatory internet, no cloud AI, no remote DB, no tracking.
- **Privacy by default:** Data stored locally (Room + DataStore). No hidden telemetry.
- **Controlled actions:** The AI never executes arbitrary shell commands. All actions go through a permission-checked tool registry with confirmation for dangerous operations.
- **Honest capabilities:** Only supported Android APIs are used. Restricted features are marked optional and require explicit user grants.

## What works without an AI model

- Dashboard and system status
- Reminders (natural-language parsing via local rule engine + manual form)
- Notes & memory (save/search/edit/delete/export)
- File search (MediaStore/SAF-based, metadata, duplicate detection by hash)
- Automation rules (time/battery/charging triggers with supported actions)
- App launcher (installed apps, intents, settings shortcuts)
- Clipboard manager (user-initiated capture; no secret background monitoring)
- Permission & privacy center
- Local audit log

## What requires a local model

- LLM chat responses and summarization
- AI-assisted multi-step task planning (still executed only via tool registry)
- Document summarization / semantic-style answer generation

## Supported / optional / limited

| Feature | Status | Notes |
|---|---|---|
| Local LLM (GGUF via llama.cpp-compatible backend) | Supported (import + manage) | No model bundled. Compatibility/RAM check included. Inference engine interface is pluggable; JNI backend can be added per device ABI. |
| Offline speech recognition | Supported | Uses Android `SpeechRecognizer` on-device when available; falls back to text. Push-to-talk default. |
| Offline TTS | Supported | Uses Android `TextToSpeech` with locally installed voices. |
| Wake word / always listening | Not enabled by default | Would require foreground service + mic permission + visible notification; left as optional experimental hook, not claimed active. |
| App internal UI control | Not claimed | Only launches apps/intents. Accessibility automation is optional and user-enabled for explicit workflows. |
| Notification reading | Optional | Requires user-granted Notification Listener access. |
| Clipboard background monitoring | Not implemented | Android restricts background clipboard access; capture is user-initiated. |
| File delete/overwrite | Confirmation required | Never silent. |

## Architecture

```
app/                  # Android app, UI (Jetpack Compose), navigation, ViewModels
  core/
    ai/               # Intent router, task planner, tool registry, model manager, LLM engine interface
    voice/            # Speech recognizer + TTS services
    memory/           # Memory repository/use cases
    automation/       # Rule engine, triggers, scheduler
    notifications/    # Notification helper/listener (optional)
    files/            # File search/indexing utilities
    system/           # App launcher, device status
    security/         # Keystore, app lock helpers
    permissions/      # Permission state helpers
  data/               # Room DB, DAOs, entities, DataStore
  domain/             # Models, use cases
  designsystem/       # Theme, components
  feature/            # Screens: dashboard, chat, voice, memory, automations, reminders, files, clipboard, settings, model manager, privacy
.github/workflows/    # CI build
```

### AI tool execution (controlled)

1. User input (text/voice) -> `IntentRouter`
2. Router classifies: **ANSWER** / **ACTION** / **CLARIFY** / **SENSITIVE_CONFIRM**
3. For actions: `TaskPlanner` produces steps using only registered tools
4. `ToolRegistry` validates inputs + permissions
5. `ExecutionEngine` runs steps, logs to audit log, returns summary
6. LLM (if loaded) may propose a plan, but execution is always validated by code

Registered tools (MVP): `list_apps`, `launch_app`, `open_settings`, `search_files`, `get_file_metadata`, `create_reminder`, `list_reminders`, `save_note`, `search_notes`, `create_automation`, `list_automations`, `get_device_status`, `share_text`, `copy_text`.

## Project setup

### Requirements
- Android Studio Ladybug+ (or compatible)
- JDK 17
- Android SDK 35 (compile/target), minSdk 26
- Gradle 8.7 (wrapper included config)

### Build locally
```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`

### GitHub Actions
Push to GitHub; workflow `.github/workflows/android-build.yml` runs tests and builds debug APK artifact.

## Model management

- Import a GGUF model file from device storage (SAF).
- The app records model metadata (name, size, path/URI, compatibility notes).
- RAM estimate is heuristic (file size + overhead); user is warned if model may exceed safe memory.
- No model is downloaded automatically.
- Recommended: small quantized GGUF models (e.g. 1B-3B Q4) for phones with limited RAM.

## Permissions

Requested only when needed:
- Notifications (reminders)
- Microphone (voice input)
- Media/Storage read (file search; uses scoped storage/MediaStore where possible)
- Exact alarms (precise reminders, optional)
- Notification Listener (optional)
- Accessibility (optional, user-enabled)

## Security & privacy

- Local Room database for reminders, notes, memories, automations, audit logs.
- DataStore for settings.
- No network calls required for core features.
- Export/import creates local JSON backup file (user-chosen location).
- App lock/biometric hook (device credential) supported via Android BiometricPrompt.

## Testing

Included unit tests cover:
- Intent routing / classification
- Reminder natural-language parsing
- Automation rule evaluation
- Tool registry validation
- Memory/repository logic (Robolectric-friendly/local)

Run: `./gradlew testDebugUnitTest`

## Known limitations (honest)

- On-device GGUF inference requires a compatible llama.cpp JNI build for the device ABI; this project includes the manager/interface and a rule-based fallback engine so the app remains functional. Integrate a compiled `llama.cpp` Android library (e.g. `llama-android`) to enable real token generation.
- Speech recognition quality depends on the device's installed on-device recognizer.
- Android restricts background clipboard access, exact alarms, and cross-app control; the app uses permitted alternatives.
- File deletion/rename uses SAF/MediaStore constraints; some files may not be modifiable.

## License

MIT (add your preferred license).
