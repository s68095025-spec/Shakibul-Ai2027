# SHAKIBUL AI — Personal AI Agent

Personal AI agent with a free-tier-only provider router.

## Run locally
1. Copy `.env.example` to `.env`.
2. Add server-side provider keys and enable only free tiers whose current terms you verified.
3. Run `npm start` (Node.js 20+; no third-party npm dependencies).

## Tests
Run `npm test`.

## Free-only provider policy
- Eligible providers: Groq (requires `GROQ_FREE_TIER_CONFIRMED=true`), OpenRouter free models (`openrouter/free` or model IDs ending in `:free`), and Gemini (requires `GEMINI_FREE_TIER_CONFIRMED=true` plus `GEMINI_FREE_MODEL`).
- Default order: Groq, OpenRouter, Gemini. Set `AI_PROVIDER_ORDER` to change it.
- On provider failure or quota exhaustion, the router tries the next eligible provider.
- If all eligible free providers fail or exhaust quota, the request stops. No paid fallback exists.
- Free quotas, model availability and terms can change. Verify current terms before enabling a provider.

Keep API keys on the server only. Never commit `.env`.

## Vercel
The API entry point is `api/[...path].js`. Configure server environment variables in Vercel and redeploy. Public Vercel deployments require `OWNER_TOKEN`.

## Current scope
The core includes dashboard, chat, browser speech voice mode, memory, workspace tools, tasks and audit log. Long-running background agents, native Android device control and advanced media generation are not included in this deployment.
