# SONORA AI Studio — music backend

## API

- GET /health — backend and provider configuration status.
- GET /api/engines — capability inventory; distinguishes configured, prototype, and not-integrated engines.
- POST /api/music/jobs — creates an asynchronous ACE-Step 1.5 full-song job (10–300 seconds).
- GET /api/music/jobs/{job_id} — polls job status.
- GET /api/music/jobs/{job_id}/audio — proxies the completed WAV.
- POST /api/music/generate — legacy MusicGen short-clip prototype (1–30 seconds).

## ACE-Step setup

Run ACE-Step 1.5 separately on a GPU-capable server. Configure the SONORA backend with:

- SONORA_MUSIC_PROVIDER=ace_step
- SONORA_ACE_STEP_URL=https://your-ace-step-host
- SONORA_ACE_STEP_API_KEY only if the provider requires authentication

Keep provider keys on the backend. Do not embed them in the Android app.

## Supabase Auth

Set `SUPABASE_URL` and `SUPABASE_PUBLISHABLE_KEY` on the backend, then set `SONORA_AUTH_REQUIRED=true` to require a valid Supabase access token on full-song job create/status/audio endpoints. The API validates the token against Supabase Auth. Keep this flag disabled until the Android client signs in and sends its user's bearer access token.

The backend helper also provides a server-side PostgREST repository using `SUPABASE_SERVICE_ROLE_KEY`. It is intentionally not activated for job persistence until the migration is applied and the deployment is configured; the in-memory job store remains the active fallback otherwise.

## Supabase foundation

The repository includes supabase/migrations/202612180001_sonora_core.sql. It creates private-by-default user-owned project, track, version, job, asset, and usage tables with RLS. The migration is committed but has not been applied to a live Supabase project. Backend authentication and durable job-store wiring remain follow-up integration work.

## Current limitations

- Job records still live in process memory until the Supabase repository adapter is connected.
- No live ACE-Step GPU server has been provisioned or connected.
- Video generation, lyric-video rendering, stem separation, mastering, voice profiles, and cloud library runtime are not yet operational.
- The MusicGen prototype requires optional heavy dependencies and its default checkpoint is CC-BY-NC.

Run tests from this directory:

    pip install -r requirements.txt
    python -m pytest -q
