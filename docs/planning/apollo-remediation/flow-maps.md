# Flow maps — Apollo-grade pilot scope

**Purpose:** define the end-to-end flows that must be closed for the Apollo-grade pilot, with trigger, states, owner, events, handoff, billing/stock impact, and acceptance test.

**Evidence key:** `EventCatalog.kt` wire names are cited where emitted; names marked **`+`** are required new/updated event contracts and must be added to the catalog before use. API paths are `/api/v1/...`. Migrations are under `backend/squamed-core/src/main/resources/db/migration/`.

**Acceptance rule:** a flow is closed only when its acceptance test in `pilot-acceptance-tests.md` is executed on the pilot environment with evidence and signed off by the Apollo process owner. Current broad smoke scripts do not close any flow.

## Flow 1 — Outpatient (OP) corridor

**Trigger:** walk-in or booked patient arrives; reception creates visit and token; doctor consults, orders diagnostics, prescribes; pharmacy dispenses; billing collects.

```mermaid
flowchart LR
  A[Patient arrives / appointment] --> B[Reception visit + token]
  B --> C[Queue call]
  C --> D[Doctor consultation]
  D --> E[Diagnostics order]
  D --> F[Prescription]
  E --> G[Lab / Radiology closed loop]
  F --> H[Pharmacy dispense]
  G --> I[Billing charge / invoice / payment]
  H --> I
  I --> J[Visit closed]
```

| Element | Definition |
|---|---|
| **States** | Visit: `registered → queued → called → in_consult → completed → billed/closed`. Appointment: `booked → checked_in → completed / cancelled / no_show`. Encounter: `open → completed`. |
| **Owner** | Reception (front office) → Doctor → Diagnostics → Pharmacy → Billing. |
| **Events** | Existing: `patient.created`, `appointment.created`, `queue.called`, `queue.transferred`, `encounter.order.placed`, `billing.chargeable_performed`. **Required `+`:** `encounter.started`, `encounter.completed`, `prescription.created`, `pharmacy.dispensed`, `billing.charge_posted`, `billing.invoice_issued`, `billing.payment_received`, `visit.closed`. |
| **Handoff** | OP→diagnostics (linked lab/radiology order), OP→pharmacy (prescription), diagnostics→billing, pharmacy→billing. Handoff tasks (V305, untracked) must be created/visible where a department must act. |
| **Billing / stock** | Consult fee receipt (V266), lab/radiology charge on verified release/completion, pharmacy stock decrement + charge/invoice linked to dispensation. No billable service without a charge; no duplicate charge on retry. |
| **Acceptance test** | `AT-OP-01`: one patient completes registration → consult → lab + radiology order → verified release → pharmacy dispense → invoice → payment, with stock decrement and ledger/charge reconciliation and role-correct screens. |

**Existing anchors:** `ReceptionController`, `QueueController`, `EncounterController`, `AppointmentController`, `OpdSchedulingController`, `FrontOfficeController`, `V266`, `V267`, `V299`; scripts `proof-demo.mjs`, `verify-h2-flow-de.mjs`. **Gap:** handoff task not wired to the corridor; every billable action not yet auto-posting; full Apollo SOP mapping absent.

## Flow 2 — Emergency (ED), ED satellite pharmacy, auto-billing, ED→IPD handoff

**Trigger:** walk-in, ambulance/EMS, or transfer arrives; ED registers and triages; treatment/orders/procedures/pharmacy occur; disposition to admission, discharge, transfer, or brought-dead/DOA.

```mermaid
flowchart TD
  A[ED arrival: walk-in / EMS / transfer] --> B[ED registration + ESI triage]
  B --> C[Treatment / orders / protocols]
  C --> D[ED satellite pharmacy: MAIN → EMERGENCY → dispense]
  D --> E[Auto-charge to ED encounter]
  C --> F[Disposition]
  F -->|Admit| G[IPD admission + ED→IPD handoff]
  F -->|Discharge| H[ED closure + bill]
  F -->|Transfer / LAMA| H
  F -->|Brought dead / DOA| I[MLC / death / MRD]
  G --> J[Ward/ICU/OT accepts handoff]
```

| Element | Definition |
|---|---|
| **States** | ED: `registered → triaged → in_treatment → disposition (admitted / discharged / transferred / brought_dead / DOA) → closed`. Trauma: `activated → primary/secondary/tertiary survey → completed`. Satellite stock: `MAIN → transfer → EMERGENCY on_hand → dispensed/billed → returned/credited`. |
| **Owner** | ED composite (`DOCTOR`/`NURSE`/`RMO`; dedicated `EMERGENCY_*` roles not seeded), ED satellite pharmacist, billing, admission/discharge desk, IPD receiving team. |
| **Events** | Existing: `emergency.registered`, `emergency.triaged`, `emergency.trauma_activated`, `emergency.trauma_completed`, `emergency.disposition_changed`, `ops.ed_encounter_closed`, `ops.trauma_team_activated`, `ops.mass_casualty_declared`, `admission.created`, `admission.admitted`, `insurance.preauth_requested/approved`. **Required `+`:** `emergency.satellite_transfer`, `emergency.satellite_dispensed`, `emergency.satellite_returned`, `billing.charge_posted`, `handoff.created/accepted/completed` (V305). |
| **Handoff** | ED→IPD/WARD/ICU/OT via admission + handoff task with target acceptance (untracked `EmergencyService` now creates an `EMERGENCY → IPD` handoff on admitted disposition; uncommitted/unverified); ED→lab/radiology; ED→billing; ED→pharmacy satellite replenishment. Target department must accept; source cannot silently complete. |
| **Billing / stock** | ED registration, consultation, procedures, consumables, and satellite drugs auto-charge to the ED encounter/invoice with source = dispensation/order id. Satellite dispense decrements `EMERGENCY` stock using FEFO and posts one charge; return restores stock and raises credit note; transfer MAIN→EMERGENCY is stock-only with balanced ledger, no charge. Cashless/deposit waiver and brought-dead/DOA billing rules need Apollo SOP. |
| **Acceptance test** | `AT-ED-01` (ED journey + disposition), `AT-ED-02` (satellite transfer/dispense/return + auto-billing + stock/ledger reconciliation), `AT-ED-03` (ED→IPD handoff accepted by ward and bed assigned). |

**Existing anchors:** `EmergencyController`, `EmergencyIndiaController`, `EmergencyDepthController`, `V33`, `V34`, `V270`, `V271`, `V299`; `admission` creation from ED (H1.12 in `indiatransform.md`); untracked `V304__satellite_stock_locations.sql`, `SatelliteStockController`, `SatelliteStockService`, `V305__cross_department_handoffs.sql`, `HandoffController`, `EmergencyService` ED→IPD handoff creation; untracked `scripts/verify-satellite-stock.mjs` and `scripts/verify-handoffs.mjs`. **Gap:** satellite backend, ED auto-billing, and handoff are uncommitted/unverified; no seeded ED roles; handoff accept is not department-scoped.

## Flow 3 — IPD / ADT / nursing

**Trigger:** admission request from OP, ED, or OT; bed allocation; transfer; nursing care; discharge.

```mermaid
flowchart LR
  A[Admission request] --> B[Bed allocation + admit]
  B --> C[Active inpatient / ward]
  C --> D[Transfer bed/ward]
  C --> E[Nursing: assessment, care plan, eMAR, vitals]
  E --> F[Dose scheduled → administered / omitted]
  C --> G[Discharge planned → cleared → discharged]
  G --> H[Bed cleaning → available]
```

| Element | Definition |
|---|---|
| **States** | Admission: `requested → admitted → active → transferred → discharge_planned → discharged` (DAMA/death branches). Bed: `available → reserved → occupied → cleaning → available`. Nursing: assessment/care plan active; MAR dose `scheduled → administered / omitted`; handover `created → acknowledged`. |
| **Owner** | Admission/discharge desk, ward doctor, ward nurse, housekeeping; ICU/OT on transfer. |
| **Events** | Existing: `admission.created`, `admission.admitted`, `admission.bed_assigned`, `admission.transferred`, `admission.discharge_planned`, `admission.discharged`, `housekeeping.task_created`, `nursing.dose_scheduled`, `nursing.dose_administered`, `nursing.dose_omitted`, `nursing.careplan_updated`. **Required `+`:** `nursing.handover_created/acknowledged`, `ipd.stock_issued`, `handoff.*` for ward/OT/ICU. |
| **Handoff** | OP/ED/OT→ward; ward→OT/ICU; ward→pharmacy (ward stock/satellite); discharge→billing/pharmacy return/MRD. V305 task with source/target department and acceptance. |
| **Billing / stock** | Room rent, doctor visits, procedures, ward stock/unit-dose drugs, implants/consumables charge to admission encounter; deposits/credit ledger; pharmacy returns at discharge reverse stock and billing. |
| **Acceptance test** | `AT-IPD-01`: direct admission + transfer + eMAR barcode/high-alert + discharge gate; bed board, charges, and stock reconcile. |

**Existing anchors:** `AdmissionController`, `BedController`, `NursingController`, `V29`, `V30`, `V268`, `V269`, `V299`; scripts `proof-demo.mjs`, `verify-h2-flow-de.mjs`, `demo-live.mjs`. **Gap:** handoff inbox, unit-dose stock issue/return linkage, Apollo SOP mapping.

## Flow 4 — OT / CSSD

**Trigger:** surgery scheduled; pre-op consent/checklist; CSSD sterile tray issued; WHO sign-in/time-out/sign-out; intra-op; post-op destination; CSSD return/reprocess.

```mermaid
flowchart LR
  A[OT schedule] --> B[Pre-op checklist + consent]
  B --> C[CSSD tray issued]
  C --> D[WHO sign-in / time-out / sign-out]
  D --> E[Intra-op + anaesthesia]
  E --> F[Post-op: PACU / ICU / ward]
  C --> G[Tray used → returned → decontaminated → sterilized]
  E --> H[Implants / consumables → billing]
```

| Element | Definition |
|---|---|
| **States** | Surgery: `scheduled → pre_op → started → completed / cancelled`. WHO stages: `pending → completed` per stage. CSSD tray: `sterile → issued → used → returned → decontaminated → sterilized → available`; cycle `started → completed / failed`. |
| **Owner** | Surgeon, anaesthetist, OT technician, CSSD technician, PACU/ICU/ward receiver. |
| **Events** | Existing: `surgery.scheduled`, `surgery.started`, `surgery.completed`, `ops.sterilization_completed`. **Required `+`:** `surgery.who_stage_completed`, `surgery.tray_issued/returned`, `anaesthesia.phase_changed`, `postop.destination_assigned`, `handoff.*`. |
| **Handoff** | Ward/ED→OT; OT→ICU/ward/PACU; CSSD→OT and OT→CSSD return; OT→billing for implants/consumables. |
| **Billing / stock** | OT time, surgeon/anaesthetist fees, consumables, implants (lot/expiry/UDI), CSSD tray/cycle; OT satellite stock for drugs/implants; charge to encounter; no uncharged procedure/implant. |
| **Acceptance test** | `AT-OT-01`: scheduled case with three WHO stages, implant trace, CSSD tray trace, post-op destination, and billing/stock reconciliation. |

**Existing anchors:** `SurgeryController`, `AnaesthesiaController`, `OpsController`, `V35`–`V38`, `V277`, `V299`; scripts `demo-04.09-chunk4-exit.ps1`. **Gap:** CSSD handoff grant absent; OT→ICU/ward handoff task missing; OT satellite stock and implant billing reconciliation to prove.

## Flow 5 — ICU

**Trigger:** admission/transfer to ICU; continuous monitoring; infusion/ventilation; critical alert; step-down/discharge.

```mermaid
flowchart LR
  A[ED / OT / ward → ICU] --> B[ICU admission + handoff accepted]
  B --> C[Vitals / fluid / ventilation / infusions]
  C --> D{Critical threshold?}
  D -->|Yes| E[Alert open → acknowledge → resolve]
  D -->|No| C
  C --> F[Stable / step-down → ward or discharge]
```

| Element | Definition |
|---|---|
| **States** | ICU stay: `admitted → monitoring → stable/stepdown → transferred/discharged`. Alert: `open → acknowledged → resolved`. Infusion: `planned → running → stopped`. Ventilation: `started → stopped`. |
| **Owner** | ICU team (intensivist/anaesthetist/nurse), biomedical engineering for devices, receiving ward. |
| **Events** | Existing: `icu.critical_alert`, `admission.transferred`, `nursing.dose_*`. **Required `+`:** `icu.alert_acknowledged`, `icu.alert_resolved`, `icu.fluid_balance_closed`, `icu.infusion_started/stopped`, `handoff.*`. |
| **Handoff** | ED/OT/ward→ICU; ICU→ward/discharge; critical alert→doctor then HOD/CMO escalation. |
| **Billing / stock** | ICU bed tariff, ventilator, infusion, procedures, consumables, ICU satellite stock; charge on documented administration/usage; no device-fed duplicate charge. |
| **Acceptance test** | `AT-ICU-01`: ICU admission from OT/ward, flowsheet + alert acknowledge/resolve, step-down handoff, billing/stock reconciliation. |

**Existing anchors:** `IcuController`, `V31`, `V245`, `V299`; scripts `demo-04.09-chunk4-exit.ps1`. **Gap:** no seeded ICU role; device feeds external (`exp:E7`); ICU location scope not enforced.

## Flow 6 — L&D / NICU

**Trigger:** pregnant patient arrives or is admitted in labour; delivery (vaginal or C-section); newborn; NICU admission if needed; postpartum discharge.

```mermaid
flowchart LR
  A[OP / ED → Labour admission] --> B[Labour monitoring / partogram / CTG]
  B --> C{Delivery}
  C -->|Vaginal| D[Delivery record + newborn]
  C -->|C-section| E[OT + anaesthesia]
  D --> F[NICU if indicated]
  E --> F
  D --> G[Postpartum ward]
  F --> H[NICU care → stepdown/discharge]
  G --> I[Discharge + birth register + billing]
  H --> I
```

| Element | Definition |
|---|---|
| **States** | Labour: `admitted → active → delivered → postpartum → discharged`. NICU: `admitted → stable → stepdown → discharged`. Newborn: `born → linked to mother → registered/notified`. |
| **Owner** | Obstetrics/labour room, anaesthetist, paediatrician/NICU, ward nurse, MRD/statutory birth register, billing. |
| **Events** | Existing maternity/NICU events (controller/service); **required `+`:** `maternity.labour_admitted`, `maternity.delivery_recorded`, `maternity.newborn_linked`, `nicu.admitted`, `nicu.vitals_recorded`, `nicu.feed_recorded`, `nicu.ventilation_recorded`, `birth.register_updated`, `handoff.*`. |
| **Handoff** | OP/ED→L&D; L&D→OT (C-section); L&D→NICU; L&D→postpartum ward; discharge→billing/MRD/statutory birth register. |
| **Billing / stock** | L&D room/delivery charges, C-section OT, NICU bed/ventilation/feeds, vaccines/drugs from `LABOUR_ROOM`/`NICU` satellite stock, birth register; mother and baby bills linked. |
| **Acceptance test** | `AT-LD-01`: labour admission → delivery → newborn/NICU link → discharge, with location stock, billing, and birth register evidence. |

**Existing anchors:** `MaternityController`, `MaternityDepthController`, `V299` (L&D/NICU beds, `LABOUR_ROOM`/`NICU` stock locations in untracked V304), `V300`; `scripts/seed-maternity-paediatrics.ps1`. **Gap:** no dedicated L&D/NICU role; satellite stock uncommitted; newborn billing/identity linkage to prove.

## Flow 7 — Dialysis / oncology day-care / cath lab

**Trigger:** scheduled day-care/session/procedure; pre-checks; drug/consumable issue; procedure/session; recovery; discharge or admission.

```mermaid
flowchart LR
  A[Day-care / session / cath schedule] --> B[Check-in + pre-checks]
  B --> C[Satellite stock issue / dispense]
  C --> D[Session / chemo / cath procedure]
  D --> E[Recovery / observation]
  E -->|Stable| F[Discharge + billing]
  E -->|Complication| G[Admit IPD / ICU]
```

| Element | Definition |
|---|---|
| **States** | Dialysis session: `scheduled → checked_in → in_session → completed → billed/discharged`. Oncology cycle: `planned → pre-checks → administered → observation → discharged`. Cath procedure: `scheduled → pre_op → in_procedure → recovery → discharge/ward` (module planned). |
| **Owner** | Nephrology dialysis team, oncology day-care team, cardiology/cath-lab team (to be built), satellite pharmacist, billing. |
| **Events** | Existing dialysis/oncology service events; **required `+`:** `dialysis.session_started/completed`, `oncology.cycle_administered`, `cath_lab.procedure_started/completed`, `pharmacy.satellite.dispensed`, `billing.charge_posted`, `handoff.*`. |
| **Handoff** | OP/ward→day-care/cath lab; day-care/cath→pharmacy satellite; day-care/cath→IPD/ICU on complication; day-care/cath→billing. |
| **Billing / stock** | Session/cycle/procedure/package charges; consumables and drugs from `DIALYSIS`, `ONCOLOGY_DAYCARE`, `CATH_LAB` satellite stock; chemo wastage and implant traceability; stock ledger. |
| **Acceptance test** | `AT-SPEC-01`: one dialysis session and one oncology cycle complete with satellite stock, billing, and discharge; cath-lab workflow is out of pilot scope until built and explicitly signed off. |

**Existing anchors:** `DialysisController`, `DialysisDepthController`, `OncologyController`, `OncologyDepthController`, `V217`, `V300`; `scripts/seed-dialysis-oncology.ps1`; untracked V304 locations. **Gap:** cath-lab workflow/stock/billing absent; satellite stock uncommitted; day-care admission model to confirm with Apollo SOP.

## Flow 8 — Diagnostics closed loop (lab + radiology)

**Trigger:** clinician places lab/radiology order from OP, ED, or IPD; specimen/study collected; result/report verified and released; critical result escalated; charge posted.

```mermaid
flowchart LR
  A[Order placed] --> B[Lab: collect → receive → process → result]
  A --> C[Rad: schedule → acquire → report]
  B --> D{Pathologist verify}
  C --> E{Radiologist verify}
  D --> F[Release + charge]
  E --> F
  D --> G{Critical?}
  E --> G
  G -->|Yes| H[Ack → escalate L1 → L2 → resolve]
  F --> I[Ordering doctor + patient + billing]
```

| Element | Definition |
|---|---|
| **States** | Lab: `ordered → collected → received → processing → resulted → verified → released` (plus `rejected/cancelled/amended`). Radiology: `ordered → scheduled → arrived → acquired → reported → verified → released`. Critical: `open → acknowledged → escalated L1 → escalated L2 → resolved`. |
| **Owner** | Lab technician/phlebotomist, pathologist, radiology technician, radiologist, ordering doctor, billing. |
| **Events** | Existing: `encounter.order.placed`, `billing.chargeable_performed`, `radiology.study_completed`, `radiology.report_signed`, `laboratory.critical_escalated`. **Required `+`:** `lab.order_collected/released`, `lab.critical_acknowledged`, `radiology.order_scheduled/acquired`, `handoff.*`. |
| **Handoff** | OP/ED/ward→lab/radiology; critical result→ordering doctor→HOD/CMO escalation; release→billing; diagnostics→billing handoff task. |
| **Billing / stock** | Charge exactly once on verified release/completion (or configured policy); reagent/consumable stock decrement; no release without verification; critical ack SLA measured. |
| **Acceptance test** | `AT-DIAG-01`: order → collection/acquisition → verification → release → critical ack/escalation → charge/invoice; no duplicate charge; rejected/amended result handled. |

**Existing anchors:** `LabController`, `LabDepthController`, `LabIndiaController`, `LabQualityController`, `LabAnalyzerController`, `RadiologyController`, `RadiologyDepthController`, `RadiologyIndiaController`, `V278`–`V280`, `CriticalResultEscalationJob`; scripts `verify-h2-flow-de.mjs`, `verify-h2-escalation.mjs`. **Gap:** external analyzer/PACS interfaces; handoff task; full Apollo critical-result policy.

## Flow 9 — Pharmacy satellite stock (shared main pharmacy)

**Trigger:** department need/indent; main pharmacy transfers stock to satellite; satellite dispenses to patient; return; expiry/recall; stock count.

```mermaid
flowchart LR
  M[MAIN pharmacy stock] -->|transfer / indent| S[Satellite: ED/OT/ICU/DIALYSIS/ONCOLOGY_DAYCARE/CATH_LAB/LABOUR_ROOM/NICU/WARD/CSSD]
  S -->|dispense FEFO| P[Patient + encounter]
  P -->|charge + invoice link| B[Billing]
  P -->|return| S
  S -->|return to MAIN / recall| M
  M --> L[(Stock ledger balanced)]
  S --> L
```

| Element | Definition |
|---|---|
| **States** | Stock location active; transfer `requested → picked → in_transit → received/closed` (current untracked code posts immediately); dispense `dispensed → billed → returned/credited`; recall `initiated → dispatched → completed`. |
| **Owner** | Main pharmacist controls MAIN and transfer approval; satellite pharmacist/assistant owns location stock; department owner consumes; finance reconciles billing. |
| **Events** | **Required `+`:** `pharmacy.satellite.transfer_created/completed`, `pharmacy.satellite.dispensed`, `pharmacy.satellite.returned`, `pharmacy.stock_low`, `pharmacy.recall_initiated/completed`. |
| **Handoff** | MAIN↔ED/OT/ICU/dialysis/oncology day-care/cath lab/L&D/NICU/ward/CSSD; department indent/replenishment request; return/credit to billing. |
| **Billing / stock** | Transfer: source decrement + destination increment, balanced ledger, no charge. Dispense: satellite decrement, FEFO/batch/expiry, charge + invoice linked to dispensation id; return restores stock and raises credit note; NDPS/Schedule H register where applicable. |
| **Acceptance test** | `AT-PHARM-01`: create MAIN stock → transfer to EMERGENCY → dispense → return → credit note; balances reconcile across MAIN/satellite, ledger, billing, and no negative/expired stock dispensed. |

**Existing anchors:** `V275`, `V299` (pharmacy stock/ledger/OPD counter), `PharmacyController`, `OpdSaleController`, `BillingLinkService`; untracked `V304`, `SatelliteStockController`, `SatelliteStockService`, `StockLocation`, `StockLocationRepository`, `SatelliteStockPanel.tsx`, `scripts/verify-satellite-stock.mjs`. **Gap:** all satellite code is untracked; no location authorization; no indent/approval; backend `WorkspaceCockpitService` returns a shorter location list than V304/frontend; no department-specific replenishment handoff.

## Flow 10 — Revenue cycle / TPA

**Trigger:** billable service performed (consult, lab, radiology, pharmacy, OT, ward, ED); charge posted; invoice issued; patient/insurer pays; TPA preauth/claim/denial/settlement; refund; cashier close; finance reconciliation.

```mermaid
flowchart LR
  A[Billable action] --> B[Charge posted to encounter]
  B --> C[Invoice issued]
  C --> D{Payment source}
  D -->|Self-pay| E[Payment / deposit / refund]
  D -->|TPA / scheme| F[Preauth → claim → query/denial → settlement]
  E --> G[Cashier close + GL]
  F --> G
  G --> H[Daily stock/billing/cash reconciliation]
```

| Element | Definition |
|---|---|
| **States** | Charge `posted → invoiced → paid/part-paid/cancelled`; invoice `draft → issued → settled/cancelled`; preauth `requested → approved/rejected/expired`; claim `assembled → submitted → queried/denied → settled/part-settled`; refund `requested → approved → paid`; cashier shift `open → closed`. |
| **Owner** | Billing staff/supervisor, cashier, TPA desk, medical coder, finance manager. |
| **Events** | Existing: `billing.chargeable_performed`, `insurance.preauth_requested/approved/rejected`, `insurance.claim_submitted/queried/denied/settled`. **Required `+`:** `billing.charge_posted`, `billing.invoice_issued`, `billing.payment_received`, `billing.refund_paid`, `billing.cashier_closed`, `billing.reconciled`. |
| **Handoff** | Diagnostics/pharmacy/ward/ED→billing; doctor→coder→claim; TPA desk→finance settlement; billing→patient/portal print. |
| **Billing / stock** | Tariff/rate card/package/GST; one charge per billable action; TPA split and short-payment; deposit/credit ledger; stock/billing/cash daily reconciliation; no duplicate charge on retry. |
| **Acceptance test** | `AT-RCM-01`: OP + ED + IPD charges → invoices → self-pay/TPA preauth/claim/settlement → cashier close → daily reconciliation with zero unexplained variance. |

**Existing anchors:** `BillingController`, `CreditController`, `PrintController`, `RcmController`, `InsuranceController`, `InsuranceRcmController`, `AdmissionRcmController`, `V268`, `V269`, `V272`, `V273`, `V274`, `V301`; `docs/runbooks/billing-parallel-run.md`; scripts `demo-03.07-chunk3-exit.ps1`, `verify-h2-denial.mjs`. **Gap:** live payer files/PSP external; satellite billing untracked; daily stock/billing/cash reconciliation unproven.

## Flow 11 — Discharge / MRD / statutory

**Trigger:** discharge decision; discharge checklist; medication reconciliation; summary signed; pharmacy returns; final bill reconciled; bed released; MRD coding/closure; statutory registers/prints.

```mermaid
flowchart LR
  A[Discharge planned] --> B[Checklist: med rec, summary, pharmacy return, final bill]
  B --> C[Summary signed + final bill reconciled]
  C --> D[Discharged + bed cleaning]
  D --> E[MRD coding / closure]
  E --> F[Statutory registers + prints]
  F --> G[Claim / settlement / patient documents]
```

| Element | Definition |
|---|---|
| **States** | Discharge `planned → checklist in progress → summary signed → pharmacy returned → final bill reconciled → discharged`; DAMA/death/brought-dead branches; MRD `open → coded → closed`; statutory register `draft → filed/printed → retained`. |
| **Owner** | Ward doctor/nurse, billing, pharmacy, MRD officer, medical coder, QMS/statutory owner. |
| **Events** | Existing: `admission.discharge_planned`, `admission.summary_signed`, `admission.discharged`, `housekeeping.task_created`, `insurance.claim_submitted/settled`. **Required `+`:** `discharge.checklist_completed`, `mrd.record_closed`, `statutory.register_updated`, `handoff.*`. |
| **Handoff** | Ward→billing/pharmacy/MRD; MRD→coder/statutory; discharge→patient portal/print; TPA claim packet. |
| **Billing / stock** | Final bill includes room, procedures, pharmacy returns/credits; deposit refund/credit; TPA split/settlement; pharmacy stock restored; bed released and housekeeping task closed; statutory birth/death/MLC/BMW/NDPS/Schedule H. |
| **Acceptance test** | `AT-DIS-01`: discharge checklist → signed summary → pharmacy return → final bill → bed cleaning → MRD/statutory print; patient receives documents. |

**Existing anchors:** `AdmissionController`, `V269` (discharge checklist), `StatutoryController`, `StatutoryComplianceController`, `StatutoryExtraController`, `V283`, `V285`, `V293`; `scripts/verify-h2-statutory.mjs`, `verify-h2-chain.mjs`. **Gap:** MRD handoff closure; Apollo statutory/legal formats; WORM immutability; Apollo SOP mapping.
