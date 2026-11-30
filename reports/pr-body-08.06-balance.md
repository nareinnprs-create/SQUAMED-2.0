Consolidation reported revenue and expenses. A group CFO also needs what is owed in and out, and the intercompany balances that must not be counted twice.

## What is built

| Deliverable | How |
|---|---|
| Receivables | Every invoice with `amountDueQar > 0`, converted **at the invoice's own currency** — the field `V131` added |
| Payables | Every AP invoice with an outstanding balance (`amountQar - paidQar`), converted from the hospital's currency |
| Balance-sheet elimination | The seller's receivable and the buyer's payable from the same intercompany transaction are removed, on the same side-specific rule already used for revenue and expense |
| Totals | `totalReceivables`, `totalPayables` alongside revenue / expenses / net |

## Tests

`groupBalanceConsolidationCoverage`: hospital A holds an unpaid 500 invoice, hospital B an unpaid 300 supplier invoice, and an intercompany 100 sits between them. The consolidation reports **A receivables 400** and **B payables 200** — both reduced by exactly the eliminated intercompany amount — with group totals 400 / 200.

That is the check that matters: without elimination the group would claim 500 + 300 of external balances when 100 of it is money it owes itself.

## What this does not include

Group procurement at scale, the international desk (hedging/forward cover), FX revaluation and the translation reserve, and intercompany matching between two independently booked entries — today a transaction is recorded once and eliminated symmetrically.

Full chain: see CI on this PR.
