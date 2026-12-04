-- Add story_universe selection (Indian Cinema, Hollywood, Anime/Manga Legends, or Auto)
alter table public.user_preferences
  add column if not exists story_universe text not null default 'auto';

alter table public.debug_comic_runs
  add column if not exists story_universe text not null default 'auto';

create or replace function public.get_user_preferences_v2(p_session_token text)
returns table (
  spoken_language text,
  preferred_code_language text,
  story_format text,
  favorite_genre text,
  story_universe text,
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
    up.story_universe,
    up.display_name
  from public.user_preferences up
  where up.session_token = p_session_token
    and up.deleted_at is null
  limit 1;
end;
$$;

create or replace function public.upsert_user_preferences_v2(
  p_session_token text,
  p_spoken_language text,
  p_preferred_code_language text,
  p_story_format text,
  p_favorite_genre text,
  p_story_universe text,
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
    story_universe,
    display_name
  ) values (
    p_session_token,
    p_spoken_language,
    p_preferred_code_language,
    p_story_format,
    p_favorite_genre,
    coalesce(nullif(p_story_universe, ''), 'auto'),
    p_display_name
  )
  on conflict (session_token) do update set
    spoken_language = excluded.spoken_language,
    preferred_code_language = excluded.preferred_code_language,
    story_format = excluded.story_format,
    favorite_genre = excluded.favorite_genre,
    story_universe = excluded.story_universe,
    display_name = excluded.display_name,
    deleted_at = null;
end;
$$;

create or replace function public.save_comic_run_v2(
  p_id uuid,
  p_share_slug text,
  p_session_token text,
  p_source_language text,
  p_spoken_language text,
  p_story_format text,
  p_favorite_genre text,
  p_story_universe text,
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
    id, share_slug, session_token, source_language, spoken_language,
    story_format, favorite_genre, story_universe, code_snippet, error_type, severity,
    error_summary, fixed_code, logic_concept, comic_title, panels_json,
    diagnostics_json, ai_powered, latency_ms, is_public
  ) values (
    p_id, p_share_slug, p_session_token, p_source_language, p_spoken_language,
    p_story_format, p_favorite_genre, coalesce(nullif(p_story_universe, ''), 'auto'),
    p_code_snippet, p_error_type, p_severity, p_error_summary, p_fixed_code,
    p_logic_concept, p_comic_title, p_panels_json, coalesce(p_diagnostics_json, '[]'::jsonb),
    coalesce(p_ai_powered, false), greatest(coalesce(p_latency_ms, 0), 0), coalesce(p_is_public, true)
  );
end;
$$;

create or replace function public.get_public_comic_by_slug_v2(p_slug text)
returns table (
  id uuid,
  share_slug text,
  source_language text,
  spoken_language text,
  story_format text,
  favorite_genre text,
  story_universe text,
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
    d.id, d.share_slug, d.source_language, d.spoken_language,
    d.story_format, d.favorite_genre, d.story_universe, d.code_snippet, d.error_type,
    d.severity, d.error_summary, d.fixed_code, d.logic_concept, d.comic_title,
    d.panels_json, d.diagnostics_json, d.ai_powered, d.latency_ms, d.created_at
  from public.debug_comic_runs d
  where d.share_slug = p_slug
    and d.deleted_at is null
    and d.is_public = true
  limit 1;
end;
$$;

grant execute on function public.get_user_preferences_v2(text) to anon, authenticated, service_role;
grant execute on function public.upsert_user_preferences_v2(text, text, text, text, text, text, text) to anon, authenticated, service_role;
grant execute on function public.save_comic_run_v2(uuid, text, text, text, text, text, text, text, text, text, text, text, text, text, text, jsonb, jsonb, boolean, integer, boolean) to anon, authenticated, service_role;
grant execute on function public.get_public_comic_by_slug_v2(text) to anon, authenticated, service_role;
