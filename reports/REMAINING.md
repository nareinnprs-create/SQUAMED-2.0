# Remaining work — one row per item, nothing grouped away

This is the tracking register for everything that is not COMPLETE. The board says **67 / 1 / 21 / 1**; the
22 sections below are the ones behind it, plus the internal items that do not block a section.

Rules this file lives by (enforced by `RemainingRegisterTest`, which runs in the backend gate):

1. Every section that is not COMPLETE appears at least once.
2. Every row has an owner and an acceptance check that can actually be run.
3. Nothing is "covered by" something else without that something being named in the same row.

**Classes:** `E` external artefact or contract · `H` human, hardware or clinical · `D` owner decision ·
`I` internal, doable now · `P` pilot / drill.

<!-- sections-not-complete: 01.10,01.12,02.09,03.04,04.04,04.09,05.02,05.05,05.08,06.02,06.07,06.09,07.06,07.10,07.11,08.01,08.02,08.03,08.04,08.05,08.06,08.07,08.08 -->

## 01.10 Entitlement + brand

| ID | Item | Class | Owner | Acceptance check |
|---|---|---|---|---|
| R-01 | Per-tenant DLT header + WABA sender (`exp:E2`) | E | Telecom provider via owner | Send one WhatsApp template to a test number; the DLT header and sender ID appear in the provider console |
| R-02 | eSign certificate per hospital entity (`exp:E5`) | E | CA contract via owner | Sign one encounter with the certificate; the signature verifies against the issued chain |

## 01.12 Chunk-1 exit

| ID | Item | Class | Owner | Acceptance check |
|---|---|---|---|---|
| R-03 | Clinical sign-off (B2) | H | Clinical lead | Signed acceptance attached to the section report |
| R-04 | 24 h TV soak on real Android TV, flaky network | H | Operations | `scripts/demo-01.12-chunk1-exit.ps1` green after 24 h with no manual restart |
| R-05 | 50/hr kiosk soak + printer pair | H | Operations | 50 receipts/hour for 4 h with zero printer failures |

## 02.09 Chunk-2 exit

| ID | Item | Class | Owner | Acceptance check |
|---|---|---|---|---|
| R-06 | 2-week lab parallel run (paper + LIS), daily reconciliation | H | Laboratory lead | 14 daily reconciliations at zero variance |
| R-07 | 5-day pharmacy stock count at zero variance | H | Pharmacy lead | Five consecutive counts at zero variance |
| R-08 | Clinical acceptance | H | Clinical lead | Signed acceptance attached |
| R-09 | DICOM Modality Worklist channel (Orthanc plugin + callback credentials) | H | Imaging operations | A modality pulls the worklist for a scheduled order and the accession matches |

## 03.04 Insurance / TPA

| ID | Item | Class | Owner | Acceptance check |
|---|---|---|---|---|
| R-10 | TPA / PM-JAY / CGHS byte-stable claim files (`D6`) | E | Payer via owner | One claim file per payer validates against the payer's own checker |
| R-11 | Insurer settlement / bank-recon statement format | E | Bank or insurer | One settlement file reconciles against `billing.recon_statement` |
| R-12 | Payer eligibility API | E | Payer integration | One live eligibility check returns a policy status |
| R-13 | Payment gateway (`exp:E4`) | E | PSP contract | One card authorisation and refund against a sandbox account |

## 04.04 Device gateway

| ID | Item | Class | Owner | Acceptance check |
|---|---|---|---|---|
| R-47 | Vendor's actual device code list (`exp:E7` content) | E | Device vendor | Each vendor mnemonic maps through `imaging.device_code_map` and charts the right vital |
| R-48 | 24 h / 8-bed hardware soak | H | Biomedical engineering | Eight beds streaming for 24 h with no dropped observation |
| R-49 | Per-tenant MLLP routing (the listener resolves the **primary** hospital for every message) | I | Backend | An inbound HL7 message is attributed to the hospital its sending facility maps to, proven by a PIT with two tenants |
## 04.09 Chunk-4 exit

| ID | Item | Class | Owner | Acceptance check |
|---|---|---|---|---|
| R-14 | Ward shadow runs (pilot → ICU → OT, 1 week each) | H | Nursing operations | Per-ward exit criteria in `docs/runbooks/ward-rollout.md` met |
| R-15 | Blood bank regulatory report format | E | Regulator | One produced report accepted by the regulator |

## 05.02 / 05.05 / 05.08 AI scribe

| ID | Item | Class | Owner | Acceptance check |
|---|---|---|---|---|
| R-16 | 200 recorded consults across 5 specialties (`exp:E8`) | E | Clinical lead | `POST /ai/evals/datasets` with the recordings; both scribe gates move from advisory to enforced |
| R-17 | A generative scribe run (STT + LLM provider, `exp:E8`) | E | Provider contract | One consult transcribed and drafted end to end; the score is recorded on a dataset |
| R-18 | 05.05 scribe slice completion (gated on `exp:E8`) | E | Clinical lead | The section's 12 local checks re-run against the recorded set |

## 06.02 Telemedicine

| ID | Item | Class | Owner | Acceptance check |
|---|---|---|---|---|
| R-19 | Video transport SDK (`exp:E9`) | E | Provider contract | One consult over the SDK with India latency measured and recorded |
| R-20 | Payment link (`exp:E4`) | E | PSP contract | One consult paid through the link; the consult records the payment reference |

## 06.07 / 06.09 Enterprise

| ID | Item | Class | Owner | Acceptance check |
|---|---|---|---|---|
| R-21 | ABDM credentials (HIP/HIU) | E | ABDM sandbox approval | One consent artefact exchanged with the sandbox |
| R-22 | Second region | E | Owner (B8/D14) | A second region deployed with data residency proven |

## 07.06 / 07.10 / 07.11 Full depth

| ID | Item | Class | Owner | Acceptance check |
|---|---|---|---|---|
| R-23 | Vendor AI report format (`exp:E12`) | E | Vendor | One vendor report imports through the converter |
| R-24 | 22 clinically reviewed specialty packs | E | Clinical lead | Each pack installs with `POST /packs/{code}/install` and is signed off |
| R-25 | Counsel opinion on prescriptive CDS | E | Counsel | Written opinion attached to the section report |

## 08.01 Developer platform

| ID | Item | Class | Owner | Acceptance check |
|---|---|---|---|---|
| R-26 | Dual security review of the agent sandbox | H | Security reviewer | Two independent reviews signed; findings closed |

## 08.02 Agent SDK

| ID | Item | Class | Owner | Acceptance check |
|---|---|---|---|---|
| R-27 | Dual security review | H | Security reviewer | Two independent reviews signed |
| R-28 | Sandbox scope: may developers ship tool code? | D | Owner | A decision recorded in the ledger; if yes, process isolation becomes a build task with its own acceptance test |

## 08.03 Marketplace

| ID | Item | Class | Owner | Acceptance check |
|---|---|---|---|---|
| R-29 | Market #2 selection (B8/D14) | D | Owner | A country chosen; its profile and currency seeded |
| R-30 | Human content review of listings | H | Reviewer | Each published listing has a recorded review decision |
| R-31 | Fee invoicing (`exp:E4`) | E | PSP contract | One listing fee invoiced and settled |

## 08.04 Deployment modes

| ID | Item | Class | Owner | Acceptance check |
|---|---|---|---|---|
| R-32 | DR-tested topologies | H | Infrastructure | A failover drill per topology with the restore time recorded |
| R-33 | Application image pinned by digest | D | Owner (deploy workflow) | The deploy step stamps the digest CI built into the overlay |

## 08.05 India pack

| ID | Item | Class | Owner | Acceptance check |
|---|---|---|---|---|
| R-34 | PM-JAY / CGHS claim adapters | E | Payer | One claim per scheme accepted by the scheme's checker |
| R-35 | Licensed India drug master | E | Data vendor | The master loads and a prescription resolves against it |
| R-36 | Hindi clinical content | E | Clinical translator | The Hindi UI and patient instructions reviewed by a clinician |

## 08.06 Group finance

| ID | Item | Class | Owner | Acceptance check |
|---|---|---|---|---|
| R-37 | Group award workflow (tender, split award, rebate) | D | Owner (purchasing policy) | A policy decision recorded; if yes, the workflow built with its own PIT |

## 08.07 Imaging AI

| ID | Item | Class | Owner | Acceptance check |
|---|---|---|---|---|
| R-38 | DICOM transfer (connector-side, per-vendor conformance) | E | Vendor | One study transferred from the modality to Orthanc with the conformance statement attached |
| R-39 | DICOMweb / WADO viewer | E | Viewer contract | One study opened from the order in the viewer |

## 08.08 Chunk-8 exit

| ID | Item | Class | Owner | Acceptance check |
|---|---|---|---|---|
| R-40 | Third-party developer pilot | P | Partner | An outside developer ships an agent + connector through certification, lists it, and a test hospital installs it with a full audit trail |
| R-41 | Sovereign / on-prem drill | P | Infrastructure | The on-prem overlay runs with the sovereign mode and egress blocked, proven end to end |

## Internal items (no section blocked)

| ID | Item | Class | Owner | Acceptance check |
|---|---|---|---|---|
| R-46 | Visual baselines for 19 routes | I | Frontend (Linux runner) | `npm run visual-regression` green for all 34 scanned routes |

## Closed since this register was written

- **R-42** kiosk receipt numbering - `platform.document_counter` with an atomic upsert per (hospital, kind);
  `DocumentNumberingTests` proves per-hospital, per-kind sequences.
- **R-43** lab accession numbering - the same counter, `LAB_ACCESSION`.
- **R-44** FHIR per-patient reads - `observationsByPatient` / `medicationRequestsByPatient` /
  `diagnosticReportsByPatient` replace the full-table scan in `exportPatient`.
- **R-45** `Select` without an accessible name - the props type now requires `label` or `aria-label`, so an
  unlabelled select fails the frontend typecheck (it caught one immediately).
