# Android setup and permissions

## First launch
1. Install the debug APK on the Android phone.
2. Open VEEHICEE AI and grant microphone, image access, and notification permissions when requested.
3. Use **Precise alarms** to open Android's Alarms & reminders settings and allow VEEHICEE AI if you need close-to-exact timing. Otherwise Android may deliver an inexact alarm.
4. Use **Enable app control** to open Accessibility settings, then enable VEEHICEE AI. This is required only for the optional WhatsApp send automation.
5. In the app, leave **Allow scheduled messages to send automatically** off until you have tested a harmless message. Turning it on allows the one-shot accessibility action to tap Send for a scheduled WhatsApp message when the exact message is visible in the composer.
6. For Instagram, use Gallery Search to find an image and hand it to Instagram. Instagram retains the final publish step.

## Command examples
- `At 2 AM send WhatsApp message to +2348012345678 "Good morning"`
- `At 3 PM find gdudj.jpeg and share to Instagram`

The time parser currently understands a clock time with AM/PM and schedules the next occurrence in the phone's local timezone. Use the international phone number including country code. Put the exact WhatsApp message in quotation marks.

## Android limitations
- The phone must be powered on. Battery optimization, vendor task-killers, force-stop, revoked permissions, or reboot conditions can affect delivery.
- Android may require notification and Alarms & reminders permissions.
- A scheduled alarm first creates a notification. Tap it to hand the task to WhatsApp or Instagram; Android restricts apps from unexpectedly launching other apps over the user's screen.
- WhatsApp UI automation is version-sensitive. Automatic sending is opt-in, one-shot, checks for the exact message in the editable composer, and expires after two minutes.
- Instagram sharing opens the Instagram workflow; the final publish action must be completed in Instagram. This app does not bypass Instagram login or platform controls.
- Voice recognition availability and language quality depend on the speech service installed on the phone.
