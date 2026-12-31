alter table public.client_agent_state add column if not exists audit jsonb not null default '[]'::jsonb check (jsonb_typeof(audit) = 'array');
