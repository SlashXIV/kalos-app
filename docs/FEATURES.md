# Features

> Version: 4.8.0

Statuses: **Done** · **Partial** · **Planned**

---

## Visual identity « Graduation » (v4.0.0)

| Feature | Status | Notes |
|---|---|---|
| Embedded fonts (OFL, offline) | Done | Big Shoulders Display (titles), Hanken Grotesk (text), Martian Mono (tabular numbers); licences in `assets/licenses` |
| Palette registry (Jade, Encre, Océan) × brightness (System / Light / Dark) | Done | `Palettes.kt`; contrast + colour-blindness test per palette (`PaletteContrastTest`) |
| Nutrient colours outside Material | Done | Protein / carbs / fat / water + goal reached / over target, same in every palette |
| Motion levels FULL / REDUCED / NONE | Done | « Ambiance » setting (Expressive / Sobre) + Android « Remove animations » |
| Signature transitions | Done | Tab cursor sliding along a ruler (`TabRuler`), day-to-day shift (`rememberDayShift`, `countedAlongDay`), rest dial relighting (`RestBand`), screens fading out then in (`contentIn` / `contentOut`). Sobre: short fades; « Remove animations »: direct (v4.7.0) |
| Centralised haptics + « Vibrations » setting | Done | `Haptics.tick()` / `confirm()`; used by the moments (v4.2.0) |
| Moments (food added, daily goal reached, set validated and rest, workout finished) | Done | v4.2.0. Event-driven, never looping; a touch freezes the final state (`InterruptibleMotion`); Sobre / « Remove animations » show the final value directly; goal moment once a day (`MomentsStore`); TalkBack announcements at start and end only (`LiveAnnouncement`) |
| House components | Done | Graduated dial and scales, measure tickets, screen headers, instrument labels, value chips, filter chips, graduated nav bar, charts with adjustable cursor |
| All UI text in `strings.xml` (French) | Done | `HardcodedUiTextTest` guards against hardcoded text |
| House dialogs and press feedback | Done | `KalosDialog` (24 dialogs), `PressIndication` instead of the Material ripple, `KalosIconButton` / `KalosTextButton`; `HouseComponentsTest` keeps Material buttons and dialogs out of screens (v4.6.0) |
| Unsaved input protected in every editor | Done | Asks before leaving, survives process death and rotation (`EditorDraft`), failed saves are said (v4.4.5) |
| Launcher icon and splash | Done | K on a graduated rule inside a three-arc macro ring; vector source `design/icon/kalos-icon.svg`, themed (monochrome) icon (v4.0.1) |
| Removal of the unused onboarding screens | Done | Never wired to navigation (dead code); profile is filled from Profile › Edit profile. Database seeding still runs once on first launch |

---


## Nutrition

### Today (« Aujourd’hui », formerly Daily journal)

| Feature | Status | Notes |
|---|---|---|
| Date navigation (previous / next / today) | Done | Future dates disabled |
| Daily summary (graduated dial + macro scales) | Done | Goal zone 90–105 % on the dial; over-target in orange with a label; one TalkBack sentence per measure (v4.0.0) |
| Today's planned workout | Done | Session of the active program for today's weekday, with Start / done state (v4.0.0) |
| 4 meal sections (Breakfast / Lunch / Dinner / Snacks) | Done | Shown as weighing tickets (v4.0.0) |
| Add food to a meal | Done | |
| Delete food from a meal | Done | One portion at a time, with « Annuler » for a few seconds (v4.4.3) |
| Duplicate food consolidation (grouped display) | Done | |
| Save a meal as a favourite (meal template) | Done | Menu (⋮) of a filled meal; duplicate foods merged (v3.16.0) |
| Apply a favourite meal in one tap | Done | Menu (⋮) → picker; items appended, never replaced (v3.16.0) |
| Manage favourite meals | Done | Dedicated screen (kcal + foods + grams, delete); deletion never affects logged meals (v3.16.0) |
| Edit a favourite meal (rename / grams / add-remove) | Done | Tap a favourite → editor; add via food picker (search reused in "pick" mode); create from scratch via + (v3.16.0) |
| Copy daily summary to clipboard | Done | |
| Water intake tracking | Done | Quick-add 250 / 500 / 750 ml + custom |
| Configurable water goal | Done | In-screen dialog |
| Negative correction for water intake | Done | |

### Food search

| Feature | Status | Notes |
|---|---|---|
| Text search with debounce (300 ms) | Done | Food search only |
| Recent foods (shown when query is empty) | Done | |
| Favorite foods (shown when query is empty) | Done | |
| Food detail sheet | Done | Amount in g, or ml for liquids (1 ml = 1 g); buttons stay visible with the keyboard open and at 200 % (v4.4.3) |
| "After adding" projected daily totals | Done | Color-coded: normal / warning / over target |
| Dietary filter applied to results | Done | Re-applied to search results in v4.1.0 (pork and alcohol by name or tag, vegetarian and vegan by category and name); whole catalog covered by tests, custom foods need their tag for vegetarian / vegan, recents included (v4.4.3) |
| Category filter chips | Done | Single-select, loaded from DB, combinable with text |
| Custom food filter | Done | "Perso" toggle chip |
| Create custom food from search screen | Done | |
| Barcode scanner | Done | CameraX + zxing-cpp (on device, no Google component; `PackageCodeReader`, v4.8.0); local cache → OpenFoodFacts → manual, graceful offline fallback (v3.14.0). Since v4.1.0: kJ-only products converted, serving size pre-filled. Since v4.8.0: tilted codes read, a code counts once read twice |
| Online lookup switch | Done | Settings → Data. Off: OpenFoodFacts is never queried, an unknown barcode opens a blank form (`OnlineLookupStore`, v4.5.0) |
| Satiety / volume-eating signal | Done | Rule-based "Rassasiant/Peu rassasiant" label (density + protein + fibre) in food lists + portion sheet, plus a "Volume eating" sort in search; green→amber never red (v3.15.0) |

### Custom foods

| Feature | Status | Notes |
|---|---|---|
| Create food with macros per 100 g | Done | |
| Edit existing custom food | Done | |
| Delete custom food | Done | Hard delete if unused, soft-delete (archive) if referenced in history |
| Duplicate detection on create | Done | Warning dialog with option to create anyway |
| "Mes aliments" screen | Done | Searchable list of custom foods with edit and delete per item |
| "Perso" badge on food items | Done | Visible in all food lists |
| Dietary tags (pork, alcohol, vegetarian, vegan) | Done | Vegan implies vegetarian |
| French decimal separator support | Done | Accepts both `.` and `,` |

### Nutrition history

| Feature | Status | Notes |
|---|---|---|
| Daily summaries with pagination | Done | 30 days initially, "Charger plus" loads +30; button hidden once the earliest logged day is reached (v3.21.0). Previously capped at 60 days |
| Day detail (which foods were logged) | Done | Tap opens editable journal for that date |

---

## Workout

### Exercise catalog

| Feature | Status | Notes |
|---|---|---|
| ~160 seeded exercises | Done | Incl. calisthénie / street workout pack (v3.23.0): front/back lever, planche, handstand, HSPU, human flag, rowing inversé… |
| Exercise attachment variants | Partial | Naming convention "Exercice (attache)"; e.g. triceps extension corde/barre/overhead as distinct exercises, separate PR history. Seeder Phase 5 propagates renames (v3.19.0). A dedicated `variant` field + catalog grouping remains Planned. |
| Free activity logging | Done | Log another sport without detail (name + duration + date + note) from the Sport screen; stored as an exercise-less session, counts in history & calendar (v3.23.0). Since v4.1.0: one of 10 activity types, estimated energy (MET × profile weight × duration) shown in the dialog and the history, never added to the daily budget |
| Text search | Done | Accent-insensitive (nameNormalized), no debounce |
| Filter by muscle group (13 options) | Done | |
| Filter by type (5 options) | Done | |
| Exercise detail screen | Done | Muscles, equipment, description, progression chart, records card (estimated 1RM, best load per rep count, v4.4.0) |
| Exercise progression chart | Done | `MeSeriesChart` line: max load per session, dated X-axis, min/max ticks, PR badge, 20 last sessions; cursor by touch, keyboard and TalkBack (v4.3.0) |
| Dual-mode behavior (standalone / builder) | Done | |
| Exercise favorites | Done | Heart icon toggle in standalone mode, Favoris filter chip |

### Session builder

| Feature | Status | Notes |
|---|---|---|
| Create workout template | Done | |
| Edit existing template | Done | |
| Add / remove exercises | Done | Duplicate prevention: already-added exercises are hidden in the catalog and disabled in the active-workout picker (v3.9.1) |
| Reorder exercises | Done | Up/down arrows per card, order persisted via orderIndex (v3.12.0) |
| Edit sets × reps per exercise | Done | |
| Link template to a program and day | Done | Moves one day at a time; other days listed, warning when the day is taken |

### Active workout tracker

| Feature | Status | Notes |
|---|---|---|
| Session timer (wall-clock, survives lock screen) | Done | |
| Tab navigation between exercises | Done | |
| Weight / reps input per set | Done | Tapping a field selects its value; durations typed as on a timer (130 → 1:30); unreadable weights refused |
| Duration input for cardio / isometric holds | Done | Per-exercise `trackingMode` (REPS_WEIGHT / DURATION / DURATION_WEIGHT) drives the input fields (v3.9.0) |
| Mark set as completed | Done | |
| Add / remove sets | Done | |
| Automatic rest timer (triggered on set completion) | Done | Duration configurable per exercise |
| Skip rest | Done | |
| Rest end while the phone is locked or in another app | Done | Exact alarm and vibrating notification, cleared on return; screen stays on during a workout (v4.4.4) |
| Auto-save draft (debounced, 400 ms) | Done | |
| Resume interrupted session | Done | Dialog with elapsed time, staleness warning if > 24 h; idle gaps > 5 min excluded from recorded duration (v3.12.0); starting another workout asks first; dated from its real start (v4.4.2) |
| In-progress workout banner on Sport screen | Done | Non-intrusive card above tabs when a draft exists (v3.9.1); stale state (> 24 h) with neutral tone + Abandonner action (v3.11.0) |
| In-session load reference (PR + last session) | Done | Per-exercise memory aid, weight modes only, hidden when no history (v3.10.0) |
| In-session last-session set detail | Done | Compact "Dernière fois : 10×6,8 · …" line under the reference (v3.13.0) |
| Finish session and save to history | Done | |

### Post-workout summary

| Feature | Status | Notes |
|---|---|---|
| Summary screen (duration, total volume, exercises) | Done | |
| Per-exercise set detail | Done | Tappable rows — edit reps / weight inline via dialog |

### Workout history

| Feature | Status | Notes |
|---|---|---|
| Past sessions list | Done | Tappable cards with formatted dates |
| Session detail view | Done | Name, date, duration, volume, sets per exercise, PR per exercise; set rows tappable to edit reps / weight |
| Weekly volume chart | Done | `MeSeriesChart` bars over 8 consecutive weeks (empty weeks at zero), shown from 2 weeks of data; cursor reading per week (v4.3.0) |

### Training programs

| Feature | Status | Notes |
|---|---|---|
| Seeded program (Full Body 3 jours) | Done | PPL and Upper/Lower removed in v3.12.0 (empty shells); inactive programs deletable from their card |
| Activate / deactivate a program | Done | |
| Program detail (days and assigned templates) | Done | |
| Create / edit custom programs | Done | Full editor: name, description, duration, day assignments via template picker |
| Day-of / day-before reminders per program | Done | In ProgramDetailScreen |

---

## Calendar

| Feature | Status | Notes |
|---|---|---|
| Monthly grid with month navigation | Done | |
| Per-day indicators (nutrition logged, workout done, planned) | Done | Color-coded dots |
| Indicator legend | Done | |
| Day detail card (nutrition, water, sessions) | Done | |
| Link to nutrition screen from day detail | Done | |
| Workout frequency insight (4 weeks) | Done | Bar chart |
| 7-day average calorie insight | Done | Color-coded vs goal |

---

## Profile

| Feature | Status | Notes |
|---|---|---|
| Profile display (weight, height, goal, TDEE) | Done | |
| Nutrition goals display | Done | |
| Edit full profile | Done | Plausible values required; recalculates calculated goals, asks before replacing manual ones (v4.4.3) |
| Edit goals (manual or auto-calculated) | Done | Detailed breakdown before saving; warning when macros exceed the calorie target (v4.4.3) |
| Body weight log and trend chart | Done | Entry dialog, 30-day line chart, recent history list |
| Body weight card | Done | Last weight, date, delta vs previous; tappable → Suivi du poids; hidden if no entry |
| Reference weight clarification + one-tap resync | Done | Caption under TDEE; "Utiliser ma dernière pesée" when drift ≥ 1 kg; custom goals never overwritten (v3.11.0) |

### Weekly review (Bilan)

| Feature | Status | Notes |
|---|---|---|
| Bilan screen (entry from Profile) | Done | 7-day / 30-day period toggle; no schema change, aggregates existing data (v3.17.0) |
| Nutrition adherence | Done | Avg kcal/protein vs goal (over-target in amber), days in kcal target (90–105%), days protein reached (≥ goal), kcal/day bar chart |
| Weight trend | Done | Delta + kg/week rate, verdict vs profile goal direction (on-track / stalled / opposite / stable); empty state if < 2 weigh-ins |
| Training consistency | Done | Sessions this week vs active-program target, total over period, 4-week sessions/week bars |
| "À retenir" summary line | Done | Rule-based one-liner (no AI) |

---

## Settings

| Feature | Status | Notes |
|---|---|---|
| Link to Notifications screen | Done | |
| Appearance | Done | Palette (Jade / Encre / Océan), brightness (System / Light / Dark), Ambiance (Expressive / Sobre), Vibrations. 3.x themes migrated automatically (v4.0.0) |
| Dietary filters (pork, alcohol, vegetarian, vegan) | Done | Persisted in SharedPreferences and backed up; applied to food search (v4.1.0) |
| Halal mode info card | Done | |
| Data export (JSON) | Done | Via file picker; the file is read back before success is announced |
| Data import / restore | Done | Confirmation dialog (destructive); data, appearance, reminders, recent foods, favorite exercises |
| Version display | Done | Read from the installed package (v4.0.0) |

---

## Notifications

| Feature | Status | Notes |
|---|---|---|
| Smart reminders master switch | Done | Self-chaining OneTimeWorkRequest anchored to the chosen hour (v3.18.0) |
| Nutrition reminder (no meal logged today) | Done | |
| Activity reminder (configurable inactivity threshold: 2 / 3 / 5 days) | Done | |
| Hydration reminder (< 50% of water goal) | Done | |
| Smart reminder send time (slider, 6 h–22 h) | Done | Now reliably honored (was drifting via PeriodicWorkRequest) (v3.18.0) |
| Tap notification to open the app | Done | Deep-links to the relevant screen (nutrition / workout / water) (v3.18.0) |
| Per-program reminder toggle | Done | |
| Program reminder send time | Done | Same daily chain as the smart reminders, follows every change of hour (v4.4.4) |
| Notification permission | Done | Asked when a reminder is turned on or at the first rest; a refusal is shown with a link to the system settings (v4.4.4) |
| Day-of / day-before reminder per program | Done | In ProgramDetailScreen |
