# Traceability matrix — approved IDs to implementation and evidence

**Purpose:** answer “where is this approved requirement implemented, what proves it, and what is its honest status?” for every ID in the approved Phase 0 families.

**Status legend:** `Implemented` = committed code/schema exists with cited artifact; does not mean Apollo-ready. `In progress` = partial, uncommitted, or missing acceptance elements. `Planned` = design only / not built. `External dependency` = blocked on Apollo SOP, licence, credential, or third-party action.

**Evidence caveat:** scripts/reports cited below are repository artifacts. This Phase 0 task did not re-run them. Uncommitted files (`V304`, `V305`, satellite-stock package, handoff package, `role-cockpits.ts`, `WorkspaceCockpitService`, `RealtimeEventFilter`, `verify-satellite-stock.mjs`, `verify-role-scoping.mjs`) are **In progress** and must not be reported as delivered until committed, reviewed, and verified.

**ID interpretation:** the approved ID labels below are the working expansion used in this pack. If the programme owner’s label wording differs, update the wording without changing the evidence links.

## W0 — Phase 0 work products and approvals

| ID | Requirement | Implementation / evidence | Status |
|---|---|---|---|
| W0-1 | Approved baseline, gap register, change control | `README.md`, `gap-register.md` (this folder); baseline references `reports/REALTIME-PLAN.md`, `indiatransform.md`, `reports/BASELINE-AUDIT.md` | In progress (draft for approval) |
| W0-2 | Role, department and satellite-stock matrix | `role-department-matrix.md`; sources `docs/demo-accounts.json`, `V1`/`V286` role seeds, `V304` (untracked), `role-cockpits.ts` (untracked) | In progress |
| W0-3 | Flow maps with acceptance tests | `flow-maps.md`; anchors `proof-demo.mjs`, `verify-h2-*.mjs`, `V266`–`V300` | In progress |
| W0-4 | Architecture decisions D-01…D-08 | `architecture-decisions.md` | In progress |
| W0-5 | Traceability matrix with honest status | `traceability-matrix.md` (this file) | In progress |
| W0-6 | Pilot acceptance tests, Apollo UAT template, risk register | `pilot-acceptance-tests.md`, `risk-register.md`; no signed Apollo UAT exists | In progress (unsigned) |

## A — Architecture, access, scoping, state, billing/stock, realtime, handoff, integration boundaries

| ID | Requirement | Implementation / evidence | Status |
|---|---|---|---|
| A1 | Modular monolith with clear module ownership | `backend/squamed-core/src/main/kotlin/com/squamed/core/*` (~150 controllers); module packages for patient, encounter, emergency, ipd, nursing, icu, surgery, pharmacy, billing, etc. | Implemented (boundaries uneven; no Apollo ownership map) |
| A2 | Encounter-centric clinical/financial spine | `EncounterController` (`/api/v1/encounters`), `AdmissionController` (`/api/v1/admissions`), `EmergencyController`, linked-order fixes in `indiatransform.md` session 17; not every specialty action requires encounter | In progress |
| A3 | Identity, RBAC, tenant pinning | `identity/security/JwtService.kt`, `SquamedPermissionEvaluator.kt`, `PermissionAspect.kt`, `@RequiresPermission`; `TenantResolver` / `requireSameHospital`; `V1`, `V291`, `V301`–`V303` | Implemented (permission + hospital; see A4) |
| A4 | Default-deny department/location/role scope | `identity.user_role` has `department_id`/`scope`, but `UserAccessService.kt` returns roles + permissions only; `SatelliteStockService` and `HandoffService` check permission + hospital only; UI cockpits uncommitted | In progress |
| A5 | Shared main pharmacy + satellite stock | Untracked `V304__satellite_stock_locations.sql`, `StockLocation.kt`, `SatelliteStockController.kt` (`/api/v1/pharmacy/satellite/*`), `SatelliteStockService.kt`, `SatelliteStockPanel.tsx`; committed baseline `V275` ward/bin fields | In progress (uncommitted, unverified) |
| A6 | Location stock ledger, FEFO, billing link | Committed `pharmacy` stock/ledger/trigger (`V275`, `PharmacyService`, `BillingLinkService`, `OpdSaleController`); untracked `SatelliteStockService` posts charges and credit notes; location-scope missing | In progress |
| A7 | Role cockpits, worklists, handoff inbox UX | `WorklistController` (`/api/v1/worklists`); untracked `role-cockpits.ts` (includes `handoffs` for DOCTOR, NURSE, PHARMACIST, BILLING, FRONT_OFFICE, LAB, RADIOLOGY, VIEWER, DEPARTMENT_ADMIN, CMO, COO), `WorkspaceController` (`/api/v1/workspace/cockpit`), `WorkspaceCockpitService.kt` (backend module catalog still lacks `handoffs`; TPA/MRD/OT_TECHNICIAN cockpits lack it despite V305 grants) | In progress |
| A8 | Explicit guarded state machines | Guards in emergency/trauma/surgery/anaesthesia/lab/discharge (`EmergencyController`, `SurgeryController`, `AnaesthesiaController`, `LabController`, `AdmissionController`); some flows still ad-hoc status edits | In progress |
| A9 | Cross-department handoff platform | Untracked `V305__cross_department_handoffs.sql`, `handoff/` package, `HandoffController` (`/api/v1/handoffs`), `HandoffService`, `scripts/verify-handoffs.mjs`; untracked `EmergencyService` change creates ED→IPD handoff on admission; no department-scoped accept, no SLA escalation | In progress (uncommitted, unverified) |
| A10 | Event-driven realtime with scoped delivery | `events/DomainEventPublisher.kt`, `EventDispatcher.kt`, `OutboxClaimer.kt`, `EventCatalog.kt`, `RealtimeEventBridge.kt`, `RealtimeGateway.kt`, `RealtimeWebSocketHandler.kt`; untracked `RealtimeEventFilter.kt` + `RealtimeEventFilterTest.kt` | In progress |
| A11 | Shared masters and location masters | `MasterDataController`, `HospitalConfigController`, `V297__india_master_catalogs.sql`; `pharmacy.stock_location` only in untracked V304; frontend role cockpit duplicates the location list and backend `WorkspaceCockpitService` still returns a shorter set | In progress |
| A12 | Integration boundaries and external adapters | `integrationhub`, `interop`, `abdm`, `nhcx`, `telemedicine`, `insurance` controllers; `docs/operations/india-integrations.md`; live credentials absent/sandboxed | In progress |

## B — Revenue cycle, billing, TPA, reconciliation, refunds, reporting

| ID | Requirement | Implementation / evidence | Status |
|---|---|---|---|
| B1 | Billable action → traceable charge capture | `BillingController` (`/api/v1/billing/charges`), `BillingLinkService`, `billing.chargeable_performed`; not every clinical/stock action posts a charge | In progress |
| B2 | Invoice, payment, refund, cashier controls | `BillingController`, `CreditController`, `PrintController`, `V273__billing_payout_cashier_credit_print.sql`; role write matrix in `scripts/verify-role-writes.mjs` (reported 36/36, not re-run) | Implemented (controls; Apollo SOP mapping pending) |
| B3 | Tariff, package, scheme, GST, e-invoice | `V272`, `V273`, `V297`; `EInvoiceServiceTest.kt`; `docs/operations/india-currency.md`; IRP/GSP live credentials absent | In progress |
| B4 | TPA/insurance preauth → claim → denial → settlement | `InsuranceController`, `InsuranceRcmController`, `RcmController`, `V272`, `V301` (TPA read grants); `scripts/verify-h2-denial.mjs`; payer files/eligibility/settlement external (`REMAINING.md` R-10–R-12) | In progress |
| B5 | Admission RCM: deposits, credit, estimate, final bill | `AdmissionRcmController`, `V268__admission_rcm_core.sql`, `V269__admission_discharge_claim_workflow.sql`; `verify-h2-flow-de.mjs`; Apollo tariff/package validation absent | Implemented (needs Apollo validation) |
| B6 | ED/satellite pharmacy auto-billing | Untracked `SatelliteStockService.dispense` posts charge/invoice linked to dispensation; `scripts/verify-satellite-stock.mjs` untracked; ED services auto-billing not complete | In progress |
| B7 | Daily stock/billing/cash reconciliation | Cashier handover/close in `V273`; stock ledger trigger; `docs/runbooks/billing-parallel-run.md`; no executed daily stock↔billing↔cash reconciliation report | Planned |
| B8 | Finance/GL/AP/AR/TDS/payout/exports | `FinanceController`, `GroupFinanceController`, `V273`, `V274__finance_fy_reporting_adapters_submissions.sql`; `REMAINING.md` notes Tally/Zoho/SAP adapters and external statements | In progress |

## E — Emergency and ED satellite pharmacy, auto-billing, ED→IPD, MLC/EMS/trauma

| ID | Requirement | Implementation / evidence | Status |
|---|---|---|---|
| E1 | ED registration, arrival, queue, ESI triage | `EmergencyController` (`/api/v1/emergency/...`), `V33`, `V270`, `V271`; `reports/wired-audit.md` §7 | Implemented |
| E2 | ED MLC, brought-dead/DOA, police/FIR, age estimation | `EmergencyIndiaController`, `V270__emergency_india_workflows.sql`, `V271`; `verify-h2-statutory.mjs` (reported) | Implemented |
| E3 | ED protocols, order sets, stock alerts, equipment checks | `V270`, `V271` (7 protocols + order sets); `EmergencyIndiaController` | Implemented |
| E4 | EMS ambulance/EMT/dispatch/handover | `V270`, `EmergencyIndiaController`; `V299` seed data | Implemented |
| E5 | Trauma/mass casualty, bed/OT/blood/billing activation | `V270` trauma registry fields, `EmergencyDepthController`, `V271`; events `ops.trauma_team_activated`, `ops.mass_casualty_declared`; full activation worklist needs UAT | In progress |
| E6 | ED satellite pharmacy under MAIN | Untracked `V304` (`EMERGENCY` parent `MAIN`), `SatelliteStockController`, `SatelliteStockService`, `SatelliteStockPanel` (default `EMERGENCY`), `verify-satellite-stock.mjs` | In progress (uncommitted) |
| E7 | ED satellite dispense/return + auto-billing | Untracked `SatelliteStockService.dispense` posts `BillingLinkService.postCharge`; return calls `BillingService.issueCreditNote` (credit failure swallowed, noted shortcut); `verify-satellite-stock.mjs` untracked | In progress (uncommitted, unverified) |
| E8 | ED→IPD admission + handoff acceptance | ED admission creates IPD admission (`indiatransform.md` H1.12; `EmergencyController`); untracked `EmergencyService` change creates ED→IPD handoff task on admitted disposition; untracked `V305` handoff API and `verify-handoffs.mjs`; no department-scoped accept | In progress |
| E9 | ED cashless/deposit waiver and encounter closure | `V270` cashless/deposit waiver; `ops.ed_encounter_closed`; ED auto-billing and closure reconciliation incomplete | In progress |

## F — End-to-end flow closures and closed-loop handoffs

| ID | Requirement | Implementation / evidence | Status |
|---|---|---|---|
| F1 | OP→diagnostics→pharmacy→billing corridor | `ReceptionController`, `EncounterController`, `LabController`, `RadiologyController`, `PharmacyController`, `BillingController`; `proof-demo.mjs`, `verify-h2-flow-de.mjs`, `verify-audit-fixes.mjs`; Apollo SOP mapping absent | Implemented (demo corridor; pilot acceptance not run) |
| F2 | IPD/ADT/nursing closed loop | `AdmissionController`, `BedController`, `NursingController`, `V29`, `V30`, `V268`, `V269`; `demo-04.09-chunk4-exit.ps1`; handoff inbox missing | Implemented (core; handoff/stock linkage in progress) |
| F3 | OT/CSSD closed loop | `SurgeryController`, `AnaesthesiaController`, `OpsController`, `V35`–`V38`, `V277`; `demo-04.09-chunk4-exit.ps1`; CSSD handoff grant absent | Implemented (core; handoff and OT stock in progress) |
| F4 | ICU + L&D/NICU + dialysis/oncology day-care/cath lab | `IcuController`, `MaternityController`, `DialysisController`, `OncologyController`, `V31`, `V299`, `V300`; cath lab workflow absent; satellite stock untracked | In progress (cath lab Planned) |
| F5 | Diagnostics closed loop (lab + radiology + critical results) | `LabController`, `RadiologyController`, `LabAnalyzerController`, `V278`–`V280`; `CriticalResultEscalationJob`; `verify-h2-escalation.mjs`; external analyzer/PACS interfaces pending | Implemented (internal loop; external interfaces external dependency) |

## H — Cross-department handoff platform

| ID | Requirement | Implementation / evidence | Status |
|---|---|---|---|
| H1 | ED→IPD handoff with target acceptance | ED admission exists; untracked `EmergencyService` creates handoff on admission; untracked `V305` + `HandoffController`/`HandoffService` + `scripts/verify-handoffs.mjs`; no department-scoped accept; no seeded ED roles | In progress |
| H2 | OP→diagnostics/pharmacy handoff | Consult linked orders and prescription dispense exist (`indiatransform.md` session 17; `proof-demo.mjs`); no handoff task integration | In progress |
| H3 | Ward/OT→ICU/ward handoff | Surgery post-op destination and ICU admission/transfer exist (`SurgeryController`, `AdmissionController`); handoff task not wired; no seeded ICU role | In progress |
| H4 | Discharge→MRD/statutory handoff | Discharge checklist `V269`; `MRD_OFFICER` seeded `V286`; `StatutoryController`, `V283`, `V285`; no MRD handoff task/closure | In progress |

## R — Realtime/event delivery and resilience

| ID | Requirement | Implementation / evidence | Status |
|---|---|---|---|
| R1 | Transactional outbox + dispatcher + Redis/Kafka relay | `EventDispatcher.kt`, `OutboxClaimer.kt`, `EventEntities.kt`, `RealtimeEventBridge.kt`; `reports/REALTIME-PLAN.md` W1.1–W1.2; Kafka optional | Implemented |
| R2 | WebSocket auth, hospital scope, reconnect/heartbeat | `RealtimeWebSocketHandler.kt`, `RealtimeSessionRegistry.kt`, `RealtimeGateway.kt`; client reconnect/heartbeat per `REALTIME-PLAN.md` W1.3–W1.4 | Implemented |
| R3 | Topic/location/permission subscription filtering | Untracked `RealtimeEventFilter.kt`, `RealtimeEventFilterTest.kt` (6 tests); handler subscribe; null subscription still allows hospital-wide legacy delivery | In progress |
| R4 | Event catalog coverage, cursor replay/DLQ, latency/clock-skew proof | `EventCatalog.kt`, `EventCursorService.kt`, `EventOpsService.kt`, `EventAdminController`; catalog lacks satellite/handoff events; clock-skew noted in `indiatransform.md` session 28; Apollo latency target unmeasured | In progress |

## C — Compliance, statutory, consent, DPDP, drug regulatory, clinical safety, audit

| ID | Requirement | Implementation / evidence | Status |
|---|---|---|---|
| C1 | MLC and statutory registers/prints | `StatutoryController`, `StatutoryComplianceController`, `StatutoryExtraController`, `V283__statutory_compliance_depth.sql`, `V285`; `verify-h2-statutory.mjs`; Apollo/legal formats unconfirmed | Implemented (code; Apollo legal sign-off pending) |
| C2 | DPDP consent, rights, retention, breach | `DpdpController`, `DpdpPortalController`, `DpdpWorkflowController`, `V255`, `V284__dpdp_abdm_operations.sql`; DPDP runbook/breach drill for Apollo not executed | Implemented (code; Apollo validation pending) |
| C3 | ABDM/NHCX/eSanjeevani/IRP/GSP external exchange | `AbdmController`, `NhcxController`, `EsanjeevaniController`, `TelemedicineController`, `FhirOutboundController`; `docs/operations/india-integrations.md`; sandbox/mock only, live credentials absent | In progress |
| C4 | NABH/QMS incidents, CAPA, audits, indicators | `QmsController`, `QmsDepthController`, `NabhDigitalController`, `V255`; `QmsWorkflowTest.kt`; Apollo NABH evidence pack not signed | Implemented (code) |
| C5 | Drug regulatory Schedule H/H1/X, NDPS, licences, recalls | `V275__india_pharmacy_regulatory_opd.sql`, `PharmacyComplianceController`, `V283`; `docs/runbooks/lab-parallel-run.md`; Apollo licence/NDPS confirmation absent | Implemented (code; external confirmation) |
| C6 | Clinical safety, CPOE, med-safety, eMAR/BCMA, critical results | `ClinicalSafetyController`, `MedSafetyController`, `IndiaClinicalController`, `NursingController`, `CriticalResultEscalationJob`, `V245`, `V281`; `IndiaDrugRulesTest.kt`; Apollo clinical sign-off absent | Implemented (code; Apollo content/sign-off pending) |
| C7 | Audit trail, hash chain, WORM, access audit | `AuditController`, `AuditChainBatcher` (per `wired-audit.md`), `V293__security_assurance_data_jobs.sql`, `docs/operations/security-assurance.md`; WORM object-lock retention reported partial in `indiatransform.md` | In progress |
| C8 | Consent, statutory/patient prints, local language, records | `V285__consent_regional_statutory_print.sql`, `PatientDocsController`, `PortalDocsController`, `apps/web/.../print/...`, `V290__localization_a11y_notifications.sql`; some deep strings fall back to English | Implemented (code; local language review pending) |

## Q — Quality, migration/dual-run, load, security, DR/accessibility/UAT

| ID | Requirement | Implementation / evidence | Status |
|---|---|---|---|
| Q1 | Data migration and dual-run controls | `MigrationController` (`/api/v1/migration`), `OnboardingController` (`/api/v1/onboarding`), `MigrationService`, `OnboardingImportService`, `V263__onboarding_golive.sql`; `docs/runbooks/billing-parallel-run.md`, `lab-parallel-run.md`, `ward-rollout.md`; no Apollo source mapping/dry-run/dual-run evidence | Planned |
| Q2 | Load, soak, performance evidence | `scripts/load-test.mjs` (50 seats reported in `REALTIME-PLAN.md`: 0 errors, p95 713 ms); `scripts/drill-06.09-10k-replay.mjs`; no Apollo topology soak/load evidence | In progress |
| Q3 | Security, VAPT, tenant isolation | `scripts/security-*.ps1`, `scripts/verify-tenant-isolation.mjs`, `docs/operations/vapt-scope-checklist.md`, `V293`; no formal third-party VAPT executed | In progress |
| Q4 | Backup, DR, India hosting/residency | `docs/runbooks/dr-drill.md`, `scripts/backup-drill-00.17.ps1`, `docs/operations/india-residency.md`, `V292`; hosted demo is APAC (Incheon), RPO 5 min snapshot, no PITR, no India region | In progress |
| Q5 | Pilot acceptance, Apollo UAT, accessibility | `pilot-acceptance-tests.md` (this folder); existing axe/accessibility tests in web package; no Apollo pilot execution or signed UAT | Planned |

## Cross-reference summary

| Family | Total | Implemented | In progress | Planned | External dependency |
|---|---:|---:|---:|---:|---:|
| W0 | 6 | 0 | 6 | 0 | 0 |
| A | 12 | 2 | 10 | 0 | 0 |
| B | 8 | 2 | 5 | 1 | 0 |
| E | 9 | 4 | 5 | 0 | 0 |
| F | 5 | 4 | 1 | 0 | 0 |
| H | 4 | 0 | 4 | 0 | 0 |
| R | 4 | 2 | 2 | 0 | 0 |
| C | 8 | 6 | 2 | 0 | 0 |
| Q | 5 | 0 | 3 | 2 | 0 |

*External blockers are recorded in the evidence cells (e.g. ABDM/payer/IRP/VAPT/India-region credentials); the status stays In progress because internal work remains before an external sign-off can close it.*

## Final implementation update (post-build verification)

- **Committed/deployed slice:** V304 satellite stock, V305 handoffs, V306 viewer scope tightening, V307 viewer ward read; API Worker `723b04bf`, web `815b21f4`.
- **Verified evidence:** `node scripts/verify-satellite-stock.mjs` **13/13**; `node scripts/verify-handoffs.mjs` **14/14**; `node scripts/verify-role-scoping.mjs` **12/12**; web `npm run test -w @squamed/web` **266/266**; backend `ktlintCheck bootJar` green; `RealtimeEventFilterTest` 6/6 and `WorkspaceCockpitServiceTest` 5/5; hosted reset V001-V307 probe-free; `/api/v1/workspace/cockpit` 200 for viewer/doctor/pharmacist/sysadmin; final interaction sweeps PASS (viewer 21 pages, admin 44 pages, sysadmin 55 pages, TPA 5 pages).
- **Status changes:** W0-1..W0-5 artifacts complete (W0-6 UAT unsigned); A5/A6/A7/A9/A10 code + evidence landed; B6, E6, E7, E8, H1, R2/R3 landed; viewer scope tightened server-side (V306/V307); GAP-04/GAP-05/GAP-06 internal code slice landed. H2-H4 integration, Q1-Q5 Apollo validation/migration/UAT and external integrations remain in progress/planned/external.
- **Not Apollo-ready:** the above proves the implemented slice only; Apollo SOP mapping, clinical safety sign-off, live credentials/certification, India-region hosting, migration/dual-run and signed Apollo pilot UAT are still required.

**No ID is Apollo-ready.** `Implemented` only means code/evidence exists in the repository; none of the P0 gaps in `gap-register.md` are closed until pilot acceptance evidence and Apollo UAT sign-off exist.
