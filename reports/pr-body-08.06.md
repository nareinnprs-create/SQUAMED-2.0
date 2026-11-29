Builds the consolidation engine and FX rate book — the parts a group CFO actually reads.

## What is built

| Deliverable | How |
|---|---|
| Multi-entity consolidation | Each hospital's journal lines summed by account family (revenue `4*`, expense `5*`) for the period, converted to the reporting currency, reported per hospital **with the rate used** |
| Multi-currency + FX | Rate book keyed by (base, quote, day); latest rate on/before the date, inverse-pair fallback, and **`FX_RATE_NOT_FOUND`** instead of an assumed 1:1 |
| Intercompany elimination | Eliminated on **both sides** — the seller's revenue and the buyer's expense — with the amount reported per hospital and in total |
| Balance check | Every hospital reports `balanced` (debits = credits for the period), so a consolidation cannot silently include a broken ledger |
| Group membership | An intercompany transaction requires both hospitals to belong to the group it is recorded against |

## A real bug caught by the test

My first elimination subtracted the intercompany amount from **both** revenue and expense at **every** hospital. That would have produced a **negative expense** for the seller and double-counted the elimination. It now removes revenue from the seller and expense from the buyer — the only reading where "group revenue" means what the group earned outside itself.

The PIT makes that visible: revenue 700, expenses 200, net 500, and the eliminated total is **600** because it is both sides of the same 300 transaction.

## Tests

`groupFinanceFxCoverage`: two hospitals post revenue and expense journals; a QAR→USD rate is recorded; intercompany A→B is eliminated; consolidation in the hospitals' currency gives 700 / 200 / 500 with both hospitals balanced; consolidation in QAR applies the recorded rate (2548.2 / 728.1 ±1.0); a currency with no rate is refused with `FX_RATE_NOT_FOUND`.

## What this does not include

Group procurement/billing at scale, the international desk (hedging/forward cover), FX revaluation and the translation reserve, AP/AR balance-sheet consolidation (only revenue/expense today), and intercompany matching between two independently booked entries. Section lands at **SECTION REVIEW** with those named.

Full chain: see CI on this PR.
