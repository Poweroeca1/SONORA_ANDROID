-- SONORA AI Studio core data model for Supabase.
-- Apply with the Supabase SQL editor or the Supabase CLI.
create extension if not exists pgcrypto;

create or replace function public.set_updated_at()
returns trigger language plpgsql as $$
begin
  new.updated_at = timezone('utc', now());
  return new;
end;
$$;

create table if not exists public.sonora_projects (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null default 'Untitled project',
  description text not null default '',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.sonora_tracks (
  id uuid primary key default gen_random_uuid(),
  project_id uuid not null references public.sonora_projects(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null default 'Untitled track',
  status text not null default 'draft' check (status in ('draft','generating','ready','failed','archived')),
  duration_seconds integer check (duration_seconds between 1 and 300),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.sonora_track_versions (
  id uuid primary key default gen_random_uuid(),
  track_id uuid not null references public.sonora_tracks(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  version_number integer not null check (version_number > 0),
  asset_path text,
  prompt text not null default '',
  lyrics text not null default '',
  metadata jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now(),
  unique(track_id, version_number)
);

create table if not exists public.sonora_generation_jobs (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  project_id uuid references public.sonora_projects(id) on delete set null,
  track_id uuid references public.sonora_tracks(id) on delete set null,
  engine_id text not null,
  provider text,
  provider_job_id text,
  status text not null default 'queued' check (status in ('queued','processing','succeeded','failed','cancelled')),
  progress integer not null default 0 check (progress between 0 and 100),
  request_payload jsonb not null default '{}'::jsonb,
  result_payload jsonb not null default '{}'::jsonb,
  error_message text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.sonora_assets (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  project_id uuid references public.sonora_projects(id) on delete cascade,
  track_id uuid references public.sonora_tracks(id) on delete cascade,
  asset_type text not null check (asset_type in ('audio','video','image','stem','source','cover')),
  storage_path text not null,
  mime_type text,
  size_bytes bigint check (size_bytes is null or size_bytes >= 0),
  rights_metadata jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);

create table if not exists public.sonora_usage_ledger (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  job_id uuid references public.sonora_generation_jobs(id) on delete set null,
  units integer not null,
  reason text not null,
  created_at timestamptz not null default now()
);

create index if not exists sonora_projects_user_updated_idx on public.sonora_projects(user_id, updated_at desc);
create index if not exists sonora_tracks_user_created_idx on public.sonora_tracks(user_id, created_at desc);
create index if not exists sonora_jobs_user_created_idx on public.sonora_generation_jobs(user_id, created_at desc);
create index if not exists sonora_jobs_status_idx on public.sonora_generation_jobs(status, created_at);

do $$
declare table_name text;
begin
  foreach table_name in array array['sonora_projects','sonora_tracks','sonora_generation_jobs'] loop
    execute format('drop trigger if exists %I_set_updated_at on public.%I', table_name, table_name);
    execute format('create trigger %I_set_updated_at before update on public.%I for each row execute function public.set_updated_at()', table_name, table_name);
  end loop;
end;
$$;

alter table public.sonora_projects enable row level security;
alter table public.sonora_tracks enable row level security;
alter table public.sonora_track_versions enable row level security;
alter table public.sonora_generation_jobs enable row level security;
alter table public.sonora_assets enable row level security;
alter table public.sonora_usage_ledger enable row level security;

create policy "Users manage their own projects" on public.sonora_projects
  for all to authenticated using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);
create policy "Users manage their own tracks" on public.sonora_tracks
  for all to authenticated using ((select auth.uid()) = user_id) with check (
    (select auth.uid()) = user_id and exists (
      select 1 from public.sonora_projects p where p.id = project_id and p.user_id = (select auth.uid())
    )
  );
create policy "Users manage their own track versions" on public.sonora_track_versions
  for all to authenticated using ((select auth.uid()) = user_id) with check (
    (select auth.uid()) = user_id and exists (
      select 1 from public.sonora_tracks t where t.id = track_id and t.user_id = (select auth.uid())
    )
  );
create policy "Users manage their own generation jobs" on public.sonora_generation_jobs
  for all to authenticated using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);
create policy "Users manage their own assets" on public.sonora_assets
  for all to authenticated using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);
create policy "Users view their own usage ledger" on public.sonora_usage_ledger
  for select to authenticated using ((select auth.uid()) = user_id);
create policy "Service role writes usage ledger" on public.sonora_usage_ledger
  for insert to service_role with check (true);

grant usage on schema public to authenticated;
grant select, insert, update, delete on public.sonora_projects to authenticated;
grant select, insert, update, delete on public.sonora_tracks to authenticated;
grant select, insert, update, delete on public.sonora_track_versions to authenticated;
grant select, insert, update, delete on public.sonora_generation_jobs to authenticated;
grant select, insert, update, delete on public.sonora_assets to authenticated;
grant select on public.sonora_usage_ledger to authenticated;
grant insert on public.sonora_usage_ledger to service_role;
