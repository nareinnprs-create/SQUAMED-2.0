The section's own words are "enforced by platform, not by trust". This builds the enforcement half — the half that makes "governed" mean something.

## What is built

| Deliverable | How |
|---|---|
| Identity | An agent belongs to an app (08.01); the app's API key carries the scope. The agent has no credential of its own to leak |
| Tool registry, enforced | The tool must exist in the platform registry **and** in the agent's allow-list; both checked on every call. An unknown tool is a 400 at registration |
| Eval gate | Stays `DRAFT` and cannot run until a `PASS` eval run exists for `agent:<code>` — the 05.02 harness reused, not a second gate |
| Kill switch | `suspend` blocks the very next invocation, no redeploy, no agent cooperation |
| Cost cap | Per-agent daily budget in Redis; the call that would exceed it is refused |
| Event subscriptions | Validated against the event catalog at registration, so an agent cannot subscribe to an event that does not exist |
| Audit | Every invocation that reaches the platform is recorded with tool, status, detail and cost |

## A gap found and closed

Recording an agent eval was **impossible**: `AiGovernanceService.CAPABILITIES` only knew `chat, command, scribe, report`. The eval gate would have been unenforceable. Added `agent` so third-party evals land in the same registry as the platform's own capabilities, rather than a second one.

## Tests

PIT `agentSdkCoverage`: unknown tool refused at registration; DRAFT agent cannot invoke; activation refused without an eval run and granted after a passing one; out-of-allow-list tool refused for an active agent; `create_task` creates a **real** task visible in the task engine; the daily cap stops the third call; `suspend` blocks the next call; invocations recorded.

## What this does not include

Knowledge and memory stores, actual event delivery to third parties (same missing subscriber as 08.01's webhooks), process-level sandboxing of tool execution, the dual security review the section graph requires, generated client libraries, and real provider cost accounting (the cap uses a flat 0.01/call — predictable, and named `costUsd` rather than pretending to be a measured bill).

Section lands at **SECTION REVIEW** with those named.

Full chain: see CI on this PR.
