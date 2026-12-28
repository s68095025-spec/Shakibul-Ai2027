# SHAKIBUL AI — Personal AI Agent (v0.1, Phases 1–4 core)
Created by Shakibul Hasan Shuvo. English interface, no login screen.

## Run
```
cp .env.example .env     # add GOOGLE_GEMINI_API_KEY
npm start                # http://127.0.0.1:3000
npm test                 # sandbox, SSRF, memory-secret and versioning tests
```
Requires Node 20+. No npm dependencies.

## What works now
- Dashboard, AI Chat, Voice Mode (browser speech services), Memory Center, Settings
- Agent loop with tools: fetch_url, list_files, read_file, write_file (auto-backup), remember
- Safety: 8-step hard limit, emergency STOP, workspace sandbox, private-IP blocking,
  web content treated as untrusted, credentials refused by memory, audit log, API key server-side only
- PWA: manifest, icons, offline shell (API is never cached)

## Not built yet (shown as "soon" in the UI)
Multi-agent orchestration, code editor, document/media intelligence, automation scheduler,
GitHub integration, OpenAI/Gemini providers, confirmation flow for external actions,
biometric lock. No APK has been built.

## Install on Android
Host over HTTPS (or use `HOST=0.0.0.0` on a trusted LAN behind OWNER_TOKEN), open in Chrome,
menu → "Install app". For a real APK later: PWABuilder or Bubblewrap against your HTTPS URL.
