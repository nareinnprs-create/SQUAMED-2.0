Second slice of 08.01: the two owed items that were pure platform work — **webhooks** and a **self-service sandbox**.

## What is built

| Deliverable | How |
|---|---|
| Webhooks | An app subscribes to catalog event types; each delivery is **HMAC-SHA256 signed over the exact body** (`X-Squamed-Signature: sha256=…`), recorded per attempt, retried up to 3 times |
| Independent bridge | Its own Kafka consumer group (`…-webhook`) and cursor, so it sees every event regardless of the notification bridge |
| Sandbox | `POST /api/v1/developer/sandbox` creates a real hospital flagged `sandbox` and seeds it through 06.08's `SandboxService` — a sandbox cannot drift into something production does not run |

## The test that matters

`webhooksAndSandboxCoverage` stands up a **local HTTP receiver**, registers it, creates a patient, waits for the `patient.created` delivery, then **recomputes the HMAC from the received body** and asserts it matches the header. A webhook that arrives but cannot be verified is not a webhook — the signature is the only thing that lets a receiver trust the payload.

Also: an event type outside the catalog is a 400 at registration, and the sandbox reports the seeded count plus a sample `SBX-` MRN.

## Deviation recorded, not hidden

The signing secret must be readable to compute the HMAC, so it is stored **as issued** rather than hashed. At-rest encryption via a KMS is owed; naming the column `secret` would have implied it was protected when it is not.

## What this section still owes

SDK generation, the portal UI, OAuth authorization-code clients, and the certification pipeline — the last of which now has 08.03's marketplace to certify into, so it is the next slice.

Full chain: see CI on this PR.
