# Section 08.02 - Agent SDK (chunk 8)

**Verdict: SECTION REVIEW — the governance core is built and green; knowledge/memory, event delivery, sandboxed tool isolation, client libraries and the dual security review remain.**

## 1. Scope

Per `21-CHUNK8-SECTIONS.md` 08.02: *"Third-party governed agents: identity, scoped permissions, tool registry, knowledge, memory, policies, event subscriptions, audit, eval requirements — enforced by platform, not by trust; sandboxed tool access, cost caps, kill switch per third-party agent. Dual review (security)."*

This slice builds the enforcement half — the half that makes the word "governed" true. An agent that is trusted to police itself is not governed.

## 2. Key artifacts

**Migration `V118`**: `ecosystem.third_party_agent` (app, code, declared tools/events, daily cost cap, status, suspension reason), `ecosystem.agent_invocation` (every attempt that reached the platform), `agent-sdk:read|manage:agent`.

**Backend**
- `ecosystem/domain/AgentSdkEntities.kt`, `repository/AgentSdkRepositories.kt`.
- `ecosystem/service/AgentSdkService.kt` — registration validation, eval gate, kill switch, cost cap, invocation, one real tool.
- `ecosystem/api/AgentSdkController.kt` — 6 endpoints under `/api/v1/agent-sdk`.
- `AiGovernanceService.CAPABILITIES` — gained `agent`, so a third-party agent's eval can be recorded in the same registry as the platform's own capabilities.

## 3. Gap closure

- **Identity + scoped permissions** — an agent belongs to an app (08.01), and the app's API key carries `agent-sdk:manage:agent`. The agent has no credential of its own to leak.
- **Tool registry, enforced** — a tool must exist in the platform registry (`ping`, `create_task`) *and* be in the agent's declared allow-list. Both checks run on every call; declaring a tool the registry does not have is a 400 at registration.
- **Eval requirements** — an agent stays `DRAFT` and cannot run until a `PASS` eval run exists for `agent:<code>` in that hospital. This is the 05.02 harness reused, not a new gate.
- **Kill switch** — `suspend` takes effect on the very next invocation, with no redeploy and no agent cooperation.
- **Cost cap** — a per-agent daily budget in Redis; the call that would exceed it is refused (`AGENT_COST_CAP_REACHED`).
- **Audit** — every invocation that reaches the platform is recorded with tool, status, detail and cost.
- **Event subscriptions** — declared events are validated against the event catalog at registration, so an agent cannot subscribe to an event that does not exist.

## 4. Gates 1-12

| Gate | Result | Evidence |
|---|---|---|
| 1 Functional completeness | PASS (partial) | `agentSdkCoverage` green; knowledge/memory, event delivery, SDK clients, dual review owed |
| 2 Zero-stub | PASS | no stubs |
| 3 Types | PASS | `compileKotlin` + `compileIntegrationTestKotlin` |
| 4 Lint + format | PASS | `ktlintCheck` clean |
| 5 Tests | PASS (local) | `integrationTest` BUILD SUCCESSFUL 12m35s - 123 PIT, 0 failures; `test jacocoTestReport jacocoTestCoverageVerification` BUILD SUCCESSFUL - 57 unit, 0 failures; JaCoCo instruction 84.86% (>=0.80) |
| 6 Accessibility | PASS | no UI |
| 7 Design system | PASS | no UI |
| 8 Contracts | PASS | OpenAPI regenerated; client stamped `7d2c9193…` |
| 9 Data | PASS | `V118` additive; agent bound to one app and therefore one hospital |
| 10 Audit | PASS | every invocation recorded; suspend records the reason and actor |
| 11 Docs | PASS | this report; LEDGER row; chunk-08 FINAL |
| 12 Exit item | PASS (partial) | 08.08's pilot needs a governed agent to install |

## 5. Tests

Named PIT **`agentSdkCoverage`** (full chain: 123 PIT + 57 unit, 0 failures; JaCoCo 84.86%):

1. Registration validates tools against the registry (unknown tool → 400) and events against the catalog.
2. A `DRAFT` agent cannot invoke.
3. Activation without an eval run → `400 AGENT_EVAL_REQUIRED`; after a passing eval run → `ACTIVE`.
4. A tool outside the allow-list → 400, even for an active agent.
5. `create_task` creates a **real** task, visible in the task engine.
6. The daily cap stops the third call at 0.01 per call and a 0.02 cap.
7. `suspend` blocks the very next invocation (`AGENT_NOT_ACTIVE`).
8. Invocations are recorded.

## 6. What is still owed

- **Knowledge and memory** — the platform has no per-agent knowledge store or conversation memory; both are contract lines, not implementation details.
- **Event delivery** — subscriptions are declared and validated, but nothing dispatches domain events to a third party yet (the webhook subscriber from 08.01 is the same missing piece).
- **Sandboxed tool access** — tools run in-process with the platform's own services. Real isolation (separate process, egress control, resource limits) is a security review item.
- **Dual security review** — the section graph requires two independent reviews of this surface; that is a human activity.
- **Client libraries (SDKs)** — the OpenAPI contract is stable enough to generate them; the generators are not wired.
- **Real cost accounting** — the cap uses a flat 0.01 per call. A provider would report actual usage, and the cap should use that.

## 7. Deviations

- **The cap is a flat per-call cost.** Estimating provider spend before the call is guesswork; charging a fixed rate is predictable and honest, and the field is named `costUsd` rather than pretending to be a measured bill.
- **`agent` added to the governance capabilities.** Recording an agent eval was impossible because the registry only knew chat/command/scribe/report. Extending it keeps one eval registry instead of a second one for third parties.

## 8. Second slice: knowledge and memory

Both were contract lines with no implementation. They are now built and bounded (`V129`).

- **Knowledge** — `POST /api/v1/agent-sdk/agents/{id}/knowledge {key, content}` stores grounded material, keyed so a document can be replaced by name rather than duplicated. Bounded at **20 000 characters per entry** and **200 entries per agent**; a `DRAFT` agent cannot be given knowledge because it is not running.
- **Memory** — `POST /api/v1/agent-sdk/agents/{code}/memory {sessionKey, role, content}` appends a turn; the window is trimmed to the **newest 50 turns per session** on write, and `role` is restricted to `user` / `assistant` / `system`.

Both bounds are the point: an agent that can grow either store without limit is a storage and privacy problem with a friendly name.

**PIT `agentKnowledgeMemoryCoverage`:** a draft agent is refused; the same key replaces rather than duplicates; 20 001 characters is refused; 55 memory turns leave exactly 50 with the newest kept and the oldest dropped; an invalid role is refused.

**Event subscriptions:** declared and validated against the catalog (slice 1), and delivery now exists — the **app's webhook** (08.01) is the transport. The platform does not auto-create a webhook from an agent's declaration; the app owner subscribes explicitly, which keeps "what leaves the building" a decision rather than a side effect.

**Still owed:** process-level sandboxing of tool execution, the dual security review the section graph requires, generated client libraries, and real provider cost accounting.