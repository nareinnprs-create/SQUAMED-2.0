# Squamed 2.0 - India 2027 Wave 15 Depth Closure Delivery Report

**Report ID:** RPT-017  
**Completed:** 2026-12-27 04:10:19 +08:00 (`2026-12-27T04:10:19+08:00`)  
**Hosted:** https://squamed-2.opraiz.com  
**API Worker:** `20516e52-a593-44b1-a45a-79b814d22c73`  
**Web Worker:** `877bf190-de92-4a3b-9f26-cb730756f800`  
**Code Commit:** `474a8e1c` (pushed to `main` with this report)  
**Migrations applied:** V397-V410 (367 Flyway migrations total; hosted reset V001-V410 clean/probe-free)  
**Approval:** All P1/P2 buildable depth items approved 2026-12-27; external closure HELD for later reminder.

## 1. Executive summary

Delivered and hosted-verified the wave 15 buildable depth closure with 14 parallel agents:

1. DICOM Viewer & Image Rendering (V397, `/dicom-viewer`)
2. Live Push UI - WebSocket Subscriptions, Reconnect, Backfill (V398, `/live-push`)
3. No-Code Visual Designer Canvas (V399, `/designer-canvas`)
4. AI Execution Runtime - ASR, RAG Retrieval, Prompt Execution (V400, `/ai-execution`)
5. Operations Runner - Backup/DR/Chaos/Security Tool Execution (V401, `/ops-runner`)
6. ERP, GST/IRP & TDS Filing Adapters (V402, `/erp-adapter`)
7. Provider Ops - WhatsApp/DLT, UPI QR, ABHA OAuth, IVR (V403, `/provider-ops`)
8. Scan, BCMA & Label Printing Operations (V404, `/scan-ops`)
9. Mobile App Shell - PWA Staff/Patient App (V405, `/mobile-app`)
10. Locales Plus & Accessibility Content (V406, `/locales-plus`, added pa/or/as/ur locales)
11. Patient 360 Deep Subpages (V407, `/patients/[id]/[section]`)
12. Deep-Link Department & Specialty Routes (V408, `/specialties/[code]` + 39 redirect aliases)
13. Integration Sandbox Certification Runner (V409, `/sandbox-runner`)
14. Telehealth Video, Telephony & Remote Monitoring (V410, `/telehealth`)

**Honest status:** all approved buildable depth items are delivered and hosted-verified. External closure (Apollo SOP/clinical/UAT, live credentials/certification, India hosting/DR, VAPT/DPDP audit, migration/dual-run, training/hypercare) is held for later reminder and remains blocked. Not Apollo-ready.

## 2. Delivered modules

### 2.1 DICOM Viewer & Image Rendering - V397
- Schema `dicomview`: dicom_series, dicom_instance, window_preset, viewer_annotation, viewer_layout, viewer_session_event.
- API `/api/v1/dicom-viewer`; route `/dicom-viewer`; events `dicomview.annotation_created`, `dicomview.preset_activated`.
- Component `components/imaging/dicom-canvas-viewer.tsx`: canvas render, zoom, window width/level, series thumbnails, annotation overlay, layout grid. Tests 2/2.

### 2.2 Live Push UI - V398
- Schema `livepush`: push_topic, push_subscription, push_delivery, push_cursor, reconnect_session, push_alert_rule.
- API `/api/v1/live-push`; route `/live-push`; hook `lib/use-live-push.ts` with explicit-endpoint WebSocket connect, exponential backoff reconnect, cursor/delivery backfill, no-op fallback when no authenticated push endpoint configured. Tests 2/2.

### 2.3 Visual Designer Canvas - V399
- Schema `canvasdesign`: canvas_project, canvas_node, canvas_edge, canvas_validation, canvas_snapshot, canvas_publish.
- API `/api/v1/designer-canvas`; route `/designer-canvas`; drag-drop palette, draggable nodes, edge connectors, property panel, JSON export, validate/publish, snapshot restore. Tests 8/8.

### 2.4 AI Execution Runtime - V400
- Schema `aiexec`: ai_provider, ai_execution_run, rag_document, rag_chunk, rag_retrieval, asr_job, execution_audit.
- API `/api/v1/ai-execution`; route `/ai-execution`; local deterministic prompt/RAG/ASR execution, keyword-overlap retrieval, guarded HTTP provider call when `SQUAMED_AI_HTTP_ENABLED=true`. Tests 2/2.

### 2.5 Operations Runner - V401
- Schema `opsrunner`: runner_target, runner_job, runner_step, runner_callback, runner_schedule, runner_evidence.
- API `/api/v1/ops-runner`; route `/ops-runner`; deterministic step execution dry-run and optional HTTP POST when `SQUAMED_OPS_HTTP_ENABLED=true`. Tests 3/3.

### 2.6 ERP, GST/IRP & TDS Filing Adapters - V402
- Schema `erpadapter`: erp_connection, export_batch, gst_submission, irp_attempt, tds_submission, filing_attempt, erp_reconciliation.
- API `/api/v1/erp-adapter`; route `/erp-adapter`; local deterministic export/filing fallback (SHA-256 IRN), optional HTTP POST when `SQUAMED_ERP_HTTP_ENABLED=true`. Tests 3/3.

### 2.7 Provider Ops - V403
- Schema `providerops`: provider_account, provider_message, send_attempt, provider_callback, upi_qr, abha_oauth_session, ivr_call_request.
- API `/api/v1/provider-ops`; route `/provider-ops`; local UPI URI generation, ABHA link guard, message send attempt, optional HTTP when `SQUAMED_PROVIDER_HTTP_ENABLED=true`. Tests 2/2.

### 2.8 Scan, BCMA & Label Printing - V404
- Schema `scanops`: scanner_device, barcode_scan, label_template, label_print_job, wristband_print, specimen_label, statutory_print.
- API `/api/v1/scan-ops`; route `/scan-ops`; component `components/scan/barcode-scanner-input.tsx` (keyboard-wedge capture, camera stub, result badge, label preview). Tests 3/3.

### 2.9 Mobile App Shell - V405
- Schema `mobileshell`: app_shell_config, mobile_nav_item, offline_cache_manifest, install_prompt, push_registration, mobile_theme.
- API `/api/v1/mobile-shell`; standalone PWA route `/mobile-app` with bottom nav, touch targets, offline indicator, language picker, install prompt, quick links. Tests 5/5.

### 2.10 Locales Plus & Accessibility Content - V406
- Schema `localeplus`: locale_registry (18 seeded locales), translation_bundle, a11y_rule, a11y_fix, low_literacy_asset, language_preference.
- API `/api/v1/locales-plus`; route `/locales-plus`; added `pa`, `or`, `as`, `ur` catalogs to `packages/ui/src/i18n/extra-locales.ts` with RTL support for `ur`; locale switcher. Tests 4/4 + ui 31/31.

### 2.11 Patient 360 Deep Subpages - V407
- Schema `patient360plus`: patient_section_view, patient_care_gap, patient_summary_cache, patient_timeline_event.
- API `/api/v1/patient-360`; dynamic route `/patients/[id]/[section]` supporting 17 sections (encounters, notes, orders, medications, labs, radiology, procedures, documents, consents, billing, insurance, discharge, appointments, communication, audit, care-gaps, summary). Existing overview/journey preserved. Tests 4/4.

### 2.12 Deep-Link Department & Specialty Routes - V408
- Schema `deeplinks`: deep_link_route, specialty_page_view, department_shortcut.
- API `/api/v1/deep-links`; dynamic `/specialties/[code]` page; 39 redirect alias routes for emergency/ICU/OT/radiology/lab/pharmacy/blood bank/dialysis/oncology/transplant/cath lab/billing/finance/HR/quality/support/international desk. Tests 4/4.

### 2.13 Integration Sandbox Certification Runner - V409
- Schema `sandboxrun`: sandbox_endpoint, sandbox_test_case, sandbox_test_run, sandbox_evidence, sandbox_schedule, sandbox_certificate.
- API `/api/v1/sandbox-runner`; route `/sandbox-runner`; dry-run fallback and optional HTTP execution when `SQUAMED_SANDBOX_HTTP_ENABLED=true`. Tests 3/3.

### 2.14 Telehealth Video, Telephony & Remote Monitoring - V410
- Schema `clinicaltele`: video_session, telephony_call, remote_monitoring_enrollment, remote_monitoring_reading, video_recording, call_callback, telehealth_consent.
- API `/api/v1/telehealth`; route `/telehealth`; component `components/telehealth/video-room.tsx` with room shell, mute/camera/end, consent badge, optional getUserMedia preview. Tests 4/4.

### 2.15 Navigation/role/cockpit wiring
- Added 12 new nav routes plus dynamic/deep-link routes to nav, entitlements, role cockpits, and `WorkspaceCockpitService.kt`; UI sweep covers all wave 1-15 pages.

## 3. Verification evidence

| Check | Result |
|---|---|
| Backend `ktlintFormat` + `compileKotlin` + `bootJar` | **BUILD SUCCESSFUL** |
| Local fresh-DB migrations | **367 migrations applied to v410** |
| Web `npx tsc --noEmit` | **exit 0** |
| Web full test suite | **530/530 PASS** (161 files) |
| Hosted wave 11 E2E (`scripts/verify-india-2027-wave11.mjs`) | **177/177 PASS** |
| Hosted targeted UI (`scripts/verify-india-2027-ui.mjs`) | **105/105 PASS** - all wave 1-15 pages/tabs, zero failed API/page/console errors |
| Hosted reset | V001-V410 clean, demo ready (admin + demo doctor login, 3 hospitals) |
| Final clean hosted state | 100 first-page patients, 0 probes, 12 dialysis, 8 oncology, 265 visits, 28 payers, 121 packages, 100 drugs/charges, worklists 200 |
| Permission scoping | viewer denied ops runner write and AI execution write (401/403) |

## 4. Issues fixed during delivery

1. Backend compile: nullable `saved.id`/`batch.id`/`submission.id` in AI execution and ERP adapter services → non-null assertions; nullable `provider` safe-call.
2. UI live-push WebSocket attempted unauthenticated connection on page load → hook only connects when `NEXT_PUBLIC_LIVE_PUSH_URL/WS_URL` explicitly configured; REST backfill remains.
3. E2E contract fixes: live push topic must exist before subscriptions; canvas snapshot/publish POST statuses; GST submission resolves ACCEPTED when IRN present; locale code format `xx-qa`.
4. Earlier fixes retained: duplicate `version` columns, Terminology bean conflict, PatEng imports, Badge variant.

## 5. External closure (HELD for later reminder)

Per approval, external items are held and not claimed:
- Apollo SOP mapping, clinical content/order-set/pathway sign-off, clinical safety validation, role-by-role UAT.
- Live credentials/certification: ABDM/ABHA/HPR/HFR, NHCX, PM-JAY/state schemes, CGHS/ESIC/ECHS/railways/defence, TPA, GST/IRP/e-way, DLT/WhatsApp/SMS, payment/UPI, LIS/PACS/RIS, ERP/Tally/Zoho/SAP, devices/biometrics, eSign, video SDK, eSanjeevani.
- India-region hosting/DR, independent VAPT/DPDP audit, WORM/key custody, Apollo-scale load/soak/chaos.
- Apollo legacy migration/dual-run, training/super-user certification, hypercare, support SLA, reference-site outcomes.
- **Not Apollo-ready.**

## 6. Artifacts

- Progress log: `docs/planning/2027-india-hospital-progress-log-2026-12-26.md`
- Full wave 1-14 report: `docs/planning/2027-india-hospital-delivery-report-2026-12-26-wave1-14-full.md`
- Wave 15 E2E: `scripts/verify-india-2027-wave11.mjs`
- UI sweep: `scripts/verify-india-2027-ui.mjs`
- Migrations: `backend/squamed-core/src/main/resources/db/migration/V397...V410*.sql`
- Backend packages: `dicomview`, `livepush`, `canvasdesign`, `aiexec`, `opsrunner`, `erpadapter`, `providerops`, `scanops`, `mobileshell`, `localeplus`, `patient360plus`, `deeplinks`, `sandboxrun`, `clinicaltele`
- Frontend: new hub routes, `/mobile-app`, `/specialties/[code]`, `/patients/[id]/[section]`, 39 deep-link aliases, new components under `components/{imaging,designer,scan,telehealth}`
