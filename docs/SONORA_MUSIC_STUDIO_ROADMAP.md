# SONORA AI Studio — Suno-class feature roadmap

This document defines an original SONORA implementation of comparable music-creation workflows. It is a product/engineering specification, not a claim that these features are already implemented. Do not copy Suno source code, proprietary models, branding, or pixel-identical screens.

## Product goal

Make SONORA a mobile-first AI music studio where a user can start from a text idea, lyrics, a voice memo, an audio upload, or an instrumental; generate a song; refine individual sections; manage versions; and export the result.

## Feature parity scope

### Create
- Simple mode: describe the song in natural language and generate.
- Advanced mode: separate lyrics and style fields; genre, mood, tempo/BPM, key, vocal type, language, instrumentation, structure, and instrumental-only controls.
- Prompt enhancement and lyric drafting/editing assistance.
- Negative styles / exclude list, creativity and style-adherence controls.
- Generate alternate takes and retain each version.
- Upload or record a user-owned voice memo, melody, loop, or reference audio with duration/format validation.

### Song editing
- Extend a song or create a new ending.
- Cover/remix a user-owned or appropriately licensed source while preserving selected musical elements.
- Add vocals to an instrumental and add instrumental backing to an acapella.
- Replace a selected section while keeping the rest of the track intact.
- Edit lyrics for a selected section and regenerate a new version.
- Crop, split, reorder, insert sections, fade in/out, and audition alternatives.
- Maintain non-destructive version history and allow rollback.

### Voice and style identity
- Save reusable user-created style profiles / personas.
- Voice profile creation only from the user's own voice or voices with documented consent and verification.
- Never offer impersonation of a third party without authorization.

### Stems and Studio
- Separate vocals, drums, bass, and other stems where the chosen model supports it.
- Timeline with aligned audio clips, track mute/solo, volume, pan, trim, fades, and section arrangement.
- Basic effects and mastering/export presets.
- Export full mix, selected range, and individual stems (WAV/MP3 where supported).

### Library and sharing
- Searchable song library, folders/playlists, favorites, tags, cover art, metadata, and version history.
- Download/share links with explicit visibility and rights controls.
- Clear generation status, retry handling, and usage/credit accounting.

## Proposed SONORA architecture

- Android app: native Create, Editor, Studio, Library, and Profile screens. Preserve the existing SONORA navigation and visual system; integrate features into it instead of replacing the launcher activity.
- API: authenticated job-based endpoints. Generation and stem separation are asynchronous jobs; clients poll or subscribe to status and retrieve signed result URLs.
- Storage: private object storage for uploads, generated mixes, stems, cover art, and project metadata. Use short-lived signed URLs.
- Database: users, projects, tracks, versions, sections, generation jobs, assets, voice/style profiles, playlists, and usage ledger.
- Workers: isolated inference workers for generation, continuation, section replacement, source separation, and audio post-processing.
- Provider adapters: keep model providers replaceable. Do not expose provider keys in the APK or client-side configuration.
- Rights/safety: store source ownership/consent metadata, model license metadata, and commercial-use eligibility per generated asset.

## Delivery sequence

1. **Foundation (first):** preserve original app UI; inspect and map its actual navigation; define API contracts, job status, project/version schema, secure uploads, and library persistence.
2. **Create MVP:** prompt + lyrics + style controls, asynchronous full-song generation, progress, alternate takes, playback, and saving to Library.
3. **Editing:** extend, cover/remix, lyric edits, section replacement, crop/split/fades, and non-destructive versioning.
4. **Studio:** stem separation, aligned timeline, track controls, and exports.
5. **Identity and collaboration:** consent-based voice profiles, style personas, playlists, sharing, and credits/billing.

## Current verified baseline and blockers

### Completed in the current branch

- ACE-Step 1.5 was selected as the first full-song provider candidate. Its official project repository is MIT-licensed; the model card describes commercial use, but checkpoint/dependency/data terms still need release review.
- Added an ACE-Step adapter using its documented asynchronous `/release_task`, `/query_result`, and `/v1/audio` API.
- Added SONORA job endpoints: `POST /api/music/jobs`, `GET /api/music/jobs/{job_id}`, and `GET /api/music/jobs/{job_id}/audio`.
- Enforced the app's 10–300 second song duration range and added lyrics, language, BPM, key, time signature, and instrumental request fields.
- Added automated API tests for provider configuration, job submission, duration validation, status/result mapping, and missing jobs.
- Added Android full-song client support: submit job, poll status, download and validate WAV, then save to the Android music library.
- Updated the original Android screen with lyrics, instrumental mode, a 10-second–5-minute song-length control, HTTPS backend URL setting, and full-song generation action. Existing video/project controls remain in the screen.
- Android CI successfully compiled the integrated full-song branch and uploaded a debug APK.

### Remaining blockers

- The ACE-Step model server has not been provisioned or connected. The adapter has not been tested against live model inference.
- The backend job registry is currently in process memory; jobs are lost on restart and not shared across multiple workers. Persistent database records and object storage are required before production.
- The backend needs public HTTPS deployment and server-side configuration of `SONORA_MUSIC_PROVIDER=ace_step`, `SONORA_ACE_STEP_URL`, and optionally `SONORA_ACE_STEP_API_KEY`.
- Backend test runs for the latest provider implementation are still being verified; do not mark the backend job API complete until CI is green.
- Android compilation does not prove that a live song can be generated or saved on a physical device.
- Video generation, stems, song editor, voice/persona, sharing/library sync, and lip sync remain unimplemented.
- The legacy MusicGen `facebook/musicgen-small` weights remain CC-BY-NC and are not the monetized full-song provider.

## Acceptance criteria

- Existing launcher screen, navigation, and video/project controls remain intact.
- The full-song job API passes automated tests and is connected to a deployed ACE-Step server.
- Generation is asynchronous, recoverable after app restart, and reports meaningful progress/errors.
- Android downloads the finished WAV and saves it to `Music/SONORA AI Studio`.
- A full 2–5 minute Hungarian lyric generation is verified against a live provider on a physical Android device.
- User assets are private by default and accessible only through authorized, expiring links.
- Song edits create new versions; the source track is never silently overwritten.
- All advertised capabilities have automated API tests and Android UI/integration tests.
- A feature is marked complete only after successful model/provider tests and an end-to-end Android device test.
