# Roadmap

Where Kalimory is going. Each block below is a [GitHub milestone](https://github.com/WildeBeast2521/kalimory/milestones).
Released versions list their issues, ticked with the pull request that did them. Versions still ahead
list their items in a table: what it is, where it stands, how big it is and why it is worth doing.
Dates are not promised: a version ships when its work is done and tested.

Kalimory stays what it is: offline, private and for one person. There is no account, no server,
no tracking and no internet permission, and progressions guide without ever locking anything.
Ideas that need any of those are out of scope. Every item has to make calisthenics training, or the
app as a training tool, better; an item that only adds a screen or a setting does not belong here.

Status of an item: **proposed** (an idea, not yet taken), **accepted** (it has a design and a
milestone), **in progress**, **done** (merged, not released yet), **shipped in x.y.z**. Size is a
rough guess: small is a day or two of work, medium about a week, large more than that. Fixes and
tidy-ups are not listed here; they ship with the next release and are recorded in the changelog.

Versions follow [semantic versioning](https://semver.org/): a new feature goes in a minor release.

## Now: 1.6 Programs that progress

Make a program the place where progressions happen: the same routine every session, each exercise
moving up in reps and then to the next step. It builds on the progressions from 1.3.

| Item | Status | Size | Why |
|---|---|---|---|
| Suggested targets in a program | done ([#475](https://github.com/WildeBeast2521/kalimory/pull/475)) | medium | Targets that say why reach Today and single exercises, but a program only offers its fixed values, the exercise's own target or a copy of last time. Most people follow a routine as a program. |
| Replace an exercise in a program | done ([#474](https://github.com/WildeBeast2521/kalimory/pull/474)) | small | Swapping a step now means deleting it and typing everything again, and its place in a loop is lost. |
| Ready for the next step, inside the program | done ([#476](https://github.com/WildeBeast2521/kalimory/pull/476)) | medium | When you meet a step's standard, the program keeps the old step. Offer the next one for today or for the program, and change nothing unless you choose. |
| Starter programs start at your step | done ([#477](https://github.com/WildeBeast2521/kalimory/pull/477)) | small | A starter uses fixed steps, such as a knee push-up for someone doing archer push-ups. It should begin where you are. |

## Later

**1.7 Fit your kit and your week**

Match the catalogue and the schedule to how people actually train: rings, parallettes and chairs.

| Item | Status | Size | Why |
|---|---|---|---|
| Equipment that stands in for other equipment | proposed | medium | Someone who owns only rings is offered almost nothing, because rows, pull-ups and dips all want a bar. Step by step, not a blanket rule: a ring row and a bar row are not the same move. |
| Ask what you own, and offer a plan, in the welcome guide | proposed | small | "What I own" and starter programs are only in the Library, so a new user ends the guide with a few exercises and no plan. |
| Reorder the rotation | proposed | small | The only way today is to remove a program and add it again. |
| More catalogue steps | proposed | small each | A straight-bar dip, ring rows and possibly an elbow lever are missing. Equivalents already there are not duplicated. |

**1.8 Data that travels**

Make moving phones and keeping copies easy without breaking the offline promise.

| Item | Status | Size | Why |
|---|---|---|---|
| Training settings in backups | proposed | small | "What I own", followed chains and the weekly goal are lost on restore, so Climb and suggestions change silently on a new phone. |
| Effort from Strong and Hevy imports | proposed | small | Their RPE column is dropped today. A whole-number RPE converts exactly to reps left; anything else stays unrated. |

<details>
<summary><b>Released: 1.1 to 1.5</b></summary>

## 1.1 Trust and polish

Make the app sturdier before it grows.

12 of 12 done. Released in 1.1.0.

- [x] Crash reports kept on the phone, shared only if you choose to ([#148](https://github.com/WildeBeast2521/kalimory/issues/148), done in [#192](https://github.com/WildeBeast2521/kalimory/pull/192))
- [x] Screenshot tests, so the look stays consistent ([#150](https://github.com/WildeBeast2521/kalimory/issues/150), done in [#190](https://github.com/WildeBeast2521/kalimory/pull/190))
- [x] Edit any saved workout fully, including its date ([#156](https://github.com/WildeBeast2521/kalimory/issues/156), done in [#200](https://github.com/WildeBeast2521/kalimory/pull/200))
- [x] One time estimate everywhere ([#157](https://github.com/WildeBeast2521/kalimory/issues/157), done in [#178](https://github.com/WildeBeast2521/kalimory/pull/178))
- [x] Whole tab labels on narrow phones ([#194](https://github.com/WildeBeast2521/kalimory/issues/194), done in [#195](https://github.com/WildeBeast2521/kalimory/pull/195))
- [x] An accessibility pass across every screen ([#149](https://github.com/WildeBeast2521/kalimory/issues/149), done in [#223](https://github.com/WildeBeast2521/kalimory/pull/223))
- [x] Fresh screenshots for the README and the stores ([#158](https://github.com/WildeBeast2521/kalimory/issues/158), done in [#225](https://github.com/WildeBeast2521/kalimory/pull/225))
- [x] A careful review of every file for bugs, performance and maintainability before the app grows ([#184](https://github.com/WildeBeast2521/kalimory/issues/184), done in [#245](https://github.com/WildeBeast2521/kalimory/pull/245))

Behind the scenes:

- [x] Dependency updates ([#152](https://github.com/WildeBeast2521/kalimory/issues/152), done in [#179](https://github.com/WildeBeast2521/kalimory/pull/179))
- [x] Dependency verification ([#153](https://github.com/WildeBeast2521/kalimory/issues/153), done in [#191](https://github.com/WildeBeast2521/kalimory/pull/191))
- [x] A clean lint report ([#154](https://github.com/WildeBeast2521/kalimory/issues/154), done in [#219](https://github.com/WildeBeast2521/kalimory/pull/219))
- [x] Start-up measurements ([#155](https://github.com/WildeBeast2521/kalimory/issues/155), done in [#224](https://github.com/WildeBeast2521/kalimory/pull/224))

## 1.2 Training insight

Answer "am I improving?" from the data the app already has.

12 of 12 done. Released in 1.2.0.

- [x] A weekly review ([#159](https://github.com/WildeBeast2521/kalimory/issues/159), done in [#254](https://github.com/WildeBeast2521/kalimory/pull/254))
- [x] Warm-up sets and an optional effort rating ([#168](https://github.com/WildeBeast2521/kalimory/issues/168), done in [#262](https://github.com/WildeBeast2521/kalimory/pull/262))
- [x] A body map of volume, recovery and untrained muscles ([#160](https://github.com/WildeBeast2521/kalimory/issues/160), done in [#267](https://github.com/WildeBeast2521/kalimory/pull/267))
- [x] A climb chart for each chain you follow ([#161](https://github.com/WildeBeast2521/kalimory/issues/161), done in [#269](https://github.com/WildeBeast2521/kalimory/pull/269))
- [x] Personal-best history ([#162](https://github.com/WildeBeast2521/kalimory/issues/162), done in [#355](https://github.com/WildeBeast2521/kalimory/pull/355))
- [x] Exercise notes ([#163](https://github.com/WildeBeast2521/kalimory/issues/163), done in [#359](https://github.com/WildeBeast2521/kalimory/pull/359))
- [x] A year heatmap ([#164](https://github.com/WildeBeast2521/kalimory/issues/164), done in [#356](https://github.com/WildeBeast2521/kalimory/pull/356))
- [x] A "what I own" equipment profile ([#165](https://github.com/WildeBeast2521/kalimory/issues/165), done in [#357](https://github.com/WildeBeast2521/kalimory/pull/357))
- [x] A larger catalogue of 325 curated steps, with warm-up, mobility, stretching and conditioning ([#166](https://github.com/WildeBeast2521/kalimory/issues/166), done in [#381](https://github.com/WildeBeast2521/kalimory/pull/381))
- [x] Body weight, counted in the volume of bodyweight exercises ([#276](https://github.com/WildeBeast2521/kalimory/issues/276), done in [#306](https://github.com/WildeBeast2521/kalimory/pull/306))
- [x] Choose the muscles for your own exercises ([#275](https://github.com/WildeBeast2521/kalimory/issues/275), done in [#301](https://github.com/WildeBeast2521/kalimory/pull/301))
- [x] Search that finds anything a section shows, such as group and program names ([#278](https://github.com/WildeBeast2521/kalimory/issues/278), done in [#283](https://github.com/WildeBeast2521/kalimory/pull/283))

## 1.3 Progression v2

A progression system that explains itself. Designed first, then built step by step.

3 of 3 done. Released in 1.3.0.

- [x] The design ([#167](https://github.com/WildeBeast2521/kalimory/issues/167), done in [#407](https://github.com/WildeBeast2521/kalimory/pull/407), [#408](https://github.com/WildeBeast2521/kalimory/pull/408), [#409](https://github.com/WildeBeast2521/kalimory/pull/409), [#410](https://github.com/WildeBeast2521/kalimory/pull/410), [#411](https://github.com/WildeBeast2521/kalimory/pull/411), [#412](https://github.com/WildeBeast2521/kalimory/pull/412))
- [x] Supersets ([#169](https://github.com/WildeBeast2521/kalimory/issues/169), done in [#410](https://github.com/WildeBeast2521/kalimory/pull/410), [#411](https://github.com/WildeBeast2521/kalimory/pull/411), [#412](https://github.com/WildeBeast2521/kalimory/pull/412))
- [x] Targets that say why, and help when progress stalls ([#170](https://github.com/WildeBeast2521/kalimory/issues/170), done in [#407](https://github.com/WildeBeast2521/kalimory/pull/407), [#408](https://github.com/WildeBeast2521/kalimory/pull/408), [#409](https://github.com/WildeBeast2521/kalimory/pull/409))

## 1.4 Planning and reach

Plan ahead, and bring your history from other apps.

7 of 7 done. Released in 1.4.0.

- [x] Starter programs ([#171](https://github.com/WildeBeast2521/kalimory/issues/171), done in [#425](https://github.com/WildeBeast2521/kalimory/pull/425))
- [x] Schedules by weekday or rotation ([#172](https://github.com/WildeBeast2521/kalimory/issues/172), done in [#432](https://github.com/WildeBeast2521/kalimory/pull/432) and [#434](https://github.com/WildeBeast2521/kalimory/pull/434))
- [x] A home-screen widget and a Quick Settings rest timer ([#173](https://github.com/WildeBeast2521/kalimory/issues/173), done in [#436](https://github.com/WildeBeast2521/kalimory/pull/436) and [#437](https://github.com/WildeBeast2521/kalimory/pull/437))
- [x] Spoken cues ([#174](https://github.com/WildeBeast2521/kalimory/issues/174), done in [#429](https://github.com/WildeBeast2521/kalimory/pull/429))
- [x] Import from FitNotes, Strong and Hevy ([#175](https://github.com/WildeBeast2521/kalimory/issues/175), done in [#439](https://github.com/WildeBeast2521/kalimory/pull/439) and [#441](https://github.com/WildeBeast2521/kalimory/pull/441))
- [x] Print or save a program as PDF ([#176](https://github.com/WildeBeast2521/kalimory/issues/176), done in [#431](https://github.com/WildeBeast2521/kalimory/pull/431))
- [x] To Do entries that hold several items ([#402](https://github.com/WildeBeast2521/kalimory/issues/402), done in [#438](https://github.com/WildeBeast2521/kalimory/pull/438))

## 1.5 Your own pace

Timed sets that follow you, schedules that are not a week, and backups that happen by themselves.

3 of 3 done. Released in 1.5.0.

- [x] Timed sets that count up and wait for you to start ([#454](https://github.com/WildeBeast2521/kalimory/issues/454), done in [#455](https://github.com/WildeBeast2521/kalimory/pull/455) and [#456](https://github.com/WildeBeast2521/kalimory/pull/456))
- [x] To Do entries on a cycle of days ([#457](https://github.com/WildeBeast2521/kalimory/issues/457), done in [#465](https://github.com/WildeBeast2521/kalimory/pull/465))
- [x] Automatic backups to a folder you choose ([#458](https://github.com/WildeBeast2521/kalimory/issues/458), done in [#467](https://github.com/WildeBeast2521/kalimory/pull/467))

</details>

## Not planned

| Idea | Why not |
|---|---|
| Accounts, sync servers, cloud backup, social features, ads, analytics | The app is offline and private. |
| AI coaching | It needs an account or the network, and progressions already explain themselves. |
| Photos, videos or animated figures for exercises | Exercises are described with text, form cues and the muscle map. |
| One-rep max estimates and volume-based progression | The formulas are unreliable at bodyweight rep ranges, and the standards stay reps and seconds. |
| Streaks and badges | They go against the calm design. The weekly goal covers consistency. |
| A week-long deload mode | A lighter session already exists, and the evidence for fixed deload weeks is mostly coaching opinion. |
| Pain or injury tracking | It edges into medical advice. A note on the exercise or the session holds "left elbow: easy". |
| A tempo field and metronome | Negatives are steps already and the rep timer sets the pace. A field adds input to every set for a rare need. |
| Reminders to practise through the day | They need scheduled notifications, which nag. |
| Health Connect and Wear OS | They add Google components and a large surface. Revisit with a clear reason. |

## How to propose something

Open an issue with the feature request template. An idea moves to **accepted** when it has a short
design note and a milestone, and into **Now** when a milestone takes it. A bug is not a roadmap
item: use the bug template. Security problems go through [SECURITY.md](SECURITY.md).

Last reviewed: 2026-12-19. The README carries a shorter checklist of the same plan; this page is the detail.
