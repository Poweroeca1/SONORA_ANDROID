# Android Music Engine integration

The original Android project is stored in `SONORA_Android.zip`. CI extracts it and applies the maintained integration patch to the actual `com.sonora.studio` package.

## Current integration

- `MusicJobApiClient.java` submits full-song jobs, polls their status, downloads the finished WAV, and validates the audio header.
- `MainActivity.java` retains the existing music/video project controls and adds lyrics input, a 10-second–5-minute song-length control, instrumental mode, an HTTPS backend URL field, and a full-song generation action.
- Generated WAV files are saved into the Android MediaStore under `Music/SONORA AI Studio` on Android 10+, or the app-specific Music folder on Android 8–9.
- The backend URL is stored locally as a preference. No ACE-Step provider API key is embedded in the APK.
- CI checks that the original video section and project-preparation action remain present, then compiles the patched project and uploads an APK artifact plus a source snapshot.

## Backend requirements

The Android app needs a deployed SONORA backend reachable through public HTTPS. The backend must be configured with `SONORA_MUSIC_PROVIDER=ace_step` and `SONORA_ACE_STEP_URL`; the ACE-Step server and model weights run separately on suitable GPU infrastructure. If the ACE-Step server requires authentication, configure `SONORA_ACE_STEP_API_KEY` on the backend only.

## Current limits

- No live ACE-Step server has been provisioned or connected yet, so live song generation has not been end-to-end tested.
- Backend job metadata is currently in process memory; durable database and object storage are required before production.
- The legacy MusicGen clip endpoint remains separate and limited to 30 seconds.
- Video generation, voice/persona features, stem editing, and lip sync are not yet integrated or verified.

A successful Android CI build proves source integration and compilation only. It does not prove that remote music generation works on a physical device.
