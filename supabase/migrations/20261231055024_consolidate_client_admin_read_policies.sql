drop policy if exists profiles_select_admin on public.profiles;
drop policy if exists profiles_select_own on public.profiles;
create policy profiles_select_own_or_admin on public.profiles for select to authenticated using ((select auth.uid()) = id or (select private.is_shakibul_admin()));
drop policy if exists access_requests_select_admin on public.access_requests;
drop policy if exists access_requests_select_own on public.access_requests;
create policy access_requests_select_own_or_admin on public.access_requests for select to authenticated using ((select auth.uid()) = user_id or (select private.is_shakibul_admin()));
