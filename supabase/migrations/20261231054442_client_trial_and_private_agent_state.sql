alter table public.profiles
  add column if not exists approved_at timestamptz,
  add column if not exists approved_by uuid references auth.users(id) on delete set null,
  add column if not exists trial_started_at timestamptz,
  add column if not exists trial_ends_at timestamptz;

create table if not exists public.client_agent_state (
  user_id uuid primary key references auth.users(id) on delete cascade,
  chat_history jsonb not null default '[]'::jsonb check (jsonb_typeof(chat_history) = 'array'),
  memory jsonb not null default '[]'::jsonb check (jsonb_typeof(memory) = 'array'),
  tasks jsonb not null default '[]'::jsonb check (jsonb_typeof(tasks) = 'array'),
  workspace jsonb not null default '{}'::jsonb check (jsonb_typeof(workspace) = 'object'),
  versions jsonb not null default '[]'::jsonb check (jsonb_typeof(versions) = 'array'),
  stopped boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

alter table public.client_agent_state enable row level security;
create policy client_agent_state_select_own on public.client_agent_state for select to authenticated using ((select auth.uid()) = user_id);
create policy client_agent_state_insert_own on public.client_agent_state for insert to authenticated with check ((select auth.uid()) = user_id);
create policy client_agent_state_update_own on public.client_agent_state for update to authenticated using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);
create policy client_agent_state_delete_own on public.client_agent_state for delete to authenticated using ((select auth.uid()) = user_id);
grant select, insert, update, delete on public.client_agent_state to authenticated;
comment on table public.client_agent_state is 'Private per-client SHAKIBUL AI state. RLS restricts every row to its owning Supabase Auth user.';
comment on column public.profiles.trial_started_at is 'Set by an authorized administrator when client access is first activated; never client-editable.';
comment on column public.profiles.trial_ends_at is 'Server/admin controlled end timestamp for the approximately one-month free pilot.';