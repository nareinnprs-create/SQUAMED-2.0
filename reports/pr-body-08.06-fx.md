Consolidation now revalues open foreign-currency balances at the closing rate and books the difference, once per closing date.

## What is built

| Deliverable | How |
|---|---|
| Which balances | Foreign-currency **intercompany** balances with status `POSTED`. An invoice is always issued in its hospital's own currency, so those are the balances that are genuinely foreign today |
| Revaluation | Booked value (`convert` at booking date) vs closing value (`convert` at `asOf`), per balance |
| Side-specific sign | Receiving hospital holds a receivable — a rate rise is a gain; paying hospital owes a payable — the same rise is a loss |
| Posting | Debit `1100` / credit `4900` (or the reverse), through the existing `postJournal` |
| Idempotency | Source id derived from `hospitalId\|asOf`; `postJournal` refuses a duplicate `(sourceType, sourceId)` |
| API | `POST /api/v1/finance/fx-revaluation` `{ "asOf": "2026-12-31" }` |

## Test

`fxRevaluationCoverage`: a 100 USD intercompany balance between two QAR hospitals, booked at 3.60 and closed at 3.70.

- Hospital B (receiving) — **+10 QAR**, journal posted, one line revalued
- Hospital A (paying) — **−10 QAR**, the mirror of B's gain
- Second run on the same closing date — +10 computed again, **no second journal**

## What this does not include

The translation reserve (cumulative revaluation held as an equity line instead of each period's P&L), and revaluation of ordinary AR/AP — that becomes relevant only once an invoice can be issued in a currency other than the hospital's own.

Full chain: see CI on this PR.
