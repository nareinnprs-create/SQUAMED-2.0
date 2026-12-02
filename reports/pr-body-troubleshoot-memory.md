## Symptom

Three consecutive full local chains failed, each on a **different** test — a webhook that never arrived within 25 s, a DLQ gauge reading, and an MLLP listener check. Every one passes in isolation. CI has been green on the same commits throughout.

## The direct evidence

A later run produced the actual failure instead of a symptom:

```
java.lang.OutOfMemoryError thrown from the UncaughtExceptionHandler in thread "kafka-producer-network-thread"
java.lang.OutOfMemoryError thrown from the UncaughtExceptionHandler in thread "http-nio-auto-1-Poller"
java.lang.OutOfMemoryError thrown from the UncaughtExceptionHandler in thread "WebSocket background processing"
*** java.lang.instrument ASSERTION FAILED ***: "!errorOutstanding" with message can't create name string (JPLISAgent.c:838)
```

The JaCoCo agent could not allocate. The test JVM is out of memory.

## Why this machine

| Reading | Value |
|---|---|
| Host RAM | 15.3 GB total, **1.0–1.5 GB free** |
| WSL/Docker VM | capped at 7 GB (`.wslconfig`), 4.0 GB in use |
| Gradle daemon | 1.5 GB |
| Integration-test worker | 1 GB heap |
| Pagefile | 27 GB allocated, **peak 9.5 GB** — the box pages hard |
| Docker disk | 46.5 GB images (28.5 reclaimable), 31 GB volumes (28.7 reclaimable) |

Steady state is ~9–10 GB of 15.3 GB before the worker allocates. The suite's working set (Spring context, Kafka producer, 152 PITs) does not fit in 1 GB under that pressure — while it fits on a CI runner, which is why CI keeps passing.

## What I changed

**The test heap is now overridable** — `-PtestHeap=2g` — with the CI default unchanged at 1 GB:

```kotlin
maxHeapSize = (findProperty("testHeap") as String?) ?: "1g"
```

CI has passed at 1 GB on every PR, so it pays nothing. The knob exists so a loaded laptop can raise it without changing what CI does.

## What I cleaned

`docker builder prune` — **21.35 GB** of build cache reclaimed. No running container is affected.

## What I deliberately did not touch

- **28.5 GB of inactive images** and **28.7 GB of unused volumes.** This machine also runs `supabase_*` (9 containers) and `myfacehub-db` for other projects. `docker volume prune` is how someone else's data disappears.
- Those stacks themselves: ~0.5 GB, not enough to matter, and not mine to stop.

## Verification

**Local verification of the full chain is not possible on this machine right now**, so the authoritative run for this change is CI. I am not going to report a local green the box cannot produce. What I could verify locally: `ktlintCheck` and the unit suite pass, and the tree is otherwise unchanged from a commit whose CI was green.

## If it recurs

1. Check free memory before suspecting the code.
2. Re-run the failing test alone — if it passes, it is contention.
3. Run the chain with `-PtestHeap=2g`.
4. The durable fix is more RAM, or the suite run with the other Docker stacks down.

Recorded in `reports/OPEN-ITEMS-HANDOVER.md` so the next person checks memory first.
