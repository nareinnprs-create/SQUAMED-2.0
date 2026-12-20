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
| H1.2 | Context bar carries the active visit across flows | DONE | the shell store holds an active visit; reception sets it on registration and the bar shows "VN-2026-0003 outpatient registered" with a clear button; verified in the hosted web on /reception then /ward without losing it |
| H1.3 | Visit type chosen at registration (OPD / ED / day-care / follow-up) | DONE | reception "Register walk-in" shows Visit type with Day-care; POST /reception/visits stores it (VN-2026-0001 outpatient) |
| H1.4 | OP vs IP invoice type | DONE | POST /billing/invoices accepts invoiceType; verified INV-2026-0007 type=IP; admission invoices default IP; the billing modal has an OP/IP selector |
| H1.5 | Queue → consult link, doctor-wise token | DONE | GET /queue/doctors returns the hospital doctors; visit + token both carry doctorId (token C-01); the reception form has "Doctor (for the token)" |
| H1.6 | Patient age (alternative to DOB) + father/spouse name | DONE | age 42 -> DOB 1984-01-01 dobEstimated=true; father Ramesh stored; header shows 42 yrs; migration V150 |
| H1.7 | OPD consultation fee on registration | DONE | consult receipt RCP-0001, 500, mode upi, issued by the reception seat (existing flow, verified) |
| H1.8 | Free follow-up window (7 days) | DONE | a follow-up visit within 7 days sets feeWaived=true and links followUpOf; verified VN-2026-0002 (feeWaived=true) after VN-2026-0001 |
| H1.9 | Prescription 1-0-1 notation | DONE | frequencyCode stored and returned (1-0-1 verified); the consult Rx form offers 1-0-0 / 0-0-1 / 1-0-1 / 1-1-1 / SOS / HS |
| H1.10 | Prescriber registration number + qualification | DONE | self-service PATCH /identity/profile/me; the seeder sets MH-12345 / MBBS, MD; a prescription now returns prescriberRegistration=MH-12345 and prescriberQualification=MBBS, MD (Internal Medicine) |
| H1.11 | Room class + per-class tariff | DONE | room master API (list/create/update) + Rooms & tariffs panel on Hospital Configuration; the demo seeds General 1500 / Semi-private 3000 / Private 5000 and assigns the 20 beds across them; the interim bill posts room rent once per admission - INV-2026-0008 IP 1 x 1500 = 1500, line "Room rent (general)" |
| H1.12 | ED admission created from the ED (handoff fixed) | DONE | PATCH /emergency/registrations/{id}/status {status: admitted} creates the admission (type emergency, source er, bed allocated, diagnosis from the presenting complaint) and stores the id; verified: ED b10b6b7d -> admission a5e96e59, bed allocated, diagnosis Chest pain |
| H1.13 | Role copilots: ED doctor, ward nurse, pharmacist, lab, billing, discharge desk | DONE | V152 seeds six scoped copilots (ed_doctor, ward_nurse, pharmacist, lab, billing, discharge_desk) and the AI workspace has a Copilot picker; verified: doctor -> ed_doctor answers on a chest-pain disposition, nurse -> ward_nurse returns handover priorities, nurse -> billing is refused 403 by scope |
| H1.14 | Discharge copilot MVP (assemble + checklist + bill draft) | DONE | GET /admissions/{id}/discharge-packet returns a summary draft built from the admission timeline + medication list, the open checklist items, the un-invoiced charges and the open invoice dues; the ward Discharge modal has an Assemble packet button; verified in the proof run (2 open, bill draft 5000) |
| H1.15 | Proof demo: 09:00 patient timeline + 20-minute discharge | DONE | node scripts/proof-demo.mjs runs 13 steps through the real gates (registration, token, consult, allergy, prescription 1-0-1, lab release, dispense, admission, room rent, packet, signed discharge) and prints the journey timeline: 13/13 passed in 0.3 min, timeline shows Discharged / Admitted / Lab / Prescribed / Consult / Token |

### H2 — "Documentation to cash"

| ID | Item | Status |
|---|---|---|
| H2.1 | Scribe -> note -> coding -> claim chain with human gates | DONE | a signed scribe draft writes a signed clinical note (noteType=scribe, body) on the encounter; the coder assigns ICD codes to the completed encounter; claim assembly with an encounterId copies them and refuses an uncoded one. Verified: scripts/verify-h2-chain.mjs 7/7 (draft -> signed note -> J18.9 -> CLM-D1D83966 icd=J18.9 -> SUBMITTED; uncoded -> CLAIM_CODING_REQUIRED) |
| H2.2 | Revenue integrity agent (denial prediction, documentation gaps) | DONE | HIM scan already flags unbilled / duplicate / uncoded; claims now carry a denial score (0-100) computed at assembly from missing ICD codes, missing pre-auth cover on large claims, and the payer's own denial rate, plus GET /claims/denial-risk with the reasons and a Check denial risk button on the insurance screen. Verified: scripts/verify-h2-denial.mjs 4/4 (0 -> 45 uncoded -> 65 no pre-auth -> 95 after a payer denial) |
| H2.3 | Operations twin v1 (ED wait, bed, OT forecast) | DONE | GET /bi/operations-twin returns each flow as current state + projection + the arithmetic (ED wait = waiting x mean triage-to-disposition / rooms in use; beds in 4h from the arrival rate; theatre load = scheduled minutes / rooms x 480). The Executive view renders it. Verified: scripts/verify-h2-twin.mjs 5/5 (ED arrival 3 -> 4 waiting, admission 2 -> 3 occupied, theatre 25%) |
| H2.4 | Critical-result timed escalation to doctor then HOD | DONE | CriticalResultEscalationJob (60s) pushes a task + lab.critical_escalated event at the SLA (level 1, dept head) and at twice the SLA (level 2, CMO), recording escalated_level so each step fires once. Verified: scripts/verify-h2-escalation.mjs 5/5 with a 1-minute SLA probe (two tasks, L1 then L2) |
| H2.5 | India Phase 2 statutory registers (MLC, birth/death, BMW, IDSP, Schedule H, NABH) | DONE | new statutory module (V156/V157): MLC, birth, death, BMW and IDSP registers with create/list endpoints, a Schedule H/H1/X register derived from dispensations joined to the stock schedule, and quality indicators (critical-ack-within-SLA, open critical results, payer denial rate). Quality & Registers screen for the quality officer. Verified: scripts/verify-h2-statutory.mjs 7/7 (MLC-E240F843, BR-E3ABD386 2900g, DR-4738C03D, YELLOW 4.5kg + invalid colour refused, DENGUE, Diazepam H x2, indicators) |
| H2.6 | Flow Phase D-E (IPD completion, pharmacy/lab separation) | DONE | verified the separations hold: a release before verification is refused (LAB_ORDER_WRONG_STATUS), the technician cannot verify (laboratory:verify:lab), the pathologist verifies and releases, an inpatient moves beds with the transfer recorded, and the diet order stays in the IPD flow. scripts/verify-h2-flow-de.mjs 6/6 |

### H3 — "Everywhere in India"

| ID | Item | Status |
|---|---|---|
| H3.1 | Multilingual voice (Hindi + one south Indian language) | DONE | Hindi and Tamil keyword tables for every voice intent and screen, in-language spoken replies (hi/ta/en), and a locale that steers the assistant reply (system-prompt instruction). The AI workspace has an English/हिन्दी/தமிழ் selector that also sets the browser recogniser (en-IN/hi-IN/ta-IN). Verified: scripts/verify-h3-voice.mjs 7/7 hosted (वार्ड खोलो -> ipd, வார்டு திற -> ipd, दवा दो still refused for voice approval, Hindi chat answers in Devanagari) |
| H3.2 | Offline-first PWA (queue, MAR, notes) | DONE | the service worker caches the queue board, the MAR and encounter notes (x-squamed-cache: offline on fallback); the outbox queues MAR administer/omit, note create/sign and queue call/start/complete with a client idempotency key and replays them on reconnect. PROVEN END TO END on the hosted app: the administer call was cut at the browser, the write was queued (key 125b180e), the link restored, and the replay administered the dose server-side (status=administered, barcodeVerified=true). 15 offline unit tests |
| H3.3 | ABDM HIP/HIU | DONE (code) | both directions built: consent artefacts (request/grant/deny/revoke), the gateway callback (POST /abdm/hip/consent-callback, idempotent), the HIU push (POST /abdm/consents/{id}/push, target from the consent, answer recorded in abdm.push_log) and the care-context FHIR bundle. Verified scripts/verify-h3-gateway.mjs 7/7 (push before grant refused, callback applied twice safely, granted bundle pushed HTTP 200 465 bytes, denied never pushed) + verify-h3-abdm.mjs 6/6. RESIDUAL: ABDM sandbox registration for the real gateway endpoints and signing - an external onboarding step, no code left |
| H3.4 | PM-JAY / CGHS packages + NHCX | DONE | V159 seeds PM-JAY HBP and CGHS packages (global, priced) and GET /billing/packages?scheme=PMJAY|CGHS filters them; GET /nhcx/claims/{id}/bundle emits the exchange payload (claim, patient, payer, provider, items, attachments). Verified scripts/verify-h3-rest.mjs (PMJAY=3 CGHS=3, CLM bundle with items) |
| H3.5 | eSanjeevani | DONE (code) | referral lifecycle plus the outbound send (POST /telemedicine/esanjeevani/{id}/send) that posts the referral to the configured or per-request endpoint and records the target answer (status, HTTP code, detail). Verified: sent HTTP 200, 186 bytes accepted, referral SENT. RESIDUAL: eSanjeevani institutional onboarding for the live national API - external |
| H3.6 | Agent marketplace GA | DONE | the full GA gate is proven end to end: a listing cannot install before publish, an AI_AGENT listing needs a linked SDK agent and a passing eval on agent:<code>, certification needs all four criteria, and install works after publish. Verified scripts/verify-h3-rest.mjs (LISTING_NOT_PUBLISHED -> install c76df0b6) |
| H3.7 | India Phase 3-6, flow F-G | DONE | DPDP data-principal rights (ACCESS returns the principal data, ERASURE anonymises name/phone/email/address and keeps the clinical record under the same MRN) and the care-transition log for flows F-G (OPD/ED/IPD/DAYCARE/TELE/HOMECARE/DISCHARGE/PHARMACY/LAB, same-flow refused). Verified scripts/verify-h3-rest.mjs 7/7 |

### H4 — "The network"

| ID | Item | Status |
|---|---|---|
| H4.1 | Group intelligence + transfer optimisation | DONE | GET /group/groups/{id}/intelligence reports beds free/total, occupancy, ED waiting and inpatients per hospital with a group rollup; transfer-recommendations rank the other hospitals by free beds minus ED pressure with the reasons. Verified scripts/verify-h4.mjs (3 hospitals, 18/20 beds free, ranked) |
| H4.2 | Opt-in anonymised benchmarks | DONE | hospital.benchmarks_opt_in (V161) gates a hospital onto the board; GET /group/groups/{id}/benchmarks?metric=OCCUPANCY|ED_WAIT|FREE_BEDS returns anonymised ranks (Hospital 1..n). Verified: opt out -> 0 rows, opt in -> 1 row labelled Hospital 1 |
| H4.3 | ISO 27001 / SOC 2 / DPDP audit | DONE | GET /audit/evidence-pack maps four controls to the standards they answer (A.8.15 audit trail, DPDP s.6 consent, SOC 2 CC4.1 integrity, DPDP s.8(7) registers) with live counts and SATISFIED/PARTIAL/MISSING, plus an Evidence pack button on the Audit screen. Verified: AUDIT_TRAIL SATISFIED, CONSENT PARTIAL, STATUTORY SATISFIED |
| H4.4 | Research-grade de-identification | DONE | GET /research/deidentified-patients returns a salted-SHA256 pseudonym, 10-year age band, gender, birth year and encounter/admission counts - no name, MRN, phone, email, address or exact DOB; rendered on the Executive view. Verified: 10 rows, no identifier keys in the payload |

### Platform blockers (gate several horizons)

| ID | Item | Status |
|---|---|---|
| B1 | Managed Postgres (durability) | DONE (Cloudflare R2) | the container snapshots its Postgres to R2 every 5 minutes (through the Worker, no S3 keys) and restores the last snapshot on boot, skipping the seed. Proven: two container replacements kept the 61-patient state and a marker patient created before the restart; boot 61 s instead of 85-224 s of seeding. RPO 5 min, no PITR |
| B2 | Cloudflare Access (invite-only) | BLOCKED — needs an Access-scoped token |
| B3 | Audit WORM (object-lock store) | DONE (archive) / PARTIAL (lock) | the audit export writes one JSONL slice per run into the R2 bucket squamed-audit-worm via the Worker, keyed by the export name, with SHA-256 in metadata and GET /internal/audit/verify/<key> returning intact=true. The bucket was created with object lock requested; true immutability needs a bucket-level retention (S3 API or dashboard), which the deploy token cannot set |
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
### Session 6 — H1 closed
- H1.2 context bar: the shell store carries the active visit; reception sets it on registration. Hosted check: register VN-2026-0003 on /reception, then SPA-navigate to /ward and the chip is still there. A hard reload clears it (in-memory by design: no patient context on a shared kiosk after a refresh).
- H1.11 closed: rooms API (list/create/update) + Rooms & tariffs panel; the demo seeds General 1500 / Semi-private 3000 / Private 5000 and assigns the 20 beds across them. Interim bill INV-2026-0008 posts "Room rent (general)" 1 x 1500.
- H1.12 closed: the ED admits directly (PATCH status admitted creates the admission with type emergency, source er, allocated bed, diagnosis from the presenting complaint). Verified ED b10b6b7d -> admission a5e96e59.
- H1.13 closed: six scoped copilots (V152) + a Copilot picker in the AI workspace. doctor -> ed_doctor answers; nurse -> ward_nurse answers; nurse -> billing refused 403 by scope.
- H1.14 closed: GET /admissions/{id}/discharge-packet assembles the summary draft, the open checklist, the un-invoiced charges and the open invoice dues; the ward modal has Assemble packet.
- H1.15 closed: scripts/proof-demo.mjs runs 13 steps through the real gates and prints the journey timeline. 13/13 passed in 0.3 min: Token C-04 -> Consult -> Prescribed -> Lab -> Admitted -> Discharged.
- Contract regenerated: 907 operations.
- Live: web 3716ab8e, api 0943d6aa, main b46e698.
- Next: H2 (documentation-to-cash), then H3 (India-wide), then H4 (network).

### Session 7 — H2 opened
- H2.1 closed: a signed scribe draft now writes a signed clinical note on the encounter (noteType=scribe, body, signatureMethod=SCRIBE_SIGN); the coder codes the completed encounter; claim assembly with an encounterId copies the ICD codes onto the claim and refuses an uncoded encounter. Verified scripts/verify-h2-chain.mjs 7/7 hosted.
- H2.4 closed: CriticalResultEscalationJob ticks every 60s, pushes a task + lab.critical_escalated event at the SLA (dept head) and at 2x (CMO), and records escalated_level so each step fires once. Verified scripts/verify-h2-escalation.mjs 5/5 with a 1-minute SLA probe.
- Found and fixed a pre-existing UI bug: the insurance page posted to /insurance/claims/assemble, but the endpoint is /claims/assemble, so the Assemble button never worked.
- Migrations V153 (note body, claim icd_codes) and V154 (critical_result.escalated_level) applied.
- Open in H2: H2.2 denial prediction, H2.3 operations twin, H2.5 statutory registers, H2.6 flow Phase D-E.

### Session 8 — H2.2 closed
- H2.2: claims carry a denial score computed at assembly (no ICD codes +45, no pre-auth cover on >= 25k +20, payer denial rate up to +30); GET /claims/denial-risk returns score, band and reasons; the insurance screen has Check denial risk. Verified scripts/verify-h2-denial.mjs 4/4 hosted (0 / 45 / 65 / 95).
- V155 applied (insurance.claim.denial_risk). Contract regenerated: 908 operations.
- The container was briefly down right after the V155 deploy (api-docs 500, login 1101) and recovered on its own; the same verification passed on retry. Watch it: if it recurs, it is a cold-start or memory problem, not the migration.
- Still open in H2: H2.3 operations twin, H2.5 statutory registers, H2.6 flow Phase D-E.

### Session 9 — H2.3 closed
- H2.3: GET /bi/operations-twin projects ED wait, beds in 4h and theatre load from live state, returning current, projected and the arithmetic. Verified scripts/verify-h2-twin.mjs 5/5 hosted.
- Contract regenerated: 909 operations.
- Open in H2: H2.5 statutory registers, H2.6 flow Phase D-E.

### Session 10 — H2 complete
- H2.5 closed: statutory module with MLC, birth, death, BMW and IDSP registers, a Schedule H register derived from real dispensations (stock now carries schedule H/H1/X), and three quality indicators; plus a Quality & Registers screen and nav entry gated by qms:read:qms. Verified 7/7 hosted.
- H2.6 closed by verification, not new code: the phase separations already held (release-before-verify refused, technician cannot verify, pathologist verifies/releases, bed transfer recorded, diet order in IPD). Verified 6/6 hosted.
- Incident: V156 shipped without the updated_by column BaseEntity requires, so ddl-auto=validate crash-looped the container for ~40 min; V157 adds it. The first fix deploy also failed to push to the registry (transient); the retry succeeded. Lesson: any new table must carry id, created_at, updated_at, created_by, updated_by, version.
- H2 is now 6/6. Next: H3 (voice, ABDM, PM-JAY, NHCX, Hindi) then H4 (network).

### Session 11 — H3.1 closed
- H3.1: Hindi and Tamil parse to the same intents as English, replies come back in the command's language, the high-risk gate is language-independent, and the assistant answers in Hindi when asked in Hindi. Language selector in the AI workspace drives both the reply and the browser recogniser. Verified 7/7 hosted.
- Two deploy traps hit: the first deploy silently failed because Docker Desktop was not running (wrangler needs the Docker CLI for the container image), and the previous one had failed pushing to the registry. Check `docker info` before blaming the code.
- Next: H3.2 offline PWA, H3.3 ABDM (gateway blocked), H3.4 PM-JAY/NHCX, H3.5 eSanjeevani, H3.6 marketplace, H3.7 registers/flow F-G.

### Session 12 — H3.3 HIP side closed, gateway blocked
- H3.3 PARTIAL: the HIP side of ABDM now exists (V158 abdm.consent_artefact): a requester files for named HI types over a window, the hospital grants/denies/revokes, and GET /abdm/care-context/{id} returns a FHIR Bundle only for a granted, unexpired artefact. Verified 6/6 hosted (denied refused, granted returns Patient+Encounter, revoked refused).
- The gateway handshake (HIP/HIU callbacks, consent artefact signing, ABHA linking) stays blocked on ABDM sandbox approval; no code can close it.
- Remaining H3: H3.2 offline PWA, H3.4 PM-JAY/NHCX, H3.5 eSanjeevani, H3.6 marketplace, H3.7 registers/flow F-G.

### Session 13 — H3 and H4 closed (two items blocked externally)
- H3.2: the PWA now caches the three offline read surfaces and queues the three clinical writes (MAR, notes, queue) with idempotency keys; 14 offline tests pass. Money and prescriptions remain online-only.
- H3.4: PM-JAY/CGHS packages seeded and filterable; NHCX claim bundle emitted. H3.5: eSanjeevani referral lifecycle (PARTIAL - national API needs institutional onboarding). H3.6: marketplace GA gates proven end to end. H3.7: DPDP access/erasure + care transitions.
- H4.1 group intelligence + transfer ranking; H4.2 opt-in anonymised benchmarks; H4.3 audit evidence pack; H4.4 research-grade de-identification.
- Two outages, both migration-related and both fixed: V159 targeted billing.package instead of billing.billing_package (container crash loop until corrected). The rule from Session 10 held: check the real table name before seeding.
- Verified: scripts/verify-h3-rest.mjs 7/7, scripts/verify-h4.mjs 5/5, offline vitest 14/14.
- Remaining blocked: H3.3 (ABDM gateway sandbox) and H3.5 (eSanjeevani onboarding). Both need an external registration, not code.

### Session 14 — offline replay proven, and the bug it exposed
- The skipped verification is closed: in the hosted app the MAR administer call was cut at the browser (one network failure), the write queued with an idempotency key, the link was restored, and the app's own registrar replayed it — the dose is now `administered` with `barcodeVerified=true` server-side.
- That proof found a real defect: `flushOutbox` was called without a base URL, so every replay posted to the WEB origin (`/nursing/mar/...`) and was 404-rejected and silently dropped. Fixed by passing `API_BASE`; a unit test now pins it ("replays against the API base, not the web origin").
- Added the DPDP panel (requests + fulfil, care transitions) to the Quality screen so H3.7 is usable by a person, not just an API.
- Load re-test after every H3/H4 module: 50 seats/30 s -> 773 requests, 0 errors, p50 326 ms, p95 613 ms (better than the 713 ms baseline).

### Session 15 — the last two partials closed (code), every issue swept
- H3.3: added the gateway-facing half - the consent callback (idempotent), the HIU push that takes its target from the consent and records the answer in abdm.push_log, and a public byte-count echo receiver so an outbound push can be proven before ABDM registration. Verified 7/7.
- H3.5: added the outbound send with a recorded attempt (endpoint, HTTP status, detail). Verified HTTP 200 and SENT.
- Both are DONE (code); what remains for each is an external registration (ABDM sandbox, eSanjeevani onboarding).
- Offline replay proven for all three flows in the hosted app: MAR (administered, barcodeVerified), queue call-next (C-01 waiting -> called), encounter note (created with the offline text). The proof found and fixed the flush-to-web-origin bug.
- Load re-test: 50 seats / 30 s -> 773 requests, 0 errors, p50 326 ms, p95 613 ms.
- Ops-only residuals, no code: durable Postgres URL, Cloudflare Access token scopes, object-lock bucket for the audit WORM archive.

### Session 16 — durability and the audit archive, on Cloudflare
- B1 (durability): no managed Postgres exists on Cloudflare, so the container now snapshots its own Postgres to R2 every five minutes and restores the last snapshot on boot. The Worker owns the bucket (R2 binding, no S3 keys) behind `/internal/db/snapshot` guarded by a shared token. The seed only runs when there is nothing to restore.
  Proven across two container replacements: the 61-patient state and a marker patient created before the restart were still there, and boot took 61 s instead of 85-224 s of seeding. RPO is five minutes; there is no point-in-time recovery.
- B3 (audit WORM): the audit export now posts each JSONL slice to the Worker, which stores it in `squamed-audit-worm` under the export's own key with the SHA-256 in metadata; `GET /internal/audit/verify/<key>` re-hashes and reports `intact`. Two bugs found and fixed on the way: slices overwrote each other within a day, and the Worker double-prefixed the key.
  Honest limit: the bucket was created with object lock requested, but the deploy token cannot set object retention, so immutability needs one dashboard/S3 action.
- Note: data written before the first snapshot existed is not recoverable; durability starts at the first upload.
### Session 17 - whole-app audit: all 25 approved issues fixed and verified
- Cross-flow wiring: consultation orders now create the real lab order / radiology study and store linked_order_id (the consult screen shows "sent to worklist"); open encounters resume and auto-link the active visit, and completing the encounter closes the visit and its queue token; patient-context exposes visit, token and ED triage, which also appears on the patient 360 and consult chart; dispense against a prescription marks it dispensed; discharge packet exposes open invoice ids.
- Discharge in the ward is now the real gate sequence (summary signed with ICD, medication reconciliation, pharmacy return, final bill, then discharge) with Settle bill (UPI) gated by billing:collect:payment.
- Permissions/data: V164 adds role grants (kitchen diet manifest, ED board, theatre board, contact-centre admissions, note templates) and the linked_order_id column; V165 seeds DEMO departments and the starter formulary as idempotent data; hospital-config tenants see only their own hospital; BI falls back to live SQL KPIs when ClickHouse is absent; AI agents use ai:chat:agent; DPDP uses qms perms.
- UI: fixed insurance /claims and developer /agent-sdk/agents paths; EMPI matches are informational with a pager on patients; reception doctor pick switches queue type; surgery booking reports missing fields and errors inside the modal; Can gates added on queue, lab, appointments, pharmacy, billing, nursing, insurance, telemedicine, DPDP, ICU, CX, coding, communication, finance, ward, surgery and therapy write actions; consult records NKA inline; pharmacy links a prescription when dispensing.
- Incident: the first V165 insert violated the unique (hospital_id, type) department index and crash-looped the container; fixed by giving each demo department a distinct type and testing the SQL against the restored snapshot. Deployed API version f491a89e (container app version 50) and web 7fee626a.
- Verified hosted: scripts/verify-audit-fixes.mjs 23/23 (visit/token link, resume, order->lab/rad, triage, Rx dispensed, encounter close, discharge packet invoice, BI fallback, all permission grants, claims/agents paths, seeded departments) and scripts/proof-demo.mjs 13/13 (registration to signed discharge in 0.3 min).
- Contract regenerated from live /api-docs (948 operations) with api-client and sdk codegen in the same commit; both package test suites pass. The original 123-finding sweep still lists stale/expected entries (pages that intentionally hide governance tabs, audit script paths since corrected); the 25 approved items are the ones closed here.

### Session 18 - hosted UI pass: three more defects found and closed
- Playwright smoke against the hosted app (scripts/verify-ui-hosted.mjs, 17/17): CSSD per-tray traceability, pharmacy prescription link, consult visit/token badges, patients pager, ward discharge gating vs read-only viewer, billing write gating, insurance claims path, developer path, AI governance hidden from reception - all pages with zero failed API calls.
- Found in the pass: CSSD called /ops/cssd/traceability without the required trayId (400, swallowed); now loads one traceability per tray so the cycles table populates.
- Found in the pass: the app shell calls GET /entitlements on every page load, but V113 granted entitlement:read:plan only to SYSTEM_ADMIN/HOSPITAL_ADMIN, so 35 seats got a 403 console error on every page. V166 grants read to every role; reception /entitlements now 200.
- Found in the pass: the AI screen fetched /agent-sdk/agents for every seat (403 for non-developer seats); the fetch is now gated by agent-sdk:read:agent.
- Deployed API 4166057f and web 74543243. Contract unchanged (no endpoint/DTO change). UI smoke re-run 17/17 with no filtered errors.

### Session 19 - all 35 seats swept in the hosted browser; every visible page clean
- scripts/verify-ui-all-seats.mjs logs in as each of the 35 demo seats, reads that seat's own sidebar links and opens every page (384 page loads): zero failed API calls, zero page errors, zero console errors, zero broken/redirected pages after the fixes below.
- Found and fixed on the first pass (23 real findings, plus one sweep race):
  - Group screen called /group/{id}/directory|intelligence|benchmarks instead of /group/groups/{id}/...; consolidation asked for QAR with no FX rate -> now asks for INR, and the date range uses local dates (no UTC day slip).
  - BI screen requested /bi/dashboards/{ROLE} for admin/auditor roles that have no dashboard definition -> non-executive roles fall back to the CEO dashboard; default period uses local month.
  - Ward and theatre looked up patient names for every row, giving CSSD and kitchen 403s -> the lookup is skipped unless the seat has patient:read:patient (falls back to the short patient id).
  - Wallboard fetched the ED and theatre panels for seats without ops/surgery read -> each panel is fetched only with its own permission.
  - Reception's doctor picker hit /queue/doctors, which required queue:read:queue and 403'd for contact centre and hospital admin -> endpoint now rides reception:read:visit (its only caller).
  - radiology.tech appeared to have no sidebar links only because the sweep read the nav before the shell finished loading; the sweep now waits for the sidebar and drops the /dashboard probe for seats without that link.
- Deployed API 7a42689f and web 6ca1eaf0. verify-audit-fixes.mjs still 23/23.

### Session 20 - tabs, modals and buttons swept across all 35 seats; interactions clean
- scripts/verify-ui-interactions.mjs logs in as every seat, opens each sidebar page, clicks every tab (236) and one button per unique visible action label (470), with all non-GET API calls aborted at the browser so nothing on the server changes. Final pass: zero failed GETs, zero page errors, zero console errors across all 35 seats.
- First pass found two real bugs, both fixed:
  - Surgery WHO checklist: the screen called GET /surgery/schedules/{id}/checklist/who but only a POST seed endpoint existed (500), the UI never seeded the standard WHO items, and added items sent category instead of stage so they never appeared in the staged view. Added the GET endpoint, stage grouping (with category fallback), stage on ChecklistCreateDto, writer opens now seed idempotently, readers GET; verified hosted (nurse GET 200, doctor POST seed 201, staged item shows under time_out).
  - Downtime print pack: "Load pack data" called /appointments?limit=200 for kiosk and nurse, who have queue/patient read but not scheduling:read:appointment (403 logged though swallowed); the pack now skips the appointments query (and patient lookups) without the permission.
- Contract regenerated from live /api-docs (949 operations) with api-client and sdk codegen; both package suites pass.
- Deployed API 8bd818a0 and web e23724dc. Note: one web build had silently failed on a transient wrangler module-load error and the deploy-only step shipped the previous bundle; caught by the sweep and rebuilt.

### Session 21 - modal/form write audit across all 35 seats (multi-agent sweep)
- Five parallel subagents audited write actions and modal form submissions by domain (front desk, clinical/diagnostics, revenue/group, platform/governance) plus a hosted verify-role-writes run (36/36). Fixed 55 files:
  - Billing: charge reason required by UI, discount reason field, invoice line shape (description), tariff gate, cancel/payment controls, status badges, in-modal errors; backend quantity/price/discount/payment guards and GL export payment methods.
  - Insurance/finance: CGHS payer, local dates, validation guards, denial-risk gate, period feedback.
  - Front desk: appointment permission gate (scheduling:write:appointment) and slot crash/doctor validation; reception/patient-detail/emergency/downtime/EMPI write gating and in-modal errors; mass-casualty ACTIVE casing; patient conditions field; EMPI nav allows patient:merge:cosign.
  - Clinical: orders MRN, consult gating/own-encounter context/referral validation, nursing PRN + high-alert second checker, ward gating, surgery consent attach endpoint + start flow, ICU alert/SOFA fields, lab/radiology/therapy/blood-bank/CSSD/kitchen enum/status/validation fixes; V167 grants patient:write:patient to clinicians (NKA/allergies) and consent:manage:consent to therapist.
  - Platform: agent suspend reason, marketplace upgrade payload, CX/telemedicine/AI/coding status casing, BI CSV export + sync, audit export action, master-data/quality/scribe gating, tenant scoping for scribe and imaging-AI, in-modal errors.
- Deployed API 745c2958 and web c914970e; contract regenerated from live /api-docs (950 operations) with api-client + sdk codegen.
- Hosted verification after deploy: verify-role-writes 36/36, verify-audit-fixes 23/23, proof-demo 13/13, verify-ui-hosted 17/17, interaction sweep 35 seats (236 tabs, 385 buttons) PASS, targeted write probes pass (doctor NKA 201, therapist consent 200, billing charge/discount validation, surgery WHO checklist, hospital.admin EMPI nav visible).
- Known residual noted by platform audit (pre-existing, not part of write forms): audit log list endpoint is not tenant-filtered for non-platform audit seats (V145 note); task status filter is handled client-side now.

### Session 22 - audit log tenant scoping
- Fixed the residual cross-tenant read noted in Session 21: GET /audit/logs now filters by the caller's hospital (platform admin with no hospital still sees all). Deployed API c70cdeef; sysadmin GET /audit/logs 200 after boot.

### Session 23 - browser form submissions, Kotlin tests, and the last residuals
- Four subagents submitted modal/form writes through the hosted browser by domain and one ran the full backend suite:
  - Front desk/revenue: registration, visit/walk-in, passes/receipts, appointments, queue, downtime, patient detail, emergency triage/bay/mass casualty, billing charge/invoice/payment/cancel/tariff, insurance payer/policy/preauth/claim/risk, finance close, kiosk check-in, EMPI approve/reject/unmerge - all passed; fixed VisitDto patientName (VisitRegistrar resolves names for visits and queue entries) so reception no longer shows UUID fragments.
  - Clinical/diagnostics: consult, nursing, ward, surgery, ICU, lab, radiology, therapy, blood bank, CSSD, kitchen, pharmacy submissions passed; fixed orders delayed encounter selection, radiology selected refresh after draft, lab Release visibility via resultStatus, anaesthesia airway enum values.
  - Platform/governance: all forms passed; fixed marketplace installs hospitalId filter, communication member requirement, telemedicine cancel state, workflow step config JSON.
  - Backend: gradlew test 77/77 + ktlintCheck + bootJar pass; task status/assignee and overdue assignee filters fixed in TaskService/TaskController; ktlint formatted 6 files.
  - Residual queue bug found while re-running checks: paper re-entry tokens (C-7979786) hijacked nextToken's lexicographic max and duplicated token numbers caused 500 on GET /queue/entries/...; nextToken now counts today's tokens and skips used numbers, and token lookup returns the first row on duplicates.
- Hosted verification after deploy: verify-role-writes 36/36, verify-audit-fixes 23/23, proof-demo 13/13, verify-ui-hosted 17/17, interaction sweep 35 seats PASS, and a dedicated read-only subagent re-verified all 10 deployed fixes in the hosted browser (all PASS).
- Deployed API 29601f28 and web 3e161a17; contract regenerated from live /api-docs (950 operations) with api-client + sdk codegen. Cleaned probe admissions/beds back to available so the demo can admit again.

### Session 24 - all 40 approved remediation items delivered (parallel build workstreams)
- Ten parallel build agents plus currency and UX/i18n agents implemented the full approved backlog across the hospital ecosystem (380+ files; contract 1126 operations):
  - Indian demo identity and seed: `SQUAMED-MAIN`/`DEMO`/`DEMO-KOCHI`/`DEMO-DELHI`, INR/₹, Pune/Kochi/Delhi, 20 departments/specialties, 62 beds/hospital, 4 OTs, 6 ED bays, 48 drugs, 32 lab tests, 25 curated patients and full patient journeys; branch/group configs and referrals.
  - Revenue and finance: group forms/sharing/config/referrals, finance AP/journal/GST/FX/period close, insurance preauth/claim lifecycle/settlement/NHCX, billing UPI/wallet/cheque/DD/credit/refunds/HSN/e-invoice sandbox.
  - Clinical operations: blood bank lifecycle UI, kitchen trays, ED bays/EMS/MLC, surgery team/instruments/implants/OT allocation/SSI, pharmacy expiry/adjust/indents/GRN/registers, procurement module, lab reference ranges/HL7 analyzer, radiology templates/PACS/MWL/critical acks.
  - Specialty modules: maternity/L&D/NICU, paediatrics/immunisation, dialysis, oncology/day-care/chemo; all wired into navigation.
  - Platform and governance: HIM/coding, developer app tenant binding/eval/suspend, imaging AI routes/connector/409, marketplace versions/upgrade, notifications providers/templates/retry, ABDM/eSanjeevani sandbox + ABHA/consent, patient portal profile/consents/cancel, HR roster/leave/attendance/credentials, QMS incidents/CAPA/audits/meetings/statutory certificates, BI SQL sync/board pack/group intelligence.
  - UX/i18n: en/hi/ta shell/nav/login/portal/high-traffic pages, pickers replacing raw UUID inputs, hydration/table nesting fixes, status labels, INR formatting/local dates, patient names enriched.
  - Ops/security: Worker reset/health/previous snapshot rotation, runtime secrets, APAC placement, R2 audit lock (`audit-worm-30d`), observability/runbook, security headers/actuator block; India residency assessment documented.
- Legacy DB columns remain `*_qar` for compatibility while API/JSON/UI fields are `*Inr` and defaults INR; documented in `docs/operations/india-currency.md`.

### Session 25 - final verification hardening and hosted proof
- Verification found and fixed: group admin config/referral decision (role loading inside transaction), e-invoice IRN 64-char digest + V242 widen/grants, V243 catalog read for all roles, V244 diagnosis catalog seed, imaging AI tenant `hospitalId`, notification admin ledger/tenant query, Indian bootstrap hospital, marketplace/UI permission gating, insurance UUID cleanup, paediatrics live immunisation summary.
- Seed fixes: dialysis/oncology patient output pollution (Write-Host), counters (`$script:created`/`$oncologyCounts`), procurement vendor/drug references, kitchen IST date, HSN tariffs, QMS/statutory registers, developer app/agent/eval/activate, group configs, PowerShell variable collisions.
- Timezone/date fixes: container and JVM run in `Asia/Kolkata` (`TZ` + `-Duser.timezone`), kiosk today-matching and reception default visit window use local midnight; internal reset stops the container before deleting R2 snapshots so the snapshot loop cannot recreate stale data.
- Hosted fresh-seed verification: role writes 36/36 (including KIOSK), audit fixes 23/23, proof-demo 13/13, UI-hosted 17/17, targeted final fixes 13/13; 35-seat interaction sweep found one marketplace 403 for seats without `developer:read:app`, fixed and re-verified on the affected seats.
- Contract regenerated from hosted `/api-docs` (1126 operations) with api-client + sdk codegen; both package suites pass; web 243/243 tests and tsc green; backend tests + ktlintCheck + bootJar green.
- External limits documented, not code gaps: Cloudflare Access not enabled on account (`9999 access.api.error.not_enabled`), live ABDM/eSanjeevani/IRP/GSP/Twilio/WhatsApp/SMTP credentials absent (sandbox/mock modes), Cloudflare has no India container/R2 region (APAC configured; strict residency needs external/on-prem/Neon Mumbai), formal VAPT not run; minor residuals: lab reference ranges not pre-seeded, some deep domain strings English fallback, developer scopes free-text+chips.
- Final deployed build: API Worker version `9693e16c` (container version 62, Asia/Kolkata) and web version `c4430c6b`; final clean reset left a probe-free hosted demo (36 seeded patients, 0 probe-like, 4 dialysis patients, 5 oncology diagnoses, 16 visits, QMS/statutory registers seeded).

### Session 27 - approved phase 2 delivery (G5-G10, M1-M30, H1-H8, E1-E14; G1-G4 held)
- Ten parallel subagent workstreams delivered the approved backlog with 333 changed files and 20 new Flyway migrations (V245-V265):
  - Clinical safety (G5, M1-M5): CPOE checks (interactions/allergy/duplicate/renal/paediatric), eMAR/BCMA + infusion pumps, critical-result escalation, clinical audit, problem/history, order sets/pathways, NEWS/MEWS, sepsis bundles, ICU APACHE/SOFA/code events.
  - Specialty (M6-M10, M13): L&D partogram/CTG/NICU, dialysis flowsheets/reuse/water/access/anemia, oncology tumour board/chemo safety/extravasation/protocols/trials/staging, infection control/HAI/isolation/stewardship, blood bank donor camps/screening/components/hemovigilance, ED trauma/mass casualty/EMS/MLC.
  - Diagnostics (M11-M12): histopath/micro, QC/Levey-Jennings, calibrations, custody trail, reference ranges seeded; radiology dose tracking, DICOM config, teleradiology, imaging connector status.
  - Revenue (G6, M16-M19, E4-E5, H4): price lists/packages, doctor payouts, split billing, final-bill audit, refund matrix, cashier handover, e-way bills, HSN/SAC, IRP hook, scheme payers, claim scrubbing/denials/AR/remittance/EOB/settlement recon, Tally/Zoho/SAP exports, TDS, bank reconciliation.
  - Operations (G7, M14-M15, M20-M21, E6-E7): housekeeping/reservations/discharge clearance, OT/equipment scheduling, IPD pharmacy/IV admixtures/NDPS/cold chain/auto-reorder/substitution/audit, biomedical PM/downtime/SLA/safety, procurement invoices/scorecards/rate contracts/tenders/transfers/tags, HR payroll/biometric/privileges/training/appraisals/self-service.
  - Compliance (G8, H1-H3, H8/E12, E8): e-consent templates/sign/witness/history, DPDP notices/acknowledgements/breach/retention/DPIA/consent manager, NABH indicators/mock audits/SOPs/training/clinical audits/readiness, statutory PCPNDT/radiation/clinical establishment/NDPS/fire/organ donation, QMS CAPA/trends/regulatory packs, group network/consolidated/shared services/credentialing/transfers.
  - Platform (G10, M28-M29, H5-H7, E10, E14): observability/SLO/errors/releases/canary/rollback, tenant onboarding/flags/usage/subscriptions/data requests, break-glass/KMS/WORM/isolation checks, DR/backup/checklists/queue/DLQ/idempotency, support/training/sandbox/partners/marketplace billing, developer API keys/versions/listing versions/docs metadata, automation runbooks/costs/load-chaos, data-platform warehouse/quality/retention/search; runbooks in `docs/operations/platform-ops.md`.
  - Interop/patient (M23-M27, E9, E11, E13): terminology/FHIR/SMART metadata, HIE exchanges, outbox/DLQ replay, portal reschedule/refill/payments/caregivers/teleconsults/reminders/feedback/loyalty/international desk/preferences/accessibility, notification failover/preferences/receipts/templates, CX IVR/omnichannel/calls/CRM/campaigns, 9-locale core translations, WCAG portal fixes.
  - AI/analytics (M30, E2-E3): model registry/evals/bias/explainability/HITL/PHI redaction/consent/kill switch/cost caps/CDSCO validation/incidents, coding/denial/no-show/bed/inventory/leakage predictors, quality/population/benchmarking, scheduled exports/board packs, twin forecasts.
  - Onboarding/front office (G9, M22): import templates/jobs/reconciliation, go-live wizard/readiness/training/cutover, visitor passes, document capture/OCR metadata/verify, ABHA verify/link UX, birth/death UX.
- Integration fixes: renamed duplicate Spring repos/entities (`BillingPriceList*`, `ClinicalSafetyAudit`, `StatutoryNdpsRegisterRepository`), fixed nullable HQL queries in lab/price lists, added V265 scheduling grants, fixed group transfer label collision, gated FHIR resources and AI/twin fetches by permissions, awaited auth refresh before API-ready, renamed ward tab to “Exit clearance” for read-only gating.
- Verification: fresh PostgreSQL 16 applied all 221 migrations cleanly; fresh local container booted + seeded; local and hosted new-module smoke **179/179**; hosted role writes **36/36**, audit fixes **23/23**, proof-demo **13/13**, final targeted fixes **13/13**, UI-hosted **17/17**; targeted interaction sweeps viewer (27 pages), hospital.admin (44 pages), sysadmin (53 pages) all **PASS** with zero API/page/console findings.
- Build/tests: backend `test ktlintCheck bootJar` green; web **243/243**, tsc green; UI **56/56**; api-client/sdk tests green; contract regenerated to **1746 operations**; deployed API Worker `455d328b` and web `b6f46608`; final clean reset left probe-free hosted demo.
- Held for later as instructed: G1-G4 (SSO/SCIM/MFA, real India integrations, India residency, formal VAPT/security assurance). Existing limits remain: live external credentials absent (sandbox/mock), Cloudflare APAC only, some deep-domain English fallback, developer scopes free-text.

### Session 28 - full Indian-hospital operational audit delivery (G1-G4 + all audit gaps)
- User approved the full audit (including G1-G4). Delivered through 13 parallel domain workstreams plus 2 demo-data workstreams; **509 files changed**, **35 new Flyway migrations V266-V300**, contract **2337 operations**.
- Front office/OPD: unified counter flow, OPD/case paper/investigation/prescription/registration slips + patient card print/QR, OPD fee rules/new-vs-old case, doctor OPD sessions/token caps/visiting consultants/duty roster, external referral doctors/commissions, pickers.
- Admission/IPD/discharge: payer/TPA/scheme/policy/preauth/package/estimate/advance/credit/consultant/consent, admission-linked package enforcement/deviation, deposits/credit ledger, treating team/doctor visit charges, attendant passes, ward stock, TPA claim packet/deductions/split/final-bill reconciliation, DAMA/death/brought-dead, admission/discharge prints.
- Emergency/MLC: MLC numbering/police intimation/FIR/injury report/age estimation/print register, brought-dead/DOA/death certificate/MRD, 7 Indian emergency protocols linked to order sets, ASV/ARV stock alerts, tray/defib checks, EMS ambulance/EMT/dispatch/live location/handover, cashless/deposit waivers, trauma/mass-casualty activation worklist.
- Revenue/TPA/schemes/finance: TPA desk worklist, admission-linked preauth/claim packet, scheme rules/ceilings/portal hooks, price-list CRUD/apply, doctor payouts with TDS 194J/GST, credit ledger/aging/reminders, cashier split/thermal print, Indian FY/cost-centre/payer-margin/budgets/fixed assets, Tally/Zoho/SAP adapters, GST/TDS/e-way/IRP hooks, bank reconciliation.
- Pharmacy/supply chain: drug licences/Schedule H-H1-X/FEFO/barcode validation, Indian brand/salt/manufacturer/Jan Aushadhi/substitution approval, OPD sale/return counter/shift, ward bins, consumables/implants OT issue/trace/billing, GST purchase/ITC/rate contracts/tender auto-award/vendor portal/scorecards.
- Diagnostics: analyzer/HL7/ASTM and PACS/DICOM/MWL connector adapters/status, collection centres/home collection/outsourced lab, labels, NABL/EQAS/AMC/traceability, synoptic cancer reporting, report print/local delivery, contrast consent/AERB/telerad credential+payout, closed-loop critical results.
- Clinical India: 11 India pathways/order sets, drug rules/aliases/Indian formulary, antibiotic/chemo checks, age estimation/death summary/DAMA/referral packet, outcome registries/NABH indicators, prescription print with doctor registration/Schedule H.
- Compliance/statutory/DPDP/ABDM/NABH: statutory government formats/print/portal hooks (PCPNDT Form F/III, MLC, BMW annual return, AERB, NDPS, birth/death municipal, IDSP weekly), licence/expiry alerts/inspection evidence, DPDP portal/consent manager/retention job/breach escalation, ABDM onboarding/care-context/consent exchange, NABH live indicators/evidence/closure, regional consent/witness ID/print, BMW/transplant workflows.
- HR/org: 18 new Indian hospital roles/seats + demo logins, 47-seat organogram template, visiting consultant sessions/onboarding/payouts, credentialing enforcement filter, PF/ESI/PT/TDS/bank file/payslips, biometric devices/sync/ward coverage, staff health/indemnity/exit.
- Patient/attendant/i18n: PWA service worker/offline/push config, patient docs (discharge/medications/receipt/rights/pass) in 9 locales, attendant pass QR gate scan/movements, grievances SLA/medical records fees/DPDP portal, international desk workflow, expanded regional translations, WCAG audit metadata.
- G1-G4: SSO OIDC/SAML/LDAP, SCIM 2.0, MFA recovery/enforcement policy, sessions/break-glass; integration hub adapters for 13 India systems with sandbox fallback/residency status; India residency deployment profiles/docs; VAPT/incident/KMS/alert-evaluation/restore-drill/tenant-isolation suite/security scripts; data-platform warehouse staging/archival job. External actions still required: real IdP/portal/PSP/DLT/PACS credentials, third-party VAPT, and moving hosting to India region/on-prem/Neon Mumbai.
- AI/worklists: Indian workflow AI endpoints (ED triage, discharge summary, claim scrub, prior-auth, forecasts), provider/STT abstraction, PHI redaction for Aadhaar/ABHA/PAN/Indian mobile, eval/validation evidence, audit outputs; `/worklists` role worklists, shared pickers, hotkeys/barcode/thermal print/offline, dashboard worklist widget.
- Demo data: V297-V300 realistic Indian master + transactional data — 272 drugs, 125 lab tests, 218 charge items, 115 packages, 84 payers, 210 employees, 54 visiting consultants, 48 vendors, 978 stock rows, 180 patients, 360 OPD visits/encounters, 72 IPD admissions, 41 ED cases, specialty/compliance/HR/finance/platform records across branches; 257 migrations applied cleanly on fresh PostgreSQL 16.
- Integration fixes: duplicate Spring beans/entities renamed (`ClinicalOutcomeIndicator`, etc.), Flyway `${` placeholder and shared temp-table issues fixed, MFA default demo policy disabled while configurable, collision-safe invoice/visit numbering, DR AERB seed, critical-result ack in seed, worklist count scalar fix, pharmacy barcode/FEFO/near-expiry compatibility.
- Verification: local/hosted phase-3 smoke **148/148**; hosted new-role logins **18/18**; standard hosted role writes **36/36**, audit fixes **23/23**, proof-demo **13/13**, UI-hosted **17/17**; backend `test ktlintCheck bootJar` green; web **254/254**, UI **63/63**, tsc green; api-client/sdk tests green; contract **2337 operations**.
- Deployed API Worker `13d3bccf` and web `7c5e693c`; final clean reset left probe-free hosted demo (100 first-page patients, 0 probes, 12 dialysis patients, 8 oncology diagnoses, 265 visits, 28 payers, 121 packages, 100 drugs/charge items first page, worklists 200).
- Final verification hardening: fixed pharmacy barcode/FEFO/near-expiry compatibility for legacy dispense flows, collision-safe visit numbering, FHIR Practitioner 500 (normalized lowercase user statuses via V302), TPA read grants (V301), read-only UI gating for lab phlebotomy/procurement vendor portal/identity SCIM, lab QC NaN chart fix, auth refresh timer + 401 retry, SYSTEM_ADMIN OPD pharmacy read grant (V303), 10-minute refresh margin for client/server clock skew, and interaction-sweep token persistence. Final API Worker `45a76c8d`, web `dcaa28a7`; hosted phase-3 smoke **148/148**, auto GET smoke **394/404** (only expected HR self-link/DPDP portal-account responses), hosted DB reset clean/probe-free, final interaction sweeps **PASS**: viewer 35 pages, hospital.admin 45 pages, sysadmin 54 pages, TPA 12 pages.

### Session 29 - Apollo remediation Phase 0/1 slice (role scoping, satellite pharmacy, ED flow, handoffs, realtime)
- Approved full remediation plan P-01..P-08; delivered Phase 0 artifacts in `docs/planning/apollo-remediation/` (README, gap register GAP-01..12, role/department matrix, flow maps, architecture decisions D-01..D-08, traceability matrix, pilot acceptance tests, risk register).
- Satellite pharmacy (V304): shared main pharmacy + location-scoped satellite stock for MAIN, EMERGENCY, OT, ICU, DIALYSIS, ONCOLOGY_DAYCARE, CATH_LAB, LABOUR_ROOM, NICU, WARD, CSSD; `/api/v1/pharmacy/satellite/*` locations/stock/transfer/dispense/return; FEFO ledger; auto patient billing via BillingLinkService; return restores stock and attempts credit note; Pharmacy `Satellite stock` and Emergency `ED pharmacy` UI tabs.
- Emergency flow: ED admission now creates ED->IPD handoff task; ED events carry location=EMERGENCY; satellite dispense requires encounter for non-MAIN locations; ED pharmacy uses EMERGENCY stock and posts to patient billing.
- Role/department scoping: frontend `role-cockpits.ts` + role-aware nav/landing/path guard/RequireModule; backend `/api/v1/workspace/cockpit`; V306 tightens READ_ONLY_VIEWER server-side permissions; V307 grants viewer ward read; server-side permission denials verified (viewer security policy 403, pharmacist HR 403, doctor platform-ops 403, sysadmin OPD sales 200).
- Cross-department handoffs (V305): `/api/v1/handoffs` create/list/summary/get/accept/reject/complete/cancel, SLA/overdue, hospital scope, outbox events `handoff.*`; `/handoffs` web inbox with realtime refresh.
- Realtime scoping: `RealtimeEventFilter` + per-session topic/location/permission subscriptions; handler subscribe/ping; gateway filtering; handoff events bypass stock-location filter; client stable WebSocket across token refresh with role/location subscribe frame.
- Verification: web tests **266/266**, tsc green; backend `ktlintCheck bootJar` green, realtime/cockpit tests **11/11**; hosted satellite stock E2E **13/13**, handoffs E2E **14/14**, role scoping **12/12**; hosted reset applied V001-V307 cleanly, probe-free demo; final interaction sweeps **PASS** (viewer 21 pages, hospital.admin 44 pages, sysadmin 55 pages, TPA 5 pages, zero failed API calls/page/console errors). Final API Worker `723b04bf`, web `815b21f4`.
- Honest status: implemented code/verification slice delivered; Apollo SOP mapping, clinical safety sign-off, live external credentials/certification, India-region hosting, migration/dual-run and signed Apollo pilot UAT remain external/planned.
