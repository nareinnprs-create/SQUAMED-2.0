# Squamed 2.0 — India 2027 Module Delivery Report

**Report ID:** RPT-007  
**Started:** 2026-12-24 18:40:24 +08:00 (`2026-12-24T18:40:24.7069623+08:00`)  
**Completed:** 2026-12-24 20:45:37 +08:00 (`2026-12-24T20:45:37.6310738+08:00`)  
**Mode:** Build delivery — end-to-end implementation, deploy and hosted verification  
**Hosted:** https://squamed-2.opraiz.com  
**API Worker:** `371ed6e9-ff73-41c7-9c14-c305b8415eee`  
**Web Worker:** `6b140df8-e02b-4403-be66-12935ecc8509`  
**Commit:** `1dfcf5c` (pushed to `main`)  
**Migrations applied:** V308, V309, V310, V311, V312 (hosted reset V001–V312 clean)

---

## 1. Executive summary

Delivered and verified five parallel India 2027 workstreams end-to-end, plus navigation/role-cockpit integration and hosted verification scripts:

1. India Public Health & National Programs module (IND-01/IND-02/IND-03)
2. India Emergency Depth module — 13 protocols + application checklists (IND-06/CLN-03/MISS-05)
3. Hospital Command Centre / real-time digital twin overview (OPS-13/DIF-04/MISS-04)
4. India HR statutory payroll pack — PF/ESI/PT/TDS/gratuity/bonus/returns (IND-18)
5. Configuration Studio — versioned form/order-set/rule/print/workflow templates (FND-12/PRD-01/MISS-15)
6. Navigation, role allowlists and backend cockpit wiring for the new modules
7. Verification scripts and evidence: `scripts/verify-india-2027-modules.mjs`, `scripts/verify-india-2027-ui.mjs`

**Honest status:** this is a delivered implementation slice of the approved 2027 roadmap, not Apollo readiness. Apollo SOP mapping, clinical safety sign-off, live external credentials/certification, India-region hosting, migration/dual-run and signed Apollo UAT remain open/external.

---

## 2. Delivered modules

### 2.1 India Public Health & National Programs (IND-01/02/03)

- Migration: `V308__india_public_health_national_programs.sql`
- Backend: `com.squamed.core.publichealth` (`PublicHealthController`, service, entities, repositories, DTOs)
- API: `/api/v1/public-health` — diseases master, notifiable cases (report/notify/status/summary), outbreak alerts (list/create/close), national programs master, program enrollments (list/create/status update)
- Seed data: 22 Indian notifiable diseases; 10 national programs (NTEP, HIV_ICTC, NP_NCD, NPPCD, NMHP_TELE_MANAS, PMNDP_DIALYSIS, SICKLE_CELL, THALASSEMIA, RARE_DISEASE, UIP)
- Events: `publichealth.case_reported`, `publichealth.case_notified`, `publichealth.outbreak_detected` with location `PUBLIC_HEALTH`
- Frontend: `/public-health` — tabs Notifiable cases, Outbreaks, National programs; summary cards; report/notify/enroll/close actions
- Tests: `apps/web/src/app/(app)/public-health/workspace.test.tsx`

### 2.2 India Emergency Depth (IND-06/CLN-03/MISS-05)

- Migrations: `V309__india_emergency_depth.sql`, `V312__india_protocol_application_table.sql`
- Backend: `com.squamed.core.emergency` India protocol additions (`IndiaEmergencyProtocolController`, service, entities, repositories, DTOs)
- API: `/api/v1/emergency/india` — protocol templates (13), detail, apply, applications list, step update, complete, cancel
- Protocols seeded: SNAKE_BITE, RABIES, POISONING, HEATSTROKE, DROWNING, ELECTROCUTION, STROKE, STEMI, TRAUMA, OBSTETRIC_EMERGENCY, NEONATAL_EMERGENCY, MASS_CASUALTY, UNKNOWN_PATIENT
- Events: `emergency.protocol_applied` with location `EMERGENCY`
- Frontend: Emergency workspace tab **India protocols** (`IndiaEmergencyProtocolsPanel.tsx`)
- Tests: `apps/web/src/app/(app)/emergency/india-protocols.test.tsx`; existing emergency workspace tests

### 2.3 Hospital Command Centre (OPS-13/DIF-04/MISS-04)

- Backend: `com.squamed.core.commandcentre` (`CommandCentreController`, service, DTOs)
- API: `GET /api/v1/command-centre/overview?hospitalId=`, `GET /api/v1/command-centre/alerts`
- Sections: beds, emergency, OT, handoffs, pharmacy/satellite stock, billing, quality, worklists, prioritized alerts
- Frontend: `/command-centre` — KPI cards, alerts, department handoff workload, realtime refresh
- Tests: backend `CommandCentreServiceTest` 3/3; frontend `command-centre/workspace.test.tsx` 2/2

### 2.4 India HR Statutory Payroll (IND-18)

- Migration: `V310__india_hr_statutory_payroll.sql`
- Backend: `com.squamed.core.hr` statutory additions (`HrStatutoryPayrollController`, service, calculator, entities, repositories, DTOs)
- API: `/api/v1/hr/statutory` — payroll calculate, list, finalize; statutory returns generate/list/file
- Calculations: PF 12% employee/employer on basic+DA; ESI 0.75%/1.75% when gross ≤ ₹21,000; PT state slab map; TDS new-regime estimate; gratuity provision 4.81%; bonus; net pay
- Events: `hr.statutory_return_generated`
- Frontend: HR workspace tab **India statutory payroll (PF/ESI/PT/TDS)** (`HrIndiaStatutoryPayrollPanel.tsx`)
- Tests: backend `HrStatutoryPayrollCalculatorTest` 3/3; frontend `hr/hr-statutory.test.tsx`

### 2.5 Configuration Studio (FND-12/PRD-01/MISS-15)

- Migration: `V311__configuration_studio.sql`
- Backend: `com.squamed.core.configstudio` (`ConfigStudioController`, service, entity, repository, DTOs)
- API: `/api/v1/config-studio` — list/filter, detail, history, create draft, update draft, publish (archives prior published), clone/rollback draft, delete draft
- Categories: FORM, ORDER_SET, RULE, PRINT, WORKFLOW; versioned per hospital/key; JSON object validation
- Events: `config.template_created`, `config.template_published`, `config.template_cloned` with location `CONFIG`
- Frontend: `/config-studio` — category/status filters, template table, create/edit JSON modal, publish, clone, delete, history
- Tests: `config-studio/workspace.test.tsx` 2/2

### 2.6 Navigation and role-cockpit wiring

- `apps/web/src/lib/nav-items.ts`: added `command-centre`, `public-health`, `config-studio`
- `apps/web/src/lib/nav-entitlements.ts`: permissions for new modules (`report:read:report`, `publichealth:read:case`, `config:read:studio`)
- `apps/web/src/lib/role-cockpits.ts`: role allowlists updated for doctor/nurse/quality/viewer/admin/exec/TPA/pharmacy
- `backend/.../workspace/service/WorkspaceCockpitService.kt`: matching backend cockpit modules and role allowlists; config-studio excluded from read-only viewer
- `apps/web/src/lib/nav-entitlements.test.ts`: updated TPA/unknown-role expectations; 24/24 pass

---

## 3. Verification evidence

| Check | Result |
|---|---|
| Backend `ktlintCheck bootJar` | **BUILD SUCCESSFUL** |
| Backend targeted tests | **17/17 PASS** — CommandCentre 3, HR calculator 3, RealtimeEventFilter 6, WorkspaceCockpit 5 |
| Web `tsc --noEmit` | **No errors** |
| Web test suite | **275/275 PASS** (61 files) |
| Hosted module E2E (`scripts/verify-india-2027-modules.mjs`) | **33/33 PASS** |
| Hosted targeted UI (`scripts/verify-india-2027-ui.mjs`) | **8/8 PASS** — command-centre, public-health, config-studio, emergency India protocols tab, HR statutory payroll tab; no failed API/page/console errors |
| Hosted reset | V001–V312 clean, demo ready |
| Final clean hosted state | 100 first-page patients, 0 probes, 12 dialysis, 8 oncology, 265 visits, 28 payers, 121 packages, 100 drugs/charges, worklists 200 |

### Hosted module E2E covered

- Public health: disease master, report case, IDSP/IHIP notification, case summary, outbreak create/close, program master, enrollment create/status update
- Emergency protocols: 13 templates, snake-bite detail, apply, step completion, application completion
- HR statutory: payroll calculation, PF/net checks, finalize, PF return generate, file return
- Config studio: create draft, update, publish, clone version, history, viewer write denial
- Command centre: overview payload + alerts endpoint

---

## 4. Issues found and fixed during delivery

1. **Duplicate JPA table mapping** — new India protocol application entity initially mapped the legacy `emergency.protocol_application` table (also mapped by V270 entity), causing `GET /emergency/india/applications` 500. Fixed with `V312__india_protocol_application_table.sql` and dedicated `emergency.india_protocol_application` mapping.
2. **JPQL null-parameter search query** — replaced with derived repository query + in-memory optional filtering for reliability.
3. **Verification script step index** — corrected to 1-based protocol step numbering (1..n), matching seeded template steps.
4. **Deploy retries** — Cloudflare/Docker transient network failures retried successfully; final API/web versions recorded above.

---

## 5. Remaining / honest gaps

Delivered: the five modules and verification slice above. Not yet delivered from the 160+ roadmap tracker:

- Apollo SOP mapping, Apollo role-by-role UAT, clinical safety sign-off
- Live external certification: ABDM/ABHA, NHCX, PM-JAY/state schemes, TPA, GST/e-invoice, LIS/PACS/RIS, ERP, payments, devices
- India-region hosting/DR, independent VAPT/DPDP audit, load/soak/chaos at Apollo scale
- Legacy data migration/dual-run/cutover, training/super-users/hypercare
- Remaining roadmap items: full RCM/denial/AR, OT/ICU/L&D/NICU/dialysis/oncology/cath-lab/blood-bank depth, HR/payroll filing integrations, patient super-app/WhatsApp/IVR, AI agents, multi-hospital group model, remaining public-health national program workflows
- H2–H4 handoff wiring beyond ED→IPD

**No Apollo-readiness claim is made.** The tracker remains the source of truth for approval and closure.

---

## 6. Report log

| Report | Timestamp | Result |
|---|---|---|
| RPT-007 | 2026-12-24 20:45:37 +08:00 | Five India 2027 modules built, deployed and verified; hosted clean state restored |
