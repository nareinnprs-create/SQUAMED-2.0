The accessibility gate scanned **15 routes**. The app has 32 pages. The rest were never checked — so a `critical` violation could sit on `/billing` for months without CI noticing.

## What changed

`AXE_ONLY_ROUTES` now covers every authenticated page the shell exposes: ai, announcements, audit, billing, communication, empi, hospital-config, integrations, laboratory, master-data, orders, pharmacy, radiology, scribe, settings, tasks, workflow (plus developer and marketplace from earlier). The visual-regression set is unchanged — it still needs Linux-produced baselines.

Two fixtures were added so `/settings` can render at all: `/auth/mfa/setup` and `/auth/me` return shapes, not `[]`. Without them the page throws and the shell never appears, which is why the route would otherwise have been silently dropped.

## What it found — 5 serious/critical defects, all fixed

| Route | Rule | Cause |
|---|---|---|
| `/audit`, `/empi`, `/tasks` | `select-name` (**critical**) | The design-system `Select` used with no `label` and no `aria-label` — a filter with no accessible name |
| `/billing`, `/pharmacy` | `color-contrast` (**serious**) | The active tab button: `--sq-primary` (#087F7A) on `--sq-primary-soft` (#dae9e7) at 13px = **3.88:1**, needs 4.5:1 |

The tab fix keeps the tint and border as the active cue and sets the label to `--sq-fg`. The select fix adds `aria-label` at the three call sites — the component still allows an unlabelled select, which is a design-system gap worth closing separately.

## Result

`Gate 6 PASSED — zero serious/critical violations (7 non-blocking)`, up from 15 routes to 32. The remaining 7 are moderate/minor: `landmark-one-main` and `region` on `/` and `/login`, `empty-table-header` on `/integrations` and `/radiology`, and a `heading-order` skip on `/radiology`.

Frontend suite unchanged at **153 tests**; typecheck and production build green.

## Not fixed, deliberately

The 7 non-blocking findings are recorded above rather than silently accepted. The design-system `Select` accepting no accessible name is the one worth a follow-up: every new page can repeat the mistake.
