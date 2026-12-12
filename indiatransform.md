# India transformation — programme plan and live status

Approved: the unified/agentic/India-first thesis, the ten-metric scorecard, and horizons H1–H4,
merged with the India plan and the flow plan into one programme.

This file is the tracking board. Every item has a status and the evidence that closed it. The
append-only log at the bottom records each session.

## Definition of done

A horizon is done only when its proof demo runs against the hosted stack and the scorecard rows it
touches have a measured number.

## Status board

### H1 — "Unified" (journey timeline, copilots, discharge MVP, flow A–C, India 1)

| ID | Item | Status | Evidence |
|---|---|---|---|
| H1.1 | Unified patient journey timeline (one screen, all flows) | DONE | GET /patients/{id}/timeline + /patients/{id}/journey; verified on the hosted site (OPD consultation entry, realtime refresh) |
| H1.2 | Context bar carries the active visit across flows | TODO | |
| H1.3 | Visit type chosen at registration (OPD / ED / day-care / follow-up) | DONE | reception "Register walk-in" shows Visit type with Day-care; POST /reception/visits stores it (VN-2026-0001 outpatient) |
| H1.4 | OP vs IP invoice type | DONE | POST /billing/invoices accepts invoiceType; verified INV-2026-0007 type=IP; admission invoices default IP; the billing modal has an OP/IP selector |
| H1.5 | Queue → consult link, doctor-wise token | DONE | GET /queue/doctors returns the hospital doctors; visit + token both carry doctorId (token C-01); the reception form has "Doctor (for the token)" |
| H1.6 | Patient age (alternative to DOB) + father/spouse name | DONE | age 42 -> DOB 1984-01-01 dobEstimated=true; father Ramesh stored; header shows 42 yrs; migration V150 |
| H1.7 | OPD consultation fee on registration | DONE | consult receipt RCP-0001, 500, mode upi, issued by the reception seat (existing flow, verified) |
| H1.8 | Free follow-up window (7 days) | DONE | a follow-up visit within 7 days sets feeWaived=true and links followUpOf; verified VN-2026-0002 (feeWaived=true) after VN-2026-0001 |
| H1.9 | Prescription 1-0-1 notation | DONE | frequencyCode stored and returned (1-0-1 verified); the consult Rx form offers 1-0-0 / 0-0-1 / 1-0-1 / 1-1-1 / SOS / HS |
| H1.10 | Prescriber registration number + qualification | DONE | self-service PATCH /identity/profile/me; the seeder sets MH-12345 / MBBS, MD; a prescription now returns prescriberRegistration=MH-12345 and prescriberQualification=MBBS, MD (Internal Medicine) |
| H1.11 | Room class + per-class tariff | PARTIAL | room.tariffPerDay exists and the interim bill posts room rent once per admission (idempotent by source id); the demo has no rooms with a tariff and no room-management API/UI, so it cannot be exercised yet |
| H1.12 | ED admission created from the ED (handoff fixed) | TODO | |
| H1.13 | Role copilots: ED doctor, ward nurse, pharmacist, lab, billing, discharge desk | TODO | |
| H1.14 | Discharge copilot MVP (assemble + checklist + bill draft) | TODO | |
| H1.15 | Proof demo: 09:00 patient timeline + 20-minute discharge | TODO | |

### H2 — "Documentation to cash"

| ID | Item | Status |
|---|---|---|
| H2.1 | Scribe → note → coding → claim chain with human gates | TODO |
| H2.2 | Revenue integrity agent (denial prediction, documentation gaps) | TODO |
| H2.3 | Operations twin v1 (ED wait, bed, OT forecast) | TODO |
| H2.4 | Critical-result timed escalation to doctor then HOD | TODO |
| H2.5 | India Phase 2 statutory registers (MLC, birth/death, BMW, IDSP, Schedule H, NABH) | TODO |
| H2.6 | Flow Phase D–E (IPD completion, pharmacy/lab separation) | TODO |

### H3 — "Everywhere in India"

| ID | Item | Status |
|---|---|---|
| H3.1 | Multilingual voice (Hindi + one south Indian language) | TODO |
| H3.2 | Offline-first PWA (queue, MAR, notes) | TODO |
| H3.3 | ABDM HIP/HIU | TODO |
| H3.4 | PM-JAY / CGHS packages + NHCX | TODO |
| H3.5 | eSanjeevani | TODO |
| H3.6 | Agent marketplace GA | TODO |
| H3.7 | India Phase 3–6, flow F–G | TODO |

### H4 — "The network"

| ID | Item | Status |
|---|---|---|
| H4.1 | Group intelligence + transfer optimisation | TODO |
| H4.2 | Opt-in anonymised benchmarks | TODO |
| H4.3 | ISO 27001 / SOC 2 / DPDP audit | TODO |
| H4.4 | Research-grade de-identification | TODO |

### Platform blockers (gate several horizons)

| ID | Item | Status |
|---|---|---|
| B1 | Managed Postgres (durability) | BLOCKED — needs a database URL |
| B2 | Cloudflare Access (invite-only) | BLOCKED — needs an Access-scoped token |
| B3 | Audit WORM (object-lock store) | BLOCKED — needs an object-lock S3 |
| B4 | India data residency | DECISION — container runs in APAC (Incheon) |
| B5 | Backups / DR / pen test / DPIA | TODO |

## Scorecard (measured, not claimed)

| Metric | Baseline | Target |
|---|---|---|
| ED door-to-doctor | not measured | < 10 min |
| Time to signed note | manual | < 2 min |
| Discharge to settled bill | hours | < 30 min |
| Claim denial rate | not measured | < 5% |
| Critical-result ack | list + ack | < 5 min |
| AI suggestion acceptance | not measured | > 40% |
| Alert precision | unknown | > 70% |
| Uptime / p95 | single container | 99.9% / < 300 ms |
| Hospital onboarding | ~20 min | < 1 day |
| AI cost per consult | cents | < ₹2 |

## Log

### Session 1
- Programme created and approved; board above is the source of truth.
- Starting H1: the journey timeline first (it is the "unified" claim), then the registration and
  flow fixes it depends on.

### Session 2
- H1.1 journey timeline: a read-only service merges encounters, ED registrations, admissions, lab and radiology orders, prescriptions and queue tokens into one ordered list; the new /patients/{id}/journey screen refreshes on realtime events. Verified in the browser on the hosted stack.
- H1.6 registration fit: an age is accepted instead of a date of birth (DOB becomes 1 January of the birth year, marked estimated), plus father's and spouse's name. Migration V150; the patient header shows "42 yrs".
- Contract regenerated from the deployed API; client and SDK codegen rerun in the same change.
- One "Failed to fetch" was a container restart during verification, not a defect: the same request returned 200 on reload.
- Next: H1.3 visit type, H1.5 doctor-wise queue, H1.4 OP/IP invoice type, H1.7/H1.8 OPD fee and free follow-up.
### Session 3
- H1.3 visit type: verified the existing reception visit flow end to end; the walk-in form now offers Day-care as a visit type (VN-2026-0001, outpatient).
- H1.5 doctor-wise tokens: queue_entry.doctor_id wired from the visit, carried through to the token view; new GET /queue/doctors (queue:read:queue) lists the hospital's doctors; the reception form has a "Doctor (for the token)" select (Any doctor / Yousef Haddad). Verified: token C-01 with the same doctor id as the visit.
- H1.7 consult fee: verified the existing receipt flow (RCP-0001, 500, UPI).
- Correction to the earlier audit: the reception module already had visits, visitor passes and consult receipts; the gap was the doctor on the token and the day-care type, both now closed.
- Contract regenerated (902 operations) and the client/SDK codegen rerun.
- Next: H1.4 OP/IP invoice type, H1.8 free follow-up, H1.9 1-0-1, H1.10 prescriber registration, H1.11 room class tariff.
### Session 4
- H1.4 OP/IP invoice type: issueInvoice takes invoiceType (default OP); admission invoices pass IP. Verified INV-2026-0007 type=IP. Billing modal has an OP/IP selector.
- H1.8 free follow-up: a follow-up visit inside 7 days of the patient's last visit is marked feeWaived with followUpOf set. Verified VN-2026-0002 feeWaived=true.
- H1.9 1-0-1: prescription frequencyCode stored and returned (verified); consult form offers the Indian notations.
- H1.10 prescriber registration: the prescription snapshots registration + qualification from the profile; the demo profile has no number and there is no HR UI yet, so it is PARTIAL.
- H1.11 room tariff: room.tariffPerDay added and exposed; the interim bill does not post room rent yet, so it is PARTIAL.
- Migration V151; contract regenerated (902 ops); API 49b06f24, web d0fd280a.
- Next: H1.2 context bar, H1.10 HR credentialing UI, H1.11 interim-bill room rent, H1.12 ED admission, H1.13 copilots, H1.14 discharge copilot, H1.15 proof demo.
### Session 5
- H1.10 closed: PATCH /identity/profile/me lets a clinician set their council registration and qualification; the seeder writes MH-12345 / MBBS, MD. Verified: a prescription now returns prescriberRegistration=MH-12345 and prescriberQualification=MBBS, MD (Internal Medicine).
- H1.11 advanced: the interim bill posts room rent once per admission (days x room tariff, idempotent by a deterministic source id). It stays PARTIAL because the demo has no rooms with a tariff and there is no room-management API/UI to set one.
- A local DNS outage made one verification look like a deployment failure; the host resolved and the API answered 200 on retry. No defect.
- Contract regenerated (903 operations); API d4b10387.
- Next: room management (closes H1.11), H1.2 context bar, H1.12 ED admission, H1.13 copilots, H1.14 discharge copilot, H1.15 proof demo.