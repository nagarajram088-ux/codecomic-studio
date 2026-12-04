-- CodeComic Studio initial Supabase PostgreSQL schema
-- Enforces UUID primary keys, composite indexes, soft deletes, and strict RLS.

create extension if not exists pgcrypto with schema extensions;

create or replace function public.set_updated_at()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  new.updated_at = now();
  return new;
end;
$$;

create table if not exists public.user_preferences (
  id uuid primary key default gen_random_uuid(),
  session_token text not null check (char_length(session_token) >= 16 and char_length(session_token) <= 128),
  user_id uuid references auth.users(id) on delete set null,
  spoken_language text not null default 'en' check (spoken_language in ('en', 'hi', 'ja', 'ta', 'te', 'es', 'fr', 'de')),
  preferred_code_language text not null default 'auto' check (preferred_code_language in ('auto', 'java', 'python', 'javascript', 'typescript', 'cpp', 'c', 'go', 'rust', 'sql')),
  story_format text not null default 'anime_manga' check (story_format in ('anime_manga', 'movie_comic')),
  favorite_genre text not null default 'shonen_battle' check (favorite_genre in ('shonen_battle', 'cyberpunk_scifi', 'detective_noir', 'fantasy_quest', 'space_opera', 'slice_of_life')),
  display_name text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  deleted_at timestamptz,
  constraint user_preferences_session_unique unique (session_token)
);

create index if not exists idx_user_preferences_user_id
  on public.user_preferences (user_id)
  where deleted_at is null;

drop trigger if exists trg_user_preferences_updated_at on public.user_preferences;
create trigger trg_user_preferences_updated_at
  before update on public.user_preferences
  for each row execute function public.set_updated_at();

create table if not exists public.debug_comic_runs (
  id uuid primary key default gen_random_uuid(),
  share_slug text not null unique check (char_length(share_slug) between 6 and 48),
  session_token text not null check (char_length(session_token) >= 16 and char_length(session_token) <= 128),
  user_id uuid references auth.users(id) on delete set null,
  source_language text not null,
  spoken_language text not null,
  story_format text not null check (story_format in ('anime_manga', 'movie_comic')),
  favorite_genre text not null,
  code_snippet text not null check (char_length(code_snippet) <= 25000),
  error_type text not null,
  severity text not null check (severity in ('COMPILE_ERROR', 'RUNTIME_RISK', 'LOGIC_BUG', 'CLEAN')),
  error_summary text not null,
  fixed_code text not null,
  logic_concept text not null,
  comic_title text not null,
  panels_json jsonb not null,
  ai_powered boolean not null default false,
  latency_ms integer not null default 0 check (latency_ms >= 0),
  is_public boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  deleted_at timestamptz
);

create index if not exists idx_debug_comic_runs_session_created
  on public.debug_comic_runs (session_token, created_at desc)
  where deleted_at is null;

create index if not exists idx_debug_comic_runs_public_created
  on public.debug_comic_runs (is_public, created_at desc)
  where deleted_at is null;

create index if not exists idx_debug_comic_runs_user_created
  on public.debug_comic_runs (user_id, created_at desc)
  where deleted_at is null;

drop trigger if exists trg_debug_comic_runs_updated_at on public.debug_comic_runs;
create trigger trg_debug_comic_runs_updated_at
  before update on public.debug_comic_runs
  for each row execute function public.set_updated_at();

-- Helper function to read scoped session header safely
create or replace function public.current_session_token()
returns text
language sql
stable
set search_path = ''
as $$
  select nullif(
    coalesce(
      (nullif(current_setting('request.headers', true), '')::jsonb ->> 'x-session-token'),
      ''
    ),
    ''
  );
$$;

alter table public.user_preferences enable row level security;
alter table public.debug_comic_runs enable row level security;

-- RLS policies for user_preferences
create policy "Read own session or user preferences"
  on public.user_preferences
  for select
  to anon, authenticated
  using (
    deleted_at is null
    and (
      session_token = public.current_session_token()
      or ((select auth.uid()) is not null and user_id = (select auth.uid()))
    )
  );

create policy "Insert own session preferences"
  on public.user_preferences
  for insert
  to anon, authenticated
  with check (
    session_token = public.current_session_token()
    and (user_id is null or user_id = (select auth.uid()))
  );

create policy "Update own session preferences"
  on public.user_preferences
  for update
  to anon, authenticated
  using (
    deleted_at is null
    and (
      session_token = public.current_session_token()
      or ((select auth.uid()) is not null and user_id = (select auth.uid()))
    )
  )
  with check (
    session_token = public.current_session_token()
    and (user_id is null or user_id = (select auth.uid()))
  );

-- RLS policies for debug_comic_runs
create policy "Read own or public shared comic runs"
  on public.debug_comic_runs
  for select
  to anon, authenticated
  using (
    deleted_at is null
    and (
      is_public = true
      or session_token = public.current_session_token()
      or ((select auth.uid()) is not null and user_id = (select auth.uid()))
    )
  );

create policy "Insert own session comic run"
  on public.debug_comic_runs
  for insert
  to anon, authenticated
  with check (
    session_token = public.current_session_token()
    and (user_id is null or user_id = (select auth.uid()))
  );

create policy "Update own session comic run"
  on public.debug_comic_runs
  for update
  to anon, authenticated
  using (
    deleted_at is null
    and (
      session_token = public.current_session_token()
      or ((select auth.uid()) is not null and user_id = (select auth.uid()))
    )
  )
  with check (
    session_token = public.current_session_token()
    and (user_id is null or user_id = (select auth.uid()))
  );

create policy "Delete own session comic run"
  on public.debug_comic_runs
  for delete
  to anon, authenticated
  using (
    session_token = public.current_session_token()
    or ((select auth.uid()) is not null and user_id = (select auth.uid()))
  );
