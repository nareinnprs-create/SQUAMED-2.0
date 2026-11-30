Each hospital buys on its own. The group could not answer two questions: what do we spend, and what are we about to buy twice.

## What is built

| Deliverable | How |
|---|---|
| `GET /group/{groupId}/procurement/spend?from&to&currency` | Purchase orders issued in the window, per hospital, converted to the reporting currency; vendor breakdown; group total |
| `GET /group/{groupId}/procurement/consolidation` | Open requisitions (`SUBMITTED`, `APPROVED`) aggregated by item across the group: quantity, hospital count, estimated value |
| Currency | Converted per hospital before summing, so a group total is never a sum of mixed currencies |
| Scope | Drafts excluded (not a commitment); `ORDERED` requisitions drop out (already placed) |

**Read-only on purpose.** A group award workflow — tender, split award, rebate — is a purchasing *policy*. Building one here would be a policy decision dressed up as code, and nobody has made that decision.

## Test

`groupProcurementCoverage`:

- A submits 10 gloves at 2, B submits and approves 15 at 2 → consolidation: **25 gloves, 2 hospitals, 50 QAR**
- a draft of 99 gloves does not move the number
- A approves and orders its 10 → group spend **20 QAR**, one order at A, none at B, one vendor bucket
- the consolidation drops to B's 15, because A's requisition is no longer open

## What this does not include

The international desk (forward cover/hedging), the translation reserve, and the award workflow above.

Full chain: see CI on this PR.
