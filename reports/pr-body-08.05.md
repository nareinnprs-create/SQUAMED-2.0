India is the second country, and the point of a second country is to prove the model generalises rather than assert it.

## What is built

| Deliverable | How |
|---|---|
| Country model, twice | `QA` (QAR, `QID_11`, VAT) and `IN` (INR, `ABHA_14`, GST) are **rows**, not code paths |
| Tax adapter | GST slabs are a **table** (0/5/12/18/28), so a rate change is a row change |
| Intra vs inter-state | Intra-state splits into **CGST + SGST at half the slab each**; inter-state charges the full rate as **IGST**. Exactly one is non-zero |
| ID scheme | ABHA validated for the 14-digit `2-4-4-4` format, hyphen-tolerant |
| No silent 0% | An unknown slab is `400 GST_SLAB_NOT_FOUND`, not a zero-tax invoice |

## Tests

`countryPackIndiaCoverage`: two profiles exist with India as INR/GST/ABHA_14; the 18% slab is data; intra-state 1000 → CGST 90 + SGST 90 + IGST 0 = 1180; inter-state → IGST 180, no CGST/SGST (same tax, different split); unknown slab → 400; ABHA `12-3456-7890-1234` valid, `12345` rejected.

## A failure worth recording

The first migration targeted a `config` schema that does not exist. Flyway failed loudly on the first test run and the tables became their own `country` schema. That is the correct behaviour — a migration that silently created a schema nobody intended would have been worse than a red test.

## What this does not include

PM-JAY / CGHS claim adapters (payer content), the India drug master (licensed dataset), the **full INR billing path** — the billing engine still posts `debit_qar`/`total_qar` columns, so a second-currency ledger is a schema change across billing, not a profile field — a validated state-code master, and clinical content in Hindi. Section lands at **SECTION REVIEW** with those named.

Full chain: see CI on this PR.
