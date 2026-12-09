# Demo logins — every role has its own seat

Created by `scripts/seed-demo-users.ps1`; the hospital and its work by `scripts/seed-demo-data.ps1`.
Re-running either is safe: existing accounts are verified, existing data is skipped.

**Hospital:** Squamed Pune Hospital (code `DEMO`), part of **Squamed Health Group** with
`DEMO-WAKRAH` (Kochi branch) and `DEMO-DUKHAN` (Delhi clinic). Country India, currency INR,
timezone Asia/Kolkata.
**Password for every account below:** `Demo@12345`
**Platform admin:** `admin@squamed.local` / `Admin@12345`

## Where the demo runs

| Environment | Web | API |
|---|---|---|
| **Hosted (Cloudflare)** | **https://www.squamed-2.opraiz.com** (redirects to `squamed-2.opraiz.com`) | `https://api.squamed-2.opraiz.com` |
| Local | `http://localhost:3000` | `http://localhost:8080` |

The hosted API runs in a Cloudflare Container with PostgreSQL, Redis and S3 inside the image. The
container's disk is ephemeral, so it **reseeds itself on every cold start**. Before a demo, open
`https://api.squamed-2.opraiz.com/api-docs` and wait for `200` (about two minutes) so the first login
is instant; the container then stays warm for three hours.

Every account below exists in both environments.

**Signing in without the sheet:** on the hosted login page, pick a **Demo seat** and press Sign in —
it fills the email and the shared password. The picker only renders when the build sets
`NEXT_PUBLIC_DEMO_LOGINS=1`, so a production build never lists accounts.

Every account lands on the first module its role can actually read. Nothing is hidden that the role
can use, and nothing is offered that it cannot.

**Branch finance:** `finance.wakrah@demo.squamed.local` is a second finance seat, pinned to DEMO-WAKRAH, so group consolidation shows two hospitals with real numbers (25,000 + 12,000 QAR).

**Analytics and the live queue board are platform-administrator only** (tenant sweep U2/U10). A
hospital role gets its own module instead of a refused dashboard; `sysadmin@demo.squamed.local` is the
seat that opens the operations dashboard and the queue board.

| Department | Login | Role | Lands on | Works today |
|---|---|---|---|---|
| IT / system administration | `sysadmin@demo.squamed.local` | SYSTEM_ADMIN | Dashboard | Every module |
| Hospital administration | `hospital.admin@demo.squamed.local` | HOSPITAL_ADMIN | Patients | Config, staff, billing, reports, scheduling |
| Department administration | `dept.admin@demo.squamed.local` | DEPARTMENT_ADMIN | Patients | Department, staff, patients |
| Chief executive | `ceo@demo.squamed.local` | CEO | Patients | Analytics, finance, group, audit |
| Chief financial officer | `cfo@demo.squamed.local` | CFO | /finance | Finance, billing, group consolidation |
| Chief medical officer | `cmo@demo.squamed.local` | CMO | Patients | Analytics, lab, radiology, pharmacy, quality |
| Chief operating officer | `coo@demo.squamed.local` | COO | /cssd | Operations, quality, hospital config |
| Group administration | `group.admin@demo.squamed.local` | GROUP_ADMIN | /finance | 3 hospitals, consolidation, referrals |
| Group audit | `group.auditor@demo.squamed.local` | GROUP_AUDITOR | /finance | Group, finance, audit, billing |
| Reception & triage | `reception@demo.squamed.local` | RECEPTIONIST | Patients | Registration, appointments, queue, billing |
| Contact centre | `contact.centre@demo.squamed.local` | CONTACT_CENTRE_AGENT | Patients | Patients, appointments, visits |
| Patient experience | `patient.experience@demo.squamed.local` | PATIENT_EXPERIENCE_OFFICER | Patients | Patients, messages, complaints |
| Internal medicine | `doctor@demo.squamed.local` | DOCTOR | Patients | Patients, encounters, orders, results, prescriptions |
| Surgery / OT | `surgeon@demo.squamed.local` | SURGEON | Patients | OT, checklist, operative notes, orders |
| Anaesthesia | `anaesthetist@demo.squamed.local` | ANAESTHESIOLOGIST | Patients | Anaesthesia, ICU, surgery, orders |
| Ward nursing | `nurse@demo.squamed.local` | NURSE | Patients | Tasks, eMAR, vitals, ICU, emergency, communication |
| Physiotherapy | `therapist@demo.squamed.local` | THERAPIST | Patients | Therapy referrals and sessions |
| Laboratory | `lab@demo.squamed.local` | LAB_TECHNICIAN | Patients | Worklist, collection, results entry |
| Pathology | `pathologist@demo.squamed.local` | PATHOLOGIST | Patients | Verification, release, cultures |
| Radiology | `radiology@demo.squamed.local` | RADIOLOGIST | Patients | Worklist, studies, reporting, critical results |
| Radiography | `radiology.tech@demo.squamed.local` | RADIOLOGY_TECHNICIAN | Patients | Worklist, studies, imaging |
| Pharmacy | `pharmacy@demo.squamed.local` | PHARMACIST | Patients | Dispensing, stock, interactions |
| Medical coding | `coder@demo.squamed.local` | MEDICAL_CODER | Patients | Coding queue, queries, encounters |
| Billing | `billing@demo.squamed.local` | BILLING_STAFF | Patients | Charges, invoices, payments |
| Billing supervision | `billing.supervisor@demo.squamed.local` | BILLING_SUPERVISOR | Patients | Billing, discounts, credit notes, audit |
| Cashier | `cashier@demo.squamed.local` | CASHIER | Patients | Invoices, payments |
| Finance | `finance@demo.squamed.local` | FINANCE_MANAGER | /finance | Ledger, period close, GST, consolidation |
| Human resources | `hr@demo.squamed.local` | HR_ADMIN | Task Inbox | Staff records, rosters, leave |
| Procurement | `procurement@demo.squamed.local` | PROCUREMENT_OFFICER | /cssd | Requisitions, purchase orders, receipts |
| CSSD | `cssd@demo.squamed.local` | CSSD_TECHNICIAN | /surgery | Sterile cycles, trays, instruments |
| Quality & safety | `qms@demo.squamed.local` | QMS_OFFICER | Patients | Incidents, audits, compliance |
| Facilities | `facilities@demo.squamed.local` | FACILITIES_OFFICER | /cssd | Beds, buildings, downtime windows |
| Kitchen / dietary | `kitchen@demo.squamed.local` | KITCHEN_STAFF | Patients | Diet manifests, admissions |
| Read-only access | `viewer@demo.squamed.local` | READ_ONLY_VIEWER | Patients | Reads every clinical surface, writes nothing |
| Self-service kiosk | `kiosk@demo.squamed.local` | KIOSK | Patients | Kiosk check-in, payment, report collection |
| AI agent (service) | `ai.agent@demo.squamed.local` | AI_AGENT | Task Inbox | Agent SDK, AI governance |
| **Patient** | `patient@demo.squamed.local` | PATIENT | Patient portal | Appointments, results, prescriptions, bills, records |

## The patient portal

`/portal` is a separate shell — no staff sidebar. A patient sees only their own record:

- **Home** — next appointment, outstanding balance, unread messages
- **Appointments** — their bookings, and booking from a doctor's open slots
- **Results** — lab and imaging reports released to them
- **Prescriptions** — medicines, dose, route, status
- **Bills** — invoices, amounts due, and paying one
- **Records** — discharge summaries and care plans
- **Notifications** — with mark-as-read
- **Profile** — the patient record the account is linked to

The API refuses every other patient's data: each portal read is scoped to the account's own patient id.

## The demo hospital's contents

`scripts/seed-demo-data.ps1` creates, across the three hospitals:

- 60 patients with MRNs (20 per hospital)
- 8 appointments in the coming week (doctor's slots)
- 10 encounters with prescriptions
- 8 laboratory orders, 4 radiology orders
- 6 invoices, 2 with partial payments
- A ward with 20 beds and 2 inpatients; 3 emergency arrivals (2 triaged) with 3 bays
- A medication round, observations, a handover, an assessment and a care plan
- A theatre case with the WHO checklist; an ICU chart, ventilation, infusion and a desaturation alert
- A donor, 3 screened blood units, a compatible crossmatch, an issued unit and a transfusion
- 2 sterile CSSD trays with completed cycles; a lunch menu, a ready production and the diet manifest
- A physiotherapy referral with a session; a payer, a policy and a pre-auth
- A finance journal, a payable; a coding queue row and an open clinician query
- Patient feedback, a contact interaction, an international case; an RMP employee and a video consult
- The patient portal account linked to a real patient record

## Rebuilding from nothing

```powershell
# 1. stop the API, then:
pwsh scripts/demo-db-reset.ps1
# 2. start the API with the dev profile (Flyway migrates, admin is bootstrapped):
$env:SPRING_PROFILES_ACTIVE='dev'; .\gradlew.bat bootRun
# 3. accounts, then data:
pwsh scripts/seed-demo-users.ps1
pwsh scripts/seed-demo-data.ps1
# 4. prove it: every role, every route it is offered
node scripts/verify-roles.mjs
```

`verify-roles.mjs` writes `reports/role-sweep.md` and exits non-zero if any role is offered a page
that refuses it, errors, or 404s. The last run: **37/37 roles pass**.

## The screens

| Screen | What a hospital does on it |
|---|---|
| Patients | register, search, open the chart, allergies, identifiers |
| Ward | bed board, admit (direct or from a request), transfer, discharge, checklist, diet, bed cleaning |
| Nursing | medication round with barcode check, observations, handover, assessments, care plans |
| Theatre | book a case, WHO checklist, consumables, intra-op, post-op, anaesthesia record |
| ICU | flowsheet, charting (vitals, fluid, ventilation, infusion, severity), critical alerts |
| Blood bank | stock, donors, crossmatch, bedside issue, transfusion, reactions |
| CSSD | trays, cycles, issue/return, traceability |
| Kitchen | menu, production, trays, ward diet manifest |
| Therapy | referrals, sessions, outcome |
| Emergency | arrivals, ESI triage, ED board, bays, disposition, mass casualty |
| Laboratory | orders, collection, results, verification, release |
| Radiology | worklist, studies, reporting, critical findings |
| Pharmacy | dispensing, stock, interactions |
| Orders | every clinical order in one list |
| Consultation | OPD encounter: vitals, notes, diagnoses, prescriptions, orders |
| Appointments / Reception / Queue | booking, walk-in registration, tokens |
| Billing / Insurance / Finance | charges, invoices, payments, payers, policies, pre-auth, claims, ledger, P&L, GST, close |
| Group / Executive view | consolidation, intercompany, referrals, KPIs, role dashboard |
| Coding | coding queue, assignments, clinician queries |
| Patient experience | feedback, interactions, international cases |
| Telemedicine | remote consults |
| Imaging AI | routes, dispatches, findings |
| AI | assistant chat, approvals, agents, voice, governance |
| Patient portal | the patient's own appointments, results, prescriptions, bills, records |

## Prove it

```powershell
# one patient through every department, by the right role at each step
cd apps/web; npx playwright test --config playwright.config.ts -g "one patient through every department"

# every role, every route it is offered, in a real browser
node scripts/verify-roles.mjs

# from nothing
pwsh scripts/demo-db-reset.ps1          # API stopped
$env:SPRING_PROFILES_ACTIVE='dev'; cd backend/squamed-core; .\gradlew.bat bootRun
pwsh scripts/seed-demo-users.ps1
pwsh scripts/seed-demo-data.ps1
```