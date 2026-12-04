-- Security hardening migration for CodeComic Studio
-- 1. Stores diagnostics_json alongside comic runs so shared comics preserve full diagnostics.
-- 2. Moves backend request verification into a non-exposed private schema (`private.is_backend_verified()`)
--    and locks all direct anon/authenticated PostgREST access behind that server-only check + zero hard deletes.
-- 3. Routes queries/mutations through SECURITY INVOKER RPCs (with session_token hashed in Java via SHA-256).

alter table public.debug_comic_runs
  add column if not exists diagnostics_json jsonb not null default '[]'::jsonb;

create schema if not exists private;
revoke all on schema private from public;
grant usage on schema private to anon, authenticated, service_role;

create table if not exists private.app_secrets (
  name text primary key,
  value text not null,
  updated_at timestamptz not null default now()
);
revoke all on table private.app_secrets from public, anon, authenticated;

create or replace function private.is_backend_verified()
returns boolean
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  v_expected text;
  v_provided text;
begin
  select value into v_expected
  from private.app_secrets
  where name = 'backend_rpc_secret'
  limit 1;

  if v_expected is null or length(v_expected) = 0 then
    return false;
  end if;

  v_provided := coalesce(
    (nullif(current_setting('request.headers', true), '')::jsonb ->> 'x-backend-secret'),
    ''
  );
  return v_provided = v_expected;
end;
$$;

grant execute on function private.is_backend_verified() to anon, authenticated, service_role;

-- Update RLS policies so direct anon PostgREST callers without the server secret cannot read/write rows,
-- and soft-deletes (deleted_at = now()) succeed without RLS 42501 conflicts.
alter policy "Read own session or user preferences" on public.user_preferences
  using ((select private.is_backend_verified()));
alter policy "Insert own session preferences" on public.user_preferences
  with check ((select private.is_backend_verified()));
alter policy "Update own session preferences" on public.user_preferences
  using ((select private.is_backend_verified()))
  with check ((select private.is_backend_verified()));

alter policy "Read own or public shared comic runs" on public.debug_comic_runs
  using ((select private.is_backend_verified()));
alter policy "Insert own session comic run" on public.debug_comic_runs
  with check ((select private.is_backend_verified()));
alter policy "Update own session comic run" on public.debug_comic_runs
  using ((select private.is_backend_verified()))
  with check ((select private.is_backend_verified()));
alter policy "Delete own session comic run" on public.debug_comic_runs
  using (false);

create or replace function public.check_service_health()
returns boolean
language sql
security invoker
set search_path = ''
as $$
  select (select private.is_backend_verified());
$$;

create or replace function public.get_user_preferences(p_session_token text)
returns table (
  spoken_language text,
  preferred_code_language text,
  story_format text,
  favorite_genre text,
  display_name text
)
language plpgsql
security invoker
set search_path = ''
as $$
begin
  if not (select private.is_backend_verified()) then
    raise exception 'Unauthorized backend RPC call' using errcode = '42501';
  end if;
  return query
  select
    up.spoken_language,
    up.preferred_code_language,
    up.story_format,
    up.favorite_genre,
    up.display_name
  from public.user_preferences up
  where up.session_token = p_session_token
    and up.deleted_at is null
  limit 1;
end;
$$;

create or replace function public.upsert_user_preferences(
  p_session_token text,
  p_spoken_language text,
  p_preferred_code_language text,
  p_story_format text,
  p_favorite_genre text,
  p_display_name text
)
returns void
language plpgsql
security invoker
set search_path = ''
as $$
begin
  if not (select private.is_backend_verified()) then
    raise exception 'Unauthorized backend RPC call' using errcode = '42501';
  end if;
  insert into public.user_preferences (
    session_token,
    spoken_language,
    preferred_code_language,
    story_format,
    favorite_genre,
    display_name
  ) values (
    p_session_token,
    p_spoken_language,
    p_preferred_code_language,
    p_story_format,
    p_favorite_genre,
    p_display_name
  )
  on conflict (session_token) do update set
    spoken_language = excluded.spoken_language,
    preferred_code_language = excluded.preferred_code_language,
    story_format = excluded.story_format,
    favorite_genre = excluded.favorite_genre,
    display_name = excluded.display_name,
    deleted_at = null;
end;
$$;

create or replace function public.save_comic_run(
  p_id uuid,
  p_share_slug text,
  p_session_token text,
  p_source_language text,
  p_spoken_language text,
  p_story_format text,
  p_favorite_genre text,
  p_code_snippet text,
  p_error_type text,
  p_severity text,
  p_error_summary text,
  p_fixed_code text,
  p_logic_concept text,
  p_comic_title text,
  p_panels_json jsonb,
  p_diagnostics_json jsonb,
  p_ai_powered boolean,
  p_latency_ms integer,
  p_is_public boolean
)
returns void
language plpgsql
security invoker
set search_path = ''
as $$
begin
  if not (select private.is_backend_verified()) then
    raise exception 'Unauthorized backend RPC call' using errcode = '42501';
  end if;
  insert into public.debug_comic_runs (
    id,
    share_slug,
    session_token,
    source_language,
    spoken_language,
    story_format,
    favorite_genre,
    code_snippet,
    error_type,
    severity,
    error_summary,
    fixed_code,
    logic_concept,
    comic_title,
    panels_json,
    diagnostics_json,
    ai_powered,
    latency_ms,
    is_public
  ) values (
    p_id,
    p_share_slug,
    p_session_token,
    p_source_language,
    p_spoken_language,
    p_story_format,
    p_favorite_genre,
    p_code_snippet,
    p_error_type,
    p_severity,
    p_error_summary,
    p_fixed_code,
    p_logic_concept,
    p_comic_title,
    p_panels_json,
    coalesce(p_diagnostics_json, '[]'::jsonb),
    coalesce(p_ai_powered, false),
    greatest(coalesce(p_latency_ms, 0), 0),
    coalesce(p_is_public, true)
  );
end;
$$;

create or replace function public.list_comic_history(
  p_session_token text,
  p_limit integer default 12
)
returns table (
  id uuid,
  share_slug text,
  source_language text,
  spoken_language text,
  story_format text,
  favorite_genre text,
  error_type text,
  severity text,
  comic_title text,
  error_summary text,
  ai_powered boolean,
  latency_ms integer,
  created_at timestamptz
)
language plpgsql
security invoker
set search_path = ''
as $$
declare
  v_limit integer := least(greatest(coalesce(p_limit, 12), 1), 30);
begin
  if not (select private.is_backend_verified()) then
    raise exception 'Unauthorized backend RPC call' using errcode = '42501';
  end if;
  if p_session_token is null or char_length(p_session_token) < 16 then
    return;
  end if;

  return query
  select
    d.id,
    d.share_slug,
    d.source_language,
    d.spoken_language,
    d.story_format,
    d.favorite_genre,
    d.error_type,
    d.severity,
    d.comic_title,
    d.error_summary,
    d.ai_powered,
    d.latency_ms,
    d.created_at
  from public.debug_comic_runs d
  where d.session_token = p_session_token
    and d.deleted_at is null
  order by d.created_at desc
  limit v_limit;
end;
$$;

create or replace function public.get_public_comic_by_slug(p_slug text)
returns table (
  id uuid,
  share_slug text,
  source_language text,
  spoken_language text,
  story_format text,
  favorite_genre text,
  code_snippet text,
  error_type text,
  severity text,
  error_summary text,
  fixed_code text,
  logic_concept text,
  comic_title text,
  panels_json jsonb,
  diagnostics_json jsonb,
  ai_powered boolean,
  latency_ms integer,
  created_at timestamptz
)
language plpgsql
security invoker
set search_path = ''
as $$
begin
  if not (select private.is_backend_verified()) then
    raise exception 'Unauthorized backend RPC call' using errcode = '42501';
  end if;
  return query
  select
    d.id,
    d.share_slug,
    d.source_language,
    d.spoken_language,
    d.story_format,
    d.favorite_genre,
    d.code_snippet,
    d.error_type,
    d.severity,
    d.error_summary,
    d.fixed_code,
    d.logic_concept,
    d.comic_title,
    d.panels_json,
    d.diagnostics_json,
    d.ai_powered,
    d.latency_ms,
    d.created_at
  from public.debug_comic_runs d
  where d.share_slug = p_slug
    and d.deleted_at is null
    and d.is_public = true
  limit 1;
end;
$$;

create or replace function public.soft_delete_comic_run(
  p_id uuid,
  p_session_token text
)
returns boolean
language plpgsql
security invoker
set search_path = ''
as $$
declare
  v_updated integer := 0;
begin
  if not (select private.is_backend_verified()) then
    raise exception 'Unauthorized backend RPC call' using errcode = '42501';
  end if;
  if p_id is null or p_session_token is null or char_length(p_session_token) < 16 then
    return false;
  end if;

  update public.debug_comic_runs d
  set deleted_at = now()
  where d.id = p_id
    and d.session_token = p_session_token
    and d.deleted_at is null;

  get diagnostics v_updated = row_count;
  return v_updated > 0;
end;
$$;

grant execute on function public.check_service_health() to anon, authenticated, service_role;
grant execute on function public.get_user_preferences(text) to anon, authenticated, service_role;
grant execute on function public.upsert_user_preferences(text, text, text, text, text, text) to anon, authenticated, service_role;
grant execute on function public.save_comic_run(uuid, text, text, text, text, text, text, text, text, text, text, text, text, text, jsonb, jsonb, boolean, integer, boolean) to anon, authenticated, service_role;
grant execute on function public.list_comic_history(text, integer) to anon, authenticated, service_role;
grant execute on function public.get_public_comic_by_slug(text) to anon, authenticated, service_role;
grant execute on function public.soft_delete_comic_run(uuid, text) to anon, authenticated, service_role;
