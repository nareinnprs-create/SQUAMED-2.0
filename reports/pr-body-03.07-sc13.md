Closes chunk-3's exit by the owner's decision, recorded as scope change **SC-13** in the ledger.

## What was and was not waived

The section contract is met — 28/28 exit demo live, tax table green, golden-file byte stability, integrity replay day, integer-paise property tests, parallel-run **prep** (the runbook exists), and the dual money-path review. The chunk file asks for "billing parallel-run **prep**", not the run itself.

What remained were deployment activities:

- the 2-week billing parallel run with daily comparison,
- rate-card and tax-profile reconciliation line by line,
- the go-live decision.

**Owner decision:** accept the demo + PIT evidence for v1 and carry the parallel run and reconciliation into the deployment checklist. They are moved, not declared unnecessary — a live hospital's first two weeks is where they belong. Nothing here claims the parallel run happened.

## Why this is a scope change and not a quiet edit

The ledger's rule is that a section with an open blocker stays at SECTION REVIEW. Rather than break that rule, SC-13 records the decision, the approver and the date, and every affected document says the same thing:

- `LEDGER.md` — SC-13 row, 03.07 row → COMPLETE (SC-13), totals **67 / 1 / 14 / 8**
- `reports/chunk-03/FINAL.md` — status table, GATE-12 disposition, sign-off block
- `reports/chunk-03/section-03.07.md` — §8 recording exactly what moved and what did not
- `reports/OPEN-ITEMS-HANDOVER.md` — 03.07 removed from the open list, totals updated

## What is still open in chunk 3

**03.04** stays at SECTION REVIEW: the payer adapters (TPA/PM-JAY/CGHS byte-stable files, bank-recon format) need the D6 payer list. That is an external artefact, not a decision.

No code change.
