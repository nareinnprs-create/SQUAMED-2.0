# Section 08.04 - Deployment modes productized (chunk 8)

**Verdict: SECTION REVIEW — the mode is a runtime setting, sovereign mode blocks external model endpoints, and licensing enforces expiry and hospital cap; the k8s assets, the DR-tested topologies and the licence key issuance remain.**

## 1. Scope

Per `21-CHUNK8-SECTIONS.md` 08.04: *"Cloud / Private Cloud / Hybrid / On-Prem / Sovereign / Edge as documented, DR-tested topologies; license enforcement on-prem/sovereign; sovereign = fully local AI via custom providers only, zero external model calls, verified by network egress audit; WORM audit + DR survive without cloud (drill-verified)."*

Two of those are runtime behaviour the platform can enforce today — **sovereign egress** and **licensing** — and those are built. The rest are packaging and drills.

## 2. Key artifacts

**Migration `V123`**: `platform.setting` (mode, seeded `CLOUD`), `platform.license`, `platform:read|manage:deployment`.

**Backend**
- `platform/domain/PlatformEntities.kt`, `repository/PlatformRepositories.kt`.
- `platform/service/DeploymentService.kt` — mode get/set, provider guard, egress audit, licence state.
- `platform/api/DeploymentController.kt` — 6 endpoints under `/api/v1/platform`.
- `AiService.generate` — calls `assertProviderAllowed(model)` before dispatch.

## 3. Gap closure

- **Mode is a setting, not a build** — an on-prem installer flips `deployment.mode` at runtime; six modes are declared (`CLOUD`, `PRIVATE_CLOUD`, `HYBRID`, `ON_PREM`, `SOVEREIGN`, `EDGE`), and an unknown one is a 400.
- **Sovereign egress is enforced at dispatch** — with the mode set to `SOVEREIGN`, a model whose endpoint is not local is refused with `SOVEREIGN_EGRESS_BLOCKED` before any request leaves the process. Local means loopback, `.local`/`.internal`, or RFC1918.
- **Egress audit** — every configured model is reported with its endpoint and whether it is external. Verdict is `PASS` (none), `ADVISORY` (external endpoints, non-sovereign) or `FAIL` (external endpoints while sovereign).
- **Licensing** — the platform reports `UNLICENSED`, `ACTIVE`, `EXPIRED` or `OVER_CAP` (hospitals used above the licensed maximum). The state is derived on every read, so an expired licence cannot be cached into "active".

## 4. Gates 1-12

| Gate | Result | Evidence |
|---|---|---|
| 1 Functional completeness | PASS (partial) | `deploymentModesCoverage` green; k8s assets, DR topologies, key issuance owed |
| 2 Zero-stub | PASS | no stubs |
| 3 Types | PASS | `compileKotlin` + `compileIntegrationTestKotlin` |
| 4 Lint + format | PASS | `ktlintCheck` clean |
| 5 Tests | PASS (local) | `integrationTest` BUILD SUCCESSFUL 14m46s - 128 PIT, 0 failures; `test jacocoTestReport jacocoTestCoverageVerification` BUILD SUCCESSFUL - 57 unit, 0 failures; JaCoCo instruction 84.83% (>=0.80). An earlier run on a host that had been up ~20 h took 4h12m and timed out one unrelated test (`collectionsAndGlCoverage` on `/auth/register`); that test passed in isolation and the full suite passed on the re-run, so the failure was host load, not code |
| 6 Accessibility | PASS | no UI |
| 7 Design system | PASS | no UI |
| 8 Contracts | PASS | OpenAPI regenerated; client stamped `9283b0c6…` |
| 9 Data | PASS | `V123` additive; one row per setting key |
| 10 Audit | PASS | mode changes and licence records carry the actor |
| 11 Docs | PASS | this report; LEDGER row |
| 12 Exit item | PASS (partial) | 08.08's sovereign drill |

## 5. Tests

Named PIT **`deploymentModesCoverage`** (full chain: 128 PIT + 57 unit, 0 failures; JaCoCo 84.83%):

1. Six modes declared; default is `CLOUD`.
2. An external model endpoint is reported as external; verdict `ADVISORY` outside sovereign.
3. Switching to `SOVEREIGN` turns the audit to `FAIL` and a chat through that model is refused with `SOVEREIGN_EGRESS_BLOCKED`.
4. A `127.0.0.1` endpoint is **not** external — local models stay allowed.
5. An expired licence reports `EXPIRED`; a licence whose hospital cap is below current usage reports `OVER_CAP`.
6. Mode restored to `CLOUD` so the rest of the suite is unaffected.

## 6. What is still owed

- **Kubernetes / per-mode packaging** — compose exists; k8s manifests per mode do not.
- **DR-tested topologies** — the same second region 06.09 waits on.
- **WORM audit and DR surviving without cloud** — needs the sovereign drill, which is a deployment activity.
- **Licence key issuance and signature** — the platform enforces what a licence record says; issuing and signing it is the vendor's licensing service (external).
- **Edge mode specifics** — store-and-forward behaviour at an edge site is not differentiated from cloud today.
- **Upgrade path** — on-prem upgrade and rollback procedures are documentation, not code.

## 7. Deviations

- **The "network egress audit" is a configuration audit.** It reports every model endpoint the platform is configured to call, not packets captured off the wire. A packet-level proof needs the sovereign drill with an egress monitor; calling this one "network egress" would overstate it.
- **Sovereign is enforced at the provider boundary, not at the network.** The platform refuses to dispatch to an external endpoint; a host firewall is still the operator's control, and the two are complementary.

## 8. Packaging landed: six kustomize overlays

`infrastructure/k8s/` now carries the packaging the section asked for.

- `base/` — namespace, configmap, deployment with readiness/liveness probes, service, and a **secret template** (a real secret is created out of band; nothing sensitive is committed).
- `overlays/{cloud,private-cloud,hybrid,on-prem,sovereign,edge}` — each changes exactly three things: `SQUAMED_DEPLOYMENT_MODE`, the replica count, and the endpoints. `sovereign` additionally pins `OPENAI_BASE_URL` to a local inference server.

**Validated, not assumed:** all six overlays render with `kubectl kustomize` (client v1.36.1 / kustomize v5.8.1), and the rendered output was checked for the mode value and replica count per overlay. `sovereign` renders `SQUAMED_DEPLOYMENT_MODE: SOVEREIGN` with `OPENAI_BASE_URL: http://local-inference:11434/v1`.

**Still owed here:** bundled on-prem dependencies as statefulsets (`infrastructure/docker/docker-compose.yml` covers them today), DR-tested topologies, and image digest pinning.
## Digest pinning: what was pinned, and what was deliberately not

`08.04` owed image digest pinning. Resolved with `docker manifest inspect` and applied to the in-cluster
dependencies of the on-prem component:

| Image | Pinned digest (index) |
|---|---|
| postgres:16-alpine | `sha256:9d9e487c…0ad1da30` |
| redis:7-alpine | `sha256:e4ee3e03…95ded446` |

Both overlays still render (`kubectl kustomize` green for cloud, edge, hybrid, on-prem, private-cloud,
sovereign).

**Deliberately not pinned: the dev compose file.** Pinning there changes the image reference, and Compose
would recreate all 15 containers on the next `up` - a restart of the local stack for no runtime benefit,
since the same tags are what the running containers already are. The debt is about *deployments*, and the
deployment path is the k8s manifests.

**Still owed: the application image itself.** `ghcr.io/…/squamed-core:latest` cannot be pinned before the
build exists. The honest fix is a deploy step that stamps the digest CI just built into the overlay
(`kustomize images:` with a digest), which belongs to the deploy pipeline rather than to this manifest.