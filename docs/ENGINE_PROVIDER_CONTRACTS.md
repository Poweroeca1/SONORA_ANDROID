# SONORA engine provider contracts

Every engine runs behind a server-side adapter. The Android app calls SONORA APIs only; it never receives model-provider secrets.

## Provider slots

- Full music: ACE-Step 1.5 via the existing task API.
- Short clips: MusicGen prototype (30-second cap; checkpoint license is non-commercial).
- Video: ComfyUI-compatible workflow adapter slot; requires a deployed workflow and GPU worker.
- Lyric video: FFmpeg renderer slot; combines user-provided/generated audio, timed lyrics, and visual assets.
- Stem separation: Demucs-compatible worker slot; model and dependency license review required.
- Mastering: FFmpeg/EBU R128 loudness and filter pipeline slot.
- Voice: consent-gated provider slot; no voice cloning is enabled by default.
- Storage: Supabase Postgres and private Storage bucket; signed URLs only.

## Authentication and persistence

The backend supports Supabase Auth token validation through /auth/v1/user and a service-role-only repository helper for persistent generation jobs. Configure SUPABASE_URL, SUPABASE_PUBLISHABLE_KEY, and SUPABASE_SERVICE_ROLE_KEY in the backend deployment secret store. Set SONORA_AUTH_REQUIRED=true only after the Android client sends Supabase access tokens. The service-role key must never be copied into an Android build or committed.

The schema migration must be applied to the intended Supabase project before enabling persistent job writes. The repository helper deliberately fails closed if server-side credentials are absent.

## Runtime honesty

Provider adapters are not considered operational until the external worker, workflow, storage bucket, authentication, failure/retry behavior, and real generation tests are deployed and verified.
