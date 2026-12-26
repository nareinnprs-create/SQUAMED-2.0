# Squamed 2.0 - India 2027 Roadmap Wave 7 Delivery Report

**Report ID:** RPT-013  
**Completed:** 2026-12-26 12:38:23 +08:00 (`2026-12-26T12:38:23+08:00`)  
**Hosted:** https://squamed-2.opraiz.com  
**API Worker:** `914a4588-a03c-45f2-85f8-749efad75486`  
**Web Worker:** `3e90ad64-f009-46be-9e7f-df06c537355b`  
**Code Commit:** `9037955` (pushed to `main` with this report)  
**Migrations applied:** V342, V343, V344, V345, V346, V347, V348, V349, V350, V351, V352, V353, V354, V355 (hosted reset V001-V355 clean)  
**Approval:** Full 2027 plan approved 2026-12-26 11:09:47 +08:00; progress log `docs/planning/2027-india-hospital-progress-log-2026-12-26.md`

## 1. Executive summary

Delivered and verified the first parallel build wave after full-plan approval with 14 agents/subagents:

1. Unified HITL Approval Center (V342, `/approvals`)
2. ADT, Bed Board & Discharge (V343, `/admissions`, `/bed-board`, `/discharge`)
3. CPOE, eMAR, BCMA & Critical Result Closed Loop (V344, `/cpoe`)
4. Emergency Depth Operations (V345, `/emergency-ops`)
5. ICU/HDU/Tele-ICU Depth (V346, `/icu-ops`)
6. OT Scheduling, PAC, Recovery, Implants & CSSD Cycles (V347, `/ot-depth`)
7. Specialty Clinics & Chronic Care (V348, `/specialty-ops`)
8. Diagnostics Depth Plus (V349, `/diagnostics-plus`)
9. Pharmacy Clinical & Compounding Depth (V350, `/pharmacy-plus`)
10. Indian Payer, Scheme & Price Operations (V351, `/payer-ops`)
11. Supply Chain Compliance Plus (V352, `/supply-plus`)
12. Facilities & Support Services Plus (V353, `/facilities-ops`)
13. HR Workforce Compliance Plus (V354, `/hr-plus`)
14. Patient & Attendant Experience Plus (V355, `/patient-plus`)
15. Navigation/role/cockpit wiring for all 16 new routes

**Honest status:** waves 7-12 expanded slices are implemented and hosted-verified; waves 13-14 (interop/data/enterprise full closure, AI 2027, configuration/implementation/adoption) and external closure (Apollo SOP/clinical/credentials/UAT/migration/VAPT/DPDP/India hosting) remain pending. Not Apollo-ready.

## 2. Delivered modules

### 2.1 Unified HITL Approval Center - V342
- Schema `hitlops`: approval_request, approval_step, approval_rule, approval_delegation, approval_action_log.
- API `/api/v1/hitl`: requests list/create, approve/reject/escalate/delegate, rules, delegations, audit, summary; events `hitlops.request_created`, `hitlops.request_decided`, `hitlops.request_escalated`.
- Frontend `/approvals`: Inbox, Rules, Delegations, Audit, summary cards, approve/reject/escalate actions.
- Frontend tests 2/2.

### 2.2 ADT, Bed Board & Discharge - V343
- Schema `adtops`: adt_admission, bed_reservation, transfer_request, discharge_plan, discharge_summary, tto_item, birth_death_record.
- API `/api/v1/adt-ops`: admissions, bed board, reservations, transfers, discharge plans/summaries/finalize, TTO items, birth/death records, summary; events `adtops.admission_created`, `adtops.transfer_completed`, `adtops.discharge_finalized`, `adtops.birth_death_recorded`.
- Frontend `/admissions`, `/bed-board`, `/discharge`.
- Frontend tests 6/6 across 3 routes.

### 2.3 CPOE, eMAR, BCMA & Critical Results - V344
- Schema `cpoeops`: order_set, order_set_item, cpoe_order, emar_administration, bcma_scan, critical_result_ack.
- API `/api/v1/cpoe-ops`: order sets/items, orders/status, eMAR/status, BCMA scan (MATCH/MISMATCH + barcode verified), critical results/acknowledge/escalate, summary; events `cpoeops.order_created`, `cpoeops.med_administered`, `cpoeops.critical_result_escalated`.
- Frontend `/cpoe`: Order sets, Orders, eMAR, BCMA, Critical results.
- Frontend tests 3/3.

### 2.4 Emergency Depth Operations - V345
- Schema `emergencyops`: ems_dispatch, mass_casualty_activation, ed_observation, crash_cart_check, ed_triage_record, ed_disposition.
- API `/api/v1/emergency-ops`: EMS dispatch/status, mass casualty/status, observation/status, crash cart checks, triage/status, dispositions/status, summary; events `emergencyops.ems_dispatched`, `emergencyops.mass_casualty_activated`, `emergencyops.crash_cart_failed`, `emergencyops.disposition_completed`.
- Frontend `/emergency-ops`: EMS, Mass casualty, Observation, Crash carts, Triage, Dispositions.
- Frontend tests 3/3.

### 2.5 ICU/HDU/Tele-ICU Depth - V346
- Schema `icuops`: hdu_flow_sheet, vent_weaning, infusion_pump, news_mews_score, code_blue_event, tele_icu_consult, device_telemetry.
- API `/api/v1/icu-ops`: flowsheets/status, vent-weaning/status, infusions/status, NEWS-MEWS auto-escalation at score >= 5, code blue/status, tele-ICU/status, devices/status, summary; events `icuops.news_escalated`, `icuops.code_blue_called`, `icuops.teleicu_requested`.
- Frontend `/icu-ops`: Flowsheets, Ventilation, Infusions, NEWS-MEWS, Code blue, Tele-ICU, Devices.
- Frontend tests 3/3.

### 2.6 OT Depth - V347
- Schema `otdepthops`: ot_schedule, pac_assessment, who_checklist, anesthesia_record, pacu_record, implant_trace, cssd_instrument_cycle.
- API `/api/v1/ot-depth`: schedules/status, PAC/status, WHO checklists/status (SIGNED requires sign-in/time-out/sign-out), anesthesia/status, PACU/status, implants/status, CSSD cycles/status, summary; events `otdepthops.schedule_created`, `otdepthops.checklist_signed`, `otdepthops.implant_implanted`, `otdepthops.cssd_cycle_completed`.
- Frontend `/ot-depth`: Scheduling, PAC, WHO checklist, Anesthesia, PACU, Implants, CSSD cycles.
- Frontend tests 3/3.

### 2.7 Specialty Clinics & Chronic Care - V348
- Schema `specialtyops`: specialty_clinic (20 seeded Indian specialty clinics), specialty_referral, specialty_protocol, specialty_visit, chronic_care_plan, registry_entry.
- API `/api/v1/specialty-ops`: clinics, referrals/status, protocols/status, visits, care plans/status, registry/status, summary; events `specialtyops.referral_accepted`, `specialtyops.protocol_activated`, `specialtyops.care_plan_created`.
- Frontend `/specialty-ops`: Clinics, Referrals, Protocols, Visits, Care plans, Registries.
- Frontend tests 3/3.

### 2.8 Diagnostics Depth Plus - V349
- Schema `diagnosticsplus`: histopath_case, micro_culture, molecular_test, phlebotomy_round, teleradiology_case, radiation_dose_record, contrast_consent, dicom_study_link.
- API `/api/v1/diagnostics-plus`: histopath, micro, molecular, phlebotomy, teleradiology, radiation dose, contrast consent, DICOM links, summary; events `diagnosticsplus.histopath_reported`, `diagnosticsplus.critical_micro_positive`, `diagnosticsplus.teleradiology_reported`, `diagnosticsplus.contrast_consented`.
- Frontend `/diagnostics-plus`: Histopath, Microbiology, Molecular, Phlebotomy, Teleradiology, Radiation dose, Contrast consent, DICOM.
- Frontend tests 3/3.

### 2.9 Pharmacy Clinical & Compounding - V350
- Schema `pharmacyplus`: compounding_order, unit_dose_cart, ndps_register, schedule_h_register, clinical_med_rec, drug_interaction_check, pharmacy_return.
- API `/api/v1/pharmacy-plus`: compounding, unit-dose, NDPS register (witness required for verify), Schedule H register, medication reconciliation, drug interactions (override reason required), returns, summary; events `pharmacyplus.compounding_checked`, `pharmacyplus.ndps_recorded`, `pharmacyplus.interaction_overridden`, `pharmacyplus.return_credited`.
- Frontend `/pharmacy-plus`: Compounding, Unit-dose, NDPS, Schedule H, Med rec, Interactions, Returns.
- Frontend tests 2/2.

### 2.10 Indian Payer, Scheme & Price Operations - V351
- Schema `payerops`: payer_scheme (9 seeded: PM-JAY, state, CGHS, ESIC, ECHS, railways, defence, corporate, TPA, international), scheme_package, preauth_request, claim_submission, denial_record, settlement_record, price_estimate.
- API `/api/v1/payer-ops`: schemes, packages (ceiling check `PAYEROPS_CEILING_EXCEEDED`), preauths/status, claims/status, denials/status, settlements/status, price estimates/status, summary; events `payerops.preauth_submitted`, `payerops.claim_submitted`, `payerops.claim_settled`, `payerops.denial_resolved`.
- Frontend `/payer-ops`: Schemes, Packages, Preauth, Claims, Denials, Settlements, Price estimates.
- Frontend tests 2/2.

### 2.11 Supply Chain Compliance Plus - V352
- Schema `supplyplus`: vendor_qualification, tender_record, rate_contract, grn_record, purchase_return, cold_chain_log, implant_consignment, itc_reconciliation.
- API `/api/v1/supply-plus`: vendors (GSTIN/drug licence required to verify), tenders, rate contracts, GRNs, returns, cold chain (action required on RESOLVED excursion), consignments, ITC reconciliation, summary; events `supplyplus.vendor_verified`, `supplyplus.grn_verified`, `supplyplus.cold_chain_excursion`, `supplyplus.itc_reconciled`.
- Frontend `/supply-plus`: Vendors, Tenders, Rate contracts, GRNs, Returns, Cold chain, Consignments, ITC.
- Frontend tests 3/3.

### 2.12 Facilities & Support Services Plus - V353
- Schema `facilitiesops`: laundry_batch, engineering_work_order, medical_gas_check, fire_safety_drill, gate_pass, helpdesk_ticket, call_centre_log.
- API `/api/v1/facilities-ops`: laundry, engineering, medical gas (LOW/LEAK alert event), fire drills, gate passes, helpdesk, call centre, summary; events `facilitiesops.gas_alert`, `facilitiesops.work_order_resolved`, `facilitiesops.fire_drill_completed`.
- Frontend `/facilities-ops`: Laundry, Engineering, Medical gas, Fire safety, Gate passes, Helpdesk, Call centre.
- Frontend tests 2/2.

### 2.13 HR Workforce Compliance Plus - V354
- Schema `hrplus`: duty_roster, duty_hours_log, credentialing_record, training_record, employee_health_record, biometric_attendance, payroll_run.
- API `/api/v1/hr-plus`: roster, duty hours (>12h forces FLAGGED + event), credentialing/verify, training, employee health, biometric, payroll runs (approval requires approvedBy), summary; events `hrplus.duty_hours_flagged`, `hrplus.roster_published`, `hrplus.credential_verified`, `hrplus.payroll_approved`.
- Frontend `/hr-plus`: Roster, Duty hours, Credentialing, Training, Employee health, Biometric, Payroll runs.
- Frontend tests 3/3.

### 2.14 Patient & Attendant Experience Plus - V355
- Schema `patientplus`: attendant_pass, international_desk_case, price_transparency_item, queue_wait_communication, patient_education_item, home_care_request.
- API `/api/v1/patient-plus`: attendant passes, international desk, price transparency, queue wait, education, home care, summary; events `patientplus.pass_issued`, `patientplus.international_case_opened`, `patientplus.home_care_requested`.
- Frontend `/patient-plus`: Attendant passes, International desk, Price transparency, Queue wait, Education, Home care.
- Frontend tests 2/2.

### 2.15 Navigation / role / cockpit wiring
- Added `approvals`, `admissions`, `bed-board`, `discharge`, `cpoe`, `emergency-ops`, `icu-ops`, `ot-depth`, `specialty-ops`, `diagnostics-plus`, `pharmacy-plus`, `payer-ops`, `supply-plus`, `facilities-ops`, `hr-plus`, `patient-plus` to `nav-items.ts`, `nav-entitlements.ts`, `role-cockpits.ts`, and `WorkspaceCockpitService.kt`.

## 3. Verification evidence

| Check | Result |
|---|---|
| Backend `ktlintFormat` + `compileKotlin` + `bootJar` | **BUILD SUCCESSFUL** |
| Local fresh-DB startup (V001-V355) | **Started SquamedApplicationKt** (after V348 fix) |
| Web `npx tsc --noEmit` | **exit 0** |
| Web full test suite | **370/370 PASS** (105 files) |
| Hosted wave 7 E2E (`scripts/verify-india-2027-wave7.mjs`) | **196/196 PASS** |
| Hosted targeted UI (`scripts/verify-india-2027-ui.mjs`) | **52/52 PASS** — all wave 1-7 pages/tabs, zero failed API/page/console errors |
| Hosted reset | V001-V355 clean, demo ready (admin + demo doctor login, 3 hospitals) |
| Final clean hosted state | 100 first-page patients, 0 probes, 12 dialysis, 8 oncology, 265 visits, 28 payers, 121 packages, 100 drugs/charges, worklists 200 |
| Permission scoping | viewer denied HITL write and payer write (401/403) |

## 4. Issues found and fixed during delivery

1. **Backend compile:** ADT event publishing passed nullable `saved.id` (`UUID?`) to `publishEvent(UUID)` — changed to `saved.id!!` for 4 events.
2. **Backend compile + Flyway:** `SpecialtyProtocol.version` collided with `BaseEntity.version` and created a duplicate `version` column in `specialty_protocol` — renamed DB column to `protocol_version` and entity property to `protocolVersion`.
3. **Web tsc:** unused constants/imports in `facilities-ops` and `supply-plus` workspaces — removed.
4. **Hosted startup timeout:** Flyway V348 failed with `column "version" specified more than once`; fixed and verified by local fresh-DB boot before redeploy.
5. **E2E script contract fixes:** actor UUIDs must be real `identity.user` IDs (FK constraints); BCMA scan returns 201; HITL approve endpoint is POST (not PATCH).
6. **HITL approve 500 in E2E:** caused by PATCH against POST route; verified POST returns 200 APPROVED.

## 5. Residual gaps / pending next waves

- **Wave 13 pending:** full FHIR/HL7/DICOM/IHE/SNOMED/LOINC/ICD/NAMASTE interop; ABDM/NHCX/eSanjeevani/IRP/GSP/DLT/WhatsApp/payment live adapters; LIS/PACS/RIS/ERP/device/biometric live; integration hub DLQ/replay; data lakehouse/marts/population health/research/EMPI/data quality; enterprise shared services/SSO/SCIM/MFA/PAM/release drift/benchmarking; security zero-trust/SIEM/SOC/WAF/DDoS/immutable backup/India-region HA/DR/VAPT/red team/chaos/incident response/WORM/key custody.
- **Wave 14 pending:** AI 2027 ambient Indian-language documentation, doctor copilot citations, nursing handover summary, ED triage/sepsis prediction, claim/coding/prior-auth drafting, discharge/referral letters, forecasting, imaging AI orchestration, patient engagement agents, trial matching, PHI redaction/consent routing, on-prem/edge/Indian cloud deployment, agentic workflow runner; no-code workflow/form/rule/print designer; SOP mapping toolkit; training/simulation/super-user certification; cutover/go-live command centre/hypercare; in-app guidance; support/SLA ticketing/release notes; marketplace extensions; benchmarking/ROI; pricing/pilot success.
- **Remaining depth inside delivered modules:** full specialty clinic pages for every specialty, DICOM viewer, actual payment/WhatsApp/IVR integrations, live LIS/PACS, statutory print templates for every register, full NABH evidence packs, complete blood bank/dialysis/oncology/transplant subpages not yet covered by V342-V355.
- **External closure blocked:** Apollo SOP/clinical sign-off, live credentials/certification, India-region hosting/DR, independent VAPT/DPDP audit, Apollo legacy migration/dual-run, training/UAT, reference site outcomes.
- **No Apollo-ready claim.**

## 6. Artifacts

- Progress log: `docs/planning/2027-india-hospital-progress-log-2026-12-26.md`
- E2E script: `scripts/verify-india-2027-wave7.mjs`
- UI sweep: `scripts/verify-india-2027-ui.mjs`
- Migrations: `backend/squamed-core/src/main/resources/db/migration/V342...V355*.sql`
- Backend packages: `hitlops`, `adtops`, `cpoeops`, `emergencyops`, `icuops`, `otdepthops`, `specialtyops`, `diagnosticsplus`, `pharmacyplus`, `payerops`, `supplyplus`, `facilitiesops`, `hrplus`, `patientplus`
- Frontend routes: `apps/web/src/app/(app)/{approvals,admissions,bed-board,discharge,cpoe,emergency-ops,icu-ops,ot-depth,specialty-ops,diagnostics-plus,pharmacy-plus,payer-ops,supply-plus,facilities-ops,hr-plus,patient-plus}`
