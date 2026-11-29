Two of 08.04's requirements are runtime behaviour the platform can enforce today — **sovereign egress** and **licensing**. Those are built; packaging and drills are not.

## What is built

| Deliverable | How |
|---|---|
| Mode is a setting, not a build | An on-prem installer flips `deployment.mode` at runtime; six modes (`CLOUD`, `PRIVATE_CLOUD`, `HYBRID`, `ON_PREM`, `SOVEREIGN`, `EDGE`); unknown → 400 |
| Sovereign egress enforced at dispatch | With `SOVEREIGN`, a model whose endpoint is not local is refused with `SOVEREIGN_EGRESS_BLOCKED` **before any request leaves the process**. Local = loopback, `.local`/`.internal`, RFC1918 |
| Egress audit | Every configured model reported with endpoint + external flag; verdict `PASS` / `ADVISORY` / `FAIL` (external endpoints while sovereign) |
| Licensing | `UNLICENSED` / `ACTIVE` / `EXPIRED` / `OVER_CAP` (hospitals above the licensed max), derived on every read so an expired licence cannot be cached into "active" |

## Tests

`deploymentModesCoverage`: six modes declared; external endpoint is `ADVISORY` in cloud; switching to `SOVEREIGN` makes the audit `FAIL` **and** a chat through that model is refused with `SOVEREIGN_EGRESS_BLOCKED`; a `127.0.0.1` endpoint stays allowed; expired licence → `EXPIRED`; cap below usage → `OVER_CAP`; mode restored.

## One claim I am deliberately not making

The section says "verified by network egress audit". What I built is a **configuration** audit: it reports every endpoint the platform is configured to call, not packets captured off the wire. A packet-level proof needs the sovereign drill with an egress monitor. Calling this one "network egress" would overstate it, so the report says exactly what it is.

## What this does not include

Kubernetes manifests per mode, DR-tested topologies (the same second region 06.09 waits on), WORM audit and DR surviving without cloud (needs the sovereign drill), licence key issuance and signature (the vendor's licensing service), edge store-and-forward behaviour, and the on-prem upgrade/rollback runbook. Section lands at **SECTION REVIEW**.

Full chain: see CI on this PR.
