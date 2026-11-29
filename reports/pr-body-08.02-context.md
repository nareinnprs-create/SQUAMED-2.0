Two contract lines from 08.02 that had no implementation: **knowledge** and **memory**. Both are now built and bounded (`V129`).

## What is built

| Deliverable | How |
|---|---|
| Knowledge | `POST /agents/{id}/knowledge {key, content}` stores grounded material, keyed so a document is **replaced by name**, not duplicated. Bounded at 20 000 chars per entry and 200 entries per agent |
| Memory | `POST /agents/{code}/memory {sessionKey, role, content}` appends a turn; the window is trimmed to the **newest 50 per session** on write; `role` restricted to `user`/`assistant`/`system` |
| Gate | A `DRAFT` agent cannot be given knowledge or memory — it is not running |

Both bounds are deliberate: an agent that can grow either store without limit is a storage and privacy problem with a friendly name.

## Event subscriptions, resolved honestly

The declaration was already validated against the event catalog. Delivery now exists — the **app's webhook** (08.01) is the transport. The platform does **not** auto-create a webhook from an agent's declaration: the app owner subscribes explicitly, so "what leaves the building" stays a decision rather than a side effect.

## Tests

`agentKnowledgeMemoryCoverage`:

1. Draft agent → knowledge refused.
2. Same key replaces rather than duplicates; content updated.
3. 20 001 characters → `AGENT_KNOWLEDGE_TOO_LARGE`.
4. 55 memory turns → exactly 50 kept, newest `turn 54`, oldest `turn 5`.
5. Invalid role → 400.

## What this does not include

Process-level sandboxing of tool execution, the dual security review the section graph requires, generated client libraries, and real provider cost accounting (the cap still uses a flat 0.01/call).

Full chain: see CI on this PR.
