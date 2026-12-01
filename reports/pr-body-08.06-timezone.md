The period fix used the **server's** zone for every tenant. A group in Doha and Singapore has two Decembers, so "December" has to mean the hospital's December.

## What is built

| Deliverable | How |
|---|---|
| Zone-aware windows | `Periods.monthWindow(period, zone)` / `dayWindow(from, to, zone)`; `Periods.zoneOf(name)` resolves an IANA id, falls back to the server zone for blank/unparseable |
| Where it applies | BI KPIs, benchmark, ESG, finance posting windows, and group procurement spend — each uses **that hospital's** zone |
| Procurement | Computes a window per hospital instead of one for the group, and reads the orders once for both the per-hospital rows and the vendor totals (it queried twice before) |
| Validation | `timezone` was a hospital column that was never checked; an unresolvable name silently behaved as UTC. Create and update now refuse it with `HOSPITAL_TIMEZONE_INVALID` |

## Tests

`PeriodsTest` grows to 7:

- the same period is an **11-hour-different window** in `Asia/Qatar` (UTC+3) and `Pacific/Kiritimati` (UTC+14)
- a day window honours the zone it is given
- an unknown, blank or null zone falls back to the server zone

`hospitalTimezoneCoverage` (PIT): a hospital created with `Asia/Qatar` returns it; `Mars/Olympus_Mons` is refused on **create and update** with `HOSPITAL_TIMEZONE_INVALID`; a valid change to `Pacific/Kiritimati` sticks.

## What the PIT cannot prove, and why

The window *selection* only differs between zones near a month boundary. An integration test asserting it would pass 29 days a month and fail the rest — so it is covered by unit tests, and the wiring is one call per service. That is exactly the shape the original defect had, which is why it survived; naming it is more useful than a test that lies.
