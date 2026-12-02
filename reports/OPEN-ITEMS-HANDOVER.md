# Open items — what is blocked, on what, and how to close it

Status as of 2026-11-29 (evening). Ledger totals: **67 COMPLETE / 1 IN PROGRESS / 21 SECTION REVIEW / 1 PLANNED** (90 sections).

Every open item below needs something this repository cannot produce by itself. Each entry states the
blocker, what the platform already provides, and the acceptance check to run when the input arrives.

---

## 1. 07.10 — the 22 clinically reviewed specialty pack contents
**Blocked on:** clinical review. Inventing clinical configuration would be fabrication.

**Already built:** `V108` pack schema and installer (`POST /api/v1/packs`, `POST /api/v1/packs/{code}/install`). A pack is `CONFIG` components (existing validated config types) plus `ROLE` grant sets. Installation is idempotent per (hospital, pack, version). A reference cardiology pack installs and is exercised by the chunk-7 exit demo.

**To close:** deliver 22 pack definitions in the existing request shape. Each `CONFIG` payload must validate against that type's JSON schema; each `ROLE` permission code must exist.

**Acceptance check:** `POST /api/v1/packs` for each pack → 200; `POST /api/v1/packs/{code}/install` → `INSTALLED`; re-install → `ALREADY_INSTALLED`; the hospital's config documents carry the pack values. Then update `reports/chunk-07/section-07.10.md` gate 1 and the ledger row to COMPLETE.

---

## 2. 07.11 — prescriptive-CDS counsel opinion
**Blocked on:** external legal opinion. The section map marks 07.11 ⛔ for exactly this.

**Already built:** the chunk-7 exit demo runs 32/32 live (`scripts/demo-07.11-chunk7-exit.ps1`), covering orchestration, capacity with five evidence factors, ED mass-casualty, GL close, migration + reconciliation, benchmarking, config-only pack install and the drill harness.

**To close:** obtain the opinion and record it in the 07.11 report §6; then re-issue the exit as COMPLETE.

**Acceptance check:** `pwsh scripts/demo-07.11-chunk7-exit.ps1` → 32 passed, 0 failed, and the two OWED lines removed.

---

## 3. 07.06 — E12 indoor-mapping vendor / format
**Blocked on:** the vendor's file format. The campus/map graph is admin-defined today.

**Already built:** campus, map-node and map-edge CRUD, kiosk wayfinding, QR/print paths.

**To close:** obtain one real vendor export; write the importer against it; keep the existing manual CRUD as the fallback.

**Acceptance check:** import the sample → nodes/edges created; re-import → idempotent (no duplicates); a kiosk route resolves across an imported edge.

---

## 4. 06.07 — ABDM data flows
**Blocked on:** ABDM sandbox credentials (and India EHR-M artefacts). No ABDM client or consent-artefact table exists.

**Already built:** outbound FHIR to a real HAPI peer with local profile validation, consent-gated documents, per-resource export ledger, and a peer-rejection record that carries the OperationOutcome.

**To close:** register for the ABDM sandbox; implement the gateway client and consent-artefact exchange on top of the existing outbound path.

**Acceptance check:** export a patient to the sandbox; ABDM consent artefact recorded; document export withheld without consent and released with it — mirroring `fhirOutboundCoverage`.

---

## 5. 05.05 — the provider half of the AI scribe
**Blocked on:** `exp:E8` — streaming STT / LLM provider contracts and a human-paced eval set.

**Already built:** 6-stage session machine, STT provider switch, consent gate (treatment/data_sharing, patient match, expiry), recording indicator, draft corrections captured as eval data, audio never persisted (so the 30-day purge has nothing to purge).

**To close:** pick the streaming provider, implement the streaming/diarization path, add en/hi/Hinglish, then the structured radiology/lab report drafting. Record the eval set as human-paced.

**Acceptance check:** a streamed session transcribes incrementally; diarization assigns speakers; a signed note keeps `ai_generated` provenance; corrections still land in `scribe.draft_correction`.

---

## 6. 06.09 — datacenter-kill DR drill
**Blocked on:** a second region. `docs/runbooks/dr-drill.md` describes the procedure.

**Already done:** exit demo 28/28; 1,500-user load run (0 errors, latency host-dominated so the NFR is unverified); **10k store-and-forward replay drill** (10,000 queued + replayed, 0 failures, idempotent, ~10.6 writes/s).

**To close:** stand up the second region, run the drill, measure RTO (target 4 h) and RPO (target 15 min).

**Acceptance check:** failover completes inside RTO; no acknowledged write is lost beyond RPO; the replay dashboard drains to zero.

---

## Also worth doing, not blocking anything
- Re-run the 1,500-user load on staging with the load client **off-box** and users fanned out across hospitals. The local numbers are host-dominated and cannot be quoted.
- Batch the store-and-forward replay: ~10.6 writes/s means a 10k backlog takes ~16 minutes.

---

## Moved since this list was first written (same day)

Three sections that were PLANNED are now **SECTION REVIEW** because their internal half needed nothing from outside:

| Section | Built | Still owed |
|---|---|---|
| 05.02 Eval framework | datasets, pass@k harness, enforced gates, adversarial leak suite, 500-sim agent harness | the 200 recorded consults (human-paced, `exp:E8`) |
| 01.10 Entitlement | plans, subscriptions, module gates, brand payload | per-tenant DLT/WABA sender (`exp:E2`), eSign certs (`exp:E5`) |
| 06.02 Telemedicine | RMP licence gate, first-consult-video, encounter documentation, support escape | video SDK (`exp:E9`), payment link (`exp:E4`) |

What remains genuinely unbuilt: **08.08 only**, and its acceptance criterion is a third-party developer's pilot. Since this list was first written, 03.04 and 04.04 were built, and the whole of chunk 8 except its exit was built: 08.01 developer platform, 08.02 agent SDK, 08.03 marketplace, 08.04 deployment modes, 08.05 India pack, 08.06 group finance + FX and 08.07 imaging AI are all SECTION REVIEW with their remaining artefact named.

Fixed while running the gates: `POST /api/v1/audit/verify` used to re-hash every chained audit row for every tenant in one request — at 209,905 rows across 2,364 chain heads it exceeded a 30 s client timeout, and it returned other tenants' chain keys to any `audit:read:audit` holder. It is now scoped to the caller's chain; the platform sweep is `?all=true` from a platform admin (or the nightly job). Still open for very large installations: make the full sweep incremental from each chain head's last verified sequence.
---

## The five chunk exits are also waiting — on people, not code

These are SECTION REVIEW for the same reason as everything above: the build is done and the exit needs a human activity. They were not in the first version of this list, which undercounted the open work.

| Section | What closes it | Owner |
|---|---|---|
| 01.12 chunk-1 exit | Clinical sign-off (B2); 24 h TV soak on real Android TV on a flaky network; 50/hr kiosk soak on real hardware plus a printer paper-out | Clinical lead, ops (`exp:E10`) |
| 02.09 chunk-2 exit | 2-week lab parallel run (paper + LIS) with daily reconciliation; 5-day pharmacy stock count at zero variance; clinical acceptance of the interaction dataset and dose rules; Orthanc/OHIF deployment config; Mirth channel configs per analyzer vendor | Lab manager + pathologist, chief pharmacist, clinical lead, platform ops, integration ops |
| 03.07 chunk-3 exit | **CLOSED by SC-13** - owner accepted the demo + PIT evidence for v1; the parallel run and reconciliation move to the deployment checklist | Owner |
| 04.09 chunk-4 exit | 200-dose simulated eMAR ward day; ward shadow runs (pilot → ICU → OT, 1 week each); blood bank regulatory report format from the state authority; go-live sign-off | Ward leads, blood bank, owner (B2) |
| 05.08 chunk-5 exit | 200 recorded consults across 5 specialties (`exp:E8`); provider contracts; recording hardware/mic standard; 2-week per-doctor pilot before general enable. The adversarial permission-leak suite and the 500-sim agent rate are no longer owed — 05.02 built them | Clinical + product, procurement, operations |

**Acceptance check for each:** run that chunk's exit demo against the deployed hospital and attach the sign-off to the section report. The demos are `scripts/demo-01.12-chunk1-exit.ps1` (41 checks), `demo-02.09-chunk2-exit.ps1` (41), `demo-03.07-chunk3-exit.ps1` (28), `demo-04.09-chunk4-exit.ps1` (47), `demo-05.08-chunk5-exit.ps1` (24), `demo-06.09-chunk6-exit.ps1` (28) and `demo-07.11-chunk7-exit.ps1` (32). **All seven were re-run green on merged main on 2026-11-28** (01.12 41/41, 02.09 41/41, 03.07 28/28, 04.09 47/47, 05.08 24/24, 06.09 28/28, 07.11 32/32) — what is missing is the human activity around them, not the walk.
---

## 7. Chunk 8 (08.01-08.08) - seven sections built, the exit waits on a third party

`21-CHUNK8-SECTIONS.md` line 2 says the product must be complete before this wave starts. Chunk 7's exit (07.11) still waits on the prescriptive-CDS counsel opinion, so the gate the plan sets has not formally lifted - the seven buildable sections were built anyway, at the owner's direction, and each is honest about what it still needs.

**Built (SECTION REVIEW):** 08.01 developer platform, 08.02 agent SDK, 08.03 marketplace (SC-14: flat fee, 0% rev-share), 08.04 deployment modes, 08.05 India country pack, 08.06 group finance + FX, 08.07 imaging AI.

**Not built: 08.08 chunk exit.** Its acceptance criterion is a third-party developer shipping an agent + connector through certification into a test hospital, plus the sovereign/on-prem drill. Neither can be produced from this repository.

When the gate lifts, three inputs are needed before any of it can be finished:

| Item | What it is | Owner |
|---|---|---|
| B7 | Marketplace commercial model - rev-share %, listing fees | Owner |
| B8 / D14 | Market #2 selection | Owner |
| Third-party pilot | A developer outside this repository ships an agent + connector, gets certified, lists it, and a test hospital installs it | Partner + product |

08.04 (deployment modes) also needs the sovereign/on-prem drill, which is the same second-region class of work as the 06.09 DR drill.

### State as of 2026-12-01 (internal work since this list was written)

Nothing here changed a section's status - every one of these is still SECTION REVIEW on an external
artefact - but the internal debt inside the chunk is much smaller than the paragraph above implies.

| Section | Built since | Still owes |
|---|---|---|
| 08.01 | HMAC-signed webhooks + retry daemon, self-service sandbox, certification pipeline (`V128`), OAuth `client_credentials` (`V130`), OAuth `authorization_code` + consent screen (`V133`), generated third-party SDK with a drift gate (`packages/sdk`), developer portal (accounts, apps, keys, webhook deliveries, agents) | dual security review of the agent sandbox (human), and the pilot |
| 08.01 | HMAC-signed webhooks + retry daemon, self-service sandbox, certification pipeline (`V128`), OAuth `client_credentials` (`V130`), OAuth `authorization_code` + consent screen (`V133`), generated third-party SDK with a drift gate (`packages/sdk`), developer portal (accounts, apps, keys, webhook deliveries, agents) | dual security review of the agent sandbox (human), and the pilot |
| 08.02 | agent knowledge + memory (`V129`) | the dual review (human). The sandbox item presumes third-party tool code, which the product does not have - `TOOL_REGISTRY` is a closed set of two platform-implemented tools and the one that touches data needs the tenant context a child process would not have |
| 08.03 | certification before publish; SC-14 recorded; **marketplace portal** (listings, install, fee charged, upgrade, submit) | market #2 choice (B8/D14), human content review, fee invoicing (`exp:E4`) |
| 08.04 | on-prem Postgres+Redis component; six overlays; postgres/redis pinned by digest | the application image digest (a deploy-pipeline step that stamps what CI built), DR-tested topologies |
| 08.05 | India pack (GST split, ABHA format), document currency (`V131`), **validated GST state master** (`V138`) | payer file formats, licensed India drug master, Hindi clinical content (all external) |
| 08.07 | imaging AI routing | vendor format for the AI report (external) |
| 08.07 | imaging AI routing, **StudyInstanceUID matching** (one UID per study, UID resolves to its order) | the DICOM transfer (connector-side), DICOMweb/WADO viewer, vendor report format |

| Section (non-chunk-8) | Built since | Still owes |
|---|---|---|
| 01.10 | hospital logo asset store (`V136`), `hasLogo` on the brand payload | DLT/WABA sender (`exp:E2`), eSign certificates (`exp:E5`) |
| 04.09 | **200-dose simulated eMAR ward day** (PIT) | ward shadow runs (human), blood bank report format (regulator) |
| 05.02 | field-level correction data (`V135`), critical-field gate now countable | recorded consults (`exp:E8`), a generative scribe run (provider) |
| 06.02 | RMP identity binding (`V137`), `rmpUserLinked` | video transport (`exp:E9`), payment link (`exp:E4`) |
**A defect worth naming:** running the suite across local midnight exposed that reporting windows took a
local period and bounded it in UTC (BI, benchmark, ESG, finance), and that journal dates were derived in
UTC. Anything created at 00:52 local on the 1st fell out of its own month. Now `common.time.Periods`.
The deeper gap this exposes is that the server zone is used for every tenant; a multi-region group needs
a per-hospital timezone on the reporting boundary.

**Acceptance check for the chunk:** 08.08's exit is that third-party pilot running end to end with a full audit trail, plus the on-prem sovereign drill passing without cloud dependency. Neither can be produced from this repository alone.

### Exit demos re-run on merged main (2026-12-01, `0864bd0`)

All seven chunk-exit demos against a live app on the merged tree:

| Demo | Checks | Failures |
|---|---|---|
| 01.12 chunk-1 exit | 41 | 0 |
| 02.09 chunk-2 exit | 41 | 0 |
| 03.07 chunk-3 exit | 28 | 0 |
| 04.09 chunk-4 exit | 47 | 0 |
| 05.08 chunk-5 exit | 24 | 0 |
| 06.09 chunk-6 exit | 28 | 0 |
| 07.11 chunk-7 exit | 32 | 0 |
| **Total** | **241** | **0** |

Run because section C changed reporting windows (per-hospital timezone), consolidation translation
(average rate + translation reserve) and journal posting dates - all of which the finance and billing
legs of these demos exercise. Nothing regressed.

### Known risks from the `shortcut:` comments

Found by checking every `shortcut:` comment in the code against the shipped topology. Three were live
bugs in the 3-replica cloud topology and are fixed (#246 outbox claim, #248 idempotency reservation,
#252 document numbering); the FHIR scan is fixed too, and the visual baselines remain open because they
need the Linux runner.

| Risk | Why it matters | What the fix is |
|---|---|---|
| **Idempotency filter** — check-then-execute, so two *concurrent* requests with the same key both run; the unique constraint only keeps one stored response | Cloud runs 3 replicas and the header exists for money-moving retries. A racing retry can charge twice | Reserve the key **before** executing (insert in-progress, 409 while held, lease-based takeover), then complete or release. The existing unit tests assume a single `save`, so they change with it |
| **Kiosk receipt number** and **lab accession** are `max + 1` | Two concurrent receipts/accessions can take the same number | A DB sequence per hospital, or a retry on unique-violation |
| **FHIR outbound** per-patient reads filter the `all*` lists | Cost grows with total records per request | Patient-scoped repository queries |

Two others are correctly closed already: config-document publishes rely on a DB unique constraint, and the
encounter PIN is a signing marker rather than a login credential (`exp:E5` would change that).

### Local suite troubleshooting (2026-12-02)

Three consecutive full local chains failed on three *different* tests, each passing in isolation. The cause
was the machine, not the code:

| Reading | Value |
|---|---|
| Host RAM | 15.3 GB, 1.0-1.5 GB free |
| WSL/Docker VM | 7 GB cap, 4 GB in use |
| Gradle daemon + test worker | 1.5 GB + 1 GB |
| Pagefile peak | 9.5 GB |

Before suspecting a regression, check free memory and re-run the failing test alone. CI is the gate that
counts; local numbers are memory-bound. 21 GB of Docker build cache was pruned on this host, and 28 GB of
inactive images / 28 GB of volumes were deliberately left alone because other projects use the same engine.