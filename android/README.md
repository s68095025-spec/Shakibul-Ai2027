# SHAKIBUL AI — Android companion

The Android companion connects to the existing SHAKIBUL AI server. It is not named JARVIS; JARVIS was only a capability reference.

## Included
- Bengali voice input and Bengali text-to-speech.
- Authenticated chat through the existing `/api/chat` endpoint.
- Reads server status from `/api/status`.
- Owner token is encrypted locally with an AES-GCM key held by Android Keystore.
- Optional, on-demand screen text reading. Screen text is not collected continuously and is sent to the AI only after the owner explicitly presses the send-screen button.
- No automated taps, typing, external messaging, purchases, deletions, or account changes.

## First-time setup
1. Deploy the SHAKIBUL AI server and configure `OWNER_TOKEN` and `OPENROUTER_API_KEY` as Vercel server environment variables.
2. Install the debug APK from the GitHub Actions artifact.
3. Open the app and paste the same `OWNER_TOKEN` configured in Vercel. The token is encrypted using Android Keystore and is never included in the APK.
4. Press **নিরাপদে টোকেন সংরক্ষণ ও সংযোগ পরীক্ষা**.
5. For screen reading, enable SHAKIBUL AI screen assistant in Android Accessibility Settings. Screen reading is on-demand only.

## Security
- No API provider key is stored in Android.
- The server still enforces `OWNER_TOKEN`.
- The owner token is stored encrypted on-device.
- Accessibility data remains local unless the owner explicitly chooses to send the snapshot to the AI.
- No high-impact action is automated. Sending, deleting, paying, or changing account/security settings still requires a separate explicit confirmation workflow and is not implemented here.

## Build
The GitHub Actions workflow builds a debug APK using JDK 17 and Android SDK 35. This is a debug build, not a Play Store-signed release.


## Explicit phone commands (new foundation)

- Say "Facebook খোলো", "Messenger খোলো", "WhatsApp খোলো", "YouTube খোলো", or "Chrome খোলো" to launch an installed app.
- Open the intended conversation yourself and tap its ordinary message input field.
- Say "টাইপ করো: [message]" to preview the exact text in a confirmation dialog.
- Only after pressing "টাইপ করো" will SHAKIBUL AI place the text in the currently focused editable field.
- It never presses Send, submits a form, or sends a message. Review and send manually yourself.
- Password fields and non-editable fields are rejected. The Accessibility service must be enabled by the device owner.

This is an initial safe action layer, not full autonomous navigation. Recipient selection, automatic conversation discovery, screen-coordinate tapping, and message sending are intentionally not included.
