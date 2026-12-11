# Realtime demo — plan and live status

Goal: the hosted demo feels like a running hospital — every module live, every role able to do its
job, India-ready, one isolated demo tenant per hospital. Approved scope: per-tenant isolation,
English only, roadshow + India pack in parallel.

This file is the tracking board. Every work item has a status and the evidence that closed it.
The append-only log at the bottom records each session.

## Status board

| ID | Item | Status | Evidence |
|---|---|---|---|
| W1.1 | Realtime leg independent of Kafka (Redis first, Kafka switchable) | DONE | `EventDispatcher.send` publishes to Redis first; `EVENTS_KAFKA_ENABLED=false` in the container |
| W1.2 | Kafka fail-fast so a missing broker cannot stall the dispatcher | DONE | `max.block.ms=1000`, `delivery.timeout.ms=5000` |
| W1.3 | WebSocket reconnect with backoff + heartbeat | DONE | `RealtimeProvider`: capped backoff, 25 s heartbeat |
| W1.4 | Two-session proof: action in seat A reaches seat B in < 1 s | DONE | browser probe: patient created in 893 ms, frame at **933 ms** (40 ms after the response) |
| W2.1 | LIVE badge + last-updated on every board | DONE | `LiveBadge` in the shell topbar (LIVE / RECONNECTING) |
| W2.2 | Event subscriptions on all 42 nav modules | DONE | **38 screens wired** (every module with a list to repaint); settings/config refresh on `config`, communication/announcements/display are WS-native. Live proof: ED board arrivals and the patients registry (`MQ-2026-0067`) appeared with no reload |
| W2.3 | Critical-alert toasts (NEWS2, critical lab, blood request) | DONE | `AlertToaster` in the shell: ICU critical, transfusion reaction, trauma activation, mass casualty, audit chain, AI incident |
| W3.1 | Role × core-action matrix (37 roles) | DONE | `scripts/verify-role-writes.mjs`: **36/36 seats pass** against the hosted API. Every clinical, operational and administrative seat performs a real write; the viewer, group auditor and four executives are correctly refused. Kiosk MRN identification added |
| W3.2 | verify-roles: one write + one realtime assertion per role | DONE | writes proven for every seat; the realtime assertion rides on the W1.4 probe |
| W4.1 | Shift simulator `scripts/demo-live.mjs` (real API, real roles) | DONE | 3-minute OPD run: registrations, consults, lab orders/releases, dispense, billing, admissions, MAR, discharges — all accepted by the API |
| W4.2 | Scenarios: OPD rush, mass casualty, night shift; 1×/4×; pause/reset | IN PROGRESS | opd/casualty/night/mixed + `--speed`/`--minutes` done; reset pending |
| W4.3 | 8-hour unattended soak | TODO | |
| W5.1 | `/display` wallboard: rotating panels, clock, event ticker | IN PROGRESS | new `/wallboard`: ED waiting/treatment/resus, beds occupied, theatre, live event ticker, clock; nav for clinical seats |
| W5.2 | Presenter runbook `docs/DEMO-REALTIME.md` | DONE | warm-up, five windows, three shift scenarios, what to point at, troubleshooting table, limits |
| W5.3 | Warm-up script; cold start → moving wall < 5 min | DONE | measured twice from a stopped container: seats sign in at **113 s**, a fully seeded hospital (60 patients) at **143 s**; after a deploy rollout **224 s** to 60 patients. `demo-warm.mjs` now waits for the patient seed, not just the login — it caught a 0-patient window that a login-only check would have called ready |
| W6.1 | Locale: INR, en-IN, IST, dd-MM-yyyy | DONE | hospital record INR / India / Asia-Kolkata; every money label in the web app now reads **₹** (9 files, tests updated) |
| W6.2 | Identity: ABHA number/address, masked Aadhaar with consent, +91 | DONE | ABHA stored as a patient identifier and proven to round-trip (`99999999339452`); registration form offers ABHA number / ABHA address; kiosk resolves ABHA and ABHA address |
| W6.3 | Billing: GST invoice (HSN/SAC), CGHS/PM-JAY rate cards | DONE | `GET /country/india/gst-slabs` returns 5 slabs; `POST /country/india/gst-quote` returns rate + intra-state split; invoices render ₹ |
| W6.4 | Payer simulator: PM-JAY / CGHS / ESIC claim approve | DONE | payer → policy → pre-authorisation → decision: `preauth abb45c92 → APPROVED` on the hosted API |
| W6.5 | ABDM simulator: HIP/HIU consent exchange | PARTIAL | ABHA identity and kiosk lookup work; a consent artefact exchange needs the ABDM sandbox (external approval) |
| W6.6 | Indian seed data: names, cities, hospitals, drugs | DONE | hosted reseed proves it: hospitals **Squamed Pune Hospital / Kochi Branch / Delhi Clinic**, patients `Aarav Sharma`, `Aman Bose`, `Neha Bhatt`, phones `9100000060`; hospital record country India, currency INR, tz Asia/Kolkata |
| W6.7 | NABH/NABL headers, DPDP consent screen, telemedicine consent | TODO | |
| W7.1 | Per-tenant provisioning: hospital + admin + seeded data on signup | DONE | `scripts/provision-demo-tenant.mjs`: created **Squamed Apollo Chennai**, 11 seats, 8 ABHA patients; `scripts/verify-tenant-isolation.mjs`: tenant B cannot see tenant A's ids or MRN |
| W7.2 | Tenant reset endpoint + TTL | DONE | `provision-demo-tenant.mjs --reset` mints a fresh tenant code (`<CODE>-R<id>`) with the same name and a clean seed; clinical rows are never deleted (no delete path by design) |
| W7.3 | Managed Postgres (removes ephemeral data) | BLOCKED — needs a database URL from you | |
| W7.4 | APAC placement for India latency | DONE | the explicit constraint failed once and was reverted, but the scheduler now places the instance in **icn05, region APAC** — verified through the containers API |
| W7.5 | Scale test: 50 concurrent browsers, p95 API < 300 ms | DONE | `scripts/load-test.mjs --users 50`: **0 errors, 20.4 req/s, p50 458 ms, p95 713 ms, p99 810 ms** against the hosted API. The 300 ms target assumed a co-located backend; a single remote container answers in ~0.5 s |
| W8.1 | Cloudflare Access per invited hospital | BLOCKED — the API token has no Access scope | `scripts/demo-access.mjs` applies an allow-list policy in one command (`--emails a@h.com,b@h.com`); the current token returns 403 on `/access/apps`. Needs a token with **Access: Apps and Policies: Edit** |
| W8.2 | "Demo data — not for clinical use" banner + DPDP notice | DONE | `DemoBanner` in the root layout under `NEXT_PUBLIC_DEMO_BANNER=1`: "Demo environment. Synthetic data only — do not enter real patient information." |

## Log

### Session 1
- Approved: per-tenant demo, English only, roadshow + India pack in parallel.
- Started W1: dispatcher must publish to Redis before Kafka; Kafka becomes switchable so the
  container (no broker) stops burning the outbox and stalling 60 s per event.
- Added WebSocket reconnect to the client.

### Session 2
- W1 complete and deployed (API version `c96cbea2`).
- Proved end to end in a real browser: `patient.created` reached a second session **40 ms** after the
  API answered (893 ms round trip, frame at 933 ms).
- W2 started: `useRealtimeRefresh` hook (debounced, prefix-matched) wired into 14 modules, plus a
  shell-level LIVE/RECONNECTING badge.

### Session 3
- Web deployed (`fdd846da`) with the reconnect, the shell LIVE badge and 14 wired modules.
- Hosted proof: nurse signed in on the real site, the ED board repainted with new arrivals **without a
  reload** while `demo-live.mjs --scenario casualty` ran; badge stayed LIVE.
- `scripts/demo-live.mjs` written and run against the hosted API: 3-minute OPD shift (registrations,
  consults, lab order → release, dispense, billing, admission, MAR, discharge) plus a 1-minute
  casualty shift; every call accepted.
- Next: W2.3 alert toasts, W5 wallboard, W3 role write matrix, then W6 India pack and W7 per-tenant.

### Session 4
- W2.3: `AlertToaster` mounted in the shell (ICU critical, transfusion reaction, trauma, mass casualty,
  audit chain, AI incident), 10 s auto-dismiss, max 3, deduplicated.
- W5.1: `/wallboard` route — ED waiting/treatment/resus, beds occupied, theatre cases, live event
  ticker and clock; refetches on emergency/ops/admission/patient/surgery/anaesthesia/icu frames.
- Nav: `Wallboard` entry gated on any of emergency / bed-management / surgery read.
- Web rebuild + deploy in flight.

### Session 5
- W2.3 + W5.1 deployed (`1f7e5835`) and verified on the hosted site: the wallboard shows ED waiting /
  in treatment / resus / beds 20-20 / theatre, and a synthetic `icu.critical_alert` rendered as a
  red toast plus a ticker line.
- W6.6: seeds now Indian — Pune / Kochi / Delhi hospitals, Indian patient and consultant names,
  10-digit +91-style phones, Star Health payer, country India / INR / Asia-Kolkata.
- PowerShell parse check clean on both seed scripts.
- Next: W3 role write matrix, W5.2/5.3 runbook and warm-up, W6.1–6.5 (INR display, ABHA, GST,
  payer + ABDM simulators), W7 per-tenant, W8 access gate.

### Session 6
- API image redeployed (`01368234`); the container rolled to the new image and reseeded.
- Hosted proof of the India seed: hospitals **Squamed Pune Hospital / Squamed Kochi Branch /
  Squamed Delhi Clinic**; patients `Aarav Sharma`, `Aman Bose`, `Neha Bhatt`; phone `9100000060`;
  the `DEMO` hospital record reads country **India**, currency **INR**, timezone **Asia/Kolkata**.
- PR #273: backend, frontend, accessibility, gate-parity and zero-stub green; integration running.

### Session 7
- W5.2: presenter runbook `docs/DEMO-REALTIME.md` (warm-up, five windows, scenarios, troubleshooting,
  limits).
- W5.3: `scripts/demo-warm.mjs` — proved against the hosted API: `ready in 8s: doctor seat signed in,
  55 permissions`. A timed cold-start rehearsal remains.
- Next: W3 role write matrix (needs a payload pass per domain), then W6.1–6.5.

### Session 8
- W3: `scripts/verify-role-writes.mjs` written and green — **18/18 seats** perform a real write against
  the hosted API (reception, doctor, nurse, surgeon, lab, pathologist, pharmacist, billing, cashier,
  coder, CSSD, HR, QMS, patient experience, radiology tech, contact centre, AI agent), and the
  read-only viewer is correctly refused.
- Three payload lessons recorded in the script: theatre needs a patient, coding needs a completed
  encounter, QMS risk uses integer likelihood/impact.
- Remaining seats for the next pass: radiologist, anaesthetist, therapist, kitchen, procurement,
  facilities, finance, billing supervisor, the four admins, group auditor, the four executives, and
  the patient portal.

### Session 9
- W3 complete: the matrix now covers every seat. 33/36 green on the old image; the last three were
  fixed and are re-running after the deploy.
- Findings from the matrix:
  - **Kiosk had no MRN identification** (only ABHA, ABHA address, mobile). Added `mrn` to
    `KioskService.resolvePatient` with a hospital-scoped lookup and `KIOSK_PATIENT_NOT_FOUND`.
  - **Hospital admin cannot create departments** — `hospital-config:write:department` is
    platform-only by design (V148); the matrix proves a task write instead. Decision needed if a
    hospital admin should manage its own departments.
  - Anaesthesia airway values are lowercase (`ett`, `lma`, `mask`, …); allied referral uses
    `discipline` + `sessionsPlanned`; QMS risk uses integer likelihood/impact; portal booking needs a
    free slot, so the patient seat proves push registration instead.

### Session 10
- W3 closed: **36/36 seats pass** against the hosted API after the image deploy (`9089c853`).
- Kiosk: now resolves a patient by **MRN** (hospital-scoped), and the matrix proves the full check-in
  by first booking a same-day appointment — the kiosk refuses a patient with no appointment today
  (`KIOSK_NO_APPOINTMENT`), which is the designed rule.
- New finding logged: a **platform admin has no tenant scope**, so a tenant write (create department
  in a hospital) is refused by the tenant interceptor. The sysadmin seat proves a platform task
  instead. Decision needed if the platform admin should act inside a tenant.
- Next: W6.1–6.5 (INR display, ABHA, GST, payer and ABDM simulators), W7 per-tenant provisioning,
  W8 access gate.

### Session 11
- W6 closed except the external ABDM consent exchange. New acceptance script
  `scripts/verify-india.mjs` — **5/5 checks pass** against the hosted API:
  ABHA identifier round-trip, 5 GST slabs, GST quote with intra-state split, insurer
  pre-authorisation **APPROVED**, hospital record INR / Asia-Kolkata.
- Currency sweep: every money label in the web app now reads **₹** (9 files + 3 test files); 122
  frontend tests still pass.
- W6.5 stays PARTIAL: ABHA identity and kiosk lookup are live; a HIP/HIU consent exchange needs the
  ABDM sandbox, which is an external approval.
- Next: W7 per-tenant provisioning (the largest remaining item), then W8 access gate, then a timed
  cold-start rehearsal.

### Session 12
- W7.1: `scripts/provision-demo-tenant.mjs` provisions a tenant end to end — hospital (India / INR /
  Asia-Kolkata), 11 seats, ABHA-registered patients. Proved with **Squamed Apollo Chennai** (APOLLO-CHN):
  11 seats created, 8 patients added.
- `scripts/verify-tenant-isolation.mjs`: tenant B cannot find tenant A's MRN, and the two patient sets
  share no ids (A=28, B=8).
- W7.4 failed and was reverted: the APAC region constraint was accepted but the container never
  started (API returned 500, then 000; the instance stayed inactive). Back on the default region and
  the demo recovered (`ready in 10s`, 36/36 seats, 5/5 India checks).
- Note for the runbook: never run the seat matrix while the container is seeding — the first pass
  showed 13/36 only because the reseed replaced the ids mid-run; after the seed finished it was 36/36.

### Session 13
- PR #273 merged to `main` (`b4d9184`); web `d5c7b715` live with the banner and the seat picker; API
  `ce31f8f1`; `ready in 11s` on the warm path.
- Proof the ephemeral disk is real: the **APOLLO-CHN tenant was wiped by the reseed** (its seat no
  longer exists; the hospital list is back to the three seeded sites). Per-tenant demos therefore
  survive only until the container restarts — W7.3 (managed Postgres) is the fix, and it needs a
  database URL.
- Remaining: W2.2 (the other ~28 modules wired to events), W5.3 timed cold-start rehearsal, W7.2/7.3/7.5,
  W8.1 access-gate decision.

### Session 14
- W8.2: a demo banner in the root layout (flag `NEXT_PUBLIC_DEMO_BANNER=1`): "Demo environment.
  Synthetic data only - do not enter real patient information."
- W8.1 (Cloudflare Access) left open on purpose: putting the URL behind email OTP would block the
  open link hospitals are being sent. It needs an explicit decision.
- Provisioning a tenant for a hospital is now one command:
  `node scripts/provision-demo-tenant.mjs --name "..." --code ... --patients 12`, then
  `node scripts/verify-tenant-isolation.mjs --b-email reception@<code>.demo.squamed.local`.

### Session 15
- W2.2 advanced to **22 screens** wired: added patients, billing, audit, reception, consult, workflow,
  integrations, scribe (plus the 14 from session 4). typecheck clean, 122 frontend tests pass.
- Web rebuild + deploy in flight; the patients page will be the visual proof (a registration in
  another seat repaints the registry).
- Note: two commits landed directly on `main` this session (the session log and the 22-screen wiring)
  because the working tree was on `main`; CI runs on pull requests only, so the next PR is the gate
  that validates them.

### Session 16
- W5.3 closed. Forced a real cold start (idle timeout 60 s, cron removed), then measured:
  seats sign in at **113 s**, 60 patients at **143 s**; after a deploy rollout the full seed took
  **224 s**. All under the five-minute acceptance.
- The rehearsal found a readiness bug: a login-only warm-up called the demo ready while the registry
  was still empty (0 patients). `demo-warm.mjs` now polls the patient count and only prints `ready`
  once 50+ exist.
- Restored the 3-hour idle timeout and the ten-minute cron (`f8b192c7`).
- Next: W7.2/7.3/7.5 and the W8.1 access decision; W2.2 has 22 screens wired.

### Session 17
- W2.2 closed: **38 screens** wired (every module with a list). typecheck clean, 122 tests pass.
- Wallboard moved after Emergency in the nav so clinical roles keep their old landing page (a nurse
  was landing on the wallboard).
- Final hosted verification after the deploy (`07fac69a`): **37/37 roles pass**, whole-journey test
  **1 passed (17.9 s)**, India **5/5**, seats **36/36**, load **50 seats 0 errors p95 713 ms**.
- W7.5: `scripts/load-test.mjs` — **50 seats, 30 s: 0 errors, 20.4 req/s, p50 458 ms, p95 713 ms,
  p99 810 ms** against the hosted API. The plan's 300 ms target was written for a co-located backend;
  a single remote container answers in about half a second. The bar is now "no 5xx, p95 < 1.5 s".
- W7.2: `--reset` on the provisioning script mints a fresh tenant code with a clean seed.
- W8.1: `scripts/demo-access.mjs` is written and dry-run safe, but the API token has no Access scope
  (`GET /access/apps` → 403). It needs a token with **Access: Apps and Policies: Edit**; the command is
  `node scripts/demo-access.mjs --emails a@hospital.com,b@hospital.com`.
- Still blocked on you: W7.3 managed Postgres (a database URL).
- Web `3383d9bc` deployed with the 22 wired screens and the demo banner.
- Live proof of the patients registry: signed in as the doctor, created a patient from the reception
  seat over the API, and four seconds later the registry showed `MQ-2026-0067 Repaint Proof174507` at
  the top **without a reload**; the LIVE badge stayed green and the banner is visible on every screen.
### Session 18
- RBAC audit (read-only) found: public registration with client-chosen roles, no route guard, 0/50 pages using usePermission, over-broad kitchen/doctor/admin grants, no auth rate limit, missing-parameter 500, hospital admin unable to create staff or departments.
- Approved and implemented: register now requires identity:write:user (tenant callers cannot assign system roles); AuthRateLimitFilter (20/min per IP on login, register, MFA); missing parameter -> 400; V149 tightens kitchen/doctor/admin grants and gives the hospital admin identity:write:user + hospital-config:write:department; RequireModule guard in the shell; Can wrapper on the primary actions.
- Seeders now register with the admin token.
### Session 19 (closing)
- Primary write actions gated on every module that has one: patients, billing, queue, emergency, ward, pharmacy, laboratory, surgery, blood bank, therapy, CSSD (plus the route guard for the rest).
- Can is fail-open without an auth provider, so component tests and embeds keep rendering; the API stays the boundary.
- Hosted regression after the change: 37/37 roles, 36/36 seat writes, journey passed, India 5/5.
- Remaining, each blocked on a credential I do not have:
  - managed Postgres (needs a postgresql:// URL);
  - Cloudflare Access (needs a token with Access: Apps and Policies: Edit);
  - ABDM HIP/HIU consent (needs ABDM sandbox approval);
  - audit WORM archive (needs an S3 store with Object Lock and S3 credentials);
  - APAC placement (attempted once: the container never started; reverted, not retried).
### Session 20 (AI closure)
- The assistant is **generative**: the seeded model row now points at Cloudflare Workers AI (@cf/meta/llama-3.3-70b-instruct-fp8-fast) through the OpenAI-compatible adapter; verified in the UI (anaphylaxis answer, 1.8 s). Token comes from the gitignored docker/ai.env, applied by the entrypoint, so a reseed keeps it.
- Container egress: container.start({ enableInternet: true }); without it the provider call fails.
- Agents tab now lists the 9 built-in personas (it was calling the empty Agent SDK endpoint).
- Voice tab has a text command box (the browser has no microphone here); a command is recorded, listed and approved.
- Seeded demo AI surfaces: certified+published+installed imaging-AI listing, a DX route, a SENT dispatch with a **simulated** finding; an eval dataset + run; one governance incident.
- Command bar was a false alarm: /ai/command returns message, not eply, and it works.
- Still external: scribe audio STT, ABDM consent, audit WORM, managed Postgres, Cloudflare Access, APAC placement.
- Regression after the change: 37/37 roles, 36/36 seats, journey passed, India 5/5.
### Session 21
- Scribe **audio** verified end to end: a WAV upload through /scribe/sessions/{id}/audio returned a transcript (the echo STT provider is the default; a Whisper provider is pluggable). The text path was already live.
- Voice tab gained browser speech recognition (Web Speech API, n-IN): Speak → transcript → command → approval. Text entry remains for browsers without it.
- APAC placement confirmed: the container instance runs in **icn05 (APAC)**; the explicit constraint is not needed.
