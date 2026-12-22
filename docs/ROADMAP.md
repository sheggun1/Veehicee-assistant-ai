# VEEHICEE AI roadmap

## Implemented in the current development branch
- Android app shell using Kotlin and Jetpack Compose.
- Embedded Python command engine and local SQLite task storage.
- Text command input and Android speech recognition.
- AM/PM next-occurrence parser using the phone's local timezone.
- Android AlarmManager scheduling, inexact fallback, and reboot restoration.
- Task-due notification handoff.
- MediaStore Gallery filename search and Instagram share handoff.
- Optional, one-shot WhatsApp accessibility send with an explicit in-app switch and message-match guard.
- GitHub Actions workflow for Python unit tests and debug APK artifact generation.

## Remaining before a stable release
1. Verify and fix the first successful Android CI build on GitHub Actions.
2. Test on the target Samsung Android phone and correct OEM battery/background restrictions.
3. Add saved contacts, message templates, task editing/cancellation, repeat schedules, and date-specific scheduling.
4. Add a dedicated permissions/setup status page and accessibility service health indicator.
5. Add richer task parser and safe ambiguity handling.
6. Connect the hybrid AI planner to a user-configured Veehicee AI Core endpoint or another explicitly selected provider. No provider key is bundled.
7. Improve Instagram media handoff and test supported share targets across Instagram versions. Final publish remains in Instagram.
8. Add audit history, failure/retry reporting, export/backup, and release signing.

## Platform boundaries
Android restricts background launches and exact alarms. Scheduled actions currently surface a notification which the user taps to open the target app. WhatsApp auto-send is experimental and requires Accessibility permission. Instagram's final publish action remains user-controlled.
