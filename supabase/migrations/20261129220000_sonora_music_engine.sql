-- SONORA Music Engine: secure Supabase foundation
-- Apply in Supabase SQL Editor. This migration stores metadata only; audio remains
-- in a private Storage bucket and inference credentials stay on the backend.

create extension if not exists pgcrypto;

create table if not exists public.sonora_voice_profiles (
  id uuid primary key default gen_random_uuid(),
  owner_id uuid not null references auth.users(id) on delete cascade,
  display_name text not null check (char_length(display_name) between 1 and 80),
  status text not null default 'draft'
    check (status in ('draft', 'processing', 'ready', 'disabled')),
  sample_object_path text,
  model_id text,
  consent_confirmed_at timestamptz,
  consent_text_version text,
  sharing_enabled boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint voice_profile_consent_required
    check (status = 'draft' or consent_confirmed_at is not null)
);

create table if not exists public.sonora_voice_profile_grants (
  id uuid primary key default gen_random_uuid(),
  voice_profile_id uuid not null references public.sonora_voice_profiles(id) on delete cascade,
  owner_id uuid not null references auth.users(id) on delete cascade,
  grantee_user_id uuid not null references auth.users(id) on delete cascade,
  permission text not null default 'use_for_generation'
    check (permission = 'use_for_generation'),
  created_at timestamptz not null default now(),
  revoked_at timestamptz,
  constraint no_self_voice_grant check (owner_id <> grantee_user_id),
  constraint unique_voice_profile_grantee unique (voice_profile_id, grantee_user_id)
);

create table if not exists public.sonora_music_jobs (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  job_type text not null
    check (job_type in ('music_generation', 'lyrics_generation', 'voice_conversion')),
  status text not null default 'queued'
    check (status in ('queued', 'running', 'succeeded', 'failed', 'cancelled')),
  request jsonb not null default '{}'::jsonb,
  result_object_path text,
  error_code text,
  created_at timestamptz not null default now(),
  started_at timestamptz,
  completed_at timestamptz
);

create table if not exists public.sonora_credit_ledger (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  amount integer not null check (amount <> 0),
  reason text not null
    check (reason in ('grant', 'purchase', 'generation_debit', 'refund', 'admin_adjustment')),
  reference_id uuid,
  idempotency_key text unique,
  created_at timestamptz not null default now()
);

create index if not exists idx_sonora_voice_owner
  on public.sonora_voice_profiles(owner_id);
create index if not exists idx_sonora_voice_grants_grantee
  on public.sonora_voice_profile_grants(grantee_user_id)
  where revoked_at is null;
create index if not exists idx_sonora_jobs_user_created
  on public.sonora_music_jobs(user_id, created_at desc);
create index if not exists idx_sonora_jobs_status_created
  on public.sonora_music_jobs(status, created_at);
create index if not exists idx_sonora_credits_user_created
  on public.sonora_credit_ledger(user_id, created_at desc);

alter table public.sonora_voice_profiles enable row level security;
alter table public.sonora_voice_profile_grants enable row level security;
alter table public.sonora_music_jobs enable row level security;
alter table public.sonora_credit_ledger enable row level security;

-- Voice profile metadata: owners can see/manage their own profiles.
drop policy if exists "voice profiles owner select" on public.sonora_voice_profiles;
create policy "voice profiles owner select"
  on public.sonora_voice_profiles for select
  to authenticated
  using (owner_id = auth.uid());

drop policy if exists "voice profiles owner insert" on public.sonora_voice_profiles;
create policy "voice profiles owner insert"
  on public.sonora_voice_profiles for insert
  to authenticated
  with check (owner_id = auth.uid());

drop policy if exists "voice profiles owner update" on public.sonora_voice_profiles;
create policy "voice profiles owner update"
  on public.sonora_voice_profiles for update
  to authenticated
  using (owner_id = auth.uid())
  with check (owner_id = auth.uid());

drop policy if exists "voice profiles owner delete" on public.sonora_voice_profiles;
create policy "voice profiles owner delete"
  on public.sonora_voice_profiles for delete
  to authenticated
  using (owner_id = auth.uid());

-- A grantee can see only the grant made to them while it remains active.
drop policy if exists "voice grants owner select" on public.sonora_voice_profile_grants;
create policy "voice grants owner select"
  on public.sonora_voice_profile_grants for select
  to authenticated
  using (owner_id = auth.uid());

drop policy if exists "voice grants grantee select" on public.sonora_voice_profile_grants;
create policy "voice grants grantee select"
  on public.sonora_voice_profile_grants for select
  to authenticated
  using (grantee_user_id = auth.uid() and revoked_at is null);

drop policy if exists "voice grants owner insert" on public.sonora_voice_profile_grants;
create policy "voice grants owner insert"
  on public.sonora_voice_profile_grants for insert
  to authenticated
  with check (
    owner_id = auth.uid()
    and exists (
      select 1 from public.sonora_voice_profiles p
      where p.id = voice_profile_id
        and p.owner_id = auth.uid()
        and p.sharing_enabled = true
        and p.consent_confirmed_at is not null
    )
  );

drop policy if exists "voice grants owner update" on public.sonora_voice_profile_grants;
create policy "voice grants owner update"
  on public.sonora_voice_profile_grants for update
  to authenticated
  using (owner_id = auth.uid())
  with check (owner_id = auth.uid());

drop policy if exists "voice grants owner delete" on public.sonora_voice_profile_grants;
create policy "voice grants owner delete"
  on public.sonora_voice_profile_grants for delete
  to authenticated
  using (owner_id = auth.uid());

-- Users can create and read their own job requests. Backend service role updates status/results.
drop policy if exists "music jobs owner select" on public.sonora_music_jobs;
create policy "music jobs owner select"
  on public.sonora_music_jobs for select
  to authenticated
  using (user_id = auth.uid());

drop policy if exists "music jobs owner insert" on public.sonora_music_jobs;
create policy "music jobs owner insert"
  on public.sonora_music_jobs for insert
  to authenticated
  with check (user_id = auth.uid());

-- Credit ledger is read-only to clients. Purchases/debits/refunds must be written server-side.
drop policy if exists "credit ledger owner select" on public.sonora_credit_ledger;
create policy "credit ledger owner select"
  on public.sonora_credit_ledger for select
  to authenticated
  using (user_id = auth.uid());

-- Private bucket for voice samples and generated audio.
insert into storage.buckets (id, name, public, file_size_limit)
values ('sonora-private', 'sonora-private', false, 52428800)
on conflict (id) do update set public = false;

drop policy if exists "sonora private owner read" on storage.objects;
create policy "sonora private owner read"
  on storage.objects for select
  to authenticated
  using (
    bucket_id = 'sonora-private'
    and (storage.foldername(name))[1] = auth.uid()::text
  );

drop policy if exists "sonora private owner upload" on storage.objects;
create policy "sonora private owner upload"
  on storage.objects for insert
  to authenticated
  with check (
    bucket_id = 'sonora-private'
    and (storage.foldername(name))[1] = auth.uid()::text
  );

drop policy if exists "sonora private owner update" on storage.objects;
create policy "sonora private owner update"
  on storage.objects for update
  to authenticated
  using (
    bucket_id = 'sonora-private'
    and (storage.foldername(name))[1] = auth.uid()::text
  )
  with check (
    bucket_id = 'sonora-private'
    and (storage.foldername(name))[1] = auth.uid()::text
  );

drop policy if exists "sonora private owner delete" on storage.objects;
create policy "sonora private owner delete"
  on storage.objects for delete
  to authenticated
  using (
    bucket_id = 'sonora-private'
    and (storage.foldername(name))[1] = auth.uid()::text
  );

-- IMPORTANT:
-- * Never put the Supabase service-role key or model-provider secrets in the browser/app.
-- * Voice samples must be processed server-side; sharing grants authorize inference only,
--   not direct download of the owner's raw recording.
-- * Add server-side validation, signed upload/download URLs, retention controls,
--   rate limits, billing checks and consent UI before production.
