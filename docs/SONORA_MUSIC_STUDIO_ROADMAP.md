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

- The existing backend currently exposes only `GET /health` and synchronous `POST /api/music/generate`.
- Its current MusicGen prototype caps requests at 30 seconds; it is not a full-song Suno-class engine.
- The model is loaded lazily and real model inference has not been verified on a deployed service.
- The default `facebook/musicgen-small` model has non-commercial licensing restrictions; it is not suitable for a freemium commercial product without resolving rights or choosing a suitable alternative.
- No section editor, continuation, covers, voice profiles, stem separation, timeline studio, persistent cloud library, or sharing workflow is currently verified.
- The Android CI workflow now preserves the original `MainActivity.java` and adds only the API helper. The helper is not yet connected to a visible original-UI navigation entry.
- A green Android build proves compilation and the preservation check only. It does not prove remote generation or physical-device behavior.

## Acceptance criteria

- Existing launcher screen, navigation, and layouts remain intact.
- Each new screen is reachable from the original app navigation and follows its existing design system.
- Generation is asynchronous, recoverable after app restart, and reports meaningful progress/errors.
- User assets are private by default and accessible only through authorized, expiring links.
- Song edits create new versions; the source track is never silently overwritten.
- All advertised capabilities have automated API tests and Android UI/integration tests.
- A feature is marked complete only after successful model/provider tests and an end-to-end Android device test.
