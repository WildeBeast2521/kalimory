# Interface rules

How Kalimory screens are built, so a new screen looks and behaves like the rest. The rules are
short; the shared components named here already follow them, so using them is usually all it takes.
`ConsistencyGuardTest` fails when a screen builds its own version of the ones it checks.

## Text

Pick text by its role and take the style from `MaterialTheme.typography`, not from a size.

| Role | Style |
| --- | --- |
| Screen title | `CalmTopBar`; it may wrap to two lines |
| Section heading | `titleMedium`, `onSurfaceVariant` |
| Row title | `titleMedium` (`titleSmall` in a dense picker) |
| Row detail, description | `bodyMedium`, `onSurfaceVariant` |
| Tags, badges, meta text | `labelMedium`; `labelSmall` is the smallest |
| Number in a stepper | `Numerals.stepper` (tabular digits) |
| Workout counts and times | `Numerals.timer` (`WorkoutNumerals`) |
| The one big number of a screen | `Numerals.hero`; its unit is `titleMedium` in `onSurfaceVariant` |
| A statistic in a tile | `Numerals.stat` |
| A number inside a line or row | `Numerals.inline` |

A bare `fontSize = 14.sp` inherits a line height meant for larger text. Where the size matches a
style, use the style.

## Layout

- **Sizes** with a name (touch target, row height, step button, badge, floating-button clearance) come
  from `Sizes`; **motion** comes from `Motion`, and `motionEnabled()` is the one read of the system's
  animation setting. Nothing loops except a running clock, no list staggers, and nothing bounces.
- **Spacing** comes from `Spacing`, on a 4 dp grid. Screen sides and card padding are 16 dp. Keep the
  bottom of a scrolling list clear of the floating button.
- **Group related rows in one card** (`surfaceContainerLow`, large corners), as the Library tab does.
  One card per section, not one per row. Rows are separated by space, not dividers.
  `SettingsGroup` and `SettingRow` build this for settings screens.
- **Rows keep one shape:** an optional leading icon or badge, a text column that takes the remaining
  width, and a trailing control. `InfoActionRow` and `SettingRow` do this.
- **Shapes** come from the theme: `MaterialTheme.shapes`. Chips and tags are small, text fields and
  inner rows medium, cards large, and every button is a pill. Do not write `RoundedCornerShape(12.dp)`
  where a theme shape has that radius.

## Indentation

One rule decides where text starts, so no screen has its own.

- **The page gutter is 16 dp.** The screen title, intro text, section headings, search fields, cards and
  full-width buttons all start on it. Nothing is indented "a little" from it.
- **A heading sits on the left edge of the card it names**, never inside it (`SectionHeading`,
  `SettingsGroup`). An empty-state card sits on the gutter too.
- **Inside a card, text is 16 dp from the card's edge.** That is the only inset a row has.
- **A row with an icon or badge puts its text after it; a row without one has no empty slot.** The
  titles of one card are either all after an icon or all at the card inset. A card that mixes them gives
  every row the icon slot with `leadingSize`, so the titles line up.
- **A sheet's content starts where its title does.** A note under a heading is as far in as the heading.

`IndentationTest` checks these on the shared parts. A screen that needs another inset says why in a
comment and is listed in the test, never silently.

## Colour

- **Primary** marks the one main action on a screen, filled, and things that are done.
- **Tertiary** is only for what is happening now: the current set, a countdown.
- **Rest** is a cool stone (`TrainingColors.rest`), apart from spruce (done) and brass (now).
  `TrainingColors` names these meanings once; use it instead of picking a colour role per screen.
- **Error** is only for destructive actions and warnings, never for a muscle or a state. The muscle
  figure and volume map use the spruce ramp (`TrainingColors.muscle`).
- Numbers and emphasis use `onSurface` and weight, not the primary colour. A plan's sets, reps and rest
  share one muted colour.
- In dark themes, unselected choices must still stand apart from the card behind them.

## Buttons

Every tappable word is a button, and each role has one look. A screen has one filled button.

| Role | Look | Used for |
| --- | --- | --- |
| Primary | Filled (`WorkoutPrimaryButton` on a workout, `StartButton` on a list row, `TopBarAction` in an editor) | The one main action |
| Helper | Tonal (`FilledTonalButton`) | Add set, Add exercise, See all, Weekly review, Browse, Redo, Jump, Set to target |
| Quiet | Outlined (`OutlinedButton`) | Restart set, Skip set, Skip exercise, Save and exit, Stop, -10 s and +10 s |
| Destructive | `DestructiveButton` | Delete or discard something |
| Dialog action | Confirm is a filled `Button` (error colour when it deletes or discards), dismiss is an `OutlinedButton` | Cancel, OK, Exit, Delete |
| Icon action | `IconButton` with a label, or the `RowMenu` | A row's other actions |

A waiting screen (get ready, rest) has no main button, so its Skip is tonal. Buttons keep the theme's
colours and shape and a 48 dp minimum height, and two buttons never touch: leave a gap of at least 4 dp
(`tapTargetProblems` fails a screen test when they do). There is no text button anywhere.
`ConsistencyGuardTest` fails on a text button, on tappable text, on a dialog whose confirm is not a filled
button or whose dismiss is not outlined, and on a button with colours or a border set by hand.

## Text size and touch targets

The app is checked at 200 % font size on a 360 dp phone.

- Anything that holds text uses `heightIn(min = 48.dp)`, never a fixed `height`.
- No fixed label widths. A label that does not fit wraps or the row changes layout
  (`isLargeFontScale()`); it is not shrunk out of reach. One-line labels in a fixed width use `FitText`.
- Controls at the end of a row take about 40 % of it at most. Beyond that they move under the text.
- Every tappable thing is at least 48 × 48 dp and says what it is, by its text or a
  `contentDescription`.

## Shared components

Use these instead of a local version. `ComponentAdoptionTest` fails when a component in `ui/components/common`
is called from no other file, so a component is either used on a screen or deleted.

| For | Use |
| --- | --- |
| Screen header | `CalmTopBar` |
| Floating add button | `AppFab` |
| Start a workout | `StartButton` |
| One number | `NumberStepper`, with `NumberStepButton` for the buttons |
| On/off setting | `SwitchRow`, `SettingSwitchRow`, `SettingValueRow` |
| Pick one of a few | `ConnectedChoices` |
| Line under an exercise name | `ExerciseBadges` |
| Choose one exercise | `ExercisePickRow` |
| Tick several exercises | `ExerciseCheckRow` |
| Nothing here yet | `EmptyState` (ghost, sentence and a required action) |
| A list row (title, detail, leading and trailing parts) | `ListRow`; `SettingRow` is built on it |
| Text and the buttons that act on it | `InfoActionRow` (new rows use `ListRow` with `stackTrailing`) |
| How far work has come (sets, days, steps) | `Rungs` with `rungStates`, never a progress bar or a percentage (a chart of quantities, such as sets by movement, is a chart) |
| A statistic | `StatTile`, in `StatTiles` so it wraps at large text |
| Swipe to delete | `SwipeToDeleteBackground` |
| Delete or discard something | `DestructiveButton` |
| A bottom sheet | `AppSheet`, never `ModalBottomSheet` directly |
| A message that stays on its screen | `Notice` (info, warning or error, each with an icon) |
| Ask before deleting something that is not cheap to get back | `ConfirmDeleteDialog` |
| Leave an editor with changes | `DiscardDialog` |
| Take back a small delete | `showUndo` on a `SnackbarHostState` |
| The workout menu | `WorkoutPausedSheet` |
| Group name on a row | `GroupBadge` |
| One exercise: best, sets, recent days and Start | `ExerciseScreen`, opened from a Library row and from a target on Climb |

## Dialog, sheet or screen

- A **dialog** asks yes or no and holds no form: at most two actions, no text field, stepper or radio
  button. `DesignRulesGuardTest` fails on a dialog with a form control, and no exceptions are left.
- A **sheet** (`AppSheet`) collects input, offers choices or previews something.
- A **screen** edits an object, or is a picker with search.

Deleting something small (a to-do, one body weight) does not ask: it leaves the list at once and shows
"Deleted" with Undo; the delete is final only when the snackbar goes. Something that is not cheap to get
back (a program, an exercise with history) asks first with `ConfirmDeleteDialog`, which says what goes
with it.

## Screen anatomy

`CalmTopBar`, an optional one-line intro in `bodyMedium`, then groups of rows (one card per group), then
room under the last item when there is a floating button (`Sizes.fabClearance`). One main action per
screen, one hero at most, one loud number. Every list has an empty state with an action, and every
state that can happen is designed: empty, long text, large text, right to left, dark and AMOLED.

## Voice

Say what happened and what it means, in the person's words: "Save this workout?", not "Overwrite?".
Never name a button to tap ("Tap +"). A number comes with its unit ("2 of 7 days"). Say which thing:
"Upper body saved from Tuesday", not "the previous workout". Errors do not apologise and are never vague.

## Empty screens

Say what is missing and give the action: a short sentence and a button, near the top under the
title. Do not centre it in an otherwise empty screen, and do not say "tap + to create one".

## Entering numbers

Use `NumberStepper`: buttons that step, a number that can also be typed, and the unit beside it.
Steppers use the same button size and value width everywhere, so neighbouring ones line up. An empty
value shows a dash, not a gap.
A measurement with a unit or decimals (weight, distance, seconds, rest) uses `MetricStepper`, the same
buttons with a label above; a one-line setting inside a card uses a labelled stepper line. A bare text box
is not used for a number.

## Lists and gestures

Tapping a row opens it (its editor, or its details). A row's other actions, such as duplicate, share or
delete, sit behind the ⋮ button at its end (`RowMenu`), so every action can be found and none depends on a
gesture. A long press does not open a menu; where a list can be reordered, a long press on the drag
handle moves the row. Swipe-to-delete uses `SwipeToDeleteBackground`. `ConsistencyGuardTest` fails when a long press opens a menu again.

Titles of delete dialogs say what is deleted ("Delete this exercise?"), and the dialog's text says what
else goes with it.

## Forms

A form's save button stays enabled. When something is missing, tapping it marks the field and says
what to enter, so the person is never left with a grey button and no reason.

## Words

Sentence case. Keep one word for one thing across a flow: a button and the message it leads to use the
same verb. Strings are resources in every language the app ships; counts use plurals.

## Definition of done

A change to a screen, dialog or sheet is done when:

- it uses the tokens (`Spacing`, `Sizes`, `Numerals`, `TrainingColors`, `Motion`) and shared components, and
  `DesignRulesGuardTest` and `DesignLiteralsRatchetTest` pass without new exceptions;
- a new screen is in `ScreenCatalogue`, which audits it at 200 % text in English, German, Russian and
  Arabic and in the two pseudo-locales;
- any golden image that changed was looked at before it was re-recorded;
- new strings are in all ten languages, and any workaround has a comment that names the bug;
- it was seen on the emulator or a phone in Light, Dark and AMOLED.

## Review checklist

- Is there only one filled button, and is brass used only for "now"?
- Are there new literals (sizes, weights, alpha, radii)?
- Do the rows line up with their neighbours?
- Does every empty state have an action?
- Does it hold at 200 % text and right to left?
- Do animations stop when the system's animations are off?
