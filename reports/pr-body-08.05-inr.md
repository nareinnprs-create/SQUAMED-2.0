The first real step of 08.05's "full billing+claim path for market #2": the billing and finance tables were built for one currency and named their amount columns `*_qar`. A second market needs the unit written down.

## What is built (`V131`)

| Deliverable | How |
|---|---|
| Invoice currency | `billing.invoice.currency` (default `QAR`); `issueInvoice` stamps the **hospital's** currency |
| Journal currency | `finance.journal_entry.currency`; `postJournal` stamps the hospital's currency |
| Visible to clients | `InvoiceView.currency`, so the unit is readable rather than inferred from a column name |
| Consistency with 08.06 | The consolidation already converted from `hospital.currency`; it now reads a field that the writer actually sets |

## Tests

`documentCurrencyCoverage`: an INR hospital's invoice reports `INR`, a QAR hospital's reports `QAR`, and a manual journal at the INR hospital reports `INR`.

## Recorded debt, not an oversight

**The columns are still named `*_qar`.** Renaming them to `*_amount` is mechanical but touches every query, view and client field; bundling that with the behaviour change would make both harder to review. `V131`'s header says so, and the section report repeats it, so the next person inherits the reasoning rather than a mystery.

## What this does not include

PM-JAY / CGHS claim adapters (payer content), the India drug master (licensed dataset), a validated state-code master, Hindi clinical content, and the `*_qar` → `*_amount` rename itself.

Full chain: see CI on this PR.
