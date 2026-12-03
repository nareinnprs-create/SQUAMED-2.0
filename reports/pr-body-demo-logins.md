You asked whether every department has its own login. The answer was **no** — and the reason it mattered is that a per-role demo was broken even once accounts existed.

## What was wrong

There were **no curated demo accounts**: only `admin@squamed.local`, and a database full of ~21,000 test doctors with generated emails. The demo scripts mint throwaway users (`c4-178...@test.local`).

Worse, the shell was not role-aware. Logging in as a nurse showed **every menu item**, and the dashboard answered with the raw exception:

```
Permission 'report:read:report' is required for AnalyticsController.overview(..)
```

The header also read **"Hospital: Unknown hospital"**, because it resolved the name from a platform-admin endpoint a hospital user cannot call.

## What this adds

| Deliverable | Detail |
|---|---|
| **17 demo accounts**, one per department | `scripts/seed-demo-users.ps1`, idempotent, verified by logging in |
| **Role-aware sidebar** | `visibleNavItems` now filters by the role's read permission as well as the plan's features |
| **Graceful refusal** | A 403 renders "Your role does not include this area." instead of a controller name |
| **Hospital name fixed** | The shell reads its own tenant's brand; `/entitlements/brand` no longer requires a plan permission to read a hospital's own name |
| **`docs/DEMO-LOGINS.md`** | The credentials table for the demo |

All 17 accounts share the password `Demo@12345`; the platform admin stays `admin@squamed.local` / `Admin@12345`.

## Verified in the browser

Logged in as `nurse@demo.squamed.local`:

- header: **Hospital: Squamed Demo Hospital**
- sidebar: **Task Inbox, Emergency, Communication, AI Assistant, AI Scribe, Settings** — not Billing, not the OT board, not Developer
- dashboard: "Your role does not include this area."

That is the difference between "here is a system" and "here is your desk".

## Honest limits

- **The demo hospital is empty.** Accounts exist; patients, beds, orders and appointments do not. A populated seed is the next piece.
- **Every role still lands on the dashboard.** For roles without reporting it says so politely, but the right behaviour is to land on the role's first module. Follow-up.
- Frontend suite: **157 tests**, typecheck and build green. Backend compiles; the brand permission relaxation is tenant-scoped identity data, not plan data.
