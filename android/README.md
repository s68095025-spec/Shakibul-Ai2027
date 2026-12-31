# SHAKIBUL AI — Android companion foundation

This is the first native Android project foundation for the SHAKIBUL AI web agent.

## Current scope
- Native Android launcher app.
- Opens the existing SHAKIBUL AI website.
- Provides a clear route to Android Accessibility Settings.
- Declares an AccessibilityService that the owner must enable manually.
- The service currently performs **no screen reading, tapping, typing, messaging, or remote commands**.

## Safety and next implementation steps
1. Add authenticated device pairing. Never embed the owner token or any provider API key in the APK.
2. Add an encrypted local credential store backed by Android Keystore.
3. Add a visible action-review screen. Require explicit confirmation before taps that submit forms, send messages, delete content, make purchases, or change account/security settings.
4. Add narrowly scoped screen inspection and gesture execution, with a persistent indicator while assistance is active.
5. Connect the Android companion to the same server-side task and memory APIs as the web agent.
6. Test on physical devices and verify Android accessibility policy requirements before distributing an APK.

## Build
Open the `android/` directory in Android Studio with JDK 17 and an installed Android SDK 35. The project uses Gradle Kotlin DSL. A Gradle wrapper and release signing configuration have not yet been added.

No API keys, owner tokens, or Supabase service credentials belong in this Android project.


## CI build
A GitHub Actions workflow builds a debug APK for pushes to this branch and stores it as the `shakibul-ai-android-debug` workflow artifact. This is a test build, not a signed release APK.

CI build setup now installs the current Android platform-tools package explicitly.
