Builds the marketplace: listings, the certification gate, install with a flat fee, and revocation that actually stops a running agent.

## The commercial model, recorded

The section was externally gated on the business decision. **Owner decision 2026-11-29 (SC-14): flat listing fee, 0% revenue share.** That is what the code encodes — there is no commission arithmetic to get wrong, and the decision is in the ledger rather than a config knob that could silently change what a partner was promised.

## What is built

| Deliverable | How |
|---|---|
| Listing types | `AI_AGENT`, `SPECIALTY_PACK`, `DEVICE_CONNECTOR`, `PAYMENT_INTEGRATION`, `ANALYTICS_PACK`, `COUNTRY_MODULE`; anything else → 400 |
| Review + certification | `IN_REVIEW → CERTIFIED → PUBLISHED`, `REVOKED` terminal. Certification requires a recorded **security gate**, and an AI-agent listing also needs a **passing eval run** (the 05.02/08.02 registry) |
| Security gate | `PASSED`/`FAILED` with reviewer notes — the gate certification reads |
| Flat-fee licensing | Charged once per install, recorded on the install row; 0% rev-share, so no commission row exists to drift |
| Revocation | **One transaction**: listing `REVOKED`, every install `REVOKED`, and the linked agent **suspended via the 08.02 kill switch** — the next invocation is refused, no sweep to wait for |
| Install idempotency | Re-installing an active listing returns the existing install instead of double-charging |

## Tests

`marketplaceCoverage`: certify without a gate → 400; gate → certify → publish; install charges 500 flat and the agent runs; **revoke → listing and installs revoked, and the agent's next invocation returns `AGENT_NOT_ACTIVE`**; a revoked listing cannot be installed.

## What this does not include

Human content review of what is being listed (the platform records the decision, it does not make it), marketplace search/ratings, invoicing the fee (that belongs with `exp:E4` and the AR path), upgrading an install to a new version, country-module gating, and the portal UI. Section lands at **SECTION REVIEW** with those named.

Full chain: see CI on this PR.
