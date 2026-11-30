The portal could register an app and issue keys. The two things a third-party integration actually lives on — webhook endpoints and agents — were API-only.

## What is built

| Deliverable | How |
|---|---|
| Webhook endpoints | List per app (URL, subscribed events, status); register a new one; open its **delivery log** — event type, status, attempts, last error |
| Agents | List per app (code, tools, daily cost cap, status); register one (code, name, tools, events, cap); **activate/suspend** from the row |
| Naming | `parseScopes` → `parseList`: scopes and event types are both one-line lists with the same separators |
| Gate | Activation still requires an eval run server-side — the button surfaces that gate, it does not bypass it |

A failing endpoint is now visible instead of only being retried into the void.

## Tests

4 more in `developer.test.tsx` (14 total):

- endpoints listed, deliveries opened and shown (including the last error)
- endpoint registration payload (parsed event types)
- agent registration payload (tools, events, numeric cap)
- suspend hits `/agents/{id}/suspend`, activate hits `/agents/{id}/activate`

Typecheck, lint, production build and the axe scan on `/developer` all pass locally.

## What this leaves

08.01 is now complete except for what is genuinely external: the dual security review of the agent sandbox, and the third-party pilot 08.08 needs.
