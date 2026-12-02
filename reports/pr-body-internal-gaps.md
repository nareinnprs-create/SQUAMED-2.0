Four of the register's internal items, cleared in one pass. None of them blocked a section; all four were real.

## What is built

| Item | Fix |
|---|---|
| **R-42 / R-43** — kiosk receipt and lab accession numbers were `max + 1` over a **global** maximum | `platform.document_counter` (`V139`), an atomic `INSERT … ON CONFLICT DO UPDATE … RETURNING` per **(hospital, kind)** via `DocumentNumbering`. Two desks can no longer collide, and one hospital's numbering no longer leaks into another's |
| **R-44** — FHIR `exportPatient` loaded every observation, medication request and diagnostic report and filtered by patient | `observationsByPatient`, `medicationRequestsByPatient`, `diagnosticReportsByPatient` — patient-scoped queries, mapping unchanged |
| **R-45** — the design-system `Select` accepted no accessible name | `SelectProps` now requires `label` or `aria-label`. An unlabelled select fails the **frontend typecheck**; it caught the one remaining instance (`design-system/page.tsx`) immediately |

The numbering change is a behaviour change worth naming: receipt numbers are now **per hospital**, so a hospital's first receipt is `KP-000001` rather than continuing a global sequence. That is the correct behaviour for a tenant-scoped document number, and it is why the global max was a bug and not just a race.

## Tests

- `DocumentNumberingTests` (PIT): sequential calls never repeat; hospital B starts at 1, not after A; kinds are independent; A continues where it left off.
- Kiosk and pathology PITs pass unchanged (`KP-`/`KR-`/`PTH-` prefixes are preserved).
- `FhirOutboundTests`, `interopAndFhirCoverage` and the interop journey pass with the patient-scoped queries.
- `RemainingRegisterTest` still enforces the register after R-42–R-45 moved to its "closed" list.

Full chain: **152 PIT + 77 unit, 0 failures**, JaCoCo 85.1%. Frontend **153 tests**, typecheck and build green.

## What is left in the register

Forty-two rows: the external artefacts, the human/hardware checks, the owner decisions and the pilot — plus **R-46**, visual baselines for 19 routes, which needs a Linux runner to produce. Nothing else in the repository is unbuilt.
