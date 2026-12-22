# Security and user control

- All task drafts are stored in the app-private SQLite database.
- No WhatsApp message or image is uploaded to VEEHICEE AI servers by the Stage 1/2 implementation.
- Microphone and Gallery permissions are requested by Android at runtime.
- Accessibility access is optional and must be enabled by the user in Android Settings.
- Automatic WhatsApp sending is off by default and must be explicitly enabled in the app.
- The accessibility service only attempts a one-shot send for the pending scheduled message when the matching text is visible in an editable field. It clears the pending action before clicking and expires it after two minutes.
- Instagram's final publishing step remains user-controlled.
- Never put API keys, passwords, contact exports, or private photos in this public repository.
