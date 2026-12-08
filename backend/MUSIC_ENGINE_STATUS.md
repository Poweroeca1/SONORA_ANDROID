# ZORNG AI STUDIO — Music Engine integration status

## Implemented in this branch

- Backend API branding changed to ZORNG AI STUDIO.
- Added request-validation tests for the health endpoint and invalid generation requests.
- Added pytest and httpx test dependencies.
- Added a GitHub Actions workflow that installs backend requirements and runs the API validation tests on relevant pull requests and pushes.
- The API contract remains `GET /health` and `POST /api/music/generate`.
- Generated audio is returned as WAV.

## Not complete yet

- The Android generation screen is not connected to the backend.
- No public HTTPS backend has been deployed.
- No real model inference has been run or verified.
- The current MusicGen prototype is limited to 30 seconds per request.
- The default `facebook/musicgen-small` model has non-commercial licensing restrictions; it must not be used for a monetized release without resolving the license or replacing it with a commercially suitable model.
- The GitHub Actions workflow has been added, but its first run has not yet been confirmed successful.

## Backend test

From the `backend` directory:

```bash
pip install -r requirements.txt
pytest -q
```

These tests verify API input validation only. They do not prove that the model can load or generate audio.

## Required acceptance criteria before calling Music Engine complete

1. Confirm the GitHub Actions backend test job passes.
2. Deploy the API behind HTTPS on a host with sufficient RAM/compute.
3. Confirm `GET /health` from outside the host.
4. Run a real generation request and verify a playable WAV response.
5. Connect Android using a configurable HTTPS base URL; do not embed secrets in the APK.
6. Save the returned audio to Android storage and list it in the song library.
7. Verify the complete flow on a physical Android device.
