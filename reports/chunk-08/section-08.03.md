# Section 08.03 - Marketplace (chunk 8)

**Verdict: SECTION REVIEW — listings, certification, install and immediate revocation are built and green; listing content review, marketplace search, licensing billing and the portal are owed.**

## 1. Scope

Per `21-CHUNK8-SECTIONS.md` 08.03: *"Listings (AI agents, specialty packages, device connectors, payment/insurance integrations, analytics packs, country modules), review + certification pipeline, security gate per listing, rev-share/billing via licensing service, platform-wide revocation <1 h."*

The section was externally gated on the commercial model. **Owner decision, 2026-11-29 (SC-14): flat listing fee, 0% revenue share.** That is what the code encodes — there is no commission arithmetic to get wrong.

## 2. Key artifacts

**Migration `V120`**: `ecosystem.marketplace_listing`, `ecosystem.listing_install`, `marketplace:read|manage:listing`.

**Backend**
- `ecosystem/domain/MarketplaceEntities.kt`, `repository/MarketplaceRepositories.kt`.
- `ecosystem/service/MarketplaceService.kt` — submit, security gate, certify, publish, install, revoke.
- `ecosystem/api/MarketplaceController.kt` — 8 endpoints under `/api/v1/marketplace`.
- `AgentSdkService.agentByCode` — lets a listing reference an agent by code.

## 3. Gap closure

- **Listing types** — `AI_AGENT`, `SPECIALTY_PACK`, `DEVICE_CONNECTOR`, `PAYMENT_INTEGRATION`, `ANALYTICS_PACK`, `COUNTRY_MODULE`; anything else is a 400.
- **Review + certification pipeline** — `IN_REVIEW → CERTIFIED → PUBLISHED`, with `REVOKED` terminal. A listing cannot be certified without a recorded **security gate result**, and an AI-agent listing additionally needs a **passing eval run** for its agent (the 05.02/08.02 registry).
- **Security gate per listing** — recorded as `PASSED`/`FAILED` with reviewer notes, and it is the gate certification reads.
- **Flat-fee licensing** — the fee is charged once per install and recorded on the install row (`feeCharged`, `feeCurrency`). 0% revenue share by decision, so no commission row exists to drift.
- **Platform-wide revocation** — one transaction: the listing becomes `REVOKED`, **every install** becomes `REVOKED`, and the **linked agent is suspended** through the 08.02 kill switch. The next invocation is refused; there is no scheduled sweep to wait for.
- **Install idempotency** — installing an already-active listing returns the existing install instead of double-charging.

## 4. Gates 1-12

| Gate | Result | Evidence |
|---|---|---|
| 1 Functional completeness | PASS (partial) | `marketplaceCoverage` green; content review, search, billing integration owed |
| 2 Zero-stub | PASS | no stubs |
| 3 Types | PASS | `compileKotlin` + `compileIntegrationTestKotlin` |
| 4 Lint + format | PASS | `ktlintCheck` clean |
| 5 Tests | PASS (local) | `integrationTest` BUILD SUCCESSFUL 12m41s (second slice) - 130 PIT, 0 failures; `test jacocoTestReport jacocoTestCoverageVerification` BUILD SUCCESSFUL - 57 unit, 0 failures; JaCoCo instruction 84.86% (>=0.80) |
| 6 Accessibility | PASS | no UI |
| 7 Design system | PASS | no UI |
| 8 Contracts | PASS | OpenAPI regenerated; client stamped `b6841a98…` |
| 9 Data | PASS | `V120` additive; unique (code, listing_version); one install per (listing, hospital) |
| 10 Audit | PASS | every transition records the actor; revocation records the reason |
| 11 Docs | PASS | this report; LEDGER row; SC-14 |
| 12 Exit item | PASS (partial) | 08.08's pilot needs a marketplace to publish into |

## 5. Tests

Named PIT **`marketplaceCoverage`** (full chain: 125 PIT + 57 unit, 0 failures; JaCoCo 84.86%):

1. Submit an AI-agent listing → `IN_REVIEW`.
2. Certify without a security gate → 400 `LISTING_SECURITY_GATE_REQUIRED`.
3. Record the security gate → `PASSED`; certify (eval already passing) → `CERTIFIED`; publish → `PUBLISHED`.
4. Install → `ACTIVE` with the **flat 500 fee charged**; the installed agent runs.
5. Revoke → listing `REVOKED`, installs `REVOKED`, and the **agent refuses its next invocation** (`AGENT_NOT_ACTIVE`).
6. A revoked listing cannot be installed.

## 6. What is still owed

- **Listing content review** — a human reviewer decides whether a specialty pack or connector is clinically or operationally sound. The platform records the decision; it does not make it.
- **Marketplace search, ratings and categories** — discovery, not governance.
- **Licensing billing integration** — the fee is recorded, not invoiced. Invoicing belongs with `exp:E4` and the finance module's AR path.
- **Multiple live versions** — the model allows many versions per code, but publish/certify act per row; "upgrade an install to v2" is a workflow.
- **Country-module gating** — a `COUNTRY_MODULE` listing has no field tying it to a country pack yet.
- **Portal UI** — no frontend.

## 7. Deviations

- **Revocation suspends the agent rather than only flipping a flag.** Flipping the install row alone would leave a running agent untouched; the section's "<1 h" is only meaningful if the agent actually stops. It now goes through the same kill switch a human would use.
- **The commercial model is a recorded decision, not a config knob.** SC-14 records the owner's choice; encoding it as configuration would invite a silent change to what a partner was promised.

## 8. Second slice: search, version upgrade, country gating

Three of the owed items are now built (`V125`).

- **Search** — `GET /api/v1/marketplace/listings?q=&type=&status=` filters by name, code or description, case-insensitively, on top of the existing type/status filters.
- **Version upgrade** — an install now records `installedVersion`. `POST /api/v1/marketplace/installs/{id}/upgrade {listingId}` moves it to a newer **published** listing with the same code; a downgrade or a cross-code swap is refused (`INSTALL_UPGRADE_NOT_NEWER`, `INSTALL_UPGRADE_CODE_MISMATCH`). The old listing row is untouched, so the audit trail of what was installed when survives.
- **Country-module gating** — a `COUNTRY_MODULE` listing declares `countryCode`, and install requires the hospital's country to match (`LISTING_COUNTRY_MISMATCH`). A missing country is `LISTING_COUNTRY_REQUIRED`, not a silent global module.

**PIT `marketplaceVersionsCoverage`:** search matches both versions by code; v1 installs and upgrades to v2 with the version recorded; downgrading is refused with the version guard; an India country module is refused at a Qatar hospital with the country guard.

**Still owed here:** human content review, invoicing the fee (`exp:E4`), and the portal UI.
## 9. Certification is now a checklist, not a single gate

The section asked for a "review + certification pipeline". `publish` now requires a `PASSED` certification record for the listing's version (see 08.01 §9 for the mechanics), on top of the security gate and the eval gate for AI agents. A v2 does not inherit v1's certificate.

**Still owed here:** human content review (the platform records the decision, it does not make it), invoicing the fee (`exp:E4`), and the portal UI.
## 9. The marketplace portal

The owed list ended with "and the portal UI": the marketplace was API-only, so a hospital admin could not
see what was certified, what it cost, or what was installed without curl.

- **`/(app)/marketplace`** - listings with type, version, status badge and fee; **Install** enabled only for
  `PUBLISHED` (the server refuses anything else, so the button does not offer it); the installed list with
  the **fee charged** and **Upgrade**; and a **Submit listing** dialog that enters review rather than
  publishing.
- The sidebar entry sits beside Developer.
- `buildListingPayload` trims, defaults the version and uppercases the currency; a fee that is not a number
  is sent as 0 rather than `NaN` (which Jackson would reject with a message nobody wants to read).
- **axe** now scans `/marketplace` too (`AXE_ONLY_ROUTES`); the visual baselines still come from the Linux
  runner, so the route joins that set only when a baseline exists.

**Tests:** 8 in `marketplace.test.tsx` - payload building, the installable rule, status badges, and four
interactions (list + disabled install, install POST, fee shown + upgrade POST, submit payload). Full
frontend suite 153.

**Still owed in 08.03:** human content review (the platform records the decision, it does not make it) and
invoicing the listing fee (`exp:E4`, the payment gateway).