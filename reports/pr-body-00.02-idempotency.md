The second of the three recorded risks. The filter checked for a key, ran the handler, then stored the response — so two **concurrent** requests with the same key both executed. The unique constraint only decided which response was remembered.

With cloud at 3 replicas and this header existing for money-moving retries, a racing retry could charge twice.

## What is built

| Deliverable | How |
|---|---|
| Reserve before execute | The key is inserted with a null response status **before** the handler runs; that row is the lock |
| Concurrent duplicate | Answered `409 IDEMPOTENCY_IN_PROGRESS` with `Retry-After: 1` — the handler is not invoked |
| Lease | A reservation older than 2 minutes is taken over with a conditional `UPDATE … WHERE id AND responseStatus IS NULL AND updatedAt = :seen`; only one replica can move it |
| Failure releases | A 5xx, an exception, or an oversized response deletes the reservation so the retry can execute — the old code simply did not store, which would have left a lock behind |
| Lost race | If the insert hits the unique constraint, the winner decides: replay or 409 |

## Tests

`IdempotencyFilterTest` grows to 8:

- **a key held by a live request is refused, not executed twice** — 409, `Retry-After: 1`, chain never reached, no save
- **a reservation older than the lease is taken over** — the takeover runs and the request executes
- the six existing cases, updated for the new two-save shape (reserve, then complete) and for the release-on-5xx path

The existing PITs (`sameIdempotencyKeyDifferentPayloadConflicts`, the two offline replay suites) pass unchanged.

## What this changes for clients

A client that fires the same key concurrently now gets a 409 to retry rather than two executions. That is the point, but it is a behaviour change: the `Retry-After` header tells a well-behaved client how long to wait, and the lease bounds the worst case.

## Still out of scope

Responses over 1 MB and non-JSON bodies still bypass storage and re-execute on retry. Unchanged and stated in the filter's own doc comment.
