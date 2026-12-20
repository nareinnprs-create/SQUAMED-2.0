# Architecture decisions — D-01…D-08

**Status:** proposed for Phase 0 approval. These are non-negotiable design constraints for the Apollo-grade remediation unless changed by a dated decision note approved by the programme owner and Apollo architecture/clinical leads.

**Format:** Context → Decision → Consequences (including alternatives rejected and migration impact).

---

## D-01 — Shared main pharmacy with satellite stock locations

**Status:** In progress (V304, satellite controller/service, and UI panel are untracked working-tree work; not verified).

**Context**
Apollo departments (ED, OT, ICU, dialysis, oncology day-care, cath lab, L&D, NICU, wards, CSSD) need immediate access to drugs and consumables without creating separate pharmacy masters or uncontrolled local stock. The current prototype has `pharmacy.pharmacy_stock` with `location`/`ward`/`bin_code` and an OPD sale counter, but no server-owned satellite location master, no location-scoped authorization, and no closed transfer/dispense/return flow.

**Decision**
1. One pharmacy stock ledger and one drug/formulary master under the main pharmacy.
2. Every satellite is a child location of `MAIN` in `pharmacy.stock_location` (`parent_code = 'MAIN'`): `EMERGENCY`, `OT`, `ICU`, `DIALYSIS`, `ONCOLOGY_DAYCARE`, `CATH_LAB`, `LABOUR_ROOM`, `NICU`, `WARD`, `CSSD`.
3. Stock moves only by ledgered transactions: `TRANSFER_OUT`/`TRANSFER_IN` (balanced, no billing), `DISPENSE` (decrement + charge), `RETURN` (restock + credit note), `ADJUST`/`RECALL` (audited reason).
4. Main pharmacy controls replenishment; satellite staff can dispense/return only within their assigned location(s).
5. FEFO and expiry checks apply at every source location; batch/expiry travels with the transfer.

**Consequences**
- Positive: one stock truth; satellite consumption traceable; department P&L and patient billing reconcile; no duplicate drug masters.
- Negative / cost: every stock movement needs a ledger row and idempotency key; transfer approval and in-transit states add workflow; location authorization must be added to services, not just UI.
- Rejected alternatives: separate pharmacy databases per department (breaks stock visibility and recall); direct stock edits (breaks ledger trigger and audit).
- Required follow-through: commit and review V304 + backend/UI, enforce location scope server-side, expose one location list from the server, add indent/approval if Apollo SOP requires it, and reconcile main + satellite balances daily.

---

## D-02 — Encounter-centric clinical and financial record

**Status:** Partial (encounter, admission, ED, orders, and linked-order fixes exist; not every specialty/action is consistently linked).

**Context**
The prototype has patient-centric records with encounters, admissions, ED registrations, and orders. Some actions (specialty notes, satellite dispense, handoff, diagnostic orders) can be created with only a patient or a loosely linked encounter, making it hard to prove “which visit does this belong to” for clinical safety, billing, and audit.

**Decision**
1. Every clinical, stock, and money action must carry `patient_id`, `hospital_id`, `encounter_id` (or admission/ED/day-care encounter), `actor_id`, `occurred_at`, `source_type`, and `source_id`.
2. Encounters are the single spine for OP, ED, IPD, day-care, and telemedicine; admissions, ED registrations, and specialty episodes link to the encounter rather than creating parallel silos.
3. A billable action must resolve to exactly one encounter for charge posting; an action without a valid encounter is rejected, not silently posted to a patient account.
4. Cross-encounter corrections use explicit credit/void/reversal transactions, never mutation of the original.

**Consequences**
- Positive: one journey timeline; reliable charge capture and stock traceability; simpler audit and statutory reporting; supports handoff and realtime scoping by encounter.
- Negative / cost: legacy rows need backfill/reconciliation; APIs that currently accept only `patientId` need an encounter requirement; day-care and cath-lab encounter models must be defined with Apollo SOP.
- Rejected alternatives: patient-level running account only (cannot attribute costs/outcomes to a visit); free-text encounter references (unverifiable).
- Required follow-through: backfill mapping for legacy rows, `ENCOUNTER_REQUIRED` validation on billable/clinical writes, and migration reconciliation reports.

---

## D-03 — Default-deny server-side scoping

**Status:** In progress (permission checks and tenant pinning exist; department/location/role scope is not enforced server-side).

**Context**
`@RequiresPermission` and `SquamedPermissionEvaluator` enforce permission codes, and `TenantResolver` pins hospital scope. However, `identity.user_role` carries `department_id` and `scope` that `UserAccessService` does not evaluate; `SatelliteStockService` and `HandoffService` check permission + hospital only; UI role cockpits are not a security boundary; unknown roles fall back to permission-only.

**Decision**
1. Authorization is evaluated server-side on every request: authenticated user → effective roles/permissions → hospital → department → location → action.
2. Default deny: absence of a matching permission or scope rule denies the request (`403`), including reads and handoff accept/complete.
3. Department scope is mandatory for department-owned actions (handoff accept/reject, satellite stock, department worklists, department reports). Location scope is mandatory for satellite stock reads/writes and transfers (source and target rights).
4. Role cockpits and nav allowlists are UX only; the server never trusts a module/role/location value supplied by the client.
5. Unknown roles remain permission-only for compatibility, are flagged in an admin mapping queue, and must not receive implicit module/location rights.
6. Cross-tenant and cross-department denial tests are release gates.

**Consequences**
- Positive: closes the biggest security/ownership hole; supports Apollo audit and least-privilege; makes handoff and satellite stock safe.
- Negative / cost: every endpoint/service needs scope tests; multi-role users need deterministic union/intersection rules; platform admin needs an explicit tenant/department context.
- Rejected alternatives: UI-only hiding; trusting `hospitalId`/`departmentId` from request bodies; permission-only checks for department-owned resources.
- Required follow-through: extend `UserAccessService` to return department/location scope; add a shared scope evaluator; enforce in satellite, handoff, worklists, and reporting; seed or map missing roles.

---

## D-04 — Role cockpits for UX, not authorization

**Status:** In progress (`role-cockpits.ts`, `WorkspaceCockpitService`, and `/workspace/cockpit` are uncommitted; module lists differ between frontend and backend).

**Context**
The prototype is broad and a role landing on every module is unsafe and unusable. The current frontend `ROLE_MODULES`/`ROLE_DEPARTMENT`/`ROLE_LOCATIONS` and backend `WorkspaceCockpitService` both define role allowlists, but they are duplicated, inconsistent, and uncommitted. Unknown roles fall back to permission-only navigation.

**Decision**
1. Each role has a cockpit: landing path, visible modules, key actions, default department, and allowed stock locations.
2. The backend `/api/v1/workspace/cockpit` is the single source for the shell’s role cockpit metadata; frontend constants are removed or generated from it.
3. Cockpit visibility never replaces server authorization; every visible action still calls a permission- and scope-checked endpoint.
4. Known roles are allowlisted; unknown roles get permission-only visibility, an admin-visible “unmapped role” flag, and no automatic write/location grant.
5. Role cockpit changes are versioned and tested per pilot role (viewer, doctor, nurse, pharmacist, cashier, billing, reception, TPA, ED, OT, ICU, lab, radiology, admin, sysadmin, HR).

**Consequences**
- Positive: consistent UX and lower training load; one place to approve role changes; removes frontend/backend drift.
- Negative / cost: backend cockpit must be maintained with permissions/modules; caching/invalidation needed when roles change.
- Rejected alternatives: hard-coded page guards per role (drift); showing every module and relying on 403s (poor usability).
- Required follow-through: unify role/location catalogs, add contract tests for cockpit vs permissions, add `handoffs` to the backend cockpit module catalog, and ensure TPA/MRD/OT_TECHNICIAN cockpits include handoffs where V305 grants them.

---

## D-05 — Explicit guarded state machines

**Status:** Partial (emergency, surgery, anaesthesia, discharge, lab/radiology have guarded transitions; several flows still use ad-hoc status edits or end at a status change).

**Context**
Several prototype flows are CRUD-like or allow direct status updates. Apollo-grade care requires predictable transitions, illegal-transition rejection, timestamps, actor attribution, and handoff/billing/stock side effects tied to transitions.

**Decision**
1. Every operational flow has a named state machine with allowed transitions, guards, required fields, and side effects (events, charges, stock ledger, handoff task).
2. Illegal transitions return a stable error code (e.g. `HANDOFF_NOT_PENDING`, `LAB_ORDER_WRONG_STATUS`) and never partially mutate data.
3. Completion/cancellation states are terminal for normal edits; corrections use explicit amendment/reversal flows.
4. Transition and side effect occur in one transaction with idempotency; outbox/event publication is after commit.

**Consequences**
- Positive: fewer impossible states; easier testing/UAT; reliable handoff and billing triggers; clear audit story.
- Negative / cost: upfront modelling per flow; existing data may violate new state rules and need migration; more explicit APIs.
- Rejected alternatives: generic status string updates; workflow engine without per-flow guards (too loose for clinical/financial states).
- Required follow-through: document each flow’s state table in `flow-maps.md` (done for pilot flows), implement shared guard helpers, and test illegal transitions.

---

## D-06 — Event-driven realtime with scoped delivery and replay

**Status:** In progress (transactional outbox, Redis/Kafka relay, WebSocket gateway, reconnect, and cursor/replay surfaces exist; subscription filtering is untracked and legacy no-subscription mode allows hospital-wide delivery).

**Context**
The platform already has an event outbox/dispatcher, Redis pub/sub relay, WebSocket gateway with JWT + hospital scope, and reconnect/heartbeat. The uncommitted `RealtimeEventFilter` adds topic/location/permission checks, but null subscription preserves legacy broadcast; event catalog does not cover satellite/handoff events; latency, clock-skew, and Apollo pilot load are not proven.

**Decision**
1. Business transactions write to the outbox; a dispatcher publishes to Redis (Kafka optional/switchable); WebSocket relay pushes to sessions.
2. Every event carries `eventId`, `eventType`, `occurredAt`, `hospitalId`, `entityType`, `entityId`, `payload`, and optional `recipientIds`.
3. Delivery is filtered server-side by hospital + topic/permission + location/department; clients cannot opt into broader scope.
4. Subscription is explicit; default for new sessions is deny-all topics/locations, with legacy no-subscription broadcast removed or restricted to platform admin.
5. Reconnect uses backoff + heartbeat; poll fallback is available; cursor replay/DLQ handles missed events.
6. Latency target and clock-skew tolerance are measured in the pilot topology, not assumed from localhost.

**Consequences**
- Positive: near-real-time boards and handoff inboxes; no cross-tenant/department leakage; resilient to socket drops.
- Negative / cost: event schema/catalog governance; idempotent consumers; replay/DLQ operations; extra testing for scoping.
- Rejected alternatives: client-side filtering (leaks data); polling only (latency/load); Kafka-only dependency (not available in demo container).
- Required follow-through: commit realtime filter, add event catalog entries for satellite/handoff/billing, add denial tests, measure p95 latency and skew handling.

---

## D-07 — Shared masters and location stock, not per-department copies

**Status:** Partial (master data, hospital config, `V297` catalogs, `V304` stock locations untracked; frontend and backend still duplicate location lists and disagree on the satellite set).

**Context**
Apollo-grade operations need one drug/charge/test master and one location master. Duplicating drug or location lists per module causes price, naming, and stock discrepancies. The prototype already has shared master data and `V297` Indian catalogs, but role cockpits hard-code locations and satellite code uses string matching against `location`/`ward`.

**Decision**
1. Shared masters: drugs/formulary, lab/radiology tests, charges/tariffs, departments/wards/beds, and stock locations live in shared tables with effective dates and versioning.
2. `pharmacy.stock_location` is the authoritative location master; all modules read location codes from it via API.
3. Stock rows reference a canonical location code; legacy free-text `location`/`ward` values are mapped, not extended.
4. Location/department names used in realtime payloads and handoff routing use canonical codes.

**Consequences**
- Positive: consistent pricing/naming; easier reporting; one place to add a new satellite; avoids hidden location lists.
- Negative / cost: migration mapping for legacy stock rows; API/UI changes; master-data governance and change approval.
- Rejected alternatives: per-module location enums; frontend constants as source of truth; free-text location names.
- Required follow-through: reconcile V304 codes with legacy stock rows, replace duplicated frontend/backend location lists with the server master, add master-data ownership/approval.

---

## D-08 — Every traceable action is billable or explicitly non-billable

**Status:** Partial (chargeable events, billing link, satellite billing untracked; not every action posts a charge; reconciliation not proven).

**Context**
The prototype posts charges for many services and has package/TPA/GST logic, but charge capture is not universal, ED satellite billing is only expected by the untracked frontend, and daily stock/billing/cash reconciliation is not proven. Apollo finance needs every billable action traceable to an encounter, source, and invoice.

**Decision**
1. Every billable action emits a canonical charge command with `patient_id`, `encounter_id`, `source_type`, `source_id`, `charge_code`, quantity, price, tax category, and idempotency key.
2. The charge ledger is append-only; invoice/payment/refund/credit-note records reference the charge and source. Corrections are reversals, not edits.
3. Non-billable actions are explicitly classified (e.g. transfer between pharmacy locations, internal handoff, clinical documentation) and do not post charges.
4. A failed charge must not silently lose revenue; it is retried/queued and surfaced on a reconciliation exception list. A charge failure must not block clinical care.
5. Daily reconciliation covers stock ledger ↔ pharmacy billing ↔ invoice/payment/cash ↔ GL export.

**Consequences**
- Positive: revenue integrity, auditability, no duplicate/missing charges, finance can reconcile.
- Negative / cost: every module must call the charge path or classify non-billable; idempotency and failure queue needed; finance must agree tariff/package/tax rules.
- Rejected alternatives: UI-triggered charges only (bypassable); charges posted without source id (untraceable); blocking clinical care on billing failure.
- Required follow-through: instrument all billable actions, add reconciliation report/exceptions, prove ED satellite and OP/Diagnostic billing end-to-end.
