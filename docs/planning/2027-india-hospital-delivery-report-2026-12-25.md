# Squamed 2.0 — India 2027 Roadmap Wave 2 Delivery Report

**Report ID:** RPT-008  
**Completed:** 2026-12-25 05:51:36 +08:00 (`2026-12-25T05:51:36.6417291+08:00`)  
**Mode:** Build delivery — end-to-end implementation, deploy and hosted verification  
**Hosted:** https://squamed-2.opraiz.com  
**API Worker:** `a30c8f06-0f0d-4e21-a73d-68d59cb351bf`  
**Web Worker:** `e48d730f-3e25-47b2-a785-a16135bf1418`  
**Commit:** `a262880` (pushed to `main`)  
**Migrations applied:** V313, V314, V315, V316, V317 (hosted reset V001–V317 clean)

---

## 1. Executive summary

Delivered and verified five additional India 2027 modules end-to-end, plus navigation/cockpit wiring and hosted verification:

1. Cath Lab & Interventional Cardiology (CLN-16/GAP-01)
2. Transplant & Organ Donation (CLN-17/IND-08)
3. Revenue Integrity & Daily Reconciliation (IND-16/REV-03/REV-04/REV-15/MISS-06)
4. India Patient Engagement & Communication Hub (IND-21/PAT-02/PAT-07/PAT-10)
5. India Supply Chain Compliance & Vendor Governance (IND-17/REV-11/REV-13)
6. Navigation/role-cockpit wiring for all five modules
7. Verification scripts and evidence

**Honest status:** delivered implementation slice; not Apollo-ready. Apollo SOP/clinical validation, live external credentials, India-region hosting, migration/dual-run and signed UAT remain open/external.

---

## 2. Delivered modules

### 2.1 Cath Lab & Interventional Cardiology — V313
- Backend: `com.squamed.core.cathlab` — protocols (7 seeded), cases (auto `CATH-YYYY-####`), status/report, contrast consent (create/sign), consumables (add/bill with BillingLinkService charge), summary.
- API: `/api/v1/cath-lab` — protocols, cases, status/report, consents, consumables, summary.
- Frontend: `/cath-lab` — tabs Cases, Consents, Consumables, Protocols; summary cards; realtime refresh.
- Events: `cathlab.case_created`, `cathlab.case_status_changed`, `cathlab.case_reported`, `cathlab.consent_signed`, `cathlab.consumable_billed` with `location=CATH_LAB`.
- Tests: frontend cath-lab test 3/3.

### 2.2 Transplant & Organ Donation — V314
- Backend: `com.squamed.core.transplant` — cases (auto `TXP-YYYY-####`, default donor workup steps), NOTTO/brain-death update, workup checklist, immunosuppression plan, follow-up visits, summary.
- API: `/api/v1/transplant` — cases, workup, plans, followups, summary.
- Frontend: `/transplant` — tabs Cases, Workup, Immunosuppression, Follow-up; summary; realtime refresh.
- Events: `transplant.case_created`, `transplant.case_status_changed` with `location=TRANSPLANT`.
- Tests: frontend transplant test 2/2.

### 2.3 Revenue Integrity & Daily Reconciliation — V315
- Backend: `com.squamed.core.revenueintegrity` — daily reconciliation (open/close with billed/collected/stock/variance), waiver request (create/approve/reject), leakage scan/alerts (UNCHARGED_DISPENSE, STOCK_BILL_MISMATCH, UNBILLED_CONSUMABLE, DUPLICATE_CHARGE, PAYMENT_MISMATCH), scheme deductions, summary.
- API: `/api/v1/revenue-integrity` — reconciliation, waivers, leakage, deductions, summary.
- Frontend: `/revenue-integrity` — tabs Reconciliation, Waivers, Leakage alerts, Scheme deductions; INR formatting; realtime refresh.
- Events: `revenue.reconciliation_opened`, `revenue.reconciliation_closed`.
- Tests: frontend revenue-integrity test.

### 2.4 India Patient Engagement Hub — V316
- Backend: `com.squamed.core.patientengage` — DLT/regional templates, patient preferences/opt-in/DND, campaigns (create/run with `{{var}}` rendering, cap 100), message send with mock provider reference, delivery updates, feedback/NPS, summary.
- API: `/api/v1/patient-engage` — templates, preferences, campaigns, messages, feedback, summary.
- Frontend: `/patient-engage` — tabs Templates, Preferences, Campaigns, Messages, Feedback; realtime refresh.
- Events: `patientengage.campaign_run`, `patientengage.message_sent` with `location=PATIENT_ENGAGE`.
- Tests: frontend patient-engage test 3/3.

### 2.5 India Supply Chain Compliance & Vendor Governance — V317
- Backend: `com.squamed.core.supplycompliance` — vendor licences (create/verify expiry status), GeM tenders/bids/award (lowest technically-qualified), cold-chain excursions (create/close), consignment implants (create/issue/bill/return with BillingLinkService charge), summary.
- API: `/api/v1/supply-compliance` — licences, tenders, bids, award, cold-chain, implants, summary.
- Frontend: `/supply-compliance` — tabs Vendor licences, GeM tenders, Cold chain, Consignment implants; realtime refresh.
- Events: `supply.licence_verified`, `supply.tender_awarded`.
- Tests: frontend supply-compliance test 1/1.

### 2.6 Navigation, role scoping and cockpit wiring
- Added `cath-lab`, `transplant`, `revenue-integrity`, `patient-engage`, `supply-compliance` to nav-items, permissions, role allowlists and backend `/api/v1/workspace/cockpit`.
- Updated role allowlists for doctor/nurse/pharmacist/billing/front office/TPA/CMO/COO/dept admin/viewer restrictions.
- Nav tests 24/24 pass.

---

## 3. Verification evidence

| Check | Result |
|---|---|
| Backend `ktlintCheck bootJar` | **BUILD SUCCESSFUL** |
| Web `tsc --noEmit` | **No errors** |
| Web full test suite | **285/285 PASS** (66 files) |
| Hosted wave 2 E2E (`scripts/verify-india-2027-wave2.mjs`) | **54/54 PASS** |
| Hosted targeted UI (`scripts/verify-india-2027-ui.mjs`) | **13/13 PASS** — all wave 1 + wave 2 pages/tabs, zero failed API/page/console errors |
| Hosted reset | V001–V317 clean, demo ready |
| Final clean hosted state | 100 first-page patients, 0 probes, 12 dialysis, 8 oncology, 265 visits, 28 payers, 121 packages, 100 drugs/charges, worklists 200 |

### Hosted wave 2 E2E covered
- Cath lab: protocols, create case, status transitions, report, consent create/sign, consumable add/bill, summary
- Transplant: case create, workup seeded/update, NOTTO update, immunosuppression plan, follow-up, status, summary
- Revenue integrity: summary, reconciliation open/close, waiver create/approve, leakage scan/list, deductions list
- Patient engagement: templates create/activate, preference upsert, message send/delivery, feedback create/ack, summary
- Supply compliance: summary, licence create/verify, GeM tender create/bid/award, cold-chain create/close, consignment implant create/issue/bill
- Permission denial: viewer cath/supply writes denied

---

## 4. Issues found and fixed during delivery

1. **Duplicate Hibernate entity names** (`ContrastConsent`, `TenderBid`) blocked API startup — renamed entity names via `@Entity(name = ...)`.
2. **Duplicate repository bean names** (`ContrastConsentRepository`, `TenderBidRepository`) — renamed to `CathLabContrastConsentRepository` and `SupplyComplianceTenderBidRepository`.
3. **JPQL entity-name resolution** — cath consent query updated to `from CathLabContrastConsent`.
4. **UUID `MIN()` in PostgreSQL** — leakage duplicate-charge query changed to `MIN(id::text)`.
5. **Transaction rollback from best-effort leakage probes** — removed outer `@Transactional` from `scanLeakage` so a failed probe does not roll back successful alert writes.
6. **Deploy retries** — transient Cloudflare/Docker network errors retried; final versions recorded above.
7. **Verification script award role** — tender award executed by admin (requires `supply:approve:tender`) rather than pharmacist.

---

## 5. Remaining / honest gaps

- Apollo SOP mapping, role-by-role UAT and clinical safety sign-off
- Live external certification: ABDM/ABHA, NHCX, PM-JAY/state schemes, TPA, GST/e-invoice, LIS/PACS/RIS, ERP, payments, devices
- India-region hosting/DR, independent VAPT/DPDP audit, Apollo-scale load/soak/chaos
- Legacy migration, dual-run, cutover, training, super-users, hypercare
- Remaining roadmap depth: full RCM/denial/AR, OT/ICU/L&D/NICU/dialysis/oncology/blood-bank depth, patient super-app/WhatsApp/IVR live providers, AI agents, multi-hospital group model, remaining public-health workflows, H2–H4 handoff wiring, remaining IND/CLN/OPS/REV/PAT/AI/INT/ENT/QSR/PRD items
- **No Apollo-readiness claim.**

---

## 6. Report log

| Report | Timestamp | Result |
|---|---|---|
| RPT-008 | 2026-12-25 05:51:36 +08:00 | Five India 2027 wave 2 modules built, deployed and verified; hosted clean state restored |
