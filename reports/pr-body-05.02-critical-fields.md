The critical-field gate (`critical_field_errors`, zero tolerance) had nothing to count. A correction stored the two drafts and `chars_changed`, so a corrected dose and a reworded sentence were indistinguishable — the section report said exactly that.

## What is built

| Deliverable | How |
|---|---|
| Storage | `V135` adds `changed_sections` and `critical` to `scribe.draft_correction` |
| Section diff | `DraftDiff` splits the draft on its own SOAP headers (`CHIEF COMPLAINT`, `SUBJECTIVE`, `OBJECTIVE`, `ASSESSMENT`, `PLAN`) and compares each body |
| Critical test | A correction is critical when a changed section's **clinical measures** differ — numbers carrying a unit (`mg`, `ml`, `mmol`, `mmHg`, `C`, `%`, …) |
| Wiring | `ingestScribeCorrections` passes the flag into the eval case; `EvalDatasetView` exposes `criticalCases` |
| Gate note | Rewritten to say what it measures, rather than what it hopes |

**The honest limit, written on the gate:** "counts correction cases where a dose or a measurement had to be fixed; still advisory because a reworded drug name is not detected." A draft that invented a dose and one that typo'd it remain indistinguishable in free text. Naming that beats leaving a zero-tolerance gate that silently counts nothing.

## Tests

`DraftDiffTest` (7 unit):

- section naming; the chief complaint is a field of its own
- a corrected measurement (`140/90` → `160/95 mmHg`) is critical
- a corrected dose (`500 mg` → `250 mg`) is critical
- rewording with the same numbers is **not** critical
- added prose without numbers is **not** critical
- identical drafts change nothing

`scribeCriticalFieldCoverage` (PIT): three edits of one session — first draft, dose corrected, prose reworded — then ingest the last two: **2 cases, 1 critical**.

## Contract

`EvalDatasetView` gained `criticalCases`, so the OpenAPI snapshot and the generated client/SDK were regenerated. The contract test caught the drift before I did — `openApiSnapshotMatchesLiveContract` failed on the first full run, which is the gate working rather than a nuisance.