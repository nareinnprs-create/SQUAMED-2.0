# Squamed 2.0 - India 2027 Roadmap Wave 8 Delivery Report

**Report ID:** RPT-014  
**Completed (build/verification cutoff):** 2026-12-26 18:29:09 +08:00 (`2026-12-26T18:29:09+08:00`)  
**Hosted:** https://squamed-2.opraiz.com (deployed and verified with wave 9)  
**API Worker:** `e50cb01e-c6f9-44bd-acf1-50b2083098c6`  
**Web Worker:** `17d8e451-a73b-4888-a918-b3bd74d20c7a`  
**Code Commit:** `0a8ef59` (pushed to `main`; hosted verification recorded in RPT-015)  
**Migrations applied:** V356-V368 (hosted reset V001-V382 clean; wave 8 E2E 299/299, UI 79/79)

## 1. Executive summary

Built the complete pending closure set with 13 parallel agents/subagents:

1. Terminology, FHIR & Interop Registry (V356, `/terminology`)
2. Integration Adapter Hub, DLQ & Webhooks (V357, `/adapter-hub`)
3. Data Platform Plus - lineage, DQ, population health, research (V358, `/data-plus`)
4. Enterprise Plus - shared services, SSO/SCIM/MFA/PAM, transfer pricing, benchmarking (V359, `/enterprise-plus`)
5. Security, Resilience & Assurance Plus (V360, `/security-plus`)
6. AI 2027 Clinical & Automation (V361, `/ai-2027`)
7. AI Deployment Profiles & Agentic Workflows (V362, `/ai-workflows`)
8. Configuration, Implementation & Adoption Studio (V363, `/config-plus`)
9. Compliance, NABH Evidence, Regulatory & Vigilance (V364, `/compliance-plus`)
10. Blood Bank & Transfusion Plus (V365, `/blood-bank-plus`)
11. Maternal, Newborn & Child Health India Depth (V366, `/maternal-child`)
12. National Health Programs Plus (V367, `/programs-plus`)
13. Oncology, Transplant & Cath Lab Plus (V368, `/onco-plus`)
14. Navigation/role/cockpit wiring for all 13 new routes; wave 8 E2E script and UI sweep updates

**Honest status:** all code, migrations, frontend routes, nav wiring, E2E and UI scripts are built; backend `bootJar`, web `tsc --noEmit` and full web test suite pass. Hosted deployment, hosted DB reset V001-V368 and hosted E2E/UI verification are **BLOCKED** because Docker Desktop / WSLService is stuck in `STOP_PENDING` on the build machine (Docker API returns 500). No hosted verification is claimed for V356-V368. External Apollo/credential/VAPT/DPDP/India-hosting items remain external.

## 2. Delivered modules

### 2.1 Terminology, FHIR & Interop Registry - V356
- Schema `terminology`: code_system, concept_map, fhir_resource_record, hl7_message_log, dicom_study, ihe_document, namaste_mapping; 6 seeded code systems (ICD-10, ICD-11, SNOMED CT, LOINC, NAMASTE, FHIR R4).
- API `/api/v1/terminology`: code systems, concept maps, FHIR resources, HL7 messages, DICOM studies, IHE documents, NAMASTE mappings, summary; events `terminology.fhir_validated`, `terminology.hl7_processed`, `terminology.dicom_registered`.
- Frontend `/terminology`: 7 tabs. Frontend tests 2/2.

### 2.2 Integration Adapter Hub, DLQ & Webhooks - V357
- Schema `adapterhub`: adapter_config (12 seeded adapters: ABDM, NHCX, eSanjeevani, IRP, DLT, WhatsApp, payment, LIS, PACS, ERP, device, biometric), adapter_run, dlq_message, replay_job, webhook_subscription, webhook_delivery, api_client, certification_record.
- API `/api/v1/adapter-hub`: adapters, runs, DLQ, replays, webhooks, deliveries, API clients, certifications, summary; events `adapterhub.run_failed`, `adapterhub.dlq_opened`, `adapterhub.replay_completed`.
- Frontend `/adapter-hub`: 7 tabs. Frontend tests 3/3.

### 2.3 Data Platform Plus - V358
- Schema `dataplus`: data_lineage, dq_rule, dq_run, population_metric, research_extract, registry_export, empi_match_candidate, tenant_isolation_check.
- API `/api/v1/data-plus`: lineage, DQ rules/runs, population metrics, research extracts, registry exports, EMPI candidates, tenant checks, summary; events `dataplus.dq_failed`, `dataplus.research_approved`, `dataplus.registry_submitted`.
- Frontend `/data-plus`: 8 tabs. Frontend tests 3/3.

### 2.4 Enterprise Plus - V359
- Schema `enterpriseplus`: shared_service, inter_branch_transfer, transfer_pricing_rule, sso_config, scim_sync, mfa_policy, pam_session, release_ring, config_drift, benchmark_metric, franchise_billing.
- API `/api/v1/enterprise-plus`: shared services, transfers, transfer pricing, SSO, SCIM, MFA, PAM sessions, release rings, config drift, benchmarks, franchise billing, summary; events `enterpriseplus.transfer_completed`, `enterpriseplus.pam_started`, `enterpriseplus.config_drift_detected`, `enterpriseplus.release_completed`.
- Frontend `/enterprise-plus`: 11 tabs. Frontend tests 2/2.

### 2.5 Security, Resilience & Assurance Plus - V360
- Schema `securityplus`: zero_trust_policy, siem_event, soc_incident, waf_rule, pam_credential, immutable_backup, restore_drill, load_test_run, chaos_experiment, incident_response_case, breach_notification, vapt_engagement, sbom_component, key_custody_record.
- API `/api/v1/security-plus`: all 14 resource groups + summary; events `securityplus.siem_critical`, `securityplus.incident_opened`, `securityplus.restore_drill_completed`, `securityplus.vapt_completed`.
- Frontend `/security-plus`: 14 tabs. Frontend tests 3/3.

### 2.6 AI 2027 Clinical & Automation - V361
- Schema `ai2027`: ambient_session, copilot_query, handover_summary, triage_prediction, sepsis_score, clinical_letter_draft, patient_engagement_run, trial_match, imaging_ai_route.
- API `/api/v1/ai-2027`: deterministic rule-based suggestions with mandatory human attestation/review; events `ai2027.session_attested`, `ai2027.handover_approved`, `ai2027.letter_approved`, `ai2027.sepsis_escalated`.
- Frontend `/ai-2027`: 9 tabs. Frontend tests 3/3.

### 2.7 AI Deployment Profiles & Agentic Workflows - V362
- Schema `aiflow`: deployment_profile, phi_redaction_rule, consent_routing_rule, validation_run, agentic_workflow, workflow_run, workflow_step, rollback_checkpoint, approval_gate.
- API `/api/v1/ai-flow`: deployment modes ON_PREM/EDGE/INDIAN_CLOUD/CLOUD, redaction rules, consent routing, validation runs, workflows/runs/steps, rollback checkpoints, approval gates, summary; events `aiflow.deployment_activated`, `aiflow.workflow_started`, `aiflow.step_approved`, `aiflow.workflow_rolled_back`.
- Frontend `/ai-workflows`: 9 tabs. Frontend tests 3/3.

### 2.8 Configuration, Implementation & Adoption Studio - V363
- Schema `configplus`: form_definition, rule_definition, print_template, workflow_definition, config_version, sop_mapping, training_course, training_assignment, super_user_certification, cutover_plan, cutover_task, hypercare_ticket, release_note, help_article, sla_ticket, marketplace_extension, roi_metric, pilot_success_criterion.
- API `/api/v1/config-plus`: all 18 resource groups + summary; events `configplus.config_published`, `configplus.sop_approved`, `configplus.cutover_approved`, `configplus.training_completed`.
- Frontend `/config-plus`: 16 tabs. Frontend tests 2/2.

### 2.9 Compliance, NABH Evidence, Regulatory & Vigilance - V364
- Schema `complianceplus`: nabh_evidence_pack, compliance_calendar, mm_case, outcome_registry_entry, pv_adverse_event, regulatory_rule_version, regulatory_alert, statutory_submission, pcpndt_form, mtp_record, birth_death_report, inspection_evidence.
- API `/api/v1/compliance-plus`: all 12 resource groups + summary; events `complianceplus.nabh_submitted`, `complianceplus.pv_submitted`, `complianceplus.statutory_submitted`, `complianceplus.mtp_approved`.
- Frontend `/compliance-plus`: 12 tabs. Frontend tests 3/3.

### 2.10 Blood Bank & Transfusion Plus - V365
- Schema `bloodbankplus`: donor_camp, donor_appointment, blood_component, nat_test, crossmatch, blood_issue, blood_return, transfusion_reaction_report, hemovigilance_report, eraktkosh_submission, blood_licence_register.
- API `/api/v1/blood-bank-plus`: all 11 resource groups + summary; crossmatch-incompatible issue block, NAT reactive discards component; events `bloodplus.nat_reactive`, `bloodplus.component_issued`, `bloodplus.reaction_reported`, `bloodplus.hemovigilance_submitted`.
- Frontend `/blood-bank-plus`: 11 tabs. Frontend tests 3/3.

### 2.11 Maternal, Newborn & Child Health India Depth - V366
- Schema `maternalchild`: high_risk_pregnancy, partogram, ctg_record, delivery_record, mtp_case, pcpndt_form, nicu_admission, kmc_record, mcp_card_entry, referral_transport, imnci_assessment, malnutrition_record, uip_immunization, growth_chart_entry, paediatric_dose_check.
- API `/api/v1/maternal-child`: all 15 resource groups + summary; MTP approver guard, AEFI/CTG-III/delivery/NICU events.
- Frontend `/maternal-child`: 15 tabs. Frontend tests 4/4.

### 2.12 National Health Programs Plus - V367
- Schema `programsplus`: hiv_ictc_record, vector_borne_case, rabies_case, hepatitis_case, sti_case, aefi_record, nppcd_screening, rare_disease_case, hwc_visit, nikshay_submission, telemanas_followup, outbreak_alert.
- API `/api/v1/programs-plus`: all 12 resource groups + summary; events `programsplus.idsp_reported`, `programsplus.aefi_reported`, `programsplus.outbreak_opened`.
- Frontend `/programs-plus`: 12 tabs. Frontend tests 3/3.

### 2.13 Oncology, Transplant & Cath Lab Plus - V368
- Schema `oncoplus`: radiotherapy_plan, nuclear_medicine_scan, tumour_board_case, cancer_registry_submission, survivorship_followup, clinical_trial_patient, onco_nutrition_plan, chemo_cycle, transplant_workup, notto_approval, brain_death_certification, immunosuppression_followup, cath_stemi_case, cath_post_recovery.
- API `/api/v1/onco-plus`: all 14 resource groups + summary; events `oncoplus.stemi_activated`, `oncoplus.brain_death_certified`, `oncoplus.chemo_started`, `oncoplus.registry_submitted`.
- Frontend `/onco-plus`: 14 tabs. Frontend tests 3/3.

### 2.14 Navigation / role / cockpit wiring
- Added `terminology`, `adapter-hub`, `data-plus`, `enterprise-plus`, `security-plus`, `ai-2027`, `ai-workflows`, `config-plus`, `compliance-plus`, `blood-bank-plus`, `maternal-child`, `programs-plus`, `onco-plus` to `nav-items.ts`, `nav-entitlements.ts`, `role-cockpits.ts`, and `WorkspaceCockpitService.kt`.
- Updated `scripts/verify-india-2027-ui.mjs` with all 13 routes; created `scripts/verify-india-2027-wave8.mjs`.

## 3. Verification evidence (completed)

| Check | Result |
|---|---|
| Backend `ktlintFormat` + `compileKotlin` + `bootJar` | **BUILD SUCCESSFUL** (after fixing ktlint line length in `Ai2027Service`) |
| Web `npx tsc --noEmit` | **exit 0** |
| Web full test suite | **407/407 PASS** (118 files) |
| Migration static scan V356-V368 | No duplicate SQL columns; all tables have audit/version columns; business-version tables use `lock_version` overrides (`terminology.code_system`, `securityplus.sbom_component`, `configplus.release_note`) |
| Backend code fixes applied | V359 `release_ring.version` renamed `release_version`; terminology unused TS constant removed; Ai2027 ktlint long lines wrapped |

## 4. BLOCKED: hosted deploy / reset / E2E

**Blocker:** Docker Desktop / WSL on the build machine is stuck:
- `WSLService` state = `STOP_PENDING`; `wsl -l -v` hangs/fails with exit `0xffffffff`; `vmmemWSL` shows 0 MB.
- Docker Desktop backend log: `wsl has no installed distributions`; Docker API returns HTTP 500 on `dockerDesktopLinuxEngine`.
- Therefore `docker build -f Dockerfile.api` and `wrangler deploy` (Cloudflare Container image build) cannot run; hosted DB reset V356-V368 and hosted wave 8 E2E/UI cannot be executed yet.
- Wave 7 hosted state remains live and clean (API `914a4588-a03c-45f2-85f8-749efad75486`, Web `3e90ad64-f009-46be-9e7f-df06c537355b`, V001-V355).

**Recovery steps (admin/reboot required):**
1. Reboot Windows (or restart `WSLService` from an elevated shell: `sc stop WSLService`, `sc start WSLService`, `wsl --shutdown`).
2. Verify `docker ps` and `wsl -l -v` work.
3. `docker build -f Dockerfile.api -t squamed-api:latest .`
4. Run `C:\Users\manag\AppData\Local\Temp\opencode\deploy-only.cmd` (API) and `build-web.cmd` (web).
5. `node scripts/reset-demo.mjs --timeout 900`
6. `node scripts/verify-india-2027-wave8.mjs` and `node scripts/verify-india-2027-ui.mjs`
7. Final reset + `check-clean-hosted3.mjs`; update this report with worker IDs and results.

## 5. Residual gaps / external closure

- Hosted verification of V356-V368 is pending the Docker/WSL recovery above; no hosted pass is claimed.
- Live external certification remains blocked: ABDM/NHCX/PM-JAY/TPA/GST-IRP/DLT/WhatsApp/payment/LIS/PACS/RIS/ERP/device credentials and certification.
- Apollo SOP/clinical sign-off, role-by-role UAT, legacy migration/dual-run, India-region hosting/DR, independent VAPT/DPDP audit, training/hypercare and reference-site evidence remain external.
- Individual specialty clinic pages beyond the generic `/specialty-ops` clinic registry remain a depth item; no Apollo-ready claim.

## 7. Post-blocker hosted verification update (2026-12-26 21:44:42 +08:00)

Docker/WSL recovered; wave 8 was deployed together with wave 9:
- API Worker `e50cb01e-c6f9-44bd-acf1-50b2083098c6`, Web Worker `17d8e451-a73b-4888-a918-b3bd74d20c7a`.
- Hosted reset V001-V382 clean (wave 8 + wave 9 migrations applied).
- Wave 8 E2E `scripts/verify-india-2027-wave8.mjs`: **299/299 PASS**.
- Wave 9 E2E `scripts/verify-india-2027-wave9.mjs`: **253/253 PASS**.
- Targeted UI sweep: **79/79 PASS**.
- Web tests 444/444 PASS; backend bootJar green; `tsc` exit 0.
- Residual external closure unchanged; not Apollo-ready.
