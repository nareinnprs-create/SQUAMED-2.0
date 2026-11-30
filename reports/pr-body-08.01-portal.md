The platform had an API and no way for a hospital's integration owner to use it without curl. This adds the developer portal: accounts, apps, and keys.

## What is built

| Deliverable | How |
|---|---|
| Page | `/(app)/developer` — developer accounts, apps, and the keys of the selected app; sidebar entry added |
| Register account / app | Modals over house components (Card, Table, Badge, Input, Select, Modal, EmptyState) |
| Scopes | Typed as one line, parsed on submit (commas, semicolons or whitespace; blanks and duplicates dropped) |
| Keys | Issue shows the secret **once** with an explicit warning, then only the prefix is listed; revoke disabled unless ACTIVE; badges for active / revoked / expired |
| Pure helpers | `parseScopes`, `buildAppPayload` (trims, omits an empty description), `credentialBadge` — tested without a browser |
| Accessibility | The page joins the axe scan via `AXE_ONLY_ROUTES`; the visual set is unchanged because its baselines must come from the gate's Linux runner |

## Tests

10 in `developer.test.tsx`: the three helpers, plus list → keys, register an app with parsed scopes, and issue → secret shown once → revoke. Full frontend suite: **136 tests, 0 failures**.

## Two harness facts this slice had to learn

Both are recorded in the test:

1. Modals render through a portal into `document.body`.
2. They stay mounted — hidden with `display: none` — when closed, so a label lookup by text finds the *closed* modal's field first. Queries are scoped to the dialog by title.

The first version of these tests silently typed into the account form and then asserted a disabled button; that is exactly the kind of false pass a scoped query prevents.

## What this does not include

OAuth `authorization_code` and its consent screen — the next slice, which the portal now exists to host — and webhook/agent management in the portal.
