# SONORA AI Studio

SONORA is a native Android music and lyric-video studio. The original Android project is preserved in SONORA_Android.zip and integrated through the maintained Android patch in android-integration/.

## Current implementation

- Native Android full-song generation flow is integrated with the backend job API; CI compiles the patched Android project and publishes a debug APK artifact.
- FastAPI backend exposes health, a studio engine capability catalog, legacy short-clip MusicGen, and asynchronous ACE-Step full-song generation.
- ACE-Step result audio paths are validated before use.
- Supabase migration foundation defines projects, tracks, track versions, generation jobs, assets, usage ledger, and owner-scoped RLS policies.
- The backend tests and Android build run on the hardening branch.

## Engine availability

See docs/ENGINE_INTEGRATION_MATRIX.md for the honest status of every planned engine. ACE-Step full-song generation still requires a separately deployed GPU server. Video generation, lyric-video rendering, stem separation, mastering, voice profiles, and persistent library runtime integration are not yet operational.

## Build and verification

Backend: from backend/, install requirements.txt and run python -m pytest -q.

Android: GitHub Actions workflow android-music-engine-build.yml extracts the original project, applies the integration patch, runs Gradle assembleDebug, and uploads an APK artifact.

A successful CI build proves compilation and source integration. It does not prove a live AI provider run or physical-device behavior.

## Security and licensing

Provider credentials and Supabase service-role/secret keys belong only in server-side environment variables. Never embed them in the APK or commit them to GitHub. The Supabase publishable key is intended for client-side use with Supabase Auth and RLS.

Review each model checkpoint, dependency, dataset, and generated-content license before monetization. The legacy MusicGen checkpoint is CC-BY-NC and is not the commercial full-song engine.
