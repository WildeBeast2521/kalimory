# Storage and backup

How Kalimory keeps data and moves it in and out, for anyone changing code that touches it. The user-facing
version is the wiki page "Backups and your data". Nothing here sends data anywhere: there is no network access,
and every file moves through the Storage Access Framework or a share sheet that the person starts, or into the folders the person chose for automatic backups and folder sync.

## What is stored

- **The database (Room).** Exercises, groups, programs, interval routines, to-dos and workout history. History is
  kept in two places: the original per-set records, and the newer workout model (sessions, exercises and sets).
  Both are read together, so a person sees one history. Migrations only add; they never drop a row, and a
  committed schema file is never edited.
- **Settings** live in SharedPreferences, not in the database. A full or automatic backup carries them
  (`BackupSettings`), and restoring applies the ones the file holds. What belongs to one phone stays out: the
  backup folder and dates, one-time prompts, dismissals, unfinished workouts and widget contents. A recovery file
  holds only the database.
- **The widget** keeps its own copy of the To Do names and the rotation in SharedPreferences, so it never opens the database.
- **Crash reports** are kept on the phone and offered for sharing on the next launch. They are left out of
  Android's own backup and are never sent automatically.

## Files that go in and out

| File | Written by | Read by | What it does on import |
| --- | --- | --- | --- |
| Full backup (JSON) | Settings › Your data › Back up now › Export data | Restore backup | Replaces **all** current data, after a preview and a warning that offers to save a backup of what is there first |
| Automatic backup (JSON, `kalimory_auto_<UTC time>.json`) | a daily background job, off until Settings › Your data › Automatic backup is turned on | Restore backup | The same file and rules as a Full backup. It is written into the folder the person chose, read back and parsed before it counts, and only the newest 7 `kalimory_auto_` files are kept; other files in the folder are never touched. Not encrypted. A failed or lost folder is shown on the screen, and the job needs the boot permission to come back after a restart |
| CSV (groups, exercises, records, body weight) | CSV files | CSV files | Adds to the data and skips what is already there; never replaces |
| Strong, Hevy or FitNotes CSV | the other app | CSV files › CSV import (detected by itself) | Adds workouts; exercises are matched by name and created if missing; set and exercise notes join the workout comment; sets already in history are skipped; FitNotes sets are stored at 00:00 and marked day-only |
| Shared file (groups, exercises, programs, interval programs) | Share | Share | Adds what it holds, after checking its format version; a file from a newer format is refused |
| Recovery file (a zip of the database) | the recovery screen | the recovery screen, or Full backup | Restores the raw database, but only once the unpacked copy opens, passes SQLite's integrity check and has a supported version; the current files are moved aside to a `before-restore` folder, never deleted |
| Program sheet | Program menu › Print or save as PDF | none | Goes to Android's print service; nothing is stored |

The records CSV has one row per set (valueRight, valueLeft and one weight, assistance and distance). Its last five columns are optional on import: warmUp, effortLeft, and weightLeftG, assistanceLeftG, distanceLeftCm, the left side's own values for a one-sided set. An empty cell means the same as the right side, 0 means the left side had none, a set done on the left alone has an empty valueRight, and a file without the columns reads as before.

The body weight list is a date and a weight in grams, one entry per date, with an import marker so an import can be undone as a whole (never entries typed, edited or restored). The body weight CSV is `date,weightKg`; the importer also reads openScale's export by its `DATE`, `TIME` and `WEIGHT` columns, as kilograms, ISO dates only. An exercise's share of body weight (whole percent, 1 to 100) is the exercises CSV's last optional column and a shared exercise's optional field; the weights themselves are never shared.

The JSON backup has a version number. The current version is `BackupService.CURRENT_VERSION`; the oldest the
app still reads is `MIN_VERSION`. A backup that carries data an older app version cannot hold (for example
warm-up marks and effort ratings) is refused by that older version rather than silently losing the data.

## Folder sync

Off until the person turns it on and picks a folder. Kalimory only reads and writes files in it; whatever
moves the folder between devices (Nextcloud, Syncthing, a cable) is another app's job.

- **Files.** Each device writes only its own `kalimory_sync_<device>_<number>.json` and keeps its newest 3.
  A file is a full backup with a `sync` header: format, device, number, time, what it has seen, a hash of the
  body, and what was deleted or renamed. A damaged or half-copied file is skipped; a newer format pauses sync
  until the app is updated.
- **Merge** (`SyncMerge.kt`). Three-way, against the version both devices had last. A change on one side wins
  over no change; when both changed the same field, the later one is kept and the item is listed in Backup.
  Items used by something new on the other side are brought back instead of deleted.
- **Ids.** Before a device first writes to the folder, its rows are renumbered into a range of its own, so
  one id means one item everywhere. This waits until no unfinished workout is saved, because those name items
  by id. Later changes wait too if they would delete something a saved workout names. Database counters are also moved on by a random step, so two devices never hand out the same id.
- **Settings** shared between devices are the training ones (`SHARED_SETTINGS` in `SyncRows.kt`). Language,
  look, sounds and screen settings stay per device.
- **Safety.** Synced data is validated like a backup and applied in one transaction, only if the data has not
  changed meanwhile, never during a workout or an editor, and after a safety copy (one a day, newest 7, plus
  the two sides of the first combination). Restoring anything turns sync off first, so restored data is never
  taken for deletions.
- Sync state and safety copies are private to the app and left out of Android's backup and phone transfer.

## Rules for changing any of this

1. **Round trip.** Anything the app writes it must read back. A value the app can save must be accepted on
   import (a negative distance once was not, and that was a bug). Add a test that writes, reads and compares.
2. **Never invent a value.** Import and migration use what the file or the old data contains. A missing number
   stays missing; it is not turned into a default that looks like the person's.
3. **Validate before touching data.** A file is checked as a whole before anything is written. An invalid file is
   refused with a message that says what is wrong, and the existing data is left as it was. Every message is a
   resource in every language the app ships: the importers return `ImportIssue` values (a string resource and its
   arguments), and the screen turns them into text, so a new reason is a new string, not an English sentence.
4. **Restore offers a verified backup first.** The overwrite warning offers Backup & continue, which writes the
   current data, reads it back byte for byte and parses it (`BackupFileIo.writeAndVerify`) before the restore goes
   on. Restore itself is not blocked; keep the warning and the offer.
5. **Additive formats.** A new field is optional on read, so older files still load. A change that older app
   versions cannot hold bumps the backup version and is listed under **Changed** or **Fixed** in the changelog,
   because it breaks what a user may have. `settings` is the exception: it was added within version 17, because a
   version that ignores it still restores all the data.
6. **No private material in tests.** Fixtures use made-up data. Never commit a real backup or export.

## Where the code is

- `viewmodel/BackupService.kt`: building, validating and restoring the JSON backup.
- `data/BackupDao.kt`: the database snapshot and the row counts the restore preview shows.
- `data/RecoveryRestore.kt`: the recovery screen's export and restore.
- `data/sync/`: folder sync; `SyncEngine.kt` is the entry point.
- `viewmodel/CsvTransfer.kt` and `viewmodel/ForeignWorkoutCsv.kt`: CSV files, and the Strong, Hevy and FitNotes imports.
- `viewmodel/CommunityShare.kt` and `viewmodel/CommunityShareImporter.kt`: shared files.
- `app/src/test` and `app/src/androidTest`: backup, CSV and share round-trip tests; run them with
  `scripts/run-ci-locally.sh` after any change here.
