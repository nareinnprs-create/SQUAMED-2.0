# Role, department and satellite-stock scope matrix

**Purpose:** approved target for role cockpits, department ownership, satellite-stock locations, key actions and handoffs for the Apollo-grade pilot.

**Sources inspected:** `docs/demo-accounts.json` (37 demo seats), `apps/web/src/lib/role-cockpits.ts` (uncommitted), `backend/squamed-core/src/main/kotlin/com/squamed/core/workspace/service/WorkspaceCockpitService.kt` (uncommitted), migrations `V1`, `V36`, `V38`, `V59`, `V73`, `V75`, `V90`–`V93`, `V97`, `V98`, `V100`, `V102`, `V106`, `V143`, `V255`, `V266`–`V303`, and untracked `V304__satellite_stock_locations.sql` / `V305__cross_department_handoffs.sql`.

**Status rule:** role cockpits and nav allowlists are **UX only**. Every action must be enforced server-side by permission + hospital + department/location scope + role. Uncommitted cockpit code is In progress, not delivered.

## 1. Pilot role matrix (requested seats)

| Role code | Seed / demo source | Department | Visible modules (cockpit allowlist; backend may add modules) | Satellite stock location(s) | Key actions (permission examples) | Handoffs |
|---|---|---|---|---|---|---|
| `READ_ONLY_VIEWER` | V1; `viewer@demo` | Audit / read-only | dashboard, worklists, patients, appointments, reception, queue, emergency, laboratory, radiology, pharmacy, billing, ward, nursing, surgery, icu, maternity, paediatrics, dialysis, oncology, blood-bank, insurance, finance, quality, audit, communication, telemedicine | `MAIN` default; read-only stock views only | Read-only clinical/ops surfaces; every write denied (reported `36/36` role-write matrix includes viewer refusal) | Read handoff if granted by V305; no create/accept/complete |
| `DOCTOR` | V1; `doctor@demo` | Medical / Clinical | dashboard, worklists, patients, appointments, consult, orders, ward, nursing, emergency, laboratory, radiology, pharmacy, surgery, icu, maternity, paediatrics, dialysis, oncology, telemedicine, ai, scribe, communication (+ backend: blood-bank, downtime, queue, wallboard, settings) | `MAIN` default; ED/ICU/OT by assigned department (target) | Patient read/write, encounter, notes, orders, prescriptions, med-safety check/override, lab/radiology read, handoff read/write/accept (V305) | OP→diagnostics/pharmacy; ED→IPD; ward→OT/ICU; discharge/MRD |
| `NURSE` | V1; `nurse@demo` | Nursing | worklists, patients, ward, nursing, emergency, laboratory, radiology, pharmacy, surgery, icu, maternity, paediatrics, dialysis, oncology, blood-bank, communication, tasks (+ backend: dashboard, queue, consult, orders, appointments, wallboard, therapy, ai, scribe, settings) | `MAIN` default; ward/ICU/OT/ED by assignment (target) | eMAR/BCMA administer/omit, vitals, assessments, care plans, handover, emergency write, handoff read/write/accept (V305) | Ward→OT/ICU; ED→IPD; ward→pharmacy satellite; discharge |
| `PHARMACIST` | V1; `pharmacy@demo` | Pharmacy | worklists, handoffs, pharmacy, procurement, master-data, patients, billing, communication (+ backend: dashboard, orders, ward, laboratory, radiology, emergency, oncology, tasks, ai, scribe, settings) | Frontend role cockpit (uncommitted): `MAIN` + all V304 satellites (`EMERGENCY`, `OT`, `ICU`, `DIALYSIS`, `ONCOLOGY_DAYCARE`, `CATH_LAB`, `LABOUR_ROOM`, `NICU`, `WARD`, `CSSD`). Backend `WorkspaceCockpitService` still returns only `MAIN`, `OPD`, `IPD`, `EMERGENCY`, `OT`, `ICU`; no location enforcement in service. | Pharmacy stock read, dispense, OPD sale, return, satellite manage/transfer/dispense (V304, untracked), NDPS/Schedule H registers | Accept OP→pharmacy; accept satellite replenishment/indent; no department-owned inbox yet |
| `CASHIER` | V1; `cashier@demo` | Billing / Finance | worklists, patients, reception, queue, billing, insurance, pharmacy, communication (+ backend: dashboard, tasks) | `MAIN` | Collect payment, invoice read, credit ledger, credit-note approval (V242), emergency read | Read handoff (V305); diagnostics→billing and discharge→billing collection |
| `BILLING_STAFF` | V1; `billing@demo` | Billing / Finance | worklists, patients, reception, queue, billing, insurance, pharmacy, communication (+ backend: dashboard, tasks) | `MAIN` | Charges, invoices, payments, refunds, TPA context, handoff read/accept (V305) | Accept diagnostics→billing; discharge final bill; TPA packet |
| `BILLING_SUPERVISOR` | V73; `billing.supervisor@demo` | Billing / Finance | Billing modules + finance, audit | `MAIN` | Discounts above threshold, credit notes, refunds, integrity scan/review | Billing/finance escalation; audit review |
| `RECEPTIONIST` | V1; `reception@demo` | Reception / Front office | worklists, patients, appointments, reception, queue, emergency, billing, communication (+ backend: dashboard, pharmacy, wallboard, insurance, tasks, settings) | `MAIN` | Patient register/write, visit/OPD/fee/referral, scheduling OPD/roster, emergency read/write, card print | Handoff read/write (V305); no accept permission |
| `TPA_INSURANCE_DESK` | V286; not in `demo-accounts.json` | Insurance / TPA desk | worklists, patients, insurance, billing, communication (+ backend: dashboard, appointments, tasks, settings) | `MAIN` | Insurance claim read/manage, RCM manage, billing invoice read, admission read, admission RCM read (V301), patient read | Read handoff (V305); preauth/claim packet from ward/ED/billing; settlement to finance |
| **ED (composite; no seeded `EMERGENCY_*` role)** | `DOCTOR`, `NURSE`, `RMO`, `RECEPTIONIST`, `AMBULANCE_EMT`, `SECURITY_OFFICER`; `EMERGENCY_PHYSICIAN`/`EMERGENCY_NURSE` referenced only in V305 and not seeded | Emergency | emergency, patients, ward, nursing, lab, radiology, surgery, icu, tasks, communication (+ role-specific) | `EMERGENCY` for `AMBULANCE_EMT`, `SECURITY_OFFICER`; `MAIN` for composite doctor/nurse today; target: assigned ED/EMERGENCY | ED registration/triage/MLC/EMS/trauma/protocols/cashless; emergency write; handoff create/accept by seeded composite roles | ED→IPD/WARD; ED→pharmacy satellite; ED→lab/radiology; ED→OT/ICU; mass casualty |
| **OT (composite)** | `SURGEON` (V36), `ANAESTHESIOLOGIST` (V38), `OT_TECHNICIAN` (V286), `CSSD_TECHNICIAN` (V92) | Surgery / OT | surgery, cssd, patients, ward/nursing/icu, worklists, tasks, communication (+ surgeon/anaesthetist clinical modules) | `SURGEON` `OT`; `ANAESTHESIOLOGIST` `OT`,`ICU`; `OT_TECHNICIAN` `OT`; `CSSD_TECHNICIAN` `OT` (role cockpit, uncommitted) | Surgery schedule, WHO checklist, intra/post-op, anaesthesia record, PACU, CSSD cycle/tray issue-return, implant trace | Surgeon: read/write/accept; OT tech: read/accept; CSSD: read? (V305 grants only CSSD? no CSSD grant in V305); anaesthetist has no V305 handoff grant (gap) |
| **ICU (composite; no seeded `ICU_*` role)** | `ANAESTHESIOLOGIST`, `DOCTOR`, `NURSE` with `icu:*`; `ICU_PHYSICIAN`/`ICU_NURSE`/`INTENSIVIST` referenced only in V305/WorkspaceCockpitService, not seeded | Critical care | icu, ward, nursing, patients, orders, laboratory, radiology, surgery, tasks, communication | `ANAESTHESIOLOGIST` `ICU`; actual `DOCTOR`/`NURSE` default `MAIN`; target: assigned ICU | ICU flowsheet, fluid balance, ventilation, infusions, severity, critical alerts, accept handoff (only unseeded ICU roles have V305 accept grants) | Ward/OT→ICU; ICU→ward/discharge; critical alert escalation |
| **LAB (composite)** | `LAB_TECHNICIAN` (V1), `PATHOLOGIST` (V1), `PHLEBOTOMIST` (V286), `BLOOD_BANK_TECHNICIAN` (V286) | Laboratory / Pathology / Blood bank | worklists, patients, laboratory, orders, communication, tasks; pathologist + quality; backend lab adds ward/consult; blood bank tech adds blood-bank | `MAIN` | Collect/receive/result entry, verify/release (segregation), critical result, blood crossmatch/issue/transfusion; handoff read/accept (lab tech, pathologist) | OP/ED/ward→lab; lab→billing; critical→doctor escalation; blood bank→OT/ED/ward |
| **RADIOLOGY (composite)** | `RADIOLOGIST` (V1), `RADIOLOGY_TECHNICIAN` (V143) | Radiology | worklists, patients, radiology, orders, communication, tasks; radiologist backend + imaging-ai, consult | `MAIN` | Worklist, study acquisition, reporting, critical findings, handoff read (radiologist) / read+accept (technician) | OP/ED/ward→radiology; radiology→billing; critical→doctor escalation |
| `HOSPITAL_ADMIN` | V1; `hospital.admin@demo` | Hospital administration | All modules except platform-ops, developer, marketplace (cockpit); backend ADMIN_MODULES = all | `MAIN` | Config, staff, billing, reports, scheduling, master data, handoff all (V305) | Escalation owner for all departments; statutory/audit sign-off |
| `DEPARTMENT_ADMIN` | V1; `dept.admin@demo` | Department administration | dashboard, worklists, patients, appointments, reception, queue, consult, orders, ward, billing, communication, workflow, hr, master-data, hospital-config, audit, quality, tasks | `MAIN` default; target: own department only | Department config, staff, patients, audit; no V305 handoff grant (gap) | Department inbox owner (target); escalation to hospital admin |
| `GROUP_ADMIN` | V90; `group.admin@demo` | Group administration | dashboard, worklists, patients, group, bi, finance, audit, hospital-config, master-data, communication | `MAIN` | Multi-hospital config, consolidation, referrals | Cross-hospital referral; group escalation |
| `SYSTEM_ADMIN` | V1; `sysadmin@demo` | IT / platform administration | All (`*`); backend ADMIN_MODULES | `MAIN` + all locations as platform admin | Platform config, identity, security policy, observability, all V304 satellite perms, V303 OPD pharmacy read; tenant writes require explicit tenant pin (reported platform-admin tenant-scope limit) | Platform escalation; all V305 handoff grants; not a clinical approver |
| `HR_ADMIN` | V91; `hr@demo` | Human resources | worklists, hr, master-data, audit, communication, tasks (+ backend: dashboard, settings) | `MAIN` | Employee records, rosters, leave, attendance, payroll, credentialing, organogram, consultant payouts | Credentialing/roster handoff to department heads/medical admin (not yet a V305 handoff type); no V305 grant |

## 2. Additional seeded roles (all must remain permission-enforced)

| Role code | Department (cockpit/backend) | Primary modules | Notes |
|---|---|---|---|
| `SURGEON`, `ANAESTHESIOLOGIST` | OT / Anaesthesia | surgery, icu, blood-bank, clinical modules | See OT/ICU composites |
| `RMO`, `RESIDENT_DOCTOR`, `VISITING_CONSULTANT` | Emergency / Clinical | Doctor modules; RMO has emergency write | Not in `demo-accounts.json`; seeded in V286 |
| `ADMISSION_DISCHARGE_DESK` | Admission | worklists, patients, ward, reception, queue, billing, insurance, communication | V286; no V305 handoff grant |
| `PHARMACY_ASSISTANT` | Pharmacy | worklists, pharmacy, patients, billing, communication | V286; V304 grants only PHARMACIST/ADMIN, not assistant (gap) |
| `OT_TECHNICIAN` | Surgery | worklists, patients, ward, nursing, surgery, cssd, communication, tasks | V286; V305 read/accept |
| `CSSD_TECHNICIAN` | CSSD | worklists, surgery, cssd, communication, tasks | V92; no V305 handoff grant |
| `PHLEBOTOMIST` | Laboratory | worklists, patients, laboratory, orders, communication, tasks | V286; no V305 handoff grant |
| `BLOOD_BANK_TECHNICIAN` | Blood bank | worklists, patients, blood-bank, laboratory, orders, communication, tasks | V286 |
| `INFECTION_CONTROL_NURSE` | Nursing / Infection control | worklists, patients, quality, infection-control, audit, communication, tasks, ward, nursing, emergency, laboratory | V286 |
| `MRD_OFFICER` | Medical records | worklists, patients, coding, quality, audit, communication, tasks | V286; discharge/MRD handoff owner |
| `MEDICAL_CODER` | Medical records | worklists, patients, orders, coding, communication, tasks | V75 |
| `QMS_OFFICER`, `NABH_COORDINATOR`, `DPO` | Quality / Compliance | quality, audit, infection-control, worklists, tasks, communication (+ patients for DPO) | V97/V255 |
| `PROCUREMENT_OFFICER` | Procurement | worklists, procurement, pharmacy, master-data, finance, communication | V92 |
| `FACILITIES_OFFICER`, `BIOMEDICAL_ENGINEER` | Facilities / Biomedical | hospital-config, master-data, quality, worklists, communication, tasks | V92/V286 |
| `KITCHEN_STAFF` | Kitchen | worklists, kitchen, patients, ward, communication, tasks | V98 |
| `THERAPIST` | Therapy | worklists, patients, appointments, consult, orders, therapy, communication, tasks | V102 |
| `CONTACT_CENTRE_AGENT`, `PATIENT_EXPERIENCE_OFFICER` | Contact centre / Patient experience | patients, appointments, reception/queue/cx, communication, tasks | V102 |
| `FINANCE_MANAGER`, `CFO`, `CEO`, `COO`, `CMO`, `GROUP_AUDITOR` | Finance / Executive / Audit | finance, billing, bi, group, audit, quality; clinical read for CMO | V100/V106/V90 |
| `AMBULANCE_EMT`, `SECURITY_OFFICER`, `HOUSEKEEPING_SUPERVISOR`, `TRANSPLANT_COORDINATOR` | Emergency / Security / Housekeeping / Transplant | emergency, patients, ward, surgery, icu, blood-bank, communication, tasks | V286 |
| `KIOSK`, `PATIENT`, `AI_AGENT` | Self-service / Portal / Service account | kiosk/portal/ai surfaces only | V59/V93; never staff modules |

## 3. Unseeded role codes referenced in code/migrations

These codes are **not** in `identity.role` seeds; grants join `identity.role` and therefore silently match zero rows:

| Code | Referenced in | Impact |
|---|---|---|
| `EMERGENCY_PHYSICIAN`, `EMERGENCY_NURSE` | V305 grants; `role-cockpits.ts` / `WorkspaceCockpitService` | No seat can hold these roles; ED handoff grants do not apply |
| `ICU_PHYSICIAN`, `ICU_NURSE` | V305 grants; `role-cockpits.ts` / `WorkspaceCockpitService` | ICU handoff grants do not apply |
| `FRONT_DESK_EXECUTIVE` | V305 grants | No seat; grant is a no-op |
| `FRONT_DESK` | V13 grant, `role-cockpits.ts`, `WorkspaceCockpitService` | No seat; grant is a no-op |
| `INTENSIVIST` | `WorkspaceCockpitService` location map | No seat; ICU location mapping unused |
| `OT_NURSE` (if added by a future seed) | Not seeded | Do not assume OT nursing scope until seeded |

**Required action:** either seed approved Apollo role codes and assign staff, or map these handoffs to seeded composite roles (`DOCTOR`/`NURSE`/`SURGEON`/`OT_TECHNICIAN`/`RMO`) with explicit department scope. Do not leave no-op grants.

## 4. Department and satellite-stock scope

| Department / location | Owning department | Satellite stock code (V304) | Stock parent | Primary owners |
|---|---|---|---|---|
| Main pharmacy | Pharmacy | `MAIN` | — | `PHARMACIST`, `PHARMACY_ASSISTANT`, `PROCUREMENT_OFFICER` (receive only) |
| Emergency | Emergency | `EMERGENCY` | `MAIN` | ED composite (doctor/nurse/RMO), `PHARMACIST` |
| OT / implants | Surgery | `OT` | `MAIN` | `SURGEON`, `ANAESTHESIOLOGIST`, `OT_TECHNICIAN`, `PHARMACIST` |
| ICU | Critical care | `ICU` | `MAIN` | ICU composite, `ANAESTHESIOLOGIST`, `PHARMACIST` |
| Dialysis | Nephrology | `DIALYSIS` | `MAIN` | Dialysis team, `PHARMACIST` |
| Oncology day-care | Oncology | `ONCOLOGY_DAYCARE` | `MAIN` | Oncology team, `PHARMACIST` |
| Cath lab | Cardiology | `CATH_LAB` | `MAIN` | Cardiology/cath-lab team (module planned), `PHARMACIST` |
| L&D | Obstetrics | `LABOUR_ROOM` | `MAIN` | Maternity team, `PHARMACIST` |
| NICU | Neonatology | `NICU` | `MAIN` | Maternity/paediatric/NICU team, `PHARMACIST` |
| Wards / unit-dose | Inpatient | `WARD` | `MAIN` | Ward nursing, `PHARMACIST` |
| CSSD / sterile consumables | CSSD | `CSSD` | `MAIN` | `CSSD_TECHNICIAN`, `OT_TECHNICIAN`, `PHARMACIST` |

**Mismatch to close:** the uncommitted frontend `role-cockpits.ts` now lists the V304 set (`MAIN, EMERGENCY, OT, ICU, DIALYSIS, ONCOLOGY_DAYCARE, CATH_LAB, LABOUR_ROOM, NICU, WARD, CSSD`), but the backend `WorkspaceCockpitService` still returns only `MAIN, OPD, IPD, EMERGENCY, OT, ICU` for pharmacy, and `SatelliteStockService` does not enforce location scope. The final list must be one server-owned master (`pharmacy.stock_location`), exposed by `GET /api/v1/pharmacy/satellite/locations`, with no duplicated frontend/backend constants.

## 5. Server-side enforcement requirements (non-negotiable)

| Control | Current baseline | Required target |
|---|---|---|
| Authentication | JWT + refresh + TOTP MFA; session revocation | Keep; enforce MFA policy per Apollo |
| Permission check | `@RequiresPermission` AOP + `SquamedPermissionEvaluator` | Keep; every endpoint, including reads, must declare a permission |
| Tenant scope | `TenantResolver.pinOrDefault` / `requireSameHospital`; JWT hospital scope | Deny cross-hospital by default; platform admin tenant writes require explicit tenant selection; no client-supplied hospital trust |
| Role scope | Frontend `role-cockpits.ts` + backend cockpit (both uncommitted); unknown role falls back to permission-only | Server-side role/module allowlist for known roles; unknown roles remain permission-only but are flagged/audited and mapped by admin; never rely on hidden nav |
| Department scope | `identity.user_role.department_id` and `scope` exist but `UserAccessService` returns only roles + permissions | Enforce department ownership on writes, handoff accept/reject, worklists, and department reports |
| Location scope | No server check in `SatelliteStockService`; any pharmacist permission can read/transfer/dispense any location | Enforce assigned location(s) per user/session; transfers require source and target rights; stock reads filtered by location |
| Handoff ownership | `HandoffService` checks permission + hospital only; any accept-permitted user can accept any target department | Accept/reject/complete only by a user assigned to `target_department`; source can cancel only before acceptance |
| Unknown roles | Permission-only fallback in cockpit (`null`/all modules) | Permission-only fallback preserved for compatibility; admin queue to map role; no implicit elevation beyond granted permissions |
| Read-only roles | `READ_ONLY_VIEWER` has read permissions and no writes (reported role-write refusal) | Deny every mutating verb at controller/service; add negative tests per module |

**Required evidence:** server-side denial tests for cross-tenant, cross-department, cross-location, unknown-role, read-only, and handoff-target mismatch; Apollo-approved permission matrix; role cockpit output snapshot per role.
