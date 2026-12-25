# Squamed 2.0 — India 2027 Roadmap Wave 5 Delivery Report

**Report ID:** RPT-011  
**Completed:** 2026-12-25 23:45:47 +08:00 (`2026-12-25T23:45:47.8572616+08:00`)  
**Hosted:** https://squamed-2.opraiz.com  
**API Worker:** `ed9be91c-ef85-4853-b4ce-523e87dd476f`  
**Web Worker:** `36360adf-2084-4328-880f-0668ca29c403`  
**Commit:** `c820738` (pushed to `main`)  
**Migrations applied:** V329, V330, V331, V332, V333, V334, V335 (hosted reset V001–V335 clean)

## 1. Executive summary

Delivered and verified wave 5 end-to-end with parallel agents:

1. Community & Outreach / Referral Network (IND-22) — V329
2. Infection Control & AMR / BMW (IND-12/CLN-23/QSR-03) — V330
3. Diagnostics India Depth — NABL/EQAS, home collection, outsourced, AMC, traceability, critical closure (IND-10/CLN-01/CLN-21) — V331
4. Pharmacy Compliance Depth — PvPI ADR, recalls, quarantine, controlled audits, generic substitution, cold chain (IND-11) — V332
5. Legacy Migration & Dual-Run Workbench (PRD-03/IND-24/MISS-09) — V333
6. AI Operations & Revenue Agents (AI-07/AI-09/AI-10/AI-15) — V334 (+ V335 audit-column fix)
7. Navigation/role cockpit wiring for all six modules
8. Verification scripts and evidence

**Honest status:** implementation slice delivered and verified; not Apollo-ready. Apollo SOP/clinical sign-off, live external certification, India-region hosting, migration/dual-run and signed UAT remain open/external.

## 2. Delivered modules

### 2.1 Community & Outreach / Referral Network — V329
- Schema `communityops`: outreach_camp, screening_record, home_care_visit, referral_partner, referral_tracking.
- API `/api/v1/community-ops`: camps, screenings, home visits, partners, referrals, summary.
- Frontend `/community-ops`: Camps, Screenings, Home care, Referral partners, Referral tracking.
- Events: `communityops.camp_completed`, `communityops.referral_accepted` (`location=COMMUNITY`).
- Frontend test PASS.

### 2.2 Infection Control & AMR / BMW — V330
- Schema `infectionops`: hai_surveillance, isolation_precaution, amr_stewardship, bmw_record, needle_stick_exposure, disinfection_audit.
- API `/api/v1/infection-ops`: HAI, isolation, AMR, BMW, needle-stick, disinfection audits, summary.
- Frontend `/infection-ops`: HAI surveillance, Isolation, AMR stewardship, BMW, Needle-stick, Disinfection audits.
- Events: `infectionops.hai_confirmed`, `infectionops.exposure_reported` (`location=INFECTION_CONTROL`).
- Frontend test PASS.

### 2.3 Diagnostics India Depth — V331
- Schema `diagnosticsops`: eqas_record, home_collection, outsourced_lab, analyzer_amc, sample_traceability, critical_result_closure.
- API `/api/v1/diagnostics-ops`: EQAS, home collections, outsourced lab, analyzer AMC, traceability, critical-result closures, summary.
- Frontend `/diagnostics-ops`: EQAS, Home collection, Outsourced lab, Analyzer AMC, Traceability, Critical closures.
- Events: `diagnosticsops.eqas_unacceptable`, `diagnosticsops.critical_result_called` (`location=DIAGNOSTICS`).
- Frontend test PASS.

### 2.4 Pharmacy Compliance Depth — V332
- Schema `pharmacyops`: adr_report, drug_recall, expiry_quarantine, controlled_substance_audit, generic_substitution, cold_chain_log.
- API `/api/v1/pharmacy-ops`: ADR/PvPI, recalls, expiry quarantine, controlled audits, generic substitution, cold chain, summary.
- Frontend `/pharmacy-ops`: ADR/PvPI, Recalls, Expiry quarantine, Controlled audits, Generic substitution, Cold chain.
- Events: `pharmacyops.adr_submitted`, `pharmacyops.recall_opened`, `pharmacyops.cold_chain_excursion` (`location=PHARMACY`).
- Frontend test 2/2.

### 2.5 Legacy Migration & Dual-Run Workbench — V333
- Schema `migrationops`: source_mapping, migration_batch, migration_row_error, dual_run_comparison, cutover_checklist, rollback_plan.
- API `/api/v1/migration-ops`: mappings, batches, row errors, dual-run, cutover, rollback plans, summary.
- Frontend `/migration-ops`: Source mappings, Batches, Row errors, Dual-run comparison, Cutover checklist, Rollback plans.
- Events: `migrationops.batch_completed`, `migrationops.dual_run_variance` (`location=MIGRATION`).
- Frontend test PASS.

### 2.6 AI Operations & Revenue Agents — V334 + V335
- Schema `aiops`: ops_insight, ops_agent_run, ops_agent_audit.
- API `/api/v1/ai-ops`: deterministic agent runs (DENIAL_RISK, NO_SHOW, BED_FORECAST, OT_UTILISATION, INVENTORY, COLLECTION, CODING), insights list/status, runs, audit, summary.
- Frontend `/ai-ops`: Insights, Run agents, Runs, Audit.
- Events: `aiops.agent_run_completed` (`location=AI`).
- V335 adds missing `created_by`/`updated_by` columns on `aiops.ops_agent_run` to satisfy BaseEntity validation.
- Frontend test PASS.

### 2.7 Navigation/role cockpit wiring
- Added `community-ops`, `infection-ops`, `diagnostics-ops`, `pharmacy-ops`, `migration-ops`, `ai-ops` to nav, permissions, role allowlists and backend cockpit.
- Nav tests 24/24 pass.

## 3. Verification evidence

| Check | Result |
|---|---|
| Backend `bootJar` | **BUILD SUCCESSFUL** |
| Web `tsc --noEmit` | **No errors** |
| Web full test suite | **318/318 PASS** (83 files) |
| Hosted wave 5 E2E (`scripts/verify-india-2027-wave5.mjs`) | **69/69 PASS** |
| Hosted targeted UI (`scripts/verify-india-2027-ui.mjs`) | **30/30 PASS** — all wave 1–5 pages/tabs, zero failed API/page/console errors |
| Hosted reset | V001–V335 clean, demo ready |
| Final clean hosted state | 100 first-page patients, 0 probes, 12 dialysis, 8 oncology, 265 visits, 28 payers, 121 packages, 100 drugs/charges, worklists 200 |

## 4. Issues found and fixed during delivery

1. JPA schema validation failure `aiops.ops_agent_run` missing `created_by`/`updated_by` — fixed with V335 migration.
2. Diagnostics EQAS/home-collection/traceability list 500 from null-parameter JPQL — switched to repository `findAll()` filtering/sorting.
3. BMW verification used nurse lacking `infectionops:manage:bmw` — verification script uses admin for BMW create (role separation preserved).
4. Transient harness agent errors / Docker engine restart / Gradle offline cache issue — retried; rebuilt jar online; final versions recorded.
5. Post-deploy cold start caused one transient UI text check failure — rerun passed 30/30.

## 5. Remaining / honest gaps

- Apollo SOP mapping, role-by-role UAT, clinical safety sign-off.
- Live external certification: ABDM/ABHA, NHCX, PM-JAY/state schemes, TPA, GST/e-invoice, LIS/PACS/RIS, ERP, payments, WhatsApp/DLT/IVR, devices.
- India-region hosting/DR, independent VAPT/DPDP audit, Apollo-scale load/soak/chaos.
- Legacy migration execution/dual-run with Apollo data, cutover, training, super-users, hypercare.
- Remaining roadmap depth: patient super-app live channels, remaining public-health workflows, remaining AI agents, remaining IND/CLN/OPS/REV/PAT/AI/INT/ENT/QSR/PRD items.
- **No Apollo-readiness claim.**

## 6. Report log

| Report | Timestamp | Result |
|---|---|---|
| RPT-011 | 2026-12-25 23:45:47 +08:00 | Six India 2027 wave 5 modules built, deployed and verified; hosted clean state restored |
