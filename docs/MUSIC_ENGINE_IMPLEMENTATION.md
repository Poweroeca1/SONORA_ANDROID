# SONORA Music Engine v1 — implementation plan

## Repository audit (2026-11-29)

The Android project is packaged in `SONORA_Android.zip` and extracted by the repository's APK workflow. The archive contains a native Java Android application:

- `app/src/main/java/com/sonora/studio/MainActivity.java`
- `app/src/main/AndroidManifest.xml`
- `app/build.gradle`
- Root Gradle files and an Android build workflow.

The current screen is a programmatic Android UI. It supports prompt/title input, a genre selector, local audio selection, multi-image selection (up to 30), and a clip-duration setting capped at 300 seconds.

The music-generation button currently displays a provider notice. There is no Android-to-backend request yet. Supabase is not configured in this Android source. The video and rendering functions are placeholders.

The repository also contains a separate FastAPI prototype under `backend/`:
- `GET /health`
- `POST /api/music/generate`
- Request fields: `prompt`, `duration_seconds` (1–30), `genre`, `mood`, `instrumental`
- Response: streamed WAV audio.
- Model default: `facebook/musicgen-small`.

The prototype loads the model on first generation. It is not an asynchronous job API and does not yet save tracks to Supabase. It has not been deployed or end-to-end tested. The MusicGen model's non-commercial license terms must be respected; do not use it for a commercial release without resolving licensing.

## Important implementation constraints

1. Do not put Supabase service-role keys, model credentials, or other secrets in the APK or repository.
2. The Android client must call a deployed HTTPS API; do not enable cleartext HTTP for production.
3. Keep generation asynchronous from the UI thread and show loading/error states.
4. Validate request values on the server, enforce quotas, and avoid trusting client-supplied user IDs.
5. Save generated audio to private storage and expose only authenticated, time-limited downloads when persistence is added.
6. Do not claim full-length song generation until a model and continuation/stitching workflow pass real tests.
7. ACE-Step is a candidate to evaluate in a separate model/licensing/quality test; it is not integrated by this plan.

## Proposed implementation sequence

### Milestone 1 — Android API client
- Add a configurable HTTPS backend base URL supplied at build/deployment time.
- Add a typed request matching the current FastAPI endpoint.
- Make the request off the main thread.
- Stream the WAV response to app-private storage.
- Display progress, success, and actionable errors.
- Keep the current local-audio import behavior.

### Milestone 2 — backend hardening
- Add request limits, timeouts, structured error responses, and concurrency controls.
- Add authenticated job ownership before introducing user libraries.
- Add model adapter interface so the model can be replaced without changing Android API contracts.
- Evaluate ACE-Step and its exact code/weight licenses before selecting a commercial-capable model.

### Milestone 3 — persistence
- Add Supabase Auth and private Storage integration server-side.
- Add per-user projects, generation jobs, and track metadata with Row Level Security.
- Keep service-role credentials server-only.

### Milestone 4 — full-song workflow
- Test supported durations and continuation/stitching.
- Add section-aware lyrics and vocals only after the selected model supports them.
- Add export formats and end-to-end Android tests.

## Current verification status

Source inspection only. No Android APK build, backend deployment, model download, real generation, Supabase connection, or device test has been performed as part of this audit.
