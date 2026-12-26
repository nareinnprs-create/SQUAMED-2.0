# Squamed 2.0 - India 2027 Roadmap Full Delivery Report (Waves 1-14)

**Report ID:** RPT-016  
**Completed:** 2026-12-26 22:57:36 +08:00 (`2026-12-26T22:57:36+08:00`)  
**Hosted:** https://squamed-2.opraiz.com  
**API Worker:** `659a8f58-0260-4564-bf9b-eb757cef3a28`  
**Web Worker:** `16a2207b-9f0d-42ec-97ed-d07b9c3cf3da`  
**Code Commit:** `1a4f9920` (pushed to `main` with this report)  
**Migrations applied:** V001-V396 (353 Flyway migrations; hosted reset V001-V396 clean/probe-free)  
**Approval:** Full gap plan and waves 1-14 approved 2026-12-26; progress log `docs/planning/2027-india-hospital-progress-log-2026-12-26.md`

## 1. Executive summary

Delivered the full buildable India 2027 roadmap across waves 1-14 with parallel agents/subagents, integrated centrally, compiled, tested, deployed and hosted-verified:

- **Waves 1-6** (RPT-007 to RPT-012): public health, emergency India protocols, command centre, HR statutory payroll, config studio, cath lab, transplant, revenue integrity, patient engagement, supply compliance, RCM/denial/AR, maternity/L&D/NICU, transfusion/hemovigilance, critical care, group ops, handoffs, OT/anesthesia/CSSD, dialysis, oncology, AI clinical copilot, MRD/consent, licensing, community/outreach, infection/AMR/BMW, diagnostics, pharmacy compliance, migration/dual-run, AI ops, patient access, national programs, AI governance, quality/audit, security/resilience, biomedical/support.
- **Wave 7** (RPT-013): HITL approval center, ADT/bed board/discharge, CPOE/eMAR/BCMA/critical results, emergency depth, ICU/HDU/Tele-ICU, OT depth, specialty clinics, diagnostics plus, pharmacy clinical, payer/scheme/price, supply plus, facilities plus, HR plus, patient/attendant plus.
- **Wave 8** (RPT-014, hosted-verified with wave 9): terminology/FHIR, adapter hub/DLQ, data platform plus, enterprise plus, security/resilience plus, AI 2027 clinical, AI deployment/agentic workflows, config/implementation/adoption studio, compliance/NABH/regulatory/vigilance, blood bank plus, maternal/child India depth, national programs plus, oncology/transplant/cath lab plus.
- **Wave 9** (RPT-015): clinical chart/patient 360, clinical pathways/order sets/safety case, specialty clinics depth, consent center/evidence, India emergency protocols, nursing plus, dialysis plus, paediatrics plus, RCM depth, finance depth, HR payroll, patient engagement plus, staff experience plus, enterprise operations depth.
- **Waves 10-14 buildable closure** (this report): imaging operations/DICOM/RIS/PACS, realtime live boards/alerts/presence, device telemetry/bedside, interop certification/interface inventory, resilience operations/backup/DR/chaos/load/SLO/tenant isolation, security console/SIEM/SOC/WAF/PAM/VAPT/forensics, AI production/ASR/RAG/evals/drift/shadow/agent sandbox, mobile UX/offline/localization/accessibility, no-code designer studio, clinical content library, patient mobile backend, workforce plus, vendor portal/supply depth, finance extension GL/cost/tax/MIS.

**Honest status:** all buildable code/API/UI/migration slices are delivered and hosted-verified. External blockers remain and are not code-completable in this environment: live ABDM/NHCX/PM-JAY/TPA/GST-IRP/DLT/WhatsApp/payment/LIS/PACS/RIS/ERP/device credentials and certification, Apollo SOP/clinical sign-off, role-by-role UAT, legacy migration/dual-run, India-region hosting/DR, independent VAPT/DPDP audit, training/hypercare and reference-site outcomes. **Not Apollo-ready.**

## 2. Wave-by-wave delivery

| Wave | Report | Delivered modules | Verification |
|---|---|---|---|
| 1 | RPT-007 | Public health, emergency India protocols, command centre, HR statutory payroll, config studio, nav wiring | Hosted E2E 33/33; UI 18/18 |
| 2 | RPT-008 | Cath lab, transplant, revenue integrity, patient engagement, supply compliance, nav wiring | Hosted E2E 54/54; UI 13/13 |
| 3 | RPT-009 | RCM/denial/AR, maternity/L&D/NICU, transfusion/hemovigilance, critical care, group ops, handoff automation | Hosted E2E 54/54; UI 18/18; handoff 12/12 |
| 4 | RPT-010 | OT/anesthesia/CSSD, dialysis, oncology, AI clinical copilot, MRD/consent/medico-legal, licensing/inspection | Hosted E2E 63/63; UI 24/24 |
| 5 | RPT-011 | Community/outreach, infection/AMR/BMW, diagnostics, pharmacy compliance, migration/dual-run, AI ops | Hosted E2E 69/69; UI 30/30 |
| 6 | RPT-012 | Patient access super-app, national programs, AI governance, quality/audit, security/resilience, biomedical/support | Hosted E2E 76/76; UI 36/36 |
| 7 | RPT-013 | HITL approvals, ADT/bed board/discharge, CPOE/eMAR/BCMA/critical results, emergency ops, ICU/HDU/tele-ICU, OT depth, specialty clinics, diagnostics plus, pharmacy plus, payer ops, supply plus, facilities plus, HR plus, patient plus | Hosted E2E 76/76 (wave 6 rerun 76/76 + wave 7 196/196); UI 36/36 then 52/52 |
| 8 | RPT-014 | Terminology/FHIR, adapter hub, data plus, enterprise plus, security plus, AI 2027, AI workflows, config plus, compliance plus, blood bank plus, maternal-child, programs plus, onco-plus | Hosted E2E 299/299; UI 79/79 with wave 9 |
| 9 | RPT-015 | Clinical chart, clinical pathways, specialty clinics, consent center, emergency protocols, nursing plus, dialysis plus, paediatrics plus, RCM depth, finance depth, HR payroll, patient engagement plus, staff experience, enterprise ops | Hosted E2E 253/253; UI 79/79 |
| 10-14 | RPT-016 (this) | Imaging ops/DICOM, realtime boards, device telemetry, interop certification, resilience ops, security console, AI production, mobile UX, no-code designer, clinical content, patient mobile, workforce plus, vendor portal, finance extension | Hosted E2E 265/265; UI 93/93 |

## 3. Waves 10-14 buildable closure modules (V383-V396)

### 3.1 Imaging Operations - DICOM, RIS, PACS & Teleradiology - V383
- Schema `imagingops`: pacs_connection, ris_worklist_item, dicom_viewer_session, radiology_report, teleradiology_consult, imaging_dose_record, imaging_contrast_consent, imaging_ai_route.
- API `/api/v1/imaging-ops`; route `/imaging-ops`; report sign, teleradiology, AI route events.
- Frontend tests 3/3.

### 3.2 Realtime Live Boards, Alerts & Presence - V384
- Schema `realtimeops`: live_board, board_column, board_item, realtime_alert, alert_escalation, presence_session, subscription, realtime_event_log.
- API `/api/v1/realtime-ops`; route `/realtime-ops`; realtime refresh wired; alert/escalation/board events.
- Frontend tests 3/3.

### 3.3 Device Telemetry & Bedside Connectivity - V385
- Schema `deviceops`: device_registry, device_telemetry, device_alarm, device_command, device_mapping, bedside_observation, device_maintenance.
- API `/api/v1/device-ops`; route `/device-ops`; critical alarm/offline/command events.
- Frontend tests 3/3.

### 3.4 Interop Certification & Interface Inventory Hub - V386
- Schema `interopcert`: interface_inventory, credential_reference, certification_checklist, certification_test, adapter_certification, message_replay, reconciliation_record, rate_limit_policy.
- API `/api/v1/interop-cert`; route `/interop-cert`; test failed/certified/mismatch events.
- Frontend tests 2/2.

### 3.5 Resilience Operations - Backup, DR, Chaos, Load, SLO, Tenant Isolation - V387
- Schema `resilops`: backup_run, restore_test, dr_plan, dr_drill, chaos_experiment, load_test_run, tenant_isolation_test, slo_definition, slo_measurement, incident_runbook, status_page_component, breach_drill.
- API `/api/v1/resilience-ops`; route `/resilience-ops`; restore failed/SLO breach/outage events.
- Frontend tests 3/3.

### 3.6 Security Console - SIEM, SOC, WAF, PAM, SBOM, VAPT, Forensics - V388
- Schema `secconsole`: siem_alert, soc_ticket, waf_policy, ddos_event, pam_approval, break_glass_review, sbom_scan, vulnerability_scan, red_team_finding, forensics_case, key_rotation, tenant_isolation_check.
- API `/api/v1/security-console`; route `/security-console`; SIEM critical/PAM/VAPT events.
- Frontend tests 2/2.

### 3.7 AI Production - ASR, RAG Citations, Evals, Drift, Shadow, Agent Sandbox - V389
- Schema `aiprod`: asr_session, transcript_segment, rag_query, rag_citation, eval_dataset, eval_case, eval_result, drift_metric, shadow_run, ai_feedback, prompt_template (prompt_version), deployment_target, agent_sandbox_run, rollback_event.
- API `/api/v1/ai-production`; route `/ai-production`; drift/deployment/rollback events.
- Frontend tests 3/3.

### 3.8 Mobile UX, Offline Sync, Localization & Accessibility - V390
- Schema `mobileux`: pwa_config, push_token, mobile_session, offline_sync_batch, offline_conflict, locale_pack, translation_entry, accessibility_audit, low_literacy_content, deep_link.
- API `/api/v1/mobile-ux`; route `/mobile-ux`; sync failed/a11y failed/locale activated events.
- Frontend tests 3/3.

### 3.9 No-Code Designer Studio - V391
- Schema `designer`: form_design, form_field, rule_design, print_layout, workflow_graph, designer_version, preview_run, publish_history, rollback_history.
- API `/api/v1/designer`; route `/designer`; publish/rollback events.
- Frontend tests 3/3.

### 3.10 Clinical Content Library - V392
- Schema `clincontent`: clinical_guideline, order_pack, order_pack_item, note_template_library, discharge_template, patient_education_asset, content_translation, content_approval (content_version).
- API `/api/v1/clinical-content`; route `/clinical-content`; content approved/guideline activated/education published events.
- Frontend tests 2/2.

### 3.11 Patient Mobile App Backend - V393
- Schema `patientmobile`: mobile_app_session, patient_push_token, biometric_login, mobile_deep_link, mobile_consent_capture, mobile_offline_record, mobile_notification, mobile_language_pref.
- API `/api/v1/patient-mobile`; route `/patient-mobile`; notification/offline/biometric events.
- Frontend tests 3/3.

### 3.12 Workforce Plus - V394
- Schema `workforceplus`: shift_swap_request, leave_request, overtime_record, fatigue_score, credential_alert, training_matrix, training_compliance, roster_forecast.
- API `/api/v1/workforce-plus`; route `/workforce-plus`; fatigue/leave/shortage events.
- Frontend tests 3/3.

### 3.13 Vendor Portal & Supply Depth - V395
- Schema `vendordepth`: vendor_portal_account, gem_tender, purchase_order, goods_receipt_note, purchase_return_note, itc_claim, expiry_alert, stock_forecast, cold_chain_excursion.
- API `/api/v1/vendor-depth`; route `/vendor-depth`; vendor/PO/expiry/cold-chain events.
- Frontend tests 3/3.

### 3.14 Finance Extension - GL Lines, Cost Centers, Depreciation, Tax & MIS - V396
- Schema `finext`: gl_line, cost_center, budget_variance, depreciation_entry, bank_statement_line, tax_filing, tds_return, mis_pack.
- API `/api/v1/finance-ext`; route `/finance-ext`; GL posted/tax filed/MIS published events.
- Frontend tests 3/3.

### 3.15 Navigation / role / cockpit wiring
- Added all 14 routes to `nav-items.ts`, `nav-entitlements.ts`, `role-cockpits.ts`, `WorkspaceCockpitService.kt`; UI sweep covers all wave 1-14 routes.

## 4. Verification evidence

| Check | Result |
|---|---|
| Backend `ktlintFormat` + `compileKotlin` + `bootJar` | **BUILD SUCCESSFUL** |
| Local fresh-DB migrations | **353 migrations applied to v396** |
| Web `npx tsc --noEmit` | **exit 0** |
| Web full test suite | **483/483 PASS** (146 files) |
| Hosted wave 8 E2E (`scripts/verify-india-2027-wave8.mjs`) | **299/299 PASS** |
| Hosted wave 9 E2E (`scripts/verify-india-2027-wave9.mjs`) | **253/253 PASS** |
| Hosted wave 10 E2E (`scripts/verify-india-2027-wave10.mjs`) | **265/265 PASS** |
| Hosted targeted UI (`scripts/verify-india-2027-ui.mjs`) | **93/93 PASS** - all wave 1-14 pages/tabs, zero failed API/page/console errors |
| Hosted reset | V001-V396 clean, demo ready (admin + demo doctor login, 3 hospitals) |
| Final clean hosted state | 100 first-page patients, 0 probes, 12 dialysis, 8 oncology, 265 visits, 28 payers, 121 packages, 100 drugs/charges, worklists 200 |
| Permission scoping | viewer denied security console write and finance extension write (401/403) |

## 5. Issues found and fixed during delivery

1. Duplicate Spring bean `TerminologyService` (`interop` vs `terminology`) → renamed new to `TerminologyRegistryService`.
2. `PatEngPlusService` wrong `PatientRecord` imports → corrected to `com.squamed.core.patient.domain` / `repository`.
3. Duplicate `version` columns: V359 `release_ring` → `release_version`; V381 `release_note` → `release_version`; V389 `prompt_template` → `prompt_version`; V392 `content_approval` → `content_version`; V391 `rollback_history` added `version INT`.
4. `rcm-depth` `Badge tone` → `variant`.
5. Missing InteropCert domain imports for replay/reconciliation/rate-limit entities.
6. E2E payload/contract fixes: DICOM `AVAILABLE`, adapter code `ADAPTER_QA_*`, DQ/redaction `active=false`, inter-branch different hospitals, AI campaign `APPOINTMENT_REMINDER`, gate pass `SCANNED`, bank line `matchStatus`.
7. Docker Desktop/WSL outage blocked wave 8 hosted verification; recovered and both wave 8 + wave 9 deployed/verified together.

## 6. Residual external blockers / non-code items

- **Live credentials/certification:** ABDM/ABHA/HPR/HFR, NHCX, PM-JAY/state schemes, CGHS/ESIC/ECHS/railways/defence, TPA, GST/IRP/e-way, DLT/WhatsApp/SMS, payment/UPI, LIS/PACS/RIS, ERP/Tally/Zoho/SAP, devices/biometrics, eSign, video SDK, eSanjeevani.
- **Apollo:** SOP mapping, clinical content sign-off, clinical safety validation, role-by-role UAT, legacy migration/dual-run, training/super-user certification, hypercare, support SLA, reference-site outcomes.
- **Assurance:** India-region hosting/DR, independent VAPT/DPDP audit, WORM/key custody evidence, Apollo-scale load/soak/chaos, signed security/compliance acceptance.
- **Depth not separately routed:** individual deep-link pages per specialty clinic (data/pages exist in `/specialty-clinics`), native mobile binaries (PWA/backend exist), complete 12+ locale translation content, real external device/video/telephony connections (records/APIs exist).
- **No Apollo-ready claim.**

## 7. Artifacts

- Full report: `docs/planning/2027-india-hospital-delivery-report-2026-12-26-wave1-14-full.md`
- Prior reports: RPT-007..RPT-015 under `docs/planning/`
- Progress log: `docs/planning/2027-india-hospital-progress-log-2026-12-26.md`
- Tracker: `docs/planning/2027-india-hospital-product-roadmap-tracker.md`
- E2E scripts: `scripts/verify-india-2027-wave8.mjs`, `wave9.mjs`, `wave10.mjs` (+ wave1-7 scripts)
- UI sweep: `scripts/verify-india-2027-ui.mjs`
- Migrations: `backend/squamed-core/src/main/resources/db/migration/V001...V396*.sql`
- Backend packages: 140+ packages under `com.squamed.core`
- Frontend routes: 190+ `page.tsx` routes including 149 app pages + portal
