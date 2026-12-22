# VEEHICEE AI

Personal Android automation assistant with voice and text commands, local task scheduling, and a hybrid Python + Android architecture.

## Stage 1 status
This commit establishes the Android application shell, Python command engine, local SQLite task persistence, and build workflow. Cross-app Accessibility automation, exact-alarm scheduling, WhatsApp, Instagram, and online AI adapters are planned for later stages and are not yet enabled.

## Architecture
- Android app: Kotlin, Jetpack Compose, Android SDK
- Python engine: Chaquopy bridge for command parsing and task planning
- Persistence: SQLite via Android Room in later milestones; Stage 1 uses a simple Python SQLite task store in the app-private files directory
- Voice: Android SpeechRecognizer and TextToSpeech
- Scheduling: Android WorkManager foundation in a later milestone
- AI: hybrid design; local deterministic command handling first, optional online model adapter later

## Build
Open the `android/` directory in Android Studio with JDK 17 and Android SDK installed. Allow Gradle sync, then run the `app` configuration on an Android device or emulator (min SDK 26).

## Current limitations
Stage 1 does not yet control other apps or send messages/posts. It stores task drafts locally and interprets a small set of commands. Android permissions and user-visible safeguards will be added before cross-app actions are implemented.

## Security
Never commit API keys, passwords, personal messages, or private media. Online AI providers must be configured explicitly in a future stage; no provider key is required for Stage 1.