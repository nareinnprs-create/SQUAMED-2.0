# Squamed 2.0 - India 2027 Build Progress Log

**Approval timestamp:** 2026-12-26 11:09:47 +08:00 (`2026-12-26T11:09:47+08:00`)  
**Approved scope:** Full 2027 India gap plan - waves 7-14 plus external closure track  
**Approval source:** Programme owner approval in session ("i approve all. integrate all...")  
**Rule:** Track every module end to end; no Apollo-ready claim without external closure and signed UAT.

## Approved plan baseline
- Gap inventory: `docs/planning/2027-india-hospital-delivery-report-2026-12-26-wave6.md` (RPT-012) plus full gap plan delivered in session 2026-12-26.
- Prior waves: RPT-007..RPT-012; hosted baseline API `77e1a394-5cb4-49da-b806-0791bf6185d3`, Web `add98f4f-c5b4-4c46-8814-f75adc3ef28c`; migrations V001-V341.

## Progress log

| Timestamp (+08:00) | Item | Status | Notes |
|---|---|---|---|
| 2026-12-26 11:09:47 | Full plan approval | Approved | All waves 7-14 approved; external closure track approved for tracking |
| 2026-12-26 11:10:00 | Wave 7/8/9/10/11/12 parallel agent build | In progress | 14 agents launched: HITL, ADT, CPOE/eMAR/BCMA, Emergency depth, ICU/HDU/Tele-ICU, OT depth, Specialty clinics, Diagnostics plus, Pharmacy plus, Payer/scheme, Supply chain plus, Facilities plus, HR plus, Patient/attendant plus |

## Wave status board

| Wave | Theme | Status | Report |
|---|---|---|---|
| 7 | HITL center, ADT/bed board/discharge, CPOE/eMAR/BCMA/critical loop, specialty clinics | In progress | Pending |
| 8 | Emergency depth, ICU/HDU/Tele-ICU, OT depth | In progress | Pending |
| 9 | Maternal/child/national programs/specialty clinics | Partial (specialty clinics in progress) | Pending |
| 10 | Diagnostics plus, pharmacy plus, blood bank/dialysis/oncology/transplant depth | Partial (diagnostics/pharmacy in progress) | Pending |
| 11 | Payer/scheme/price, supply chain plus, facilities plus, HR plus, finance/billing depth | Partial (payer/supply/facilities/HR in progress) | Pending |
| 12 | Patient/attendant experience plus, languages/accessibility, communication | Partial (patient plus in progress) | Pending |
| 13 | Interop/data/enterprise/security/resilience | Pending | Pending |
| 14 | AI 2027, configuration/implementation/adoption | Pending | Pending |
| External | Apollo SOP/clinical/credentials/UAT/migration/VAPT/DPDP/India hosting | Blocked external | Tracked |

## Agent assignments (launched 2026-12-26 11:10 +08:00)

| Agent | Package / migration | Route |
|---|---|---|
| HITL approval center | `hitlops` / V342 | `/approvals` |
| ADT, bed board, discharge | `adtops` / V343 | `/admissions`, `/bed-board`, `/discharge` |
| CPOE, eMAR, BCMA, critical results | `cpoeops` / V344 | `/cpoe` |
| Emergency depth | `emergencyops` / V345 | `/emergency-ops` |
| ICU/HDU/Tele-ICU | `icuops` / V346 | `/icu-ops` |
| OT scheduling/PAC/recovery/implants/CSSD | `otdepthops` / V347 | `/ot-depth` |
| Specialty clinics & chronic care | `specialtyops` / V348 | `/specialty-ops` |
| Diagnostics depth plus | `diagnosticsplus` / V349 | `/diagnostics-plus` |
| Pharmacy clinical/compounding | `pharmacyplus` / V350 | `/pharmacy-plus` |
| Payer/scheme/price ops | `payerops` / V351 | `/payer-ops` |
| Supply chain compliance plus | `supplyplus` / V352 | `/supply-plus` |
| Facilities & support services plus | `facilitiesops` / V353 | `/facilities-ops` |
| HR workforce compliance plus | `hrplus` / V354 | `/hr-plus` |
| Patient & attendant experience plus | `patientplus` / V355 | `/patient-plus` |

### Update 2026-12-26 11:34 +08:00
- All 14 modules written (V342-V355), nav/role/cockpit wired, wave 7 E2E + UI scripts created.
- Backend `ktlintFormat bootJar`: BUILD SUCCESSFUL (fixed ADT nullable IDs and specialty protocol `version` collision).
- Web `tsc --noEmit`: exit 0; full web suite 370/370 PASS (105 files).
- API and Web deploy jobs running.

### Final update 2026-12-26 12:38:23 +08:00
- 14 modules (V342-V355) compiled, tested, deployed (API `914a4588-a03c-45f2-85f8-749efad75486`, Web `3e90ad64-f009-46be-9e7f-df06c537355b`), hosted reset V001-V355 clean.
- Wave 7 E2E 196/196 PASS; targeted UI 52/52 PASS; web tests 370/370 PASS; tsc green; backend bootJar green; local fresh-DB startup verified.
- Report RPT-013 written; tracker section 13 updated; code commit `9037955`.
- Remaining: waves 13-14 and external closure track (blocked/pending).

### Update 2026-12-26 12:45 +08:00 - Wave 8 (pending closure) launched
- 13 parallel agents launched for V356-V368: terminology/FHIR registry, adapter hub/DLQ, data platform plus, enterprise plus, security/resilience plus, AI 2027 clinical, AI deployment/agentic workflows, config/implementation/adoption studio, compliance/NABH/regulatory/vigilance, blood bank plus, maternal/child health, national programs plus, oncology/transplant/cath lab plus.
- Scope: waves 13-14 and remaining India clinical depth.

### Update 2026-12-26 13:20 +08:00 - Wave 8 modules built
- All 13 agents completed V356-V368: terminology/FHIR registry, adapter hub/DLQ, data platform plus, enterprise plus, security/resilience plus, AI 2027 clinical, AI deployment/agentic workflows, config/implementation/adoption studio, compliance/NABH/regulatory/vigilance, blood bank plus, maternal/child health, national programs plus, oncology/transplant/cath lab plus.
- Nav/entitlements/role cockpits wired for 13 new routes; wave 8 E2E script created; UI sweep updated.
- Fixes applied: V359 `release_ring.version` renamed `release_version`; terminology unused TS constant removed.
- Web `tsc --noEmit` exit 0. Full web suite, backend build, deploy, hosted E2E/UI verification in progress.

### Final update 2026-12-26 18:29:09 +08:00
- Wave 8 (V356-V368) code, migrations, frontend, nav wiring, E2E/UI scripts complete and committed `0a8ef59`.
- Backend `bootJar` green; web `tsc` exit 0; web suite 407/407 PASS.
- Hosted deployment/reset/E2E blocked: WSLService `STOP_PENDING`, Docker Desktop API 500 (`wsl has no installed distributions`); wave 7 hosted state remains live.
- Report RPT-014 written with recovery steps; tracker section 14 updated.

### Update 2026-12-26 19:05 +08:00 - Wave 9 approved; 14 agents launched
- Approval: programme owner approved all gaps in session (waves 9-14) on 2026-12-26.
- 14 parallel agents launched for V369-V382: clinical chart/patient 360, clinical pathways/safety case, specialty clinics depth, consent center/evidence, emergency India protocols, nursing plus, dialysis plus, paediatrics plus, RCM depth, finance depth, HR payroll/biometric/credentialing, patient engagement plus, staff experience plus, enterprise operations depth.
- Progress: in progress; central integration/build/deploy/verification pending.

### Update 2026-12-26 20:55 +08:00 - Wave 9 built; deploy started
- 14 agents completed V369-V382; nav/roles/cockpit wired for 14 routes; wave 9 E2E script created; UI sweep updated.
- Fixes: `PatEngPlusService` PatientRecord imports; duplicate Spring bean `TerminologyService` renamed `TerminologyRegistryService`; V381 `release_ring`/`release_note` duplicate version renamed `release_version`; rcm-depth Badge `tone`→`variant`.
- Backend `ktlintFormat bootJar`: BUILD SUCCESSFUL; local fresh-DB boot applied 339 migrations to V382 successfully (startup only failed on local missing S3 photo storage, expected without MinIO).
- Web `tsc --noEmit`: exit 0. API + web deploy jobs running.

### Final update 2026-12-26 21:44:42 +08:00
- Wave 8 + wave 9 (V356-V382) deployed: API `e50cb01e-c6f9-44bd-acf1-50b2083098c6`, Web `17d8e451-a73b-4888-a918-b3bd74d20c7a`.
- Hosted reset V001-V382 clean; wave 8 E2E 299/299; wave 9 E2E 253/253; UI 79/79; web tests 444/444; tsc green; backend bootJar green; local migrations 339 to V382.
- Reports RPT-014/RPT-015 updated; tracker section 15 updated; code commit `cdbfaeb`.
- Remaining: external Apollo/credential/VAPT/DPDP/India-hosting/UAT closure and listed depth items; not Apollo-ready.

### Update 2026-12-26 21:55 +08:00 - Wave 10-14 buildable closure batch launched
- 14 parallel agents launched for V383-V396: imaging ops/DICOM/RIS/PACS, realtime live boards/alerts/presence, device telemetry/bedside, interop certification/interface inventory, resilience ops/backup/DR/chaos/load/SLO/tenant isolation, security console/SIEM/SOC/WAF/PAM/VAPT/forensics, AI production/ASR/RAG/evals/drift/shadow/agent sandbox, mobile UX/offline/localization/accessibility, no-code designer studio, clinical content library, patient mobile backend, workforce plus roster/fatigue/training, vendor portal/supply depth, finance extension GL/cost/tax/MIS.
- Progress: in progress; central integration/build/deploy/verification pending.

### Update 2026-12-26 23:15 +08:00 - Wave 10-14 buildable batch built
- All 14 agents completed V383-V396; nav/roles/cockpit wired for 14 routes; wave 10 E2E script created; UI sweep updated.
- Fixes: V389 prompt_template duplicate version renamed prompt_version; V392 content_approval renamed content_version; V391 rollback_history added version INT; designer/routing wiring.
- Web tsc exit 0; backend build running.

### Update 2026-12-26 22:15 +08:00 - Wave 10-14 buildable batch compiled
- Backend `ktlintFormat bootJar`: BUILD SUCCESSFUL (fixed promptVersion/contentVersion and InteropCert imports).
- Local fresh-DB migrations: 353 migrations applied to v396 successfully.
- Web tsc exit 0. API + web deploy jobs running.

### Final update 2026-12-26 22:57:36 +08:00 - Waves 10-14 buildable closure complete
- 14 modules V383-V396 deployed: API `659a8f58-0260-4564-bf9b-eb757cef3a28`, Web `16a2207b-9f0d-42ec-97ed-d07b9c3cf3da`.
- Hosted reset V001-V396 clean; wave 8 E2E 299/299; wave 9 E2E 253/253; wave 10 E2E 265/265; UI 93/93; web tests 483/483; tsc green; backend bootJar green; local 353 migrations to V396.
- Full wave 1-14 report RPT-016 written; tracker section 16 updated; code commit `1a4f9920`.
- Remaining: external Apollo/credential/VAPT/DPDP/India-hosting/UAT blockers only; not Apollo-ready.

### Update 2026-12-27 00:10 +08:00 - Wave 15 depth closure approved and launched
- Approval: external closure held for later reminder; all P1/P2 buildable depth items approved; honesty rule confirmed.
- 14 parallel agents launched for V397-V410: DICOM viewer/canvas, live push UI/hook, visual designer canvas, AI execution runtime (ASR/RAG/prompt), operations runner (backup/DR/chaos/security execution), ERP/GST/TDS adapters, provider ops (WhatsApp/DLT/UPI/ABHA/IVR), scan/BCMA/label printing, mobile app shell/PWA, locales+accessibility content, patient 360 deep subpages, deep-link department/specialty routes, sandbox certification runner, telehealth video/telephony/remote monitoring.
- External closure (Apollo SOP/clinical/UAT, live credentials/certification, India hosting/DR, VAPT/DPDP audit, migration/dual-run, training/hypercare) remains HELD for later reminder per approval.

### Update 2026-12-27 03:15 +08:00 - Wave 15 depth modules built
- All 14 agents completed V397-V410; nav/roles/cockpit wired for 12 new nav routes + dynamic specialty/patient/deep-link routes; wave 11 E2E script created; UI sweep updated.
- Backend `ktlintFormat bootJar`: BUILD SUCCESSFUL; local migrations: 367 migrations applied to v410 successfully.
- Web tsc exit 0; API + web deploy jobs running.

### Final update 2026-12-27 04:10:19 +08:00 - Wave 15 depth closure complete
- 14 modules V397-V410 deployed: API `20516e52-a593-44b1-a45a-79b814d22c73`, Web `877bf190-de92-4a3b-9f26-cb730756f800`.
- Hosted reset V001-V410 clean; wave 11 E2E 177/177; UI 105/105; web tests 530/530; tsc green; backend bootJar green; local 367 migrations to V410.
- Report RPT-017 written; tracker section 17 updated; code commit `474a8e1c`.
- External closure HELD for later reminder per approval; not Apollo-ready.

### Update 2026-12-27 04:30 +08:00 - Wave 16-20 UX/journey/engine remediation launched
- Approval: all waves 16-20 approved; external closure remains held.
- 30 parallel agents launched for V411-V440:
  - UX foundation V411-V415: navigation groups/role homes/preferences, server data table, form kit/wizards, accessibility toolbar, journey orchestration.
  - Indian hospital journey flows V416-V426: front desk, OPD, ED, IPD, OT, pharmacy counter, lab worklist, radiology worklist, billing counter, insurance counter, admin setup wizard.
  - Backend engines V427-V440: workflow state machine/SLA, rules/calculation, charge capture, RCM claim scrub/settlement, inventory FEFO/reorder, HITL routing/escalation, consent access enforcement, ABAC/break-glass, realtime sync/replay/presence, offline sync/conflict, print/PDF/report engine, global search engine, role cockpit engine, reliability/observability.
- Progress: in progress; central integration/build/deploy/verification pending.

### Update 2026-12-27 05:20 +08:00 - Wave 16-20 modules built
- All 30 agents completed V411-V440; nav/roles/cockpit wired for 30 new routes; wave 12 E2E script created; UI sweep updated.
- Fixes: unused vars in realtime-sync/consult-workspace; backend build running.

### Update 2026-12-27 10:06 +08:00 - Wave 16-20 built/compiled
- Backend `ktlintFormat bootJar`: BUILD SUCCESSFUL (fixed radflow nullable entityId).
- Local migrations: 397 migrations applied to v440 successfully.
- Web tsc exit 0. API + web deploy jobs running.

### Final update 2026-12-27 11:03:38 +08:00 - Wave 16-20 complete
- 30 modules V411-V440 deployed: API `d6b0f402-4c3b-4c2a-805d-4d274a4ae442`, Web `f806a2a5-2879-4041-9ada-26e061544b6b`.
- Hosted reset V001-V440 clean; wave 12 E2E 98/98; UI 135/135; web tests 633/633; tsc green; backend bootJar green; local 397 migrations to V440.
- Report RPT-018 written; tracker section 18 updated; code commit `02d134cf`.
- External closure HELD for later reminder per approval; not Apollo-ready.

### Update 2026-12-27 11:30 +08:00 - Residual UX/a11y/translation/PWA fixes launched
- Approval: fix residual gaps and skipped; external closure still held.
- 6 parallel agents launched: app shell retrofit (grouped nav, skip link, a11y toolbar, language switcher, hotkeys, patient context carry); shared UI accessibility fixes; journey pages retrofit (pickers/status labels/empty states); clinical/print/consent translation content V441; hosted axe + usability audit scripts; mobile PWA offline/install/push retrofit.
- Progress: in progress; central build/deploy/verification/report pending.

### Update 2026-12-27 12:05 +08:00 - Residual UX/a11y/translation/PWA fixes built
- 6 agents completed: shell retrofit (skip link, grouped nav, a11y toolbar, language switcher, hotkeys, patient carry), shared UI a11y fixes (93/93 ui tests), journey pages picker/status/empty-state retrofit (35/35 tests), content-i18n V441 (3/3 tests), axe+usability audit scripts, mobile PWA offline/install/push retrofit (6/6 tests).
- Audit findings: 10 color-contrast nodes (fixed theme warning + worklists active badge + mobile), raw dashboard enum labels (fixed humanize), 179 mobile touch targets <36px (pending), slowest dashboard 8.4s.
- Web tsc exit 0; backend build running.

### Update 2026-12-27 12:20 +08:00 - Residual fixes compiled; deploy started
- Backend bootJar green; local migrations: 398 migrations applied to v441 successfully.
- Web tsc exit 0. API + web deploy jobs running.

### Update 2026-12-27 12:45 +08:00 - Residual audit fixes applied
- Hosted API deployed `6ee57769-42a6-4772-a2d1-c9b5ed70a65f`; web deployed `d4383d7f-e46e-42f6-9ff1-b7600f360791`; hosted reset clean; wave 12/13 E2E 102/102 PASS.
- First UI sweep after shell retrofit: 135 passed, 1 transient `/terminology` text miss (verified passing on recheck).
- Audit fixes: warning theme contrast (#b45309), worklists active badge contrast, mobile-app header opacity contrast, dashboard forecast labels humanized, role badge labels humanized, mobile touch targets CSS (min 36px for app shell/portal controls), ed-board doctor/nurse pickers replacing raw UUID inputs, ed-board status labels humanized.
- Full web vitest suite running; web redeploy + UI/audit/E2E rerun pending.

### Update 2026-12-27 12:55 +08:00 - Legacy patient picker retrofit launched
- 2 more parallel agents launched: legacy page Patient ID raw inputs -> EntityPicker patients across transplant, emergency, transfusion, pharmacy-ops, rcm-workbench, public-health, patient-engage (agent A) and pharmacy, pharmacy-plus, ai-2027, journeys, ipd-flow, icu-ops, charge-engine (agent B).
- Full web vitest suite running; waiting on agents and tests before final web redeploy + audits.

### Update 2026-12-27 13:20 +08:00 - Legacy picker retrofit A complete; test failures fixed
- Agent A complete: 7 legacy page folders now use searchable patient pickers (transplant, emergency, transfusion, pharmacy-ops, rcm-workbench, public-health, patient-engage); targeted 15/15 tests; tsc exit 0.
- Full web vitest had 2 failures: user-menu role text expectation (humanized role label) and picker test helper selecting wrong listbox option; both fixed, targeted 9/9 pass.

### Update 2026-12-27 13:35 +08:00 - Legacy picker retrofit B complete; final web build + full tests running
- Agent B complete: pharmacy, pharmacy-plus, ai-2027, icu-ops, journeys, charge-engine now use searchable patient pickers; 15/15 targeted tests; tsc exit 0.
- web tsc exit 0; packages/ui tsc exit 0; packages/ui vitest 93/93 (agent run).
- Final web build/deploy and full apps/web vitest suite running.

### Update 2026-12-27 13:50 +08:00 - Full web tests pass
- Full apps/web vitest: 196 files, 646/646 tests PASS.
- Waiting on final web build/deploy; then hosted reset, wave 12/13 E2E, UI sweep, axe + usability audits, final clean check, commit/report RPT-019.

### Update 2026-12-27 14:05 +08:00 - Web redeployed; hosted verification running
- Web Worker deployed `ae02cac0-24fa-4bbf-9898-a07ad97dfc99`; API Worker `6ee57769-42a6-4772-a2d1-c9b5ed70a65f`.
- Hosted reset, wave 12/13 E2E, UI sweep running.

### Update 2026-12-27 14:20 +08:00 - UI sweep timing flake handled
- Hosted wave 12/13 E2E 102/102 PASS; hosted reset clean.
- UI sweep showed intermittent text=false on slow-hydrating routes (recheck renders content, no page/console/API errors); added explicit waitForFunction for expected text in verify-india-2027-ui.mjs; rerun in progress.

### Update 2026-12-27 14:25 +08:00 - UI 136/136; axe/usability fixes applied
- Hosted UI sweep after wait fix: 136/136 PASS.
- Usability audit: unnamed inputs 0, raw UUID 0, horizontal overflow 0, mobile small touch targets 0 (was 179), raw enums still flagged on /dashboard (rechecking).
- Axe audit: 2 routes / 3 nodes remaining: dashboard stacked-bar % labels using palette color (#eef1ef on white) -> changed to --sq-fg; mobile-app online pill rgba white on accent -> solid #065f5b.
- Final web rebuild/deploy started; usability recheck running.

### Update 2026-12-27 14:40 +08:00 - Dashboard raw enum labels fixed
- Usability recheck still showed 7 raw UPPER_SNAKE tokens on /dashboard: role code in worklists subtitle, quality status badge, benchmark metric headings.
- Fixed with humanize helpers in dashboard-worklists.tsx and analytics-expansion.tsx; tsc exit 0. Web rebuild will include these fixes.

### Update 2026-12-27 15:05 +08:00 - Web build retry after mid-build edit
- Prior web build failed because dashboard page edit (unused index after contrast fix) landed mid-build; fixed index param; tsc exit 0; final web rebuild running with dashboard enum-label humanize fixes.

### Update 2026-12-27 15:25 +08:00 - Final web deployed; verification batch running
- Web Worker deployed `adc75e61-e40d-46fc-bf2d-69cc9407de3e`; API Worker `6ee57769-42a6-4772-a2d1-c9b5ed70a65f`.
- Running UI sweep (136), axe audit, usability audit; then final reset + clean-state check.

### Update 2026-12-27 15:40 +08:00 - Axe 0 violations; usability 0 findings
- Axe WCAG 2 A/AA audit: 12 routes, 0 rule hits, 0 node hits.
- Usability audit: 24 loads, 0 findings (unnamed inputs 0, raw UUID 0, raw enums 0, overflow 0, mobile touch targets 0).
- UI sweep: 135/136 with one tab timing miss (/emergency India protocols); added waitForFunction to clickText and rerunning.

### Update 2026-12-27 15:50 +08:00 - UI sweep 136/136; final reset + clean check running
- Hosted UI sweep final: 136/136 PASS, zero failed API/page/console errors.
- Final demo reset and clean-state check running; then commit code + report RPT-019 + tracker section 19.

### Final update 2026-12-27 17:58 +08:00 - Wave 21 residual fixes complete
- 8 parallel agents delivered shell retrofit, shared UI a11y, journey UX retrofit, V441 content-i18n, PWA offline/install/push, audit scripts, legacy patient pickers (13 folders).
- Deployed API `6ee57769-42a6-4772-a2d1-c9b5ed70a65f`, Web `adc75e61-e40d-46fc-bf2d-69cc9407de3e`.
- Verified: backend bootJar green; local 398 migrations to V441; packages/ui 93/93; apps/web 646/646 (196 files); tsc 0; hosted E2E 102/102; UI 136/136; axe 0 violations; usability 0 findings; final reset clean (100 patients, 0 probes, 12 dialysis, 8 oncology, 265 visits, 28 payers, 121 packages, 100 drugs/charges, 200 worklists).
- Report RPT-019 written; tracker section 19 updated; code commit `e01337bd`.
- External closure HELD for later reminder per approval; native mobile binaries need toolchain/signing; not Apollo-ready.

### Update 2026-12-27 23:40 +08:00 - Full audit accepted; Phase 0-4 rebuild launched
- 10 read-only audits completed (roles, IA, core flows, department priority, motion, architecture, India fit, backend wiring, tests, hosted demo). Findings: 185 flat nav items, 33 unseeded roles/275 dead grants, 24/37 roles land /patients, 89 raw ID flow inputs, V416-V425 silo schemas, GST discount bug, offline PHI cache leak, 162/172 workspaces no loading state, 1,628 wave checks mostly CRUD echo.
- User approved all phases. Launched 5 parallel implementation agents:
  - A: IA/nav sections + canonical primary nav + retired flow redirects + role catalog + `/home` department home + login landing.
  - B: backend billing GST/discount, tariff code mapping, synchronous/idempotent charge capture, pharmacy dispense billing + stock lock, invoice scope/payment lock (V442).
  - C: backend role seeding/grants/worklist read + doctor OPD worklist + frontdesk patient validation + ED protocol core encounter fix + eMAR schedule helper (V443).
  - D: frontend core flow wiring (patient->consult CTA, follow-up booking, claim submit, eMAR schedule, pharmacy dispense->billing, billing invoice scope, ED protocol, lab/rad links).
  - E: UX motion tokens/skeletons/page transitions + offline PHI cache isolation/logout clear + India registration fields.
- Next: integrate, compile backend, run tests, deploy API+web, hosted role/flow verification, report.

### Update 2026-12-27 23:55 +08:00 - Agent A IA/role home tests pass
- Agent A targeted vitest: 8 files, 68 tests PASS; tsc running.
- Agents B-E still implementing.

### Update 2026-12-28 00:10 +08:00 - Agent A complete
- Primary nav 19 canonical items grouped by section, legacy hidden; 15 flow silos redirect to canonical routes; role catalog home allowed; department home `/home` + tests; landing `/home`; tsc 0; 68/68 tests.
- Waiting on agents B-E (backend billing/roles, frontend core wiring, UX/offline/registration).

### Update 2026-12-28 00:25 +08:00 - Agent E complete (UX motion, offline privacy, India registration)
- Motion tokens/keyframes/template/loading skeleton; UI primitives pressed/hover/skeleton tests (packages/ui 96/96).
- SW v3 no API caching + logout clears CacheStorage/offline keys + tests (auth 3/3, offline 21/21).
- Patient registration removed QID, added Aadhaar/PM-JAY/state/language/emergency/caregiver; tsc 0.
- Note: QID remains on patient detail/card pages (outside ownership); caregiver stored as contact points.

### Update 2026-12-28 00:40 +08:00 - Agent C backend roles/worklists/ED running targeted tests
- Agent C implementation done, gradle targeted tests running; waiting B (billing/charges) and D (frontend core wiring).

### Update 2026-12-28 01:00 +08:00 - Agent C complete (backend roles/worklists/ED/frontdesk/eMAR)
- V443 seeds missing roles (FRONT_DESK, emergency/ICU/ward/OT nurses, specialists, dietitian, etc.), restores dead grants, grants worklist:read to all staff roles.
- New `/worklists/doctor-opd`, `/nursing/mar/schedulable`; frontdesk REGISTERED requires patient; ED protocol resolves ops encounter to core encounter; cockpit role mappings updated.
- Targeted gradle tests not completed (concurrent build/OOM); central build + tests next. Frontend worklists.ts doctor-opd tab pending.

### Update 2026-12-28 01:20 +08:00 - Agent D complete (frontend core flow wiring)
- Patient chart -> Start consultation/Orders CTAs; consult reads patientId query and books follow-up (plan PATCH + follow-up POST).
- Ward submit claim packet + interim bill; nursing schedule eMAR from prescription modal; pharmacy dispensing first + billing result + OPD retail guard; billing invoice modal selects visit/charges; insurance claim packet submit; ED protocol error handling; lab/rad patient/billing links + loading.
- Targeted vitest passed (ward 3, nursing 3, pharmacy 2, billing 3, insurance 3, emergency 6+3, lab 1, rad 1, patients 4); tsc 0.
- Note: insurance claim submit backend requires ipd:write:discharge (insurance role may 403); follow-up requires slotId (UI calls plan PATCH + follow-up).

### Update 2026-12-28 01:35 +08:00 - Frontend doctor-opd worklist tab added
- lib/worklists.ts adds doctor-opd worklist tab (first for doctor roles), quick action, default; matches backend /worklists/doctor-opd.
- Waiting on Agent B (billing/charge backend).

### Update 2026-12-28 02:05 +08:00 - Agents B/D complete; integration started
- Agent B complete: InvoiceMath (GST after discount, room-rent 5%), TariffCodeResolver, sync idempotent charge capture (lab/rad/surgery/pharmacy), pharmacy dispense billing + stock locks + OPD duplicate guard, invoice scope/payment lock, PrintService GST details, V442 migration, unit tests added.
- Agent D complete (frontend core flow wiring; targeted tests pass, tsc 0).
- Central: frontend worklists doctor-opd tab, V444 claim-packet permission bridge, patient detail QID->ABHA, tsc exit 0.
- Backend ktlintFormat bootJar running; next local migrations boot test + tests + deploy.

### Update 2026-12-28 02:45 +08:00 - Backend rebuild after Werror fix; department E2E script created
- Fixed ChargeCaptureService warning (always-true condition); backend ktlintFormat bootJar rebuild running with stable memory settings.
- Updated UI sweep for canonical routes (/home + core modules) and retired redirects; created scripts/verify-india-2027-departments.mjs (10 role homes, nav count, doctor-opd API, redirects).
- Targeted frontend tests 47/47 pass (worklists/nav/role/home).

### Update 2026-12-28 03:05 +08:00 - Backend build OOM; rebuilding in-process 4GB
- Two backend builds failed: first on Werror warning (fixed ChargeCaptureService), second OutOfMemory during Kotlin IR lowering (memory contention).
- Freed memory and rebuilding with in-process Kotlin compiler and 4GB Gradle heap. Waiting result; then local fresh-DB migrations V442-V444 + tests + deploy.

### Update 2026-12-28 03:45 +08:00 - Backend compile with 3GB Kotlin daemon in progress
- Previous in-process build thrashed at 1.5GB heap; restarted with Kotlin daemon 3GB + Gradle 1.5GB; compileKotlin active.
- Also found unrelated Gradle builds for another project consuming host memory; our build given dedicated heap.

### Update 2026-12-28 04:10 +08:00 - Backend compile OOM at 3GB; retrying 5GB Kotlin daemon
- 3GB Kotlin daemon failed with GC overhead during IR lowering on OncologyService.kt (large module). Restarted with 5GB Kotlin daemon heap.
- Frontend full test/build and deploy pending backend jar.

### Update 2026-12-28 04:15 +08:00 - Backend build SUCCESS; local migrations V001-V444 applied
- ktlintFormat + bootJar BUILD SUCCESSFUL (18m40s, 5GB Kotlin daemon).
- Fresh local Postgres boot: 401 migrations applied to v444 successfully.
- API docker build/deploy and web build/deploy running in parallel.

### Update 2026-12-28 04:35 +08:00 - Deploy helpers recreated; API + web deploy running
- Temp deploy helpers were missing after server restart; recreated deploy-api.cmd and build-web.cmd; API wrangler deploy and web opennext build+deploy running in parallel.

### Update 2026-12-28 04:45 +08:00 - Docker Desktop restarting for API deploy
- API deploy failed because Docker Desktop daemon stopped after server restart; started Docker Desktop, waiting for readiness, then re-deploy API.
- Web build/deploy still running.

### Update 2026-12-28 04:55 +08:00 - API + web deployed; hosted verification started
- API Worker deployed `4d304bb8-01c4-4737-8afd-0685ceab0054`; Web Worker deployed `13ea5273-2351-4510-af73-91fae5593e76`.
- Hosted reset (V001-V444) + wave12 E2E + department role-home E2E running; full apps/web vitest running in parallel.

### Update 2026-12-28 05:10 +08:00 - Hosted reset + E2E + department home pass
- Hosted reset V001-V444 clean; wave12/13 E2E 102/102 PASS; department script 36/36 PASS (10 role homes, nav<=25, doctor-opd, redirects).
- Full web vitest 671/672 (1 failure: worklists default for unknown session); fixed defaultWorklist unknown session -> front-desk; targeted 2/2 pass. Final web rebuild pending.
- Extended department script to cover all 37 demo seats; UI sweep + axe + usability running on current deploy.

### Update 2026-12-28 05:30 +08:00 - Final web rebuild for worklists default fix
- UI sweep on first deploy: 142/145 pass, 3 text=false timing misses (/nursing, /patient-engage, /migration-ops); axe audit hit transient DNS failure; network rechecked OK.
- Rebuilding/redeploying web with defaultWorklist fix; then rerun full UI/axe/usability and extended 37-seat department script.

### Update 2026-12-28 06:05 +08:00 - Admin permission gap found; V445 injected into jar; API redeploy
- Hosted verification found HOSPITAL_ADMIN missing several permissions (nursing, quality-ops, supply-compliance, migration-ops etc.) -> pages refused "Not part of your role"; added V445 granting all permissions to SYSTEM_ADMIN and HOSPITAL_ADMIN; patched migration into bootJar resource (no full recompile) and redeploying API.
- Department script: KIOSK/PATIENT expectations corrected (kiosk route /kiosk; portal text 'Patient portal').
- Web already deployed 008388c9 with worklists default fix.

### Update 2026-12-28 06:25 +08:00 - API container push retry
- First V445 API deploy failed pushing image layer to registry.cloudflare.com (network error); retried deploy-api.cmd with existing image.
- /auth/refresh manually verified 200 (earlier 500 was transient during container restart).

### Update 2026-12-28 06:45 +08:00 - Docker Desktop restarted; API deploy retrying
- Docker Desktop daemon stopped again during retry; restarted, waiting readiness then deploying API image with V445.

### Update 2026-12-28 07:05 +08:00 - Final hosted verification
- API V445 deployed `624bf966-0638-450b-8a71-62b97c6d3b27`; Web `008388c9-7869-49aa-8e62-e385ead59d10`; hosted reset clean (admin 733 permissions).
- Department E2E 90/90 PASS (37 demo seats + doctor-opd + redirects); wave12/13 E2E 102/102 PASS; axe 0 violations; usability 0 findings.
- UI sweep timing flake due hosted page latency 8-14s after container restart; increased expected-text wait to 30s and rerunning.
- Full web vitest earlier 671/672; worklists default test fixed and targeted 2/2; full rerun pending.

### Update 2026-12-28 07:30 +08:00 - UI expected-text corrections
- UI sweep 143/145; remaining 2 were script keyword mismatches (pages now titled 'Patient engagement hub' and 'Legacy migration & dual-run workbench', not uppercase nav labels). Updated expectations; rerunning UI sweep.

### Update 2026-12-28 07:50 +08:00 - UI sweep retry on transient chunk/network failures
- Hosted UI sweep encountered local network/Cloudflare chunk-load failures (Loading chunk failed, WS connect errors) and slow pages; added per-route retry (3 attempts) to verify-india-2027-ui.mjs; rerun in progress.
- Core verification already green: departments 90/90, wave12 E2E 102/102, axe 0, usability 0.

### Update 2026-12-28 08:00 +08:00 - UI sweep 145/145; full web tests rerunning
- Hosted UI sweep final: 145/145 PASS, zero failed API/page/console errors.
- Report RPT-020 drafted; full web vitest final rerun in progress; then tracker section 20, commit, push, final report.

### Final update 2026-12-28 08:15 +08:00 - Phase 0-4 rebuild delivery complete (slice)
- Full web vitest final: 199 files, 672/672 PASS.
- Hosted: API `624bf966-0638-450b-8a71-62b97c6d3b27`, Web `008388c9-7869-49aa-8e62-e385ead59d10`; reset V001-V445 clean; wave12 E2E 102/102; department E2E 90/90; UI sweep 145/145; axe 0; usability 0.
- Report RPT-020 written; tracker section 20 appended; code + docs committed and pushed.
- Honest status: Phase 0/1 complete, Phase 2 core flow/money/stock slice complete, Phase 3/4 partial (offline privacy, registration fields, motion shell); server-side department/RLS, full statutory billing, translations, legacy workspace retrofit, deeper flow/concurrency tests remain. External closure HELD; not Apollo-ready.

### Commit 2026-12-28 08:25 +08:00
- Code + report commit `c19c1f79` pushed to main. Working tree clean.

### Update 2026-12-31 18:05 +08:00 - RPT-021 residual-gap closure wave launched
- User approved continuing all residual gaps with maximum agents. Launched 6 parallel implementation agents:
  - A1: backend permissions gaps + audit read logging + server-side department/location scope + role allowlist alignment + new-role demo seats (V446).
  - A2: backend billing deposits/refunds, package inclusions, scheme co-pay/caps, pharmacy return charge reversal, surgery encounter charges, bed lock/interim bill scope, UPI/e-invoice improvements, PCPNDT Form F, Schedule H/NDPS OPD, DPDP erasure (V447).
  - C: frontend shell/UX: toast provider, dark mode toggle, responsive staff shell, per-route loading skeletons, error boundary, standalone kiosk/wallboard/display shells.
  - D: frontend India: translations for primary nav/home/actions, kiosk UPI, patient detail Aadhaar mask/caregiver display, portal polish.
  - E: verification/CI: core flow API E2E with business assertions, concurrency checks, CI wiring for new scripts.
  - F: frontend core page loading/error/empty-state and status-label retrofit for top clinical/revenue workspaces.
- Next: integrate, rebuild backend/web, deploy, hosted reset + E2E + audits + report RPT-021.

### Update 2026-12-31 18:40 +08:00 - RPT-021 agents complete; integration/build started
- 6 agents complete: A1 security/audit/scope/demo seats (V446), A2 billing/statutory depth (V447, 20 targeted tests pass), C shell/toast/dark/responsive/loading/error, D translations/kiosk/patient detail/portal, E core-flow E2E 29/29 + concurrency 7/7 on hosted + CI, F 14 core workspaces loading/error/status retrofit.
- web tsc 0; packages/ui tsc 0; backend ktlintFormat bootJar running (5GB Kotlin daemon); web full tests pending.

### Update 2026-12-31 18:50 +08:00 - Gate baseline updated; tests/build running
- Updated .gate/BASELINE.sha256 for ci.yml hosted-verification step; gate-parity OK (12 gates <-> 7 jobs).
- Full web vitest running in parallel with backend build.

### Update 2026-12-31 22:15 +08:00 - Backend build success; migrations V001-V447 applied; deploy started
- ktlintFormat bootJar BUILD SUCCESSFUL (13m10s).
- Fresh local Postgres: 404 migrations applied to v447 successfully.
- Web full vitest 686/688 (2 tests timed out under build CPU contention: finance/insurance); targeted rerun 5/5 PASS.
- API image build/deploy retry loop and web build/deploy running.

### Update 2026-12-31 23:10 +08:00 - API deployed; web deploy retrying; hosted reset running
- API worker version ffbc93c3-eafc-4bc8-8065-7e60da392fa8 deployed after registry retries; web deploy hit DNS/API transient and is retrying deploy-only loop.
- Hosted reset + new demo seats/V447 check running.

### Update 2026-12-31 23:30 +08:00 - Hosted container still old; API deploy retry
- Hosted reset clean but V446 demo seats absent (frontdesk/emergency/quality.head 401) -> container image not updated (registry push failed). API worker ffbc93c3 updated worker but old container.
- Started API deploy retry loop (12 attempts, per-attempt timeout) to push container; web deploy retry loop also running.

### Update 2026-12-31 23:50 +08:00 - Cloudflare upload network issues; local end-to-end verification started
- API container push and web worker upload repeatedly fail/hang due network connectivity to registry.cloudflare.com/upload endpoints; retry loops continuing.
- Started local backend jar against fresh Postgres on port 18092 to run core-flow/concurrency verification locally while hosted deploy retries.

### Update 2027-01-01 00:35 +08:00 - Local boot caught duplicate refund endpoint; fixed; rebuild
- Local API boot failed on ambiguous mapping: POST /api/v1/billing/deposits/{id}/refund existed in both BillingController (new validated BillingService.refundDeposit) and RcmController (old RcmService stub). Removed duplicate from RcmController; rebuilt jar (incremental).
- Local S3 silo started on port 9000 for local API boot verification; hosted deploy network still being retried.

### Update 2027-01-01 00:55 +08:00 - RPT-021 code/report drafted; deploy retries running
- Duplicate refund endpoint fixed; backend incremental build 4m04s success; local boot reached Tomcat (Kafka/Redis absent locally expected).
- RPT-021 report and tracker section 21 drafted; API image/deploy and web deploy retry loops running against flaky Cloudflare upload endpoints.

### Update 2027-01-01 01:20 +08:00 - RPT-021 code committed; final deploy attempts running
- Code + RPT-021 report + tracker section 21 committed and pushed: `6cc1f9a1`.
- Local verification: backend build green, 404 migrations to v447, A2 20/20 tests, UI 96/96 + i18n 42/42, auth 3/3, web tsc 0, web full 686/688 (2 build-contention timeouts, targeted 5/5), local boot reached Tomcat (Kafka/Redis absent locally expected).
- Hosted final deploy still blocked by Cloudflare upload/registry network failures; final API/web deploy attempts running.

### Final update 2027-01-01 01:30 +08:00 - RPT-021 code complete; hosted deploy blocked by Cloudflare network
- Code commit `6cc1f9a1` pushed to main. Local build/migrations/tests green; hosted final deploy could not complete because Cloudflare registry/API upload endpoints repeatedly failed/hung (failed to copy layer, fetch failed, DNS/connect timeout). Hosted remains on prior API container (V445) / web `008388c9`.
- RPT-021 report + tracker section 21 committed with honest deploy-blocked status; retry commands documented.

### Update 2027-01-01 19:45 +08:00 - RPT-022 residual-gap closure wave launched
- User approved fixing all remaining residual gaps/skipped. Launched 4 parallel agents:
  - A: backend patient Aadhaar read masking + kiosk UPI payment + kiosk phone-OTP challenge/verify contract (V448).
  - B: backend department/location scope enforcement across scheduling/encounter/lab/radiology/ipd/admissionrcm/insurance/pharmacy + RLS scaffold/enforcement (V449).
  - C: backend print/statutory/consent runtime translation wiring via contenti18n + frontend i18n coverage expansion (V450).
  - D: frontend legacy workspace retrofit (patients list, worklists, handoffs, approvals, master-data, hr, finance, procurement, inventory/search engines, role-cockpits, audit) loading/error/status/empty states.
- Final API/web deploy attempts for RPT-021 code running in parallel (network recovered check).

### Update 2027-01-01 20:10 +08:00 - RPT-022 agents A/C/D complete; B code present (agent network error); integration/build started
- A: patient Aadhaar read masking + kiosk UPI + kiosk OTP contract (V448), targeted tests pass.
- C: contenti18n runtime translations wired into print/consent/statutory + V450 254 phrases/508 hi-ta translations; frontend hi/ta coverage 32.8% -> 39.6%; targeted tests pass.
- D: 12 legacy workspaces UX retrofit; 44 targeted tests pass.
- B agent errored on network but left scope/RLS edits + V449 + TenantAwareDataSource/TenantContext/TenantContextFilter/TenantRlsConfig; web/ui tsc 0; backend ktlintFormat bootJar running.

### Update 2027-01-01 23:35 +08:00 - RPT-022 build/tests/migrations green; deploy/build running
- Backend ktlintFormat bootJar BUILD SUCCESSFUL (9m31s).
- Fresh local Postgres: 407 migrations applied to v450 successfully (includes V448 kiosk/Aadhaar, V449 RLS/scope, V450 content translations).
- Full apps/web vitest: 203 files, 694/694 PASS.
- API docker build + deploy retry loop and web build/deploy running.

### Update 2027-01-02 00:40 +08:00 - GitHub Actions Cloudflare deploy workflow created; RPT-022 code committed
- Local Cloudflare uploads kept failing/hanging; added workflow `.github/workflows/deploy-cloudflare.yml` (workflow_dispatch) with CLOUDFLARE_API_TOKEN repo secret; builds backend bootJar + API image + wrangler deploy, and web OpenNext build + wrangler deploy on GitHub runners.
- RPT-022 code committed/pushed `bf878f4f`; cancelled RPT-021-only run and started run `53166804754` on bf878f4f; waiting for deploy result.

### Update 2027-01-02 00:45 +08:00 - GitHub Actions deploy: API succeeded, web fixed workflow rerun
- Run 53166804754: API build+deploy SUCCESS (bootJar 2m42s, image build 38s, wrangler deploy 3m38s). Web job failed at shared package build because design-system was not built before ui.
- Updated deploy-cloudflare.yml to build packages/design-system first; committed ac04511f; triggered run 53167896461.

### Update 2027-01-02 01:00 +08:00 - GitHub Actions deploy SUCCESS (API + Web)
- Run 53167896461 success: API Worker `59261136-2290-4291-b228-e1f1585547d3`; Web Worker `5f88ef6a-3450-4633-a393-990ddf388dbf`.
- Hosted reset + new-seat check running; then core-flow/concurrency/departments/UI/audits.

### Update 2027-01-02 01:10 +08:00 - V446 demo seat status fix; redeploy triggered
- Local API diagnostic: V446 users seeded status 'active' lowercase; UserStatus enum expects 'ACTIVE' -> login 500. Fixed V446 source + added V451 repair migration; committed 424e32fe; triggered workflow run 53170344575.
- Hosted core flows 29/29 + concurrency 7/7 passed on deployed API 59261136 (RLS/scope did not break core flows).

### Update 2027-01-02 01:45 +08:00 - Final deploy + hosted verification pass
- API Worker `ac3802a6-2e52-4c92-be3e-a036c5bd7653`; Web Worker `02074d04-0687-4807-9a37-c1d501e21127` (GitHub Actions run 53170344575; V451 fixes new demo seats).
- Hosted reset clean; new seats (frontdesk/emergency/quality.head/dietitian) login 200.
- Department E2E 156/156 PASS (70 demo seats + doctor-opd + redirects); core-flow E2E 29/29 PASS; concurrency 7/7 PASS; axe 0; usability 0 (clean run pending UI).
- UI sweep/axe/usability final clean rerun running.

### Final update 2027-01-02 02:00 +08:00 - RPT-022 complete and hosted-verified
- Final deploy: API `ac3802a6-2e52-4c92-be3e-a036c5bd7653`, Web `02074d04-0687-4807-9a37-c1d501e21127` (GitHub Actions run 53170344575 success; code `bf878f4f` + fix `424e32fe`).
- Hosted verification: reset V001-V451 clean; 70 demo seats login 200; department E2E 156/156; core-flow 29/29; concurrency 7/7; UI 145/145; axe 0; usability 0; wave12 E2E 102/102.
- Local: backend bootJar green (9m31s), 408 migrations to v451, web 694/694, ui i18n 53/53, tsc 0.
- Report RPT-022 + tracker section 22 updated; docs committed/pushed. External closure held; not Apollo-ready.
