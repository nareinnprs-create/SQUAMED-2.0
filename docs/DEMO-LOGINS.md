# Demo logins — one per department

Created by `scripts/seed-demo-users.ps1` against the running stack. Re-running it is safe: existing
accounts are verified, not recreated.

**Hospital:** Squamed Demo Hospital (code `DEMO`)
**Password for every account below:** `Demo@12345`
**Platform admin:** `admin@squamed.local` / `Admin@12345`

| Department | Login | Role | What that role sees |
|---|---|---|---|
| Hospital administration | `hospital.admin@demo.squamed.local` | HOSPITAL_ADMIN | Whole hospital: config, staff, billing, reports |
| Reception & triage | `reception@demo.squamed.local` | RECEPTIONIST | Registration, appointments, queue, visits |
| Internal medicine | `doctor@demo.squamed.local` | DOCTOR | Patients, consultations, orders, results, prescriptions |
| Surgery / OT | `surgeon@demo.squamed.local` | SURGEON | OT scheduling, WHO checklist, operative notes |
| Ward nursing | `nurse@demo.squamed.local` | NURSE | Tasks, eMAR, vitals, ICU, emergency, communication |
| Laboratory | `lab@demo.squamed.local` | LAB_TECHNICIAN | Worklist, specimen collection, results entry |
| Pathology | `pathologist@demo.squamed.local` | PATHOLOGIST | Verification, cultures, slides |
| Radiology | `radiology@demo.squamed.local` | RADIOLOGIST | Worklist, studies, reporting, critical results |
| Pharmacy | `pharmacy@demo.squamed.local` | PHARMACIST | Dispensing, stock, interactions |
| Billing | `billing@demo.squamed.local` | BILLING_STAFF | Charges, invoices, payments, refunds |
| Finance | `finance@demo.squamed.local` | FINANCE_MANAGER | Ledger, period close, GST, consolidation |
| Human resources | `hr@demo.squamed.local` | HR_ADMIN | Staff records, rosters, leave |
| Procurement | `procurement@demo.squamed.local` | PROCUREMENT_OFFICER | Requisitions, purchase orders, receipts |
| CSSD | `cssd@demo.squamed.local` | CSSD_TECHNICIAN | Sterile cycles, trays, instruments |
| Quality & safety | `qms@demo.squamed.local` | QMS_OFFICER | Incidents, audits, compliance |
| Group administration | `group.admin@demo.squamed.local` | GROUP_ADMIN | Multi-hospital group, consolidation |
| Self-service kiosk | `kiosk@demo.squamed.local` | KIOSK | Kiosk check-in, payment, report collection |

## What the shell does with a role

Since 2026-12-03 the sidebar is filtered by the role's permissions: a nurse is not offered Billing, and a
billing officer is not offered the OT board. A module a role cannot read is hidden rather than shown and
then refused with a raw permission string.

The landing page after login is still the dashboard. For roles without `report:read:report` it renders
"Your role does not include this area." — correct, but not the best first screen. Redirecting each role to
its own first module is a follow-up.

## Seeding a realistic hospital

This script creates the *accounts*. The demo hospital itself has no patients, beds or orders yet. A
separate seed (patients, beds, orders, appointments) is the next piece if the demo needs a populated
hospital rather than an empty one.
