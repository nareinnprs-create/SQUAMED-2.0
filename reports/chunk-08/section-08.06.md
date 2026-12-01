# Section 08.06 - Group finance consolidation + FX (chunk 8)

**Verdict: SECTION REVIEW — consolidation, FX conversion and intercompany elimination are built and green; group procurement/billing at scale, the international desk, revaluation postings and AP/AR consolidation remain.**

## 1. Scope

Per `21-CHUNK8-SECTIONS.md` 08.06: *"Multi-entity GL consolidation, inter-hospital transactions, group procurement/billing at scale, multi-currency + FX (international desk + market #2)."*

This slice builds the consolidation engine and the FX rate book — the parts a group CFO actually reads. Procurement at scale and the international desk are workflows on top of them.

## 2. Key artifacts

**Migration `V119`**: `finance.fx_rate` (one rate per pair per day), `finance.intercompany_transaction` (group-scoped), `finance:read|manage:consolidation`.

**Backend**
- `finance/domain/GroupFinanceEntities.kt`, `repository/GroupFinanceRepositories.kt`.
- `finance/service/GroupFinanceService.kt` — rate book, conversion, intercompany, consolidation.
- `finance/api/GroupFinanceController.kt` — 5 endpoints under `/api/v1/finance` and `/api/v1/group/{id}`.

## 3. Gap closure

- **Multi-entity consolidation** — each hospital's journal lines are summed by account family (revenue `4*`, expense `5*`) for the period, converted to the reporting currency, and reported per hospital with the rate that was used.
- **Multi-currency + FX** — a rate book keyed by (base, quote, day). Conversion uses the latest rate on or before the date, falls back to the inverse pair, and **fails with `FX_RATE_NOT_FOUND`** rather than assuming 1:1.
- **Intercompany elimination** — an intercompany transaction is eliminated on **both sides**: the seller's revenue and the buyer's expense. The response reports the eliminated amount per hospital and in total, so the reader can see what was removed.
- **Balance check** — every hospital reports `balanced` (debits = credits for the period), so a consolidation cannot silently include a broken ledger.
- **Group membership enforced** — an intercompany transaction requires both hospitals to belong to the group it is recorded against.

## 4. Gates 1-12

| Gate | Result | Evidence |
|---|---|---|
| 1 Functional completeness | PASS (partial) | `groupFinanceFxCoverage` green; procurement at scale, international desk, revaluation owed |
| 2 Zero-stub | PASS | no stubs |
| 3 Types | PASS | `compileKotlin` + `compileIntegrationTestKotlin` |
| 4 Lint + format | PASS | `ktlintCheck` clean |
| 5 Tests | PASS (local) | `integrationTest` BUILD SUCCESSFUL 15m36s - 124 PIT, 0 failures; `test jacocoTestReport jacocoTestCoverageVerification` BUILD SUCCESSFUL - 57 unit, 0 failures; JaCoCo instruction 84.91% (>=0.80) |
| 6 Accessibility | PASS | no UI |
| 7 Design system | PASS | no UI |
| 8 Contracts | PASS | OpenAPI regenerated; client stamped `16e058e1…` |
| 9 Data | PASS | `V119` additive; unique rate per pair per day |
| 10 Audit | PASS | rate changes and intercompany postings record the actor |
| 11 Docs | PASS | this report; LEDGER row |
| 12 Exit item | PASS (partial) | 08.08's group-finance slice |

## 5. Tests

Named PIT **`groupFinanceFxCoverage`** (full chain: 124 PIT + 57 unit, 0 failures; JaCoCo 84.91%):

1. Two hospitals in a group post a revenue journal (A) and an expense journal (B).
2. An FX rate QAR→USD is recorded; a rate is never assumed.
3. An intercompany transaction A→B is recorded and eliminated on both sides.
4. Consolidated in the hospitals' own currency: revenue 700, expenses 200, net 500, elimination 600 (300 revenue + 300 expense), both hospitals balanced.
5. Consolidated in QAR: the recorded rate is applied (2548.2 / 728.1 within 1.0).
6. A currency with no recorded rate is refused with `FX_RATE_NOT_FOUND`.

## 6. What is still owed

- **Group procurement/billing at scale** — shared catalogues, group-level contracts and consolidated purchasing are workflows, not tables.
- **International desk** — treasury operations (hedging, forward cover) are outside this slice.
- **FX revaluation and translation reserve** — closing-rate revaluation of monetary balances and the CTA posting are not implemented; only transaction-date conversion is.
- **AP/AR consolidation** — the engine consolidates revenue and expense accounts. Balance-sheet consolidation (intercompany receivables/payables netting) needs the matching/confirmation workflow.
- **Intercompany matching** — a transaction is recorded once and eliminated symmetrically; real groups reconcile two independently booked entries.

## 7. Deviations

- **Elimination is side-specific.** The first implementation subtracted the intercompany amount from *both* revenue and expense at *every* hospital, which would have produced a negative expense for the seller. It now removes revenue from the seller and expense from the buyer — the only reading that makes the group total mean "what the group earned outside itself".
- **`fxRate` is reported per hospital.** A consolidation that only shows converted totals hides the rate it used; the row carries it so a CFO can check the arithmetic.

## 9. Second slice: the balance-sheet side

Consolidation reported revenue and expenses; a group CFO also needs what is owed in and out.

- **Receivables** — every invoice with `amountDueQar > 0`, converted to the reporting currency **at the invoice's own currency** (which `V131` now records).
- **Payables** — every AP invoice with an outstanding balance (`amountQar - paidQar`), converted from the hospital's currency.
- **Intercompany elimination on the balance sheet** — the seller's receivable and the buyer's payable from the same intercompany transaction are removed, on the same side-specific rule as revenue and expense.
- Totals: `totalReceivables`, `totalPayables`, alongside the existing revenue/expense/net.

**PIT `groupBalanceConsolidationCoverage`:** A holds an unpaid 500 invoice and B an unpaid 300 supplier invoice; an intercompany 100 leaves **A receivables 400** and **B payables 200**, with group totals 400 / 200.

**Still owed:** group procurement at scale, the international desk, FX revaluation and the translation reserve, and intercompany matching between two independently booked entries (today a transaction is recorded once and eliminated symmetrically).
## 10. Third slice: FX revaluation

A foreign-currency balance booked at one rate and still open at another is worth a different amount in the hospital's own currency. That difference is unrealised until settlement, so it posts to a gain/loss account, not to revenue.

- **Which balances** — in this platform an invoice is always issued in its hospital's own currency, so the balances that are genuinely foreign are the **intercompany** ones (a group company billed in another currency). Those, and only those with status `POSTED`.
- **Side-specific sign** — the receiving hospital holds a receivable (a rate rise is a gain); the paying hospital owes a payable (the same rise is a loss). Both post against the same closing date.
- **Idempotent per (hospital, closing date)** — the journal source id is derived from `hospitalId|asOf`, and `postJournal` refuses a duplicate `(sourceType, sourceId)`. Re-running a closing date computes the same delta and posts nothing the second time.

**PIT `fxRevaluationCoverage`:** a 100 USD intercompany balance between two QAR hospitals, booked at 3.60 and closed at 3.70. Hospital B (receiving) reports **+10 QAR** and posts a journal; hospital A (paying) reports **−10 QAR**; the second run on the same closing date reports +10 again but posts **no** journal.

**Still owed:** the translation reserve (cumulative revaluation kept as an equity line rather than each period's P&L), and revaluation of ordinary AR/AP once invoices can be issued in a currency other than the hospital's own.
## 11. Fourth slice: intercompany matching

A transaction used to be recorded once and eliminated symmetrically. Real groups book two sides independently, so the two rarely agree to the dirham.

- **Confirmation** — `POST /group/{groupId}/intercompany/{transactionId}/confirm` records the amount the counterparty actually booked. A hospital user is pinned to their own hospital and cannot confirm the other side; a platform admin names the party in the body. A hospital that is not a party to the transaction is refused.
- **Match state** — derived, not stored in `status`: `UNCONFIRMED`, `MATCHED` or `DISCREPANCY`, with the signed `difference`. `status` stays `POSTED` so the transaction remains visible to consolidation.
- **Elimination** — the amount both sides agree on, `min(recorded, confirmed)`. Unconfirmed transactions still eliminate in full, so behaviour is unchanged until someone confirms.
- **Discrepancy report** — `intercompanyDiscrepancies` on the consolidation view lists every confirmed-but-different transaction with recorded, confirmed and difference.

**PIT `intercompanyMatchingCoverage`:** A bills B 500 QAR. Unconfirmed, the group eliminates 1000 (both sides). B confirms 450: elimination drops to **900** and one discrepancy of **50** is reported. A hospital outside the transaction is refused with 400. B then confirms 500: `MATCHED`, difference 0, elimination back to **1000** and the discrepancy list empty.

**Still owed:** netting across multiple documents between the same pair, and matching on document reference (today it is amount-only, per transaction).
## 12. Fifth slice: group procurement

Each hospital buys on its own. The group needs two numbers it could not get before: what it spends, and what it is about to buy twice.

- **`GET /group/{groupId}/procurement/spend?from&to&currency`** — purchase orders issued in the window, per hospital, converted to the reporting currency at the window's closing date; plus a vendor breakdown and a group total. Conversion happens per hospital, so a group total is never a sum of mixed currencies.
- **`GET /group/{groupId}/procurement/consolidation`** — open requisitions (`SUBMITTED`, `APPROVED`) aggregated by item code across the group: total quantity, how many hospitals are asking, estimated value. Drafts are not commitments and are excluded; an `ORDERED` requisition leaves the list because it has been placed.

**Read-only on purpose.** A group award workflow (tender, split award, rebate) is a purchasing *policy*; inventing one here would be a policy decision dressed up as code.

**PIT `groupProcurementCoverage`:** A submits 10 gloves at 2, B submits and approves 15 at 2 → the consolidation reports one line of **25 gloves from 2 hospitals, 50 QAR**. A draft of 99 gloves does not move the number. A then approves and orders its 10 → group spend shows **20 QAR, one order at A, none at B**, one vendor bucket, and the consolidation drops to B's 15.

**Still owed in 08.06:** the international desk (forward cover / hedging), the translation reserve, and the award workflow this slice deliberately leaves to purchasing.
## 13. Sixth slice: the tenant's month, not the server's

The period fix in the previous slice used the **server's** zone for every tenant. A group in Doha and
Singapore has two Decembers, so "December" has to mean the hospital's December.

- `Periods.monthWindow(period, zone)` / `dayWindow(from, to, zone)` now take the zone; `Periods.zoneOf(name)`
  resolves an IANA id and falls back to the server zone for blank or unparseable values.
- The BI, benchmark, ESG, finance posting windows and the group procurement spend window each use **that
  hospital's** zone. Procurement computes a window per hospital instead of one for the group, and reads
  the orders once for both the per-hospital rows and the vendor totals.
- `timezone` was already a hospital column (default `UTC`) but was never validated: an unresolvable name
  would silently behave as UTC. Create and update now refuse it with `HOSPITAL_TIMEZONE_INVALID`.

**Tests:** `PeriodsTest` grows to 7 — the same period is an 11-hour-different window in Doha and
Kiritimati, a day window honours the zone, and an unknown/blank zone falls back. `hospitalTimezoneCoverage`
proves the round trip and both refusals (create and update).

**What the PIT cannot prove, and why:** the window *selection* only differs between zones near a month
boundary, so an integration test that asserted it would pass 29 days a month and fail the others. That
path is covered by the unit tests, and the wiring is a single call per service — the same shape the
original defect had, which is why it survived so long.
## 14. Seventh slice: the international desk

Forward cover: a commitment to exchange a notional at a fixed rate on a maturity date, marked to the
closing rate until it settles.

- **`POST /finance/fx-forwards`** — counterparty, pair, notional, contracted rate, maturity. Refused:
  a past maturity, a zero/negative notional or rate, and a "pair" whose two currencies are the same.
- **`GET /finance/fx-forwards?asOf`** — the desk, with the closing rate and the mark-to-market
  `notional × (closing − contracted)`. No rate for the pair means **no valuation**, not 1:1.
- **`GET /finance/fx-exposure?asOf`** — open contracts grouped by pair: notional and mark-to-market, so
  the desk sees what is covered and by how much.
- **`POST /finance/fx-forwards/{id}/settle`** — a settled contract leaves the open exposure.

**Not posted to the ledger, deliberately.** An open forward is a commitment; booking an unrealised gain
on it every close is an accounting policy the hospital must choose. This service computes the number and
does not decide what to do with it.

**A precision bug this caught:** the first version derived the closing rate with `convert(1, base, quote)`,
which rounds money to two decimals - 0.026 became 0.03 and the mark-to-market was wrong by 500 QAR on a
100,000 JPY contract. The rate is now read from the rate table at full precision (8 dp), with the inverse
pair handled explicitly.

**PIT `fxForwardCoverage`:** 100,000 JPY at 0.025; with no rate at the valuation date the contract lists
unvalued; a closing 0.026 gives mark-to-market **100 QAR**; the exposure line carries the notional and the
same 100; settling empties the open exposure. Past maturity and a same-currency pair are both refused.
## 15. Eighth slice: the translation reserve

Consolidation translated **everything** at the closing rate. Under IAS 21 income and expenses translate at
the period's **average** rate; the difference between that and the closing rate is the translation reserve.

- `averageRateFor` takes the mean of the rates recorded inside the period (direct pair, else inverse at 8 dp);
  with no rate inside the period the closing rate stands in rather than inventing a number.
- Revenue and expenses now translate at the average. Receivables and payables stay at the closing rate,
  which is correct for monetary balances.
- Each hospital row carries `averageRate` and `translationAdjustment` (period result × (closing − average));
  the group carries `totalTranslationReserve`.

**Reported, not posted.** The reserve is an equity movement; whether to book it, and to which account, is
an accounting policy for the hospital, so this reports the number and stops there.

**A precision fix that came with it:** `rateFor` derived the displayed rate through `convert(1, …)`, which
rounds to two decimals. Rates are now read from the table at 8 dp, so 1/0.2747 is 3.640335 rather than
3.64 - the difference between 2548.2 and 2548.0 on a 700 invoice.

**PIT `translationReserveCoverage`:** a CHF hospital reports in QAR over October with rates 4.00 and 4.10 →
average **4.05**, revenue 700 × 4.05 = **2835.00** (not 2870 at the close), translation adjustment
**35.00**, and the same figure as the group reserve. The pair and month are unique to this test because the
rate table is global and persists between runs - a lesson from the FX revaluation slice.