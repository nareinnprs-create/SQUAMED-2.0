Intercompany was recorded once and eliminated symmetrically. Real groups book two sides independently, so the two rarely agree — and today a disagreement would be silently cancelled against the group's own profit.

## What is built

| Deliverable | How |
|---|---|
| Confirmation | `POST /api/v1/group/{groupId}/intercompany/{transactionId}/confirm` `{ "confirmedAmount": 450, "hospitalId": "<optional, platform admins>" }` |
| Who may confirm | A hospital user is pinned to their own hospital and cannot confirm the other side; a platform admin names the party. A hospital that is not a party is refused |
| Match state | Derived, not stored in `status`: `UNCONFIRMED` / `MATCHED` / `DISCREPANCY`, with signed `difference` |
| Elimination | `min(recorded, confirmed)` per transaction. Unconfirmed still eliminates in full — behaviour unchanged until someone confirms |
| Discrepancy report | `intercompanyDiscrepancies` on the consolidation view: recorded, confirmed, difference |
| Storage | `V132` adds `counterparty_amount`, `counterparty_confirmed_at`, `counterparty_confirmed_by` |

`status` deliberately stays `POSTED`: the ledger fact and the reconciliation state are different things, and consolidation must keep seeing the transaction.

## Test

`intercompanyMatchingCoverage`: A bills B 500 QAR.

- Unconfirmed — eliminated 1000 (both sides)
- A hospital outside the transaction — **400**
- B confirms 450 — `DISCREPANCY`, difference 50, elimination **900**, one discrepancy listed
- B confirms 500 — `MATCHED`, difference 0, elimination **1000**, discrepancy list empty

The 900 step is the point: 50 of the group's intercompany revenue is not agreed and stays in the consolidated numbers instead of cancelling itself.

## What this does not include

Netting across multiple documents between the same pair, and matching on document reference — today it is amount-only, per transaction.

Full chain: see CI on this PR.
