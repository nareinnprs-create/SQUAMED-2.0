# Section 03.04 - Insurance / TPA v1 (chunk 3)

**Verdict: SECTION REVIEW — the platform side of the claim lifecycle is built and green; the payer-facing artefacts (byte-stable TPA / PM-JAY / CGHS claim files, bank-recon statement format) are external formats and are not modelled.**

## 1. Scope

Per `16-CHUNK3-SECTIONS.md` 03.04: *"Payer registry, policy capture, cashless pre-auth workflow, claim assembly adapters (TPA/PM-JAY/CGHS golden files, byte-stable), status tracking, queries, denial reason codes, settlement + bank recon."*

Five of those are the platform's own lifecycle; two are file formats defined by payers. The lifecycle is built, the formats are named.

## 2. Key artifacts

**Migration `V115`**: `insurance.payer`, `policy`, `preauth`, `claim`, `claim_line`, `claim_status_history`, `denial`; `insurance:read:claim` / `insurance:manage:claim` granted to `SYSTEM_ADMIN`, `HOSPITAL_ADMIN`, `BILLING_STAFF`. Additive only.

**Backend**
- `insurance/domain/InsuranceEntities.kt`, `repository/InsuranceRepositories.kt`.
- `insurance/service/InsuranceService.kt` — payers, policies, pre-auth decision with quota, claim assembly, submission, status/denial/settlement.
- `insurance/api/InsuranceController.kt` — 11 endpoints under `/api/v1/insurance/*` and `/api/v1/claims/*`.
- `EventCatalog` — seven entries: `insurance.preauth_requested|approved|rejected`, `insurance.claim_submitted|queried|denied|settled`.

## 3. Gap closure

- **Payer registry** — typed (`TPA`, `PMJAY`, `CGHS`, `CORPORATE`, `GOVERNMENT`), unique per hospital, and an unknown type is a 400 rather than a free string.
- **Policy capture** — validity window and coverage limit; a policy outside its window is not "covered", and the remaining coverage is **derived** from approved pre-auths rather than stored twice.
- **Cashless pre-auth with quota tracking** — an approval consumes coverage; a request above the remaining limit is refused (`INSURANCE_PREAUTH_EXCEEDS_COVERAGE`), and a rejection requires a reason. A decided pre-auth cannot be re-decided.
- **Claim assembly** — lines are **copied from the invoice at assembly time**, so a later invoice edit cannot silently change a submitted claim; one claim per invoice; the invoice must belong to the same hospital and the policy's patient.
- **Status tracking + queries** — `ASSEMBLED → SUBMITTED → QUERIED | DENIED | SETTLED`, with an append-only history row per transition.
- **Denial reason codes** — a denial must carry both a code and a reason, and both are kept (`insurance.denial`), so reason-code analysis has data instead of a boolean.
- **Settlement** — partial settlement is recorded (`settledAmount` ≤ claim total), not forced to the full amount.

## 4. Gates 1-12

| Gate | Result | Evidence |
|---|---|---|
| 1 Functional completeness | PASS (partial) | `insuranceClaimsCoverage` green; payer file formats + bank recon owed |
| 2 Zero-stub | PASS | no stubs |
| 3 Types | PASS | `compileKotlin` + `compileIntegrationTestKotlin` |
| 4 Lint + format | PASS | `ktlintCheck` clean |
| 5 Tests | PASS (local) | `integrationTest` BUILD SUCCESSFUL 11m51s - 120 PIT, 0 failures; `test jacocoTestReport jacocoTestCoverageVerification` BUILD SUCCESSFUL - 57 unit, 0 failures; JaCoCo instruction 84.91% (>=0.80) |
| 6 Accessibility | PASS | no UI change |
| 7 Design system | PASS | no UI change |
| 8 Contracts | PASS | OpenAPI snapshot regenerated from live `/api-docs`; api-client stamped `5bfa6a4a…`; ContractTests green |
| 9 Data | PASS | `V115` additive; unique claim per invoice; cross-tenant claim read denied |
| 10 Audit | PASS | controller-mediated writes; assembly/submission record the actor |
| 11 Docs | PASS | this report; LEDGER row; chunk-03 FINAL |
| 12 Exit item | PASS (partial) | 03.07 exit's claim slice |

## 5. Tests

Named PIT **`insuranceClaimsCoverage`** (full chain: 120 PIT + 57 unit, 0 failures; JaCoCo 84.91%):

1. Payer + policy capture; remaining coverage starts at the limit.
2. Pre-auth 6,000 approved → remaining 4,000; a 5,000 request is refused; a rejection without a reason is refused.
3. Claim assembled from an invoice → line copied, total from the invoice; a second assembly for the same invoice is refused.
4. Submit → deny without a code refused → deny with `PAY-01` keeps code and reason; history records every transition.
5. Second claim settles at a partial amount (250 of 300).
6. Hospital B cannot read hospital A's claim.

## 6. What is still owed

- **TPA / PM-JAY / CGHS byte-stable claim files** (`D6` payer list) — each payer defines its own layout. The platform assembles a canonical claim; the renderer is the adapter.
- **Bank-recon statement format** — a bank artefact; `billing.recon_statement` already exists for cash recon, but an insurer settlement file is a different format.
- **Eligibility check** — policy capture is manual today; a payer eligibility API needs the payer integration.
- **Payment gateway** (`exp:E4`) — unchanged and unrelated to the claim lifecycle.

## 7. Deviations

- **No invented denial-code list.** Codes are payer-defined, so the platform validates presence and stores what the payer sent; a hard-coded list would reject real codes and drift from every payer's catalogue.
- **Claim lines are copies, not references.** Referencing invoice lines would let a late invoice edit change a claim that was already submitted — the one thing a claim must never do.
