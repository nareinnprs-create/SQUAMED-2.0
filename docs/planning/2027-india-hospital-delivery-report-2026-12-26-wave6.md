# Squamed 2.0 - India 2027 Roadmap Wave 6 Delivery Report

**Report ID:** RPT-012  
**Completed:** 2026-12-26 10:08:41 +08:00 (`2026-12-26T10:08:41.8001095+08:00`)  
**Hosted:** https://squamed-2.opraiz.com  
**API Worker:** `77e1a394-5cb4-49da-b806-0791bf6185d3`  
**Web Worker:** `add98f4f-c5b4-4c46-8814-f75adc3ef28c`  
**Commit:** `a3b16b5` (pushed to `main`)  
**Migrations applied:** V336, V337, V338, V339, V340, V341 (hosted reset V001-V341 clean)

## 1. Executive summary

Delivered and verified wave 6 end-to-end with parallel agents:

1. Patient Access Super-App (IND-21) - V336
2. National Programs Operations (IND-02/IND-03/IND-05) - V337
3. AI Governance & Model Ops (AI-14/FND-10) - V338
4. NABH Quality & Clinical Audit (IND-20/QSR-01/QSR-02/REG-11) - V339
5. Security & Resilience Assurance (IND-25/QSR-05/FND-10) - V340
6. Biomedical, Facilities & Support Services (OPS-09/OPS-10) - V341
7. Navigation/role cockpit wiring for all six modules
8. Verification scripts and evidence

**Honest status:** implementation slice delivered and verified; not Apollo-ready. Apollo SOP/clinical sign-off, live ABDM/NHCX/PM-JAY/TPA/GST/WhatsApp-DLT-IVR/LIS-PACS-RIS/ERP/payment/device credentials, India-region hosting/DR, third-party VAPT/DPDP audit, and Apollo migration/dual-run/training/UAT remain open/external.

## 2. Delivered modules

### 2.1 Patient Access Super-App - V336
- Schema `patientaccess`: abha_link, patient_appointment, patient_payment, caregiver_access, patient_grievance, patient_document_access, patient_consent_pref.
- API `/api/v1/patient-access`: ABHA link/status, appointments/status, UPI/card/netbanking/cash payment intents and status, caregiver access/revoke, grievances/status, document delivery/status, consent/language preferences, summary.
- Frontend `/patient-access`: ABHA, appointments, payments, caregivers, grievances, documents, preferences.
- Frontend test 2/2.

### 2.2 National Programs Operations - V337
- Schema `programops`: immunization_record, program_followup_task, ntep_treatment, ncd_screening, tele_manas_referral, sickle_thalassemia_followup.
- API `/api/v1/program-ops`: UIP immunization, follow-up tasks, NTEP/Nikshay treatment, NP-NCD screening, Tele-MANAS referral, sickle-cell/thalassemia follow-up, summary.
- Frontend `/program-ops`: Immunization, Follow-up tasks, NTEP, NCD screening, Tele-MANAS, Sickle/Thalassemia.
- Frontend test 2/2.

### 2.3 AI Governance & Model Ops - V338
- Schema `aigovernance`: ai_model, ai_model_eval, ai_bias_check, ai_incident, ai_consent_policy, ai_kill_switch, ai_cost_cap.
- API `/api/v1/ai-governance`: model registry/status, evaluations, bias checks (gender/age/region/language/caste), incidents/status, consent policies, kill switches (global/model/task type), INR cost caps, summary.
- Frontend `/ai-governance`: Models, Evaluations, Bias checks, Incidents, Consent policies, Kill switches, Cost caps.
- Deterministic governance workflow with human approval/audit; no external LLM calls.
- Frontend test 2/2.

### 2.4 NABH Quality & Clinical Audit - V339
- Schema `qualityops`: quality_indicator, indicator_value, clinical_audit, capa_action, mock_survey, patient_safety_event.
- API `/api/v1/quality-ops`: indicators, values, clinical audits/status, CAPA/status, mock surveys, patient safety events/status, summary.
- Frontend `/quality-ops`: Indicators, Indicator values, Clinical audits, CAPA, Mock surveys, Patient safety events.
- Frontend test PASS.

### 2.5 Security & Resilience Assurance - V340
- Schema `securityops`: vulnerability_finding, security_incident, access_review, key_rotation, dr_drill, data_residency_attestation.
- API `/api/v1/security-ops`: VAPT findings/status, incidents/status, access reviews/status, key rotations, DR drills (RPO/RTO), India data-residency attestations, summary.
- Frontend `/security-ops`: Vulnerabilities, Incidents, Access reviews, Key rotations, DR drills, Residency.
- Frontend test 1/1.

### 2.6 Biomedical, Facilities & Support Services - V341
- Schema `supportops`: biomedical_asset, biomedical_work_order, housekeeping_task, transport_request, mortuary_record, kitchen_diet_order.
- API `/api/v1/support-ops`: assets/status, work orders/status (downtime, critical escalation), housekeeping/status, transport/status, mortuary intake/release, kitchen diet orders, summary.
- Frontend `/support-ops`: Biomedical assets, Work orders, Housekeeping, Transport, Mortuary, Kitchen diets.
- Frontend test 3/3.

### 2.7 Navigation/role cockpit wiring
- Added `patient-access`, `program-ops`, `ai-governance`, `quality-ops`, `security-ops`, `support-ops` to nav, permissions, role allowlists and backend cockpit.
- Nav tests 24/24 pass.

## 3. Verification evidence

| Check | Result |
|---|---|
| Backend `bootJar` (ktlintFormat + compile + bootJar) | **BUILD SUCCESSFUL** |
| Web `tsc --noEmit` | **No errors** |
| Web full test suite | **330/330 PASS** (89 files) |
| Hosted wave 6 E2E (`scripts/verify-india-2027-wave6.mjs`) | **76/76 PASS** |
| Hosted targeted UI (`scripts/verify-india-2027-ui.mjs`) | **36/36 PASS** - all wave 1-6 pages/tabs, zero failed API/page/console errors |
| Hosted reset | V001-V341 clean, demo ready |
| Final clean hosted state | 100 first-page patients, 0 probes, 12 dialysis, 8 oncology, 265 visits, 28 payers, 121 packages, 100 drugs/charges, worklists 200 |

## 4. Issues found and fixed during delivery

1. Duplicate JVM class names across new packages (ABHA link, quality audit/CAPA, AI governance service, security controller) - renamed package-local classes (`PatientAccessAbhaLink`, `QualityClinicalAudit`, `QualityCapaAction`, `AiGovernanceOpsService`, `SecurityResilienceController`).
2. Verification payload mismatches: ABHA status response field is `linkStatus`; immunization create rejects unknown `administeredBy`; work-order create uses `notes`; resolvedAt earlier than server `reportedAt` rejected (`SUPPORTOPS_RESOLVED_BEFORE_REPORTED`) - script aligned to API contract.
3. Support-ops assets/housekeeping list endpoints returned 500 from null String `like concat` JPQL parameters - removed nullable string predicates from JPQL and applied location/area filtering in Kotlin service.

## 5. Residual gaps / blocked external items

- Apollo SOP mapping, role-by-role UAT, clinical safety sign-off, training and hypercare.
- Live ABDM/ABHA, NHCX, PM-JAY/state schemes, TPA, GST/e-invoice, WhatsApp/DLT, IVR, payment gateway, LIS/PACS/RIS, ERP and device integrations (credentials/certification).
- India-region hosting, formal DR/ransomware exercise, third-party VAPT, DPDP audit and penetration-test evidence.
- Apollo legacy migration/dual-run execution and regulator/payer acceptance.
- Wave 6 frontend list filtering controls are minimal; deterministic AI/governance modules require Apollo validation before clinical use.
