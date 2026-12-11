# SONORA AI Studio — music backend

The backend now has two separate generation paths:

- `GET /health` — reports API status, selected provider, and whether ACE-Step is configured.
- `POST /api/music/jobs` — creates a full-song generation job through an ACE-Step 1.5 server.
- `GET /api/music/jobs/{job_id}` — polls job status and returns result metadata when complete.
- `GET /api/music/jobs/{job_id}/audio` — securely proxies the completed audio file from the configured ACE-Step server.
- `POST /api/music/generate` — retained legacy MusicGen short-clip prototype (maximum 30 seconds).

## ACE-Step 1.5 provider setup

Run ACE-Step 1.5 on a separate GPU-capable server using its official installation and API instructions:
https://github.com/ACE-Music/ACE-Step-1.5

The ACE-Step API uses `POST /release_task`, `POST /query_result`, and `GET /v1/audio`. SONORA wraps that asynchronous provider API in its own job endpoints.

Configure the SONORA backend process with:

```bash
export SONORA_MUSIC_PROVIDER=ace_step
export SONORA_ACE_STEP_URL=https://your-ace-step-host.example
export SONORA_ACE_STEP_API_KEY=your-server-api-key
```

The API key is optional only when the ACE-Step server has authentication disabled. Keep it on the backend; never place it in the Android app or commit it to GitHub. Put the backend behind HTTPS before connecting a mobile client.

Example full-song request:

```json
{
  "prompt": "Hungarian trap with an aggressive reggaeton chorus",
  "lyrics": "[Verse 1]\\n...",
  "duration_seconds": 180,
  "vocal_language": "hu",
  "bpm": 100,
  "instrumental": false
}
```

The allowed SONORA job duration is 10–300 seconds. ACE-Step's documented API supports 10–600 seconds, but SONORA intentionally enforces the app's five-minute product limit. The request returns HTTP 202 and a job ID; poll the returned status URL until the status is `succeeded` or `failed`.

## Legacy MusicGen prototype

`POST /api/music/generate` remains available for compatibility, but it is a separate 1–30 second prototype. Its default `facebook/musicgen-small` weights are CC-BY-NC and must not be used for commercial generation without resolving the applicable license.

## Current implementation limits

- Job records are currently held in process memory. A backend restart loses in-flight and completed job metadata; persistent database/storage is a required next step before production.
- The ACE-Step model itself is not bundled or hosted by this repository. A separately provisioned ACE-Step server with model weights and sufficient GPU resources is required.
- The provider adapter and API tests do not prove that a live ACE-Step model has generated an audio file. A real server-to-server inference test is still outstanding.
- The Android UI is not yet wired to these full-song job endpoints.
- The project code's MIT license does not automatically override model-weight, dataset, dependency, or generated-content terms. Review the exact model checkpoint and dependency licenses before monetizing output.

## Local development

```bash
cd backend
python -m venv .venv
# Activate the environment, then:
pip install -r requirements.txt
python -m pytest -q
uvicorn main:app --host 0.0.0.0 --port 8000
```

Open `/docs` on the server for the interactive API reference. GPU-backed inference is performed by the separate ACE-Step service, not by this lightweight SONORA API process.
