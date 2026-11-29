Two more of 08.07's owed items: **priority** and **result ingestion** (`V126`).

## What is built

| Deliverable | How |
|---|---|
| Priority | A dispatch carries the radiology order's priority; the queue is ordered **STAT first**, then by age. A STAT study no longer waits behind routine work |
| Result ingestion | `POST /api/v1/imaging/ai/dispatches/{id}/findings {summary, confidence, critical}` stores what the connector's model reported |
| Guards | A finding before the connector reports delivery → `IMAGING_AI_FINDING_BEFORE_DELIVERY`; confidence outside 0..1 → `IMAGING_AI_FINDING_CONFIDENCE_INVALID` |
| Event | `imaging.ai_finding_recorded` added to the catalog (71 → 72; both exact-count guards updated) |

The platform still does not interpret the image. Summary + confidence + critical flag is the minimum a radiologist needs to triage, and it is stored exactly as the connector wrote it — no normalisation, no inferred severity.

## Tests

PIT additions: a finding before delivery is refused; after the connector reports `SENT`, a finding is stored with its confidence and listed against the dispatch. The catalog count guards caught the new event type, as they did for the dispatch event.

## What this does not include

The DICOM transfer itself (connector-side, with a per-vendor conformance statement), StudyInstanceUID matching, and DICOMweb/WADO viewer hand-off (still owed under 02.05). Section stays at **SECTION REVIEW**.

Full chain: see CI on this PR.
