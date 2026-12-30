# Backups and your data

**Your workouts live only on your phone.** If the phone is lost or the app is removed, they are gone unless you have a backup. Make one regularly, and keep a copy somewhere other than the phone. Settings shows a reminder when you have history and no recent backup.

**On this page:** [Full backup](#full-backup-json) · [Automatic backup](#automatic-backup) · [Restore](#restore-a-backup) · [Folder sync](#folder-sync) · [CSV and imports](#csv-files) · [Share](#share) · [Recovery files](#recovery-files) · [New phone](#moving-to-a-new-phone)

## Full backup (JSON)

**Settings › Your data › Back up now** asks where to save and writes one file. Settings shows when you last made one.

| In the file | Not in the file |
|:---|:---|
| Exercises, groups, programs, intervals, To Dos (including those with several items), body weights and history | The automatic backup folder: choose it again on a new phone |
| Warm-up marks and effort ratings | |
| Muscles you chose for your own exercises, and each exercise's share of body weight | |
| Each program's place in the rotation | |
| Your settings, such as theme, sounds and What I own | |

- A backup made before settings were included leaves your current settings as they are.
- A backup made by version 1.5.0 can only be restored by 1.5.0 or later. Older versions refuse it rather than lose data.

## Automatic backup

**Settings › Your data › Full backup › Automatic backup**, off until you turn it on.

1. Choose a folder once.
2. About once a day, when Android allows, the app saves a full backup there and checks it can be read back.

- It keeps the newest 7 files, named `kalimory_auto_` and the time (UTC).
- It never touches other files in the folder, so your own backups stay.
- The screen shows the folder, and tells you when it is gone or a backup failed. Choose it again to continue.
- Turning it off releases the folder.

The files are **not encrypted**, and a folder that another app syncs copies them wherever that app sends them.

## Restore a backup

**Settings › Your data › Full backup › Restore backup** works for manual and automatic backups.

**Restoring replaces all your data.**

1. Pick the file. The app shows what it holds.
2. The app warns that your current data will be deleted, and offers **Backup & continue**, which saves a copy of it first. Doing that is recommended.

## Folder sync

**Settings › Your data › Full backup › Folder sync** keeps the training on two or more devices the same, through a folder you choose.

Kalimory does not go online. Use an app such as Syncthing or Nextcloud to copy the folder between devices.

### Set it up

1. Turn it on and choose the folder. Finish or discard a saved workout first.
2. On the second device, do the same with the same folder. If both already have training data, Kalimory asks before combining them.

It checks the folder when you open the app and after you change something. **Check for changes** looks again.

### What travels

- What you train, add, edit or delete goes both ways.
- Training settings are shared, such as the weekly goal, rest and What I own. Language, theme and sounds stay on each device.

### When both devices change the same thing

The later change is kept, and Backup lists it for you to check.

### Staying safe

- Before synced changes replace anything, the app keeps a safety copy, listed under **Safety copies**.
- Restoring a safety copy or any backup turns sync off. Turn it on again to rejoin.
- A change that would delete something a saved workout needs waits until you finish or discard the workout.
- If you restore a backup made before you first turned sync on, change it and rejoin, an item can end up twice. Delete the copy you do not want.
- The files in the folder are **not encrypted**.

## CSV files

**Settings › Your data › CSV files** exports and imports data for use in a spreadsheet. Import recognises the type of file by itself. It adds to your data, skips what is already there and never replaces anything.

### Your own files

- **Groups, exercises and records.** Dates are written as 2026-10-08 and times as 07:30. An input template helps you prepare records to import.
  - The records file also carries warm-up marks, effort ratings and, for a one-sided exercise, each side's own weight, assistance and distance, in optional last columns.
  - The exercises file carries the muscles you chose for your own exercises.
  - Older files import as before, and older app versions ignore the new columns.
- **Body weight.** Its own CSV file (a date and kg).

### From other apps

| App | What happens |
|:---|:---|
| **Strong, Hevy** | Weights in kg or lb are read, and each set keeps its start time. Exercises are matched by name, and missing ones are created. Notes on sets and exercises are added to the workout's comment |
| **FitNotes** | The export has no time of day, so sets are kept by day (stored at 00:00, marked as day-only), and a day is one workout |
| **openScale** | Body weight: the date and weight columns are read as kilograms, with a preview and an undo of the latest import |

Sets already in History are skipped, so importing a file twice adds nothing.

## Share

**Settings › Your data › Share** saves your programs and exercises to a file you can send to someone else, and reads a file someone sent you.

## Recovery files

If the database ever cannot be opened, the app shows a recovery screen instead of starting empty.

- From there you can export the database files.
- To restore them later, use **Restore from a recovery file** on that screen, or **Settings › Your data › Recovery file**.
- A restore keeps your current data inside the app, in case you need it back.

## Moving to a new phone

1. On the old phone, make a full backup and copy the file to the new phone.
2. On the new phone, install the app and restore the backup.
