# Squamed 2.0 - India 2027 RPT-021 Residual-Gap Closure Report

**Report ID:** RPT-021  
**Completed:** 2027-01-01 00:50 +08:00 (`2027-01-01T00:50:00+08:00`)  
**Hosted:** https://squamed-2.opraiz.com  
**API Worker:** pending final deploy (prior deployed worker `ffbc93c3-eafc-4bc8-8065-7e60da392fa8`; container update pending)  
**Web Worker:** pending final deploy (prior deployed `008388c9-7869-49aa-8e62-e385ead59d10`)  
**Migrations:** V446, V447 added (hosted pending container update; local fresh DB 404 migrations to v447)  
**Code commit:** `6cc1f9a1` (pushed to `main`)  
**Approval:** User approved continuing all residual gaps with maximum agents; external closure remains held.

## 1. Executive summary

Six parallel agents plus central integration closed the buildable RPT-020 residual gaps:

- **Backend security/audit/scope/demo seats (Agent A1)**
  - Added permission coverage/authenticated guards on previously open controllers (command centre, workspace cockpit, device/profile/identity self-service, entitlement brand, hospital-config logo/ brand; public login/refresh/health/OAuth/interop echo kept open).
  - Sensitive read audit: GET/HEAD reads of patient/clinical/financial paths now logged with actor/hospital/path/entity id (`SensitiveReadAudit`, `AuditAspect`).
  - Server-side department/location scope: `DepartmentScopeService` reads active `user_role` validity/department/scope; handoff accept/reject/complete target-department guard; satellite stock list/transfer/dispense/return location guard; admins bypass; unscoped demo users retain legacy access.
  - Backend role allowlists aligned to canonical frontend modules + `home`; all V443-seeded roles mapped; `settings` removed from non-admin; dead `announcements` removed.
  - **V446** adds 15 new department demo seats (frontdesk, emergency physician/nurse, ICU physician/nurse, ward nurse, OT nurse, paediatrician, obstetrician, neonatologist, oncologist, nephrologist, dietitian, dialysis tech, quality head) with password `Demo@12345`; `seed-demo-users.ps1`, `demo-logins.ts` and `docs/demo-accounts.json` updated to 70 seats.

- **Backend billing/statutory/compliance depth (Agent A2)**
  - Deposits/refunds: partial deposit application capped at invoice due with remaining balance preserved; new validated `POST /api/v1/billing/deposits/{id}/refund` with refund tracking; duplicate old RcmController endpoint removed after local boot caught ambiguous mapping.
  - Package billing: `PackageBillingRules` classifies included/excluded/deviation charges; invoice nets included to zero, skips excluded, blocks unapproved deviations; package selection rejects overlap.
  - Scheme/TPA rules: co-pay/deductible/sub-limit/room-rent cap fields + `SchemeSettlementCalculator`; claim assembly computes payable/patient share; settlement capped to payable.
  - Pharmacy returns: linked charge reverse/credit note on dispensation/OPD sale returns; stock restock retained.
  - Surgery charges carry admission/encounter/visit context via `SurgeryChargeContextResolver`.
  - Bed allocation pessimistic lock + interim bill scoped to admission-linked charges (`InterimBillScope`).
  - OPD prescription guard by number and id (`opd_sale.prescription_id`).
  - UPI intent builder with configurable VPA/sandbox fallback; E-invoice payload expanded to GST schema with signing hook; PCPNDT Form F USG link/enforcement; Schedule H/NDPS OPD register rows + second authorizer; DPDP erasure clears identifiers/addresses/contact points/ABHA links; Aadhaar mask helper.
  - **V447** additive columns/indexes + `pharmacy.schedule_h_register`.

- **Frontend shell/UX/design (Agent C)**
  - ToastProvider wired in app layout; Clinical/Enterprise/Dark theme switcher in ShellPreferences.
  - Responsive staff shell: <=1024px off-canvas sidebar drawer with backdrop/Escape, wrapping topbar/PageHeader, mobile content padding; desktop unchanged.
  - `(app)/error.tsx` error boundary with retry; 16 per-route `loading.tsx` skeletons for core routes.
  - Standalone kiosk/display/wallboard shells (no staff sidebar) with auth/providers retained; Suspense page skeleton.

- **Frontend India translations/kiosk/patient/portal (Agent D)**
  - Hindi/Tamil + 10 extra locale translations for primary nav, department homes, worklists, shell actions, kiosk, patient fields, portal statuses.
  - Kiosk payment selector Cash/Card/UPI with explicit unavailable notice (backend kiosk contract has no payment mode), step labels, privacy copy, touch targets.
  - Patient detail/overview/card: Aadhaar masked to last 4, caregiver/emergency/language/state display, humanized statuses/ID types, QID removed.
  - Portal: humanized statuses and loading/empty-state polish.

- **Core-flow E2E + concurrency + CI (Agent E)**
  - `scripts/verify-india-2027-core-flows.mjs` — 29 checks on hosted: patient→visit→encounter→lab order collect/receive/result/verify/release→non-zero CHG-LAB-CBC charge with encounter/visit→invoice discount/GST math→payment→paid; pharmacy stock decrement/charge/duplicate prescription guard; GST discount math; frontdesk missing-patient validation; doctor-opd.
  - `scripts/verify-india-2027-concurrency.mjs` — 7 checks on hosted: parallel full payments (one succeeds, one 400 PAYMENT_EXCEEDS_DUE, final due 0) and parallel OPD sales on last stock unit (one 200, one 400 INSUFFICIENT_STOCK, final qty 0).
  - CI hosted-verification steps added (gated `vars.SQUAMED_E2E_ENABLED == 'true'`); gate baseline hash updated; `gate-parity` OK.

- **Frontend core workspace retrofit (Agent F)**
  - 14 core workspaces (dashboard, appointments, reception, consult, orders, laboratory, radiology, pharmacy, billing, insurance, ward, nursing, surgery, emergency) now have initial loading states/skeletons, surfaced errors with retry instead of silent catches, humanized statuses, clearer empty states/disabled submits; supporting panels updated; tests added.

## 2. Verification evidence

| Check | Result |
|---|---|
| Backend `ktlintFormat` + `bootJar` | **BUILD SUCCESSFUL** (13m10s; incremental 4m04s after duplicate mapping fix) |
| Fresh local Postgres migrations | **404 migrations applied to v447** |
| Local API boot | reached Tomcat start; local Kafka/Redis absent expected; no Spring bean/mapping errors after duplicate fix |
| Backend targeted tests (A2) | **20/20 PASS** |
| packages/ui tsc / vitest | **exit 0** / **96/96** (plus i18n 42/42) |
| packages/auth vitest | **3/3 PASS** |
| apps/web tsc | **exit 0** |
| apps/web full vitest | **686/688**; 2 tests timed out only under concurrent backend build CPU contention (finance, insurance); targeted rerun **5/5 PASS** |
| Hosted core-flow E2E (prior deployed API) | **29/29 PASS** |
| Hosted concurrency E2E (prior deployed API) | **7/7 PASS** |
| Hosted deploy | **BLOCKED / RETRYING** — Cloudflare registry/worker upload network failures (Docker layer push `failed to copy`, wrangler upload timeouts/fetch failed); retry loops running |
| Hosted reset/UI/audits after final deploy | pending successful API/web deploy |

## 3. Fixes during delivery

1. Removed duplicate `POST /billing/deposits/{id}/refund` mapping (RcmController old stub) found by local boot; kept validated BillingController/BillingService version.
2. Worklists default for unknown session restored to front-desk (prior test fix retained).
3. CI gate baseline `.gate/BASELINE.sha256` updated for ci.yml hosted step; gate-parity passes.
4. Department script expectations corrected for KIOSK/PATIENT and UI sweep keywords.
5. Cloudflare deployment retries: Docker Desktop restarts, registry layer push retries, worker upload retries.

## 4. Honest residual gaps / status

- **Hosted deployment not yet confirmed for RPT-021 code:** API/web builds succeeded locally, but Cloudflare registry/worker upload repeatedly failed/hung due network connectivity. Hosted remains on prior API container (V445) / prior web build until retries succeed. Local migrations V001-V447 and backend build/compile verified; runtime local boot blocked only by absent Kafka/Redis.
- **Aadhaar masking** helper exists but not wired into patient read DTOs (frontend masks display; backend identifier value still full).
- **Kiosk UPI/OTP:** UPI is UI notice only; backend kiosk payment mode/OTP contract not implemented.
- **Department/location scope** enforced for handoffs and satellite stock; not yet applied to every clinical/financial service; RLS not implemented.
- **Translations:** new phrases added for hi/ta + 10 locales; existing legacy UI translation coverage still partial; print/statutory runtime content translation not wired.
- **Frontend core workspaces** improved; most of ~172 legacy workspaces still use inline styles/ad-hoc loading and remain candidates for deeper design-system retrofit.
- **External closure still HELD:** Apollo SOP/clinical/UAT, live credentials/certification (ABDM/NHCX/PM-JAY/TPA/GST-IRP/DLT/WhatsApp/payment/LIS/PACS/RIS/ERP/devices/eSign/video/eSanjeevani), India-region hosting/DR, independent VAPT/DPDP audit, migration/dual-run, training/hypercare/reference site.
- **Not Apollo-ready / not production-complete for an Indian multispecialty hospital yet.**

## 5. Deploy retry commands (when network recovers)

- API: `docker build -f Dockerfile.api -t squamed-api:latest .` then `npx wrangler deploy -c wrangler.api.jsonc` (requires CLOUDFLARE_API_TOKEN).
- Web: `cd apps/web && npx wrangler deploy` (OpenNext build already present; or run `scripts` build helper).
- After deploy: `node scripts/reset-demo.mjs --timeout 900`, then run departments/core-flows/concurrency/UI/axe/usability scripts.

## 6. Artifacts

- Progress log: `docs/planning/2027-india-hospital-progress-log-2026-12-26.md`
- Prior reports: RPT-007..RPT-020
- New E2E: `scripts/verify-india-2027-core-flows.mjs`, `scripts/verify-india-2027-concurrency.mjs`
- Migrations: `V446__security_audit_scope_and_demo_seats.sql`, `V447__billing_statutory_compliance_depth.sql`
- Backend: security/audit/scope (`identity/service/DepartmentScopeService.kt`, `audit/service/SensitiveReadAudit.kt`), billing/statutory depth (`billing/service/DepositMath.kt`, `PackageBillingRules`, `SchemeSettlementCalculator`, `UpiIntentBuilder`, `PcpndtFormFRules`, etc.)
- Frontend: shell/theme/toast/responsive/loading/error, translations, kiosk, patient display, portal polish, core workspace loading/error/status retrofit
- Verification: `scripts/verify-india-2027-departments.mjs`, `scripts/verify-india-2027-core-flows.mjs`, `scripts/verify-india-2027-concurrency.mjs`, `scripts/verify-india-2027-ui.mjs`


