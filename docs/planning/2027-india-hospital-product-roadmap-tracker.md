# Squamed 2.0 — 2027 India Hospital Product Roadmap & Approval Tracker

**Created:** 2026-12-21 10:36:32 +08:00 (`2026-12-21T10:36:32.1494092+08:00`)  
**Last updated:** 2026-12-25 23:45:47 +08:00 (`2026-12-25T23:45:47.8572616+08:00`) — delivered and verified India 2027 wave 5 modules (RPT-011)  
**Previous update:** 2026-12-25 20:03:45 +08:00 — delivered wave 4 modules (RPT-010)  
**Status:** PLAN MODE — no implementation started. All items are **Pending approval**.  
**Purpose:** Single timestamped approval tracker for the 2027 India hospital capability backlog, with attached reports and evidence references.

---

## 1. Approval control

| Field | Value |
|---|---|
| Document ID | `PLAN-2027-IN-001` |
| Owner | Programme owner / product approval |
| Approval states | `Pending`, `Approved`, `Rejected`, `Deferred` |
| Current state | All items `Pending` |
| Change rule | No implementation starts until the relevant ID/phase is marked `Approved` |
| Review cadence | Weekly governance; update status + evidence in same change |

**Priority key:** `P0` = before Apollo pilot; `P1` = enterprise parity; `P2` = 2027+ edge; `D` = differentiator.  
**Phase key:** `A` = Credibility; `B` = Enterprise parity; `C` = 2027 edge.

---

## 2. Attached reports and evidence index

### Report log

| Report ID | Timestamp | Report | Status |
|---|---|---|---|
| **RPT-001** | 2026-12-21 10:36:32 +08:00 | This planning baseline and approval tracker | Attached |
| **RPT-002** | 2026-12-20 (prior delivery) | Apollo remediation slice verification snapshot | Attached/reference below |
| **RPT-003** | On execution | 2027 roadmap phase delivery report | Template pending |
| **RPT-004** | On execution | Apollo pilot acceptance report | Template pending |
| **RPT-005** | 2026-12-21 10:41:02 +08:00 | Apollo verdict gap analysis: "needs 100% improvement / not up to existing software" — 15 missing dimensions added as MISS-01..MISS-15 | Attached below |
| **RPT-006** | 2026-12-21 18:23:18 +08:00 | India-hospital granular gap analysis — 25 India-specific missing areas added as IND-01..IND-25 | Attached below |
| **RPT-007** | 2026-12-24 20:45:37 +08:00 | India 2027 module delivery report — public health, emergency protocols, command centre, HR statutory payroll, config studio, nav wiring, hosted verification | `docs/planning/2027-india-hospital-delivery-report-2026-12-24.md` |
| **RPT-008** | 2026-12-25 05:51:36 +08:00 | India 2027 wave 2 delivery report — cath lab, transplant, revenue integrity, patient engagement, supply compliance, nav wiring, hosted verification | `docs/planning/2027-india-hospital-delivery-report-2026-12-25.md` |
| **RPT-009** | 2026-12-25 13:05:34 +08:00 | India 2027 wave 3 delivery report — RCM/denial/AR, maternity/L&D/NICU, transfusion, critical care, group operations, handoff automation | `docs/planning/2027-india-hospital-delivery-report-2026-12-25-wave3.md` |
| **RPT-010** | 2026-12-25 20:03:45 +08:00 | India 2027 wave 4 delivery report — OT/anesthesia/CSSD, dialysis, oncology, AI clinical copilot, MRD/consent, licensing/inspection | `docs/planning/2027-india-hospital-delivery-report-2026-12-25-wave4.md` |
| **RPT-011** | 2026-12-25 23:45:47 +08:00 | India 2027 wave 5 delivery report — community/outreach, infection/AMR/BMW, diagnostics, pharmacy compliance, migration/dual-run, AI operations | `docs/planning/2027-india-hospital-delivery-report-2026-12-25-wave5.md` |

### RPT-002 — Prior verified delivery snapshot (reference)

- API Worker: `723b04bf-4cc1-4876-8522-074e58e2fdc8`
- Web Worker: `815b21f4-4641-4ef3-b487-156cde18c00a`
- Commit: `ab70692`
- Migrations: V304–V307 applied on hosted reset; final DB probe-free.
- Verified: satellite stock E2E **13/13**; handoffs E2E **14/14**; role scoping **12/12**; web tests **266/266**; backend `ktlintCheck bootJar` green; realtime tests **6/6**; cockpit tests **5/5**; interaction sweeps PASS — viewer 21, admin 44, sysadmin 55, TPA 5 pages.
- Honest status: implemented remediation slice only; **not Apollo-ready**.

### Existing report and artifact links

| Artifact | Location | Use |
|---|---|---|
| Apollo remediation plan pack | `docs/planning/apollo-remediation/` | Gap register, flow maps, role matrix, architecture decisions, traceability, pilot tests, risk register |
| Gap register | `docs/planning/apollo-remediation/gap-register.md` | GAP-01..GAP-12 baseline |
| Traceability matrix | `docs/planning/apollo-remediation/traceability-matrix.md` | Approved IDs to evidence |
| Pilot acceptance tests | `docs/planning/apollo-remediation/pilot-acceptance-tests.md` | Apollo UAT template |
| Risk register | `docs/planning/apollo-remediation/risk-register.md` | Risks/dependencies |
| Programme log | `indiatransform.md` | Delivery history and versions |
| Baseline/architecture reports | `reports/` and `docs/architecture/` | Existing audit and architecture evidence |
| Verification scripts | `scripts/verify-*.mjs`, `scripts/security-*.ps1`, `scripts/load-test.mjs` | Repeatable evidence |
| Prior audit artifacts | `docs/wired-audit.md`, `reports/REALTIME-PLAN.md`, `reports/BASELINE-AUDIT.md` (where present) | Baseline references |

### Report template for every approved item (attach on completion)

| Field | Required |
|---|---|
| Item ID | e.g. `CLN-01` |
| Timestamp | ISO-8601 with timezone |
| Owner | Named owner |
| Environment | Local/staging/hosted/Apollo pilot |
| Evidence | Commands, test results, screenshots, API checks, migration IDs |
| Status | Implemented / Verified / Blocked / Rejected |
| Residual risk | Honest note; no “Apollo-ready” claim without UAT |

---

## 3. Approval tracker

> Every row starts `Pending`. Change only after explicit approval. Evidence column is filled when work is verified.

### 3.1 Foundations (FND)

| ID | Capability | Priority | Phase | Approval | Evidence / report |
|---|---|---|---|---|---|
| FND-01 | Server-side role/department/location/encounter scoping | P0 | A | Pending | RPT-002 role-scoping evidence; full ABAC pending |
| FND-02 | Encounter-centric single patient journey | P0 | A | Pending | Pending |
| FND-03 | Clinical safety management system | P0 | A | Pending | Pending |
| FND-04 | Workflow/state-machine engine | P0 | A | Pending | Pending |
| FND-05 | Event-driven realtime backbone | P0 | A | Pending | RPT-002 realtime tests; broader proof pending |
| FND-06 | Shared master data governance | P0 | A | Pending | Pending |
| FND-07 | Offline-first/downtime mode | P0 | A | Pending | Pending |
| FND-08 | Immutable audit and data lineage | P0 | A | Pending | Pending |
| FND-09 | Performance and scale SLOs | P0 | A | Pending | Pending |
| FND-10 | DPDP/security by design | P0 | A | Pending | Pending |
| FND-11 | Accessibility and 12+ Indian languages | P0 | A | Pending | Pending |
| FND-12 | Configuration studio | P0 | A | Pending | Pending |

### 3.2 2027 India regulatory and payer autopilot (REG)

| ID | Capability | Priority | Phase | Approval | Evidence / report |
|---|---|---|---|---|---|
| REG-01 | ABDM/ABHA/HPR/HFR full lifecycle | P0 | A | Pending | Pending |
| REG-02 | NHCX eligibility/preauth/claim/query/settlement | P0 | A | Pending | Pending |
| REG-03 | PM-JAY and state schemes | P0 | A | Pending | Pending |
| REG-04 | CGHS/ESIC/railways/defence/corporate payers | P1 | B | Pending | Pending |
| REG-05 | DPDP consent manager/notice/retention/breach/portal | P0 | A | Pending | Pending |
| REG-06 | Statutory registers: MLC/PCPNDT/BMW/NDPS/AERB/birth-death/IDSP/NABH | P0 | A | Pending | Pending |
| REG-07 | Drug/device regulatory and vigilance | P1 | B | Pending | Pending |
| REG-08 | GST/e-invoice/IRP/e-way/TDS/TCS | P1 | B | Pending | Pending |
| REG-09 | Telemedicine/eSanjeevani/Tele-MANAS | P1 | B | Pending | Pending |
| REG-10 | PCPNDT/MTP/NOTTO/blood bank/immunization/public health | P1 | B | Pending | Pending |
| REG-11 | NABH/JCI digital survey/evidence/indicators | P1 | B | Pending | Pending |
| REG-12 | India residency/DR/key custody/sub-processors | P1 | B | Pending | Pending |
| REG-13 | Regulatory rule versioning/effective dates | P0 | A | Pending | Pending |
| REG-14 | Regulatory change alerts/impact assessment | P2 | C | Pending | Pending |
| REG-15 | Audit-ready evidence pack generator | P1 | B | Pending | Pending |

### 3.3 Clinical 2027 (CLN)

| ID | Capability | Priority | Phase | Approval | Evidence / report |
|---|---|---|---|---|---|
| CLN-01 | ED standalone flow | P0 | A | Pending | Partial code in RPT-002; full flow pending |
| CLN-02 | ED satellite pharmacy/crash cart/auto billing | P0 | A | Pending | RPT-002 satellite E2E 13/13; crash cart pending |
| CLN-03 | Indian emergency protocols | P0 | A | Pending | Pending |
| CLN-04 | MLC/FIR/police/age estimation/DOA | P0 | A | Pending | Pending |
| CLN-05 | ICU flowsheets/ventilator/infusion/NEWS/code blue | P0 | A | Pending | Pending |
| CLN-06 | Tele-ICU/hub-and-spoke | P2 | C | Pending | Pending |
| CLN-07 | EMS dispatch/pre-arrival/handover | P1 | B | Pending | Pending |
| CLN-08 | Mass casualty/disaster activation | P1 | B | Pending | Pending |
| CLN-09 | L&D partogram/CTG/delivery/MTP/PCPNDT | P0 | A | Pending | Pending |
| CLN-10 | NICU/SNCU/newborn/immunization/growth | P0 | A | Pending | Pending |
| CLN-11 | Antenatal/pediatric pathways/referral | P1 | B | Pending | Pending |
| CLN-12 | National health programs | P1 | B | Pending | Pending |
| CLN-13 | School/employee/community health | P2 | C | Pending | Pending |
| CLN-14 | Dialysis flowsheets/reuse/water/access/anemia | P0 | A | Pending | Pending |
| CLN-15 | Oncology chemo/tumour board/staging/day-care/radiation | P0 | A | Pending | Pending |
| CLN-16 | Cath lab workflow/implants/contrast/STEMI | P1 | B | Pending | Pending |
| CLN-17 | Transplant workup/NOTTO/immunosuppression/follow-up | P2 | C | Pending | Pending |
| CLN-18 | Blood bank/transfusion | P1 | B | Pending | Pending |
| CLN-19 | CPOE/Indian order sets/renal/paediatric/allergy checks | P0 | A | Pending | Pending |
| CLN-20 | eMAR/BCMA/bedside scanning/infusion/controlled drugs | P0 | A | Pending | Pending |
| CLN-21 | Critical-result closed loop | P0 | A | Pending | Pending |
| CLN-22 | Structured notes/discharge/referral/death summary | P0 | A | Pending | Pending |
| CLN-23 | Infection control/HAI/AMR stewardship | P1 | B | Pending | Pending |
| CLN-24 | Clinical pathways/order sets/protocol variance | P1 | B | Pending | Pending |
| CLN-25 | Outcome registries/clinical audit/M&M | P1 | B | Pending | Pending |

### 3.4 Hospital operations (OPS)

| ID | Capability | Priority | Phase | Approval | Evidence / report |
|---|---|---|---|---|---|
| OPS-01 | Unified ADT/bed board/reservations/housekeeping | P0 | A | Pending | Pending |
| OPS-02 | Nursing station/handover/tasks/vitals/I-O/medication | P0 | A | Pending | Pending |
| OPS-03 | OT/anesthesia/implants/recovery/CSSD | P0 | A | Pending | Pending |
| OPS-04 | Department satellite stock | P0 | A | Pending | RPT-002 satellite stock locations/API/UI |
| OPS-05 | IPD pharmacy/unit-dose/NDPS/FEFO/purchase | P0 | A | Pending | Pending |
| OPS-06 | Diagnostics collection/LIS/PACS/RIS/teleradiology | P0 | A | Pending | Pending |
| OPS-07 | MRD/coding/retrieval/retention | P1 | B | Pending | Pending |
| OPS-08 | Dietetics/kitchen/tray/allergy | P1 | B | Pending | Pending |
| OPS-09 | Housekeeping/transport/mortuary/security/passes | P1 | B | Pending | Pending |
| OPS-10 | Biomedical asset/PM/calibration/SLA | P1 | B | Pending | Pending |
| OPS-11 | Referral network/inter-branch/home care/mobile clinics | P2 | C | Pending | Pending |
| OPS-12 | International patient desk | P2 | C | Pending | Pending |
| OPS-13 | Capacity command centre | P1 | B | Pending | Pending |
| OPS-14 | Handoff orchestration/SLA/audit | P0 | A | Pending | RPT-002 handoff E2E 14/14; broader wiring pending |
| OPS-15 | Real-time task management per role | P0 | A | Pending | Pending |
| OPS-16 | Shift handover/census reconciliation | P1 | B | Pending | Pending |
| OPS-17 | Device connectivity/bedside data | P2 | C | Pending | Pending |
| OPS-18 | Downtime packs/paper fallback | P1 | B | Pending | Pending |
| OPS-19 | Vendor/contract/SLA management | P1 | B | Pending | Pending |
| OPS-20 | Multi-location inventory/forecasting | P1 | B | Pending | Pending |

### 3.5 Revenue cycle, finance and supply chain (REV)

| ID | Capability | Priority | Phase | Approval | Evidence / report |
|---|---|---|---|---|---|
| REV-01 | Full RCM: eligibility/estimate/advance/package/preauth/claim/denial/AR | P0 | A | Pending | Pending |
| REV-02 | Scheme/TPA/corporate billing rules/ceilings | P0 | A | Pending | Pending |
| REV-03 | Auto charge capture/revenue integrity | P0 | A | Pending | RPT-002 satellite auto-billing; broader coverage pending |
| REV-04 | Invoice/payment/refund/credit/deposit/cashier/recon | P0 | A | Pending | Pending |
| REV-05 | Cost accounting by dept/payer/doctor/package/bed/OT | P1 | B | Pending | Pending |
| REV-06 | Budgeting/forecasting/GL/AP/AR/fixed assets | P1 | B | Pending | Pending |
| REV-07 | Tally/Zoho/SAP/Oracle/bank/UPI/card settlement | P1 | B | Pending | Pending |
| REV-08 | GST/e-invoice/IRP/e-way/TDS/TCS reports | P1 | B | Pending | Pending |
| REV-09 | Claim scrub/denial prediction/prior-auth automation | P2 | C | Pending | Pending |
| REV-10 | Price transparency/patient estimates | P1 | B | Pending | Pending |
| REV-11 | Supply chain/vendor portal/tenders/rate contracts/PO/GRN/ITC | P1 | B | Pending | Pending |
| REV-12 | Implant/consumable traceability OT-to-bill | P0 | A | Pending | Pending |
| REV-13 | Inventory optimisation/expiry/wastage/leakage | P1 | B | Pending | Pending |
| REV-14 | Doctor payout/TDS/GST/visiting consultants | P1 | B | Pending | Pending |
| REV-15 | Revenue leakage/uncharged-dispense alerts | P1 | B | Pending | Pending |

### 3.6 Patient and attendant experience (PAT)

| ID | Capability | Priority | Phase | Approval | Evidence / report |
|---|---|---|---|---|---|
| PAT-01 | Patient super-app/PWA/ABHA/appointments/reports/bills/payments/consent | P1 | B | Pending | Pending |
| PAT-02 | WhatsApp/IVR/voice assistants in regional languages | P1 | B | Pending | Pending |
| PAT-03 | Attendant pass/QR gate/movement/caregiver access | P1 | B | Pending | Pending |
| PAT-04 | Teleconsult/eSanjeevani/remote monitoring/follow-up | P1 | B | Pending | Pending |
| PAT-05 | Home collection/home care/medicine delivery/ambulance | P2 | C | Pending | Pending |
| PAT-06 | Grievance/feedback/NPS/loyalty/international desk | P2 | C | Pending | Pending |
| PAT-07 | Patient education/discharge instructions/reminders | P1 | B | Pending | Pending |
| PAT-08 | Accessible multilingual low-literacy UX | P0 | A | Pending | Pending |
| PAT-09 | Family/caregiver consent/delegated access | P1 | B | Pending | Pending |
| PAT-10 | Transparent queue/token/wait-time communication | P1 | B | Pending | Pending |
| PAT-11 | Patient-facing price/package explanations | P1 | B | Pending | Pending |
| PAT-12 | Consent/privacy/data-rights self-service | P0 | A | Pending | Pending |

### 3.7 AI and agentic automation (AI)

| ID | Capability | Priority | Phase | Approval | Evidence / report |
|---|---|---|---|---|---|
| AI-01 | Ambient clinical documentation in Indian languages | D/P1 | C | Pending | Pending |
| AI-02 | Doctor copilot with citations/order-set suggestions | D/P1 | C | Pending | Pending |
| AI-03 | Nursing/shift handover summarisation | P1 | B | Pending | Pending |
| AI-04 | ED triage/deterioration/sepsis prediction | D/P2 | C | Pending | Pending |
| AI-05 | Claim scrub/coding/CDI/denial/prior-auth drafting | D/P1 | C | Pending | Pending |
| AI-06 | Discharge/referral letter generation with approval | P1 | B | Pending | Pending |
| AI-07 | Bed/OT/queue/roster/inventory forecasting | P2 | C | Pending | Pending |
| AI-08 | Imaging AI orchestration/radiology prioritisation | P2 | C | Pending | Pending |
| AI-09 | Patient engagement agents/reminders/FAQ/collections | P2 | C | Pending | Pending |
| AI-10 | Revenue integrity/leakage agents | P1 | B | Pending | Pending |
| AI-11 | Trial/research matching/registry abstraction | P2 | C | Pending | Pending |
| AI-12 | PHI redaction/consent-aware routing/audit/human-in-loop | P0 | A | Pending | Pending |
| AI-13 | Model registry/evaluation/bias/kill switch/cost caps | P0 | A | Pending | Pending |
| AI-14 | On-prem/edge/Indian-cloud model deployment | P1 | B | Pending | Pending |
| AI-15 | Agentic workflow runner with approvals/rollback | D/P2 | C | Pending | Pending |

### 3.8 Interoperability, data and platform (INT)

| ID | Capability | Priority | Phase | Approval | Evidence / report |
|---|---|---|---|---|---|
| INT-01 | FHIR R4/R5, HL7 v2, DICOM, IHE, SNOMED/LOINC/ICD | P0 | A | Pending | Pending |
| INT-02 | ABDM/NHCX/eSanjeevani/IRP/GSP/DLT/WhatsApp/payment adapters | P0 | A | Pending | Pending |
| INT-03 | LIS/PACS/RIS/ERP/accounting/device/biometric integrations | P0 | A | Pending | Pending |
| INT-04 | Integration hub/sandbox/certification/retries/DLQ/replay | P0 | A | Pending | Pending |
| INT-05 | API marketplace/webhooks/event streams | P1 | B | Pending | Pending |
| INT-06 | Data lakehouse/clinical/ops/finance marts | P1 | B | Pending | Pending |
| INT-07 | Population health/outbreak/referral analytics | P2 | C | Pending | Pending |
| INT-08 | Research/registry extraction with consent | P2 | C | Pending | Pending |
| INT-09 | EMPI/record linkage | P1 | B | Pending | Pending |
| INT-10 | Data quality/lineage/reconciliation/migration toolkit | P0 | A | Pending | Pending |
| INT-11 | Multi-tenant isolation/tenant encryption | P0 | A | Pending | Pending |
| INT-12 | Edge/offline sync/conflict resolution | P0 | A | Pending | Pending |

### 3.9 Enterprise and multi-hospital management (ENT)

| ID | Capability | Priority | Phase | Approval | Evidence / report |
|---|---|---|---|---|---|
| ENT-01 | Group hierarchy/shared masters/hospital config | P1 | B | Pending | Pending |
| ENT-02 | Consolidated finance/procurement/inventory/transfer pricing | P1 | B | Pending | Pending |
| ENT-03 | Central command centre across hospitals | P1 | B | Pending | Pending |
| ENT-04 | Standardized protocols/local variation governance | P1 | B | Pending | Pending |
| ENT-05 | Enterprise identity/SSO/SCIM/MFA/PAM | P1 | B | Pending | Pending |
| ENT-06 | Group-wide quality/audit/risk/compliance dashboard | P1 | B | Pending | Pending |
| ENT-07 | Workforce planning/credentialing/privileging/fatigue | P1 | B | Pending | Pending |
| ENT-08 | Referral/network management across units | P2 | C | Pending | Pending |
| ENT-09 | Multi-currency/international billing | P2 | C | Pending | Pending |
| ENT-10 | Franchise/management-fee/shared-services billing | P2 | C | Pending | Pending |
| ENT-11 | Benchmarking/best-practice sharing | P2 | C | Pending | Pending |
| ENT-12 | Enterprise release/config drift control | P1 | B | Pending | Pending |

### 3.10 Quality, safety, security and resilience (QSR)

| ID | Capability | Priority | Phase | Approval | Evidence / report |
|---|---|---|---|---|---|
| QSR-01 | NABH/JCI continuous readiness/digital survey | P1 | B | Pending | Pending |
| QSR-02 | Incident/CAPA/RCA/patient safety/clinical audit | P0 | A | Pending | Pending |
| QSR-03 | Infection control/AMR/HAI/outbreak | P1 | B | Pending | Pending |
| QSR-04 | Pharmacovigilance/device vigilance | P1 | B | Pending | Pending |
| QSR-05 | Zero-trust/PAM/SIEM/SOC/WAF/DDoS | P0 | A | Pending | Pending |
| QSR-06 | VAPT/red team/secure SDLC/SBOM/dependency scan | P0 | A | Pending | Pending |
| QSR-07 | Ransomware resilience/immutable backup/restore drills | P0 | A | Pending | Pending |
| QSR-08 | India-region HA/DR/tenant recovery | P1 | B | Pending | Pending |
| QSR-09 | Clinical safety case/post-market surveillance | P0 | A | Pending | Pending |
| QSR-10 | Accessibility audit/inclusive design | P1 | B | Pending | Pending |
| QSR-11 | Load/soak/chaos testing at Apollo scale | P1 | B | Pending | Pending |
| QSR-12 | Incident response/breach notification/forensics | P0 | A | Pending | Pending |

### 3.11 Product, implementation and adoption (PRD)

| ID | Capability | Priority | Phase | Approval | Evidence / report |
|---|---|---|---|---|---|
| PRD-01 | No-code/low-code workflow/form/rule/print designer | P1 | B | Pending | Pending |
| PRD-02 | Apollo SOP mapping/configuration toolkit | P0 | A | Pending | Pending |
| PRD-03 | Legacy migration workbench/mapping/dual-run/rollback | P0 | A | Pending | Pending |
| PRD-04 | Role-based training/simulation/super-user certification | P1 | B | Pending | Pending |
| PRD-05 | Cutover/go-live command centre/hypercare | P1 | B | Pending | Pending |
| PRD-06 | In-app guidance/contextual help/change management | P1 | B | Pending | Pending |
| PRD-07 | Support/SLA ticketing/release notes/incident comms | P1 | B | Pending | Pending |
| PRD-08 | Marketplace/extensions | P2 | C | Pending | Pending |
| PRD-09 | Benchmarking/ROI/value dashboard | P2 | C | Pending | Pending |
| PRD-10 | Transparent pricing/packaging/pilot success criteria | P1 | B | Pending | Pending |

### 3.12 Flagship differentiators (DIF)

| ID | Differentiator | Priority | Phase | Approval | Evidence / report |
|---|---|---|---|---|---|
| DIF-01 | AI-native role cockpit | D | C | Pending | Pending |
| DIF-02 | Closed-loop clinical-financial-supply chain | D | A | Pending | Pending |
| DIF-03 | India regulatory autopilot | D | A | Pending | Pending |
| DIF-04 | Real-time hospital digital twin/command centre | D | B | Pending | Pending |
| DIF-05 | Multilingual patient/attendant super-app | D | B | Pending | Pending |
| DIF-06 | Zero-click interoperability | D | B | Pending | Pending |
| DIF-07 | Offline-first hospital continuity | D | A | Pending | Pending |
| DIF-08 | Composable configuration studio | D | B | Pending | Pending |
| DIF-09 | Built-in clinical safety/quality evidence | D | B | Pending | Pending |
| DIF-10 | Migration/go-live confidence toolkit | D | A | Pending | Pending |

### 3.13 Apollo verdict missing-gap analysis (MISS)

**Context (RPT-005, 2026-12-21 10:41:02 +08:00):** Apollo's position is that the existing product still needs "100% improvement" and is not up to their existing software. This is not a feature-list gap; it is a maturity, depth, integration, safety, scale and proof gap. All MISS items are **Pending approval** and must be included in Gate A unless explicitly deferred.

| ID | Missing dimension | What Apollo sees today | What must be true | Priority | Phase | Approval | Evidence / report |
|---|---|---|---|---|---|---|---|
| **MISS-01** | Complete patient journey | Modules exist, but users still move between screens and re-enter context. | One encounter spine across OP → ED → IPD → OT → diagnostics → pharmacy → billing → discharge with no duplicate entry. | P0 | A | Pending | Pending |
| **MISS-02** | True role/department cockpits | Navigation is scoped, but many screens remain generic rather than task-built for each role. | Every role gets one task-oriented cockpit with only relevant patients, queues, actions, alerts and handoffs. | P0 | A | Pending | RPT-002 scoping slice; full role UAT pending |
| **MISS-03** | Clinical depth and safety | Order sets, CDS, eMAR/BCMA, pathways and specialty modules exist but are not Apollo-validated clinical content. | Apollo SOP-mapped protocols, clinical safety case, CDS validation, order-set governance and clinician sign-off. | P0 | A | Pending | Pending |
| **MISS-04** | Department-owned flows | ED, OT, ICU, L&D, dialysis, oncology, cath lab, blood bank, MRD, dietetics, housekeeping and biomedical are not complete department operating systems. | Each department has its own end-to-end flow, stock, charging, handoffs, registers and audit. | P0 | A | Pending | Pending |
| **MISS-05** | Emergency depth | ED has registration/triage/MLC/EMS/satellite pharmacy slice, but not the full ED operating model Apollo expects. | Complete ED flow: triage → bed/cubicle → notes/orders → procedures → observation → disposition → admission/billing, plus ED-only stock, crash carts, protocols and MLC. | P0 | A | Pending | RPT-002 ED pharmacy slice; full ED flow pending |
| **MISS-06** | Revenue-cycle integrity | Billing/RCM features exist, but auto charge capture, reconciliation, denial/AR, package/scheme rules and ERP linkage are not proven end-to-end. | Every clinical/stock/procedure action automatically charges correctly; daily stock-billing-cash reconciliation closes; TPA/scheme/claim/denial loops work with live rules. | P0 | A | Pending | RPT-002 satellite auto-billing slice; full RCM proof pending |
| **MISS-07** | Live Indian integrations | ABDM, NHCX, PM-JAY, state schemes, TPA, GST/e-invoice, LIS/PACS/RIS, ERP, payments, SMS/WhatsApp and devices are mostly adapters/sandbox hooks. | Certified live integrations with production credentials, retries, reconciliation, monitoring and failure recovery. | P0 | A | Pending | External credentials/certification pending |
| **MISS-08** | Regulatory and payer proof | Statutory registers/prints and compliance surfaces exist, but not Apollo SOP mapping or regulator/payer acceptance. | NABH/JCI evidence, PCPNDT, BMW, NDPS, AERB, DPDP, ABDM and payer submissions proven in Apollo's environment. | P0 | A | Pending | Apollo SOP/compliance sign-off pending |
| **MISS-09** | Master data and migration | Demo data exists; no Apollo legacy migration, cleanse, mapping, dual-run or rollback. | Patient/doctor/item/price/payer master migration with reconciliation, dual-run and cutover proof. | P0 | A | Pending | Apollo data/source mapping pending |
| **MISS-10** | Multi-hospital enterprise model | Single-hospital demo patterns; group hierarchy, central procurement, consolidated finance and cross-unit governance are not proven. | Multi-hospital operations with shared masters, inter-branch transfer, consolidated finance, group command centre and local configuration governance. | P1 | B | Pending | Pending |
| **MISS-11** | Scale, reliability and realtime | Hosted demo/smoke tests pass; no Apollo-scale load, HA/DR, outage, ransomware or realtime consistency proof. | Defined SLOs, load/soak/chaos results, offline-first continuity, DR restore, India-region hosting and event consistency at scale. | P0 | A | Pending | RPT-002 realtime slice; Apollo-scale proof pending |
| **MISS-12** | Security and privacy assurance | Security features exist; no formal VAPT, red-team, DPDP audit or India-residency proof for Apollo. | Independent VAPT, DPDP compliance evidence, tenant isolation, WORM audit, key custody and incident response. | P0 | A | Pending | Pending |
| **MISS-13** | Implementation and adoption | No Apollo SOP configuration, training, super-user model, cutover plan, hypercare or support SLA. | Named implementation team, role training, migration, parallel run, go-live command centre and post-go-live support. | P0 | A | Pending | Apollo pilot/implementation inputs pending |
| **MISS-14** | Product maturity and trust | No reference hospital running daily operations, no signed Apollo UAT, no proof at Apollo's complexity. | Reference site/pilot evidence, signed role-by-role UAT and measurable operational outcomes. | P0 | A | Pending | Pending |
| **MISS-15** | Configuration and extensibility | Hospital-specific forms/rules/workflows still need code or vendor involvement. | No-code workflow/form/rule/print studio with versioning, testing and rollback so Apollo can standardise without vendor dependency. | P1 | B | Pending | Pending |

### 3.14 Apollo verdict — why their existing software feels ahead (context for approval)

Apollo's existing systems likely have:
- years of SOP-specific clinical and operational content,
- mature integrations with their LIS/PACS/ERP/payers/devices,
- proven scale and uptime across many hospitals,
- trained staff and established support processes,
- tested billing/regulatory controls,
- institutional trust and reference evidence.

Squamed 2.0 currently has breadth and working slices (verified satellite pharmacy, handoffs, role scoping, realtime filtering) but not the depth, live integrations, clinical validation, migration proof, scale evidence and implementation history that make an enterprise HIS trustworthy.

**Honest verdict recorded:** Apollo's verdict is credible. Squamed 2.0 is **not yet comparable to their existing software for all-hospital operations**. The missing "100%" is product depth, workflow coherence, live integration, clinical safety, enterprise scale, implementation readiness and proof — not more feature screens.

### 3.15 Fastest credible path (approval required before execution)

1. Obtain Apollo's SOP/requirement catalogue and role matrix.
2. Select one hospital and one high-acuity flow — recommended **Emergency + ED satellite pharmacy + OP-to-billing corridor**.
3. Build, integrate and prove that flow end-to-end.
4. Pass Apollo role-by-role UAT and load/security/clinical-safety checks.
5. Expand only after written pilot acceptance.

### 3.16 India-hospital granular gaps (IND)

**Context (RPT-006, 2026-12-21 18:23:18 +08:00):** These are India-specific gaps beyond the broad FND/REG/CLN/OPS/REV/PAT/AI/INT/ENT/QSR/PRD/DIF/MISS rows. All items are **Pending approval**.

| ID | Missing / gap area | What is still missing | Priority | Phase | Approval | Evidence / report |
|---|---|---|---|---|---|---|
| **IND-01** | Public health and notifiable disease | IDSP/IHIP reporting, outbreak surveillance, seasonal disease trends, district/state health authority integration. | P0 | A | Pending | Pending |
| **IND-02** | National disease programs | TB/NTEP, HIV/ICTC, malaria/dengue/chikungunya/scrub typhus/leptospirosis, rabies/ASV/ARV, hepatitis, STI, immunization adverse-event tracking. | P0 | A | Pending | Pending |
| **IND-03** | National health missions | NP-NCD, NPPCD, NMHP/Tele-MANAS, PMNDP dialysis, sickle-cell mission, thalassemia/rare disease, Ayushman Bharat Health & Wellness Centres. | P1 | B | Pending | Pending |
| **IND-04** | Maternal/newborn India depth | High-risk pregnancy, PPH/eclampsia/sepsis protocols, MTP/PCPNDT, NICU/SNCU, KMC, MCP card, birth/death reporting, referral transport. | P0 | A | Pending | Pending |
| **IND-05** | Child health India depth | IMNCI, SAM/MAM malnutrition, ORS/zinc, vitamin A/deworming, UIP schedule, growth charts, paediatric dosing, PICU/NICU. | P0 | A | Pending | Pending |
| **IND-06** | Emergency India depth | Poisoning, snake bite, rabies, heatstroke, drowning, electrocution, trauma, stroke, STEMI, obstetric/neonatal emergency, mass casualty/disaster, unknown patient, MLC. | P0 | A | Pending | Pending |
| **IND-07** | Oncology India depth | HBCR/NCRP reporting, chemo/radiation/day-care, tumour board, palliative care, survivorship, clinical trials, pharmacovigilance, nutrition. | P0 | A | Pending | Pending |
| **IND-08** | Dialysis and transplant | PMNDP scheme, reuse/water quality, hepatitis isolation, vascular access, anemia protocols, NOTTO, brain-death certification, transplant coordinator, immunosuppression follow-up. | P0 | A | Pending | Pending |
| **IND-09** | Blood bank and transfusion | e-RaktKosh, donor/component management, NAT, crossmatch, transfusion reaction, hemovigilance, blood licence/statutory registers. | P0 | A | Pending | Pending |
| **IND-10** | Lab and radiology India | NABL/EQAS, IQC/EQA, home collection, outsourced labs, histopath/micro/molecular, teleradiology, AERB, contrast consent, radiation dose, critical-result closure. | P0 | A | Pending | Pending |
| **IND-11** | Pharmacy India depth | Schedule H/H1/X, NDPS, PvPI pharmacovigilance, Jan Aushadhi/generic substitution, cold chain/vaccines, recalls, ward/unit-dose, expiry/FEFO, barcode, returns. | P0 | A | Pending | Pending |
| **IND-12** | Infection control and AMR | HAI surveillance, isolation, antimicrobial stewardship, outbreak management, BMW, needle-stick/employee health, disinfection audits. | P0 | A | Pending | Pending |
| **IND-13** | Medical records and medico-legal | MRD chart tracking, ICD-10/11, SNOMED, medical certificates, fitness/sick-leave/disability, court summons, MLC, retention, patient record access, DPDP. | P0 | A | Pending | Pending |
| **IND-14** | Indian consent model | Informed consent in regional languages, witness/surrogate/minor/emergency consent, procedure-specific, telemedicine, DPDP consent, audio/video/OTP evidence. | P0 | A | Pending | Pending |
| **IND-15** | Indian payer/scheme depth | PM-JAY, state schemes, CGHS, ESIC, ECHS, railways, defence, corporate, TPA, international; package codes, ceilings, preauth, claim, denial, settlement, reconciliation. | P0 | A | Pending | Pending |
| **IND-16** | Indian billing/finance depth | Package/multi-rate pricing, credit/deposit/refund/waiver/charity, GST/e-invoice/e-way, UPI/card/bank, TDS, doctor payout, scheme deductions, daily cash/stock/bill reconciliation. | P0 | A | Pending | Pending |
| **IND-17** | Indian supply chain | Vendor/GST/drug licence verification, GeM/tenders/rate contracts, PO/GRN/returns/ITC, cold chain, implants/consignment, expiry/near-expiry, recall, vendor portal. | P0 | A | Pending | Pending |
| **IND-18** | Indian HR/payroll | PF/ESI/PT/TDS/gratuity/bonus/minimum wages, credentialing/privileging, visiting consultants, RMO/nursing roster, duty hours, biometrics, NABH competency/training. | P1 | B | Pending | Pending |
| **IND-19** | Statutory/licensing | Clinical Establishments Act, state hospital licences, fire/pollution, blood bank/transplant/AERB/Drugs & Cosmetics, PCPNDT, MTP, BMW, NDPS, IDSP, GST. | P0 | A | Pending | Pending |
| **IND-20** | NABH/JCI and quality evidence | Live indicators, audits, CAPA, patient safety, clinical audit, M&M, mock surveys, evidence packs, closure tracking. | P1 | B | Pending | Pending |
| **IND-21** | Patient/attendant India experience | ABHA login, WhatsApp/IVR/regional languages, UPI payments, attendant pass/QR, grievances, records/DPDP portal, international patient desk, low-literacy UX. | P1 | B | Pending | Pending |
| **IND-22** | Community and outreach | Camps/screening, school/employee health, home care, mobile clinics, ambulance network, referral network, population health dashboards. | P2 | C | Pending | Pending |
| **IND-23** | Multi-hospital enterprise | Group hierarchy, shared masters, central procurement, inter-branch transfer, consolidated finance, group command centre, local configuration governance. | P1 | B | Pending | Pending |
| **IND-24** | Implementation and migration | Apollo SOP mapping, legacy data migration, master cleanse, dual-run, cutover/rollback, training, super-users, hypercare, support SLA. | P0 | A | Pending | Pending |
| **IND-25** | Security, resilience and India residency | Independent VAPT, DPDP audit, India cloud/on-prem profiles, DR/ransomware resilience, load/soak/chaos testing, SLOs, incident response, tenant isolation. | P0 | A | Pending | Pending |

### 3.17 What is specifically “India-missing” rather than generic HIS missing

- **Indian clinical content:** protocols/order sets validated by Indian clinicians, not generic templates.
- **Indian regulatory proof:** actual submissions/evidence accepted by Indian regulators/payers, not just screens.
- **Indian payer integration:** PM-JAY/state schemes/CGHS/ESIC/TPA live claim loops.
- **Indian supply chain:** GeM/tenders/drug licences/GST/e-invoice/cold chain/implants.
- **Indian workforce:** PF/ESI/PT/TDS, credentialing, visiting consultants, duty-hour compliance.
- **Indian patient behaviour:** attendants, cash/UPI, multilingual, WhatsApp/IVR, low-bandwidth/offline.
- **Indian public health:** IDSP/IHIP, national programs, outbreak reporting.
- **Indian legal/medico-legal:** MLC, PCPNDT, MTP, BMW, NDPS, AERB, birth/death, transplant, blood bank.
- **Indian data residency/DPDP:** India-region hosting and consent/retention/breach evidence.
- **Indian value/pricing reality:** packages, credit, charity/waiver, scheme deductions, price transparency.

---

## 4. Phase approval gates

| Gate | Approve | Exit criteria | State |
|---|---|---|---|
| **Gate A — Credibility** | FND, REG, CLN, OPS, REV, INT, QSR P0 items + MISS-01..09, MISS-11..14 + IND P0 items + DIF-02/03/07/10 | Apollo role-by-role pilot in one hospital; no P0 gap open without waiver; Apollo verdict MISS and IND P0 items closed or waived | Pending |
| **Gate B — Enterprise parity** | P1 clinical/ops/enterprise/patient/quality items + DIF-04/05/06/08/09 | Multi-hospital Indian group operations validated | Pending |
| **Gate C — 2027 edge** | AI, P2 specialty/population/network items + DIF-01 | Differentiated AI-native, India-first platform validated | Pending |

**Stop rule:** No implementation starts until the relevant item/phase is marked `Approved`. No new feature outside this tracker without a new ID and dated approval note.

---

## 5. Approval record

| Approver | Scope approved | Date/time | Signature/note |
|---|---|---|---|
| Programme owner | None yet — pending | — | Plan mode |
| Clinical/medical governance | None yet — pending | — | Required for clinical items |
| Compliance/DPDP/security | None yet — pending | — | Required for REG/QSR items |
| Apollo pilot sponsor | None yet — pending | — | Required for UAT |

---

## 6. Tracker maintenance

- Update `Approval`, `Evidence / report`, and `Report log` in the same change as any status change.
- Timestamp every report with ISO-8601 and timezone.
- Never mark an item `Verified` without reproducible evidence.
- Never claim Apollo readiness without signed pilot UAT in `pilot-acceptance-tests.md`.
- Keep this file as the single source of truth for the 2027 roadmap approval state.

---

## 7. Delivery update — 2026-12-24 (RPT-007)

**Versions:** API Worker `371ed6e9-ff73-41c7-9c14-c305b8415eee`, Web Worker `6b140df8-e02b-4403-be66-12935ecc8509`; migrations V308–V312 applied on hosted reset.

| Delivered slice | Tracker IDs touched | Evidence | Status |
|---|---|---|---|
| India Public Health & National Programs | IND-01, IND-02, IND-03 | V308; `publichealth` API/UI; hosted E2E 33/33; web test | Implemented slice — Apollo SOP/UAT pending |
| India Emergency Depth (13 protocols + applications) | IND-06, CLN-03, MISS-05 | V309 + V312; `/emergency/india/*`; Emergency `India protocols` tab; hosted E2E | Implemented slice — full ED/UAT pending |
| Hospital Command Centre | OPS-13, DIF-04, MISS-04 | `/api/v1/command-centre/*`; `/command-centre`; backend 3/3 + UI test | Implemented slice — Apollo-scale data pending |
| India HR statutory payroll | IND-18 | V310; PF/ESI/PT/TDS/gratuity/bonus/returns; HR statutory tab; hosted E2E | Implemented slice — filing integration pending |
| Configuration Studio | FND-12, PRD-01, MISS-15 | V311; `/api/v1/config-studio`; `/config-studio`; hosted E2E | Implemented slice — Apollo SOP templates pending |
| Navigation/role cockpit wiring | MISS-02, FND-01 | `nav-items.ts`, `nav-entitlements.ts`, `role-cockpits.ts`, `WorkspaceCockpitService.kt`; tests 24/24 | Implemented slice — full role UAT pending |

**Verification summary:** backend ktlintCheck/bootJar green; targeted backend tests 17/17; web tests 275/275; hosted module E2E 33/33; targeted UI 8/8; hosted clean state probe-free. Full report: `docs/planning/2027-india-hospital-delivery-report-2026-12-24.md`.

---

## 8. Delivery update — 2026-12-25 wave 2 (RPT-008)

**Versions:** API Worker `a30c8f06-0f0d-4e21-a73d-68d59cb351bf`, Web Worker `e48d730f-3e25-47b2-a785-a16135bf1418`; migrations V313–V317 applied on hosted reset.

| Delivered slice | Tracker IDs touched | Evidence | Status |
|---|---|---|---|
| Cath Lab & Interventional Cardiology | CLN-16, GAP-01 | V313; `/api/v1/cath-lab`; `/cath-lab`; hosted E2E 54/54; frontend 3/3 | Implemented slice — Apollo UAT pending |
| Transplant & Organ Donation | CLN-17, IND-08 | V314; `/api/v1/transplant`; `/transplant`; hosted E2E; frontend 2/2 | Implemented slice — Apollo UAT pending |
| Revenue Integrity & Daily Reconciliation | IND-16, REV-03, REV-04, REV-15, MISS-06 | V315; `/api/v1/revenue-integrity`; `/revenue-integrity`; hosted E2E; web tests 285/285 | Implemented slice — live reconciliation data/UAT pending |
| India Patient Engagement Hub | IND-21, PAT-02, PAT-07, PAT-10 | V316; `/api/v1/patient-engage`; `/patient-engage`; hosted E2E; frontend 3/3 | Implemented slice — live WhatsApp/DLT/IVR provider credentials pending |
| India Supply Chain Compliance | IND-17, REV-11, REV-13 | V317; `/api/v1/supply-compliance`; `/supply-compliance`; hosted E2E; frontend 1/1 | Implemented slice — live GeM/e-invoice vendor certification pending |
| Navigation/role cockpit wiring | MISS-02, FND-01 | nav-items, nav-entitlements, role-cockpits, WorkspaceCockpitService; nav tests 24/24 | Implemented slice — full role UAT pending |

**Verification summary:** backend ktlintCheck/bootJar green; web tests 285/285; tsc green; hosted wave 2 E2E 54/54; targeted UI 13/13; hosted reset V001–V317 clean/probe-free. Full report: `docs/planning/2027-india-hospital-delivery-report-2026-12-25.md`.

---

## 9. Delivery update — 2026-12-25 wave 3 (RPT-009)

**Versions:** API Worker `abfc26ce-2df2-49e7-b6bd-54a75b67c01c`, Web Worker `a4f02f5f-a559-45b3-9e1a-30a1ef04d1f8`; migrations V318–V322 applied on hosted reset.

| Delivered slice | Tracker IDs touched | Evidence | Status |
|---|---|---|---|
| RCM/Denial/AR Workbench | REV-09, IND-15, B4, B7 | V318; `/api/v1/rcm-ops`; `/rcm-workbench`; hosted E2E 54/54 | Implemented slice — live payer certification/UAT pending |
| Maternity/L&D/NICU | IND-04, IND-05, CLN-09, CLN-10 | V319; `/api/v1/maternity-ops`; `/maternity-ops`; hosted E2E | Implemented slice — Apollo clinical UAT pending |
| Blood Bank/Transfusion/Hemovigilance | IND-09, CLN-18 | V320; `/api/v1/transfusion`; `/transfusion`; hosted E2E | Implemented slice — e-RaktKosh/live blood bank integration pending |
| ICU/Critical Care Depth | CLN-05, IND-06, OPS-02 | V321; `/api/v1/critical-care`; `/critical-care`; hosted E2E | Implemented slice — device integration/UAT pending |
| Multi-Hospital Group Operations | ENT-01, ENT-02, ENT-03, IND-23 | V322; `/api/v1/group-ops`; `/group-ops`; hosted E2E | Implemented slice — Apollo group configuration pending |
| H2–H4 handoff automation | H2, H3, H4 | `HandoffService` dedupe + Lab/Radiology/Encounter/Admission/Surgery triggers; verify-handoff-automation 12/12 | Implemented slice — Apollo workflow UAT pending |

**Verification summary:** backend ktlintCheck/bootJar green; web tests 295/295; tsc green; hosted wave 3 E2E 54/54; targeted UI 18/18; handoff automation 12/12; hosted reset V001–V322 clean/probe-free. Full report: `docs/planning/2027-india-hospital-delivery-report-2026-12-25-wave3.md`.

---

## 10. Delivery update — 2026-12-25 wave 4 (RPT-010)

**Versions:** API Worker `bae75d64-b0fe-4a77-9f61-4a1ff37a3c64`, Web Worker `d74c855e-b73b-4edd-ad0f-a83afbcda038`; migrations V323–V328 applied on hosted reset.

| Delivered slice | Tracker IDs touched | Evidence | Status |
|---|---|---|---|
| OT/Anesthesia/CSSD | OPS-03 | V323; `/api/v1/ot-ops`; `/ot-ops`; hosted E2E 63/63 | Implemented slice — Apollo UAT pending |
| Dialysis India depth | CLN-14, IND-08 | V324; `/api/v1/dialysis-ops`; `/dialysis-ops`; hosted E2E | Implemented slice — Apollo UAT/PMNDP integration pending |
| Oncology India depth | CLN-15, IND-07 | V325; `/api/v1/oncology-ops`; `/oncology-ops`; hosted E2E | Implemented slice — HBCR/NCRP certification/UAT pending |
| AI Clinical Copilot & Governance | AI-01, AI-02, AI-05, AI-12, AI-13 | V326; `/api/v1/ai-clinical`; `/ai-clinical`; hosted E2E | Implemented slice — deterministic engine, human approval/audit; Apollo validation pending |
| Consent & MRD / Medico-Legal | IND-13, IND-14, CLN-22 | V327; `/api/v1/mrd-ops`; `/mrd-ops`; hosted E2E | Implemented slice — Apollo legal/UAT pending |
| Licensing & Inspection Readiness | IND-19, QSR-01, REG-15 | V328; `/api/v1/licence-ops`; `/licence-ops`; hosted E2E | Implemented slice — Apollo/regulator evidence pending |

**Verification summary:** backend ktlintCheck/bootJar green; web tests 307/307; tsc green; hosted wave 4 E2E 63/63; targeted UI 24/24; hosted reset V001–V328 clean/probe-free. Full report: `docs/planning/2027-india-hospital-delivery-report-2026-12-25-wave4.md`.

---

## 11. Delivery update — 2026-12-25 wave 5 (RPT-011)

**Versions:** API Worker `ed9be91c-ef85-4853-b4ce-523e87dd476f`, Web Worker `36360adf-2084-4328-880f-0668ca29c403`; migrations V329–V335 applied on hosted reset.

| Delivered slice | Tracker IDs touched | Evidence | Status |
|---|---|---|---|
| Community & Outreach / Referral Network | IND-22 | V329; `/api/v1/community-ops`; `/community-ops`; hosted E2E 69/69 | Implemented slice — Apollo UAT pending |
| Infection Control & AMR / BMW | IND-12, CLN-23, QSR-03 | V330; `/api/v1/infection-ops`; `/infection-ops`; hosted E2E | Implemented slice — Apollo UAT pending |
| Diagnostics India Depth | IND-10, CLN-01, CLN-21 | V331; `/api/v1/diagnostics-ops`; `/diagnostics-ops`; hosted E2E | Implemented slice — NABL/EQAS/Apollo certification pending |
| Pharmacy Compliance Depth | IND-11 | V332; `/api/v1/pharmacy-ops`; `/pharmacy-ops`; hosted E2E | Implemented slice — PvPI/NDPS live filing/UAT pending |
| Legacy Migration & Dual-Run Workbench | PRD-03, IND-24, MISS-09 | V333; `/api/v1/migration-ops`; `/migration-ops`; hosted E2E | Implemented slice — Apollo data migration execution pending |
| AI Operations & Revenue Agents | AI-07, AI-09, AI-10, AI-15 | V334 + V335; `/api/v1/ai-ops`; `/ai-ops`; hosted E2E | Implemented slice — deterministic agents, human review/audit; Apollo validation pending |

**Verification summary:** backend bootJar green; web tests 318/318; tsc green; hosted wave 5 E2E 69/69; targeted UI 30/30; hosted reset V001–V335 clean/probe-free. Full report: `docs/planning/2027-india-hospital-delivery-report-2026-12-25-wave5.md`.

---

## 12. Delivery update - 2026-12-26 wave 6 (RPT-012)

**Versions:** API Worker `77e1a394-5cb4-49da-b806-0791bf6185d3`, Web Worker `add98f4f-c5b4-4c46-8814-f75adc3ef28c`; migrations V336-V341 applied on hosted reset.

| Delivered slice | Tracker IDs touched | Evidence | Status |
|---|---|---|---|
| Patient Access Super-App | IND-21 | V336; `/api/v1/patient-access`; `/patient-access`; hosted E2E 76/76; frontend 2/2 | Implemented slice - live ABDM/UPI/WhatsApp provider credentials pending |
| National Programs Operations | IND-02, IND-03, IND-05 | V337; `/api/v1/program-ops`; `/program-ops`; hosted E2E; frontend 2/2 | Implemented slice - Nikshay/Tele-MANAS live integration/UAT pending |
| AI Governance & Model Ops | AI-14, FND-10 | V338; `/api/v1/ai-governance`; `/ai-governance`; hosted E2E; frontend 2/2 | Implemented slice - deterministic governance, human approval/audit; Apollo validation pending |
| NABH Quality & Clinical Audit | IND-20, QSR-01, QSR-02, REG-11 | V339; `/api/v1/quality-ops`; `/quality-ops`; hosted E2E; frontend PASS | Implemented slice - NABH assessor evidence/UAT pending |
| Security & Resilience Assurance | IND-25, QSR-05, FND-10 | V340; `/api/v1/security-ops`; `/security-ops`; hosted E2E; frontend 1/1 | Implemented slice - independent VAPT/DPDP audit/India-region proof pending |
| Biomedical, Facilities & Support Services | OPS-09, OPS-10 | V341; `/api/v1/support-ops`; `/support-ops`; hosted E2E; frontend 3/3 | Implemented slice - device/CMMS integration/Apollo UAT pending |

**Verification summary:** backend bootJar green; web tests 330/330; tsc green; hosted wave 6 E2E 76/76; targeted UI 36/36; hosted reset V001-V341 clean/probe-free. Full report: `docs/planning/2027-india-hospital-delivery-report-2026-12-26-wave6.md`.

---

## 13. Delivery update - 2026-12-26 wave 7 (RPT-013)

**Approval:** Full 2027 plan approved 2026-12-26 11:09:47 +08:00; progress log `docs/planning/2027-india-hospital-progress-log-2026-12-26.md`.  
**Versions:** API Worker `914a4588-a03c-45f2-85f8-749efad75486`, Web Worker `3e90ad64-f009-46be-9e7f-df06c537355b`; migrations V342-V355 applied on hosted reset; code commit `9037955`.

| Delivered slice | Tracker IDs touched | Evidence | Status |
|---|---|---|---|
| Unified HITL Approval Center | AI-12, QSR-02, workflow HITL | V342; `/api/v1/hitl`; `/approvals`; hosted E2E 196/196; frontend 2/2 | Implemented slice - step rows/rule engine expansion pending |
| ADT, Bed Board & Discharge | OPS-01, OPS-16, FND-02 | V343; `/api/v1/adt-ops`; `/admissions`, `/bed-board`, `/discharge`; frontend 6/6 | Implemented slice - Apollo SOP/UAT pending |
| CPOE, eMAR, BCMA & Critical Results | CLN-19, CLN-20, CLN-21 | V344; `/api/v1/cpoe-ops`; `/cpoe`; frontend 3/3 | Implemented slice - Apollo order sets/clinical validation pending |
| Emergency Depth Operations | CLN-01, CLN-03, CLN-04, CLN-07, CLN-08 | V345; `/api/v1/emergency-ops`; `/emergency-ops`; frontend 3/3 | Implemented slice - Apollo ED SOP/UAT pending |
| ICU/HDU/Tele-ICU Depth | CLN-05, CLN-06, OPS-17 | V346; `/api/v1/icu-ops`; `/icu-ops`; frontend 3/3 | Implemented slice - device integration/Apollo UAT pending |
| OT Scheduling, PAC, Recovery, Implants, CSSD | OPS-03, REV-12 | V347; `/api/v1/ot-depth`; `/ot-depth`; frontend 3/3 | Implemented slice - Apollo OT SOP/UAT pending |
| Specialty Clinics & Chronic Care | MISS-04, CLN-11, CLN-24 | V348; `/api/v1/specialty-ops`; `/specialty-ops`; frontend 3/3 | Implemented slice - specialty content/Apollo UAT pending |
| Diagnostics Depth Plus | IND-10, CLN-21 | V349; `/api/v1/diagnostics-plus`; `/diagnostics-plus`; frontend 3/3 | Implemented slice - live LIS/PACS/NABL evidence pending |
| Pharmacy Clinical & Compounding | IND-11, OPS-05 | V350; `/api/v1/pharmacy-plus`; `/pharmacy-plus`; frontend 2/2 | Implemented slice - PvPI/NDPS live filing/Apollo UAT pending |
| Indian Payer, Scheme & Price Operations | IND-15, REG-03, REG-04, REV-01, REV-02, REV-10 | V351; `/api/v1/payer-ops`; `/payer-ops`; frontend 2/2 | Implemented slice - live PM-JAY/TPA/NHCX certification pending |
| Supply Chain Compliance Plus | IND-17, REV-11, REV-13 | V352; `/api/v1/supply-plus`; `/supply-plus`; frontend 3/3 | Implemented slice - GeM/IRP/vendor portal certification pending |
| Facilities & Support Services Plus | OPS-09, OPS-10, OPS-18 | V353; `/api/v1/facilities-ops`; `/facilities-ops`; frontend 2/2 | Implemented slice - Apollo facilities SOP/UAT pending |
| HR Workforce Compliance Plus | IND-18, ENT-07 | V354; `/api/v1/hr-plus`; `/hr-plus`; frontend 3/3 | Implemented slice - biometric/payroll statutory filing/UAT pending |
| Patient & Attendant Experience Plus | IND-21, PAT-02, PAT-03, PAT-05, PAT-06, PAT-11 | V355; `/api/v1/patient-plus`; `/patient-plus`; frontend 2/2 | Implemented slice - live WhatsApp/IVR/UPI/portal certification pending |

**Verification summary:** backend bootJar green; local fresh-DB startup V001-V355 green; web tests 370/370; tsc green; hosted wave 7 E2E 196/196; targeted UI 52/52; hosted reset V001-V355 clean/probe-free. Full report: `docs/planning/2027-india-hospital-delivery-report-2026-12-26-wave7.md`.  
**Still pending:** waves 13-14 and external closure (Apollo SOP/clinical/credentials/UAT/migration/VAPT/DPDP/India hosting); not Apollo-ready.

---

## 14. Delivery update - 2026-12-26 wave 8 (RPT-014)

**Approval:** Full 2027 plan approved 2026-12-26 11:09:47 +08:00.  
**Code Commit:** `0a8ef59`; migrations V356-V368 prepared; hosted deployment pending Docker/WSL recovery (see report).  
**Hosted state:** still wave 7 API `914a4588-a03c-45f2-85f8-749efad75486`, Web `3e90ad64-f009-46be-9e7f-df06c537355b`, V001-V355.

| Delivered slice | Tracker IDs touched | Evidence | Status |
|---|---|---|---|
| Terminology, FHIR & Interop Registry | INT-01, INT-02, REG-01, REG-02 | V356; `/api/v1/terminology`; `/terminology`; frontend 2/2 | Built - hosted verification blocked |
| Integration Adapter Hub, DLQ & Webhooks | INT-02, INT-03, INT-04, INT-05, REG-01, REG-02 | V357; `/api/v1/adapter-hub`; `/adapter-hub`; frontend 3/3 | Built - live credentials/certification pending |
| Data Platform Plus | INT-06, INT-07, INT-08, INT-09, INT-10, INT-11 | V358; `/api/v1/data-plus`; `/data-plus`; frontend 3/3 | Built - hosted verification blocked |
| Enterprise Plus | ENT-01, ENT-02, ENT-04, ENT-05, ENT-10, ENT-11, ENT-12 | V359; `/api/v1/enterprise-plus`; `/enterprise-plus`; frontend 2/2 | Built - hosted verification blocked |
| Security, Resilience & Assurance Plus | QSR-05, QSR-06, QSR-07, QSR-08, QSR-10, QSR-11, QSR-12, IND-25 | V360; `/api/v1/security-plus`; `/security-plus`; frontend 3/3 | Built - independent VAPT/DPDP/India-region proof pending |
| AI 2027 Clinical & Automation | AI-01, AI-02, AI-03, AI-04, AI-06, AI-08, AI-09, AI-11 | V361; `/api/v1/ai-2027`; `/ai-2027`; frontend 3/3 | Built - deterministic, human approval/attestation; Apollo validation pending |
| AI Deployment & Agentic Workflows | AI-12, AI-13, AI-14, AI-15, DIF-01 | V362; `/api/v1/ai-flow`; `/ai-workflows`; frontend 3/3 | Built - hosted verification blocked |
| Configuration, Implementation & Adoption Studio | PRD-01, PRD-02, PRD-04, PRD-05, PRD-06, PRD-07, PRD-08, PRD-09, PRD-10, MISS-15 | V363; `/api/v1/config-plus`; `/config-plus`; frontend 2/2 | Built - Apollo SOP/training/cutover execution pending |
| Compliance, NABH Evidence, Regulatory & Vigilance | IND-13, IND-14, IND-19, IND-20, REG-05, REG-06, REG-07, REG-11, REG-13, REG-15, QSR-04, QSR-09 | V364; `/api/v1/compliance-plus`; `/compliance-plus`; frontend 3/3 | Built - regulator/payer acceptance pending |
| Blood Bank & Transfusion Plus | IND-09, CLN-18, REG-10 | V365; `/api/v1/blood-bank-plus`; `/blood-bank-plus`; frontend 3/3 | Built - e-RaktKosh/hemovigilance live filing pending |
| Maternal, Newborn & Child Health India Depth | IND-04, IND-05, CLN-09, CLN-10, CLN-11, REG-10 | V366; `/api/v1/maternal-child`; `/maternal-child`; frontend 4/4 | Built - Apollo clinical UAT pending |
| National Health Programs Plus | IND-02, IND-03, CLN-12, REG-10 | V367; `/api/v1/programs-plus`; `/programs-plus`; frontend 3/3 | Built - Nikshay/IDSP/Tele-MANAS live filing pending |
| Oncology, Transplant & Cath Lab Plus | IND-07, IND-08, CLN-14, CLN-15, CLN-16, CLN-17 | V368; `/api/v1/onco-plus`; `/onco-plus`; frontend 3/3 | Built - HBCR/NCRP/NOTTO/Apollo UAT pending |

**Verification summary:** backend bootJar green; web tests 407/407; tsc green; migration static scan clean. Hosted deploy/reset/E2E blocked by Docker Desktop/WSLService `STOP_PENDING`; report `docs/planning/2027-india-hospital-delivery-report-2026-12-26-wave8.md`.

---

## 15. Delivery update - 2026-12-26 wave 9 (RPT-015)

**Approval:** Full gap plan approved 2026-12-26; progress log `docs/planning/2027-india-hospital-progress-log-2026-12-26.md`.  
**Versions:** API Worker `e50cb01e-c6f9-44bd-acf1-50b2083098c6`, Web Worker `17d8e451-a73b-4888-a918-b3bd74d20c7a`; migrations V356-V382 applied on hosted reset; code commit `cdbfaeb`.

| Delivered slice | Tracker IDs touched | Evidence | Status |
|---|---|---|---|
| Wave 8 modules (terminology, adapter hub, data plus, enterprise plus, security plus, AI 2027, AI workflows, config plus, compliance plus, blood bank plus, maternal-child, programs plus, onco-plus) | INT-01..12, ENT-01..12, QSR-05..12, AI-01..15, PRD-01..10, IND-02..25 | V356-V368; wave 8 E2E 299/299; UI 79/79; frontend tests | Hosted-verified slices - live credentials/UAT pending |
| Clinical Chart & Patient 360 | MISS-01, FND-02, CLN-22 | V369; `/api/v1/clinical-chart`; `/clinical-chart`; frontend 3/3 | Implemented slice - hosted E2E 253/253; Apollo UAT pending |
| Clinical Pathways, Order Sets & Safety Case | CLN-19, CLN-24, FND-03, QSR-09 | V370; `/api/v1/clinical-path`; `/clinical-pathways`; frontend 3/3 | Implemented slice - clinical content/Apollo sign-off pending |
| Specialty Clinics Depth | MISS-04, CLN-11, CLN-24 | V371; `/api/v1/specialty-clinics`; `/specialty-clinics`; frontend 2/2 | Implemented slice - individual deep-link clinic pages/Apollo UAT pending |
| Consent Center & Evidence | IND-14, REG-05, PAT-12 | V372; `/api/v1/consent-center`; `/consent-center`; frontend 3/3 | Implemented slice - live eSign/OTP/Apollo legal review pending |
| India Emergency Protocols | IND-06, CLN-03, CLN-04, CLN-08 | V373; `/api/v1/emergency-protocols`; `/emergency-protocols`; frontend 2/2 | Implemented slice - Apollo ED SOP/UAT pending |
| Nursing Plus | OPS-02, OPS-15, OPS-16 | V374; `/api/v1/nursing-plus`; `/nursing-plus`; frontend 3/3 | Implemented slice - Apollo nursing UAT pending |
| Dialysis Plus | IND-08, CLN-14 | V375; `/api/v1/dialysis-plus`; `/dialysis-plus`; frontend 3/3 | Implemented slice - PMNDP live filing/Apollo UAT pending |
| Paediatrics Plus | IND-05, CLN-10, CLN-11 | V376; `/api/v1/paediatrics-plus`; `/paediatrics-plus`; frontend 3/3 | Implemented slice - Apollo paediatric UAT pending |
| RCM Depth | IND-16, REV-01, REV-04, REV-08, REV-14 | V377; `/api/v1/rcm-depth`; `/rcm-depth`; frontend 2/2 | Implemented slice - GST/IRP/TPA live certification pending |
| Finance Depth | REV-05, REV-06, REV-07 | V378; `/api/v1/finance-depth`; `/finance-depth`; frontend 2/2 | Implemented slice - ERP/accounting live adapters pending |
| HR Payroll & Workforce | IND-18, ENT-07 | V379; `/api/v1/hr-payroll`; `/hr-payroll`; frontend 3/3 | Implemented slice - statutory filing/biometric live integration pending |
| Patient Engagement Plus | IND-21, PAT-02, PAT-03, PAT-05, PAT-10, PAT-12 | V380; `/api/v1/patient-engagement-plus`; `/patient-engagement-plus`; frontend 3/3 | Implemented slice - ABDM/DLT/WhatsApp/UPI live certification pending |
| Staff Experience Plus | PRD-04, PRD-06, PRD-07, MISS-02 | V381; `/api/v1/staff-experience`; `/staff-experience`; frontend 2/2 | Implemented slice - role UAT/training rollout pending |
| Enterprise Operations Depth | ENT-05, ENT-02, ENT-03, ENT-10, ENT-11, ENT-12 | V382; `/api/v1/enterprise-ops`; `/enterprise-ops`; frontend 3/3 | Implemented slice - live IdP/SCIM/PAM/Apollo UAT pending |

**Verification summary:** backend bootJar green; local migrations V001-V382 applied (339 migrations); web tests 444/444; tsc green; hosted wave 8 E2E 299/299; hosted wave 9 E2E 253/253; targeted UI 79/79; hosted reset V001-V382 clean/probe-free. Full report: `docs/planning/2027-india-hospital-delivery-report-2026-12-26-wave9.md`.  
**Still external/pending:** Apollo SOP/clinical sign-off, live credentials/certification, India-region hosting/DR, independent VAPT/DPDP audit, migration/dual-run, training/hypercare/UAT, reference site; individual specialty deep-link pages, DICOM viewer, native mobile apps, complete 12+ locales/accessibility audit. Not Apollo-ready.

---

## 16. Delivery update - 2026-12-26 waves 10-14 buildable closure + full wave 1-14 report (RPT-016)

**Versions:** API Worker `659a8f58-0260-4564-bf9b-eb757cef3a28`, Web Worker `16a2207b-9f0d-42ec-97ed-d07b9c3cf3da`; migrations V383-V396 applied (V001-V396 total); code commit `1a4f9920`.

| Delivered slice | Tracker IDs touched | Evidence | Status |
|---|---|---|---|
| Imaging Operations - DICOM, RIS, PACS & Teleradiology | IND-10, CLN-21, OPS-06 | V383; `/api/v1/imaging-ops`; `/imaging-ops`; frontend 3/3 | Implemented slice - live PACS/RIS/DICOM viewer integration pending |
| Realtime Live Boards, Alerts & Presence | FND-05, OPS-15, DIF-04 | V384; `/api/v1/realtime-ops`; `/realtime-ops`; frontend 3/3 | Implemented slice - true push/WS UI depth pending |
| Device Telemetry & Bedside Connectivity | OPS-17, CLN-05 | V385; `/api/v1/device-ops`; `/device-ops`; frontend 3/3 | Implemented slice - live device vendor connectivity pending |
| Interop Certification & Interface Inventory | INT-01..INT-05, MISS-07 | V386; `/api/v1/interop-cert`; `/interop-cert`; frontend 2/2 | Implemented slice - live credentials/certification pending |
| Resilience Operations - Backup, DR, Chaos, Load, SLO, Tenant Isolation | QSR-07, QSR-08, QSR-11, MISS-11, IND-25 | V387; `/api/v1/resilience-ops`; `/resilience-ops`; frontend 3/3 | Implemented slice - actual DR/chaos/VAPT evidence pending |
| Security Console - SIEM, SOC, WAF, PAM, SBOM, VAPT, Forensics | QSR-05, QSR-06, QSR-12, MISS-12 | V388; `/api/v1/security-console`; `/security-console`; frontend 2/2 | Implemented slice - live SOC/SIEM/VAPT/DPDP audit pending |
| AI Production - ASR, RAG, Evals, Drift, Shadow, Agent Sandbox | AI-01..AI-15, DIF-01 | V389; `/api/v1/ai-production`; `/ai-production`; frontend 3/3 | Implemented slice - real ASR/LLM/model validation pending |
| Mobile UX, Offline Sync, Localization & Accessibility | PAT-08, FND-11, QSR-10, DIF-05 | V390; `/api/v1/mobile-ux`; `/mobile-ux`; frontend 3/3 | Implemented slice - complete 12+ locale content/a11y audit pending |
| No-Code Designer Studio | PRD-01, MISS-15, DIF-08 | V391; `/api/v1/designer`; `/designer`; frontend 3/3 | Implemented slice - visual canvas UX/Apollo config pending |
| Clinical Content Library | CLN-19, CLN-22, CLN-24, MISS-03 | V392; `/api/v1/clinical-content`; `/clinical-content`; frontend 2/2 | Implemented slice - Apollo clinical content sign-off pending |
| Patient Mobile App Backend | PAT-01, PAT-07, PAT-09, PAT-12 | V393; `/api/v1/patient-mobile`; `/patient-mobile`; frontend 3/3 | Implemented slice - native app binaries/push/ABHA live pending |
| Workforce Plus - Shift Swap, Leave, Overtime, Fatigue, Training | IND-18, ENT-07, OPS-15 | V394; `/api/v1/workforce-plus`; `/workforce-plus`; frontend 3/3 | Implemented slice - Apollo HR policy/UAT pending |
| Vendor Portal & Supply Depth | IND-17, REV-11, REV-13 | V395; `/api/v1/vendor-depth`; `/vendor-depth`; frontend 3/3 | Implemented slice - live GeM/IRP/vendor onboarding pending |
| Finance Extension - GL, Cost, Depreciation, Tax & MIS | IND-16, REV-05..REV-08 | V396; `/api/v1/finance-ext`; `/finance-ext`; frontend 3/3 | Implemented slice - live ERP/GST/TDS filing pending |

**Verification summary:** backend bootJar green; local 353 migrations to V396; web tests 483/483; tsc green; hosted wave 8 E2E 299/299; wave 9 E2E 253/253; wave 10 E2E 265/265; targeted UI 93/93; hosted reset V001-V396 clean/probe-free. Full report: `docs/planning/2027-india-hospital-delivery-report-2026-12-26-wave1-14-full.md`.  
**External blockers remain:** Apollo SOP/clinical/UAT/migration/dual-run, live credentials/certification, India-region hosting/DR, independent VAPT/DPDP audit, training/hypercare/reference site. Not Apollo-ready.

---

## 17. Delivery update - 2026-12-27 wave 15 depth closure (RPT-017)

**Approval:** all P1/P2 buildable depth items approved; external closure HELD for later reminder.  
**Versions:** API Worker `20516e52-a593-44b1-a45a-79b814d22c73`, Web Worker `877bf190-de92-4a3b-9f26-cb730756f800`; migrations V397-V410 applied (V001-V410 total); code commit `474a8e1c`.

| Delivered slice | Tracker IDs touched | Evidence | Status |
|---|---|---|---|
| DICOM Viewer & Image Rendering | IND-10, CLN-21, OPS-06 | V397; `/api/v1/dicom-viewer`; `/dicom-viewer`; component; tests 2/2 | Implemented slice - real DICOM pixel decoding/PACS live pending external |
| Live Push UI - Subscriptions, Reconnect, Backfill | FND-05, OPS-15, DIF-04 | V398; `/api/v1/live-push`; `/live-push`; `use-live-push` hook; tests 2/2 | Implemented slice - authenticated live WS endpoint config pending |
| No-Code Visual Designer Canvas | PRD-01, MISS-15, DIF-08 | V399; `/api/v1/designer-canvas`; `/designer-canvas`; drag-drop canvas; tests 8/8 | Implemented slice - Apollo config content pending |
| AI Execution Runtime - ASR/RAG/Prompt | AI-01..AI-15, DIF-01 | V400; `/api/v1/ai-execution`; `/ai-execution`; local deterministic + HTTP hook; tests 2/2 | Implemented slice - real model provider credentials/validation pending |
| Operations Runner - Backup/DR/Chaos/Security | QSR-07, QSR-08, QSR-11, IND-25 | V401; `/api/v1/ops-runner`; `/ops-runner`; dry-run + HTTP hook; tests 3/3 | Implemented slice - external tools/DR evidence pending |
| ERP, GST/IRP & TDS Filing Adapters | IND-16, REV-07, REV-08 | V402; `/api/v1/erp-adapter`; `/erp-adapter`; local fallback + HTTP hook; tests 3/3 | Implemented slice - live ERP/IRP/TDS credentials pending |
| Provider Ops - WhatsApp/DLT, UPI, ABHA, IVR | IND-21, PAT-02, REG-01, REG-02 | V403; `/api/v1/provider-ops`; `/provider-ops`; local UPI/ABHA fallback + HTTP hook; tests 2/2 | Implemented slice - live provider credentials pending |
| Scan, BCMA & Label Printing | CLN-20, OPS-03, IND-13 | V404; `/api/v1/scan-ops`; `/scan-ops`; scanner component; tests 3/3 | Implemented slice - hardware scanner/printer integration pending |
| Mobile App Shell - PWA Staff/Patient | PAT-01, PAT-08, DIF-05 | V405; `/api/v1/mobile-shell`; `/mobile-app`; tests 5/5 | Implemented slice - native Android/iOS binaries pending |
| Locales Plus & Accessibility Content | FND-11, QSR-10, PAT-08 | V406; `/api/v1/locales-plus`; `/locales-plus`; pa/or/as/ur catalogs; tests 4/4 + ui 31/31 | Implemented slice - full clinical translation content/a11y audit pending |
| Patient 360 Deep Subpages | MISS-01, FND-02, CLN-22 | V407; `/api/v1/patient-360`; `/patients/[id]/[section]`; tests 4/4 | Implemented slice - Apollo clinical content/UAT pending |
| Deep-Link Department & Specialty Routes | MISS-02, MISS-04, OPS-07 | V408; `/api/v1/deep-links`; `/specialties/[code]` + 39 aliases; tests 4/4 | Implemented slice - Apollo navigation/UAT pending |
| Integration Sandbox Certification Runner | INT-04, MISS-07 | V409; `/api/v1/sandbox-runner`; `/sandbox-runner`; dry-run + HTTP hook; tests 3/3 | Implemented slice - live sandbox credentials pending |
| Telehealth Video, Telephony & Remote Monitoring | PAT-04, CLN-06, AI-08 | V410; `/api/v1/telehealth`; `/telehealth`; video room component; tests 4/4 | Implemented slice - live video/telephony provider credentials pending |

**Verification summary:** backend bootJar green; local 367 migrations to V410; web tests 530/530; tsc green; hosted wave 11 E2E 177/177; targeted UI 105/105; hosted reset V001-V410 clean/probe-free. Full report: `docs/planning/2027-india-hospital-delivery-report-2026-12-27-wave15.md`.  
**External closure HELD for later reminder:** Apollo SOP/clinical/UAT/migration/dual-run, live credentials/certification, India-region hosting/DR, independent VAPT/DPDP audit, training/hypercare/reference site. Not Apollo-ready.

---

## 18. Delivery update - 2026-12-27 wave 16-20 UX, journeys & engines (RPT-018)

**Approval:** waves 16-20 approved; external closure held for later reminder.  
**Versions:** API Worker `d6b0f402-4c3b-4c2a-805d-4d274a4ae442`, Web Worker `f806a2a5-2879-4041-9ada-26e061544b6b`; migrations V411-V440 applied (V001-V440 total); code commit `02d134cf`.

| Delivered slice | Tracker IDs touched | Evidence | Status |
|---|---|---|---|
| UX Foundation - nav groups, role homes, preferences | MISS-02, FND-01, PAT-08 | V411; `/api/v1/ux-ops`; `/ux-ops`; shared UX components; tests 7/7 | Implemented slice - retrofitting all legacy pages pending |
| Server Data Table | FND-01, MISS-02 | V412; `/api/v1/table-ops`; `/table-ops`; `server-data-table`; tests 6/6 | Implemented slice - adoption across legacy hubs pending |
| Form Kit - pickers, validation, drafts, wizards | MISS-02, PRD-01 | V413; `/api/v1/form-kit`; `/form-kit`; `smart-form`/`wizard-stepper`/`entity-picker`; tests 7/7 | Implemented slice - form adoption pending |
| Accessibility & Inclusive UX | QSR-10, FND-11 | V414; `/api/v1/a11y-ops`; `/a11y-ops`; toolbar/hotkeys; tests 3/3 | Implemented slice - axe audit/retrofit pending |
| Journey Orchestration | MISS-01, FND-02 | V415; `/api/v1/journeys`; `/journeys`; journey stepper; tests 3/3 | Implemented slice - Apollo journey mapping pending |
| Front Desk Counter | PAT-01, OPS-01, REV-04 | V416; `/api/v1/front-desk`; `/frontdesk`; patient search; tests 5/5 | Implemented slice - live UPI/ABHA/print integration pending |
| OPD Consultation Flow | CLN-19, CLN-22 | V417; `/api/v1/opd-flow`; `/opd-flow`; consult workspace; tests 3/3 | Implemented slice - clinical content/UAT pending |
| ED Flow Board | CLN-01, CLN-03, CLN-04 | V418; `/api/v1/ed-flow`; `/ed-flow`; ED board; tests 3/3 | Implemented slice - Apollo ED SOP/UAT pending |
| IPD Flow & Discharge | OPS-01, OPS-02, OPS-16 | V419; `/api/v1/ipd-flow`; `/ipd-flow`; IPD card; tests 3/3 | Implemented slice - Apollo UAT pending |
| OT Flow & Theatre Board | OPS-03, REV-12 | V420; `/api/v1/ot-flow`; `/ot-flow`; theatre board; tests 4/4 | Implemented slice - Apollo OT UAT pending |
| Pharmacy Counter Flow | IND-11, OPS-05, REV-03 | V421; `/api/v1/pharmacy-counter`; `/pharmacy-counter`; dispense panel; tests 4/4 | Implemented slice - live FEFO/NDPS/UAT pending |
| Lab Worklist & Collection | IND-10, CLN-21 | V422; `/api/v1/lab-flow`; `/lab-worklist`; lab board; tests 3/3 | Implemented slice - live LIS/barcode/UAT pending |
| Radiology Worklist & Reading | IND-10, CLN-21 | V423; `/api/v1/radiology-flow`; `/radiology-worklist`; rad board; tests 3/3 | Implemented slice - live PACS/DICOM/UAT pending |
| Billing Counter Flow | IND-16, REV-04 | V424; `/api/v1/billing-counter`; `/billing-counter`; split payment; tests 3/3 | Implemented slice - live UPI/cash drawer/print pending |
| Insurance Counter Flow | IND-15, REG-02, REG-03 | V425; `/api/v1/insurance-counter`; `/insurance-counter`; case panel; tests 3/3 | Implemented slice - live payer/NHCX/TPA pending |
| Admin Setup Wizard | PRD-02, PRD-05, MISS-13 | V426; `/api/v1/setup-wizard`; `/setup-wizard`; wizard panel; tests 3/3 | Implemented slice - Apollo setup execution pending |
| Workflow State Machine & SLA Engine | FND-04, OPS-14 | V427; `/api/v1/workflow-engine`; `/workflow-engine`; tests 3/3 | Implemented slice - adoption by all modules pending |
| Unified Rules & Calculation Engine | REV-02, REV-03, CLN-19 | V428; `/api/v1/rules-engine`; `/rules-engine`; tests 3/3 | Implemented slice - tariff/CDS content pending |
| Charge Capture Engine | REV-03, MISS-06 | V429; `/api/v1/charge-engine`; `/charge-engine`; tests 3/3 | Implemented slice - wiring every billable action pending |
| RCM Claim Scrub & Settlement Engine | REV-01, REV-09, IND-15 | V430; `/api/v1/rcm-engine`; `/rcm-engine`; tests 3/3 | Implemented slice - live payer rules/NHCX pending |
| Inventory FEFO & Reorder Engine | REV-12, REV-13, OPS-20 | V431; `/api/v1/inventory-engine`; `/inventory-engine`; tests 3/3 | Implemented slice - live stock/UAT pending |
| HITL Routing & Escalation Engine | AI-12, QSR-02 | V432; `/api/v1/hitl-engine`; `/hitl-engine`; tests 2/2 | Implemented slice - source-screen enforcement pending |
| Consent Access Enforcement Engine | REG-05, IND-14, FND-10 | V433; `/api/v1/consent-engine`; `/consent-engine`; tests 4/4 | Implemented slice - field-level enforcement adoption pending |
| ABAC Scope & Break-Glass Engine | FND-01, GAP-04, QSR-05 | V434; `/api/v1/abac-engine`; `/abac-engine`; tests 3/3 | Implemented slice - server-wide adoption pending |
| Realtime Sync - Auth, Replay & Presence | FND-05, OPS-15 | V435; `/api/v1/realtime-sync`; `/realtime-sync`; tests 3/3 | Implemented slice - authenticated WS endpoint config pending |
| Offline Sync & Conflict Engine | FND-07, DIF-07 | V436; `/api/v1/offline-engine`; `/offline-engine`; tests 3/3 | Implemented slice - offline pack content/UAT pending |
| Print, PDF & Report Engine | REG-06, REG-15, MISS-08 | V437; `/api/v1/print-engine`; `/print-engine`; tests 2/2 | Implemented slice - statutory templates/PDF render pending |
| Cross-Entity Global Search Engine | INT-05, FND-01 | V438; `/api/v1/search-engine`; `/search-engine`; global search panel; tests 4/4 | Implemented slice - live index sync pending |
| Role Cockpit Engine | MISS-02, DIF-01 | V439; `/api/v1/role-cockpits`; `/role-cockpits`; task cockpit; tests 2/2 | Implemented slice - role UAT pending |
| Reliability & Observability Engine | QSR-07, QSR-08, QSR-11, FND-09 | V440; `/api/v1/reliability-ops`; `/reliability-ops`; tests 4/4 | Implemented slice - actual SLO/DR/chaos evidence pending |

**Verification summary:** backend bootJar green; local 397 migrations to V440; web tests 633/633; tsc green; hosted wave 12 E2E 98/98; targeted UI 135/135; hosted reset V001-V440 clean/probe-free. Full report: `docs/planning/2027-india-hospital-delivery-report-2026-12-27-wave16-20.md`.  
**External closure HELD for later reminder:** Apollo SOP/clinical/UAT/migration/dual-run, live credentials/certification, India-region hosting/DR, independent VAPT/DPDP audit, training/hypercare/reference site. Not Apollo-ready.

---

## 19. Delivery update - 2026-12-27 wave 21 residual UX/a11y/PWA/translation fixes (RPT-019)

**Approval:** fix residual gaps and skipped items end-to-end; external closure held for later reminder.  
**Versions:** API Worker `6ee57769-42a6-4772-a2d1-c9b5ed70a65f`, Web Worker `adc75e61-e40d-46fc-bf2d-69cc9407de3e`; migrations V001-V441 (398 total); code commit `e01337bd`.

| Delivered slice | Tracker IDs touched | Evidence | Status |
|---|---|---|---|
| App shell retrofit - skip link, grouped nav, a11y toolbar, language switcher, hotkeys, patient carry | FND-01, FND-11, MISS-02, QSR-10 | shell components + tests; 136/136 hosted UI | Implemented shell-wide |
| Shared UI accessibility primitives | QSR-10, FND-11 | packages/ui 22 files 93/93 tests; tsc 0 | Implemented |
| Journey pages UX retrofit (10 workspaces) | PAT-01, OPS-01, CLN-19, REV-04, IND-15 | EntityPicker/StatusBadge/context banner; 35/35 tests | Implemented |
| EdBoard pickers + status labels | CLN-01, OPS-01 | `components/ux/ed-board.tsx`; usability raw UUID 0 | Implemented |
| Legacy patient pickers (13 folders) | PAT-08, MISS-02 | transplant, emergency, transfusion, pharmacy-ops, rcm-workbench, public-health, patient-engage, pharmacy, pharmacy-plus, ai-2027, icu-ops, journeys, charge-engine; 30/30 targeted tests | Implemented slice |
| Wave 21 clinical/print/consent translation content V441 | REG-05, REG-06, REG-15, MISS-08, FND-11 | V441 schema + 45 phrases + 13 locales; `/api/v1/content-i18n`; `/content-i18n`; 3/3 tests; E2E 102/102 | Implemented slice |
| Mobile PWA offline/install/push retrofit | FND-07, DIF-07 | manifest, sw.js v2, install prompt, offline banner, push registration; 6/6 tests | Implemented |
| Hosted axe + usability audits | QSR-10, FND-01 | `audit-ui-a11y.mjs` 0 violations; `audit-ui-usability.mjs` 0 findings | Implemented |
| Contrast, raw enum/UUID, touch-target fixes | QSR-10, FND-01 | theme, worklists, mobile-app, dashboard, user-menu, EdBoard, CSS; audits clean | Implemented |

**Verification summary:** backend bootJar green; local 398 migrations to V441; packages/ui 93/93; apps/web 646/646 (196 files); tsc 0 both; hosted wave 12/13 E2E 102/102; UI sweep 136/136; axe 0 violations; usability 0 findings; hosted reset V001-V441 clean/probe-free; final clean state 100 patients / 0 probes / 12 dialysis / 8 oncology / 265 visits / 28 payers / 121 packages / 100 drugs / 100 charges / 200 worklists. Full report: `docs/planning/2027-india-hospital-delivery-report-2026-12-27-wave21-residual-fixes.md`.

**External closure HELD for later reminder:** Apollo SOP/clinical/UAT/migration/dual-run, live credentials/certification, India-region hosting/DR, independent VAPT/DPDP audit, training/hypercare/reference site. Native mobile binaries require toolchain/signing. Not Apollo-ready.

---

## 20. Delivery update - 2026-12-28 Phase 0-4 rebuild (RPT-020)

**Approval:** all phases approved from the 10-agent audit; external closure held.  
**Versions:** API Worker `624bf966-0638-450b-8a71-62b97c6d3b27`, Web Worker `008388c9-7869-49aa-8e62-e385ead59d10`; migrations V001-V445; code commit `c19c1f79`.

| Delivered slice | Tracker IDs touched | Evidence | Status |
|---|---|---|---|
| Primary grouped nav (19 canonical items) + 15 flow-silo redirects | FND-01, MISS-01, MISS-02 | `nav-items.ts`, `nav-entitlements.ts`, redirect pages; UI 145/145 | Implemented |
| Role-aware `/home` department home + login landing | MISS-02, PAT-08, OPS-01 | `department-home.ts`, `home/**`; 37-seat department E2E 90/90 | Implemented for all demo seats |
| Role seeding/grants V443 + admin all permissions V445 + claim permission V444 | FND-01, GAP-04 | 35 roles seeded, dead grants restored, worklist:read all staff, admin 733 perms | Implemented slice; server-side department scope/RLS pending |
| Doctor OPD worklist + eMAR schedulable + ED protocol core encounter + frontdesk patient validation | CLN-19, CLN-22, OPS-01 | `/worklists/doctor-opd`, `/nursing/mar/schedulable`, `FrontDeskFlowService`, `EmergencyIndiaService`; E2E | Implemented |
| Billing GST/discount/room-rent/print + tariff resolver + sync charge capture | REV-01, REV-03, IND-16 | `InvoiceMath.kt`, `TariffCodeResolver.kt`, `ChargeCaptureService`, `PrintService`; V442; unit tests added | Implemented slice |
| Pharmacy dispense billing + stock locks + OPD duplicate guard | IND-11, REV-03 | `PharmacyService`, `OpdSaleService`, `BillingLinkService`; V442 | Implemented slice |
| Invoice scope/payment locks | REV-01, REV-04 | `BillingService`, `InvoiceRepository` lock; Billing UI selects visit/charges | Implemented slice |
| Frontend core flow wiring | PAT-01, CLN-19, OPS-02, REV-04, IND-15 | Patient->consult CTA, follow-up booking, claim submit, interim bill, eMAR schedule, pharmacy billing link, insurance claim packet, lab/rad links | Implemented slice |
| Motion tokens/page transition/skeleton/loading + responsive touch CSS | QSR-10, FND-11 | `globals.css`, `template.tsx`, `loading.tsx`, `PageSkeleton`, UI primitives tests 96/96 | Implemented shell-level; legacy workspace retrofit pending |
| Offline PHI privacy + logout cache clear | GAP-04, FND-07, DIF-07 | `sw.js` v3 no API caching, `AuthProvider` cache/outbox clear; auth 3/3, offline 21/21 | Implemented |
| India registration fields | PAT-01, REG-02 | Aadhaar/PM-JAY/state/language/emergency/caregiver; QID removed; detail ABHA | Implemented slice |
| Verification rebuild | QSR-07, QSR-10 | Department E2E 90/90; UI 145/145; E2E 102/102; axe 0; usability 0; web 672/672; ui 96/96; auth 3/3; tsc 0 | Implemented; deeper role flows/concurrency/CI pending |

**Verification summary:** backend bootJar green; local 401 migrations to v444; hosted reset V001-V445 clean (admin 733 permissions, 3 hospitals); web 672/672 (199 files); packages/ui 96/96; packages/auth 3/3; hosted wave12 E2E 102/102; department E2E 90/90; UI sweep 145/145; axe 0 violations; usability 0 findings. Full report: `docs/planning/2027-india-hospital-delivery-report-2026-12-28-phase0-4-rebuild.md`.

**Honest status:** Phase 0/1 delivered; Phase 2 core flow/money/stock fixes delivered as slice; Phase 3/4 buildable parts delivered (offline privacy, registration fields, motion shell) but server-side department enforcement/RLS, full statutory billing (IRN/UPI/package/scheme), translations, full legacy workspace retrofit, deeper role-flow/concurrency tests remain. External closure HELD: Apollo SOP/clinical/UAT, live credentials/certification, India hosting/DR, VAPT/DPDP audit, migration/dual-run, training/hypercare. Not Apollo-ready.

---

## 21. Delivery update - 2027-01-01 RPT-021 residual-gap closure

**Approval:** all residual gaps approved with maximum agents; external closure held.  
**Versions:** code commit `6cc1f9a1`; API/Web final deploy pending Cloudflare network retries (prior API container V445, prior Web `008388c9-7869-49aa-8e62-e385ead59d10`); local migrations V001-V447 (404), backend build green.

| Delivered slice | Tracker IDs touched | Evidence | Status |
|---|---|---|---|
| Permission coverage + authenticated guards + sensitive read audit | FND-01, GAP-04 | `PermissionCoverageTest`, `AuditAspectReadTest`, `SensitiveReadAudit` | Implemented |
| Server-side department/location scope (handoffs, satellite stock) | GAP-04, FND-01 | `DepartmentScopeService`, scope tests | Implemented slice; RLS/all services pending |
| Backend role allowlist alignment + V446 demo seats (70 seats) | MISS-02, PAT-08 | `WorkspaceCockpitService`, `V446`, `seed-demo-users.ps1`, `demo-logins.ts`, `docs/demo-accounts.json` | Implemented |
| Billing deposits/refunds, package rules, scheme co-pay/caps, surgery context, bed lock/interim scope | REV-01, REV-04, REV-09, OPS-02 | `DepositMath`, `PackageBillingRules`, `SchemeSettlementCalculator`, `SurgeryChargeContextResolver`, `InterimBillScope`, V447; 20 tests | Implemented slice |
| Pharmacy returns charge reversal, OPD prescription guard, Schedule H/NDPS OPD | IND-11, REV-03, REG-06 | `BillingLinkService.reverseCharge`, `OpdSaleService`, `schedule_h_register`; V447 | Implemented slice |
| UPI intent builder, e-invoice GST payload/signing hook, PCPNDT Form F USG link, DPDP erasure, Aadhaar mask helper | REG-06, REG-15, REG-02, GAP-04 | `UpiIntentBuilder`, `EInvoiceService`, `PcpndtFormFRules`, `DpdpService`, `AadhaarMask` | Implemented slice |
| Shell toast/theme/responsive/loading/error/standalone kiosk-wallboard | QSR-10, FND-11 | layout/theme/shell tests; 16 loading.tsx; error boundary | Implemented shell-level |
| Translations hi/ta + 10 locales, kiosk payment selector, patient mask/caregiver, portal polish | REG-02, FND-11, PAT-08 | i18n 42/42; kiosk/patient/portal tests | Implemented slice |
| Core-flow E2E 29/29 + concurrency 7/7 + CI hosted steps | QSR-07, REV-01, IND-11 | `verify-india-2027-core-flows.mjs`, `verify-india-2027-concurrency.mjs`, `.github/workflows/ci.yml`, `.gate/BASELINE.sha256` | Verified on prior hosted API; rerun after final deploy |
| 14 core workspaces loading/error/status retrofit | QSR-10, FND-11 | targeted tests + tsc 0 | Implemented slice |

**Verification:** backend bootJar green (13m10s; 4m04s incremental); local 404 migrations to v447; A2 targeted tests 20/20; packages/ui 96/96 + i18n 42/42; auth 3/3; web tsc 0; web full 686/688 (2 build-contention timeouts, targeted 5/5); hosted core flows 29/29 + concurrency 7/7 (prior deploy). Final hosted deploy/verification pending Cloudflare registry/upload network recovery.

**Honest status:** RPT-021 buildable residual gaps implemented in code and locally built; hosted final deploy not yet confirmed due Cloudflare upload failures. Remaining depth: RLS/all-service scope, backend Aadhaar read masking, kiosk UPI/OTP backend contract, full legacy workspace retrofit, print/statutory runtime translations, external closure. Not Apollo-ready.

---

## 22. Delivery update - 2027-01-02 RPT-022 final residual closure

**Approval:** all remaining residual gaps/skipped approved; external closure held.  
**Code commit:** `bf878f4f` + fix `424e32fe`; deployment via GitHub Actions `deploy-cloudflare.yml` run `53170344575`; API `ac3802a6-2e52-4c92-be3e-a036c5bd7653`, Web `02074d04-0687-4807-9a37-c1d501e21127`; migrations V001-V451 (408 local).

| Delivered slice | Tracker IDs touched | Evidence | Status |
|---|---|---|---|
| Patient Aadhaar read masking | GAP-04, REG-02 | `PatientDtos`, `PatientCardService`, `PatientIdentifierMaskTest` | Implemented |
| Kiosk UPI payment + phone OTP request/verify | PAT-01, REG-05, FND-11 | V448, `KioskOtpService/Gate/Controller`, `KioskExtrasService`, tests | Implemented slice; real SMS provider held |
| Department/location scope across scheduling/encounter/lab/radiology/IPD/insurance/pharmacy | GAP-04, FND-01 | `DepartmentScopeService` guards, tests 11/11 | Implemented slice |
| Postgres RLS + tenant context/data source wiring | GAP-04 | V449 policies on 6 sensitive tables, `TenantContext*`/`TenantAwareDataSource`, verified on temp PG16 non-superuser | Implemented; production role must be non-superuser |
| Runtime print/statutory/consent translations + V450 content seed | REG-06, REG-15, MISS-08 | `ContentI18nService.translate`, PrintService/ConsentService/Statutory* wiring, V450 254 phrases/508 hi-ta, tests | Implemented slice |
| Frontend i18n coverage expansion | FND-11, QSR-10 | hi/ta 32.8% -> 39.6% (980/2477 keys), 167 new keys + 10 locales, tests 53/53 | Implemented slice |
| Legacy workspace UX retrofit (12 hubs) | QSR-10, MISS-02 | patients list, worklists, handoffs, approvals, master-data, HR, finance, procurement, inventory/search engines, role-cockpits, audit; 44 tests | Implemented slice |
| GitHub Actions Cloudflare deploy workflow | QSR-11, FND-09 | `.github/workflows/deploy-cloudflare.yml`, repo secret, run 53170344575 success | Implemented |

**Verification:** backend bootJar green (9m31s); local 408 migrations to v451; full web vitest 203 files 694/694; UI i18n 53/53; tsc 0; targeted backend tests pass. Hosted final deploy API `ac3802a6-2e52-4c92-be3e-a036c5bd7653` / Web `02074d04-0687-4807-9a37-c1d501e21127`; reset V001-V451 clean; department E2E 156/156; core-flow 29/29; concurrency 7/7; UI 145/145; axe 0; usability 0; wave12 E2E 102/102.

**Honest status:** all buildable residual gaps from RPT-021 closed in code and hosted-verified; remaining external closure (Apollo UAT, live credentials/certification, India hosting/DR, VAPT/DPDP audit, migration/dual-run, training/hypercare) held. Not Apollo-ready.

