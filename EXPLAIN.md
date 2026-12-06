# EXPLAIN.md: Money Pit, explained from A to Z

This guide explains **everything** that happens in the Money Pit code, in plain English, so you
can read the project, learn from it, and talk about it confidently in an interview. You do not
need to know Kotlin or Android already. Every new word is explained the first time it appears,
and there is a glossary at the end.

> Line numbers change as the code changes, so this guide names files and functions instead.
> Search for the name to find it.

---

## Contents

1. [What the app does](#1-what-the-app-does)
2. [The project map](#2-the-project-map)
3. [The big ideas](#3-the-big-ideas)
4. [The files, one by one](#4-the-files-one-by-one)
5. [One transaction's journey: from your thumb to the saved file](#5-one-transactions-journey)
6. [Backup and restore, step by step](#6-backup-and-restore-step-by-step)
7. [Design decisions and trade-offs](#7-design-decisions-and-trade-offs)
8. [Bugs that were found and fixed](#8-bugs-that-were-found-and-fixed)
9. [Security and privacy](#9-security-and-privacy)
10. [Interview questions with answers](#10-interview-questions-with-answers)
11. [Glossary](#11-glossary)

---

## 1. What the app does

Money Pit is a personal finance tracker that works completely offline. You write down what you
spend (and, if you want, what you earn). The app adds it up for you:

- **Home** shows what you have spent this month and your most recent entries.
- **Activity** is the full history, with search and filters.
- **Insights** shows trends and where the money goes.
- **Charity** is a separate tracker for a personal monthly giving target.
- **Backup** saves everything to a file you control, and restores it later.

It is **not** a banking app. It never connects to a bank and never claims to know your real
balance. It only knows what you typed in.

## 2. The project map

```
app/src/main/java/com/waleedahmedja/moneypit/
├── MainActivity.kt, MainViewModel.kt        the front door
├── MoneyPitApplication.kt, AppContainer.kt  the "toolbox" created once at start-up
├── navigation/                              screens and how they connect
├── preferences/                             small settings (DataStore)
├── domain/                                  the RULES: pure Kotlin, no Android
├── data/
│   ├── db/                                  the database (Room)
│   ├── repository/                          the only way screens touch the database
│   └── backup/                              export and restore
└── ui/
    ├── theme/  components/                  colours, text styles, shared pieces
    └── home/ activity/ insights/ transactions/ categories/
        charity/ settings/ onboarding/       one folder per feature
app/src/main/assets/legal/                   Privacy Policy, Terms, licences (work offline)
app/src/test/                                tests that run on your computer
app/src/androidTest/                         tests that run on a phone or emulator
```

The most useful habit when reading the code: **start in `domain/`**. It holds the rules and has
no Android in it, so it is the easiest part to understand and to test.

## 3. The big ideas

### 3.1 Money is exact, never "floating point"

Computers store ordinary decimals (`Double`) in binary, and some simple numbers cannot be
stored exactly. Try this in almost any language: `0.1 + 0.2` gives `0.30000000000000004`. For a
game score that is harmless. For money it means totals can quietly be wrong.

So Money Pit **never uses `Float` or `Double` for money**. It uses `BigDecimal`, which keeps the
exact digits. In the database an amount is stored as **text** (`"250.50"`) and turned back into
a `BigDecimal` when read. Nothing is rounded when it is saved. Rounding happens only when a
number is **shown**, in `Money.format`.

One more trap avoided: the database function `SUM()` quietly converts text to floating point.
So the app never asks the database to add money. It loads the amounts and adds them in Kotlin
with `Money.sum`.

### 3.2 One source of truth, and screens that just watch it

The database is the only place that records live. A screen never keeps its own copy of the
totals. Instead the database offers a **`Flow`**: a stream that sends the latest list every time
something changes. Each screen's ViewModel watches that stream and turns it into what to draw.

```mermaid
flowchart LR
    DB[(Database)] -->|Flow of changes| VM[ViewModel]
    VM -->|StateFlow: what to draw| UI[Screen]
    UI -->|tap| VM
    VM -->|save| R[Repository]
    R --> DB
```

That is why adding a transaction on one screen updates Home, Activity and Insights
automatically: they are all watching the same database. There is no "refresh" code to forget.

### 3.3 Dates are days, not moments

A transaction's date is a calendar day (`LocalDate`, stored as `"2026-11-05"`), **not** a time
stamp. If it were a time stamp, changing your phone's time zone could move a transaction into a
different month. A calendar day never moves. The month a transaction belongs to is decided by
**its own date**, not by when you typed it in: a transaction entered on 20 November but dated
5 December belongs to December.

### 3.4 Planned versus actual

A transaction dated **after today** is *Planned*. It is saved and shown (with a badge) but is
**never counted as money already spent**: not in Home's total, not in Insights, not in the daily
average. One tiny function, `TransactionMath.isPlanned`, decides this for the whole app, so every
screen agrees.

### 3.5 Charity is its own world

A donation is **not** an expense. It lives in its own table, so it can never leak into your
spending totals (and you never double count it). Each month has its own record with its own
calculation amount and percentage, so changing November never changes October. The target is
`amount x percentage / 100`, worked out exactly each time instead of being stored, which means it
can never go out of date. A month-end **review** is saved once as a snapshot. If you did not reach
the target, that is shown as a reminder, **never** as a debt, and it is never carried into the
next month.

### 3.6 Deleting never destroys your records by accident

- Deleting a **category** keeps its transactions (they become "uncategorised"). The database
  enforces this with a rule called `ON DELETE SET NULL`.
- Deleting a **transaction** from the list can be undone with the Undo button.
- **Restoring a backup** keeps a safety copy first, and is all-or-nothing (section 6).

### 3.7 The database is never wiped when the app updates

Many apps "recreate" the database when its shape changes, losing everything. Money Pit never
does. Every future change will need a proper `Migration`, and Room writes the schema of every
version to `app/schemas/` so those migrations can be tested.

## 4. The files, one by one

Each entry says what the file is **for**. The test files mirror these names (for example
`MoneyTest.kt` tests `Money.kt`).

### Front door

- **`AppContainer.kt`**: The "toolbox": creates the database, the repositories and the backup tools once, and hands them to screens. This is manual dependency injection.
- **`MainActivity.kt`**: The front door. Shows the splash screen until the settings are read, picks the theme, and hosts the whole Compose UI.
- **`MainViewModel.kt`**: App-wide state: the settings, and whether to show onboarding (only for someone who has no data yet).
- **`MoneyPitApplication.kt`**: Runs once when the app process starts and owns the `AppContainer`. Tests replace it with a version that uses a throw-away database.

### navigation/: which screen leads to which

- **`MoneyPitRoot.kt`**: Decides between onboarding and the main app, draws the bottom bar, and lists every screen and how to reach it.
- **`Routes.kt`**: The names of the full-screen routes (transaction form, categories, charity, about, legal).
- **`TopLevelDestination.kt`**: The four bottom-bar tabs: Home, Activity, Insights, Settings (and the small bar-chart icon).

### preferences/: the small settings

- **`PreferencesRepository.kt`**: Saves and loads those settings with DataStore (not the database: settings are tiny).
- **`UserPreferences.kt`**: The small settings as one object: theme, currency, income tracking, charity on/off, onboarding done.

### domain/: the rules (pure Kotlin, no Android)

- **`ActivityFilter.kt`**: Month, search, type and category filtering plus grouping by day for the Activity list. Pure Kotlin, fully unit-tested.
- **`CharityInput.kt`**: Checks what you type on the charity screens (amount, percentage, donation) and explains what is wrong.
- **`CharityMath.kt`**: The charity target (amount x percentage / 100, exact), what is donated, remaining and extra.
- **`InsightsCalculator.kt`**: All Insights figures: the monthly trend, category shares, daily average, largest expense.
- **`LegalTextParser.kt`**: Turns the bundled plain-text policies into headings, paragraphs and bullets for the legal screens.
- **`Money.kt`**: **The most important file.** Exact money: parsing what you type, summing, rounding for display, formatting as "Rs. 1,234.50".
- **`ProjectLinks.kt`**: The only two web addresses in the app (the repository and its issue tracker).
- **`SelectedMonthStore.kt`**: Remembers which month you are looking at, shared by Home, Activity, Insights and Charity. Never allows a future month.
- **`SupportedCurrencies.kt`**: The list of display currencies and their readable names.
- **`TransactionMath.kt`**: The rule for "Planned": a future-dated transaction is not counted as spent. Also the totals for actual expenses and income.

### data/db/: the database

- **`Converters.kt`**: Teaches Room how to store exact decimals, dates and months as text and read them back unchanged.
- **`Daos.kt`**: The database questions ("give me this month's transactions"), written once so the rest of the app just calls them.
- **`DefaultCategories.kt`**: The built-in categories (Food, Transport, ...) with fixed IDs.
- **`Entities.kt`**: The five database tables as Kotlin classes: categories, transactions, charity months, donations, reviews.
- **`MoneyPitDatabase.kt`**: The database itself: lists the tables, enforces foreign keys, adds the default categories the first time.

### data/repository/: the only way screens touch the database

- **`CategoryRepository.kt`**: Create, rename, delete categories; blocks blank or duplicate names and unsafe type changes.
- **`CharityRepository.kt`**: Charity months, donations and reviews: new months copy the last month, reviews are saved once as a snapshot.
- **`TransactionRepository.kt`**: Add, edit, delete and undo-delete for transactions, with the "amount must be above zero" rule.

### data/backup/: export and restore

- **`BackupCodec.kt`**: Writes and reads the backup JSON and checks it very strictly. Pure Kotlin. Nothing here ever touches the database.
- **`BackupManager.kt`**: Reads and writes the file you picked in Android's file picker (no storage permission needed).
- **`BackupModels.kt`**: The shape of the backup file (the "Dto" classes are the file format) and the list of things that can go wrong.
- **`BackupService.kt`**: Makes a safety snapshot, then replaces all data inside ONE database transaction, then applies the settings.

### ui/theme and ui/components

- **`MonthSelector.kt`**: The previous / next month control used on four screens.
- **`Palette.kt`**: Every colour as a plain number, so a test can check the contrast.
- **`Theme.kt`**: Builds the dark and light themes from the palette.
- **`Type.kt`**: Text styles. Numbers use equal-width digits so figures line up.

### ui/: the screens, one folder per feature

- **`ActivityScreen.kt`**: The full history: months, search, filters, date groups, swipe to delete with Undo.
- **`ActivityViewModel.kt`**: Combines transactions, categories, settings, month and filters into one screen state.
- **`CategoriesScreen.kt`**: Create, edit and delete categories (including the built-in ones).
- **`CategoriesViewModel.kt`**: The logic behind that screen, including "how many transactions use this?".
- **`CategoryIcons.kt`**: The fixed set of 20 category icons, chosen by a short id.
- **`CharityScreen.kt`**: Target, progress, donations, month settings, the month-end review banner and dialogs.
- **`CharityViewModel.kt`**: Charity state for the selected month; validates input; saves donations and reviews.
- **`HomeScreen.kt`**: The dashboard: month total, planned note, income card, charity card, recent transactions.
- **`HomeViewModel.kt`**: Works out everything Home shows from the database and the selected month.
- **`InsightsScreen.kt`**: The charts and cards. The bar chart is built from plain layout, no chart library.
- **`InsightsViewModel.kt`**: Feeds the Insights screen using `InsightsCalculator`.
- **`OnboardingScreen.kt`**: The three-step welcome: currency and theme, optional charity, a quick tour.
- **`OnboardingViewModel.kt`**: Saves the charity choice and marks onboarding as done.
- **`AboutScreen.kt`**: Version, links (open only when tapped) and the three legal documents.
- **`BackupSection.kt`**: The Export / Restore / Undo rows and every dialog they need.
- **`BackupViewModel.kt`**: Runs export and restore, and keeps a validated backup waiting for your confirmation.
- **`CurrencyPicker.kt`**: The currency list dialog, with its "amounts are not converted" note.
- **`LegalDocument.kt`**: Which documents exist and where they live.
- **`LegalScreen.kt`**: Shows a bundled document from the app's own assets, so it works offline.
- **`SettingsScreen.kt`**: Appearance, currency, income, categories, charity, backup and the About link.
- **`TransactionFormScreen.kt`**: The add/edit form: amount, description, category, date, expense or income.
- **`TransactionFormViewModel.kt`**: Holds what you typed (it survives rotation), validates it, and saves.
- **`TransactionRow.kt`**: One transaction line, shared by Home, Activity and Insights, plus the "Planned" badge.

## 5. One transaction's journey

You tap **+**, type `250.50`, type `Lunch`, and tap **Save**. Here is everything that happens.

```mermaid
sequenceDiagram
    participant You
    participant Form as TransactionFormScreen
    participant VM as TransactionFormViewModel
    participant Repo as TransactionRepository
    participant DB as Room database
    participant Home as HomeViewModel
    You->>Form: type "250.50", tap Save
    Form->>VM: save()
    VM->>VM: Money.parse("250.50", 2 decimals) is valid and above zero
    VM->>Repo: add(EXPENSE, 250.50, "Lunch", date)
    Repo->>DB: insert (amount stored as text "250.50")
    DB-->>Home: Flow emits the new list
    Home->>Home: TransactionMath.actualExpenses(...)
    Home-->>You: total redraws
```

1. **The form** (`TransactionFormScreen`) only draws and reports taps. What you typed is kept in a
   `SavedStateHandle`, so rotating the phone (or Android closing the app in the background) does
   not lose it.
2. **`TransactionFormViewModel.save()`** checks the amount with `Money.parse`. It rejects an empty
   box, letters, zero, and more decimals than the currency allows (it refuses rather than
   silently rounding). Then it calls the repository.
3. **`TransactionRepository.add`** builds the record (a fresh random ID, trimmed description, a
   blank description becomes "none") and inserts it.
4. **Room** writes one row. The `Converters` turn the `BigDecimal` and `LocalDate` into text.
5. The database announces the change. **`HomeViewModel`** is watching, filters to the selected
   month, and calls `TransactionMath` to get the actual total (Planned items left out).
6. **`HomeScreen`** redraws with the new number. `ActivityViewModel` and `InsightsViewModel` do
   the same if they are on screen.

Editing and deleting follow the same path. **Undo** after a swipe-delete simply re-inserts the very
same record (`TransactionRepository.restore`). If its category was deleted in the meantime, it is
re-inserted as uncategorised instead of crashing.

## 6. Backup and restore, step by step

### Export
`BackupService.createBackupJson` reads all tables in one consistent database transaction, and
`BackupCodec.encode` writes a readable JSON file: amounts as exact text, dates as ISO text, a
version number, and a **SHA-256 checksum** of the data. The file is written to the place you
chose with Android's file picker (so the app needs no storage permission). The format is
documented in [BACKUP_FORMAT.md](BACKUP_FORMAT.md).

### Restore
```mermaid
flowchart TB
    A[You pick a file] --> B{BackupCodec.decode<br/>strict checks}
    B -- "empty, not JSON, wrong app,<br/>newer version, missing fields,<br/>bad checksum, inconsistent data" --> X[Refused. Nothing changes]
    B -- valid --> C[You see the counts and must confirm]
    C --> D[Save a safety snapshot<br/>of the current data]
    D -- could not save --> X
    D --> E[One database transaction:<br/>delete everything, insert the backup]
    E -- any error --> R[Rolled back. Original data intact]
    E -- ok --> F[Apply theme and currency]
    F --> G[Done. Undo last restore stays available]
```

Three promises, each tested:

- **Replace only.** There is no merging, which avoids duplicates and confusion.
- **Recoverable.** The snapshot is saved *before* anything is touched, and "Undo last restore"
  restores it through exactly the same checks.
- **All or nothing.** `BackupServiceTest` deliberately breaks a restore halfway and checks the old
  data is still there. That works because the whole swap is a single `database.withTransaction`.

## 7. Design decisions and trade-offs

| Decision | Why | The cost |
|---|---|---|
| `BigDecimal` stored as text | Exact; survives JSON and the database unchanged | Sums are done in Kotlin, not SQL |
| Manual dependency injection (`AppContainer`) | Easy to read for a learner; no framework to learn | A little boilerplate in the factories |
| `kotlinx.serialization` for backups | Strict parsing, no reflection, and it is the Kotlin standard | One extra library |
| Charts drawn with plain Compose layout | No chart library, full control, accessible labels | Only simple bar charts |
| Replace-only restore | Simple and predictable | You cannot merge two backups |
| Target is calculated, not stored | Cannot go stale | A tiny bit of maths each time |
| Whole-table `Flow`s, filtered in Kotlin | Simple, and instant for thousands of records | Would need a rethink at hundreds of thousands |
| Planned items excluded from totals | Never pretend future money is already spent | Planned amounts are shown separately |
| Backups are readable, not encrypted | Honest, simple, user-controlled | Users must store them safely (the policy says so) |

## 8. Bugs that were found and fixed

Writing these down is part of the project. A bug you can explain is a lesson learned.

1. **The pale yellow problem.** The brand yellow looked great on black, but on the light theme it was
   only about 1.9:1 against white, so every text button (Save, Cancel, Next) was faint. The fix was to use a
   dark gold for text and controls, and keep the bright yellow only for filled buttons that carry
   dark text. A test (`ContrastTest`) now checks every colour pair against the accessibility
   standard (4.5:1 for text, 3:1 for graphics).
2. **Editing after a currency change.** Switching from PKR (2 decimals) to JPY (0 decimals) made an
   existing `12.50` transaction impossible to save, even when you did not touch the amount. Now an
   untouched amount is always accepted and kept exactly; a changed one is still checked.
3. **Material's default purple leaking in.** Some Material components (snackbar buttons, selected
   chips, tinted surfaces) quietly use colour roles we had not set, so purple appeared in a yellow
   app. Every role the app touches is now set explicitly.
4. **Undo could crash.** If you deleted a transaction, then deleted its category, then tapped Undo,
   re-inserting it would break a foreign-key rule. Undo now falls back to "uncategorised".
5. **SQLite's `SUM()` and money.** Not a bug that shipped, but a trap that was designed out from
   day one (section 3.1).
6. **Tests that never started.** On the developer's Windows PC every test failed with
   `Could not find or load main class ;C:\...\PowerToys\DSCModules\...`. The code was fine: an
   environment variable was handing Java a broken command line. Lesson: when a tool fails
   before running any of your code, suspect the environment, not the code.

## 9. Security and privacy

- **No internet permission.** The app cannot talk to a network. A unit test fails if that ever
  changes, and another fails if an analytics or advertising library is added.
- **No accounts, no cloud.** Android's automatic cloud backup and phone-to-phone copying are
  switched off for the app's data.
- **Private storage.** Records live in the app's private area, which other apps cannot read.
- **Honest about encryption.** The app adds none. Backup files are readable text. The checksum
  detects damage and accidental edits only. The Privacy Policy says all of this plainly.
- **Strict file checking.** A backup is checked in seven steps before a single record is written
  (section 6), so a crafted or corrupt file cannot damage your data.
- **Secrets stay out of git.** Signing keys and passwords are git-ignored and a test enforces it.

## 10. Interview questions with answers

**Why not use `Double` for money?**
Binary floating point cannot store many decimals exactly (`0.1 + 0.2 != 0.3`). Errors are tiny
but real, and they add up. `BigDecimal` keeps the exact digits.

**How do the totals stay correct after an edit or a delete?**
Nothing is stored as a running total. Every figure is calculated from the transactions each time
the database changes, so there is nothing to forget to update.

**Why `LocalDate` and not a timestamp for a transaction's date?**
A timestamp depends on a time zone, so travelling or changing settings could move a transaction
to another month. A calendar day is stable.

**How is a restore made safe?**
Validate everything first; show the user what will happen and ask; save a snapshot; then delete and
insert inside one database transaction so any failure rolls back; keep the snapshot for Undo.

**What is a ViewModel and why use one?**
It holds the state for a screen and survives rotation. The screen just draws what the ViewModel
exposes, which keeps the logic out of the UI and easy to test.

**Why is `domain/` separate from `ui/`?**
Rules without Android code are quick to unit test and cannot accidentally depend on how a screen
looks. If a rule changes, you change one file and its test.

**Why manual dependency injection instead of Hilt?**
The app has a handful of long-lived objects. A short container is easier to understand than a
framework, and it can be swapped later if the project grows.

**How would you add a new currency?**
Add its code to `SupportedCurrencies.codes`. Formatting and decimal rules come from Java's
`Currency` class, and a test checks that every listed code is real.

**What would you improve next?**
Optional encrypted backups, recurring transactions, per-category budgets, and tablet layouts.

## 11. Glossary

- **ViewModel**: holds a screen's state and survives rotation.
- **Flow / StateFlow**: a stream of values over time; a screen watches it and redraws on each new value.
- **Coroutine**: a lightweight way to do slow work (like the database) without freezing the screen.
- **Compose / Composable**: the way the screens are drawn: functions that describe the UI.
- **Room**: the library that turns Kotlin classes into a SQLite database.
- **Entity / DAO**: a table as a class / the set of database questions you can ask.
- **Repository**: the one place the rest of the app goes through to reach the database.
- **DataStore**: a small file for settings (not for records).
- **Migration**: instructions for changing the database's shape without losing data.
- **Foreign key**: a rule that a row must point at something that exists (or become empty safely).
- **Transaction (database)**: a group of changes that all succeed or all fail. (Not a finance
  transaction!)
- **BigDecimal**: a number type that keeps exact decimal digits.
- **LocalDate / YearMonth**: a calendar day / a calendar month, with no time zone.
- **Checksum (SHA-256)**: a fingerprint of data; if the data changes, the fingerprint changes.
- **Serialization**: turning objects into text (JSON) and back.
- **SAF (Storage Access Framework)**: Android's file picker, which gives an app access to only the
  file you choose.
- **R8**: the tool that shrinks and optimises the release app (and can break things only seen in
  release builds).
- **WCAG contrast**: the accessibility standard for how readable colours are against each other.
- **Dependency injection**: giving an object the things it needs instead of letting it create them.
