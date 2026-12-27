# Squamed 2.0 - India 2027 Wave 21 Residual UX, Accessibility, PWA & Translation Fixes Report

**Report ID:** RPT-019  
**Completed:** 2026-12-27 17:58 +08:00 (`2026-12-27T17:58:00+08:00`)  
**Hosted:** https://squamed-2.opraiz.com  
**API Worker:** `6ee57769-42a6-4772-a2d1-c9b5ed70a65f`  
**Web Worker:** `adc75e61-e40d-46fc-bf2d-69cc9407de3e`  
**Code Commit:** `e01337bd` (pushed to `main` with this report)  
**Migrations applied:** V001-V441 (398 Flyway migrations; hosted reset clean/probe-free)  
**Approval:** User requested fixing residual gaps and skipped items end-to-end; external closure remains HELD for later reminder.

## 1. Executive summary

Closed the buildable residual gaps from RPT-018 with 8 parallel agents plus central wiring:

1. **App shell retrofit (shell-wide)** - SkipLink + `main#main-content`, preferences popover with accessibility toolbar and language switcher, collapsible grouped navigation, global hotkeys (`?`, `g d`, `g p`, `g w`, `g a`), patient context carry hydration/persistence.
2. **Shared UI accessibility** - Field id/aria-describedby/aria-invalid, Checkbox/Radio id + focus handler preservation, Modal/Drawer focus trap/initial focus/restore, StatusIndicator live region, Table scope/caption, DataGrid aria-sort/caption, Tooltip aria-describedby; new tests.
3. **Journey page UX retrofit** - 10 wave-17 journey workspaces now use EntityPicker for patient/doctor/staff, payer scheme select, patient context banner, humanized StatusBadge, empty states, disabled submit guards; tests updated.
4. **Wave 21 translation content (V441)** - schema `contenti18n` with phrases, translations, locale packs, reviews, glossary, exports; 45 seeded phrases; 12 phrases translated across 13 locales (en, hi, ta, mr, bn, te, kn, ml, gu, pa, or, as, ur) with English fallback; backend package `/api/v1/content-i18n` (incl. `/bundle/{localeCode}`, `/summary`, events); frontend `/content-i18n` hub; nav/roles/cockpit wired; E2E checks.
5. **Mobile PWA offline/install/push retrofit** - manifest (standalone, start `/mobile-app`, shortcuts), `sw.js` v2 (network-first navigation, cache-first static with refresh, offline fallback, push/notificationclick), install prompt capture, offline banner, push registration, language picker.
6. **Hosted axe + usability audits** - new read-only scripts `scripts/audit-ui-a11y.mjs` and `scripts/audit-ui-usability.mjs`; all reported violations fixed.
7. **Legacy patient picker retrofit** - 13 legacy page folders converted raw Patient ID inputs to searchable EntityPicker patients, preserving payloads and human-readable labels.
8. **Verification hardening** - UI sweep waits for expected text (hydration timing); picker test helper scopes options to the picker's own listbox.

**Honest status:** all buildable residual items addressed and hosted-verified. External closure (Apollo SOP/clinical/UAT, live credentials/certification, India hosting/DR, VAPT/DPDP audit, migration/dual-run, training/hypercare) remains HELD and blocked. Not Apollo-ready.

## 2. Residual gaps fixed

| RPT-018 residual | Resolution |
|---|---|
| Legacy pages not using grouped nav, language switcher, accessibility toolbar | Shell-wide delivery: SkipLink, GroupedNavPanel, ShellPreferences (AccessibilityToolbar + LanguageSwitcher), ShellHotkeys, patient context carry on every app page |
| Raw UUID inputs / status labels on journey pages | 10 journey workspaces + EdBoard use EntityPicker/StatusBadge/patient banner/empty states; 13 legacy folders patient pickers |
| No formal axe/usability audit | Scripts created and run; axe 0 violations, usability 0 findings; contrast, touch targets, raw enum/UUID issues fixed |
| Full clinical translation content missing | V441 `contenti18n` schema + seeded 45 phrases / 13 locales + API bundle + `/content-i18n` hub |
| Mobile PWA offline/install/push incomplete | Manifest, SW v2, install prompt, offline banner, push registration, language picker |
| Formal accessibility of shared UI components | packages/ui primitives fixed with tests (22 files, 93 tests) |

## 3. Verification evidence

| Check | Result |
|---|---|
| Backend `ktlintFormat` + `compileKotlin` + `bootJar` | **BUILD SUCCESSFUL** |
| Local fresh-DB migrations | **398 migrations applied to v441** |
| packages/ui `tsc --noEmit` | **exit 0** |
| packages/ui vitest | **93/93 PASS** (22 files) |
| apps/web `tsc --noEmit` | **exit 0** |
| apps/web vitest full suite | **646/646 PASS** (196 files) |
| Hosted wave 12/13 E2E (`verify-india-2027-wave12.mjs`) | **102/102 PASS** (includes content-i18n create/status/bundle) |
| Hosted targeted UI (`verify-india-2027-ui.mjs`) | **136/136 PASS** - all wave 1-21 pages/tabs, zero failed API/page/console errors |
| Hosted axe WCAG 2 A/AA audit (`audit-ui-a11y.mjs`) | **12 routes, 0 rule hits, 0 node hits** |
| Hosted usability audit (`audit-ui-usability.mjs`) | **24 loads (12 routes x desktop/mobile), 0 findings**: unnamed inputs 0, raw UUID 0, raw UPPER_SNAKE enums 0, horizontal overflow 0, mobile touch targets <36px 0 (was 179) |
| Hosted reset | V001-V441 clean, demo ready (admin + demo doctor login, 3 hospitals) |
| Final clean hosted state | 100 patients first page, 0 probes, 12 dialysis, 8 oncology, 265 visits, 28 payers, 121 packages, 100 drugs, 100 charges, 200 worklists |
| Permission scoping | viewer denied ux-ops/rules-engine writes; content-i18n write gated |

## 4. Fixes during delivery

1. Contrast: warning theme `--sq-warning` `#f57c00` -> `#b45309`; worklists active count badge; mobile-app header opacity removed; mobile-app online pill solid `#065f5b`; dashboard stacked-bar percentage labels `--sq-fg`.
2. Raw enum labels: dashboard role subtitle, quality status badge, benchmark metric headings, forecast keys, user-menu role badge humanized.
3. Touch targets: mobile CSS min 36px for app shell/portal buttons, links, role=button; inline-flex for nav/header anchors.
4. Raw UUIDs: EdBoard doctor/nurse pickers (fallback inputs when no apiFetch), status humanized, no UUID prefix display; legacy patient pickers.
5. Build/i18n: shell files use `t()` for JSX text/aria/title; removed unused TS vars.
6. Test hardening: picker helper scoped to controlled listbox; user-menu expectation updated to humanized role; UI sweep `waitForFunction` for route/tab expected text.
7. Earlier wave 16-20 fixes retained: nullable RadFlow IDs, duplicate role code in E2E, etc.

## 5. Residual gaps / external closure (HELD for later reminder)

- **External closure still held:** Apollo SOP/clinical sign-off/UAT, live credentials/certification (ABDM/NHCX/PM-JAY/TPA/GST-IRP/DLT/WhatsApp/payment/LIS/PACS/RIS/ERP/devices/eSign/video/eSanjeevani), India-region hosting/DR, independent VAPT/DPDP audit, Apollo migration/dual-run, training/hypercare/reference site.
- **Native mobile binaries:** no Android/iOS toolchain or signing in this environment; installable offline PWA shell delivered instead.
- **Legacy hub retrofit depth:** shell-wide nav/a11y/language/hotkeys/patient carry adopted everywhere and patient ID inputs converted in 13 legacy folders + journey flows; not every legacy hub table/form migrated to ServerDataTable/SmartForm.
- **Translation content depth:** seeded pack is 45 phrases / 13 locales with 12 translated each + English fallback; expanding full clinical dictionary continues through V441 APIs.
- **Engine execution depth:** engines deterministic/local with guarded HTTP hooks; live external execution requires held credentials/certification.
- **Not Apollo-ready.**

## 6. Artifacts

- Progress log: `docs/planning/2027-india-hospital-progress-log-2026-12-26.md`
- Prior reports: RPT-007..RPT-018 under `docs/planning/`
- Audit scripts: `scripts/audit-ui-a11y.mjs`, `scripts/audit-ui-usability.mjs`
- Verification: `scripts/verify-india-2027-wave12.mjs`, `scripts/verify-india-2027-ui.mjs`
- Migration: `backend/squamed-core/src/main/resources/db/migration/V441__clinical_print_consent_translation_content.sql`
- Backend package: `backend/squamed-core/src/main/kotlin/com/squamed/core/contenti18n/`
- Frontend: `apps/web/src/app/(app)/content-i18n/`, shell components under `apps/web/src/components/shell/`, UX kit under `apps/web/src/components/ux/`, PWA `apps/web/public/sw.js` + `manifest.webmanifest`
- Shared UI a11y: `packages/ui/src/primitives/`
