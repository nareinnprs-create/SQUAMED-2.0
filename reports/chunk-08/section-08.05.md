# Section 08.05 - Country pack #2: India (chunk 8)

**Verdict: SECTION REVIEW — the country model and the GST rule are built and green; the payer claim adapters, the India drug master and the full INR billing/claim path remain.**

## 1. Scope

Per `21-CHUNK8-SECTIONS.md` 08.05: *"Regulation model proven (Country→Regulation→Rule→Workflow→Evidence): tax adapter, claim adapters, ID scheme, drug master, localization; full billing+claim path for market #2."*

The point of a *second* country is to prove the model generalises. This slice proves it for the two things that are law rather than content: the tax rule and the identity format. Claim adapters and the drug master are content from payers and the regulator.

## 2. Key artifacts

**Migration `V121`**: `country.country_profile` (Qatar and India seeded), `country.gst_slab` (0/5/12/18/28 as **data**), `country:read:profile`.

**Backend**
- `config/domain/CountryEntities.kt`, `repository/CountryRepositories.kt`.
- `config/service/CountryService.kt` — profiles, slabs, GST quote, ABHA format check.
- `config/api/CountryController.kt` — 5 endpoints under `/api/v1/country`.

## 3. Gap closure

- **Country model proven twice** — `QA` (QAR, `QID_11`, VAT) and `IN` (INR, `ABHA_14`, GST) are rows, not code paths. A third country is data plus its adapters.
- **Tax adapter** — GST slabs are a table, so a rate change is a row change. The **intra-state rule** (CGST + SGST at half the slab each) and the **inter-state rule** (full rate as IGST) are encoded and tested; exactly one of the two is non-zero.
- **ID scheme** — ABHA is validated for the 14-digit `2-4-4-4` format, hyphen-tolerant. The registry lookup is external (ABDM), so this is a format gate, not a verification claim.
- **No silent 0%** — an unknown slab is `400 GST_SLAB_NOT_FOUND`, not a zero-tax invoice.

## 4. Gates 1-12

| Gate | Result | Evidence |
|---|---|---|
| 1 Functional completeness | PASS (partial) | `countryPackIndiaCoverage` green; claim adapters, drug master, INR billing path owed |
| 2 Zero-stub | PASS | no stubs |
| 3 Types | PASS | `compileKotlin` + `compileIntegrationTestKotlin` |
| 4 Lint + format | PASS | `ktlintCheck` clean |
| 5 Tests | PASS (local) | `integrationTest` BUILD SUCCESSFUL 14m07s - 126 PIT, 0 failures; `test jacocoTestReport jacocoTestCoverageVerification` BUILD SUCCESSFUL - 57 unit, 0 failures; JaCoCo instruction 84.86% (>=0.80) |
| 6 Accessibility | PASS | no UI |
| 7 Design system | PASS | no UI |
| 8 Contracts | PASS | OpenAPI regenerated; client stamped `aabe6572…` |
| 9 Data | PASS | `V121` additive; unique (country, slab) |
| 10 Audit | PASS | read-only surface |
| 11 Docs | PASS | this report; LEDGER row |
| 12 Exit item | PASS (partial) | 08.08's second-market slice |

## 5. Tests

Named PIT **`countryPackIndiaCoverage`** (full chain: 126 PIT + 57 unit, 0 failures; JaCoCo 84.86%):

1. Two profiles exist; India is INR / GST / ABHA_14.
2. The 18% slab is present as data.
3. Intra-state 1000 @ 18% → CGST 90 + SGST 90 + IGST 0, total 1180.
4. Inter-state 1000 @ 18% → IGST 180, CGST/SGST 0 — same tax, different split.
5. An unknown slab → 400.
6. ABHA format: `12-3456-7890-1234` valid, `12345` rejected.

## 6. What is still owed

- **Claim adapters** — PM-JAY and CGHS formats are payer content. 03.04's canonical claim is the input; the renderer is the adapter.
- **India drug master** — brand names, strengths and formulations are a licensed dataset.
- **Full INR billing/claim path** — the billing engine still posts QAR columns (`debit_qar`, `total_qar`). A second-currency ledger is a schema change across billing, not a country-profile field.
- **State code master** — GST place-of-supply is compared as a string; a validated state-code list is regulator content.
- **Localisation** — the web shell has en + hi strings from 00.14/00.15; clinical content in Hindi is a translation project.

## 7. Deviations

- **`country` schema, not `config`.** The first migration targeted a `config` schema that does not exist; Flyway failed loudly on the first test run and the tables became their own `country` schema. Recorded because the failure was correct behaviour — a migration that silently created a schema nobody intended would have been worse.
- **Format validation is not verification.** `validateAbha` answers "is this shaped like an ABHA", not "does this ABHA exist". The second question needs ABDM credentials (`exp:E1`).
