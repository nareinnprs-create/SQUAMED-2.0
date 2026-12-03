# Demo logins — every role has its own seat

Created by `scripts/seed-demo-users.ps1`; the hospital and its work by `scripts/seed-demo-data.ps1`.
Re-running either is safe: existing accounts are verified, existing data is skipped.

**Hospital:** Squamed Demo Hospital (code `DEMO`), part of **Squamed Health Group** with
`DEMO-WAKRAH` and `DEMO-DUKHAN`.
**Password for every account below:** `Demo@12345`
**Platform admin:** `admin@squamed.local` / `Admin@12345`

Every account lands on the first module its role can actually read. Nothing is hidden that the role
can use, and nothing is offered that it cannot.

| Department | Login | Role | Lands on | Works today |
|---|---|---|---|---|
| IT / system administration | `sysadmin@demo.squamed.local` | SYSTEM_ADMIN | Dashboard | Every module |
| Hospital administration | `hospital.admin@demo.squamed.local` | HOSPITAL_ADMIN | Dashboard | Config, staff, billing, reports, scheduling |
| Department administration | `dept.admin@demo.squamed.local` | DEPARTMENT_ADMIN | Dashboard | Department, staff, patients |
| Chief executive | `ceo@demo.squamed.local` | CEO | Dashboard | Analytics, finance, group, audit |
| Chief financial officer | `cfo@demo.squamed.local` | CFO | Dashboard | Finance, billing, group consolidation |
| Chief medical officer | `cmo@demo.squamed.local` | CMO | Dashboard | Analytics, lab, radiology, pharmacy, quality |
| Chief operating officer | `coo@demo.squamed.local` | COO | Dashboard | Operations, quality, hospital config |
| Group administration | `group.admin@demo.squamed.local` | GROUP_ADMIN | Dashboard | 3 hospitals, consolidation, referrals |
| Group audit | `group.auditor@demo.squamed.local` | GROUP_AUDITOR | Dashboard | Group, finance, audit, billing |
| Reception & triage | `reception@demo.squamed.local` | RECEPTIONIST | Dashboard | Registration, appointments, queue, billing |
| Contact centre | `contact.centre@demo.squamed.local` | CONTACT_CENTRE_AGENT | Dashboard | Patients, appointments, visits |
| Patient experience | `patient.experience@demo.squamed.local` | PATIENT_EXPERIENCE_OFFICER | Dashboard | Patients, messages, complaints |
| Internal medicine | `doctor@demo.squamed.local` | DOCTOR | Dashboard | Patients, encounters, orders, results, prescriptions |
| Surgery / OT | `surgeon@demo.squamed.local` | SURGEON | Dashboard | OT, checklist, operative notes, orders |
| Anaesthesia | `anaesthetist@demo.squamed.local` | ANAESTHESIOLOGIST | Dashboard | Anaesthesia, ICU, surgery, orders |
| Ward nursing | `nurse@demo.squamed.local` | NURSE | Dashboard | Tasks, eMAR, vitals, ICU, emergency, queue |
| Physiotherapy | `therapist@demo.squamed.local` | THERAPIST | Dashboard | Therapy referrals and sessions |
| Laboratory | `lab@demo.squamed.local` | LAB_TECHNICIAN | Dashboard | Worklist, collection, results entry |
| Pathology | `pathologist@demo.squamed.local` | PATHOLOGIST | Dashboard | Verification, release, cultures |
| Radiology | `radiology@demo.squamed.local` | RADIOLOGIST | Dashboard | Worklist, studies, reporting, critical results |
| Radiography | `radiology.tech@demo.squamed.local` | RADIOLOGY_TECHNICIAN | Dashboard | Worklist, studies, imaging |
| Pharmacy | `pharmacy@demo.squamed.local` | PHARMACIST | Dashboard | Dispensing, stock, interactions |
| Medical coding | `coder@demo.squamed.local` | MEDICAL_CODER | Dashboard | Coding queue, queries, encounters |
| Billing | `billing@demo.squamed.local` | BILLING_STAFF | Dashboard | Charges, invoices, payments |
| Billing supervision | `billing.supervisor@demo.squamed.local` | BILLING_SUPERVISOR | Dashboard | Billing, discounts, credit notes, audit |
| Cashier | `cashier@demo.squamed.local` | CASHIER | Dashboard | Invoices, payments |
| Finance | `finance@demo.squamed.local` | FINANCE_MANAGER | Dashboard | Ledger, period close, GST, consolidation |
| Human resources | `hr@demo.squamed.local` | HR_ADMIN | Dashboard | Staff records, rosters, leave |
| Procurement | `procurement@demo.squamed.local` | PROCUREMENT_OFFICER | Dashboard | Requisitions, purchase orders, receipts |
| CSSD | `cssd@demo.squamed.local` | CSSD_TECHNICIAN | Dashboard | Sterile cycles, trays, instruments |
| Quality & safety | `qms@demo.squamed.local` | QMS_OFFICER | Dashboard | Incidents, audits, compliance |
| Facilities | `facilities@demo.squamed.local` | FACILITIES_OFFICER | Dashboard | Beds, buildings, downtime windows |
| Kitchen / dietary | `kitchen@demo.squamed.local` | KITCHEN_STAFF | Dashboard | Diet manifests, admissions |
| Read-only access | `viewer@demo.squamed.local` | READ_ONLY_VIEWER | Dashboard | Reads every clinical surface, writes nothing |
| Self-service kiosk | `kiosk@demo.squamed.local` | KIOSK | Patients | Kiosk check-in, payment, report collection |
| AI agent (service) | `ai.agent@demo.squamed.local` | AI_AGENT | Task Inbox | Agent SDK, AI governance |
| **Patient** | `patient@demo.squamed.local` | PATIENT | **Patient portal** | Appointments, results, prescriptions, bills, records |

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
