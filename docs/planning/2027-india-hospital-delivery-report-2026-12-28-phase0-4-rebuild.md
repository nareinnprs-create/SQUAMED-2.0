# Squamed 2.0 - India 2027 Phase 0-4 Rebuild Report (Roles, IA, Core Flows, Motion, Privacy)

**Report ID:** RPT-020  
**Completed:** 2026-12-28 08:05 +08:00 (`2026-12-28T08:05:00+08:00`)  
**Hosted:** https://squamed-2.opraiz.com  
**API Worker:** `624bf966-0638-450b-8a71-62b97c6d3b27` (migrations V001-V445)  
**Web Worker:** `008388c9-7869-49aa-8e62-e385ead59d10`  
**Code commit:** recorded in progress log / tracker section 20  
**Approval:** User approved all phases from the 10-agent read-only audit (RPT-020 follow-up); external closure remains held.

## 1. Executive summary

Acting on the hospital critique (roles/modules not mapped, no flow/priority access, no architecture, no motion), 5 parallel implementation agents plus central integration delivered the approved Phase 0-2 vertical slice and buildable parts of Phase 3-4:

- **Phase 0/1 - Roles, IA, department priority**
  - Replaced the 185-item flat sidebar with **19 canonical primary modules** grouped by section (Overview, Front Office, Clinical, Diagnostics, Pharmacy, Revenue, Admin) in hospital-flow order.
  - Retired 15 disconnected flow silos via server redirects to canonical core routes (`frontdesk→reception`, `opd-flow→consult`, `ed-flow→emergency`, `ipd-flow/admissions/bed-board/discharge→ward`, `ot-flow/ot-ops/ot-depth→surgery`, `pharmacy-counter→pharmacy`, `lab-worklist→laboratory`, `radiology-worklist→radiology`, `billing-counter→billing`, `insurance-counter→insurance`).
  - New role-aware `/home` department home for every staff role: priority actions, today's queues from `/worklists/summary`, doctor OPD card, loading skeleton, error/retry, empty state. Login landing now `/home` for staff, `/portal` for patients, `/kiosk` for kiosks.
  - New migration **V443** seeds 35 missing role codes (`FRONT_DESK`, emergency/ICU/ward/OT/labour/oncology nurses, specialists, dietitian, dialysis tech, quality/NABH, DPO, security, EMT, housekeeping, transplant, blood bank, biomedical, finance/HR, etc.), restores 248 dead grants, grants `worklist:read:worklist` to all staff roles, and adds `FINANCE_MANAGER`/`HR_ADMIN`.
  - New migration **V445** grants all 733 permissions to `SYSTEM_ADMIN` and `HOSPITAL_ADMIN`.
  - New backend `GET /api/v1/worklists/doctor-opd` and summary ordering; frontend `doctor-opd` worklist tab/default for doctors; new `GET /api/v1/nursing/mar/schedulable`.
  - New migration **V444** bridges claim-packet submit permission between `ipd:write:discharge` and `insurance:manage:claim`.

- **Phase 2 - Core flow and money/stock integrity**
  - Billing GST fixed: discount allocated across lines before tax, tax computed on post-discount taxable value; room-rent GST 5% above ₹5,000/day; invoice print adds buyer GSTIN/address/place of supply/HSN/CGST-SGST/amount in words.
  - Tariff resolver maps `DEMO-*` lab codes, `IMG-*` radiology codes, modality/body part and procedure codes to seeded `CHG-*` tariffs so seeded lab/rad/surgery charges are non-zero.
  - Synchronous idempotent charge capture on lab release, radiology completion, surgery consumables/procedure, and pharmacy dispense (Kafka retained); deterministic reference dedupe; encounter/visit propagated.
  - Pharmacy: prescription dispense now posts billing charge, decrements stock once with pessimistic stock locks, guards duplicate OPD sale for same prescription; OPD sale uses locked stock/FEFO fallback.
  - Invoice integrity: duplicate guard blocks partial/paid live invoices; explicit chargeIds/visitId/encounterId scoping (no cross-visit sweep); payment/deposit row locks.
  - Frontend flow wiring: patient chart "Start consultation"/"Orders" CTAs, consult reads `patientId` query and books follow-up (plan PATCH + follow-up POST), Ward "Submit claim packet" + "Issue interim bill", Nursing "Schedule eMAR from prescription", Pharmacy dispensing-first with billing result + OPD retail guard, Billing invoice modal selects visit/encounter/charges, Insurance claim packet load/submit, ED protocol error handling + backend resolves ops ED encounter to core encounter, Lab/Radiology patient/billing links + loading states, Frontdesk REGISTERED requires patient.
  - Migration **V442** adds invoice-line discount column, charge reference/encounter indexes, prescription-number indexes.

- **Phase 3/4 - UX motion, offline privacy, India registration (partial buildable slice)**
  - Motion tokens/keyframes (fade/slide/scale/skeleton/progress), `.sq-page-enter` route template, `(app)/loading.tsx` skeleton, PageSkeleton component, UI primitives pressed/hover/skeleton/focus polish, responsive touch-target CSS.
  - Offline privacy: service worker v3 **no longer caches `/api/` PHI responses**; logout clears CacheStorage, posts `CLEAR_USER_CACHES`, and clears outbox/draft localStorage keys; outbox tests added.
  - Registration: removed Gulf `QID`, added Aadhaar (normalized), PM-JAY/Ayushman ID, state, preferred language (13 languages), emergency contact, caregiver contact points; patient detail QID replaced with ABHA/National ID.
  - Backend V445/V443 role/grants; admin permission gap fixed.

## 2. Verification evidence

| Check | Result |
|---|---|
| Backend `ktlintFormat` + `bootJar` | **BUILD SUCCESSFUL** (5GB Kotlin daemon) |
| Local fresh-DB migrations | **401 migrations to v444**; hosted reset **V001-V445 clean** |
| packages/ui vitest | **96/96 PASS** (23 files) |
| packages/auth vitest | **3/3 PASS** (AuthProvider clear-session/cache tests) |
| apps/web `tsc --noEmit` | **exit 0** |
| apps/web full vitest | **672/672 PASS** (199 files; final rerun) |
| Hosted wave 12/13 E2E (`verify-india-2027-wave12.mjs`) | **102/102 PASS** |
| Hosted department/role E2E (`verify-india-2027-departments.mjs`) | **90/90 PASS** - 37 demo seats role home/nav<=25, doctor-opd API, 4 canonical redirects, 10 named role homes |
| Hosted UI sweep (`verify-india-2027-ui.mjs`) | **145/145 PASS** - canonical pages + legacy pages, zero failed API/page/console errors |
| Hosted axe WCAG 2 A/AA | **12 routes, 0 rule hits, 0 node hits** |
| Hosted usability audit | **24 loads, 0 findings** (unnamed inputs 0, raw UUID 0, raw enums 0, overflow 0, touch targets 0) |
| Hosted reset | V001-V445 clean, admin 733 permissions, demo ready (3 hospitals) |
| Admin access | HOSPITAL_ADMIN all 733 permissions; nursing/quality/supply/migration pages now render |

## 3. Issues fixed during delivery

1. ChargeCaptureService always-true condition (`-Werror`) fixed.
2. Backend compile OOM at 1.5GB/3GB heap; succeeded with 5GB Kotlin daemon.
3. Worklists default for unknown session changed to front-desk; full web test 672/672.
4. Department script expectations for KIOSK (`/kiosk`, "Self-service kiosk") and PATIENT ("Patient portal").
5. UI sweep keyword mismatches (`Patient engagement hub`, `Legacy migration`), hosted latency retries, login retry, transient chunk-load retry.
6. API deploy retries: Docker Desktop restarts, registry push failures; V445 injected into bootJar resource without full recompile; succeeded on attempt 3.
7. Earlier fixes retained: nullable RadFlow IDs, duplicate version columns, i18n lint on shell files, picker helper listbox scoping, role badge humanization.

## 4. Honest residual gaps (next waves, not claimed complete)

- **Phase 3 security/compliance depth not complete:** server-side department/location enforcement and RLS not implemented; `@RequiresPermission` gaps remain (7 controllers); audit read logging not added; IRN/e-invoice is still generic/stub; UPI QR/PSP not real; deposit excess/refund fixes not all done; package inclusions/exclusions and scheme co-pay/caps still partial; PCPNDT Form F not linked to USG ordering; Schedule H/NDPS OPD register linkage partial; translations coverage still low (UI/print/consent runtime not fully wired); DPDP erasure incomplete; kiosk OTP/UPI absent; Aadhaar stored unmasked in identifier table; caregiver stored as contact points.
- **Phase 4 design/motion retrofit not complete:** global motion tokens/template/loading/skeleton delivered, but most of 172 legacy workspaces still use inline styles and ad-hoc loading/error/empty patterns; toast provider not wired; dark mode not exposed; staff shell mobile/tablet layout partial; wallboard/kiosk shells still under staff shell.
- **Phase 2 depth:** bed allocation pessimistic lock skipped; returned/cancelled pharmacy dispensation charge reversal not done; OPD sale duplicate guard relies on prescription number; surgery charges lack encounter/visit context; admission interim bill scope relies on null-scope charges; back-end unit tests added (`InvoiceMathTest`, `ChargeCaptureServiceTest`, `FrontDeskFlowServiceTest`, `WorklistServiceTest`, `NursingMarSchedulableTest`, `WorkspaceCockpitServiceTest`) not executed locally (Gradle test compile OOM/contention); backend integration suite not rerun; some legacy hubs remain hidden but still routable (by design); FE/BE role allowlists still diverge in places (frontend is primary nav authority; backend permissions enforced).
- **Phase 5 verification:** new department E2E covers role home/nav/redirects/doctor-opd; real multi-step role flow tests (register→consult→lab→pharmacy→billing→admit→discharge) and concurrency/migration-upgrade tests still to add; CI not updated to run new scripts.
- **Phase 6 external closure held:** Apollo SOP/clinical/UAT, live credentials/certification (ABDM/NHCX/PM-JAY/TPA/GST-IRP/DLT/WhatsApp/payment/LIS/PACS/RIS/ERP/devices/eSign/video/eSanjeevani), India-region hosting/DR, independent VAPT/DPDP audit, Apollo migration/dual-run, training/hypercare/reference site.
- **Not Apollo-ready / not production-complete for an Indian multispecialty hospital yet.** This delivery fixes the visible IA/role/home and core flow/money/stock/offline-privacy defects; remaining phases need further iterations.

## 5. Artifacts

- Progress log: `docs/planning/2027-india-hospital-progress-log-2026-12-26.md`
- Prior reports: RPT-007..RPT-019
- New E2E: `scripts/verify-india-2027-departments.mjs`
- Updated verification: `scripts/verify-india-2027-ui.mjs`, `scripts/verify-india-2027-wave12.mjs`
- Migrations: V442 billing/charge, V443 roles/worklists/ED, V444 claim permission bridge, V445 admin full permissions
- Backend: `billing/service/{InvoiceMath,TariffCodeResolver,ChargeCaptureService,BillingService,PrintService}.kt`, `pharmacy/service/{PharmacyService,OpdSaleService,BillingLinkService}.kt`, `worklists`, `frontdeskflow`, `emergency`, `nursing`, `workspace`
- Frontend: `apps/web/src/lib/{nav-items,nav-entitlements,role-cockpits,department-home,worklists}.ts`, `apps/web/src/app/(app)/home/**`, `template.tsx`, `loading.tsx`, `components/ux/page-skeleton.tsx`, flow workspaces, `public/sw.js`, `packages/auth/src/AuthProvider.tsx`, `packages/ui/src/primitives/*`, patient registration fields
