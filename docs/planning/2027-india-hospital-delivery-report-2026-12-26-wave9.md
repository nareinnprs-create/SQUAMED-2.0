# Squamed 2.0 - India 2027 Roadmap Wave 9 Delivery Report

**Report ID:** RPT-015  
**Completed:** 2026-12-26 21:44:42 +08:00 (`2026-12-26T21:44:42+08:00`)  
**Hosted:** https://squamed-2.opraiz.com  
**API Worker:** `e50cb01e-c6f9-44bd-acf1-50b2083098c6`  
**Web Worker:** `17d8e451-a73b-4888-a918-b3bd74d20c7a`  
**Code Commit:** `cdbfaeb` (pushed to `main` with this report)  
**Migrations applied:** V356-V382 (hosted reset V001-V382 clean; wave 8 V356-V368 and wave 9 V369-V382 both deployed and verified)  
**Approval:** Full gap plan approved 2026-12-26; progress log `docs/planning/2027-india-hospital-progress-log-2026-12-26.md`

## 1. Executive summary

Delivered and hosted-verified the wave 9 depth set with 14 parallel agents, and simultaneously deployed/verified the previously built wave 8 modules that had been blocked by Docker/WSL:

**Wave 8 (V356-V368) now hosted-verified:** terminology/FHIR registry, adapter hub/DLQ, data platform plus, enterprise plus, security/resilience plus, AI 2027 clinical, AI deployment/agentic workflows, config/implementation/adoption studio, compliance/NABH/regulatory/vigilance, blood bank plus, maternal/child India depth, national programs plus, oncology/transplant/cath lab plus.

**Wave 9 (V369-V382) delivered and hosted-verified:**
1. Clinical Chart & Patient 360 Depth (V369, `/clinical-chart`)
2. Clinical Pathways, Order Sets & Safety Case (V370, `/clinical-pathways`)
3. Specialty Clinics Depth (V371, `/specialty-clinics`)
4. Consent Center & Evidence Capture (V372, `/consent-center`)
5. India Emergency Protocol Workflows (V373, `/emergency-protocols`)
6. Nursing Plus - Shift Census, Tasks & Acuity (V374, `/nursing-plus`)
7. Dialysis Plus - PMNDP, Reuse, Water, Isolation, PD (V375, `/dialysis-plus`)
8. Paediatrics Plus - PICU, IMNCI, SAM/MAM, UIP, Growth (V376, `/paediatrics-plus`)
9. RCM Depth - Estimates, Cashier, Refunds, GST/e-Invoice, Payouts, Cost (V377, `/rcm-depth`)
10. Finance Depth - GL, AP, AR, Budget, Assets, Bank Recon, MIS (V378, `/finance-depth`)
11. HR Payroll, Biometric, Credentialing & Recruitment (V379, `/hr-payroll`)
12. Patient Engagement Plus - ABHA, WhatsApp/IVR, UPI, Gate Scan, Education (V380, `/patient-engagement-plus`)
13. Staff Experience Plus - Role Cockpits, Training, Support, Saved Views (V381, `/staff-experience`)
14. Enterprise Operations Depth - SSO/SCIM/MFA/PAM, Break-Glass, Franchise, Benchmark (V382, `/enterprise-ops`)

**Honest status:** implementation slices delivered and hosted-verified; not Apollo-ready. External live credentials/certification, Apollo SOP/clinical sign-off, migration/dual-run, India-region hosting/DR, independent VAPT/DPDP audit, training/UAT and reference-site evidence remain external.

## 2. Wave 9 modules

### 2.1 Clinical Chart & Patient 360 - V369
- Schema `clinicalchart`: chart_note, clinical_order, patient_alert, care_team_member, chart_document, discharge_checklist, referral_letter.
- API `/api/v1/clinical-chart`: notes/sign, orders/status, alerts/status, care team, documents, discharge checklist, referral letters, patient timeline, summary; events `clinicalchart.note_signed`, `clinicalchart.alert_raised`, `clinicalchart.order_created`.
- Frontend `/clinical-chart`: 8 tabs, patient selector, `Can`-gated writes. Tests 3/3.

### 2.2 Clinical Pathways, Order Sets & Safety Case - V370
- Schema `clinicalpath`: clinical_pathway (lock_version override), pathway_step, order_set_template, order_set_line, cds_rule, cds_override_log, clinical_safety_case, hazard_log, post_market_surveillance, note_template.
- API `/api/v1/clinical-path`: all 10 resource groups + summary; events `clinicalpath.pathway_approved`, `clinicalpath.cds_override_logged`, `clinicalpath.safety_case_approved`.
- Frontend `/clinical-pathways`: 10 tabs. Tests 3/3.

### 2.3 Specialty Clinics Depth - V371
- Schema `specclinic`: specialty_clinic_visit, specialty_score, specialty_screening, specialty_procedure, specialty_followup, specialty_registry, specialty_clinic_page (31 seeded Indian specialty clinic pages for demo hospital).
- API `/api/v1/specialty-clinics`: all 7 resource groups + summary; events `specclinic.visit_completed`, `specclinic.score_recorded`, `specclinic.screening_referred`.
- Frontend `/specialty-clinics`: 7 tabs. Tests 2/2.

### 2.4 Consent Center & Evidence Capture - V372
- Schema `consentcenter`: consent_template, consent_record, consent_evidence, consent_withdrawal, consent_requirement, consent_audit_log.
- API `/api/v1/consent-center`: templates, consents/sign, evidence, withdrawals, requirements, audit, summary; signing requires signedBy; events `consentcenter.consent_signed`, `consentcenter.consent_withdrawn`, `consentcenter.template_activated`.
- Frontend `/consent-center`: 6 tabs. Tests 3/3.

### 2.5 India Emergency Protocol Workflows - V373
- Schema `emergproto`: protocol_case (snake bite/rabies/poisoning/heatstroke/drowning/electrocution/trauma/stroke/STEMI/obstetric/neonatal), protocol_step_log, antivenom_arv_record, triage_esi_record, ed_observation_chart, disaster_activation, mlc_record.
- API `/api/v1/emergency-protocols`: all 7 resource groups + summary; events `emergproto.protocol_started`, `emergproto.antivenom_given`, `emergproto.mlc_registered`, `emergproto.disaster_activated`.
- Frontend `/emergency-protocols`: 7 tabs. Tests 2/2.

### 2.6 Nursing Plus - V374
- Schema `nurseplus`: shift_census, nursing_task, patient_assignment, acuity_score, handover_item, bed_turnover_task, nursing_quality_check.
- API `/api/v1/nursing-plus`: all 7 resource groups + summary; events `nurseplus.census_submitted`, `nurseplus.task_escalated`, `nurseplus.handover_accepted`.
- Frontend `/nursing-plus`: 7 tabs. Tests 3/3.

### 2.7 Dialysis Plus - V375
- Schema `dialysisplus`: pmndp_claim, dialyzer_reuse, water_quality_log, hepatitis_isolation, vascular_access, anemia_protocol, peritoneal_dialysis, home_dialysis_visit.
- API `/api/v1/dialysis-plus`: all 8 resource groups + summary; events `dialysisplus.water_quality_failed`, `dialysisplus.pmndp_submitted`, `dialysisplus.isolation_assigned`.
- Frontend `/dialysis-plus`: 8 tabs. Tests 3/3.

### 2.8 Paediatrics Plus - V376
- Schema `paedplus`: picu_admission, imnci_case, sam_mam_case, ors_zinc_record, vitamin_a_deworming, uip_schedule, aefi_report, growth_measurement, paediatric_dose_order, school_health_screening.
- API `/api/v1/paediatrics-plus`: all 10 resource groups + summary; events `paedplus.aefi_reported`, `paedplus.growth_recorded`.
- Frontend `/paediatrics-plus`: 10 tabs. Tests 3/3.

### 2.9 RCM Depth - V377
- Schema `rcmdepth`: patient_estimate, cashier_shift, refund_request, waiver_request, gst_invoice_export, doctor_payout, cost_allocation, daily_reconciliation.
- API `/api/v1/rcm-depth`: all 8 resource groups + summary; approval/IRN guards; events `rcmdepth.refund_approved`, `rcmdepth.gst_exported`, `rcmdepth.payout_approved`, `rcmdepth.reconciliation_closed`.
- Frontend `/rcm-depth`: 8 tabs. Tests 2/2.

### 2.10 Finance Depth - V378
- Schema `findepth`: gl_account, gl_journal, ap_invoice, ar_invoice, budget_line, fixed_asset, bank_reconciliation, period_close, mis_report.
- API `/api/v1/finance-depth`: all 9 resource groups + summary; events `findepth.journal_posted`, `findepth.period_closed`, `findepth.bank_variance`.
- Frontend `/finance-depth`: 9 tabs. Tests 2/2.

### 2.11 HR Payroll & Workforce - V379
- Schema `hrpay`: payroll_run, payslip_line, biometric_device, attendance_record, credential_privilege, visiting_consultant, recruitment_opening, candidate_application, competency_training.
- API `/api/v1/hr-payroll`: all 9 resource groups + summary; events `hrpay.overtime_flagged`, `hrpay.credential_verified`, `hrpay.payroll_paid`.
- Frontend `/hr-payroll`: 9 tabs. Tests 3/3.

### 2.12 Patient Engagement Plus - V380
- Schema `patengplus`: abha_session, whatsapp_message, ivr_call, upi_payment_link, pass_gate_scan, education_content, education_delivery, queue_wait_update, feedback_entry, home_care_order.
- API `/api/v1/patient-engagement-plus`: all 10 resource groups + summary; events `patengplus.abha_linked`, `patengplus.upi_paid`, `patengplus.gate_denied`.
- Frontend `/patient-engagement-plus`: 10 tabs. Tests 3/3.

### 2.13 Staff Experience Plus - V381
- Schema `staffexp`: role_cockpit_config, training_course, training_assignment, super_user_certification, support_ticket, saved_view, help_article, guided_tour, notification_preference, release_note (release_version), shift_handover_note.
- API `/api/v1/staff-experience`: all 11 resource groups + summary; events `staffexp.training_completed`, `staffexp.ticket_breached`, `staffexp.release_published`.
- Frontend `/staff-experience`: 11 tabs. Tests 2/2.

### 2.14 Enterprise Operations Depth - V382
- Schema `entops`: sso_provider, scim_sync_log, mfa_enrollment, pam_session, break_glass_access, shared_service, transfer_order, franchise_invoice, benchmark_metric, release_ring (release_version), config_drift.
- API `/api/v1/enterprise-ops`: all 11 resource groups + summary; events `entops.break_glass_approved`, `entops.transfer_completed`, `entops.release_completed`, `entops.drift_resolved`.
- Frontend `/enterprise-ops`: 11 tabs. Tests 3/3.

### 2.15 Navigation / role / cockpit wiring
- Added all 14 routes to `nav-items.ts`, `nav-entitlements.ts`, `role-cockpits.ts`, `WorkspaceCockpitService.kt`; wave 8 routes also wired and hosted-verified.

## 3. Verification evidence

| Check | Result |
|---|---|
| Backend `ktlintFormat` + `compileKotlin` + `bootJar` | **BUILD SUCCESSFUL** |
| Local fresh-DB migrations V001-V382 | **339 migrations applied to v382** (startup only failed on local missing S3 photo storage, expected without MinIO) |
| Web `npx tsc --noEmit` | **exit 0** |
| Web full test suite | **444/444 PASS** (132 files) |
| Hosted wave 8 E2E (`scripts/verify-india-2027-wave8.mjs`) | **299/299 PASS** |
| Hosted wave 9 E2E (`scripts/verify-india-2027-wave9.mjs`) | **253/253 PASS** |
| Hosted targeted UI (`scripts/verify-india-2027-ui.mjs`) | **79/79 PASS** - all wave 1-9 pages/tabs, zero failed API/page/console errors |
| Hosted reset | V001-V382 clean, demo ready (admin + demo doctor login, 3 hospitals) |
| Final clean hosted state | 100 first-page patients, 0 probes, 12 dialysis, 8 oncology, 265 visits, 28 payers, 121 packages, 100 drugs/charges, worklists 200 |
| Permission scoping | viewer denied finance-depth write and HR payroll write (401/403) |

## 4. Issues found and fixed during delivery

1. `PatEngPlusService` imported non-existent `com.squamed.core.pateng.*` `PatientRecord` — corrected to `com.squamed.core.patient.domain.PatientRecord` and `patient.repository.PatientRecordRepository`.
2. Duplicate Spring bean `TerminologyService` (existing `interop` vs new `terminology`) caused startup `ConflictingBeanDefinitionException` — renamed new service/controller reference to `TerminologyRegistryService`.
3. V359 `enterpriseplus.release_ring` and V381 `staffexp.release_note` duplicate `version` column — renamed business columns to `release_version` and mapped entities accordingly.
4. `rcm-depth` workspace used `Badge tone` instead of `variant` — fixed; `tsc` green.
5. E2E payload contract fixes: DICOM status `AVAILABLE`; adapter code pattern `ADAPTER_QA_*`; DQ/redaction rules toggle `active=false`; inter-branch transfer must use two different hospitals; AI campaign type `APPOINTMENT_REMINDER`; gate-pass PATCH keeps `status=SCANNED` with `scanResult`.

## 5. Residual gaps / external closure

- Apollo SOP/clinical content sign-off, role-by-role UAT, clinical safety validation.
- Live credentials/certification: ABDM/ABHA/HPR/HFR, NHCX, PM-JAY/state schemes, CGHS/ESIC/ECHS/railways/defence, TPA, GST/IRP/e-way, DLT/WhatsApp/SMS, payment/UPI, LIS/PACS/RIS, ERP/Tally/Zoho/SAP, devices/biometrics, eSign, video SDK, eSanjeevani.
- India-region hosting/DR, independent VAPT/DPDP audit, WORM/key custody evidence, load/soak/chaos at Apollo scale.
- Apollo legacy migration/dual-run, training/super-user certification, hypercare, support SLA, reference-site outcomes.
- Individual deep-link pages for every specialty clinic (specialty clinic pages are seeded/recorded in `/specialty-clinics`, not separate routes yet), DICOM viewer, real-time push for every department, native mobile apps, 12+ complete locales/accessibility audit.
- **No Apollo-ready claim.**

## 6. Artifacts

- Progress log: `docs/planning/2027-india-hospital-progress-log-2026-12-26.md`
- Wave 8 report (now hosted-verified): `docs/planning/2027-india-hospital-delivery-report-2026-12-26-wave8.md`
- Wave 8 E2E: `scripts/verify-india-2027-wave8.mjs`
- Wave 9 E2E: `scripts/verify-india-2027-wave9.mjs`
- UI sweep: `scripts/verify-india-2027-ui.mjs`
- Migrations: `backend/squamed-core/src/main/resources/db/migration/V356...V382*.sql`
- Backend packages: `clinicalchart`, `clinicalpath`, `specclinic`, `consentcenter`, `emergproto`, `nurseplus`, `dialysisplus`, `paedplus`, `rcmdepth`, `findepth`, `hrpay`, `patengplus`, `staffexp`, `entops` (+ wave 8 packages)
- Frontend routes: `apps/web/src/app/(app)/{clinical-chart,clinical-pathways,specialty-clinics,consent-center,emergency-protocols,nursing-plus,dialysis-plus,paediatrics-plus,rcm-depth,finance-depth,hr-payroll,patient-engagement-plus,staff-experience,enterprise-ops}`
