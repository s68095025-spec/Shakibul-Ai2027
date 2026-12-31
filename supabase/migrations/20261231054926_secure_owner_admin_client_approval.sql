create schema if not exists private;
revoke all on schema private from public, anon, authenticated;
grant usage on schema private to authenticated;

create or replace function private.is_shakibul_admin()
returns boolean language sql stable security definer set search_path = ''
as $$ select exists (select 1 from public.profiles p where p.id = (select auth.uid()) and p.is_admin is true); $$;
revoke all on function private.is_shakibul_admin() from public, anon;
grant execute on function private.is_shakibul_admin() to authenticated;

drop policy if exists profiles_select_admin on public.profiles;
create policy profiles_select_admin on public.profiles for select to authenticated using ((select private.is_shakibul_admin()));
drop policy if exists profiles_update_admin on public.profiles;
create policy profiles_update_admin on public.profiles for update to authenticated using ((select private.is_shakibul_admin())) with check ((select private.is_shakibul_admin()));
grant select on public.profiles to authenticated;
grant update (access_status, approved_at, approved_by, trial_started_at, trial_ends_at) on public.profiles to authenticated;

drop policy if exists access_requests_select_admin on public.access_requests;
create policy access_requests_select_admin on public.access_requests for select to authenticated using ((select private.is_shakibul_admin()));
drop policy if exists access_requests_update_admin on public.access_requests;
create policy access_requests_update_admin on public.access_requests for update to authenticated using ((select private.is_shakibul_admin())) with check ((select private.is_shakibul_admin()));
grant select, update (status, reviewed_at, reviewed_by) on public.access_requests to authenticated;

create or replace function private.start_client_trial_on_approval()
returns trigger language plpgsql set search_path = ''
as $$ begin
  if new.access_status = 'active' and old.access_status is distinct from 'active' and new.trial_started_at is null then
    new.trial_started_at := now(); new.trial_ends_at := now() + interval '1 month';
    new.approved_at := coalesce(new.approved_at, now()); new.approved_by := coalesce(new.approved_by, (select auth.uid()));
  end if;
  new.updated_at := now(); return new;
end; $$;
revoke all on function private.start_client_trial_on_approval() from public, anon, authenticated;
drop trigger if exists profiles_start_trial_on_approval on public.profiles;
create trigger profiles_start_trial_on_approval before update of access_status on public.profiles for each row execute function private.start_client_trial_on_approval();
