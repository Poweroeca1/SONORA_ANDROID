# SONORA AI Studio — Music Engine integration status

## Implemented in this branch

- Backend API branding changed to SONORA AI Studio.
- Added request-validation tests for the health endpoint and invalid generation requests.
- Added a GitHub Actions workflow for backend API validation tests; the run completed successfully.
- Added an Android integration patch that connects the music-generation button to the API client.
- Added a configurable HTTPS backend URL field and 15/30-second generation choices.
- Added WAV file saving, playback, and a local saved-track library in the Android app integration patch.
- Added an Android CI workflow that extracts the original `SONORA_Android.zip`, overlays the patch, and attempts a debug APK build.
- The API contract remains `GET /health` and `POST /api/music/generate`.

## Not complete yet

- A previous Android build passed; a later run failed while Maven Central returned HTTP 429 (rate limiting) during dependency resolution. The latest SONORA-branded build is running.
- No public HTTPS backend has been deployed.
- No real model inference has been run or verified.
- The current MusicGen prototype is limited to 30 seconds per request.
- The default `facebook/musicgen-small` model has non-commercial licensing restrictions; it must not be used for a monetized release without resolving the license or replacing it with a commercially suitable model.
- No physical Android device end-to-end test has been performed.

## Backend test

From the `backend` directory:

```bash
pip install -r requirements.txt
pytest -q
```

These tests verify API input validation only. They do not prove that the model can load or generate audio.

## Required acceptance criteria before calling Music Engine complete

1. Confirm the Android debug APK builds successfully in CI.
2. Deploy the API behind HTTPS on a host with sufficient RAM/compute.
3. Confirm `GET /health` from outside the host.
4. Run a real generation request and verify a playable WAV response.
5. Connect Android using the configurable HTTPS base URL; do not embed secrets in the APK.
6. Save the returned audio to Android storage and list it in the song library.
7. Verify the complete flow on a physical Android device.
