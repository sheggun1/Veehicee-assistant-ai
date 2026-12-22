# Stage 1 — Foundation

## Included
- Kotlin + Jetpack Compose Android launcher screen.
- Python 3.11 embedded with Chaquopy.
- Text command entry and Android speech recognition.
- Python command interpretation.
- SQLite task draft persistence in app-private storage.
- Task list displayed in the dashboard.

## Not included yet
- Executing scheduled jobs in the background.
- Accessibility service or UI automation.
- Sending WhatsApp messages.
- Instagram publishing or Gallery file selection.
- Cloud AI provider integration.

Stage 1 deliberately saves requested actions as drafts rather than executing them.

## Build prerequisites
- Android Studio with Android SDK Platform 35.
- JDK 17.
- Gradle compatible with Android Gradle Plugin 8.7.3.
- Internet access for initial dependency resolution.

Open the android folder in Android Studio and sync Gradle. Run the app configuration on an Android 8.0+ device or emulator. Grant microphone permission to use voice input.

Tasks are stored in the app-private files directory as veehicee_tasks.db. Clearing app data or uninstalling the app removes this local database.
