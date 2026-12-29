# UX specification

How Kalimory behaves and why. It covers what each part of the app does and the rules a change has to keep.
Exact colours, sizes and timings live in the code, in `ui/design` and `ui/theme`.

---

## 1. Context of use

The rule: **training wins.** Kalimory is used in four situations, and when their needs conflict the screen is built
for the one where the person is out of breath and two metres away.

| Situation | Where the phone is | What the screen has to do |
|---|---|---|
| Planning | In the hand | Clear structure and quick edits |
| Training | On the floor or a bench | Huge numbers, one obvious next action, big targets, sound and vibration |
| Looking back | In the hand, afterwards | Show progress and honest numbers |
| Glancing | Home screen or notification shade | One fact and one action |

What follows from it:

- **The next action is the biggest thing on the screen.**
- **One thing at a time.** A set asks for nothing but the set. Ratings and corrections wait for rest or review.
- **Function is never traded for looks.** Expressive motion and shape belong to moments such as a finished set or a
  personal best. Lists, settings and forms stay quiet and familiar.
- **Progressions guide and never stop anyone.** Every step of every ladder can be started. A suggestion never
  changes a program or a target by itself.
- **Honest numbers, warm words.** A missed day is shown neutrally. There are no streak alarms and no shaming.
- **Nothing is invented.** A time, weight or grouping that the data does not hold is left empty, not guessed.

---

## 2. Information architecture

Four destinations sit in a bottom bar on a phone and a side rail on wider screens.

| Destination | Question it answers | Holds |
|---|---|---|
| **Today** | What do I do now? | The week, what is due, suggestions, what was done |
| **Climb** | Where am I, and what is next? | Followed progressions, targets |
| **Progress** | What did I do, and am I improving? | History, charts, weekly review, year, body map, body weight |
| **Library** | What is mine? | Exercises and groups, programs, intervals, To Do, the catalogue, Settings |

A workout takes the whole screen, with no navigation bar, and back never leaves it silently. Elsewhere, back goes
one level up, and from any tab to Today.

### Today

The week runs along the top with a small pile of stones under each trained day, the planned days marked and the
weekly goal. Below it, one card offers the single most useful thing, the first that applies:

1. A workout that was interrupted or saved for later.
2. The first To Do due today.
3. The next program in the rotation.
4. After training, when nothing else is waiting: that the day is done, with nothing new pushed.
5. A button to start anything.

Then come the other things due, suggestions, what was done today and the weekly review. A section with nothing in it
does not appear. The floating button starts an **exercise**, a **program** or an **interval**, or logs a **past
workout**.

A **rotation** takes programs in turn: the next one follows the one done last. It reads only workouts that really
happened, so it needs no calendar and cannot fall behind.

---

## 3. Visual system

The design language is built from three things bodyweight training already has.

- **Stones.** Every finished set adds a stone to a small pile, so progress can be counted at a glance. A warm-up is
  hollow and a personal best is gold. Gold is used for achievements and nothing else.
- **Steps.** A progression is drawn as a rising stepped line. Steps still ahead are drawn in full, never greyed,
  because nothing is locked.
- **Ember and glacier.** Work is warm and rest is cool across the whole screen, so the phase reads from across a
  room. It is also written, so colour is never the only signal.

The components are Material 3 Expressive. The theme is Light, Dark, AMOLED or the system's choice, with a contrast
setting. Wallpaper colours are optional and off by default. They never change the work, rest and achievement
colours, and a wallpaper colour that would be hard to read is replaced by one that is not. At Medium and High contrast, wallpaper text, accents
and lines are pushed further from the page.

Type is one family, with tall, heavy digits for anything read from the floor. Each movement pattern (push, pull,
legs, core and so on) has its own shape, so an exercise is recognisable in a list before it is read.

**One behaviour everywhere.** The same kind of thing uses the same shared component on every screen: one set of
charts, sheets, lists, buttons, steppers and switches.

### The ring

Holds, rest, countdowns, intervals and rep counts share one thick ring. It is as wide as the screen allows, and the
number is as large as fits inside it. On a phone 730 dp tall or more, upright or on its side, the ring is at least 264
dp wide at normal text; only a rest that also asks how the set went may go below that, on a phone under 850 dp. One
line under the ring says the phase and the target. While a clock runs its edge ripples, and the pace tells the phase:
slow while resting, quicker when the next set is near or a hold is close to its target, flat when paused or finished.
In dark themes a soft glow sits behind it while the clock runs.

### Motion

Movement shows what changed: a set's stone drops into the pile, a section opens, a button grows into the workout,
changed digits roll. **Reduce motion** and the system's animation setting both stop it, and colour changes and the
written state carry the meaning. When the phone has animations off, Settings says so, so that a still screen is not
taken for a fault.

### Sound, touch and light

Each event has one cue, so training works without looking. Warm notes mark the work cues and a falling chime, like
ice, marks a finished set, so the ear can tell them apart. A short cue marks each of the last three seconds before a set and
before rest ends. Ticks for counted reps and timed sets are optional, as are vibration, the torch
flash and spoken cues in the phone's own offline voice. Sounds follow the media volume, which the app never raises.

---

## 4. The workout

### Setting up

One screen, not a wizard: sets, a target in reps or time, rest, and how reps are counted, filled in from last time.
Rarer fields (weight, assistance, distance, sides) wait under More options. An exercise without a rest time of its
own uses the default.

A program starts in one of four ways:

| Choice | Takes set values from |
|---|---|
| Program | What the program defines |
| Exercise | Each exercise's own target, or the program's where it has none |
| Previous | The last workout, or the program where there is no record |
| Suggested | The suggested target of each exercise, with its reason under it, or the program where there is none |

It starts on Program, and the choice is for this run only: the program itself does not change. A loop takes only the
suggested reps or time and keeps its own sets and rounds. Suggested is not offered when suggestions are turned off or
no exercise has one.

An exercise whose standard is met has a row under it, **Ready for the next step**. It opens a sheet with the step, its
target and the reason, and the choice to take it just for today or in the program from now on. The step takes only that
place, with its loop, sets and rest. Closing the sheet changes nothing. There is no row when the step is already in the
program, needs equipment the person does not have and is not among their exercises, or suggestions are turned off.

### The screen

Three zones, top to bottom: what is being done, the number that matters, and the controls. The controls sit where a
thumb reaches, at the foot of the screen: a full-width button that is always the next step, with pause, undo and the
menu just above it. The screen stays on. On a shorter phone the header and the controls take less height, so that the
number does not shrink.

| Phase | Shows | The person does |
|---|---|---|
| Countdown | A large count inside the ring | Nothing, or skips it |
| Reps | The count and the target | Counts, then presses Done |
| Hold | The time against the target | Holds, then presses Done |
| Rest | Time left and what is next | Waits, adds or removes 15 seconds, or skips |

**Counting.** Reps are counted by hand, paced by a timer, or not counted at all. A count starts at 0; with nothing counted, the
target is offered when the set is saved. A setting makes the big number
itself the button: a tap adds one and a long press takes one off. It is off by default, because a phone brushed
while getting into position would count.

**Timed sets** can wait for the person to start the clock, to leave time to get into position. They can also finish
by themselves at the target; otherwise the time runs on and counts as done.

**Saving a set.** Done asks for the number where the button was, already filled in, and saving is off while it is
empty. A second tap straight after a save is ignored, so one tap with a sweaty thumb cannot log two sets.

**Rest** asks how much was left in the last set, if that setting is on. It is optional, and it is asked here so that
it never interrupts a set. A breathing guide, off by default, lets the ring's glow swell and settle, in every theme.

**Pausing** works by the button or by tapping the ring. The play symbol sits under the number, inside the ring, and
covers no digit.

**Leaving** asks: save and leave, discard, or keep training. A saved or interrupted workout is the first thing Today
shows, and continuing it starts the unfinished set again. One started from a To Do still completes it. A run with
nothing done, or an interval result thrown away, completes nothing.

### Programs

A program moves from exercise to exercise, and the overview can jump to one, redo a set or skip it. A superset
alternates two exercises and counts in pairs. A loop repeats a block and shows its round. Before saving, the sets
are listed to check; a set left at zero is saved as skipped and does not appear in history.

### Intervals

Work and rest alternate for a set number of rounds, and the screen turns warm and cool with them. An interval
records that it was done and how far it got, not reps or time, and the app says so before it starts.

### Summary

Every workout ends on what was done: a pile of stones for each exercise, totals, and any personal best with the
value it beat. Warm-ups never count towards totals or bests. Saving opens the summary directly, it asks for nothing
more, and the totals can be shared as text.

---

## 5. Progressions and suggestions

**Climb** shows each followed progression as a ladder, with the current step and the progress to its standard. A
progression's page lists every step with its standards, muscles, form cues and what it builds on, and charts when
each step was reached. Meeting a standard marks the next step as ready. Moving on is the person's decision.

**Suggestions** always say why: what was done last time and what to aim for. Each can be dismissed for the day, a
lighter session is offered when progress has stalled, and all of them can be turned off.

The **exercise catalogue** is searched and filtered. **What I own** records the person's equipment, and the list,
search and suggestions then leave out steps that need anything else; switching everything off shows them all again.
Adding a step makes it an ordinary exercise. If the person already has one of that name, the two are linked and
nothing is duplicated.

---

## 6. Looking back

**Progress** shows one history three ways: a calendar, a list grouped by week, and graphs per exercise (reps, hold
time, volume, load or assistance per day). It leads to:

- **Weekly review**: days trained and sets, compared with the week before in words and never in red or green; new
  bests, steps mastered and sets by movement. An empty week says rest is part of training.
- **Year**: one square a day, stronger for more sets.
- **Body map**: sets a week per muscle, what was worked recently and is still recovering, what was not worked, and
  change over time. A helping muscle counts half a set.
- **Body weight**: entries and their trend. It also feeds the volume of exercises that lift a share of body weight;
  days before the first entry are not counted.

A figure that rests on research names it on the screen and in the wiki's Credits.

Every chart answers one question, states its latest value as text and shows a value when tapped. No chart depends on
colour alone.

---

## 7. Library and editing

### Exercises, programs and intervals

Each has a list and an editor, and Library shows how many there are. Deleting something that is in use lists where,
and how many records go with it, before anything happens. Leaving an editor with unsaved changes asks first.

A program holds exercises, supersets and loops, can be reordered, duplicated, printed or saved as PDF, and can join
the rotation or be given plan days. An exercise can be replaced in its place: its loop, sets and rest stay, and its
target too unless reps and time would be mixed up. A paused workout goes on with the exercises it was started with, also after
the program was reordered or an exercise was added or removed. Changing the type or the sides of an exercise that has saved sets asks first.
**Starter programs** are added as ordinary, editable programs. A starter begins at the person's own step in each
progression they have trained, or the next one if they have met its standard. The preview names every step it
changed, and one switch keeps the starter's own steps.

### To Do

A To Do is an exercise, group, program or interval to train. It can repeat on chosen weekdays or on a cycle of days,
and several items can be added as one. One whose target has been deleted says so and can be swiped away.

### Past and saved workouts

A past workout is logged with several exercises, each with its own date and time, and Save explains what is missing
until it can be pressed. A saved workout can be corrected. If it changed while the editor was open, it is reloaded
rather than overwritten, and removing its last set deletes the workout after asking.

---

## 8. Your data

The app has no account and no network permission. A file leaves only when the person picks where it goes.

| File | What importing it does |
|---|---|
| Backup | Replaces all data. It shows what the file holds, warns, and offers to save the current data first |
| CSV | Adds what is new and never replaces; also reads exports from some other training apps |
| Shared programs | Adds what is new, after a preview. It never carries history |
| Recovery file | Restores the database itself, after checking that it opens and is undamaged |

- A backup holds the data and the settings, so a restored phone looks and works as before.
- Folder sync never interrupts: it does not change data during a workout, an editor, a dialog or a drag, asks before the first combination, and lists what both devices changed.
- **Automatic backup** writes into a folder the person chooses about once a day and keeps the last seven. It is not
  encrypted, and the screen says so. A lost folder or a failed run is reported there.
- A file is checked as a whole before anything is written. A bad one is refused with the reason, line by line for
  CSV, and existing data is untouched.
- If the database cannot be opened, a recovery screen offers to export it or restore a recovery file.
- After a crash, the next launch offers the report, which can be read before sending. It is never sent on its own.

Formats and their rules are in [storage-and-backup.md](storage-and-backup.md).

---

## 9. Accessibility (release-blocking)

- Everything that can be tapped has a name, and a number is never read without its unit.
- Touch targets are at least 48 dp. The main workout button is far larger.
- At 200 % text nothing is cut off or split inside a word; crowded rows rearrange.
- Text meets 4.5:1 and borders 3:1 in every theme.
- Arabic and Persian lay out right to left, with Western digits. Ladders rise toward the end edge. The body map does not mirror.
- TalkBack announces each new phase once, not every second, and lands on the main button. Change notes, which are in
  English, are read with an English voice.
- Hardware keyboards can run a workout.
- Every string is translatable, with plurals as resources and dates in the reader's locale.

---

## 10. Responsive layout

| Width | Layout |
|---|---|
| Under 600 dp | Bottom bar, one column |
| 600 to 840 dp | Side rail, one centred column |
| 840 dp and up | Side rail; Today in two columns |

Phones stay in portrait except during a workout, its summary or the rest timer; tablets rotate everywhere. In a short, wide window the workout
gives the number the whole height of one side. The exercise, the way back and the controls share the other, and there
is no title bar. A half-open foldable does the same with the number above the hinge and the rest below it. While a set
is being entered on its side, the exercise stands above the number, so the panel has the other side to itself.
Rotation never loses a workout.

---

## 11. Outside the app

**Widget.** One widget: the next thing to do and a button that starts it, with today's sets as a few stones. It
offers the first To Do due today, else the next program in the rotation, else a way into Today. It reads a small
copy that the app saves, never the database, and redraws when the app changes it and every half hour, which also
carries it past midnight.

**Quick Settings tile.** A rest timer at the person's usual rest. A tap opens the app, which runs the timer.

**Notification.** During a workout one notification shows the exercise, set and time left, warm while working and
cool while resting. It alerts once and then updates silently.

---

## 12. First run, What's new and the tour

The **welcome guide** shows the four destinations, how a workout runs and that the data stays on the phone, then
asks for best single sets of four movements to suggest where to start. "Not yet" is an accepted answer. It ends on
adding an exercise, opening the catalogue or going to Today. Skip is on every page, and Settings opens it again.

**What's new** is a sheet that appears once after an update, with the versions since the last one seen marked new and
older ones folded. It reads the changelog built into the app, so it needs no network. It waits behind a crash report
and never opens over a workout or the welcome guide. Settings opens it at any time.

A release with new features offers a **tour** from that sheet: one page a feature, saying what it is, how it works
and how to use it, drawn with the app's own components. A first install shows neither.
