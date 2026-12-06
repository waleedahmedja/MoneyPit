# Money Pit backup format (version 1)

A backup is one UTF-8 JSON file, normally named `MoneyPit_Backup_YYYY-MM-DD.json`. It is created
and restored through Android's file picker, so Money Pit never needs storage permissions and never
sends the file anywhere. **It contains your financial records in plain text (it is not encrypted),
so keep it somewhere safe.**

## Top level

| Field | Type | Meaning |
|---|---|---|
| `format` | string | Always `"MoneyPitBackup"`. Anything else is rejected. |
| `formatVersion` | integer | `1`. A larger number means a newer app made the file and it is rejected with a clear message. |
| `appVersion` | string | Version of Money Pit that wrote the file (information only). |
| `exportedAt` | string | ISO-8601 UTC time of export, for example `2026-11-09T10:15:30Z`. |
| `checksum` | string | SHA-256 (hex) of the canonical compact JSON of `data`. Detects damage or hand edits. It is an integrity check, **not** encryption or a signature. |
| `data` | object | All the records, below. |

## `data`

- `preferences`: `theme` (`DARK`/`LIGHT`/`SYSTEM`), `currencyCode` (ISO 4217, for example `PKR`),
  `incomeTrackingEnabled`, `charityEnabled`. The "onboarding complete" flag is never exported or restored.
- `categories[]`: `id`, `name`, `type` (`EXPENSE`/`INCOME`/`BOTH`), `iconId`, `isPredefined`, `createdAt`.
- `transactions[]`: `id`, `type` (`EXPENSE`/`INCOME`), `amount`, `description` (nullable), `categoryId` (nullable),
  `date` (`YYYY-MM-DD`), `createdAt`, `updatedAt`.
- `charityMonths[]`: `id`, `yearMonth` (`YYYY-MM`), `basis`, `percentage`, `createdAt`, `updatedAt`.
- `charityDonations[]`: `id`, `monthId`, `amount`, `description` (nullable), `date`, `createdAt`, `updatedAt`.
- `charityReviews[]`: `id`, `monthId`, `finalBasis`, `finalPercentage`, `finalTarget`, `totalDonated`,
  `unfulfilledAmount`, `extraAmount`, `note` (nullable), `completedAt`.

Conventions: money is **exact decimal text** (`"1234.50"`, never a floating-point number); dates are ISO text
with no timezone, so a transaction keeps its calendar day; `createdAt`/`updatedAt`/`completedAt` are Unix
milliseconds; IDs are opaque strings.

## What is checked before a restore touches anything

The file is rejected, and your existing data left exactly as it was, if it is: empty, not valid JSON, not a
Money Pit backup, from a newer unsupported version, missing required fields, failing its checksum, or
inconsistent: duplicate IDs, a transaction using a category that is not in the file, zero/negative or malformed
amounts, bad dates or enum values, a donation or review pointing at a missing month, a donation dated outside
its month, two reviews for one month, two records for one calendar month, a percentage above 100, or an
unknown currency. Files over 25 MB are refused.

## Restore behaviour

1. The file is read and fully validated (nothing is changed yet).
2. You see what it contains and must explicitly confirm that ALL current data will be replaced.
3. A snapshot of your current data is saved in the app's private storage (the newest 3 are kept). If that
   fails, the restore does not happen.
4. All current records are removed and the backup's records inserted inside ONE database transaction. Any
   failure rolls everything back. There is no merging.
5. Settings (theme, currency, income tracking, charity) are then applied.
6. Settings > Backup > "Undo last restore" restores the newest snapshot the same way.

## Future versions

`formatVersion` 2 and later will upgrade older files before validation. A file is never guessed at:
an unsupported version is refused.
