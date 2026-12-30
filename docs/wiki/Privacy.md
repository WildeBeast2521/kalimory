# Privacy

**The app has no internet permission. It cannot send anything anywhere.**

There is no account, no ads, no analytics and no automatic crash reporting. After a crash, a report stays on the phone and the app offers to share it. Nothing is sent unless you choose to.

## When data leaves the app

Your data stays in the app's own storage. It leaves the phone only through:

- files and share sheets you start: a backup, a CSV or shared file, a printed or saved program, a crash report you choose to share;
- the folders you choose, if you turn on automatic backups or folder sync;
- Android's device backup (below).

### Things handled by other apps

- **Spoken cues**, if on, hand a short line such as "Rest, 1 minute" to your phone's text-to-speech engine. It never contains an exercise name or any other data of yours, and the app only chooses voices that work offline. The engine is a separate app, so what it does with the text is up to that app.
- **Printing a program** hands it to your phone's print service. A printer plug-in may send it over the network. Save as PDF keeps it on the phone.
- **Android's own device backup** is allowed. If you turned on backup in your phone's settings, Android may include the app's data in it, under your Google account. This is Android's feature, not the app's.

The home-screen widget and the Quick Settings tile add no permission and keep what they show on the phone.

## Permissions

| Permission | Why |
|:---|:---|
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `WAKE_LOCK` | Keep workout timers running when the screen is off |
| `FLASHLIGHT` | Blinks the camera light with the workout's sounds, if you turn on Flash with sounds |
| `VIBRATE` | A short vibration with the last countdown beeps and when a set is complete |
| `RECEIVE_BOOT_COMPLETED` | Restarts the daily automatic backup after the phone restarts. Does nothing unless you turned automatic backups on |
| `POST_NOTIFICATIONS` | Shows the running timer. Android asks when your first workout opens, and the app works without it |

## When you report a problem

Please do not attach your backups or screenshots of your history to an issue. Describe the problem, or make up a small example.
