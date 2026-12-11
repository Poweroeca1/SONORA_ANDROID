# SONORA AI Studio

SONORA is a native Android music and lyric-video studio. The planned experience includes:
- Music prompt composer with server-side generation
- Local audio/image import and saved projects
- Lyric-video timeline with text overlays and scene ordering
- Video export capped at 300 seconds (5 minutes)
- Multilingual interface and a dark, premium music-studio design

## Current status (honest)

- The original native Android project is packaged in `SONORA_Android.zip`.
- A FastAPI music-backend prototype is in `backend/`. It exposes `GET /health` and `POST /api/music/generate`, using Hugging Face Transformers MusicGen by default.
- An Android Music Engine integration patch is present in `android-integration/`; it sends generation requests to a configurable HTTPS API, saves WAV files, and lists saved tracks. The patch still needs a successful current build and physical-device verification. No public backend has been deployed or end-to-end tested.
- The backend currently generates short clips (up to 30 seconds per request); it does not yet create a complete five-minute song or video.
- A server with sufficient memory is required; a GPU is strongly recommended. Free hosting may sleep or lack the required resources.

## Backend prototype

See [backend/README.md](backend/README.md). On a suitable server:

```bash
cd backend
python -m venv .venv
# Activate the environment, then:
pip install -r requirements.txt
uvicorn main:app --host 0.0.0.0 --port 8000
```

Check `/health` and `/docs` on the server before connecting Android. Do not put API keys in the APK or commit secrets to GitHub.

## Model and licensing

The default model is `facebook/musicgen-small`. Its model-card and CC-BY-NC terms must be reviewed before commercial use. Check the exact license of any model before distributing or monetizing SONORA. Suno and Renderforest are proprietary services; this project does not include their private APIs.

## Next milestones

1. Verify backend dependency installation and the health endpoint on an actual host.
2. Pass the current Android integration build and verify the app on a physical Android device.
3. Deploy the API behind HTTPS and verify a real WAV generation response.
4. Build the lyric-video timeline and export flow, enforcing a 300-second maximum.
5. Test the complete flow on a physical Android device before calling it complete.

SONORA can be open source, but hosted inference has real compute costs. Unlimited cloud generation cannot be promised for free.
