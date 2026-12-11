# Android Music Engine integration

The original Android project is stored in `SONORA_Android.zip`. Its source has been inspected directly from the repository. The integration patch is kept in this directory and the Android CI workflow overlays it onto the extracted project before building.

## Implemented in the integration patch

- Replaces the old placeholder music-generation notice with a real API call through `MusicApiClient`.
- Adds a configurable HTTPS backend URL field; no server URL or secret is hard-coded into the APK.
- Adds 15- and 30-second generation choices, matching the current backend prototype limit.
- Sends the prompt and selected genre to `POST /api/music/generate`.
- Validates the returned WAV response in the API client.
- Saves generated WAV audio to the Android music library on Android 10+, or app-specific Music storage on Android 8–9.
- Adds in-app playback for generated or selected audio.
- Adds a local SONORA song library that lists generated WAV files and plays a selected track.
- Updates the visible app branding to SONORA AI Studio in the build overlay.

## Build and verification

The workflow `.github/workflows/android-music-engine-build.yml` extracts the original project, overlays `patches/MainActivity.java` and `MusicApiClient.java`, updates the app label, and builds a debug APK.

A successful CI build and a physical-device generation test are still required before calling the Android integration complete.

## Current limitations

- The backend has not yet been deployed to a public HTTPS host, so the app's server URL field must be configured after deployment.
- The prototype generates at most 30 seconds per request.
- The default MusicGen model has non-commercial licensing restrictions; resolve licensing or choose a commercially suitable model before monetization.
- Video generation, voice generation, and lip sync remain out of scope until Music Engine is verified.
