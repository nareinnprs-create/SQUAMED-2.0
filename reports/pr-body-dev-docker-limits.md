The dev stack was killing itself, and the evidence says it was the **VM**, not any one container.

## What the evidence showed

After a full-suite run died mid-way with a wave of `admin login failed: 500`, every container reported:

```
squamed-postgres   restarts=0  oom=false  exit=0  started=2026-11-29T14:40:31.725Z
squamed-redis      restarts=0  oom=false  exit=0  started=2026-11-29T14:40:31.657Z
squamed-kafka      restarts=0  oom=false  exit=0  started=2026-11-29T14:40:32.090Z
...
```

Identical start timestamps, zero restarts, exit code 0 — that is **the Docker engine starting**, not containers crashing. Thirteen services with no per-container memory limits (`memLimit=0`) sharing a 7 GB WSL VM is the cause; when Gradle plus the test JVM run beside them, the VM goes and everything dies together.

## What changed

| Change | Why |
|---|---|
| Per-service memory limits (`deploy.resources.limits.memory`) | postgres 768m, redis 256m, kafka 1g, opensearch 1g, minio 384m, clickhouse 768m, hapi 1g, temporal 512m, ui 256m, prometheus 512m, grafana 384m, otel 256m, alertmanager 128m. One hungry service can no longer take the VM down |
| Kafka heap cap (`KAFKA_HEAP_OPTS=-Xms256m -Xmx768m`) | inside a 1g cgroup the JVM's default sizing was the largest single pressure source |
| OpenSearch `start_period: 90s` | it is the slowest to become healthy; a short window produced spurious "unhealthy" flapping |
| Log rotation (`json-file`, 10 MB × 3 per service) | unbounded container logs quietly fill the VHD |

Measured after the change (steady state, `docker stats`): **~2.3 GB total across 13 services**, each inside its cap — kafka 316 MB/1 GB, opensearch 785 MB/1 GB, clickhouse 368 MB/768 MB, postgres 203 MB/768 MB.

## What this does not do

- It does not raise the WSL VM. 7 GB is the balance already recorded in `.wslconfig`; caps make it sufficient instead of making it bigger.
- It does not stop containers that are *supposed* to stop. `restart: unless-stopped` stays — the failure mode was the engine, and that policy is what brought the stack back.

Validated with `docker compose config --quiet` and by starting the whole stack and watching every service reach healthy.
