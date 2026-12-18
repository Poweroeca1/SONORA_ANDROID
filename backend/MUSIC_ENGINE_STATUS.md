# SONORA AI Studio — engine status

## Implemented

- ACE-Step 1.5 full-song API adapter and Android job client.
- 10–300 second generation request validation and lyrics/style metadata.
- ACE-Step audio-result path validation.
- GET /api/engines capability catalog.
- Backend API tests and Android Gradle CI workflow.
- Supabase core schema migration with user-owned rows and RLS policies.

## Not yet operational

- Live ACE-Step server and GPU inference.
- Supabase migration application, Auth integration, and durable job repository.
- Video generation and lyric-video renderer.
- Stem separation and audio mastering workers.
- Consent-based voice profiles.
- Cloud library sync, signed asset URLs, and usage enforcement.
- Physical Android device end-to-end testing.

The catalog endpoint deliberately reports unavailable engines as not integrated. Do not present planned engines as operational.

## Completion criteria

An engine is complete only after its provider adapter, job lifecycle, persistence, error handling, API tests, Android connection where relevant, and a real provider run have passed.
