The owed list ended with "and the portal UI": the marketplace was API-only, so a hospital admin could not see what was certified, what it cost, or what was installed without curl.

## What is built

| Deliverable | How |
|---|---|
| Page | `/(app)/marketplace` — listings with type, version, status badge and fee; installed list with the **fee charged** and **Upgrade**; sidebar entry beside Developer |
| Install | Enabled only for `PUBLISHED` — the server refuses anything else, so the button does not offer it |
| Submit | A dialog that enters review; it does not publish. Nothing here skips a gate |
| Payload | `buildListingPayload` trims, defaults the version, uppercases the currency, and sends a non-numeric fee as `0` rather than `NaN` |
| Accessibility | axe scans `/marketplace` via `AXE_ONLY_ROUTES`; the visual baseline still has to come from the Linux runner, so the route joins that set only when one exists |

## Tests

8 in `marketplace.test.tsx`:

- payload building (trim, version default, currency case) and the bad-fee case
- `canInstall` only for published; status badge mapping
- four interactions: list with the draft's Install disabled, install POST with the hospital, fee shown + upgrade POST, submit payload

Full frontend suite: **153 tests**. Typecheck, lint, production build and axe all green locally.

## What 08.03 still owes

Human content review — the platform records the decision, it does not make it — and invoicing the listing fee (`exp:E4`, the payment gateway).
