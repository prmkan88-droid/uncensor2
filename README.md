# Uncensored Local AI (Android)

Native Android application rewritten from the original Flutter project (`Uncensored-Local-AI-Multiplatform`) using **Kotlin**, **Jetpack Compose**, and **Material Design 3**.

## Features Ported

- **Splash & Startup Resilience**: Animated launch screen that initializes local storage, model catalog, LLM engine gateway, local HTTP API server (gracefully handling port conflicts), foreground service, and first-launch battery optimization guidance.
- **Adaptive Chat Workspace**:
  - Compact layout with bottom navigation (`Chat`, `Models`, `Settings`), left navigation drawer for chat history, and model selector bottom sheet.
  - Wide/tablet layout (`>= 768dp`) with collapsible persistent chat sidebar, top bar status controls, and centered conversation view.
  - Rich Markdown rendering (headings, inline code, fenced code blocks, blockquotes, lists, horizontal rules), copy-to-clipboard action, and live generation speed indicator.
- **Persistent Local Storage**: Conversations (`filesDir/chats.json`), custom models (`filesDir/custom_models.json`), and settings (`SharedPreferences`).
- **Model Library**:
  - Bundled `models_catalog.json` with filter chips (`All`, `Downloaded`, `Uncensored`, `Custom`).
  - Resumable HTTP downloader with real-time progress, speed, remaining bytes, ETA, cancellation, and foreground notification updates.
  - Storage Access Framework (SAF) import for single `.gguf` files and folders (zero broad storage permissions).
  - Custom model addition from URL with HTTP `HEAD` size probing and RAM estimation.
  - Large model safety warning dialogs (`>= 3.5 GB`), delete/remove confirmations, and temporary cache cleanup.
- **Settings**:
  - Dark / Light theme toggle (defaults to Dark matching the original palette).
  - Global system prompt editor and temperature slider (`0.0` – `2.0`).
  - Hardware configuration card with CPU-core auto-detection and manual override (`CPU`, `Vulkan`, `OpenCL`, GPU layers `0` – `99`).
  - Local OpenAI-compatible HTTP API server controls (`127.0.0.1` or `0.0.0.0`, configurable port `1024`–`65535`).
  - Storage path view and Danger Zone actions (`Delete All Chats`, `Clear Temporary Cache`).
- **Local OpenAI-Compatible API Server & Endpoint Tester**:
  - Real built-in HTTP server (`ServerSocket`) implementing `GET /healthz`, `GET /v1/models`, and `POST /v1/chat/completions` (JSON + SSE streaming) with CORS support.
  - Live endpoint testing screen with pretty-printed JSON output.
- **Diagnostic App Logs**:
  - Filterable log viewer (`All`, `Info`, `Warnings`, `Errors`) with timestamped source badges and one-tap clipboard export.

## Project Structure

- `app/src/main/java/com/example/portableai/data/` — Kotlin data models and local persistence (`AppStorage`).
- `app/src/main/java/com/example/portableai/service/` — `ModelManager`, `LlmService`, `LocalApiServerService`, `LogService`, `WakeLockService`, `LocalAiForegroundService`, `BackgroundOptimizerService`.
- `app/src/main/java/com/example/portableai/ui/theme/` — Material 3 theme, exact color tokens, and locally bundled `Inter` + `JetBrains Mono` fonts.
- `app/src/main/java/com/example/portableai/ui/components/` — `ChatBubble`, `ChatSidebar`, `MarkdownText`, `ModelCard`, `TypingIndicator`.
- `app/src/main/java/com/example/portableai/ui/screens/` — `SplashScreen`, `HomeScreen`, `ModelLibraryScreen`, `SettingsScreen`, `ApiEndpointsScreen`, `LogsScreen`.

## Known Limitations / TODO

- **Native `llama.cpp` Runtime**: The original Flutter app used `llamadart` native Dart FFI hooks for inference. No prebuilt `libllama.so` binary is bundled in this repository. `LlmService` performs real GGUF file validation and lifecycle management and fails explicitly with an informative message until compiled `llama.cpp` JNI binaries (`libllama.so`) are linked into `app/src/main/jniLibs/` (marked with `TODO` in `LlmService.kt`).
