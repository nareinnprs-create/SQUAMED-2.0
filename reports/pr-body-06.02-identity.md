The owed list said it plainly: "there is no user↔employee link in the platform, so the RMP is verified as a **record**". A record nobody owns can be attached to a consult by any doctor.

## What is built

| Deliverable | How |
|---|---|
| Link | `V137` adds `master_data.employee.user_id`, unique per hospital where set — one login claims one employee |
| Claim / release | `POST /master-data/employees/{id}/user`, `DELETE` the same; a second claim for the same login → `EMPLOYEE_USER_ALREADY_LINKED` |
| Binding | `verifyRmp` now takes the consulting doctor: once claimed, only that person may consult under the licence (`TELEMEDICINE_RMP_USER_MISMATCH`) |
| Visibility | `ConsultView.rmpUserLinked`, so an unclaimed record is visible in the list rather than assumed safe |

## The deliberate limit

An unclaimed record is still usable, exactly as before. Requiring every hospital to claim its staff before telemedicine works is a **rollout decision, not a code fix** — and the flag now makes that decision measurable instead of invisible. Same restraint as the procurement award workflow and the unrealised-gain posting.

## Test

`telemedicineIdentityCoverage`:

- unclaimed → consult scheduled, `rmpUserLinked: false`
- claimed by doctor A → `true`, and A may consult
- doctor B is refused with `TELEMEDICINE_RMP_USER_MISMATCH`
- A cannot claim a second employee
- unlink releases the record

The existing `telemedicineGuidelineCoverage` still passes unchanged: an unclaimed employee behaves as it always did.

## What 06.02 still owes

Video transport (`exp:E9`) and the payment link (`exp:E4`) — both vendor contracts.
