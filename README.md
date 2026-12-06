<div align="center">

<img src="docs/banner.svg" alt="Money Pit banner" width="100%"/>

<br/>

[![Platform](https://img.shields.io/badge/platform-Android%208.0%2B-3DDC84?logo=android&logoColor=white)](#-getting-started)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![License: MIT](https://img.shields.io/badge/license-MIT-FFD60A)](LICENSE)
[![PRs welcome](https://img.shields.io/badge/PRs-welcome-F5B83D)](CONTRIBUTING.md)
[![Works offline](https://img.shields.io/badge/works-100%25%20offline-1FA45C)](PRIVACY.md)

### The personal finance tracker that keeps your money business yours.
**Record a purchase in seconds. See your month at a glance. Keep a personal charity target.** No accounts, no ads, no cloud, no analytics, and no internet permission at all.

[**Get started**](#-getting-started) &nbsp;|&nbsp; [**Features**](#-features) &nbsp;|&nbsp; [**How it works**](#-how-it-works) &nbsp;|&nbsp; [**Learn the code**](EXPLAIN.md) &nbsp;|&nbsp; [**Contribute**](CONTRIBUTING.md)

</div>

---

## Why Money Pit?

Many people still track their money the slow way: write each expense in a notes app all month,
add the numbers up by hand, try to work out where it all went, and separately calculate how much
they meant to give to charity.

Money Pit does that job for you: **type it in once, and every total, chart and target is worked
out for you, exactly, every time.** It is deliberately small. It is not a banking app, it never
connects to your accounts, and it never pretends to know your real balance.

## ✨ Features

<table>
<tr>
<td width="50%" valign="top">

### 💸 Record it in seconds
- Expense or income, with an optional description and category
- Past, present and future dates; future ones are labelled **Planned**
- Swipe to delete, with **Undo**
- Add your own categories, or delete the built-in ones

</td>
<td width="50%" valign="top">

### 📅 Your month at a glance
- Big monthly total on Home, plus your latest entries
- Browse any earlier month
- Full history with search and filters, grouped by day

</td>
</tr>
<tr>
<td width="50%" valign="top">

### 📊 Insights that stay honest
- Monthly spending trend and a category breakdown
- Daily average, largest expense, income versus expenses
- Planned (future) money is **never** counted as already spent

</td>
<td width="50%" valign="top">

### 🤲 A personal charity tracker
- Your own amount and percentage, saved separately for every month
- Donations are kept apart from expenses, so nothing is double counted
- A quiet month-end review. A shortfall is a reminder, never a debt

</td>
</tr>
<tr>
<td width="50%" valign="top">

### 💾 Backups you control
- Save everything to a file you choose, and restore it later
- Restore replaces, never merges, and keeps a **safety snapshot** with Undo
- Bad or damaged files are refused, and your data is left untouched

</td>
<td width="50%" valign="top">

### 🧮 Exact money
- Amounts are exact decimals, never floating point
- Nothing is rounded when saved, only when shown
- Switching currency changes how amounts look, never their value

</td>
</tr>
<tr>
<td width="50%" valign="top">

### 🎨 Designed, not defaulted
- Calm dark, light and system themes
- Colour pairs checked against WCAG AA contrast by a test
- 37 display currencies, screen-reader labels, 48 dp touch targets

</td>
<td width="50%" valign="top">

### 🔒 Private by design
- No accounts, no ads, no analytics, no network use
- Your records never leave your phone unless **you** export them
- Open source under the MIT licence; policies are inside the app too

</td>
</tr>
</table>

## 🧭 How it works

```mermaid
flowchart LR
    A([Home<br/>this month]) --> B[Add<br/>expense or income]
    B --> C[(Saved on<br/>your phone)]
    C --> A
    C --> D[Activity<br/>search and filters]
    C --> E[Insights<br/>trends and categories]
    A --> F[Charity<br/>target and donations]
    C --> G[[Backup file<br/>you control]]
```

### The one idea that makes it reliable

Nothing is stored as a running total. The app stores **the things that happened** (each
transaction, each donation) and works every number out from them. The database is the single
source of truth, and every screen simply watches it.

```mermaid
flowchart LR
    T[Tap Save] --> V[ViewModel]
    V --> R[Repository]
    R --> DB[(Database)]
    DB -->|Flow: something changed| H[Home]
    DB --> AC[Activity]
    DB --> IN[Insights]
```

That is why **a total can never go out of step**: edit or delete a transaction and every screen
recalculates from the same records. The rules live in plain Kotlin (`domain/`), covered by unit
tests, including checks that planned money is never counted and that `0.1 + 0.2` is exactly `0.3`.

## 🏗️ Architecture

```mermaid
flowchart TB
    subgraph UI["ui/ (Jetpack Compose)"]
        S[Screens] --> C[Theme and components]
    end
    subgraph VM["ViewModels"]
        M[One per screen<br/>turns data into what to draw]
    end
    subgraph Domain["domain/ (pure Kotlin)"]
        R[Money, planned vs actual,<br/>charity, insights, filters]
    end
    subgraph Data["data/"]
        DB[(Room database)]
        P[(DataStore<br/>settings)]
        B[Backup and restore]
    end
    S -->|user actions| M
    M -->|StateFlow| S
    M --> R
    M --> DB
    M --> P
    M --> B
```

| Layer | Folder | Job |
|---|---|---|
| UI | `ui/` | Draw the screens; report taps. Knows nothing about the rules. |
| State | the ViewModels | Hold what a screen shows and apply actions. |
| Rules | `domain/` | All the money, month, charity and insight logic. No Android code, fully unit-tested. |
| Data | `data/` | The database, the repositories, and backup and restore. |
| Settings | `preferences/` | Theme, currency and other small settings. |

## ⚙️ The rules, in one table

| Rule | What it does |
|---|---|
| Future-dated means **Planned** | Saved and shown, but never counted as spent |
| A transaction belongs to the month of **its own date** | Entered on 20 Nov but dated 5 Dec? It lives in December |
| Donations are **not** expenses | They have their own table, so spending totals never include them |
| A missed charity target is a **reminder** | Never a debt, never carried into the next month |
| Currency changes only the **display** | No conversion, no exchange rates, no internet |
| Restore **replaces**, never merges | A safety snapshot is saved first, and the swap is all-or-nothing |

## 🧱 Tech stack

| | |
|---|---|
| Language | Kotlin 2.0 |
| UI | Jetpack Compose, Material 3, Navigation Compose |
| State | `ViewModel`, `StateFlow`, coroutines |
| Saving | Room (records) and Jetpack DataStore (settings) |
| Backup | kotlinx.serialization (JSON), Android file picker, SHA-256 checksum |
| Tests | JUnit, Room tests, Compose UI tests, contrast and privacy guard tests |
| Min SDK | 26 (Android 8.0), target 35 |

## 🚀 Getting started

```bash
git clone https://github.com/waleedahmedja/MoneyPit.git
cd MoneyPit
```

1. Open the folder in **Android Studio** and let Gradle sync.
2. Press **Run** on an emulator or a phone.
3. Run the tests any time with:

```bash
./gradlew testDebugUnitTest              # fast, on your computer
./gradlew connectedDebugAndroidTest      # needs an emulator or phone
```

On Windows use `.\gradlew` instead of `./gradlew`.

> **Building a release?** See [RELEASING.md](RELEASING.md) for signing, the release smoke test and
> GitHub releases. [QA_CHECKLIST.md](QA_CHECKLIST.md) is the manual test list.

<details>
<summary><b>📁 Project structure</b></summary>

```
app/src/main/java/com/waleedahmedja/moneypit/
├── MainActivity.kt, MainViewModel.kt         the front door
├── MoneyPitApplication.kt, AppContainer.kt   created once at start-up
├── navigation/                               screens and how they connect
├── preferences/                              small settings (DataStore)
├── domain/                                   the rules: pure Kotlin
│   ├── Money.kt                              exact money
│   ├── TransactionMath.kt                    planned versus actual
│   ├── InsightsCalculator.kt                 trend, categories, averages
│   ├── CharityMath.kt, CharityInput.kt       charity targets and checks
│   └── ActivityFilter.kt, SelectedMonthStore.kt, ...
├── data/
│   ├── db/                                   Room: tables, queries, converters
│   ├── repository/                           the only way screens reach the database
│   └── backup/                               export, strict validation, atomic restore
└── ui/
    ├── theme/                                palette, theme, text styles
    ├── components/                           shared pieces (month selector)
    └── home/ activity/ insights/ transactions/ categories/
        charity/ settings/ onboarding/        one folder per feature
app/src/main/assets/legal/                    Privacy Policy, Terms, licences (offline)
```

</details>

## 📚 Learn from the code

New to Android or Kotlin? **[EXPLAIN.md](EXPLAIN.md)** explains every file in plain English, traces
one transaction from tap to saved data, walks through backup and restore, lists the bugs that were
found and fixed, and has interview questions with answers.

## 🗺️ Roadmap

- [x] Expenses, income, categories and planned (future-dated) transactions
- [x] Home dashboard, Activity history, Insights
- [x] Personal charity tracker with month-end review
- [x] Backup and restore with a safety snapshot
- [x] Onboarding, 37 currencies, dark and light themes
- [x] Privacy Policy, Terms of Use and licences inside the app, offline
- [ ] Encrypted backups (optional)
- [ ] Recurring transactions
- [ ] Per-category budgets
- [ ] Export to CSV
- [ ] Tablet and landscape layouts
- [ ] More languages

These are ideas, not promises. Have one of your own? [Open an issue](https://github.com/waleedahmedja/MoneyPit/issues).

<details>
<summary><b>⚠️ Known limitations</b></summary>

- Figures refresh when data changes or the app is reopened, not at midnight while it stays open.
- Backups are readable text and are **not encrypted**, so store them somewhere safe.
- English only; amounts and dates follow your phone's regional format.
- Targets Android 15 (API 35). Publishing on Google Play currently requires API 36 (see RELEASING.md).

</details>

## 🤝 Contributing

Contributions of every size are welcome, from typos to features. Start with
[CONTRIBUTING.md](CONTRIBUTING.md) and the [Code of Conduct](CODE_OF_CONDUCT.md).

## 📄 Legal

[MIT License](LICENSE) &nbsp;|&nbsp; [Privacy Policy](PRIVACY.md) &nbsp;|&nbsp; [Terms of Use](TERMS.md) &nbsp;|&nbsp; [Security](SECURITY.md)

The same documents (plus the open-source licences) are available inside the app under
**Settings > About Money Pit**.

## 📦 How to download

Download the `.apk` file from the [Releases page](https://github.com/waleedahmedja/MoneyPit/releases)
and open it on your phone (Android will ask you to allow installing from that source). You can
compare the SHA-256 checksum in the release notes with your download to be sure it is untouched.
Requires Android 8.0 or newer.

---

<div align="center">

If Money Pit helped you understand where your money goes, a ⭐ on the repo means a lot.

[![Star History](https://api.star-history.com/svg?repos=waleedahmedja/MoneyPit&type=Date)](https://star-history.com/#waleedahmedja/MoneyPit&Date)

**Built by [waleedahmedja](https://github.com/waleedahmedja)**

</div>
