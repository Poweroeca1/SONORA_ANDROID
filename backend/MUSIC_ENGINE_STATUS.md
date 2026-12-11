# SONORA AI Studio — Music Engine integration status

## Implemented in this branch

- Backend API branding and health endpoint use SONORA AI Studio.
- Added a separate asynchronous full-song job API: `POST /api/music/jobs`, `GET /api/music/jobs/{job_id}`, and `GET /api/music/jobs/{job_id}/audio`.
- Added an ACE-Step 1.5 provider adapter using its documented `/release_task`, `/query_result`, and `/v1/audio` flow.
- Full-song request validation enforces 10–300 seconds, with lyrics, vocal language, BPM, key, time signature, and instrumental mode.
- Added tests for provider configuration, job submission, duration validation, status/result mapping, and unknown job IDs.
- The legacy MusicGen short-clip endpoint remains for compatibility and is explicitly limited to 30 seconds.
- Moved the heavyweight MusicGen inference dependencies into optional `requirements-musicgen.txt`; the normal API install is lightweight.
- Android now has a full-song job client, status polling, WAV validation, song-length and lyrics controls, and local audio saving.
- CI builds the integrated original Android source and uploads the APK plus a source snapshot.

## Current limitations

- No ACE-Step GPU server has been provisioned or connected. The adapter has not yet been tested against live model inference.
- The job registry is currently in process memory. Jobs are lost on backend restart and are not shared across multiple workers. Persistent database records and object storage are required before production.
- The backend still needs public HTTPS deployment and secure server-side configuration of `SONORA_MUSIC_PROVIDER=ace_step`, `SONORA_ACE_STEP_URL`, and optionally `SONORA_ACE_STEP_API_KEY`.
- Android compile success does not prove a live song can be generated on a physical device.
- Video generation, stems, song editor, voice/persona, sharing/library sync, and lip sync remain unimplemented.
- ACE-Step's project repository is MIT-licensed and its official model card describes commercial use, but exact checkpoint, dependency, dataset, and generated-content terms must still be reviewed before monetization.
- The legacy MusicGen `facebook/musicgen-small` weights remain CC-BY-NC and are not the monetized full-song provider.

## Test commands

From the `backend` directory:

```bash
pip install -r requirements.txt
pytest -q
```

For the legacy MusicGen endpoint only:

```bash
pip install -r requirements-musicgen.txt
```

The automated tests validate the API contract with a simulated ACE-Step response. They do not prove that a live model has generated playable audio.

## Acceptance criteria before calling Music Engine complete

1. Backend test suite passes.
2. Android debug APK compiles with the full-song UI and client.
3. Deploy the SONORA API and ACE-Step 1.5 server on suitable GPU infrastructure.
4. Verify `GET /health` through public HTTPS.
5. Submit a 2–5 minute Hungarian lyric prompt to the live provider and verify a playable WAV.
6. Verify Android can poll the job, download the WAV, and save it into the device's music library.
7. Test the complete flow on a physical Android device.
8. Add persistent job metadata, durable object storage, authentication, rate limits, and usage controls before public release.
