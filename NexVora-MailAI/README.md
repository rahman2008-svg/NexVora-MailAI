# NexVora MailAI — Smart Email Assistant

**Write Smarter. Reply Better. Save Time.**
🚀 NexVora Lab's Ofc — Building The Future! 💜

Developed by **Prince AR Abdur Rahman** · Published by **NexVora Lab's Ofc** · Version 1.0.0 · Package `com.nexvora.mailai`

NexVora MailAI drafts, summarizes, replies to, rewrites and translates email **entirely on-device** using a
LiteRT-LM model that the user downloads once. No account, no API key, no Firebase, no analytics.

## Features
Splash · onboarding · home dashboard · AI Email Drafting · Draft Editor (autosave) · Summarizer (short/detailed, key points,
action items, dates, deadlines) · Smart Reply (professional / friendly / short, editable) · Rewrite Studio (8 modes) ·
12 template categories (editable, usable with AI drafting, savable) · Translation (EN⇄BN and more, with per-model language
warnings) · History (search, open, edit, copy, delete, delete all) · AI Model Center · Settings · Privacy · About · Legal.
"Share to MailAI" receives plain text from other apps. The app **never sends email**; you copy or share results.

## Architecture
```
app/src/main/java/com/nexvora/mailai/
  MainActivity, MailAiApplication
  ai/        AiEngine, EmailPromptBuilder, Services (drafting, summarizing, smart reply, rewrite, translation), MailAiTask
  data/      db (Room: EmailDraft, EmailHistory, SavedTemplate, UserPreference), prefs (DataStore), repo
  domain/    tones, languages, rewrite modes, templates
  di/        Hilt module
  ui/        theme, components, nav, screens, MailApp, MailAiViewModel
  util/      SharedTextBus
app/src/main/java/com/google/ai/edge/gallery/   reused + trimmed Google AI Edge Gallery infrastructure
                                                  (model allowlist, downloads/WorkManager, storage, LiteRT-LM runtime)
```
Reused unchanged where possible: `LlmChatModelHelper` (LiteRT-LM engine), `ModelManagerViewModel` (download, delete, init),
`DownloadWorker`. Removed: Firebase/FCM, notifications, agent/skills/MCP, XR, TinyGarden, scrapbook, benchmarks, chat UI.
Analytics is a no-op shim. The Gradle `namespace` stays `com.google.ai.edge.gallery` (R/BuildConfig/proto classes);
the **applicationId** is `com.nexvora.mailai`.

## AI model compatibility
Models come from the bundled `assets/model_allowlist.json` (copied from the upstream allowlist 1_0_23) and are looked up by name:

| Model | Size | Min RAM (per allowlist) | Documented languages |
|---|---|---|---|
| Gemma3-1B-IT | ~0.58 GB | 6 GB | English only |
| Qwen2.5-1.5B-Instruct | ~1.6 GB | 6 GB | 13 listed incl. no Bengali |
| Gemma-3n-E2B-it | ~3.7 GB | 8 GB | multilingual incl. Bengali |
| Gemma-4-E2B-it | ~2.6 GB | 8 GB | multilingual incl. Bengali |
| Gemma-3n-E4B-it | ~4.9 GB | 12 GB | multilingual |
| Gemma-4-E4B-it | ~3.7 GB | 12 GB | multilingual |

All are `.litertlm` files downloaded from Hugging Face (`litert-community/...`, `google/...`) at pinned commit hashes.
Gemma repositories are **gated**: paste a Hugging Face read token in Model Center (OAuth sign-in is not configured).
Nothing downloads automatically. Context windows are small on the 1B model (1024 tokens), so long emails are truncated and the UI says so.

## Build
Requires JDK 17+ (CI uses 21) and Android SDK platform 37.
```
./gradlew assembleDebug      # app/build/outputs/apk/debug/
```
Release signing is read only from environment variables `NEXVORA_KEYSTORE_PATH`, `NEXVORA_KEYSTORE_PASSWORD`,
`NEXVORA_KEY_ALIAS`, `NEXVORA_KEY_PASSWORD`; without them the release build is unsigned.

## GitHub Actions
`.github/workflows/android-build.yml` builds the debug APK on every push/PR and uploads `NexVora-MailAI-Debug`.
To also build a signed release, add repository secrets `NEXVORA_KEYSTORE_BASE64` (base64 of your keystore),
`NEXVORA_KEYSTORE_PASSWORD`, `NEXVORA_KEY_ALIAS`, `NEXVORA_KEY_PASSWORD`; the workflow then uploads `NexVora-MailAI-Release`.

## Honest status and known limitations
- **This source has NOT been compiled or run.** The authoring environment had no Android SDK, Gradle distribution or network.
  Expect a first build to need small fixes (imports, API signatures). Static checks done: internal import resolution of retained
  Gallery code, brace balance of new files, verification of every Gallery API the new code calls against the source.
- No on-device inference, download or UI behavior has been tested. Model quality (especially Bengali output and the three-reply
  format on the 1B model) is unverified.
- Language support shown in the app is the publishers' documentation, not measured.
- Gated Gemma models need a Hugging Face token; the upstream OAuth client id placeholder in `ProjectConfig.kt` is unused.
- Gmail integration is **not implemented** (not claimed); v1.0.0 is paste / share-in / copy / save-draft only.
- No paid tier exists; the "NexVora Pro" card only explains that v1.0.0 is free.
- Import-text is provided via paste and system share, not a file picker.
- Retained upstream code (speech/TTS services, unused composables) still compiles in but is unreachable from the UI.

## Licenses
Apache License 2.0 (see `LICENSE` and `NOTICE`). Derived from Google AI Edge Gallery, © 2025 Google LLC. Models keep their own licenses.
