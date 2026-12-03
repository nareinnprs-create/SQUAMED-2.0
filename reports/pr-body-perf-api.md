## What you reported

Clicks taking minutes. Measured against the running stack, before any change:

| Endpoint | Before |
|---|---|
| `GET /api/v1/patients?page=0&size=20` | **22,120 ms** |
| `GET /api/v1/patients?query=a` | ~5,300 ms |
| `GET /api/v1/notifications` | 3,059 ms |
| `GET /api/v1/analytics/overview` | 2,819 ms |

The frontend was not the problem. The API was.

## Root causes

1. **The patient list had no paging.** `GET /patients` ignored `page`/`size`, called `findAll()` and filtered in memory. On this dev database — 68,668 patients, because the integration suite has been creating them for weeks — one page of 20 cost 22 seconds.
2. **Patient search used `lower(col) LIKE '%term%'`**, which no btree index can serve. The existing indexes are `(last_name, first_name)` and `(phone)`, both useless for a leading wildcard.
3. **Notifications loaded the recipient's entire history** (16,507 rows) and sorted it in memory. The bell shows the newest few.
4. **No index for `(recipient_id, created_at DESC)`**, so every read sorted.

## What changed

| Fix | Effect |
|---|---|
| `PatientRecordRepository.findActivePage(hospitalId, pageable)` — paged in SQL, `merged_into IS NULL` in the query | list is now one indexed page |
| `GET /patients?page=&size=` honoured (default 20, max 100) | the parameter the UI was already sending finally does something |
| Query shorter than 2 characters is treated as no filter | a one-character search matched most of the table |
| Trigram GIN indexes (`V140`) on `lower(first_name)`, `lower(last_name)`, `phone`, `lower(email)` | `%term%` becomes a bitmap scan |
| Notifications read the newest 100, with `(recipient_id, created_at DESC)` | bounded read, no in-memory sort |

## After

| Endpoint | Before | After | |
|---|---|---|---|
| `patients?page=0&size=20` | 22,120 ms | **129 ms** | 171× |
| `patients?query=a` | ~5,300 ms | **137 ms** | 39× |
| `patients?query=Ahmed` | 697 ms | **464 ms** | |
| `notifications` | 3,059 ms | **58 ms** | 53× |
| `analytics/overview` | 2,819 ms | **160 ms** | 18× |

Measured warm on the same machine, same data, via `Invoke-RestMethod` against `:8080`. The Patients page in the browser now renders its table immediately.

## Honest caveats

- **This database is not representative.** 68,668 patients and 10,105 hospitals exist because every integration test creates its own. A real install has thousands of patients, not tens of thousands of test rows. The paging and index fixes are correct regardless; the 22 s figure is what a polluted dev database exposes, and it is exactly the kind of thing that makes a demo look broken.
- `hospital-config/hospitals` still takes ~2.5 s **because it returns all 10,105 test hospitals**. I did not cap it: silently truncating a tenant directory is worse than a slow one on a database nobody would ship. Worth a follow-up only if a real install ever has hundreds.
- Search for a very common term (`Ahmed`, 464 ms) still scans a large trigram set; acceptable, not instant.
