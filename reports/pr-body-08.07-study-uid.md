The owed list named "StudyInstanceUID matching" next to the external DICOM transfer. The platform recorded a study's UID but never checked it against anything: two orders could claim the same UID, and a connector holding only a UID had no way to reach its order.

## What is built

| Deliverable | How |
|---|---|
| One UID is one study | `completeStudy` refuses a UID already attached to another order (`STUDY_UID_ALREADY_LINKED`) and an order that already has one (`RAD_ORDER_ALREADY_HAS_STUDY`) |
| UID → order | `GET /radiology/studies?studyInstanceUid=…` returns the order, hospital and completion time, or `STUDY_UID_NOT_FOUND` |

Two worklists claiming the same UID is a disagreement; guessing which is right attaches images to the wrong patient, so it is refused rather than resolved.

## Test

`studyUidMatchingCoverage`:

- a study completes against order A, and the UID resolves back to A with its hospital
- the same UID on order B → 400 `STUDY_UID_ALREADY_LINKED`
- an unknown UID → 400 `STUDY_UID_NOT_FOUND`, not silently created

## What 08.07 still owes

The DICOM transfer itself — connector-side, with a per-vendor conformance statement — and the DICOMweb/WADO viewer.
