# Squamed 2.0 — India 2027 Roadmap Wave 3 Delivery Report

**Report ID:** RPT-009  
**Completed:** 2026-12-25 13:05:34 +08:00 (`2026-12-25T13:05:34.3501315+08:00`)  
**Hosted:** https://squamed-2.opraiz.com  
**API Worker:** `abfc26ce-2df2-49e7-b6bd-54a75b67c01c`  
**Web Worker:** `a4f02f5f-a559-45b3-9e1a-30a1ef04d1f8`  
**Commit:** `e22b833` (pushed to `main`)  
**Migrations applied:** V318, V319, V320, V321, V322 (hosted reset V001–V322 clean)

## 1. Executive summary

Delivered and verified wave 3 end-to-end with parallel agents:

1. India Payer/Scheme RCM, Denial & AR Workbench (REV-09/IND-15/B4/B7) — V318
2. Maternity / L&D / NICU India Depth (IND-04/IND-05/CLN-09/CLN-10) — V319
3. Blood Bank / Transfusion / Hemovigilance (IND-09/CLN-18) — V320
4. ICU / Critical Care Depth (CLN-05/IND-06/OPS-02) — V321
5. Multi-Hospital Group Operations & Shared Services (ENT-01/ENT-02/ENT-03/IND-23) — V322
6. H2–H4 automatic cross-department handoff wiring (OP→lab/radiology/pharmacy, ward/OT→ICU/ward, discharge→MRD)
7. Navigation/role cockpit wiring for all five new modules
8. Verification scripts and evidence

**Honest status:** implementation slice delivered and verified; not Apollo-ready. Apollo SOP/clinical sign-off, live external certification, India-region hosting, migration/dual-run and signed UAT remain open/external.

## 2. Delivered modules

### 2.1 RCM / Denial / AR Workbench — V318
- Schema `rcmops`: scheme_program (7 seeded: PM_JAY, CGHS, ESIC, ECHS, STATE_SCHEME, CORPORATE, TPA), preauth_request, claim_submission, denial_appeal, ar_followup.
- API `/api/v1/rcm-ops`: schemes, preauth create/status, claims create/status/settle, appeals create/decision, AR create/status, summary.
- Frontend `/rcm-workbench`: Schemes, Preauth, Claims, Denials & appeals, AR follow-up; summary cards; Can-gated actions.
- Events: `rcmops.preauth_updated`, `rcmops.claim_updated`, `rcmops.appeal_decided` (`location=RCM`).
- Frontend test 2/2.

### 2.2 Maternity / L&D / NICU — V319
- Schema `maternityops`: high_risk_pregnancy, partogram_record, delivery_record, mtp_record, nicu_admission.
- API `/api/v1/maternity-ops`: pregnancies, partogram, deliveries, MTP/PCPNDT, NICU/SNCU, summary.
- Frontend `/maternity-ops`: tabs High-risk pregnancy, Partogram, Deliveries, MTP/PCPNDT, NICU/SNCU; realtime refresh.
- Events: `maternityops.risk_pregnancy_recorded`, `maternityops.delivery_recorded`, `maternityops.nicu_updated` (`location=MATERNITY`).
- Frontend test 2/2.

### 2.3 Blood Bank / Transfusion / Hemovigilance — V320
- Schema `transfusion`: donor, donation, component_unit, crossmatch_request, transfusion_reaction.
- API `/api/v1/transfusion`: donors, donations, components, crossmatch result/issue, reactions, summary.
- Frontend `/transfusion`: tabs Donors, Donations, Components, Crossmatch & issue, Reactions.
- Events: `transfusion.donation_recorded`, `transfusion.component_issued`, `transfusion.reaction_reported` (`location=BLOOD_BANK`).
- Frontend test 2/2.

### 2.4 ICU / Critical Care Depth — V321
- Schema `criticalcare`: icu_flow_sheet, ventilator_record, infusion_record, news_score, code_blue_event.
- API `/api/v1/critical-care`: flowsheets, ventilators, infusions (start/stop), NEWS/MEWS (create/ack), code blue (call/update), summary.
- Frontend `/critical-care`: tabs Flowsheets, Ventilator, Infusions, NEWS/MEWS, Code blue.
- Events: `criticalcare.news_recorded`, `criticalcare.code_blue_called` (`location=ICU`).
- Frontend test 3/3.

### 2.5 Multi-Hospital Group Operations — V322
- Schema `groupops`: inter_branch_transfer, central_contract, shared_service_request, group_benchmark.
- API `/api/v1/group-ops`: transfers, contracts, shared services, benchmarks, summary.
- Frontend `/group-ops`: tabs Transfers, Central contracts, Shared services, Benchmarks.
- Events: `groupops.transfer_requested`, `groupops.contract_activated` (`location=GROUP`).
- Frontend test PASS.

### 2.6 H2–H4 automatic handoff wiring
- `HandoffService.create` dedupe key prevents duplicate handoffs.
- Lab order create → `OPD -> LABORATORY` handoff.
- Radiology order create → `OPD -> RADIOLOGY` handoff.
- Outpatient/telemedicine prescribe → `OPD -> PHARMACY` handoff.
- Admission transfer → `WARD -> ICU/WARD` handoff.
- Admission discharge → `IPD -> MRD` handoff.
- Surgery post-op ICU/ward destination → `OT -> ICU/WARD` handoff.
- Verification script `scripts/verify-handoff-automation.mjs` **12/12 PASS**.

### 2.7 Navigation/role cockpit wiring
- Added `rcm-workbench`, `maternity-ops`, `transfusion`, `critical-care`, `group-ops` to nav-items, permissions, role allowlists and backend `/api/v1/workspace/cockpit`.
- Nav tests 24/24 pass.

## 3. Verification evidence

| Check | Result |
|---|---|
| Backend `ktlintCheck bootJar` | **BUILD SUCCESSFUL** |
| Web `tsc --noEmit` | **No errors** |
| Web full test suite | **295/295 PASS** (71 files) |
| Hosted wave 3 E2E (`scripts/verify-india-2027-wave3.mjs`) | **54/54 PASS** |
| Hosted targeted UI (`scripts/verify-india-2027-ui.mjs`) | **18/18 PASS** — all wave 1/2/3 pages and tabs, zero failed API/page/console errors |
| Hosted handoff automation (`scripts/verify-handoff-automation.mjs`) | **12/12 PASS** |
| Hosted reset | V001–V322 clean, demo ready |
| Final clean hosted state | 100 first-page patients, 0 probes, 12 dialysis, 8 oncology, 265 visits, 28 payers, 121 packages, 100 drugs/charges, worklists 200 |

## 4. Issues found and fixed during delivery

1. Duplicate Hibernate entity/repository names (`ArFollowup`, `DeliveryRecord`, `NicuAdmission`, `InfusionRecord`) — renamed to unique `RcmArFollowup`, `MaternityDeliveryRecord`, `MaternityNicuAdmission`, `CriticalInfusionRecord` and matching repositories/JPQL.
2. Maternity partogram/deliveries list and summary 500 due null-parameter JPQL Instant filters — switched to repository findAll + in-memory filtering/sorting.
3. Critical-care flowsheet list 500 due same null-parameter Instant query — switched to findAll + filtering.
4. Verification script hospital fetch used hospital admin (no hospital-config read) — switched to super admin for hospital list.
5. Deploy/network transient retries handled; final versions recorded above.

## 5. Remaining / honest gaps

- Apollo SOP mapping, role-by-role UAT, clinical safety sign-off.
- Live external certification: ABDM/ABHA, NHCX, PM-JAY/state schemes, TPA, GST/e-invoice, LIS/PACS/RIS, ERP, payments, WhatsApp/DLT/IVR, devices.
- India-region hosting/DR, independent VAPT/DPDP audit, Apollo-scale load/soak/chaos.
- Legacy migration, dual-run, cutover, training, super-users, hypercare.
- Remaining roadmap depth: full OT/dialysis/oncology/blood-bank clinical depth beyond new modules, patient super-app live channels, AI agents, remaining public-health workflows, remaining IND/CLN/OPS/REV/PAT/AI/INT/ENT/QSR/PRD items.
- **No Apollo-readiness claim.**

## 6. Report log

| Report | Timestamp | Result |
|---|---|---|
| RPT-009 | 2026-12-25 13:05:34 +08:00 | Five India 2027 wave 3 modules + handoff automation built, deployed and verified; hosted clean state restored |
