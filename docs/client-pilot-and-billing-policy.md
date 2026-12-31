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
