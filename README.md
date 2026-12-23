# VEEHICEE AI

Personal Android assistant with voice and text commands, a Python command engine, local task storage, Android alarms, Gallery search, and app handoff workflows.

## Current implementation (v0.2.0)
- Kotlin + Jetpack Compose Android app.
- Embedded Python 3.11 via Chaquopy.
- Voice input using Android SpeechRecognizer.
- Natural-language local task classification and SQLite persistence.
- AM/PM scheduling using Android AlarmManager, with inexact fallback when exact-alarm access is not granted.
- Alarm restoration after device reboot.
- Notification handoff to WhatsApp or Instagram.
- Gallery filename search using MediaStore.
- Instagram image share handoff.
- Optional one-shot WhatsApp send through Android Accessibility Service, off by default.
- GitHub Actions workflow for debug APK builds and Python tests.

## Build
Open the `android/` directory in Android Studio with JDK 17 and Android SDK Platform 35 installed. Sync Gradle and run the `app` configuration on a device or emulator. The project targets Android 8.0+ and includes ARM64 support for modern phones.

The GitHub Actions workflow is at `.github/workflows/android-build.yml`. A successful run publishes the debug APK as an artifact.

## Example commands
- `At 2 AM send WhatsApp message to +2348012345678 "Good morning"`
- `At 3 PM find gdudj.jpeg and share to Instagram`

## Important limitations
- The alarm notification must be tapped before Android opens the target app. Android background-launch restrictions prevent a reliable promise of fully unattended app launching.
- WhatsApp automatic send is experimental, optional, and depends on Accessibility permission and the current WhatsApp UI.
- Instagram share opens the Instagram workflow; final publishing remains in Instagram.
- The hybrid AI provider adapter is not connected yet. Stage 2 uses the local Python planner and requires no API key.
- This version is a development build, not a Play Store release.

See [Android setup](docs/ANDROID_SETUP.md), [security](docs/SECURITY.md), and [roadmap](docs/ROADMAP.md).


## Offline-first PWA

The repository root contains the installable web app:
- Offline shell cached by the service worker.
- Local task storage with edit, completion, and deletion.
- A saved-notes workspace with copy and delete controls; notes remain on the current device.
- Local job runner for opening websites, web searches, copying text, and saving notes.
- WhatsApp and email commands open prepared drafts for the user to review and send; they are not silently sent.
- Sensitive actions such as payments and public publishing require explicit approval and remain blocked until a secure integration is connected.
- Gallery and Instagram actions are clearly marked as requiring Android handoff; unsupported actions are never reported as completed.
- Optional browser notifications while the PWA is open; browsers do not guarantee alarms after the app is closed.
- Online conversational AI is not connected in the PWA yet.
- Scheduled PWA jobs currently produce reminders; the browser cannot guarantee unattended execution while the app is closed. The Android app is the path for deeper phone-level automation.

### Publish with GitHub Pages
The `.github/workflows/pages.yml` workflow deploys the root PWA to GitHub Pages. In repository Settings → Pages, select **GitHub Actions** as the build and deployment source if it is not already selected. After the first successful Pages deployment, open the Pages URL and use Chrome's **Add to Home screen / Install app** option.


## Native Android job execution (Stage 3)

The Android app routes immediate commands through `AndroidJobRunner`:
- Open HTTP/HTTPS links and web searches in the browser.
- Copy supplied text to the Android clipboard.
- Save notes locally on the phone.
- Hand WhatsApp message drafts and Instagram image shares to their respective apps.
- Scheduled supported jobs are handed off when the user taps the Android task notification.
- Sensitive payment, purchase, deletion, and public-publishing requests are blocked; no such action is silently carried out.

WhatsApp automatic sending remains opt-in through the in-app switch and Android Accessibility settings. It is experimental and depends on WhatsApp's UI; keep it off if messages should always be reviewed. Instagram publishing remains inside Instagram. Android background execution is subject to OS battery and alarm restrictions.

Build and install the latest Android APK from the repository's GitHub Actions **Android Build** workflow after it completes. This source update is not an installed update.
