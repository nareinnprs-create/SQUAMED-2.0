03.04 was gated on the payer list (`D6`) and `exp:E4`. Those gate the *payer adapters*, not the platform's claim lifecycle — which is the bulk of the section and needs nothing external. It is built; the section lands at **SECTION REVIEW** with the payer file formats named.

## What is built

| Deliverable | How |
|---|---|
| Payer registry | Typed (`TPA`, `PMJAY`, `CGHS`, `CORPORATE`, `GOVERNMENT`), unique per hospital, unknown type → 400 |
| Policy capture | Validity window + coverage limit; remaining coverage **derived** from approved pre-auths, not stored twice |
| Cashless pre-auth with quota | An approval consumes coverage; a request above the remaining limit is refused; a rejection needs a reason; a decided pre-auth cannot be re-decided |
| Claim assembly | Lines **copied from the invoice at assembly time**, so a later invoice edit cannot change a submitted claim; one claim per invoice; invoice must match the hospital and the policy's patient |
| Status tracking + queries | `ASSEMBLED → SUBMITTED → QUERIED / DENIED / SETTLED`, append-only history per transition |
| Denial reason codes | Code **and** reason required, both stored — so reason-code analysis has data instead of a boolean |
| Settlement | Partial settlement recorded (≤ claim total), not forced to full |
| Events | `insurance.preauth_requested/approved/rejected`, `insurance.claim_submitted/queried/denied/settled` added to the catalog |

## Evidence

- PIT `insuranceClaimsCoverage`: quota consumed and exceeded; rejection without reason refused; claim assembled with the invoice line; duplicate assembly refused; denial without code refused, with `PAY-01` accepted and kept; partial settlement (250 of 300); cross-tenant claim read denied.
- OpenAPI regenerated from live `/api-docs`; api-client stamped `5bfa6a4a…`.
- Full chain: see CI on this PR.

## What this does not claim

- **No byte-stable TPA/PM-JAY/CGHS files.** Each payer defines its own layout; the platform assembles a canonical claim and the renderer is the adapter. Writing a plausible-looking file for a payer whose spec I don't have would be worse than shipping none.
- **No bank-recon statement format.** `billing.recon_statement` covers cash recon; an insurer settlement file is a different artefact.
- **No eligibility API.** Policy capture is manual until a payer integration exists.
- **No invented denial-code list.** Codes are payer-defined; a hard-coded list would reject real codes and drift from every catalogue.

Ledger: 03.04 PLANNED → SECTION REVIEW.
