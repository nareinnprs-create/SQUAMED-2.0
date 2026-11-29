The bracketed constraint in the section graph is the design: *"Squamed builds no imaging models"*. So this builds the routing decision and the hand-off, not an inference path.

## What is built

| Deliverable | How |
|---|---|
| Marketplace-backed | An imaging AI is a listing of type `IMAGING_AI`; it must be certified and published before it can be routed to |
| Entitlement before routing | A route requires the listing to be **installed and active at that hospital** — routing to a vendor with no contract is refused (`LISTING_NOT_INSTALLED`) |
| Per-modality routing | A study goes to the route matching its modality; an unrouted modality is `400 IMAGING_AI_NO_ROUTE`, not a silent drop |
| One dispatch per study | Dispatching the same order twice returns the existing dispatch — a retry cannot send the same study twice |
| No assumed delivery | The dispatch stays `QUEUED` until the **connector** reports `SENT`/`FAILED` with a detail. The platform never marks its own work delivered |
| Event hand-off | `imaging.ai_dispatch_queued` carries order, modality and accession, so a connector can consume it without polling |

## Why a queue and not an inline call

Calling the vendor synchronously inside the study-completion request would put a network hop to a third party in the clinician's path and lose the work on timeout. A queued dispatch with a connector-reported outcome is the only shape where "sent" means sent.

## Tests

`imagingAiRoutingCoverage`: route refused without an install; route configured after install; CT order dispatches once with the destination AE; the same order does not dispatch twice; MR with no route → 400; connector reports `SENT` and the dispatch leaves the queue.

## What this does not include

The DICOM transfer itself (connector-side, with a per-vendor conformance statement), StudyInstanceUID matching, AI result ingestion (no vendor payload shape to model), DICOMweb/WADO viewer hand-off (still owed under 02.05's Orthanc/OHIF), and STAT-versus-routine priority. Section lands at **SECTION REVIEW**.

Full chain: see CI on this PR.
