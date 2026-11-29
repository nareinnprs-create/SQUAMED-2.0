Closes 08.01's "certification pipeline" and 08.03's "review + certification pipeline". `publish` no longer rests on a security gate alone.

## What is built (`V128`)

| Deliverable | How |
|---|---|
| Certification record | `ecosystem.certification`, one row per **(listing, version)** |
| Checklist | `security_review`, `eval_passed`, `docs_complete`, `support_contact` — recorded as a map; `PASSED` only when every one is true |
| Unknown criterion | `CERTIFICATION_CRITERION_UNKNOWN` — a typo cannot silently certify nothing |
| Publish gate | `publish` refuses a listing without a `PASSED` certificate **for the version being published** (`LISTING_CERTIFICATION_REQUIRED`) |
| Per-version | A v2 needs its own certificate. Inheriting v1's approval is exactly how a regression ships under an old signature |

## Tests

`certificationPipelineCoverage`:

1. Publish with no certificate → 400 `LISTING_CERTIFICATION_REQUIRED`.
2. A failed criterion → `FAILED`, the failing criterion is recorded, publishing still blocked.
3. An unknown criterion → 400.
4. All four pass → `PASSED`, publish succeeds.
5. A v2 listing without its own certificate → blocked.

Three existing marketplace PITs were updated to certify before publishing — the gate is real, so their setups had to satisfy it rather than the gate being relaxed to keep them green.

## What this does not include

SDK generation, the portal UI, and OAuth authorization-code clients (08.01); human content review and fee invoicing (`exp:E4`) for 08.03. Those stay named.

Full chain: see CI on this PR.
