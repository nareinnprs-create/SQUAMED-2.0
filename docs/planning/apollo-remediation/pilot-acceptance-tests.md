# Pilot acceptance tests and Apollo UAT sign-off

**Status:** Planned — **NOT RUN**. No test in this document has been executed on an Apollo pilot environment. Existing repository scripts are reusable inputs, not Apollo acceptance evidence.

**Pilot scope (for approval):**
1. **Emergency (ED)** — registration, ESI triage, treatment/orders, disposition, ED→IPD handoff.
2. **ED satellite pharmacy** — stock under main pharmacy (`MAIN → EMERGENCY`), dispense, return, auto-billing, ledger reconciliation.
3. **OP → diagnostics → pharmacy → billing corridor** — reception/visit/token, consult, lab/radiology closed loop, pharmacy dispense, invoice/payment, role scoping, realtime, statutory prints.

**Supporting scope:** role journeys, server-side scoping, stock/billing reconciliation, realtime delivery, handoff acceptance, statutory prints, migration/dual-run, load, security, DR, accessibility.

**Explicitly out of pilot acceptance unless added by change control:** cath-lab workflow (not built); full OT/CSSD, ICU, L&D/NICU, dialysis/oncology day-care UAT (regression smoke only); live ABDM/payer/PSP/IRP/DLT integrations (external credentials); full historical data migration (pilot subset only). These remain in `gap-register.md` and `traceability-matrix.md`.

**Proposed pilot targets (require Apollo approval before execution):**
- No open P0/P1 defect at go-live; no open Critical/High security finding.
- Realtime delivery p95 < 1 s for in-hospital critical events; zero cross-tenant/location leakage.
- Daily stock/billing/cash reconciliation: zero unexplained variance.
- Load: pilot concurrent-user count agreed with Apollo; 0 5xx, p95 < 1.5 s on pilot topology.
- DR: RTO ≤ 4 h, RPO ≤ 15 min per `docs/runbooks/dr-drill.md`; no acknowledged write lost.
- Accessibility: WCAG 2.1 AA on pilot screens; axe critical/serious = 0.

## 1. Flow acceptance tests

Each test is executed on the pilot environment with real role accounts, seeded synthetic data only until production controls are approved, and evidence attached (request/response or UI recording, DB/ledger extract, screenshot/PDF, audit ids).

| Test ID | Flow | Steps (minimum) | Pass criteria | Evidence | Status |
|---|---|---|---|---|---|
| `AT-OP-01` | OP corridor | Reception registers visit/token → doctor consult + lab/radiology order + Rx → lab/radiology collect/verify/release → pharmacy dispense → billing invoice/payment | One encounter spine; each step by authorized role; one charge per billable action; stock decremented once; no orphan/double charge | Journey log, encounter id, order/result ids, dispense/stock ledger, invoice/payment, audit ids | Planned / NOT RUN |
| `AT-ED-01` | ED journey | ED arrival → ESI triage → treatment/order → disposition (discharge and admit branches) | Correct states/transitions; ESI ≤ 2 priority; disposition creates admission when admitted; no illegal status jump | ED registration/triage/disposition records, admission id, audit ids | Planned / NOT RUN |
| `AT-ED-02` | ED satellite pharmacy + auto-billing | Create MAIN stock → transfer MAIN→EMERGENCY → dispense at EMERGENCY → return → credit note | MAIN−qty, EMERGENCY+qty at transfer (no charge); dispense decrements satellite + posts one charge/invoice linked to dispensation; return restores stock + credit note; no expired/negative stock | Stock rows both locations, ledger entries, dispensation, charge/invoice/credit note, `scripts/verify-satellite-stock.mjs` output (once committed) | Planned / NOT RUN |
| `AT-ED-03` | ED→IPD handoff | ED admit → handoff task created (source EMERGENCY, target WARD/IPD) → ward accepts → bed assigned → handoff complete | Only target-department user can accept/reject/complete; illegal transitions rejected; ward sees task in inbox; patient/encounter linked; bed state correct | Handoff id/status history, bed board, admission, event frames, audit | Planned / NOT RUN |
| `AT-PHARM-01` | Satellite stock network | Repeat transfer/dispense/return for MAIN↔EMERGENCY and one non-ED satellite (e.g. OT/ICU/DIALYSIS) | Balanced ledger; conservation of total stock; FEFO; batch/expiry preserved; location authorization enforced | Ledger extract, stock count, denial responses | Planned / NOT RUN |
| `AT-IPD-01` | IPD/ADT/nursing regression | Admit from ED → transfer bed → eMAR barcode/high-alert → discharge checklist | Bed/ADT states correct; eMAR blocks wrong patient/drug; discharge gate enforced | Bed board, eMAR, discharge checklist, audit | Planned / NOT RUN |
| `AT-OT-01` | OT/CSSD regression | Schedule case → WHO 3 stages → CSSD tray trace → post-op destination → implant charge | All WHO stages checked; tray trace complete; implant lot/expiry; charge present | Case record, CSSD trace, charge, audit | Planned / NOT RUN |
| `AT-ICU-01` | ICU regression | ICU admission/transfer → flowsheet/alert ack/resolve → step-down | Flowsheet reconciles; alert acknowledged/resolved with actor/time | ICU chart, alert record, audit | Planned / NOT RUN |
| `AT-LD-01` | L&D/NICU regression | Labour admission → delivery → newborn/NICU link → discharge | Mother/baby linked; birth register; location stock/billing | Maternity record, birth register, stock/billing | Planned / NOT RUN |
| `AT-SPEC-01` | Dialysis/oncology day-care regression | Dialysis session + oncology cycle with satellite stock and billing | Session/cycle states complete; stock/billing reconcile; cath lab excluded | Session/cycle record, stock ledger, invoice | Planned / NOT RUN |
| `AT-DIAG-01` | Diagnostics closed loop | Lab + radiology order → collect/acquire → verify → release → critical ack/escalation → charge | No release before verification; critical escalation L1/L2 fires once; one charge; amendment handled | Order/result/report, critical ack log, charge, audit | Planned / NOT RUN |
| `AT-RCM-01` | Revenue cycle / TPA | OP+ED charges → invoices → self-pay/TPA preauth/claim/settlement → cashier close → daily reconciliation | Charge→invoice trace; TPA split/settlement matches; cashier zero variance or documented; no duplicate charge | Charge/invoice/payment/claim/settlement, cashier close, reconciliation report | Planned / NOT RUN |
| `AT-DIS-01` | Discharge/MRD/statutory | Discharge checklist → signed summary → pharmacy return → final bill → bed cleaning → MRD/statutory print | Checklist gates enforced; final bill matches; bed released; statutory print/MRD closure | Checklist, summary, final bill, housekeeping task, statutory print, MRD record | Planned / NOT RUN |

## 2. Role journey tests (role + scope)

Use one dedicated pilot user per role, assigned to a pilot department/location. Every test verifies allowed action **and** denied out-of-scope action.

| Test ID | Role | Allowed journey | Must be denied | Pass criteria | Status |
|---|---|---|---|---|---|
| `RJ-01` | `READ_ONLY_VIEWER` | Open OP/ED/patient/stock read surfaces | Any write (patient, stock, handoff, billing) | Reads succeed per permission; all writes 403; no UI-only reliance | Planned / NOT RUN |
| `RJ-02` | `DOCTOR` (OP/ED) | Register? no — consult, orders, Rx, view results, handoff create/accept for own dept | HR, platform-ops, other department handoff accept, satellite stock transfer | Correct cockpit; scoped handoff accept only; clinical writes succeed | Planned / NOT RUN |
| `RJ-03` | `NURSE` (ED/ward) | Triage, vitals, eMAR, handoff accept for own dept | Billing write, stock transfer, HR, other dept handoff | eMAR/vitals succeed; out-of-scope 403 | Planned / NOT RUN |
| `RJ-04` | `PHARMACIST` | View MAIN/assigned satellite stock, transfer MAIN→satellite, dispense, return | Location outside assignment; HR; platform-ops; unauthorised transfer | Location-scoped allow/deny proven server-side; billing link correct | Planned / NOT RUN |
| `RJ-05` | `CASHIER` | Collect payment, close shift, view invoice | Clinical notes, stock transfer, refund without approval | Payment/close succeed; clinical/stock writes 403 | Planned / NOT RUN |
| `RJ-06` | `BILLING_STAFF` | Charge/invoice/payment, view ED/OP charges, accept diagnostics→billing handoff | Clinical documentation, stock transfer, HR | Billing journey succeeds; out-of-scope 403 | Planned / NOT RUN |
| `RJ-07` | `RECEPTIONIST` | Register patient, visit/token, appointment, collect OPD fee | Clinical notes, stock transfer, admin config | Front-office journey succeeds; clinical/stock 403 | Planned / NOT RUN |
| `RJ-08` | `TPA_INSURANCE_DESK` | View policy/preauth/claim context, submit/update claim | Clinical write, stock transfer, payment collection | TPA journey succeeds; clinical/stock 403 | Planned / NOT RUN |
| `RJ-09` | ED composite (`DOCTOR`/`NURSE`/`RMO` assigned `EMERGENCY`) | ED register/triage/treat/disposition, ED→IPD handoff, satellite dispense view | Other department handoff accept; location outside ED; HR | ED journey succeeds; out-of-scope 403 | Planned / NOT RUN |
| `RJ-10` | OT composite (`SURGEON`/`OT_TECHNICIAN`) | OT case, WHO checklist, OT→ICU/ward handoff | ED satellite stock transfer, HR, billing close | OT journey succeeds; out-of-scope 403 | Planned / NOT RUN |
| `RJ-11` | ICU composite (`DOCTOR`/`NURSE` assigned `ICU`) | ICU charting, alert ack, accept ICU handoff | ED triage, stock transfer, HR | ICU journey succeeds; scoped handoff only | Planned / NOT RUN |
| `RJ-12` | `LAB_TECHNICIAN` / `PATHOLOGIST` | Collect/result/verify/release (segregated), critical ack, accept lab handoff | Release before verification; billing write; stock transfer | Segregation proven; illegal release 403/409; critical escalation | Planned / NOT RUN |
| `RJ-13` | `RADIOLOGY_TECHNICIAN` / `RADIOLOGIST` | Acquire/verify/report/release, accept radiology handoff | Billing write; stock transfer; other dept handoff | Correct segregation; scoped handoff | Planned / NOT RUN |
| `RJ-14` | `HOSPITAL_ADMIN` / `DEPARTMENT_ADMIN` | Admin config/audit for own hospital/department | Cross-hospital; cross-department admin; platform-only config | Tenant/department scope enforced; platform actions denied | Planned / NOT RUN |
| `RJ-15` | `SYSTEM_ADMIN` | Platform ops, identity/security, explicit tenant read | Implicit tenant write without explicit context; clinical approval | Platform actions succeed; tenant context explicit and audited | Planned / NOT RUN |
| `RJ-16` | `HR_ADMIN` | Employee/roster/credentialing; handoff to department | Clinical notes, stock, billing collection | HR journey succeeds; clinical/stock/billing 403 | Planned / NOT RUN |

**Baseline reference:** `scripts/verify-role-writes.mjs` (reported 36/36 seats in `reports/REALTIME-PLAN.md`) and `scripts/verify-roles.mjs` (reported 37/37 roles) are broad regression evidence. They do not prove department/location scope and must be re-run only after the scoped pilot accounts exist.

## 3. Scoping and denial tests

| Test ID | Test | Method | Pass criteria | Status |
|---|---|---|---|---|
| `SC-01` | Cross-tenant denial | Tenant A user requests Tenant B patient/encounter/invoice/stock/audit ids; also WS subscribe to Tenant B | 403/404 without data; no event delivered | Planned / NOT RUN |
| `SC-02` | Cross-department denial | Ward user tries ED handoff accept; ED user tries ward/OT accept | 403; handoff unchanged | Planned / NOT RUN |
| `SC-03` | Cross-location satellite denial | Pharmacist assigned EMERGENCY tries read/transfer/dispense at OT/ICU/WARD | 403; no stock/ledger change | Planned / NOT RUN |
| `SC-04` | Unknown-role fallback | User with unmapped role code | Permission-only: allowed only endpoints whose permission is granted; no implicit module/location; admin flag visible | Planned / NOT RUN |
| `SC-05` | Read-only denial | Viewer attempts every write in pilot modules | All 403; no audit write beyond denial log | Planned / NOT RUN |
| `SC-06` | Platform-admin tenant write | SYSTEM_ADMIN writes tenant data without/with explicit tenant context | Without context denied; with context allowed and audited | Planned / NOT RUN |
| `SC-07` | Client tampering | Alter `hospitalId`/`departmentId`/`location` in request body/query | Server ignores/rejects; data remains scoped to principal | Planned / NOT RUN |

**Reference scripts (not yet accepted evidence):** `scripts/verify-role-scoping.mjs` (untracked), `scripts/verify-tenant-isolation.mjs`, `scripts/security-tenant-isolation-suite.mjs`.

## 4. Stock, billing and cash reconciliation

| Test ID | Test | Expected result | Evidence | Status |
|---|---|---|---|---|
| `REC-01` | MAIN↔satellite conservation | `sum(MAIN + all satellites)` before = after every transfer/dispense/return (excluding external receipts/adjustments); ledger `balance_after` equals `quantity_on_hand` | Stock extract + ledger | Planned / NOT RUN |
| `REC-02` | Dispense→charge→invoice trace | Every satellite/OP dispense has exactly one charge with source = dispensation id, correct encounter, tax, amount; no duplicate on retry | Charge/dispensation/invoice join | Planned / NOT RUN |
| `REC-03` | Return→stock→credit note | Every return restores stock once and produces credit note (or documented exception); invoice balance updates | Stock ledger, credit note, invoice | Planned / NOT RUN |
| `REC-04` | Cashier close | Counter collections match payment records; variance zero or approved note | Cashier shift report, payments | Planned / NOT RUN |
| `REC-05` | Daily reconciliation | Stock ledger ↔ pharmacy billing ↔ invoices/payments/cash ↔ GL export agree; exceptions listed and resolved | Daily reconciliation report | Planned / NOT RUN |
| `REC-06` | Tariff/package/GST check | Invoice lines match approved rate card/package/GST split for sample OP/ED cases | Rate card, invoice, finance check | Planned / NOT RUN |

## 5. Realtime tests

| Test ID | Test | Pass criteria | Status |
|---|---|---|---|
| `RT-01` | Two-session delivery | Action in seat A appears in seat B within target p95 (<1 s proposed) for pilot events; frame carries event id/type | Planned / NOT RUN |
| `RT-02` | Scope filtering | Sessions receive only hospital + subscribed topic/location + permitted events; cross-tenant/location event never delivered; no-subscription default is deny-all | Planned / NOT RUN |
| `RT-03` | Reconnect/fallback | Socket drop reconnects with backoff/heartbeat; poll fallback repaints; no duplicate UI mutation | Planned / NOT RUN |
| `RT-04` | Clock skew | Client/server skew within agreed tolerance does not drop events, duplicate actions, or break idempotency | Planned / NOT RUN |
| `RT-05` | Replay/DLQ | Missed events replay from cursor; failed events land in DLQ with operator retry; no silent drop | Planned / NOT RUN |

**Reference:** `reports/REALTIME-PLAN.md` W1–W2 (hosted demo measured 40 ms frame after response), `EventCatalog.kt`, untracked `RealtimeEventFilterTest.kt` (unit tests only).

## 6. Handoff tests

| Test ID | Test | Pass criteria | Status |
|---|---|---|---|
| `HF-01` | ED→IPD handoff | Task created with source/target/patient/encounter/priority/SLA; ward accepts; bed assigned; complete; events/audit emitted | Planned / NOT RUN |

**Reference:** untracked `scripts/verify-handoffs.mjs` covers create/list/accept/complete/cancel/reject/viewer denial against the API; it is not department-scoped acceptance evidence and has not been accepted for this pack.
| `HF-02` | OP→diagnostics/pharmacy handoff | Order/Rx creates/links handoff task; lab/pharmacy accepts; complete; no duplicate task on retry | Planned / NOT RUN |
| `HF-03` | Illegal transitions | Accept twice, complete before accept, reject without reason, source complete without target | Rejected with stable error codes; state unchanged | Planned / NOT RUN |
| `HF-04` | Department ownership | Only target-department user can accept/reject/complete; source can cancel only pre-accept; admin override audited | Planned / NOT RUN |
| `HF-05` | SLA/overdue | Overdue pending/accepted task flagged and escalated; task visible in target inbox/worklist | Planned / NOT RUN |

## 7. Statutory prints and registers (pilot subset)

| Test ID | Output | Pass criteria | Status |
|---|---|---|---|
| `ST-01` | ED MLC register / intimation / FIR acknowledgement | Correct MLC number, patient, police details, print fields; audit trail | Planned / NOT RUN |
| `ST-02` | OPD case paper / prescription print | Doctor registration/qualification, Schedule H/H1/X notation where applicable, patient identifiers; Apollo format approved | Planned / NOT RUN |
| `ST-03` | GST invoice / receipt | Correct GSTIN, HSN/SAC, tax split, invoice number, amount in words/INR; no duplicate number | Planned / NOT RUN |
| `ST-04` | ED case sheet / discharge summary | Signed summary with diagnosis/ICD where applicable, medication reconciliation, discharge checklist | Planned / NOT RUN |
| `ST-05` | Birth/death register (if ED/IPD death or L&D in pilot) | Statutory fields complete; print/format approved by Apollo | Planned / NOT RUN |
| `ST-06` | Consent/print language | Required local-language/consent fields present; approved template | Planned / NOT RUN |

## 8. Migration, dual-run and cut-over tests

| Test ID | Test | Pass criteria | Status |
|---|---|---|---|
| `MG-01` | Source-to-target mapping | Apollo-approved mapping for patients, providers, departments, chargemaster, opening stock, deposits/TPA balances, open encounters | Planned / NOT RUN |
| `MG-02` | Dry-run load | Row counts, rejects, checksum and identity match report; no duplicate patient/encounter | Planned / NOT RUN |
| `MG-03` | Opening stock reconciliation | Physical count = loaded MAIN + satellite stock per batch; zero unexplained variance | Planned / NOT RUN |
| `MG-04` | Billing/lab dual-run | Minimum 10 consecutive working days matching legacy within approved tolerance (per existing runbooks); daily evidence | Planned / NOT RUN |
| `MG-05` | ED/OP shadow run | Minimum 7 days parallel paper + Squamed; divergence list closed/accepted | Planned / NOT RUN |
| `MG-06` | Cut-over/rollback rehearsal | Timed cut-over, rollback to paper/receipt-only, re-entry/reconciliation proven | Planned / NOT RUN |

**Reference runbooks:** `docs/runbooks/billing-parallel-run.md`, `docs/runbooks/lab-parallel-run.md`, `docs/runbooks/ward-rollout.md`, `docs/runbooks/shadow-run-checklist.md`, `scripts/seed-*.ps1`, `V263__onboarding_golive.sql`.

## 9. Non-functional acceptance

| Test ID | Area | Test / target | Pass criteria | Status |
|---|---|---|---|---|
| `NFR-LOAD-01` | Load/soak | Pilot concurrency agreed with Apollo; 30–60 min run plus peak burst; include ED/OP/pharmacy/billing/realtime | 0 5xx; p95 < 1.5 s (proposed); no dropped/duplicated writes; realtime p95 < 1 s; memory/DB stable | Planned / NOT RUN |
| `NFR-SEC-01` | Security | Formal VAPT per `docs/operations/vapt-scope-checklist.md`; tenant isolation suite; SAST/DAST/SBOM/dependency scans | No open Critical/High; Medium/Low accepted with owner/date; evidence pack attached | Planned / NOT RUN |
| `NFR-DR-01` | DR/backup | Restore drill and regional failover per `docs/runbooks/dr-drill.md` | RTO ≤ 4 h; RPO ≤ 15 min; zero acknowledged write lost; replay queue drains; evidence pack | Planned / NOT RUN |
| `NFR-RES-01` | India residency | Deploy on India-region host/DB/storage/telemetry or on-prem; verify `/integration-hub/residency/status` | No clinical/identity/audit/billing data leaves India; status PASS (not PARTIAL) | Planned / NOT RUN |
| `NFR-A11Y-01` | Accessibility | axe + keyboard + screen-reader + contrast on pilot screens (reception, ED, pharmacy satellite, lab/radiology, billing, handoff inbox) | WCAG 2.1 AA; axe critical/serious = 0; all actions keyboard reachable | Planned / NOT RUN |
| `NFR-AUDIT-01` | Audit | Sample every pilot write: actor, patient, encounter, source, timestamp, idempotency key; hash chain/WORM export | 100% traceable; chain verify passes; WORM retention confirmed | Planned / NOT RUN |

## 10. Defect and evidence rules

- Severity: `S1` patient safety / data loss / cross-tenant breach (stop test, notify Apollo + programme owner); `S2` pilot blocker; `S3` workaround; `S4` cosmetic.
- No P0/P1 gap or S1/S2 defect open at go-live; every deviation accepted in writing by Apollo owner.
- Evidence must be reproducible: test id, environment/version, date/time IST, user role, request/response or UI capture, DB/ledger extract, audit id, result, tester.
- A failed or unrun test is not evidence. Do not copy demo results as pilot results.

## 11. Apollo UAT sign-off template

> **Decision:** ☐ GO for pilot go-live  ☐ CONDITIONAL GO (conditions below)  ☐ NO-GO  
> **Pilot site / hospital:** ____________________  **Environment / build version:** ____________________  
> **UAT window (IST):** ____________________  **Evidence pack location:** ____________________

| Area | Test IDs / evidence | Result (Pass / Fail / Accepted deviation) | Apollo owner | Date | Signature |
|---|---|---|---|---|---|
| ED journey + disposition | `AT-ED-01` | | | | |
| ED satellite pharmacy + auto-billing | `AT-ED-02`, `AT-PHARM-01`, `REC-01`–`REC-06` | | | | |
| ED→IPD handoff | `AT-ED-03`, `HF-01`–`HF-05` | | | | |
| OP→diagnostics→pharmacy→billing | `AT-OP-01`, `AT-DIAG-01`, `AT-RCM-01` | | | | |
| Role journeys | `RJ-01`–`RJ-16` | | | | |
| Server-side scoping | `SC-01`–`SC-07` | | | | |
| Realtime | `RT-01`–`RT-05` | | | | |
| Statutory prints/registers | `ST-01`–`ST-06` | | | | |
| Migration / dual-run / cut-over | `MG-01`–`MG-06` | | | | |
| Load / security / DR / residency / accessibility | `NFR-*` | | | | |
| Clinical safety / SOP content | `GAP-02`, `C6` evidence | | | | |
| Finance / TPA reconciliation | `B1`–`B8` evidence | | | | |

**Conditions / open deviations (with owner and due date):**

| # | Condition / deviation | Risk | Owner | Due | Accepted by |
|---|---|---|---|---|---|
| 1 | | | | | |
| 2 | | | | | |

**Signatories:**
- Apollo programme owner: ____________________ Date: __________
- Apollo clinical lead / CMO delegate: ____________________ Date: __________
- Apollo ED process owner: ____________________ Date: __________
- Apollo pharmacy lead: ____________________ Date: __________
- Apollo finance / revenue cycle lead: ____________________ Date: __________
- Apollo IT / security lead: ____________________ Date: __________
- Squamed programme owner: ____________________ Date: __________
- Squamed clinical safety lead: ____________________ Date: __________

**Honest status today:** template only — no sign-off, no executed pilot acceptance test, no Apollo approval.
