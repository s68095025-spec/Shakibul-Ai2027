# SHAKIBUL AI — Client Pilot and Future Billing Policy

## Current phase: free client pilot

- Prepare SHAKIBUL AI for an initial group of client users.
- Target pilot duration: approximately one month.
- Keep subscription checkout, paid plans, invoices, and payment collection disabled.
- Do not request, store, or process client payment details during the pilot.
- Gather user feedback and reliability reports before planning monetization.
- The current app does not yet have verified multi-user trial enforcement. Do not advertise an automatic one-month account timer until authentication, account ownership, and server-side trial enforcement are implemented and tested.

## Future phase: optional company-configured plans

Only after the owner explicitly approves the next phase:
- Add configurable packages, prices, and billing periods.
- Allow approved companies/service providers to configure their own payment options.
- Potential payment methods may include bKash, Nagad, and international cards, subject to provider availability and compliance.
- Keep tenant isolation, payment reconciliation, refunds/cancellations, audit logs, and admin permissions in the design.
- Keep billing behind a server-side feature flag until the complete payment flow has been tested.

## Permanent AI cost policy

- Use only verified free-tier AI APIs/models.
- Never use paid AI models or paid fallbacks.
- Never use Anthropic/Claude for this project.
- If free quotas are exhausted, switch only to another verified free provider; otherwise pause and explain.

## Important separation

Customer subscriptions in a future phase do not authorize spending on AI APIs. The AI provider policy remains free-only unless the owner explicitly changes it in a later decision.

## Release gates

Before opening the pilot to clients:
1. Implement real user authentication and per-user data isolation.
2. Replace ephemeral Vercel /tmp storage for memory/tasks/history with persistent storage.
3. Add secure owner/admin controls and device pairing.
4. Test AI quota handling, provider failover, STOP, audit, and error recovery.
5. Verify backups, privacy, abuse controls, and mobile/browser compatibility.
6. Do not deploy to production until the tested release is approved.


## Implemented client data foundation

- Supabase Auth user IDs are the ownership key for client data.
- `public.client_agent_state` stores each client's chat history, memory, tasks, workspace, versions, stop state, and audit log in a single row per user.
- Row Level Security is enabled. Authenticated users can only read, insert, update, or delete their own row.
- `profiles` now has administrator-controlled approval and free-trial timestamps. A trial starts when an administrator activates the account; the application checks the server-side `trial_ends_at` value.
- New accounts default to `pending`. Client access is not granted until an administrator approves the account.
- Billing remains disabled. No payment data or payment gateway is collected in this phase.

## API security foundation

- Client API requests must carry a Supabase Auth access token. The server verifies it against the Supabase Auth `/auth/v1/user` endpoint before using the user ID.
- Client data reads/writes use the same user's JWT with the Supabase Data API, so RLS remains in force. No service-role key is used in the client path.
- The existing owner token remains a separate owner-only path. It is not a shared client password.
- Client signup and password login are proxied through server-side routes. The browser/mobile app must never receive a Supabase service-role/secret key or an AI provider key.

## Remaining before client launch

- Add the sign-up/sign-in UI and session refresh/sign-out handling to the website and Android app.
- Create the first owner-admin profile using a verified account; do not allow users to set `is_admin` themselves.
- Build the owner approval/trial management screen and activate the first approved client.
- Run authenticated integration tests with two separate test accounts to prove that one client cannot access another client's state.
- Configure Supabase Auth email confirmation and exact redirect URLs before inviting external clients.
- Do not deploy this branch to Production until these tests pass.


## First owner-admin bootstrap

After the owner creates and confirms their own account through the client sign-up screen, the project owner must promote that exact verified account once from the Supabase SQL Editor. Do not allow a user to set `is_admin` from the browser. Replace the email placeholder with the owner's verified sign-in email:

```sql
update public.profiles p
set is_admin = true,
    access_status = 'active',
    approved_at = coalesce(p.approved_at, now())
from auth.users u
where p.id = u.id
  and lower(u.email) = lower('OWNER_EMAIL');
```

The database trigger starts the one-month trial when a pending profile is activated. Admin accounts are exempt from trial expiry. After this one-time bootstrap, the owner can approve/block clients and extend expired trials from the in-app Client Admin panel.

## Current safety boundary

The client sign-in and admin panel are implemented on the isolated development branch only. They are not available on the live Production URL until a tested Preview deployment is reviewed and explicitly promoted. Two-account isolation testing is still required before external client invitations.


## First owner-admin bootstrap

After the owner creates and confirms their own account through the client sign-up screen, the project owner must promote that exact verified account once from the Supabase SQL Editor. Do not allow a user to set `is_admin` from the browser. Replace the email placeholder with the owner's verified sign-in email:

```sql
update public.profiles p
set is_admin = true,
    access_status = 'active',
    approved_at = coalesce(p.approved_at, now())
from auth.users u
where p.id = u.id
  and lower(u.email) = lower('OWNER_EMAIL');
```

The database trigger starts the one-month trial when a pending profile is activated. Admin accounts are exempt from trial expiry. After this one-time bootstrap, the owner can approve/block clients and extend expired trials from the in-app Client Admin panel.

## Current safety boundary

The client sign-in and admin panel are implemented on the isolated development branch only. They are not available on the live Production URL until a tested Preview deployment is reviewed and explicitly promoted. Two-account isolation testing is still required before external client invitations.


## Access-request permissions

The client access-request table grants authenticated users insert permission only for `user_id` and `message`. The database policy forces the new request to remain `pending` and prevents clients from setting review or approval fields. Only administrators can review requests.
