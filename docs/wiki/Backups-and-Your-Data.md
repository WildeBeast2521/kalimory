# Backups and your data

Your workouts live only on your phone. If the phone is lost or the app is removed, they are gone unless you have a backup. Make one regularly, and keep a copy somewhere other than the phone. Settings shows a reminder when you have history and no recent backup.

## Full backup (JSON)

Settings › Your data › Back up now asks where to save and writes a file with everything you recorded: exercises, groups, programs, intervals, To Dos, body weights and history. Settings shows when you last made one. Your settings are in it too, such as the theme, sounds and What I own, and restoring puts them back. The automatic backup folder is not: choose it again on a new phone. A backup made before settings were included leaves your current ones as they are.

A full backup also keeps warm-up marks and effort ratings, the muscles you chose for your own exercises, each exercise's share of body weight, each program's place in the rotation, and To Dos with several items. A backup made by version 1.5.0 can only be restored by 1.5.0 or later; older versions refuse it rather than lose data.

## Automatic backup

Settings › Your data › Full backup › Automatic backup is off until you turn it on. Choose a folder once; about once a day, when Android allows, the app saves a full backup there and checks it can be read back. It keeps the newest 7 files, named kalimory_auto_ and the time (UTC), and never touches other files in the folder, so your own backups stay. The screen shows the folder and tells you when it is gone or a backup failed; choose it again to continue. Turning it off releases the folder. The files are not encrypted, and a folder that another app syncs copies them wherever that app sends them. Restore one with Restore backup like any other full backup.

Settings › Your data › Full backup › Restore backup replaces all your data. After you pick the file, the app shows what it holds. The next step warns that your current data will be deleted and offers Backup & continue, which saves a copy of it first. Saving one first is recommended.

## CSV files

Settings › Your data › CSV files exports and imports groups, exercises and records, for use in a spreadsheet. CSV import recognises the type of file by itself and adds to your data; it skips what is already there and never replaces anything.

- **Groups, exercises and records.** Dates are written as 2026-10-08 and times as 07:30. An input template helps you prepare records to import. The records file also carries warm-up marks, effort ratings and, for a one-sided exercise, each side's own weight, assistance and distance, in optional last columns. The exercises file carries the muscles you chose for your own exercises. Older files import as before, and older app versions ignore the new columns.
- **Body weight.** The body weight list has its own CSV file (a date and kg). An openScale CSV export is read by its date and weight columns as kilograms, with a preview and an undo of the latest import.
- **Strong and Hevy.** Weights in kg or lb are read, and each set keeps its own start time. Exercises are matched by name and missing ones are created. Sets already in History are skipped, so importing a file twice adds nothing. Notes on sets and exercises are added to the workout's comment.
- **FitNotes.** The export has no time of day, so its sets are kept by day (stored at 00:00, marked as day-only) and a day is one workout.

## Share

Settings › Your data › Share saves your programs and exercises to a file you can send to someone else, and reads a file someone sent you.

## Recovery files

If the database ever cannot be opened, the app shows a recovery screen instead of starting empty. From there you can export the database files. To restore them later, use Restore from a recovery file on that screen or in Settings › Your data › Recovery file. A restore keeps your current data inside the app, in case you need it back.

## Moving to a new phone

1. On the old phone, make a full backup and copy the file to the new phone.
2. On the new phone, install the app and restore the backup.
