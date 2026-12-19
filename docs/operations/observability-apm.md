# Live observability / APM configuration (G4)

## OpenTelemetry (traces)

`application.yml` already enables the OTel Spring Boot starter with OTLP gRPC export. For a live
collector set:

```env
OTEL_EXPORTER_OTLP_ENDPOINT=http://otel-collector:4317
OTEL_TRACES_SAMPLER=parentbased_traceidratio
OTEL_TRACES_SAMPLER_ARG=0.1
SQUAMED_TELEMETRY_IN_REGION=true
```

Collector pipeline (in-region): OTLP receiver → tail sampling (100% errors, 10% baseline) →
Jaeger/Tempo or an APM backend. Never point at an out-of-region SaaS endpoint when India
residency is enforced; `GET /api/v1/integration-hub/residency/status` checks the OTLP endpoint.

## Metrics and logs

- Micrometer → Prometheus at `/actuator/prometheus` (unauthenticated scrape, no PII).
- Health probes: `/actuator/health/liveness`, `/actuator/health/readiness`.
- Structured JSON logs to stdout with `traceId` and `correlationId`.
- Platform ops trace hook: `POST /api/v1/platform-ops/observability/traces` creates a real OTel
  span (when the SDK is active) plus `squamed.ops.trace.hook` / `duration` metrics.

## Alert evaluation scheduler

- `AlertEvaluationScheduler` runs every 60s by default:
  - `squamed.ops.alert-evaluation-enabled=true|false`
  - `squamed.ops.alert-evaluation-interval-ms=60000`
  - `squamed.ops.alert-evaluation-initial-delay-ms=60000`
- Metrics supported: `errors.open`, `errors.window`, `counter:<meter>`, `gauge:<meter>`,
  `timer:<meter>` or a plain Micrometer meter name.
- Results persisted in `platform_ops.ops_alert_eval`; manual run via
  `POST /api/v1/platform-ops/observability/alert-rules/evaluate`; history via
  `GET /api/v1/platform-ops/observability/alert-evaluations`.
- A fired rule opens one deduplicated error event (`fingerprint = alert:<ruleId>`) unless an OPEN
  event already exists.

## Example alert rules

| Code | Metric | Comparison | Threshold | Window | Severity |
|---|---|---|---|---|---|
| `ERROR_RATE_HIGH` | `errors.window` | `GTE` | 20 | 5 | CRITICAL |
| `OPEN_ERRORS` | `errors.open` | `GT` | 50 | 5 | WARNING |
| `HTTP_5XX` | `http.server.requests` (counter/timer) | `GT` | 100 | 5 | WARNING |

## APM trace drill

1. Deploy with `OTEL_EXPORTER_OTLP_ENDPOINT` pointing at the in-region collector.
2. Call `POST /api/v1/platform-ops/observability/traces` with `{ "name": "drill.trace" }` and
   confirm the returned `traceId` appears in the collector/APM.
3. Create an alert rule and run `POST /api/v1/platform-ops/observability/alert-rules/evaluate`
   to confirm evaluations and error-event creation.
