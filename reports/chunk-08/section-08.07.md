# Section 08.07 - Imaging AI integration framework (chunk 8)

**Verdict: SECTION REVIEW — routing, the dispatch queue and connector-reported outcomes are built and green; the DICOM transfer itself, DICOMweb and result ingestion remain.**

## 1. Scope

Per `21-CHUNK8-SECTIONS.md` 08.07: *"Third-party imaging AI via marketplace listings + DICOM routing (Squamed builds no imaging models)."*

The sentence in brackets is the design constraint: the platform decides **which installed connector gets which study**, hands it over, and records what the connector reports. It moves no pixels and builds no model.

## 2. Key artifacts

**Migration `V122`**: `imaging.ai_route` (per hospital, per modality, per listing, with the DICOM peer), `imaging.ai_dispatch` (one per radiology order), `imaging:read|manage:ai`.

**Backend**
- `imaging/domain/ImagingAiEntities.kt`, `repository/ImagingAiRepositories.kt`.
- `imaging/service/ImagingAiService.kt` — route configuration, dispatch, connector result.
- `imaging/api/ImagingAiController.kt` — 5 endpoints under `/api/v1/imaging/ai`.
- `MarketplaceService` — `IMAGING_AI` added to the listing types.
- `EventCatalog` — `imaging.ai_dispatch_queued` (catalog 70 → 71; the two exact-count guards were updated).

## 3. Gap closure

- **Marketplace-backed** — an imaging AI is a listing of type `IMAGING_AI`; it must be certified and published before it can be routed to.
- **Entitlement before routing** — a route requires the listing to be **installed and active at that hospital**. Routing to a vendor with no contract is refused (`LISTING_NOT_INSTALLED`).
- **Per-modality routing** — a study goes to the route matching its modality; a modality with no route is `400 IMAGING_AI_NO_ROUTE`, not a silent drop.
- **One dispatch per study** — dispatching the same order twice returns the existing dispatch, so a retry cannot send the same study twice.
- **No assumed delivery** — the dispatch is `QUEUED` until the **connector** reports `SENT` or `FAILED` with a detail. The platform never marks its own work as delivered.
- **Event-driven hand-off** — `imaging.ai_dispatch_queued` carries the order, modality and accession, so a connector can consume it without polling.

## 4. Gates 1-12

| Gate | Result | Evidence |
|---|---|---|
| 1 Functional completeness | PASS (partial) | `imagingAiRoutingCoverage` green; DICOM transfer, DICOMweb, result ingestion owed |
| 2 Zero-stub | PASS | no stubs |
| 3 Types | PASS | `compileKotlin` + `compileIntegrationTestKotlin` |
| 4 Lint + format | PASS | `ktlintCheck` clean |
| 5 Tests | PASS (local) | `integrationTest` BUILD SUCCESSFUL 11m39s (second slice) - 130 PIT, 0 failures; `test jacocoTestReport jacocoTestCoverageVerification` BUILD SUCCESSFUL - 57 unit, 0 failures; JaCoCo instruction 84.85% (>=0.80) |
| 6 Accessibility | PASS | no UI |
| 7 Design system | PASS | no UI |
| 8 Contracts | PASS | OpenAPI regenerated; client stamped `5cd447a6…` |
| 9 Data | PASS | `V122` additive; one dispatch per order; unique route per (hospital, modality, listing) |
| 10 Audit | PASS | route and dispatch record the actor; result carries the connector's detail |
| 11 Docs | PASS | this report; LEDGER row |
| 12 Exit item | PASS (partial) | 08.08's imaging slice |

## 5. Tests

Named PIT **`imagingAiRoutingCoverage`** (full chain: 127 PIT + 57 unit, 0 failures; JaCoCo 84.85%):

1. A route to a listing that is not installed → 400 `LISTING_NOT_INSTALLED`.
2. After install, a CT route is configured.
3. A CT order dispatches once → `QUEUED` with the destination AE.
4. Dispatching the same order again returns the **same** dispatch (idempotent per study).
5. An MR order with no route → 400 `IMAGING_AI_NO_ROUTE`.
6. The connector reports `SENT`; the dispatch leaves the `QUEUED` queue.

## 6. What is still owed

- **The DICOM transfer** — C-STORE (or DICOMweb STOW-RS) is performed by the connector, not the platform. A DICOM conformance statement per vendor is certification content.
- **Study identity** — routing keys on the radiology order (modality + accession). Matching the modality's actual StudyInstanceUID arrives with the connector.
- **Result ingestion** — AI findings would come back as a report draft or a structured finding; neither is modelled, and inventing a vendor payload shape would be worse than waiting for one.
- **DICOMweb / WADO-RS viewer hand-off** — the viewer integration is 02.05's Orthanc/OHIF deployment, which is still owed there.
- **Priority and turnaround** — a `STAT` study and a routine study queue identically today.

## 7. Deviations

- **A queued dispatch, not an inline call.** Calling the vendor synchronously inside the study-completion request would put a network hop to a third party in the clinician's path and lose the work on timeout. The queue plus connector report is the only shape where "sent" means sent.
- **The install is the entitlement check.** A published listing is not permission to receive this hospital's studies; the install is.

## 8. Second slice: priority and result ingestion

Two more owed items are built (`V126`).

- **Priority** — a dispatch carries the radiology order's priority, and the queue is ordered **STAT first**, then by age. A `STAT` study no longer waits behind routine work.
- **Result ingestion** — `POST /api/v1/imaging/ai/dispatches/{id}/findings {summary, confidence, critical}` stores what the connector's model reported. A finding is refused before the connector has reported delivery (`IMAGING_AI_FINDING_BEFORE_DELIVERY`), and confidence outside 0..1 is refused. `imaging.ai_finding_recorded` was added to the catalog (71 → 72; both exact-count guards updated).

The platform still does not interpret the image: summary + confidence + critical flag is the minimum a radiologist needs to triage, and it is stored as the connector wrote it.

**PIT additions:** a finding before delivery is refused; after the connector reports `SENT`, a finding is stored with its confidence and listed against the dispatch.

**Still owed:** the DICOM transfer itself (connector-side, with a per-vendor conformance statement), StudyInstanceUID matching, and DICOMweb/WADO viewer hand-off (02.05).
## StudyInstanceUID matching

The owed list named "StudyInstanceUID matching" next to the external DICOM transfer. The platform recorded a
study's UID but never checked it against anything: two orders could claim the same UID, and a connector
holding only a UID had no way to reach its order.

- **One UID is one study.** `completeStudy` now refuses a UID already attached to another order
  (`STUDY_UID_ALREADY_LINKED`) and an order that already has one (`RAD_ORDER_ALREADY_HAS_STUDY`). Two
  worklists claiming the same UID is a disagreement; guessing which is right attaches images to the wrong
  patient.
- **The UID finds its order.** `GET /radiology/studies?studyInstanceUid=…` returns the order, hospital and
  completion time, or `STUDY_UID_NOT_FOUND` - the direction a connector needs.

**PIT `studyUidMatchingCoverage`:** a study completes against order A and the UID resolves back to A with its
hospital; the same UID on order B is refused (400, `STUDY_UID_ALREADY_LINKED`); an unknown UID is refused
(400, `STUDY_UID_NOT_FOUND`) rather than silently created.

**Still owed in 08.07:** the DICOM transfer itself (connector-side, with a per-vendor conformance statement)
and the DICOMweb/WADO viewer.