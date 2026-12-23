# VEEHICEE AI PWA

The root directory contains an installable, offline-first web app.

## Current PWA capabilities
- Local task storage in this browser using localStorage.
- Basic local command classification and AM/PM date parsing.
- Voice capture where the browser supports the Web Speech API.
- Service-worker caching for the app shell.

## Important limitations
- Browser storage is local to this browser/profile and is not yet synchronized with the Android app or Python core.
- A service worker cannot guarantee exact background alarms after the browser is closed or the device is restarted.
- WhatsApp and Instagram actions are drafts/handoffs only; this PWA does not silently send or publish.
- No online AI provider is connected. Do not put provider secrets in this public repository.

## GitHub Pages
Enable Pages for the repository using the `main` branch and `/(root)` as the publishing source. Open the resulting HTTPS Pages URL in Chrome on Android, then use Chrome's menu and choose **Install app** or **Add to Home screen**. HTTPS is required for service workers.