# Apollo-grade remediation — Phase 0 planning and approval pack

**Date:** 2026-12-20  
**Scope:** Phase 0 planning artifacts only. No code, migration, script, or existing document was changed.  
**Approval status:** Draft for Apollo programme approval. Nothing in this folder claims Apollo readiness or pilot go-live approval.

## Purpose

This folder is the controlled planning baseline for remediating Squamed 2.0 into an Apollo-grade hospital information system (HIS) pilot. It converts the approved remediation themes into:

- a numbered gap register (`GAP-01`…`GAP-12`);
- a role, department, module, and satellite-stock scope matrix;
- end-to-end flow maps with triggers, states, owners, events, handoffs, financial/stock impact, and acceptance tests;
- architecture decisions `D-01`…`D-08`;
- an approved-ID traceability matrix;
- a pilot acceptance test plan and Apollo UAT sign-off template;
- a risk register with owners and triggers.

The plan IDs below are the approval anchors. Every implementation slice, test, and UAT item must trace to at least one approved ID.

## Honest baseline

Squamed 2.0 is a **broad prototype**, not an Apollo-grade HIS.

What genuinely exists in the repository today:

- A modular Kotlin/Spring monolith (`backend/squamed-core`) with Flyway migrations `V1`–`V303` committed (session 28 of `indiatransform.md` reports 257 migrations applied) plus untracked working-tree `V304__satellite_stock_locations.sql` and `V305__cross_department_handoffs.sql`.
- Broad clinical, operational, financial, and compliance modules: reception/OPD, encounters, orders, laboratory, radiology, pharmacy, billing/TPA, IPD/ADT, nursing/eMAR, ICU, OT/surgery, anaesthesia, blood bank, maternity/NICU, dialysis, oncology, emergency/MLC/EMS, HR, procurement, statutory registers, DPDP, ABDM/NHCX surfaces, and an event/outbox/WebSocket fabric.
- Role worklists (`/api/v1/worklists/*`), server-side `@RequiresPermission` checks, tenant pinning (`TenantResolver`, `requireSameHospital`), and permission-gated navigation.
- Existing verification scripts such as `scripts/proof-demo.mjs`, `scripts/verify-india.mjs`, `scripts/verify-ui-all-seats.mjs`, `scripts/verify-ui-interactions.mjs`, `scripts/verify-role-writes.mjs`, and the seven chunk-exit demos. These are broad smoke/regression evidence, **not** Apollo pilot acceptance evidence. Untracked working-tree scripts `scripts/verify-satellite-stock.mjs`, `scripts/verify-role-scoping.mjs`, and `scripts/verify-handoffs.mjs` have not been accepted or re-run for this pack.

What is not true today:

- **Not Apollo-ready.** There is no Apollo SOP mapping, Apollo UAT sign-off, India-resident production hosting, formal VAPT, or licensed external integrations.
- **Not a finished satellite-stock product.** Committed pharmacy code has ward/bin fields and OPD sale/indent flows, but no committed `/api/v1/pharmacy/satellite/*` backend. The uncommitted working tree now contains `V304__satellite_stock_locations.sql`, `SatelliteStockController`/`SatelliteStockService`, `SatelliteStockPanel.tsx`, and `verify-satellite-stock.mjs`. They are In progress (not committed, not run for Apollo), not implemented. Location-level authorization, seed-name mapping, and event emission are still missing.
- **No complete location/department enforcement.** `identity.user_role` carries `hospital_id`, `department_id`, and `scope`, but `SquamedPermissionEvaluator` evaluates permission codes only. UI role cockpits (`apps/web/src/lib/role-cockpits.ts`) are uncommitted and are not a security boundary.
- **Handoffs are only starting.** `V305__cross_department_handoffs.sql`, `HandoffController`, `HandoffService`, `HandoffTask`, and the `handoff` package are untracked working-tree files. They are In progress and not verified; department-scoped accept/reject and SLA escalation are not enforced.
- **Realtime filtering is in progress.** `RealtimeEventFilter.kt`, `RealtimeEventFilterTest.kt`, and subscription-aware WebSocket changes are uncommitted. The committed event catalog is real, but a null/no subscription still allows hospital-wide legacy delivery, and location/topic/permission filtering plus Apollo latency/reconnect proof are not complete.
- **No dedicated ED/OT/ICU identity roles are seeded.** `V305` grants reference `EMERGENCY_PHYSICIAN`, `EMERGENCY_NURSE`, `ICU_PHYSICIAN`, `ICU_NURSE`, and `FRONT_DESK_EXECUTIVE`, but those roles do not exist in the seeded role set. Current ED/OT/ICU staff use `DOCTOR`/`NURSE`/`SURGEON`/`OT_TECHNICIAN` with module permissions.
- **Cath lab is not a first-class module.** Cardiology exists; a dedicated cath-lab workflow, location stock, and billing path are planned.
- **External credentials are absent or sandboxed:** ABDM, eSanjeevani, NHCX/insurer portals, IRP/GSP, DLT/WABA/SMTP, payment gateway, PACS/analyser vendor endpoints, and Apollo SOP/licence confirmations.
- **Migrations V304 and V305 are uncommitted.** `V301`–`V303` are committed at `HEAD` (`ab726a8`); `V304__satellite_stock_locations.sql` and `V305__cross_department_handoffs.sql` exist only in the working tree. No committed V304/V305 exists; do not treat them as applied in any environment until committed and verified.

## Approved plan summary

| Plan ID | Workstream | Outcome | Primary artifacts | Initial status |
|---|---|---|---|---|
| **P-01** | Baseline, governance, Phase 0 control | One approved baseline, ID scheme, change control, gap/risk ownership, honest status reporting | `README.md`, `gap-register.md`, `risk-register.md`, `traceability-matrix.md` | In progress |
| **P-02** | Identity, roles, department/location scoping, cockpits | Server-enforced default-deny access; role cockpits; department and location scope for pharmacy satellites and department desks; unknown roles remain permission-only | `role-department-matrix.md`, `architecture-decisions.md` D-03/D-04, `pilot-acceptance-tests.md` | In progress |
| **P-03** | Encounter-centric clinical core and explicit state machines | Every billable/clinical action is tied to patient + encounter + actor + source; explicit guarded state machines replace ad-hoc status edits | `flow-maps.md`, `architecture-decisions.md` D-02/D-05/D-08, `traceability-matrix.md` A2/A8/A10 | Planned |
| **P-04** | Department flow closure and cross-department handoffs | Closed loops for ED, IPD/ADT/nursing, OT/CSSD, ICU, L&D/NICU, dialysis/oncology/day-care/cath lab, and diagnostics; handoff tasks with ownership, SLA, accept/reject/complete | `flow-maps.md`, `traceability-matrix.md` E1–E9, F1–F5, H1–H4 | In progress |
| **P-05** | Shared main pharmacy and satellite stock | Main store plus satellite locations (ED, OT, ICU, dialysis, oncology, cath lab, L&D, NICU, ward, CSSD) with transfer, dispense, return, stock ledger, and billing linkage | `flow-maps.md` pharmacy map, `architecture-decisions.md` D-01/D-07, `traceability-matrix.md` A5/A6 | In progress (V304/backend/UI untracked, unverified) |
| **P-06** | Event-driven realtime, worklists, handoff inbox | Scoped realtime delivery by hospital/topic/location/permission; role worklists and handoff inboxes; reconnect/poll fallback | `traceability-matrix.md` R1–R4, H1–H4, `architecture-decisions.md` D-04/D-06 | In progress |
| **P-07** | Revenue cycle, TPA, statutory/MRD, compliance, data migration | Billable actions post charges to the right encounter/invoice; TPA/preauth/claim/final-bill reconciliation; statutory prints/registers; migration and dual-run controls | `traceability-matrix.md` B1–B8, C1–C8, Q1, `flow-maps.md` revenue/discharge maps | In progress / Planned |
| **P-08** | Pilot acceptance, quality gates, implementation and support | ED + ED satellite pharmacy + OP→diagnostics→pharmacy→billing corridor accepted by Apollo UAT; load/security/DR/accessibility/migration evidence; support and go-live runbooks | `pilot-acceptance-tests.md`, `risk-register.md`, `traceability-matrix.md` Q1–Q5 | Planned |

## Approved ID families

| Family | Meaning | Count |
|---|---|---|
| `W0-1`…`W0-6` | Phase 0 work products and approvals | 6 |
| `A1`…`A12` | Architecture, access, scoping, state, billing/stock, realtime, handoff, integration boundaries | 12 |
| `B1`…`B8` | Revenue cycle, billing, TPA, reconciliation, refunds, reporting | 8 |
| `E1`…`E9` | Emergency and ED satellite pharmacy, auto-billing, ED→IPD, MLC/EMS/trauma | 9 |
| `F1`…`F5` | End-to-end flow closures and closed-loop handoffs | 5 |
| `H1`…`H4` | Cross-department handoff platform | 4 |
| `R1`…`R4` | Realtime/event delivery and resilience | 4 |
| `C1`…`C8` | Compliance, statutory, consent, DPDP, drug regulatory, clinical safety, audit | 8 |
| `Q1`…`Q5` | Quality, migration/dual-run, load, security, DR/accessibility/UAT | 5 |

## How to use this folder

1. **Start with `README.md` and `gap-register.md`** to understand what is broken or missing and what outcome is required.
2. **Use `role-department-matrix.md`** when designing or testing any screen, endpoint, or permission. If a role, department, or location is not listed, treat it as permission-only until a server-side scope rule is added.
3. **Use `flow-maps.md`** as the source for process design and acceptance tests. Each map has an acceptance-test ID that must appear in `pilot-acceptance-tests.md`.
4. **Use `architecture-decisions.md`** for non-negotiable design constraints. New code that contradicts D-01…D-08 requires an explicit decision change.
5. **Use `traceability-matrix.md`** to check whether an approved ID is Implemented, In progress, or Planned, and to find the file/endpoint/migration/script evidence.
6. **Use `pilot-acceptance-tests.md`** for the pilot scope, test cases, and Apollo UAT sign-off template.
7. **Use `risk-register.md`** in weekly governance; update owner, trigger, and mitigation status.

## Status legend

| Status | Meaning | Evidence rule |
|---|---|---|
| **Implemented** | Committed code/schema exists and a cited repository artifact or existing verification script supports the claim. | Must cite file, endpoint, migration, or script. Does not mean Apollo-ready or pilot-accepted. |
| **In progress** | Partial implementation exists, including uncommitted working-tree files, or a component exists but is missing required acceptance elements. | Must say what exists and what is missing. Must not be reported as done. |
| **Planned** | No implementation yet, or only a Phase 0 design/approval artifact exists. | Must have an owner, acceptance evidence, and plan ID. |
| **External dependency** | Blocked on Apollo SOP, licence, credential, hosting, or third-party action. | Must name the dependency and the trigger. Used mainly in the risk register. |

## Non-negotiables

- Server-side authorization is required for every action. UI hiding, role cockpits, and permission-only fallback are UX controls, not security boundaries.
- Every clinical, stock, and money action must be traceable to patient, encounter (where applicable), actor, timestamp, source, and idempotency key.
- No Apollo readiness claim without `pilot-acceptance-tests.md` evidence and signed Apollo UAT.
- No production patient data in demo tenants. No real patient data until hosting, DPDP/security, and migration controls are approved.
- Status must be updated in the same change as the evidence. A test that has not been run is not evidence.

## Change control

- This folder is the Phase 0 approval baseline. Changes to scope, IDs, or acceptance criteria require a dated change note in the relevant file and approval by the programme owner.
- Implementation status changes must cite the exact file/endpoint/migration/script and must be reproducible.
- Uncommitted working-tree work is listed as In progress and must not be counted as delivered.

## Final implementation update (Apollo remediation pass)

- **Delivered and deployed:** API Worker `723b04bf-4cc1-4876-8522-074e58e2fdc8`, web `815b21f4-4641-4ef3-b487-156cde18c00a`; migrations **V304** (satellite stock locations/permissions), **V305** (cross-department handoff tasks), **V306** (tighten `READ_ONLY_VIEWER` server-side scope), **V307** (read-only viewer ward read grant).
- **Satellite pharmacy:** shared main pharmacy + location-scoped satellite stock for `MAIN`, `EMERGENCY`, `OT`, `ICU`, `DIALYSIS`, `ONCOLOGY_DAYCARE`, `CATH_LAB`, `LABOUR_ROOM`, `NICU`, `WARD`, `CSSD`; transfer with FEFO ledger; satellite dispense auto-posts patient charge/invoice via `BillingLinkService`; return restores stock and attempts credit note; UI in Pharmacy `Satellite stock` and Emergency `ED pharmacy` tabs.
- **Emergency flow:** ED admission creates an `ED -> IPD` handoff task with admission/bed payload; ED events carry `location=EMERGENCY`; satellite dispense requires an encounter for non-MAIN locations.
- **Role/department scoping:** frontend `role-cockpits.ts` + `visibleNavItems`/`landingPath`/`canAccessPath` + `RequireModule`; backend `/api/v1/workspace/cockpit`; viewer sensitive permissions removed by V306; viewer ward read fixed by V307; WebSocket subscription frame from role/permissions/locations.
- **Cross-department handoffs:** `/api/v1/handoffs` create/list/summary/get/accept/reject/complete/cancel with hospital scope, permissions, SLA/overdue, outbox events `handoff.*`; `/handoffs` web inbox with realtime refresh.
- **Realtime:** `RealtimeEventFilter` + per-session subscription registry + handler `subscribe`/`ping` + gateway filtering by topic/location/permission; handoff events bypass stock-location filtering so source/target seats receive them; client keeps a stable socket across token refresh.
- **Verification (hosted):** satellite stock E2E **13/13**; handoff E2E **14/14**; role scoping **12/12**; cockpit endpoint 200 for viewer/doctor/pharmacist/sysadmin; web tests **266/266**; backend `ktlintCheck bootJar` green and realtime/cockpit tests **11/11**; hosted DB reset applied V301-V307 cleanly and returned probe-free demo data; final interaction sweeps **PASS** — viewer 21 pages, hospital.admin 44 pages, sysadmin 55 pages, TPA 5 pages, zero failed API calls/page errors/console errors.
- **Honest status:** this closes the implemented code/verification slice of the approved remediation, not Apollo readiness. Apollo SOP mapping, clinical safety sign-off, live external credentials/certification, India-region hosting migration, data migration/dual-run, and signed Apollo pilot UAT remain external/planned; `pilot-acceptance-tests.md` is not executed against Apollo.
