# SONORA engine integration matrix

This is the implementation inventory, not a claim that every external model is deployed.

| Engine | Role | Current implementation | Runtime dependency |
|---|---|---|---|
| ACE-Step 1.5 | Full-song generation (10–300s) | API adapter and Android job client | GPU server and server-side URL/key |
| MusicGen | Short clips (1–30s) | Legacy prototype only | Optional model dependencies; non-commercial model terms |
| Video generation | Text/image-to-video | Planned adapter slot | Selected hosted or self-hosted video provider |
| Lyric-video renderer | Lyrics, scenes, audio, export | Planned | FFmpeg renderer and media storage |
| Stem separation | Vocals/drums/bass/other | Planned | Demucs-compatible inference worker and license review |
| Audio mastering | Loudness, EQ, limiter/export | Planned | Server-side DSP worker |
| Voice profiles | User-owned/consented voice workflows | Planned | Consent verification and licensed voice provider |
| Prompt/lyrics assistant | Prompt enhancement and lyric tools | App-side product feature planned | LLM provider configured server-side |
| Library/storage | Projects, tracks, versions, assets | Supabase schema migration added | Supabase project URL + publishable key; server-only service role |
| Authentication | User identity and per-user access | Supabase RLS schema foundation added | Supabase Auth integration |

## Configuration boundary

Provider URLs and private provider credentials belong only in the backend deployment environment. Never place service-role keys, model API keys, or other secrets in the Android APK or Git repository. The Supabase publishable key may be used by the Android client with Supabase Auth and RLS; the service-role key must remain server-side.

## Completion rule

An engine is only marked operational after its provider adapter, job lifecycle, persistence, error handling, API tests, Android connection where applicable, and a real provider run have passed. A catalog entry marked not_integrated is not usable yet.
