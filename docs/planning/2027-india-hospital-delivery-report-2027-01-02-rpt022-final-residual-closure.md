# Squamed 2.0 - India 2027 RPT-022 Final Residual-Gap Closure Report

**Report ID:** RPT-022  
**Completed:** 2027-01-02 00:45 +08:00 (`2027-01-02T00:45:00+08:00`)  
**Hosted:** https://squamed-2.opraiz.com  
**API Worker:** `ac3802a6-2e52-4c92-be3e-a036c5bd7653`  
**Web Worker:** `02074d04-0687-4807-9a37-c1d501e21127`  
**Deploy:** GitHub Actions workflow `deploy-cloudflare.yml` run `53170344575` (success)  
**Code commit:** `bf878f4f` + demo-seat fix `424e32fe` + deploy workflow `ac04511f` (pushed to `main`)  
**Migrations:** V001-V451 (408 migrations locally; V448 Aadhaar/kiosk, V449 RLS/scope, V450 content translations, V451 demo-seat status fix)  
**Approval:** User approved fixing all remaining residual gaps/skipped; external closure remains held.

## 1. Executive summary

Closed the remaining buildable RPT-021 residual gaps with 4 parallel agents plus central integration and a GitHub Actions Cloudflare deployment path (local large uploads to Cloudflare had been failing):

- **Aadhaar read masking (Agent A)**
  - `PatientIdentifierDto`, `PatientDetailDto` and `PatientCardService` mask `AADHAAR` identifier values to `XXXX-XXXX-1234`; legacy `idNumber` masked when Aadhaar; registration/write inputs and full-value lookup/search unchanged. Tests added.

- **Kiosk UPI + phone OTP (Agent A, V448)**
  - Kiosk payment accepts `CASH | CARD | UPI` (amount > 0); UPI returns payment id/reference/status + UPI intent (sandbox VPA via `UpiIntentBuilder`).
  - New `POST /api/v1/kiosk/otp/request` and `POST /api/v1/kiosk/otp/verify`: 6-digit OTP, salted SHA-256 hash, 5-min expiry, max 5 attempts, single-use challenge, 10-min verification token bound to hospital+patient; `KioskOtpGate` enforces on check-in/lookup when `squamed.kiosk.otp.required=true` (demo default false; demo OTP exposed only when `expose-demo-otp=true`). New `kiosk.otp_challenge` table + payment receipt columns.

- **Broader department/location scope + RLS (Agent B, V449)**
  - `DepartmentScopeService` explicit-scope helpers; scope guards/filters applied across scheduling/appointments/slots/templates/waitlist, encounter/consult/orders/prescriptions/referrals/follow-up, laboratory/radiology orders/worklists/MWL, IPD admissions/transfers/discharge/checklist/bed board/ward stock, insurance preauth/claims, pharmacy stock/dispense/indent/ledger/alerts; admin and legacy unscoped users bypass; null department/location allowed.
  - **RLS enforced:** `TenantContext`, `TenantContextFilter`, `TenantAwareDataSource`, `TenantRlsConfig` set per-connection `app.hospital_id` / `app.bypass_rls`; V449 enables + forces RLS on `patient.patient_record`, `clinical.encounter`, `billing.invoice`, `billing.payment` (via invoice), `pharmacy.dispensation`, `ipd.admission` with policies allowing absent setting/background/migrations/platform admin. Verified on temp Postgres 16 with non-superuser role; scope tests 11/11 pass.

- **Runtime print/statutory/consent translations + i18n coverage (Agent C, V450)**
  - `ContentI18nService.translate(hospitalId, locale, phraseKey, sourceText)` with phrase-key/source/base-locale/English fallback + `requestLocale()` from explicit locale/query/Accept-Language.
  - Wired into invoice/thermal/receipt/statement print (`PrintService`), consent titles/print fields (`ConsentService`), and statutory outputs (MLC intimation, birth/death certificates, Form F/Form III, municipal reports, AERB, NDPS, IDSP, BMW, inspection evidence).
  - **V450** seeds 254 phrases + 508 published hi/ta translations.
  - Frontend i18n: added hi/ta translations for 167 high-frequency keys + shared core labels across 10 extra locales; hi/ta coverage 32.8% -> 39.6% (980/2477 distinct `t()` keys); i18n tests 53/53 pass.

- **Legacy workspace UX retrofit (Agent D)**
  - Retrofitted patients list, worklists loading, handoffs, approvals, master-data, HR (+ subpanels), finance, procurement (+ subpanels), inventory-engine, search-engine, role-cockpits and audit with loading skeletons, surfaced errors + Retry, humanized statuses/enums, clearer empty states and disabled submits; 44 targeted tests pass, tsc 0.

- **GitHub Actions Cloudflare deploy path**
  - `.github/workflows/deploy-cloudflare.yml` (workflow_dispatch) builds backend bootJar + API image and runs wrangler deploy for API, and builds packages/ui + packages/auth + OpenNext web and deploys web; CLOUDFLARE_API_TOKEN stored as repo secret. Local Docker/worker uploads to Cloudflare had repeatedly failed/hung; GitHub runner deployment used instead.

## 2. Verification evidence

| Check | Result |
|---|---|
| Backend `ktlintFormat` + `bootJar` | **BUILD SUCCESSFUL** (9m31s) |
| Fresh local Postgres migrations | **408 migrations applied to v451** |
| Backend targeted tests | A: patient/kiosk tests pass; B: DepartmentScopeServiceTest 11/11 pass; C: print/consent/statutory/contenti18n tests pass (final ConsentService cosmetic refactor ktlint-validated; re-run blocked by memory contention) |
| packages/ui i18n tests | **53/53 PASS** |
| apps/web `tsc` | **exit 0** |
| apps/web full vitest | **203 files, 694/694 PASS** |
| Local API boot | Tomcat start reached; no Spring bean/mapping errors (local Kafka/Redis absent expected) |
| GitHub Actions deploy | run `53170344575` **SUCCESS** (API + Web) |
| Hosted reset | V001-V451 clean, admin 733 permissions, 3 hospitals, 70 demo seats |
| Hosted department/role E2E | **156/156 PASS** (70 demo seats, doctor-opd, redirects) |
| Hosted core-flow E2E | **29/29 PASS** |
| Hosted concurrency E2E | **7/7 PASS** |
| Hosted UI sweep | **145/145 PASS** |
| Hosted axe WCAG 2 A/AA | **0 violations** (12 routes) |
| Hosted usability audit | **0 findings** (24 loads) |
| Hosted wave12/13 E2E | **102/102 PASS** |

## 3. Fixes during delivery

1. Duplicate `POST /billing/deposits/{id}/refund` mapping found by local boot in RPT-021; removed old RcmController stub (retained in RPT-022 commit).
2. Kiosk OTP demo defaults documented (`expose-demo-otp=true`, `otp.required=false` for demo; production must set false/true).
3. Local Cloudflare deploy blocked by registry layer push / worker upload network failures; added GitHub Actions workflow as deploy path.
4. Gate baseline hash updated for ci.yml hosted verification step; `gate-parity` OK.

## 4. Honest residual gaps / status

- **Hosted deploy/verification for RPT-022:** completed via GitHub Actions run `53170344575`; all hosted scripts/audits green on final deploy (see verification table).
- **Kiosk OTP delivery:** demo OTP contract only; real SMS/notification provider not wired (external credential held); verification token reusable within 10-min TTL for lookup→pay/report flow.
- **RLS:** enforced only for non-superuser DB roles; production app role must be non-superuser; RLS policies cover 6 high-sensitivity tables; other tables rely on service scope checks; some list filters do N+1 lookups; lab/rad orders without encounterId remain unscoped.
- **Translations:** hi/ta coverage 39.6% of distinct keys; remaining legacy keys still English fallback; print/statutory/consent runtime wired for labels/headings; full clinical dictionary expansion continues via content-i18n.
- **Legacy workspaces:** 12 additional high-traffic workspaces retrofitted; remaining long-tail legacy hubs still use inline styles/ad-hoc patterns.
- **External closure HELD:** Apollo SOP/clinical/UAT, live credentials/certification (ABDM/NHCX/PM-JAY/TPA/GST-IRP/DLT/WhatsApp/payment/LIS/PACS/RIS/ERP/devices/eSign/video/eSanjeevani), India-region hosting/DR, independent VAPT/DPDP audit, migration/dual-run, training/hypercare/reference site.
- **Not Apollo-ready / not production-complete for an Indian multispecialty hospital yet.**

## 5. Artifacts

- Progress log: `docs/planning/2027-india-hospital-progress-log-2026-12-26.md`
- Prior reports: RPT-007..RPT-021
- Migrations: `V448__patient_aadhaar_mask_kiosk_upi_otp.sql`, `V449__rls_and_scope_guards.sql`, `V450__content_i18n_print_statutory_seed.sql`
- Backend: `patient/api/PatientDtos.kt`, `kiosk/**` (OTP/UPI), `common/tenant/**`, `identity/service/DepartmentScopeService.kt`, scope guards across scheduling/encounter/lab/radiology/ipd/admissionrcm/insurance/pharmacy, `contenti18n/service/ContentI18nService.kt`, print/consent/statutory locale wiring
- Frontend: i18n hi/ta + 10 locales, legacy workspace UX retrofit
- Deploy: `.github/workflows/deploy-cloudflare.yml`
- Verification scripts: `verify-india-2027-departments.mjs`, `verify-india-2027-core-flows.mjs`, `verify-india-2027-concurrency.mjs`, `verify-india-2027-ui.mjs`, `audit-ui-a11y.mjs`, `audit-ui-usability.mjs`

