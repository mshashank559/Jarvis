-- Dedicated personal JARVIS project; run once on a fresh database.
create schema if not exists extensions;
create extension if not exists vector with schema extensions;
create schema jarvis_private;
revoke all on schema jarvis_private from public,anon,authenticated;
grant usage on schema jarvis_private to authenticated;

-- Explicit owner enrollment: no self-registration can grant AI or memory access.
create table jarvis_private.allowed_users (
 owner_id uuid primary key references auth.users(id) on delete cascade,
 enrolled_at timestamptz not null default now()
);
alter table jarvis_private.allowed_users enable row level security;
revoke all on jarvis_private.allowed_users from public,anon,authenticated;
create function jarvis_private.is_allowed()
returns boolean language sql stable security definer set search_path='' as $$
 select auth.uid() is not null and exists (
   select 1 from jarvis_private.allowed_users a where a.owner_id=(select auth.uid())
 );
$$;
revoke all on function jarvis_private.is_allowed() from public,anon,authenticated;
grant execute on function jarvis_private.is_allowed() to authenticated;
create function public.jarvis_access()
returns boolean language sql stable security invoker set search_path='' as $$
 select jarvis_private.is_allowed();
$$;
revoke all on function public.jarvis_access() from public,anon,authenticated;
grant execute on function public.jarvis_access() to authenticated;

create table public.memories (
 id uuid primary key, owner_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
 content text not null check(char_length(content) between 1 and 2500),
 embedding extensions.vector(1024), created_at timestamptz not null default now(),
 updated_at timestamptz not null default now()
);
create index memory_owner_updated on public.memories(owner_id,updated_at desc);
create index memory_text on public.memories using gin(to_tsvector('simple',content));
create table public.skills (
 id uuid primary key, owner_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
 name text not null check(char_length(name) between 1 and 80),
 workflow jsonb not null check(jsonb_typeof(workflow)='array' and jsonb_array_length(workflow) between 1 and 5),
 approved boolean not null default false, updated_at timestamptz not null default now(),
 unique(owner_id,name)
);
alter table public.memories enable row level security;
alter table public.skills enable row level security;
create policy memory_own on public.memories for all to authenticated
 using ((select jarvis_private.is_allowed()) and owner_id=(select auth.uid()))
 with check ((select jarvis_private.is_allowed()) and owner_id=(select auth.uid()));
create policy skill_own on public.skills for all to authenticated
 using ((select jarvis_private.is_allowed()) and owner_id=(select auth.uid()))
 with check ((select jarvis_private.is_allowed()) and owner_id=(select auth.uid()));
revoke all on public.memories,public.skills from public,anon,authenticated;
grant select,insert,update,delete on public.memories,public.skills to authenticated;
create function public.match_memories(query_embedding extensions.vector(1024), match_count integer default 5)
returns table(id uuid,content text,similarity double precision)
language sql stable security invoker set search_path='' as $$
 select m.id,m.content,1-(m.embedding OPERATOR(extensions.<=>) query_embedding) as similarity
 from public.memories m
 where m.owner_id=(select auth.uid()) and m.embedding is not null
 order by m.embedding OPERATOR(extensions.<=>) query_embedding
 limit greatest(1,least(coalesce(match_count,5),20));
$$;
revoke all on function public.match_memories(extensions.vector,integer) from public,anon,authenticated;
grant execute on function public.match_memories(extensions.vector,integer) to authenticated;

create table jarvis_private.ai_usage (
 owner_id uuid primary key references auth.users(id) on delete cascade,
 window_start timestamptz not null,
 calls integer not null check(calls>=0)
);
alter table jarvis_private.ai_usage enable row level security;
revoke all on jarvis_private.ai_usage from public,anon,authenticated;
-- Security definer is confined to a private, non-API schema; it can only
-- increment the authenticated enrolled user's counter.
create function jarvis_private.consume_quota()
returns boolean language plpgsql security definer set search_path='' as $$
declare count_now integer;
begin
 if not jarvis_private.is_allowed() then return false; end if;
 insert into jarvis_private.ai_usage as u(owner_id,window_start,calls)
 values(auth.uid(),now(),1)
 on conflict(owner_id) do update set
 calls=case when u.window_start < now()-interval '1 minute' then 1 else least(u.calls+1,100000) end,
 window_start=case when u.window_start < now()-interval '1 minute' then now() else u.window_start end
 returning calls into count_now;
 return count_now<=12;
end $$;
revoke all on function jarvis_private.consume_quota() from public,anon,authenticated;
grant execute on function jarvis_private.consume_quota() to authenticated;
create function public.consume_jarvis_quota()
returns boolean language sql volatile security invoker set search_path='' as $$
 select jarvis_private.consume_quota();
$$;
revoke all on function public.consume_jarvis_quota() from public,anon,authenticated;
grant execute on function public.consume_jarvis_quota() to authenticated;
