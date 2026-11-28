The handover listed 6 blockers but 14 sections are open. The five chunk exits were missing — they are SECTION REVIEW for a human reason, not a code reason, and a handover that undercounts the open work is how work gets lost.

## What this adds

A table of the five chunk exits with **what closes each** and **who owns it**:

| Section | Owner |
|---|---|
| 01.12 | Clinical lead + ops: B2 sign-off, 24 h Android TV soak, 50/hr kiosk soak + printer paper-out |
| 02.09 | Lab manager/pathologist (2-week parallel run), chief pharmacist (5-day zero-variance count), clinical lead (interaction dataset), platform ops (Orthanc/OHIF), integration ops (Mirth channels) |
| 03.07 | Billing manager (2-week parallel run), finance lead (rate cards + tax profile), owner (go-live) |
| 04.09 | Ward leads (200-dose eMAR day, shadow runs pilot→ICU→OT), blood bank authority (report format), owner (go-live) |
| 05.08 | Clinical + product (200 recorded consults), procurement (provider contracts), ops (mic standard), clinical lead (2-week pilot) |

It also records that 05.08's two engineering-owed items — the adversarial permission-leak suite and the 500-sim agent rate — are **no longer owed**, because 05.02 built them.

## The claim is measured, not asserted

I did not want to write "the demos pass" without running them, so all seven were re-run against merged main today:

| Demo | Result |
|---|---|
| 01.12 chunk-1 exit | 41 / 41 |
| 02.09 chunk-2 exit | 41 / 41 |
| 03.07 chunk-3 exit | 28 / 28 |
| 04.09 chunk-4 exit | 47 / 47 |
| 05.08 chunk-5 exit | 24 / 24 |
| 06.09 chunk-6 exit | 28 / 28 |
| 07.11 chunk-7 exit | 32 / 32 |

**241 checks, 0 failures**, after a session that changed `EncounterService`, the AI/BI/scribe/telemedicine gates, the `/api/**` interceptor, audit verification and the shell's nav.

No code change; documentation only.
