# Squamed 2.0 - India 2027 Wave 16-20 UX, Journey & Engine Remediation Report

**Report ID:** RPT-018  
**Completed:** 2026-12-27 11:03:38 +08:00 (`2026-12-27T11:03:38+08:00`)  
**Hosted:** https://squamed-2.opraiz.com  
**API Worker:** `d6b0f402-4c3b-4c2a-805d-4d274a4ae442`  
**Web Worker:** `f806a2a5-2879-4041-9ada-26e061544b6b`  
**Code Commit:** `02d134cf` (pushed to `main` with this report)  
**Migrations applied:** V411-V440 (397 Flyway migrations total; hosted reset V001-V440 clean/probe-free)  
**Approval:** Waves 16-20 approved 2026-12-27; external closure held for later reminder.

## 1. Executive summary

Delivered and hosted-verified the UX, Indian hospital journey and backend engine remediation with 30 parallel agents:

**Wave 16 — UX foundation**
1. UX Foundation - navigation groups, role homes, preferences (V411, `/ux-ops`)
2. Server Data Table - saved views, bulk actions, export (V412, `/table-ops`)
3. Form Kit - pickers, validation, drafts, wizards (V413, `/form-kit`)
4. Accessibility & Inclusive UX - toolbar, hotkeys, audit fixes (V414, `/a11y-ops`)
5. Journey Orchestration (V415, `/journeys`)

**Wave 17 — Indian hospital journey redesign**
6. Front Desk Counter (V416, `/frontdesk`)
7. OPD Consultation Flow (V417, `/opd-flow`)
8. ED Flow Board (V418, `/ed-flow`)
9. IPD Flow & Discharge (V419, `/ipd-flow`)
10. OT Flow & Theatre Board (V420, `/ot-flow`)
11. Pharmacy Counter Flow (V421, `/pharmacy-counter`)
12. Lab Worklist & Collection (V422, `/lab-worklist`)
13. Radiology Worklist & Reading (V423, `/radiology-worklist`)
14. Billing Counter Flow (V424, `/billing-counter`)
15. Insurance Counter Flow (V425, `/insurance-counter`)
16. Admin Setup Wizard (V426, `/setup-wizard`)

**Wave 18 — Backend engines**
17. Workflow State Machine & SLA Engine (V427, `/workflow-engine`)
18. Unified Rules & Calculation Engine (V428, `/rules-engine`)
19. Charge Capture Engine (V429, `/charge-engine`)
20. RCM Claim Scrub & Settlement Engine (V430, `/rcm-engine`)
21. Inventory FEFO & Reorder Engine (V431, `/inventory-engine`)
22. HITL Routing & Escalation Engine (V432, `/hitl-engine`)
23. Consent Access Enforcement Engine (V433, `/consent-engine`)
24. ABAC Scope & Break-Glass Engine (V434, `/abac-engine`)
25. Realtime Sync - Auth, Replay & Presence (V435, `/realtime-sync`)
26. Offline Sync & Conflict Engine (V436, `/offline-engine`)
27. Print, PDF & Report Engine (V437, `/print-engine`)
28. Global Search Engine (V438, `/search-engine`)

**Wave 19-20 — Role cockpits & reliability**
29. Role Cockpit Engine (V439, `/role-cockpits`)
30. Reliability & Observability Engine (V440, `/reliability-ops`)

**Honest status:** all approved buildable UX/journey/engine slices are delivered and hosted-verified. External closure (Apollo SOP/clinical/UAT, live credentials/certification, India hosting/DR, VAPT/DPDP audit, migration/dual-run, training/hypercare) is held for later reminder and remains blocked. Not Apollo-ready.

## 2. Key UX components delivered

- `components/ux/grouped-nav.tsx`, `role-home.tsx`, `language-switcher.tsx`, `use-patient-context-carry.ts`
- `components/ux/server-data-table.tsx` (pagination, search, sort, column chooser, density, saved views, selection, bulk actions, CSV export, loading/empty/error, keyboard nav)
- `components/ux/smart-form.tsx`, `wizard-stepper.tsx`, `entity-picker.tsx` (async patient/doctor/staff/payer/item pickers, validation, autosave drafts, unsaved guard)
- `components/ux/accessibility-toolbar.tsx`, `skip-link.tsx`, `lib/use-hotkeys.ts`
- `components/ux/journey-progress.tsx`
- `components/ux/patient-search-box.tsx`
- `components/ux/consult-workspace.tsx` (patient header, 4-step SOAP, order quick-add, result review, Rx builder, sign & next)
- `components/ux/ed-board.tsx` (triage color columns, time-in-ED, doctor/nurse assignment, disposition buttons)
- `components/ux/ipd-patient-card.tsx`
- `components/ux/theatre-board.tsx`
- `components/ux/pharmacy-dispense-panel.tsx` (queue, scan, FEFO suggestion, substitution, label preview, bill)
- `components/ux/lab-worklist-board.tsx`
- `components/ux/radiology-worklist-board.tsx`
- `components/ux/split-payment-panel.tsx`
- `components/ux/insurance-case-panel.tsx`
- `components/ux/setup-wizard-panel.tsx`
- `components/ux/global-search-panel.tsx`
- `components/ux/task-cockpit.tsx`

## 3. Backend engines delivered

- Workflow state machine with transitions/role guard evaluation, transition logs, SLA timers/escalations.
- Rules engine with versioned rule sets, deterministic priority-ordered JSON condition/action evaluator, test cases/results.
- Charge capture engine with billable event types, event capture/posting/reversal, payer charge rules, daily reconciliation.
- RCM engine with payer rule sets, claim scrub scoring, denial prediction records, settlement shortfall and reconciliation.
- Inventory engine with FEFO allocation by expiry, reorder suggestions, expiry quarantine, stock-billing reconciliation.
- HITL engine with routing rules, requests/steps, delegation windows, SLA breach/escalation, audit.
- Consent engine with purpose policies, ALLOW/DENY evaluation logging, redaction rules, evidence checks, breach workflow.
- ABAC engine with default-deny policy evaluation (department/location/encounter scope), assignments, checks, break-glass and review, session policy.
- Realtime sync engine with WS tokens, subscriptions, sessions, presence, replay requests/events, DLQ.
- Offline engine with packs/items, sync queue, conflict resolution, paper fallbacks, health checks.
- Print/PDF/report engine with templates, jobs, statutory print library, scheduled reports, report runs, MIS exports.
- Search engine with cross-entity index, synonym-aware query, query log, saved searches, freshness, suggestions.
- Role cockpit engine with 12 seeded role cockpits, tasks/queues/metrics/preferences/shortcuts.
- Reliability engine with SLOs, alert rules/events, worker monitor, circuit breakers, backup/DR automation, load/chaos scripts, on-call.

## 4. Verification evidence

| Check | Result |
|---|---|
| Backend `ktlintFormat` + `compileKotlin` + `bootJar` | **BUILD SUCCESSFUL** |
| Local fresh-DB migrations | **397 migrations applied to v440** |
| Web `npx tsc --noEmit` | **exit 0** |
| Web full test suite | **633/633 PASS** (194 files) |
| Hosted wave 12 E2E (`scripts/verify-india-2027-wave12.mjs`) | **98/98 PASS** |
| Hosted targeted UI (`scripts/verify-india-2027-ui.mjs`) | **135/135 PASS** - all wave 1-20 pages/tabs, zero failed API/page/console errors |
| Hosted reset | V001-V440 clean, demo ready (admin + demo doctor login, 3 hospitals) |
| Final clean hosted state | 100 first-page patients, 0 probes, 12 dialysis, 8 oncology, 265 visits, 28 payers, 121 packages, 100 drugs/charges, worklists 200 |
| Permission scoping | viewer denied ux-ops write and rules-engine write (401/403) |

## 5. Issues fixed during delivery

1. Backend compile: nullable `acquisition.id`/`report.id`/`handoff.id` in RadFlowService event publishing → non-null assertions.
2. Web tsc: unused `REPLAY_STATUSES` in realtime-sync workspace and unused `t` import in consult-workspace removed.
3. E2E contract fix: role-cockpit create used duplicate seeded role code `DOCTOR` → unique `QA_ROLE_*`.
4. Earlier fixes retained: duplicate `version` columns, bean conflicts, Badge variants, live-push hook guard.

## 6. Residual gaps / external closure (HELD for later reminder)

- External closure remains held per approval: Apollo SOP/clinical/UAT, live credentials/certification, India region hosting/DR, independent VAPT/DPDP audit, Apollo migration/dual-run, training/hypercare/reference site.
- Remaining UX depth: visual polish/design-system consolidation across all legacy hubs (new UX components are delivered but not yet retrofitted into every legacy page), native mobile binaries, full clinical translation content, formal usability/axe audit.
- Engine depth: engines are deterministic/local fallbacks with HTTP hooks; real external execution requires the held credentials/certification.
- **Not Apollo-ready.**

## 7. Artifacts

- Progress log: `docs/planning/2027-india-hospital-progress-log-2026-12-26.md`
- Prior reports: RPT-007..RPT-017 under `docs/planning/`
- Wave 12 E2E: `scripts/verify-india-2027-wave12.mjs`
- UI sweep: `scripts/verify-india-2027-ui.mjs`
- Migrations: `backend/squamed-core/src/main/resources/db/migration/V411...V440*.sql`
- Backend packages: `uxops`, `tableops`, `formkit`, `a11yops`, `journeyops`, `frontdeskflow`, `opdflow`, `edflow`, `ipdflow`, `otflow`, `pharmacycounter`, `labflow`, `radflow`, `billingcounter`, `inscounter`, `setupwizard`, `workflowengine`, `rulesengine`, `chargeengine`, `rcmengine`, `inventoryengine`, `hitlengine`, `consentengine`, `abacengine`, `realtimesync`, `offlineengine`, `printengine`, `searchengine`, `rolecockpit`, `reliabilityops`
- Frontend: 30 new hub routes + `components/ux/*` shared UX kit
