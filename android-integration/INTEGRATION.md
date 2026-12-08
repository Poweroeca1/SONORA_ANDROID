# Android Music Engine client integration

The repository's Android source is currently stored inside `SONORA_Android.zip`; the latest user-provided ZIP contains only an APK. This client is therefore supplied as a drop-in source file, but it has not yet been wired into the app's Activity or built as an APK.

## 1. Add the client

Copy `MusicApiClient.java` into the app's Java source package `com.sonora.studio`.

## 2. Add network permission

In `app/src/main/AndroidManifest.xml`, directly under the `<manifest>` element:

```xml
<uses-permission android:name="android.permission.INTERNET" />
```

Use a deployed HTTPS backend URL. Do not enable cleartext traffic in production.

## 3. Call the API

```java
MusicApiClient musicClient =
    new MusicApiClient("https://YOUR-DEPLOYED-HOST");

musicClient.generate(
    "Aggressive Hungarian trap beat, deep 808 bass, dark synths",
    15,
    "trap",
    "energetic",
    true,
    new MusicApiClient.Callback() {
        @Override public void onSuccess(byte[] wavAudio) {
            // Save wavAudio using MediaStore or app-specific storage,
            // then refresh the Finished Songs library.
        }

        @Override public void onError(String message) {
            // Show message in the UI.
        }
    }
);
```

Call `musicClient.shutdown()` when the owning screen/application lifecycle ends.

## 4. Important current limits

- API request duration: 1–30 seconds.
- The backend must be deployed and reachable via HTTPS.
- The model must successfully load and produce a WAV before the Android flow can be accepted.
- The default MusicGen model is not cleared for commercial use; resolve model licensing before monetization.
- No end-to-end Android test has been performed yet.

## 5. Acceptance test

A developer must integrate the client into the actual Activity, build/install the APK, generate a prompt from a physical Android device, play the resulting WAV, and confirm it appears in the saved-song library. Until then, this is integration code, not a completed feature.
