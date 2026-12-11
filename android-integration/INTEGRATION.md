# Android Music Engine integration

The original Android project is stored in `SONORA_Android.zip`. The build workflow extracts that project and preserves its existing `MainActivity.java`, layouts, navigation, and manifest declarations.

## Current safe integration state

- The workflow adds `MusicApiClient.java` as a helper class.
- It does **not** overwrite the original `MainActivity.java`.
- Before building, CI records the original activity's SHA-256 and verifies it is unchanged after adding the helper.
- CI also checks that the original launcher activity remains declared in the manifest.
- The API client requires an HTTPS backend URL and does not embed provider secrets in the APK.

## Not yet connected to the original interface

The previous integration attempt replaced the original activity with a standalone prototype screen. That was incorrect and has been removed from the build workflow. The helper is now staged without a user-facing entry point. The next integration step must add a Music Engine entry to the original SONORA navigation without replacing its existing screens; this requires a verified edit to the original UI source.

## Current engine limits

- Backend deployment to a public HTTPS host is not complete.
- The prototype supports at most 30 seconds per request.
- The default MusicGen model has non-commercial licensing restrictions; resolve licensing or choose a commercially suitable model before monetization.
- Video generation, voice generation, and lip sync are not yet integrated or verified.

A successful Android CI build proves compilation and preservation checks only. It does not prove that remote music generation works on a physical device.
