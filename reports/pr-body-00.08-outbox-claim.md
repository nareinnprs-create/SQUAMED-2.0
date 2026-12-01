A code comment and a kustomization file disagreed, and the kustomization won.

## What I found

`EventDispatcher` carried this:

```
// shortcut: no claim lease / SKIP LOCKED - single app instance in dev; add claim semantics before >1 replica.
```

The k8s overlays run **cloud at 3 replicas**, **hybrid and private-cloud at 2**. So the documented precondition was already violated in the shipped topologies: two dispatchers could read the same PENDING outbox row and both publish it — duplicate webhooks, duplicate notifications, duplicate downstream actions.

Worse, the claim was a JPA `save()` of `status = DISPATCHING` inside the `try`. With `@Version` optimistic locking the loser's save throws, gets caught as a *send failure*, increments `attempts`, and then throws again on the recovery save — aborting the rest of the batch.

## What is built

| Deliverable | How |
|---|---|
| Atomic claim | `EventOutboxRepository.claim(id, now)` — a conditional `UPDATE … SET status='DISPATCHING' WHERE id=:id AND status='PENDING'`, returning the row count |
| Winner-takes-it | The dispatcher skips a row when the claim returns 0 — no exception, no side effects, no lost batch |
| Transaction shape | `OutboxClaimer` wraps the claim in its own short transaction; the dispatcher must not hold a transaction across Kafka/Redis sends |
| Stale lease | Unchanged: a `DISPATCHING` row older than 5 minutes is requeued, so a crashed replica does not strand events |
| Comment | The shortcut is replaced by what the code now does, including the remaining window (a send slower than the lease can still be requeued) |

## Test

`outboxClaimCoverage`: one row, two claims — the first wins (`true`), the second steps aside (`false`) — and the row is left `DISPATCHING` under the winner.

The first version of this test failed with *"No EntityManager with actual transaction available"*, which is exactly the production bug the `OutboxClaimer` exists to prevent: a `@Modifying` claim without a transaction fails wherever the dispatcher runs.

## Not claimed

This makes the claim atomic per row; it does not make delivery exactly-once. A consumer that processes the same event twice still needs its own idempotency, and a send slower than the 5-minute lease can still be re-queued. Both are now stated rather than implied.
