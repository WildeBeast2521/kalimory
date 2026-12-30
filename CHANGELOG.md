# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).
Each entry is one user-facing change, linked to the pull request that made it; the GitHub release
for a version shows the same section. The entries headed "Calisthenics Memory" are releases of the original app by Gonbei774,
from which Kalimory was forked; their version numbers are the original app's, not Kalimory's.

## [Unreleased]

## [1.7.0] - 2026-12-30

### Added

- Folder sync keeps the training on your devices the same through a folder you choose, without the app going online. ([#497](https://github.com/WildeBeast2521/kalimory/pull/497))

### Changed

- Workouts go on to the next exercise by themselves; only timed sets can wait for Start. ([#489](https://github.com/WildeBeast2521/kalimory/pull/489))
- With Tap counting, the count starts at 0 instead of the target. ([#489](https://github.com/WildeBeast2521/kalimory/pull/489))
- CSV import reads more Strong files, and keeps the set notes of other apps. ([#489](https://github.com/WildeBeast2521/kalimory/pull/489))
- Changing the type or sides of an exercise with saved sets now asks first. ([#491](https://github.com/WildeBeast2521/kalimory/pull/491))
- Full backups now include your settings, so a restored phone looks and works as before. ([#495](https://github.com/WildeBeast2521/kalimory/pull/495))

### Fixed

- The weekly goal bar no longer looks full when it is empty at higher contrast. ([#496](https://github.com/WildeBeast2521/kalimory/pull/496))
- Fixed cases where editing, saving, restoring or exporting could lose or duplicate data. ([#489](https://github.com/WildeBeast2521/kalimory/pull/489))
- Fixed interrupted workouts being replaced without asking, and interval rounds being counted wrong. ([#489](https://github.com/WildeBeast2521/kalimory/pull/489))
- A set done on the left alone stays on the left after a CSV export and import. ([#489](https://github.com/WildeBeast2521/kalimory/pull/489))
- The delete button is no longer pink in the light theme. ([#489](https://github.com/WildeBeast2521/kalimory/pull/489))
- Editing a To Do of several items no longer overwrites them, and empty workouts no longer tick a To Do. ([#491](https://github.com/WildeBeast2521/kalimory/pull/491))
- Paused programs resume after edits, and Previous values no longer include warm-ups. ([#491](https://github.com/WildeBeast2521/kalimory/pull/491))
- Graphs and statistics count sets done on the left alone as the left side. ([#491](https://github.com/WildeBeast2521/kalimory/pull/491))

## [1.6.0] - 2026-12-26

### Added

- When you meet a step's standard, its program offers the next step, just for today or from now on. ([#476](https://github.com/WildeBeast2521/kalimory/pull/476))
- Starter programs start at the step you have reached, show what changed, and can keep their own steps. ([#477](https://github.com/WildeBeast2521/kalimory/pull/477))
- Persian (فارسی), for the whole app and the exercise catalogue. ([#473](https://github.com/WildeBeast2521/kalimory/pull/473))
- Replace an exercise in a program without losing its place, sets or rest. ([#474](https://github.com/WildeBeast2521/kalimory/pull/474))
- Suggested targets in a program: choose Suggested on its start screen to see what to aim for and why. ([#475](https://github.com/WildeBeast2521/kalimory/pull/475))
- Set an optional time limit on a program loop before starting a workout. ([#480](https://github.com/WildeBeast2521/kalimory/pull/480))
- Contrast and Reduce motion in Settings › Look. ([#472](https://github.com/WildeBeast2521/kalimory/pull/472))
- Choose how reps are counted before you start: Tap, Timer, or Simple, which counts nothing. ([#472](https://github.com/WildeBeast2521/kalimory/pull/472))
- During a workout you can undo the last set, turn the sound off, and see a personal best as you set it. ([#472](https://github.com/WildeBeast2521/kalimory/pull/472))
- Workouts can be used in landscape. Tablets rotate on every screen, and wide screens have a side menu. ([#472](https://github.com/WildeBeast2521/kalimory/pull/472))
- Two options, off by default: tap the big number to count reps, and a breathing guide during rest. ([#472](https://github.com/WildeBeast2521/kalimory/pull/472))
- Share a workout's totals from its summary. An exercise's page can edit or delete it, or add it to a program. ([#472](https://github.com/WildeBeast2521/kalimory/pull/472))
- Test buttons for the flash, vibration and timed-set sound settings. ([#472](https://github.com/WildeBeast2521/kalimory/pull/472))

### Changed

- Targets go up to 9999 and rests up to an hour, in steps of 5 seconds, on every screen. ([#481](https://github.com/WildeBeast2521/kalimory/pull/481))
- A new look on every screen: a warm ring for work, a cool ring for rest, and a stone for every set. Your data is kept. ([#472](https://github.com/WildeBeast2521/kalimory/pull/472))
- The workout screen has one large button for the next step, and going back asks whether to save, discard or keep training. ([#472](https://github.com/WildeBeast2521/kalimory/pull/472))
- A program starts with its own values; last time’s values are one tap away under Previous, no longer filled in for you. ([#472](https://github.com/WildeBeast2521/kalimory/pull/472))
- Workout sounds are new, and the rest buttons add or take off 15 seconds instead of 10. ([#472](https://github.com/WildeBeast2521/kalimory/pull/472))
- The calendar in Progress shows one month at a time, with that month's workouts below it. ([#472](https://github.com/WildeBeast2521/kalimory/pull/472))
- The weekly goal can be 1 to 7 days instead of 2 to 6, and the widget shows today's sets as stones. ([#472](https://github.com/WildeBeast2521/kalimory/pull/472))
- A new app icon and typeface, and Arabic always uses Western digits. ([#472](https://github.com/WildeBeast2521/kalimory/pull/472))

### Removed

- The totals card under the calendar in Progress. ([#472](https://github.com/WildeBeast2521/kalimory/pull/472))

### Fixed

- Open source licenses is no longer blank. ([#483](https://github.com/WildeBeast2521/kalimory/pull/483))
- Restoring a recovery file no longer fails on Android 14 and later when the zip holds oddly named entries. ([#483](https://github.com/WildeBeast2521/kalimory/pull/483))
- Back up now in Settings asks where to save at once. ([#483](https://github.com/WildeBeast2521/kalimory/pull/483))
- Deleting an exercise no longer hides its sets from past workouts, and the question counts them correctly. ([#481](https://github.com/WildeBeast2521/kalimory/pull/481))
- A workout that cannot be saved stays open instead of being lost, and Save & exit during a rest resumes at the next set. ([#481](https://github.com/WildeBeast2521/kalimory/pull/481))
- The offer to resume an interrupted workout is no longer lost while data is still loading. ([#481](https://github.com/WildeBeast2521/kalimory/pull/481))
- The program overview no longer crashes after the last set, and ending a one-sided exercise early no longer doubles its sets. ([#481](https://github.com/WildeBeast2521/kalimory/pull/481))
- The "sets with 0" warning follows your corrections, and Back from a workout's settings returns to the exercise list. ([#481](https://github.com/WildeBeast2521/kalimory/pull/481))
- After an interval workout, Today no longer says nothing was done. ([#481](https://github.com/WildeBeast2521/kalimory/pull/481))
- Interval editor: dragging moves the right exercise and an empty rest saves as no rest. ([#481](https://github.com/WildeBeast2521/kalimory/pull/481))
- Unsaved programs, intervals and exercises survive Android closing the app in the background. ([#481](https://github.com/WildeBeast2521/kalimory/pull/481))
- An import no longer starts after its backup failed, and an export reports success only once the file is written. ([#481](https://github.com/WildeBeast2521/kalimory/pull/481))
- A program or interval with no exercises no longer spins forever, and the add button no longer covers the last interval. ([#481](https://github.com/WildeBeast2521/kalimory/pull/481))
- A group named "ungrouped" no longer crashes the exercise lists, and duplicate group names are refused everywhere. ([#481](https://github.com/WildeBeast2521/kalimory/pull/481))
- To Do: Back ends selection first, and a day cycle with no day chosen can no longer be saved. ([#481](https://github.com/WildeBeast2521/kalimory/pull/481))
- "Best of target" counts each set only up to its target. ([#481](https://github.com/WildeBeast2521/kalimory/pull/481))
- An empty period in Progress no longer says "No records yet". ([#481](https://github.com/WildeBeast2521/kalimory/pull/481))
- The widget and the rest tile open from any screen, and the widget stays readable in a small cell. ([#481](https://github.com/WildeBeast2521/kalimory/pull/481))
- The rest timer follows "Keep screen on" and keeps its length. ([#481](https://github.com/WildeBeast2521/kalimory/pull/481))
- Times follow your phone's 12 or 24-hour clock, and workouts and weights can no longer be dated in the future. ([#481](https://github.com/WildeBeast2521/kalimory/pull/481))
- A link in Settings no longer crashes a phone without a browser, and an invalid body weight says why. ([#481](https://github.com/WildeBeast2521/kalimory/pull/481))
- Screen readers now name planned days, the repeat day picker, the workout overview's buttons and the icons that carry meaning. ([#481](https://github.com/WildeBeast2521/kalimory/pull/481))
- Long dialogs scroll at large text sizes. ([#481](https://github.com/WildeBeast2521/kalimory/pull/481))
- Removing something in an editor can be undone, and rows that could only be swiped away now have a delete action. ([#481](https://github.com/WildeBeast2521/kalimory/pull/481))
- The workout overview and summaries no longer show untranslated letters and units, and right-to-left layouts draw correctly. ([#481](https://github.com/WildeBeast2521/kalimory/pull/481))
- A new exercise goes to the end of its group instead of the top, and the catalogue and calendar keep your place. ([#481](https://github.com/WildeBeast2521/kalimory/pull/481))
- Errors are shown in plain words instead of raw database text, and a double tap no longer saves an interval twice. ([#481](https://github.com/WildeBeast2521/kalimory/pull/481))
- Many translations are corrected, including the discard buttons in Italian, Russian and Ukrainian and the side-changing cues. ([#481](https://github.com/WildeBeast2521/kalimory/pull/481))
- The workout timer redraws less during timed sets and rests, which saves battery. ([#478](https://github.com/WildeBeast2521/kalimory/pull/478))
- In Arabic, the hint for a missing To Do item now gives the right swipe direction. ([#473](https://github.com/WildeBeast2521/kalimory/pull/473))
- A paused program run no longer records its sets under a different exercise if the program changed. ([#474](https://github.com/WildeBeast2521/kalimory/pull/474))
- The list in Progress no longer crashes when one exercise has two workouts saved in the same minute. ([#472](https://github.com/WildeBeast2521/kalimory/pull/472))
- Clearing a set's number when you review a workout no longer saves the old number; Save waits for a new one. ([#472](https://github.com/WildeBeast2521/kalimory/pull/472))

## [1.5.0] - 2026-12-20

### Added

- Timed sets can wait for you to start the clock, with a new setting in Settings › Workouts. ([#456](https://github.com/WildeBeast2521/kalimory/pull/456))
- Kalimory appears under App languages in Android's settings (Android 13 and later). ([#464](https://github.com/WildeBeast2521/kalimory/pull/464))
- A To Do can repeat on a cycle of 2 to 14 days, such as every 9 days. ([#465](https://github.com/WildeBeast2521/kalimory/pull/465))
- Automatic backups save a copy about once a day into a folder you choose, off until you turn them on. ([#467](https://github.com/WildeBeast2521/kalimory/pull/467))

### Changed

- A timed set's dial counts on past the target, showing the extra time held, such as +12. ([#455](https://github.com/WildeBeast2521/kalimory/pull/455))
- Backups made by this version need this version or newer to restore. ([#465](https://github.com/WildeBeast2521/kalimory/pull/465))

### Fixed

- A hold's next target grows by a step that fits it, so a 3 s planche hold no longer jumps to 8 s. ([#460](https://github.com/WildeBeast2521/kalimory/pull/460))
- Added weight at the same reps counts as progress, not a stall. ([#460](https://github.com/WildeBeast2521/kalimory/pull/460))
- Labels and values in the program sheets are easier to read in the light theme. ([#461](https://github.com/WildeBeast2521/kalimory/pull/461))
- A program's Previous fill keeps each side of a one-sided exercise, with its own reps and weight. ([#462](https://github.com/WildeBeast2521/kalimory/pull/462))
- The welcome guide has a Not yet choice, so someone who cannot do one yet gets the easiest step. ([#463](https://github.com/WildeBeast2521/kalimory/pull/463))

## [1.4.1] - 2026-12-16

### Fixed

- A very large CSV or shared file is refused with a message instead of crashing the app. ([#448](https://github.com/WildeBeast2521/kalimory/pull/448))
- A CSV or shared file that cannot be read now says so, and a refused backup or import explains why in your language. ([#448](https://github.com/WildeBeast2521/kalimory/pull/448))
- Printing a program no longer sometimes does nothing, and the widget offers the right To Do item after midnight. ([#448](https://github.com/WildeBeast2521/kalimory/pull/448))
- Strong, Hevy and FitNotes rows that do not fit an existing exercise are reported, not imported as empty sets. ([#448](https://github.com/WildeBeast2521/kalimory/pull/448))

## [1.4.0] - 2026-12-11

### Added

- Import a FitNotes CSV; its sets are kept by day, since the file has no time of day. ([#441](https://github.com/WildeBeast2521/kalimory/pull/441))
- Import your workouts from a Strong or Hevy CSV export in Settings › Your data › CSV files, with their start times. ([#439](https://github.com/WildeBeast2521/kalimory/pull/439))
- A To Do can hold several exercises, groups or programs and is done when all are; add them together. ([#438](https://github.com/WildeBeast2521/kalimory/pull/438))
- A Quick Settings tile starts a rest timer with your usual rest between sets. ([#437](https://github.com/WildeBeast2521/kalimory/pull/437))
- A home-screen widget shows the next workout and starts it in one tap. ([#436](https://github.com/WildeBeast2521/kalimory/pull/436))
- Programs can take turns in a rotation and Today offers the next one; plan a program's weekdays from its menu. ([#434](https://github.com/WildeBeast2521/kalimory/pull/434))
- Print a program or save it as a PDF from its menu in Programs, using your phone's print service. ([#431](https://github.com/WildeBeast2521/kalimory/pull/431))
- Spoken cues: your phone's own voice can say the set and the rest time, in the app's language. ([#429](https://github.com/WildeBeast2521/kalimory/pull/429))
- Starter programs: full body, push, pull and legs, supersets and mobility, added as programs you can edit. ([#425](https://github.com/WildeBeast2521/kalimory/pull/425))

### Changed

- Backups keep each program's place in the rotation and To Dos with several items; older versions cannot restore them. ([#432](https://github.com/WildeBeast2521/kalimory/pull/432))

### Fixed

- A program's Plan days sheet shows the days already saved. ([#445](https://github.com/WildeBeast2521/kalimory/pull/445))
- The Quick Settings rest timer opens after you unlock the phone, and the widget shows a readable preview. ([#443](https://github.com/WildeBeast2521/kalimory/pull/443))
- Printing a program works when the app language is set in Settings, and the widget's Open today button shows Today. ([#442](https://github.com/WildeBeast2521/kalimory/pull/442))
- A superset or loop added in the program editor stays where you put it, not at the top. ([#428](https://github.com/WildeBeast2521/kalimory/pull/428))
- The tour of new features shows only the pages of the version you have, not older versions. ([#426](https://github.com/WildeBeast2521/kalimory/pull/426))

## [1.3.1] - 2026-12-09

### Changed

- A superset is added as exactly two exercises, and a loop or superset can be swiped away to delete it. ([#419](https://github.com/WildeBeast2521/kalimory/pull/419))

### Fixed

- The tour of new features has pages for supersets and for targets that say why; it only had 1.2 pages. ([#421](https://github.com/WildeBeast2521/kalimory/pull/421))
- A superset shows its own icon, and a one-exercise loop becomes a superset again when a second exercise is added. ([#419](https://github.com/WildeBeast2521/kalimory/pull/419))

## [1.3.0] - 2026-12-09

### Added

- Add superset in the program editor: two exercises one after the other, one set each, with rest after each pair. ([#410](https://github.com/WildeBeast2521/kalimory/pull/410))
- After three sessions without gain at a step, Today offers a lighter session at its starting standard. ([#408](https://github.com/WildeBeast2521/kalimory/pull/408))

### Changed

- The finished-workout list and the workout map also count a superset by set. ([#412](https://github.com/WildeBeast2521/kalimory/pull/412))
- During a superset, sets are counted by pair (Set 2/3) instead of Round 2/3 with Set 1/1. ([#411](https://github.com/WildeBeast2521/kalimory/pull/411))
- A loop of two exercises at one set each is now shown as a superset, with its rounds counted as sets. ([#410](https://github.com/WildeBeast2521/kalimory/pull/410))
- A progression's page and the workout setup also say why a target was suggested. ([#409](https://github.com/WildeBeast2521/kalimory/pull/409))
- A suggested target on Today says why: your last sets, the weakest one, or the standard you met. ([#407](https://github.com/WildeBeast2521/kalimory/pull/407))

### Fixed

- A stalled step's reason no longer reads as contradicting its target, and offers the lighter session as the alternative. ([#416](https://github.com/WildeBeast2521/kalimory/pull/416))
- On the workout start screen a superset's badge says "3 sets" under its Superset label, and the Sets and Rest steppers line up. ([#416](https://github.com/WildeBeast2521/kalimory/pull/416))
- The program overview counts a superset by set (Set 2/3) instead of Round 2/3. ([#415](https://github.com/WildeBeast2521/kalimory/pull/415))
- A superset's header on the workout start screen wraps instead of running off the edge at large text sizes. ([#415](https://github.com/WildeBeast2521/kalimory/pull/415))
- Exercises already in a program, interval or workout show ticked in the picker and cannot be added twice. ([#414](https://github.com/WildeBeast2521/kalimory/pull/414))
- The plus and minus buttons on Settings sit beside the number instead of stretching to the card's edges. ([#414](https://github.com/WildeBeast2521/kalimory/pull/414))
- A superset's header no longer splits its exercise count across lines. ([#414](https://github.com/WildeBeast2521/kalimory/pull/414))

## [1.2.1] - 2026-12-05

### Added

- Select several To Dos to set their repeat days or delete them together. ([#403](https://github.com/WildeBeast2521/kalimory/pull/403))
- A To Do can be edited: change its item and the days it repeats. ([#401](https://github.com/WildeBeast2521/kalimory/pull/401))

### Changed

- Add items on To Do always offers every kind, and an item can be listed again. ([#403](https://github.com/WildeBeast2521/kalimory/pull/403))

### Fixed

- A deleted body weight is gone for good even if you leave the screen before the Undo message ends. ([#405](https://github.com/WildeBeast2521/kalimory/pull/405))
- A deleted To Do is gone for good even if you leave the screen before the Undo message ends. ([#404](https://github.com/WildeBeast2521/kalimory/pull/404))
- Delete in the menu of a To Do that repeats on days works again. ([#403](https://github.com/WildeBeast2521/kalimory/pull/403))
- Edit program and Edit interval scroll again when the list is longer than the screen. ([#400](https://github.com/WildeBeast2521/kalimory/pull/400))

## [1.2.0] - 2026-12-05

### Added

- A Bodyweight only choice in What I own, for steps that need no equipment. ([#396](https://github.com/WildeBeast2521/kalimory/pull/396))
- The exercise catalogue shows its step count, or "x out of y" when a filter, search or What I own narrows it. ([#394](https://github.com/WildeBeast2521/kalimory/pull/394))
- A full-screen tour of what a release adds, with a moving picture, what it is, how it works and how to use it; open it from What's new. ([#388](https://github.com/WildeBeast2521/kalimory/pull/388))
- Timed cardio progression: march in place to mountain climbers, each set by time. ([#380](https://github.com/WildeBeast2521/kalimory/pull/380))
- Balance progression from a tandem stance to one-leg head turns, with its own weekly review group and a 45 second rest. ([#378](https://github.com/WildeBeast2521/kalimory/pull/378))
- A Door anchor item in your equipment and a band rows progression that needs it. ([#377](https://github.com/WildeBeast2521/kalimory/pull/377))
- Neck prep list, a band anti-rotation progression, and a snap-down and broad jump in Explosive. ([#376](https://github.com/WildeBeast2521/kalimory/pull/376))
- New on-ramps and endings for the pike, one-arm push-up and back raise paths, plus a shrug progression. ([#375](https://github.com/WildeBeast2521/kalimory/pull/375))
- Progressions for biceps curls, a one-leg squat path and a hamstring curl ladder. ([#374](https://github.com/WildeBeast2521/kalimory/pull/374))
- Progressions for a path to the one-arm push-up, front core strength and twist resistance. ([#373](https://github.com/WildeBeast2521/kalimory/pull/373))
- Progressions for lower leg strength, triceps and glute kickbacks. ([#372](https://github.com/WildeBeast2521/kalimory/pull/372))
- Progressions for inner thigh, outer hip and floor pulls. ([#371](https://github.com/WildeBeast2521/kalimory/pull/371))
- Progressions for crunches, plank foundations and step-ups and step-downs. ([#370](https://github.com/WildeBeast2521/kalimory/pull/370))
- A standing hinge progression, from a wall hip hinge to a single-leg T hold. ([#369](https://github.com/WildeBeast2521/kalimory/pull/369))
- A Wrist prep list of seven gentle exercises for wrists, hands and forearms. ([#368](https://github.com/WildeBeast2521/kalimory/pull/368))
- A crawling progression, from hands-and-knees to the leopard crawl. ([#367](https://github.com/WildeBeast2521/kalimory/pull/367))
- Hip mobility, ankle mobility and upper back rotation progressions. ([#366](https://github.com/WildeBeast2521/kalimory/pull/366))
- A group of upper body and spine stretches, each a hold with a comfort cue. ([#365](https://github.com/WildeBeast2521/kalimory/pull/365))
- A group of lower body stretches, each a hold with a comfort cue. ([#364](https://github.com/WildeBeast2521/kalimory/pull/364))
- Two mobility prep groups, upper and lower body, to use before training. Lists, not ladders. ([#363](https://github.com/WildeBeast2521/kalimory/pull/363))
- An exercise's description shows under the set label at every set, so a note such as "slower negatives" stays in view. ([#359](https://github.com/WildeBeast2521/kalimory/pull/359))
- "What I own": choose your equipment and search and suggestions skip steps that need anything else. ([#357](https://github.com/WildeBeast2521/kalimory/pull/357))
- A year view in Progress shows one square per day, in a stronger colour for more sets; tap a day or a month to open it in the calendar. ([#356](https://github.com/WildeBeast2521/kalimory/pull/356))
- An exercise's page lists every personal best with its date and set, and Progress's graph links to it. ([#355](https://github.com/WildeBeast2521/kalimory/pull/355))
- An exercise that is a catalogue step shows its place on the ladder on its page, with a button that opens the progression. ([#352](https://github.com/WildeBeast2521/kalimory/pull/352))
- The welcome guide asks for your best push-ups, pull-ups, squats and plank and adds the matching steps. ([#343](https://github.com/WildeBeast2521/kalimory/pull/343))
- Each exercise has a page with its best, its sets and its recent days; tapping a target on Climb opens it. ([#340](https://github.com/WildeBeast2521/kalimory/pull/340))
- The welcome guide can open the exercise catalogue, so you can start from a progression. ([#329](https://github.com/WildeBeast2521/kalimory/pull/329))
- The workout notification has a Skip rest button during rests. ([#327](https://github.com/WildeBeast2521/kalimory/pull/327))
- Deleting a To Do task is immediate and can be undone. ([#326](https://github.com/WildeBeast2521/kalimory/pull/326))
- Settings reminds you to back up when you have training history and no backup in 30 days. ([#325](https://github.com/WildeBeast2521/kalimory/pull/325))
- Deleting a body weight entry is immediate and can be undone. ([#320](https://github.com/WildeBeast2521/kalimory/pull/320))

### Changed

- The Show every step switch is gone: choosing no equipment shows every step. ([#395](https://github.com/WildeBeast2521/kalimory/pull/395))
- Add items on To Do shows each group as a card with its exercises inside. ([#395](https://github.com/WildeBeast2521/kalimory/pull/395))
- Year view: months open to their trained days, and the squares gain month and weekday labels. ([#394](https://github.com/WildeBeast2521/kalimory/pull/394))
- What I own also narrows the catalogue list; Show every step sits on its own card. ([#394](https://github.com/WildeBeast2521/kalimory/pull/394))
- Add items on To Do uses the same window and rows as the exercise picker, with a count on Add. ([#394](https://github.com/WildeBeast2521/kalimory/pull/394))
- Restoring a backup no longer requires saving a backup first; it is still offered. ([#394](https://github.com/WildeBeast2521/kalimory/pull/394))
- Timed sets and time replace "hold" in the sound setting, the effort question and the no-record note; the Arabic Climb tab no longer matches Progress. ([#384](https://github.com/WildeBeast2521/kalimory/pull/384))
- Seven alternating exercises now say that each side counts as one rep. ([#381](https://github.com/WildeBeast2521/kalimory/pull/381))
- The timed exercise type is labelled "Timed" instead of "Hold", and the summary calls its total "Time". ([#379](https://github.com/WildeBeast2521/kalimory/pull/379))
- Text lines up on one left edge on every screen. ([#358](https://github.com/WildeBeast2521/kalimory/pull/358))
- A progression's page opens at the step you are on. ([#351](https://github.com/WildeBeast2521/kalimory/pull/351))
- Settings opens with Your data: when you last backed up, how many sets are kept, and a Back up now button. ([#344](https://github.com/WildeBeast2521/kalimory/pull/344))
- Adding a set, editing an interval session and a program's settings open as sheets that move above the keyboard. ([#342](https://github.com/WildeBeast2521/kalimory/pull/342))
- Tapping an exercise in Library opens its page; Edit stays in the row's menu. ([#341](https://github.com/WildeBeast2521/kalimory/pull/341))
- A progression shows one rung per step, and its page marks the step you are on. ([#338](https://github.com/WildeBeast2521/kalimory/pull/338))
- Today's week marks the days a repeating To Do is planned. ([#339](https://github.com/WildeBeast2521/kalimory/pull/339))
- Train is replaced by Climb: progressions and the catalogue have their own tab. ([#337](https://github.com/WildeBeast2521/kalimory/pull/337))
- Choosing an exercise to start and to log share one searchable, grouped list. ([#336](https://github.com/WildeBeast2521/kalimory/pull/336))
- The workout screens and the program and interval editors share one slim top bar whose title wraps instead of being cut. ([#335](https://github.com/WildeBeast2521/kalimory/pull/335))
- Today's second button reads Something else, and long choices flow into rows instead of shrinking. ([#334](https://github.com/WildeBeast2521/kalimory/pull/334))
- Adding a body weight and renaming a group open a bottom sheet instead of a dialog. ([#333](https://github.com/WildeBeast2521/kalimory/pull/333))
- Choosing an exercise to start looks the same as choosing one to log. ([#330](https://github.com/WildeBeast2521/kalimory/pull/330))
- Progress towards a standard, an exercise's goal and a program's sets show as rungs instead of a wavy line. ([#328](https://github.com/WildeBeast2521/kalimory/pull/328))
- Setting up a workout shows the plan first, with Start always in view at the bottom. ([#327](https://github.com/WildeBeast2521/kalimory/pull/327))
- Progress shows its three shortcuts as labelled chips instead of unlabelled icons. ([#323](https://github.com/WildeBeast2521/kalimory/pull/323))
- The workout menu is a Workout paused sheet with Keep training first. ([#322](https://github.com/WildeBeast2521/kalimory/pull/322))
- Today has no floating button: the next-up card shows a rung per exercise and a Start a workout button. ([#321](https://github.com/WildeBeast2521/kalimory/pull/321))
- Empty lists show an outline of what will appear and a button for the next step. ([#318](https://github.com/WildeBeast2521/kalimory/pull/318))
- The rest timer is a cool slate, apart from the brass of a running set. ([#316](https://github.com/WildeBeast2521/kalimory/pull/316))
- The muscle figure on an exercise step shows muscles in spruce instead of red. ([#316](https://github.com/WildeBeast2521/kalimory/pull/316))
- Empty To Do, program and loop screens say what is empty instead of telling you which button to tap. ([#313](https://github.com/WildeBeast2521/kalimory/pull/313))
- The AMOLED theme draws its dividers and the rings for future days brighter, so they can be seen on black. ([#312](https://github.com/WildeBeast2521/kalimory/pull/312))

### Fixed

- The black strip above the navigation bar in AMOLED on Climb and the Progress list and graph is gone. ([#395](https://github.com/WildeBeast2521/kalimory/pull/395))
- Checkboxes in the exercise lists are centred against their row. ([#395](https://github.com/WildeBeast2521/kalimory/pull/395))
- Tapping a day or month on the Year view opens the calendar at that month. ([#394](https://github.com/WildeBeast2521/kalimory/pull/394))
- The + button of Sets and Reps is visible again when setting a target. ([#394](https://github.com/WildeBeast2521/kalimory/pull/394))
- The welcome guide places an answer from the exercise it asks about, so six push-ups start on the push-up. ([#387](https://github.com/WildeBeast2521/kalimory/pull/387))
- An interval's Start button stays at the bottom, and sets × reps no longer split across lines at large text. ([#382](https://github.com/WildeBeast2521/kalimory/pull/382))
- A workout summary says Skipped for an exercise whose sets were all skipped. ([#382](https://github.com/WildeBeast2521/kalimory/pull/382))
- In Spanish and French the plank and the full planche have different names, so both can be added to your exercises. ([#361](https://github.com/WildeBeast2521/kalimory/pull/361))
- Long German and Russian words break at a syllable, and Share tab names are no longer cut off. ([#310](https://github.com/WildeBeast2521/kalimory/pull/310))
- Choice buttons and "Last" values are no longer cut off at large text sizes. ([#309](https://github.com/WildeBeast2521/kalimory/pull/309))

## [1.1.2] - 2026-11-27

### Added
- A body-weight list in Progress, and an optional share of body weight for each rep exercise, counted in its volume ([#306](https://github.com/WildeBeast2521/kalimory/pull/306))
- Progress shows the heaviest load per body weight for those exercises ([#306](https://github.com/WildeBeast2521/kalimory/pull/306))
- Body weights can be imported from an openScale CSV file, with a preview and an undo ([#306](https://github.com/WildeBeast2521/kalimory/pull/306))
- The exercises CSV and Share carry the share of body weight, and the CSV export has a body weight file ([#306](https://github.com/WildeBeast2521/kalimory/pull/306))
- The body map has an Over time view: sets a week for each muscle group or muscle over a month, three months, a year or all time ([#304](https://github.com/WildeBeast2521/kalimory/pull/304))
- A What's new sheet shows the changes of a new version after an update, and can be opened again from Settings ([#303](https://github.com/WildeBeast2521/kalimory/pull/303))
- You can choose the muscles an exercise of your own works and the ones that help, and the body map counts them like catalogue exercises ([#301](https://github.com/WildeBeast2521/kalimory/pull/301))
- A one-sided exercise can have its own weight, assistance and distance for each side ([#299](https://github.com/WildeBeast2521/kalimory/pull/299))
- The records CSV carries those left-side values in three optional last columns; old files import as before ([#299](https://github.com/WildeBeast2521/kalimory/pull/299))
- The exercises CSV and Share carry the muscles chosen for your own exercises; old files import as before ([#301](https://github.com/WildeBeast2521/kalimory/pull/301))

### Changed
- Backups are saved in a new format that holds the muscles chosen for your own exercises and your body weights; earlier versions of the app cannot restore them ([#301](https://github.com/WildeBeast2521/kalimory/pull/301)) ([#306](https://github.com/WildeBeast2521/kalimory/pull/306))

### Fixed
- The group picker in the exercise form and the loop picker in the program editor are named and read their value for screen readers ([#302](https://github.com/WildeBeast2521/kalimory/pull/302))
- Editing a one-sided set no longer overwrites the left side's values with the right side's ([#299](https://github.com/WildeBeast2521/kalimory/pull/299))
- History, graphs, personal bests and progression moves count both sides of a one-sided set ([#299](https://github.com/WildeBeast2521/kalimory/pull/299))
- Side names and weight values are no longer split or cut off at large text sizes ([#300](https://github.com/WildeBeast2521/kalimory/pull/300))

## [1.1.1] - 2026-11-21

### Added
- A program entry can be left without a target: the workout runs it as a manual set where you count or time freely and tap Complete, and Save only needs sets. Older app versions show such an entry as 0 reps ([#293](https://github.com/WildeBeast2521/kalimory/pull/293))
- The records CSV carries warm-up marks and effort ratings in two new last columns (warmUp, effortLeft), so they survive an export and import; a value that does not read is a line error, and old files without the columns import as before. Older app versions read the new file but ignore the two columns, so a warm-up comes in as an ordinary set there ([#292](https://github.com/WildeBeast2521/kalimory/pull/292))
- The exercises CSV carries each exercise's catalogue link in a new last column, so a catalogue exercise stays linked after an export and import; old files without the column import as before, and older app versions ignore the column ([#292](https://github.com/WildeBeast2521/kalimory/pull/292))
- Editing an exercise that came from the catalogue shows where it came from and its main muscles ([#291](https://github.com/WildeBeast2521/kalimory/pull/291))
- The exercise catalogue has filter chips for movement (Push, Pull, Legs, Core, Conditioning, Mobility) and main muscle: choose one or more to list the matching steps, alone or together with a search ([#291](https://github.com/WildeBeast2521/kalimory/pull/291))
- The weekly review can also be opened from Progress, and going back returns to Progress; the body map's view and period choices use the same connected buttons as the rest of the app ([#291](https://github.com/WildeBeast2521/kalimory/pull/291))
- A Vibrate with countdown beeps switch in Settings, off by default, makes each of the last three beeps of the start and rest countdowns, and the go cue, vibrate too; it follows the phone's touch vibration setting ([#290](https://github.com/WildeBeast2521/kalimory/pull/290))
- The Progress period buttons have 1 year and All, and the graph opens on 1 month unless a period was chosen; the Lowest figure is gone from the graph statistics ([#290](https://github.com/WildeBeast2521/kalimory/pull/290))
- Skip set under the main button of a running set, in a workout and in a program, and Skip exercise in a program, move on without recording a value; a skipped set is saved as skipped, has no rest of its own, and the next set shows the start countdown ([#289](https://github.com/WildeBeast2521/kalimory/pull/289))
- A Restart set button under the main button of every running set, in a workout and in a program, starts the set again; it was in the single workout's menu only ([#289](https://github.com/WildeBeast2521/kalimory/pull/289))
- A weekly review, opened from Today, shows the days you trained and your sets by movement (push, pull, legs, core and more) beside a mark at 10 sets a week, for this week and every week before it ([#248](https://github.com/WildeBeast2521/kalimory/pull/248))
- The weekly review lists the week's new personal bests: each exercise whose best set beat every earlier one, with the day it came and the best before it ([#253](https://github.com/WildeBeast2521/kalimory/pull/253))
- The weekly review lists the progression steps you mastered that week; tap one to open its progression ([#254](https://github.com/WildeBeast2521/kalimory/pull/254))
- A body map in Progress shows how many sets each muscle got this week, in the last month or in the last three months, shaded on a front and back figure and listed by muscle ([#264](https://github.com/WildeBeast2521/kalimory/pull/264))
- The body map can show which muscles got no sets in the chosen period, outlined on the figure and listed by name ([#266](https://github.com/WildeBeast2521/kalimory/pull/266))
- The body map shows which muscles you worked in the last few days, and which are recovering from sets you rated hard ([#267](https://github.com/WildeBeast2521/kalimory/pull/267))
- Each chain's page opens with your climb: the highest step you have started over time, marked where you started each step and where you met its standard ([#269](https://github.com/WildeBeast2521/kalimory/pull/269))
- Search the exercise catalogue by the name of a step, its chain, a muscle or equipment; each result names its chain and place in it, and opens the same sheet as in the chain. Case and accents do not matter, nor Arabic short vowels ([#271](https://github.com/WildeBeast2521/kalimory/pull/271))
- Mark sets as warm-ups when you review a workout, enter one by hand or edit it, after turning on Settings › Warm-up sets; a warm-up stays in your history and is left out of totals, bests and progressions ([#261](https://github.com/WildeBeast2521/kalimory/pull/261))
- Rate how hard each set was, after turning on Settings › Effort per set: how many more reps you could have done, or how much longer you could have held, asked while you rest and when you review, enter or edit a workout ([#262](https://github.com/WildeBeast2521/kalimory/pull/262))

### Changed
- Before a program starts, an exercise's rest is a stepper like its sets, placed right under them, and the label and value no longer break across lines; weights, distances and rep or second values on the result screen, the add-extra-set dialog, the workout screen and the workout editor are steppers instead of plain boxes ([#295](https://github.com/WildeBeast2521/kalimory/pull/295))
- Every tappable word is now a button, with one look for each role: Restart set, Skip set and Skip exercise are outlined buttons under the main one, helpers such as Add set and See all are tonal, delete and discard share one style, and dialog choices such as Cancel and Exit are buttons too, with a gap between neighbouring buttons ([#293](https://github.com/WildeBeast2521/kalimory/pull/293))
- The Targets list in Progress shows only exercises that have a target, and delete dialogs say what is being deleted ([#292](https://github.com/WildeBeast2521/kalimory/pull/292))
- Adding exercises to a program, an interval routine or a saved workout uses one full-screen picker with search, open groups and an Add button that shows how many are chosen ([#292](https://github.com/WildeBeast2521/kalimory/pull/292))
- The program editor's exercise and loop settings use steppers for sets, reps or time, rest, rounds and rest between rounds, like the rest of the app ([#292](https://github.com/WildeBeast2521/kalimory/pull/292))
- Sets, reps or time, seconds per rep and rest on the exercise form are steppers like the numbers elsewhere in the app: blank shows a dash, stepping down from the lowest value clears it, and typing still works ([#292](https://github.com/WildeBeast2521/kalimory/pull/292))
- On the Programs, Intervals and To Do lists a row's other actions are behind a ⋮ button instead of a hidden long press, and tapping an interval opens its editor like tapping a program does ([#292](https://github.com/WildeBeast2521/kalimory/pull/292))
- Importing a records CSV makes workouts in the current history model, grouped by date, minute and comment, instead of loose old-format records; sets already in History are skipped, so importing a file twice or importing an export adds nothing, and the whole import is added or none of it ([#292](https://github.com/WildeBeast2521/kalimory/pull/292))
- Tapping a set in History opens the whole workout in the workout editor, the same one for old and new records, instead of a separate dialog for one value ([#292](https://github.com/WildeBeast2521/kalimory/pull/292))
- Dialogs share one background: twenty-three of them set a lighter surface of their own, so confirmation and edit dialogs now look the same everywhere ([#291](https://github.com/WildeBeast2521/kalimory/pull/291))
- The on-off settings in the exercise form and the catalogue's Follow row work like the ones in Settings: the whole row toggles, and a screen reader reads one control with its state ([#291](https://github.com/WildeBeast2521/kalimory/pull/291))
- A calendar day is shaded by how many sets it holds (1-3, 4-9, 10-19, 20 or more), with interval work counted as sets, instead of by reps weighted by difficulty, and the total sets figure includes interval work ([#291](https://github.com/WildeBeast2521/kalimory/pull/291))
- Smaller wording fixes: Overall progress in sentence case, "Rest 60 s", Best workout, "Choose an exercise", a plainer unsaved-changes message, a program's length reads "About 12 min", and the crash report says how to keep it for later ([#291](https://github.com/WildeBeast2521/kalimory/pull/291))
- The JSON backup is called Full backup and says that settings are not included; importing a backup file is Restore backup, with a warning that restoring replaces all current data ([#291](https://github.com/WildeBeast2521/kalimory/pull/291))
- The exercise form uses plainer words: What to add, Sides (Both sides, One side at a time), Reps and Hold for the exercise type, and clearer help for seconds per rep and distance ([#291](https://github.com/WildeBeast2521/kalimory/pull/291))
- With no exercises yet, Log a past workout and the Progress graph say so and offer an Open Library button, instead of pointing to Settings ([#291](https://github.com/WildeBeast2521/kalimory/pull/291))
- Interval lists are called Intervals everywhere and empty ones say "No intervals yet"; the Train card is "One exercise"; Today shows an exercise and a folder icon for due exercises and groups; the interval word in the Start menu is right in French and German ([#291](https://github.com/WildeBeast2521/kalimory/pull/291))
- One word for one thing: a finished set says "Complete" (it said DONE), exercises and tasks marked finished say Complete too, the exclamation marks are gone from "Round complete" and "sets recorded", and "Next:" in programs reads the same way in every language ([#291](https://github.com/WildeBeast2521/kalimory/pull/291))
- Workout and Settings text says what things do: Auto mode is "Finish sets automatically" (a set ends when you reach the target), Count sound is "Rep timer", the hold sound has a description and sits in Settings with it, and the other workout settings are reworded ([#291](https://github.com/WildeBeast2521/kalimory/pull/291))
- When you beat the target on a set, the sets still to do for that exercise (and that side) aim for at least that, in a workout and in a program; targets are only ever raised ([#290](https://github.com/WildeBeast2521/kalimory/pull/290))
- Ending a workout early no longer records the sets you never reached as skipped: they are left out, and only sets you skipped yourself are saved as skipped ([#290](https://github.com/WildeBeast2521/kalimory/pull/290))
- In a single workout, holds follow the Auto mode setting like counted sets do, instead of always needing a tap on Complete ([#290](https://github.com/WildeBeast2521/kalimory/pull/290))
- An exercise with no target is added to a workout or program as one set, with the reps of your last session when there is one and blank otherwise, instead of 3 sets of 10 or 0; Start and the program editor ask for a number instead of starting an empty workout ([#290](https://github.com/WildeBeast2521/kalimory/pull/290))
- Level is now Difficulty, its own row on the exercise form: a stepper from 1 to 10 that stays blank ("–") until you choose one, and it shows on an exercise whether or not it has a target ([#290](https://github.com/WildeBeast2521/kalimory/pull/290))
- Settings has a Sound during holds switch beside the other workout switches; the setting was only on the workout and program start screens, where it was called Interval notification ([#290](https://github.com/WildeBeast2521/kalimory/pull/290))
- The finished-set message reads "Set 2 complete" in English, German, Italian and Spanish, matching the "Complete set" button and the other languages ([#290](https://github.com/WildeBeast2521/kalimory/pull/290))
- A one-sided set rests only after its second side: the start countdown is the pause between the sides, and a program's time estimate counts the countdown once and at each switch of sides rather than before every set ([#289](https://github.com/WildeBeast2521/kalimory/pull/289))
- The Add button on the new exercise or group form is never greyed out: tapping it with the name missing shows "Enter a name" under the field; the type examples in English follow one style; an empty number in the workout editor shows a dash between the buttons ([#288](https://github.com/WildeBeast2521/kalimory/pull/288))
- Small text in lists, cards and dialogs uses the app's type scale, so rows with small text are a little tighter and read the same on every screen ([#288](https://github.com/WildeBeast2521/kalimory/pull/288))
- The exercise lists in Workout, Log a past workout, programs, intervals and To Do open with every group expanded, and the Library's open groups no longer decide what they show; long screen titles wrap onto a second line instead of ending in "…" ([#288](https://github.com/WildeBeast2521/kalimory/pull/288))
- Only the main action on a screen is a filled button: Apply exercise settings, Add exercise and Add loop are tonal, buttons share one pill shape, and a program's sets, reps and rest use one colour instead of three ([#288](https://github.com/WildeBeast2521/kalimory/pull/288))
- Choosing exercises looks the same everywhere: the lists in Log a past workout, Workout, programs, intervals and To Do use two shared rows (tap to pick one, or tick several) with the same card, text sizes and tags ([#288](https://github.com/WildeBeast2521/kalimory/pull/288))
- The line under an exercise's name (group, difficulty, reps or time, one-sided) looks the same on every screen: one text size and the same colours, where it was drawn at 10, 11 or 12 sp with different colours depending on the screen ([#288](https://github.com/WildeBeast2521/kalimory/pull/288))
- Empty lists (exercises, programs, intervals, To Do) show their message near the top of the screen, in one style, instead of floating in the middle of an empty page ([#288](https://github.com/WildeBeast2521/kalimory/pull/288))
- Backup, CSV files and Share show their two actions in one card with the same rows as Settings, and the Backup warning uses the theme's error colours so it reads well in the dark theme ([#288](https://github.com/WildeBeast2521/kalimory/pull/288))
- Settings is organised into six groups (Language, Appearance, Week and suggestions, Workouts, Your data, About), each a card of rows with one column of icons and no repeated description lines; the start countdown and rest between sets are set with a stepper under their switch instead of in a dialog ([#288](https://github.com/WildeBeast2521/kalimory/pull/288))
- The seconds for the sound during holds are set with a stepper under the setting, instead of a small field in the same line as the switch; tapping anywhere on a switch row toggles it ([#287](https://github.com/WildeBeast2521/kalimory/pull/287))
- Sets done with band or machine assistance no longer count toward a progression's move-on standard or its progress; they still show as your last session and start the step ([#286](https://github.com/WildeBeast2521/kalimory/pull/286))
- Search in Exercises and groups, Progress and every exercise picker also finds a group by its name, ignores accents and Arabic short vowels, and matches every word you type in any order; each result in a picker shows its group, and the best match comes first ([#282](https://github.com/WildeBeast2521/kalimory/pull/282))
- Searching Programs and Intervals also finds them by the exercises they hold, and says which ones ("Includes Dips") when the name itself did not match ([#283](https://github.com/WildeBeast2521/kalimory/pull/283))
- Backups are saved in a new format that can hold warm-up sets and effort ratings; earlier versions of the app cannot restore them ([#259](https://github.com/WildeBeast2521/kalimory/pull/259))

### Fixed
- The Restart set, Skip set and Skip exercise buttons no longer touch each other or the main button, and the vibration asks the phone as an alarm-type cue so a touch-feedback or media setting cannot silence it ([#293](https://github.com/WildeBeast2521/kalimory/pull/293))
- The vibrations when a set is done and with the last countdown beeps use the phone's vibrator, so they work whatever the touch-feedback setting is. This adds the `VIBRATE` permission, which Android grants at install ([#293](https://github.com/WildeBeast2521/kalimory/pull/293))
- The reasons CSV and Share imports give for a line they cannot read or an item they skip, and the Share export and import messages, are shown in the app's language instead of English ([#292](https://github.com/WildeBeast2521/kalimory/pull/292))
- Screen readers get what they were missing: each graph says its date range, latest and highest value, a catalogue step badge says "Step 3", the interval editor's drag handle says what it does, and a history entry's exercise name is a full-size target that says it filters ([#291](https://github.com/WildeBeast2521/kalimory/pull/291))
- Ending a timed set with Complete below its target plays the finish sound too, as reaching the target does ([#290](https://github.com/WildeBeast2521/kalimory/pull/290))
- Renaming a group to a name another group already has says so, instead of a general error ([#290](https://github.com/WildeBeast2521/kalimory/pull/290))
- A new exercise with a target no longer gets a Difficulty of 5 that nobody chose ([#290](https://github.com/WildeBeast2521/kalimory/pull/290))
- Pressing Complete on a counted set, which has no timer to announce it, plays the finish sound ([#290](https://github.com/WildeBeast2521/kalimory/pull/290))
- A set in a program that was skipped and later done is no longer both done and skipped, and Skip on a rest between sets no longer starts a countdown ([#289](https://github.com/WildeBeast2521/kalimory/pull/289))
- The vibration that confirms a finished set also plays after the last set and when there is no rest, not only before a rest ([#289](https://github.com/WildeBeast2521/kalimory/pull/289))
- The start countdown runs only before the first set, after a retry and after a jump, not again after every rest, so the "go" cue no longer plays twice between sets ([#289](https://github.com/WildeBeast2521/kalimory/pull/289))
- The unselected options in a choice row, such as Theme, can be told apart from the card behind them in the dark theme ([#288](https://github.com/WildeBeast2521/kalimory/pull/288))
- At large text sizes, the interval editor's timer settings and the stepper rows in Log a past workout no longer clip their units or split words: the label moves above the stepper ([#287](https://github.com/WildeBeast2521/kalimory/pull/287))
- At large text sizes, the Programs, Intervals and To Do lists keep names readable: the Start and other buttons move under the text instead of squeezing a name into a few letters per line ([#287](https://github.com/WildeBeast2521/kalimory/pull/287))
- The workout and program setup screens fit at large text sizes: switches stay on their cards, buttons show their full text, the program setup's steppers are no longer squeezed, and the numbers in the small boxes are no longer clipped ([#287](https://github.com/WildeBeast2521/kalimory/pull/287))
- Progress graphs: holds no longer show a volume chart or volume statistics (seconds times kilograms meant nothing), "Weekly change" compares the last 7 days with the 7 before whatever period is chosen, and a one-sided exercise is charted as right and left even when a day's first set has no left value ([#287](https://github.com/WildeBeast2521/kalimory/pull/287))
- The − and + step buttons are named for TalkBack ("One fewer", "One more") and have a full-size touch target even where the circle is drawn small, as in the program setup ([#287](https://github.com/WildeBeast2521/kalimory/pull/287))
- The calendar's month title follows your language's own order and script, and one-sided sets on Today and in the copied summary use your language's letters for right and left instead of English R and L ([#287](https://github.com/WildeBeast2521/kalimory/pull/287))
- The program overview's status bar icons are readable in the light theme ([#287](https://github.com/WildeBeast2521/kalimory/pull/287))
- Targets on the Progressions tab are judged over all your history by the same rule as the progression cards, instead of a hidden one-week filter and a formula where one big set could clear a target of several sets; the day strip shows the last month ([#286](https://github.com/WildeBeast2521/kalimory/pull/286))
- A negative distance, which the app lets you enter, no longer stops a records CSV from importing, and backups no longer report it as a problem ([#286](https://github.com/WildeBeast2521/kalimory/pull/286))
- The Favorite card in Exercises and groups no longer offers Rename and Delete, which did nothing while reporting success ([#286](https://github.com/WildeBeast2521/kalimory/pull/286))
- An exercise's target can no longer be saved with only its sets or only its reps filled in; the missing one is marked ([#286](https://github.com/WildeBeast2521/kalimory/pull/286))
- Exercises you sometimes do with weight still get new personal bests for their sets without it, and a weight of 0 kg counts as no weight ([#286](https://github.com/WildeBeast2521/kalimory/pull/286))
- Editing an exercise keeps its level: turning its target off no longer erases the level, and an exercise without a level no longer gets level 1 when saved ([#286](https://github.com/WildeBeast2521/kalimory/pull/286))
- Turning off Start countdown or Rest between sets in Settings now works: workouts no longer count down 5 seconds or rest 4 minutes anyway, and programs no longer count down before each set ([#286](https://github.com/WildeBeast2521/kalimory/pull/286))
- Restoring a backup shows how many sets it holds, counting workouts saved in Kalimory, where it showed only records from older versions, often 0, right before replacing your data; the export and restore messages count the same way ([#286](https://github.com/WildeBeast2521/kalimory/pull/286))
- Exercises and groups with long names, such as catalogue steps in German or Russian, can be edited and saved again; names may now be up to 60 characters, groups 50 and descriptions 200 ([#286](https://github.com/WildeBeast2521/kalimory/pull/286))
- Searching in Exercises and groups no longer offers to drag exercises into a new order, which saved the wrong order for the group, or shows a group menu that did nothing ([#279](https://github.com/WildeBeast2521/kalimory/pull/279))
- Typing in a field near the bottom of a screen, such as an exercise's description, keeps the field just above the keyboard instead of moving it to the top with empty space below it, and top bars stay on screen while you type ([#281](https://github.com/WildeBeast2521/kalimory/pull/281))

## [1.1.0] - 2026-10-31

### Added
- Edit a whole saved workout from Progress › List: change its date, time, comment and sets, add or remove sets and exercises, and save everything at once ([#200](https://github.com/WildeBeast2521/kalimory/pull/200))
- After a crash, the app offers on its next start to share a report of the error through the share sheet, or to delete it; the report stays on the phone and is never sent by itself ([#192](https://github.com/WildeBeast2521/kalimory/pull/192))

### Changed
- The workout notification shows your progress: the exercise or routine, the set or round, the reps counted against your goal, the time left of a rest, hold or countdown, and a bar for the whole workout; it updates quietly in place instead of adding notifications ([#217](https://github.com/WildeBeast2521/kalimory/pull/217))
- Restoring a full backup first asks you to save a backup of your current data, and only continues once that backup is saved and checked; with no data on the phone it restores straight away ([#243](https://github.com/WildeBeast2521/kalimory/pull/243))

### Fixed
- With Android's largest font size, labels stay whole: the navigation bar, the Progress tabs and calendar, the rest timer's buttons and the settings' choices no longer break words or cut them off, and long program and exercise names in lists take two lines ([#222](https://github.com/WildeBeast2521/kalimory/pull/222))
- Each day of the week on Today is easier to tap: on a small phone every day now has a full-size touch target ([#220](https://github.com/WildeBeast2521/kalimory/pull/220))
- The app no longer closes when a workout ends a step and starts the next one in quick succession ([#217](https://github.com/WildeBeast2521/kalimory/pull/217))
- In auto mode, ending a set early with Complete asks for the value to save, as manual mode does, instead of saving the count so far; reaching the target still moves on by itself ([#216](https://github.com/WildeBeast2521/kalimory/pull/216))
- In Chinese, the question before removing a ToDo item shows the item's name in quotes ([#209](https://github.com/WildeBeast2521/kalimory/pull/209))
- The share preview puts a space before the count of automatically included exercises, and several Russian, Ukrainian and Arabic texts are corrected, such as the Russian and Ukrainian names for the L-sit ([#202](https://github.com/WildeBeast2521/kalimory/pull/202))
- Exercise targets say "1 rep" for a single repetition, with the right form in Arabic, Spanish and Ukrainian too ([#199](https://github.com/WildeBeast2521/kalimory/pull/199))
- Counts read correctly in every language, such as "1 set" instead of "1 sets", with the right word form for each number in Arabic, Russian and Ukrainian ([#198](https://github.com/WildeBeast2521/kalimory/pull/198))
- French labels put a space before the colon, as French typography does, and the exercise search and import lists end in a proper ellipsis (…) in every language ([#197](https://github.com/WildeBeast2521/kalimory/pull/197))
- Two workouts saved in the same minute show as separate cards in History, so editing or deleting one no longer changes the other ([#196](https://github.com/WildeBeast2521/kalimory/pull/196))
- The Progressions tab label shows in full on narrow phones in every language, instead of being cut off ([#195](https://github.com/WildeBeast2521/kalimory/pull/195))
- A program shows the same estimated time in the Train and To Do lists as on its start screen, including after a workout changes what it will open with ([#178](https://github.com/WildeBeast2521/kalimory/pull/178))
- Today's weekly set count no longer counts the last round of a finished interval workout twice ([#226](https://github.com/WildeBeast2521/kalimory/pull/226))
- A backup made while a workout is being saved can always be restored ([#227](https://github.com/WildeBeast2521/kalimory/pull/227))
- Importing records from CSV refuses dates, times and numbers the app cannot read, and imports a row repeated in the file only once ([#227](https://github.com/WildeBeast2521/kalimory/pull/227))
- Groups added by a CSV import or a shared file appear after your existing groups instead of at the top ([#227](https://github.com/WildeBeast2521/kalimory/pull/227))
- The app no longer crashes when a workout screen closes after the app has been in the background for a while ([#230](https://github.com/WildeBeast2521/kalimory/pull/230))
- A new group always appears after your existing groups, also after you have deleted one ([#231](https://github.com/WildeBeast2521/kalimory/pull/231))
- Moving exercises quickly in the library no longer leaves two of them in the same place ([#231](https://github.com/WildeBeast2521/kalimory/pull/231))
- A quick double tap on a button that saves and closes a screen, such as "Record workout", no longer saves the workout twice ([#238](https://github.com/WildeBeast2521/kalimory/pull/238))
- Today, To Do and the calendar show the new day when you open the app the morning after leaving it open, instead of yesterday's week and to-dos ([#239](https://github.com/WildeBeast2521/kalimory/pull/239))
- Tapping Save twice in the program or interval editor no longer saves the program twice, and a save that is interrupted or fails leaves the program as it was ([#242](https://github.com/WildeBeast2521/kalimory/pull/242))
- Deleting an exercise asks for confirmation only once its own number of records is shown ([#242](https://github.com/WildeBeast2521/kalimory/pull/242))
- A group created by adding a catalogue exercise appears after your existing groups ([#242](https://github.com/WildeBeast2521/kalimory/pull/242))
- The workout notification is shown in the language chosen in Settings, not the phone's language ([#243](https://github.com/WildeBeast2521/kalimory/pull/243))
- The round badge on loop sets in the program overview is shown in your language instead of always "R" ([#244](https://github.com/WildeBeast2521/kalimory/pull/244))

## [1.0.2] - 2026-10-07

### Changed
- The app is about a third of its former size (4.5 MB instead of 14 MB) ([#145](https://github.com/WildeBeast2521/kalimory/pull/145))

### Fixed
- Single-exercise workouts say "Get ready" before a set and "Rest" between sets, like programs and intervals ([#145](https://github.com/WildeBeast2521/kalimory/pull/145))

## [1.0.1] - 2026-10-05

### Changed
- Today and Train use one start card for every case (resume, next up, start a workout), and every Start button shows a play icon ([#143](https://github.com/WildeBeast2521/kalimory/pull/143)) ([#144](https://github.com/WildeBeast2521/kalimory/pull/144))
- AMOLED cards use the Dark theme's greys on a true-black page ([#143](https://github.com/WildeBeast2521/kalimory/pull/143)) ([#144](https://github.com/WildeBeast2521/kalimory/pull/144))
- Labels and titles across the app use sentence case ([#143](https://github.com/WildeBeast2521/kalimory/pull/143))
- The startup profile is regenerated for the current screens, so the app opens faster ([#143](https://github.com/WildeBeast2521/kalimory/pull/143))

## [1.0.0] - 2026-10-04

Kalimory is a fork of Calisthenics Memory with its own name, application ID (`io.github.wildebeast2521.kalimory`) and icon. It installs beside the original app; move your data with a complete backup.

### Added
- **Today**: this week at a glance, what is due, suggestions from your progressions, a weekly goal, and a start-workout button for every kind of workout
- **Exercise catalogue**: 157 steps in 29 progression chains, with form cues, a muscle map, equipment, and starting and move-on standards, in all ten languages
- **Progressions**: where you stand in each chain you follow, when you are ready for the next step, and the dates you started and met each step
- **Workout summary** after every workout, with totals and new personal bests
- Log a past workout with several exercises at once
- Restore from a recovery file inside the app
- A welcome guide on first launch
- New workout sounds that ring out softly, and an optional vibration when a set is done
- A true-black AMOLED theme beside Follow system, Light and Dark
- Every language complete, including Russian and Arabic (right-to-left)

### Changed
- A complete redesign in Material 3 Expressive: four destinations (Today, Train, Progress, Library), one workout flow, calm colours with optional wallpaper colours, wavy progress indicators, connected button groups, flexible top bars and a floating rest toolbar
- Workout timers survive the app being stopped and resume where they left off
- Backups are written and restored atomically and validated before import
- Import shows everything a backup replaces and asks twice, offering a backup of the current data
- Workouts no longer add an automatic comment ("Workout Mode", "【Program】") to what you save

### Removed
- The Challenge tab, replaced by Progressions

## [Calisthenics Memory 1.26.0] - 2026-07-20

### Added
- **Explanation text for the bulk-apply options** (Program/Exercise/Previous) on the program confirmation screen

### Changed
- **Community share export**: the exercise list now shows badges (favorite, level, type, tracking options, challenge) and follows your custom sort order

### Fixed
- Favorite exercises appeared twice in the challenge tab exercise picker
- "Previous" prefill inflated set counts for exercises inside loops ([GitHub #18](https://github.com/Gonbei774/CalisthenicsMemory/issues/18))
- Level and several other labels were hardcoded in English and now appear translated (Ukrainian, Chinese, Spanish, French, Italian)
This release includes translation contributions from @gallegonovato (Spanish) and @gl0bix (German).

## [Calisthenics Memory 1.25.1] - 2026-06-30

### Fixed
- **Loop execution order**: each round now completes all of its exercises before moving to the next round (previously, after changing values or set counts, one exercise was run across all rounds first) ([GitHub #18](https://github.com/Gonbei774/CalisthenicsMemory/issues/18))
This release includes translation contributions from @SomeTr (Ukrainian).

## [Calisthenics Memory 1.25.0] - 2026-06-28

### Added
- **Clear-days heat strip** on the challenge tab, showing cleared/total days at a glance

### Changed
- **Single workout setup screen** redesigned with round stepper buttons
This release includes translation contributions from @SomeTr (Ukrainian).

## [Calisthenics Memory 1.24.0] - 2026-06-22

### Added
- **Per-set weight/distance/assistance input** when completing a set in manual workout mode
- **"Set to target"** option in the record confirm dialog
- **Auto-scroll to the next set** after completing a set in record mode

### Changed
- **Record option chips** (weight/distance/assistance) shown on the exercise list
- **Finish and save** during the prep timer or rest period in single mode
- Program mode prefills the set count to match the previous record
- Edit/delete actions consolidated into the ⋮ menu (exercise creation and record list)
- Exercise description limit raised from 60 to 120 characters; input field expanded from 3 to 5 lines

### Fixed
- Crash when recording a unilateral exercise that has a previous record
- Could not move an exercise out of a loop in the program editor
This release includes translation contributions from @SomeTr (Ukrainian) and @gallegonovato (Spanish).

## [Calisthenics Memory 1.23.0] - 2026-06-08

### Added
- **Redesigned workout executing screens** for both single and program modes
- **Max weight progression chart** in the graph view
- **Search bar** on program and interval list screens
- **Per-set current-set indicator** on the record screen
- **Exercise delete dialog** now shows record count and program/interval usage
- **"Add New Exercise to Group"** menu item in the group menu
- **Arabic (ar) translation template**

### Fixed
- Support RFC 4180 quoted fields in CSV import/export (#93)
- Default to the Previous tab on program confirm when prefill is applied (#89)
- Merge same-exercise sessions per day in calendar summary
- Use 0 kg baseline for the max weight chart Y-axis
This release includes contributions from @gallegonovato, @SomeTr, @nautilusx, and @unsealed211.

## [Calisthenics Memory 1.22.0] - 2026-04-30

### Added
- **Calendar heatmap** showing daily activity intensity in record view
- **Calendar stats summary card** with totals for the filtered period
- **Calendar covers the full filtered period** in monthly grid
- **Default record view** changed to one week on open
- **Weight/distance/assistance input** in program mode (Confirm/Result/Navigation screens)
- **Inline value editing** in program navigation sheet
- **Tap status icons** in program navigation to toggle completion
- **Multi-select bulk exercise add** in program edit screen
- **Estimated time** displayed on To Do cards

### Changed
- Refreshed input UX for record mode and program confirm screen (label placement, auto-scroll, value carry-over)
- Unified navigation stepper button color with theme color
- TalkBack accessibility on stepper buttons
- Calendar stats card fully localized (i18n)

### Fixed
- Incorrect total set count on program mode result screen
This release includes translation contributions from @gallegonovato (Spanish) and @SomeTr (Ukrainian).

## [Calisthenics Memory 1.21.0] - 2026-04-21

### Added
- **Per-set tracking** for weight, distance, and assistance values
- **Search functionality** in exercise creation screen
- **"Add another set"** button on single-mode result screen
- **Estimated program duration** displayed on edit and preview screens

### Changed
- Migrated sound effects from ToneGenerator to SoundPool
- Unified circular timer font size to 80sp across all workout modes
- Allow 0 as rest interval value in exercise settings
- Hide rest time input for single-exercise interval programs
- Removed Cancel/Discard buttons from workout result screens
- Removed clear button from repeat days dialog

### Fixed
- Repeating completion alarm in single isometric manual mode
- Exercise selection order in interval add dialog (#40)
This release includes translation contributions from @lejun (French) and @SomeTr (Ukrainian).

## [Calisthenics Memory 1.20.0] - 2026-03-15

### Added
- **Tap-to-pause timer** - Tap the timer to pause/resume, replacing the pause button
- **Previous session value display** - Show last session's value next to the target on workout screens
- **Redo current set** in program mode

### Changed
- Unified timer layout across all workout modes (240dp, status labels removed)
- Streamlined workout button layout with navigation sheet
- Center-aligned reps counter for long translations

### Fixed
- Redo skipping completed sets in unilateral exercises
- Next exercise display showing completed sets during redo
- Checkmark visibility for long exercise names in challenge view (#39)
This release includes contributions from @Leoni, @gallegonovato, @nautilusx, @komeko, @SomeTr, and @scream.

## [Calisthenics Memory 1.19.0] - 2026-02-15

### Added
- **Community Share** - Export and import exercises, programs, and intervals as JSON files
  - Share your workout configurations with other users
  - Preview imported data before applying
  - Automatic backup prompt before importing
- **GROUP type in ToDo** - Manage tasks by exercise group
  - Add entire groups to your ToDo list
  - Group-level checkbox to select all exercises at once
- **Group reordering** with drag-and-drop in exercise management screen
- **Confirmation dialog for ToDo swipe-to-delete** to prevent accidental deletion
- **Per-exercise round completion** displayed in interval record view
- **Start button on interval workout confirm screen** for quicker access
- **Description text for Dynamic/Isometric exercise type selection**
- **50MB file size limit on import** to prevent out-of-memory crashes

### Changed
- **Settings screen reorganized** into separate sections (Backup, CSV Data Management, Share Hub)
- **SAF file picker** for pre-import backup instead of auto-saving to Downloads
- **Adaptive ScrollableTabRow** for better multi-language tab layout support

### Fixed
- Theme switch causing app to lose current screen state and return to home
- Navigation state not preserved across Activity recreation
- Interval screen briefly showing and beeping when interval is 0 seconds
- ToDo add dialog tab layout and content alignment
This release includes contributions from @SomeTr and @nautilusx.

## [Calisthenics Memory 1.18.0] - 2026-02-12

### Added
- **Interval mode** - Create timed work/rest cycles with customizable rounds
  - Batch exercise selection, prepare countdown, skip, sound notifications
  - Swipe-to-delete, round grouping, completion screen with comments
  - Interval records integrated into record list view
- **Calendar view tab** for browsing records
  - Sunday-start, chronological order, grid borders, weekly view
  - Period filter with out-of-range date graying and full record display
- **Programs and intervals in ToDo list**
  - Auto-remove on completion, mode selection dialog
- **Day-of-week repeat for ToDo tasks**
- **ToDo tasks in JSON backup and import** (v8)
- **Interval data in JSON backup and import** (v7)
- **Exercise description field** (max 60 chars)
- **Swipe navigation between record view tabs**

### Changed
- Calendar period filter: gray out out-of-range dates, show all records below
- Unified "Start" button translations and ToDo translations for all languages
- Various UI refinements (toggle buttons, timer layout, prepare timer, etc.)

### Fixed
- Long-press on drag handle triggering repeat dialog
This release includes contributions from @SomeTr.

## [Calisthenics Memory 1.17.1] - 2026-02-08

### Changed
- Graph type buttons now scroll horizontally
- Clearer auto mode description text

### Fixed
- Assistance tracking not included in backup/export
- Assistance graph Y-axis now starts from 0kg
This release includes contributions from @nautilusx and @SomeTr.

## [Calisthenics Memory 1.17.0] - 2026-02-02

### Added
- **Light mode with user-selectable theme option**
  - Choose between Dark, Light, or System default
- **Assistance tracking for band-assisted exercises** (Issue #15)
  - Track band assistance level for exercises like pull-ups
  - Assistance chart displayed alongside main progress chart

### Fixed
- Light mode UI visibility issues (text, buttons, dialogs)
- Assistance chart Y-axis label overlapping with X-axis
- Assistance chart X-axis now aligned with main chart date range
- Exercise type labels now translatable on Add/Edit screen (Issue #28)
- Auto Mode description not updating based on switch state (Issue #25)
This release includes contributions from @nautilusx, @SomeTr, and @balaraz.

## [Calisthenics Memory 1.16.1] - 2026-01-20

### Fixed
- App state resetting when rotating the device
This release includes contributions from @SomeTr.

## [Calisthenics Memory 1.16.0] - 2026-01-19

### Added
- **Loop feature for Program mode** (Issue #21)
  - Group exercises to repeat multiple rounds
  - Drag-and-drop reordering for loops and exercises within loops
  - Round information displayed during execution
  - Loop support in JSON import/export
- **Ukrainian language support**
- **Exercise search on all screens**
  - Relevance-based ranking for better results

### Changed
- Navigation UX with discard confirmation dialog
- Overall workout progress display (replaces per-exercise set numbers)
- Loop display in navigation sheet and edit screen

### Fixed
- Crash when saving loop workouts in result screen
- Loops now copied when duplicating programs
- Exercise display numbers after reordering
- Loop info preserved when using autofill in preview screen
- Pause function now correctly stops timers in training exercises
This release includes contributions from @unsealed211, @SomeTr, and @balaraz.

## [Calisthenics Memory 1.15.0] - 2025-12-31

### Added
- **Program Mode Navigation**
  - Save & Exit option
  - Jump to exercise
  - Redo set
  - Finish early
- **Program Confirmation Screen improvements**
  - Previous values display
  - Collapsible UI
  - Bulk adjustments

## [Calisthenics Memory 1.14.1] - 2025-12-14

### Fixed
- **JSON import now preserves program data** (Issue #8)
  - Program configurations are now included in backup/restore
  - Importing backups no longer deletes program data

## [Calisthenics Memory 1.14.0] - 2025-12-14

### Added
- **Program duplication feature**
  - Long-press program to access context menu
  - Duplicate creates a copy with "(Copy)" suffix
- **Pre-start editing in Program mode**
  - Edit sets and interval for each exercise in confirm screen
  - Adjustments apply to current session only
- **"Previous Record" button in Program mode**
  - Apply previous training record values with one tap
- **UI improvements for Program edit screen**
  - Auto-scroll to newly added exercise
  - "Add exercise" button fixed at bottom of screen
  - Delete confirmation dialog for programs

### Changed
- Swipe-to-delete animation in program edit screen
- Program/Challenge buttons now update set count along with target values

### Fixed
- Save process stability (race condition resolved)
- Interval settings now saved correctly (was defaulting to 60s)
- Start countdown now respects program settings (ignores global setting)
- Program screen accent colors unified with workout theme

## [Calisthenics Memory 1.13.0] - 2025-12-13

### Added
- **Program feature for multi-exercise routines**
  - Create and save programs with multiple exercises
  - Execute exercises in sequence with automatic progression
  - Timer ON mode: Auto-timed workouts with countdown
  - Timer OFF mode: Self-paced workouts with manual completion
  - Support for Pairs and Triplets via duplicate exercise registration
  - Configurable rest intervals between sets
  - Complete result screen with editable values

## [Calisthenics Memory 1.12.0] - 2025-12-11

### Added
- **Auto-fill previous record feature**
  - Automatically fills the previous record value when recording sets
  - Reduces manual input for consistent training

### Fixed
- **Today's Workout section scroll**
  - Section now scrolls when content is long
  - "View all records" button always accessible

## [Calisthenics Memory 1.11.0] - 2025-12-07

### Added
- **To Do feature for planning workouts**
  - Add exercises to your list and manage your workout plan
  - Reorder tasks by drag-and-drop
  - Swipe to delete tasks
  - Jump directly to Record or Workout screen from each task

### Changed
- Simplified record list UI

## [Calisthenics Memory 1.10.0] - 2025-12-05

### Added
- **Distance graph with dual Y-axis display**
  - View distance data alongside reps/time on the graph
  - Invert toggle for exercises where greater distance means higher difficulty
  - Distance scale fixed across all time periods for consistent comparison
- **Volume graph for weight tracking exercises**
  - Daily training volume calculated as reps × weight (kg)
  - Separate left/right display for unilateral exercises
- **Weight statistics in statistics summary**
  - Total volume, max/avg daily volume, max/avg weight
  - Left/right breakdown for unilateral exercises

### Changed
- Training record editing now allows distance and weight value changes
- Workout settings screen now scrollable for better accessibility
- Statistics summary UI simplified for better internationalization support

## [Calisthenics Memory 1.9.0] - 2025-12-04

### Added
- **Distance and weight tracking for exercises**
  - Record distance (cm) and weight (kg) per exercise
  - Enable tracking per exercise in exercise settings
- **"Keep Screen On" option for workout mode**
  - Prevents screen from turning off during workouts
  - Toggle available in Settings

### Changed
- **Timer reliability with Foreground Service**
  - Timer continues accurately even when screen is off
  - More reliable background operation

## [Calisthenics Memory 1.8.1] - 2025-11-29

### Fixed
- **Timer stops when screen is off**
  - Added WakeLock to keep timer running in background
  - Ensures workout timer continues even with screen off

## [Calisthenics Memory 1.8.0] - 2025-11-29

### Added
- **LED flash notification for workout mode**
  - Camera flash blinks when workout sets complete
  - Visual notification even when phone is silent

### Changed
- **Redesigned app info section in Settings**
  - Improved layout with cleaner organization
  - Better visual hierarchy
- Updated license screen with JetBrains KMP and Reorderable library entries

## [Calisthenics Memory 1.7.1] - 2025-11-26

### Fixed
- **Reproducible build for F-Droid**
  - Excluded timestamp from AboutLibraries metadata
  - Fixes build verification failure on F-Droid and IzzyOnDroid

## [Calisthenics Memory 1.7.0] - 2025-11-26

### Added
- **Exercise reordering feature**
  - Reorder exercises within groups using up/down arrow buttons
  - Display order persisted in database (`displayOrder` field)
  - Reordering disabled in Favorites group (to preserve original group order)
- **Per-exercise timer settings**
  - Configure rest interval per exercise (overrides global setting)
  - Configure rep duration per exercise for Dynamic exercises
  - Timer settings shown in full-screen exercise edit dialog
- **Open-source licenses display**
  - View third-party library licenses from Settings > App Info
  - Uses AboutLibraries for accurate license information

### Changed
- **Manual "Apply Exercise Settings" button**
  - Replaced auto-fill feature with explicit button
  - Available in both Record and Workout screens
  - More predictable user experience
- **Full-screen exercise edit dialog**
  - Exercise add/edit now uses full-screen dialog
  - Better keyboard handling with `imePadding`
  - Form sections organized in cards
- **Set interval toggle in Settings**
  - ON/OFF toggle for set interval feature
  - Maximum value limited to 600 seconds (10 minutes)
  - Note about per-exercise settings taking priority
- Database schema version updated to 10 (added `displayOrder`, `restInterval`, `repDuration` fields)
- CSV export format updated to 11 columns (backward compatible import)
- Removed `RecordPreferences.kt` (replaced by manual apply button)

## [Calisthenics Memory 1.6.0] - 2025-11-24

### Added
- **Home screen dashboard**
  - Display today's training records on home screen
  - Long-press to copy records to clipboard (format: "Exercise: reps/reps/reps")
- **Auto-fill target value feature**
  - Automatically fill target value in record input screen
  - New toggle in Settings to enable/disable this feature
- **Italian language support**
  - Added Italian translation
  - Now supports 7 languages: English, Japanese, German, Spanish, French, Chinese, Italian

### Changed
- **Home screen redesign**
  - Reordered buttons (Record button moved to top)
  - Added "View all records" link
  - Increased title size and spacing
  - Centered content layout
- **Workout settings enhancement**
  - Added enable/disable toggles for preparation time and rep duration
  - Unified dialog colors to orange theme

## [Calisthenics Memory 1.5.0] - 2025-11-19

### Added
- **Customizable workout timer settings**
  - Configure preparation time duration
  - Configure rep duration for isometric exercises
  - Adjustable settings in Settings screen

### Changed
- Enhanced app icon quality (converted from WebP to PNG format)
- Simplified README and documentation structure
- Removed redundant multi-language README files
- Streamlined screenshot organization
- UI/UX refinements across the app

## [Calisthenics Memory 1.4.0] - 2025-11-15

### Changed
- **Comprehensive CSV import/export enhancement**
  - Previously: Only training records could be exported/imported
  - Now: Full data backup including exercises, groups, and training records
  - Automatic format detection (supports Japanese/English/other language headers)
  - Data preview before import
  - Confirmation dialog before overwriting existing data
  - Export with data verification
- **Enhanced backup/import functionality**
  - Added confirmation dialog before import (warns about data overwrite)
  - Display result messages for backup and import operations
  - Improved user experience with clearer feedback
- **Complete multi-language support**
  - Full support for 6 languages (English, Japanese, German, Spanish, French, Chinese)
  - Added CSV-related strings for all languages
  - Fixed ViewModel messages to follow language changes
- **Workout alarm enhancement**
  - Triple beep pattern for set completion notifications

### Fixed
- Fixed language setting not applied to ViewModel snackbar messages

## [Calisthenics Memory 1.3.0] - 2025-11-13

### Added
- In-app language selection feature - change language directly from Settings
- Extended existing period filter to Challenge tab
- Training days count display for each period

### Changed
- Fixed favorite group name to support language switching
- Enhanced challenge tab UI consistency and selection colors
- Fixed achievement rate calculation logic

## [Calisthenics Memory 1.2.0] - 2025-11-09

### Added
- Favorite exercise feature with badge display
  - Mark exercises as favorites with star icon
  - Favorites displayed in dedicated group at top of exercise list
  - Star prefix (★) shown in exercise selection screens

### Changed
- Graph data point visibility with smaller and more transparent markers
- UI consistency across workout and exercise setup screens
- Badge styling for better visual consistency
- Overall UI polish and refinement
- Database schema version updated to 9 (added `isFavorite` field to Exercise table)

## [Calisthenics Memory 1.1.0] - 2025-11-09

### Added
- CSV import/export feature for training records
- Settings screen with categorized sections

### Changed
- UI compactness for Japanese text
- Graph layout and display area balance
- Settings screen organization

### Fixed
- Export data initialization bug
- String format warnings

## [Calisthenics Memory 1.0.0] - 2025-11-08

### Added
- Initial release
- Training record management (date, time, sets, reps/seconds)
- Unilateral/Bilateral exercise support
- View records with 3 tabs (List, Graph, Challenge)
- Workout feature with automatic guidance
- Challenge achievement evaluation system
- Data export/import (JSON format)
- Multi-language support (Japanese, English)
- Completely offline, privacy-focused design

[Unreleased]: https://github.com/WildeBeast2521/kalimory/compare/v1.7.0...HEAD
[1.7.0]: https://github.com/WildeBeast2521/kalimory/compare/v1.6.0...v1.7.0
[1.6.0]: https://github.com/WildeBeast2521/kalimory/compare/v1.5.0...v1.6.0
[1.5.0]: https://github.com/WildeBeast2521/kalimory/compare/v1.4.1...v1.5.0
[1.4.1]: https://github.com/WildeBeast2521/kalimory/compare/v1.4.0...v1.4.1
[1.4.0]: https://github.com/WildeBeast2521/kalimory/compare/v1.3.1...v1.4.0
[1.3.1]: https://github.com/WildeBeast2521/kalimory/compare/v1.3.0...v1.3.1
[1.3.0]: https://github.com/WildeBeast2521/kalimory/compare/v1.2.1...v1.3.0
[1.2.1]: https://github.com/WildeBeast2521/kalimory/compare/v1.2.0...v1.2.1
[1.2.0]: https://github.com/WildeBeast2521/kalimory/compare/v1.1.2...v1.2.0
[1.1.2]: https://github.com/WildeBeast2521/kalimory/compare/v1.1.1...v1.1.2
[1.1.1]: https://github.com/WildeBeast2521/kalimory/compare/v1.1.0...v1.1.1
[1.1.0]: https://github.com/WildeBeast2521/kalimory/compare/v1.0.2...v1.1.0
[1.0.2]: https://github.com/WildeBeast2521/kalimory/compare/v1.0.1...v1.0.2
[1.0.1]: https://github.com/WildeBeast2521/kalimory/compare/v1.0.0...v1.0.1
[1.0.0]: https://github.com/WildeBeast2521/kalimory/releases/tag/v1.0.0
[Calisthenics Memory 1.26.0]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.26.0
[Calisthenics Memory 1.25.1]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.25.1
[Calisthenics Memory 1.25.0]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.25.0
[Calisthenics Memory 1.24.0]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.24.0
[Calisthenics Memory 1.23.0]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.23.0
[Calisthenics Memory 1.22.0]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.22.0
[Calisthenics Memory 1.21.0]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.21.0
[Calisthenics Memory 1.20.0]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.20.0
[Calisthenics Memory 1.19.0]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.19.0
[Calisthenics Memory 1.18.0]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.18.0
[Calisthenics Memory 1.17.1]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.17.1
[Calisthenics Memory 1.17.0]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.17.0
[Calisthenics Memory 1.16.1]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.16.1
[Calisthenics Memory 1.16.0]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.16.0
[Calisthenics Memory 1.15.0]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.15.0
[Calisthenics Memory 1.14.1]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.14.1
[Calisthenics Memory 1.14.0]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.14.0
[Calisthenics Memory 1.13.0]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.13.0
[Calisthenics Memory 1.12.0]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.12.0
[Calisthenics Memory 1.11.0]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.11.0
[Calisthenics Memory 1.10.0]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.10.0
[Calisthenics Memory 1.9.0]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.9.0
[Calisthenics Memory 1.8.1]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.8.1
[Calisthenics Memory 1.8.0]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.8.0
[Calisthenics Memory 1.7.1]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.7.1
[Calisthenics Memory 1.7.0]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.7.0
[Calisthenics Memory 1.6.0]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.6.0
[Calisthenics Memory 1.5.0]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.5.0
[Calisthenics Memory 1.4.0]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.4.0
[Calisthenics Memory 1.3.0]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.3.0
[Calisthenics Memory 1.2.0]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.2.0
[Calisthenics Memory 1.1.0]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.1.0
[Calisthenics Memory 1.0.0]: https://codeberg.org/Gonbei774/CalisthenicsMemory/releases/tag/v1.0.0
