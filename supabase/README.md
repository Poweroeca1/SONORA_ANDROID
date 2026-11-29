# SONORA Music Engine – Supabase foundation

This folder contains the first database/storage foundation for the paid-ready Music Engine.

## Migration

Apply `migrations/20261129220000_sonora_music_engine.sql` in the Supabase SQL Editor only after reviewing it in the project's own environment.

It creates:

- `sonora_voice_profiles`: owner-controlled voice-profile metadata and consent state.
- `sonora_voice_profile_grants`: explicit, revocable grants allowing another account to use a voice profile for generation.
- `sonora_music_jobs`: user-owned music, lyrics, and voice-conversion job records.
- `sonora_credit_ledger`: server-managed credit entries; clients can read only their own entries.
- `sonora-private`: a private Storage bucket for owner-folder uploads and generated assets.

## Security boundaries

- The browser/Android client must never receive the Supabase service-role key or model-provider secrets.
- RLS lets a user read/manage their own voice-profile metadata and jobs.
- Voice-profile grants are visible to the profile owner and the currently authorized grantee. Revocation is controlled by the owner.
- The Storage bucket is private. Direct object access is limited to the owner's folder. Sharing a voice profile grants inference permission only; it does not expose the raw voice recording.
- Job status/result updates and credit-ledger writes are reserved for trusted server-side code using the service role.
- Consent fields are metadata, not proof by themselves. The product must show a clear consent statement and record the version accepted by the user.

## Important implementation gaps (not yet production-ready)

Before accepting payments or real voice samples, implement and test:

1. Authenticated backend endpoints and server-side ownership checks.
2. Signed, short-lived upload/download URLs; raw voice samples should not be publicly served.
3. Server-side validation that the selected voice profile belongs to the caller or has an active grant.
4. Revocation checks at generation time, not just when a profile is selected.
5. Credit reservation/debit/refund in a single transactional server-side operation with idempotency.
6. Rate limits, file type/size/duration checks, malware/content validation, retention/deletion workflows, audit logs, and abuse reporting.
7. Model/license review for commercial use, including weights and dependencies.
8. End-to-end tests for RLS, Storage policies, sharing, revocation, and user isolation.

## Current status

This is a schema foundation only. It does not deploy an inference server, train a voice model, connect the Android client, charge users, or prove rap/singing voice cloning works. Do not describe those features as working until tested end to end.
