`client_credentials` lets a backend mint tokens for itself. `authorization_code` lets a third-party app act **for a person** — which needs a human to say yes first, and a page to say it on.

## What is built

| Deliverable | How |
|---|---|
| Consent screen | `/(app)/developer/consent?client_id=…&redirect_uri=…&scope=…&state=…` — names the app, lists exactly the scopes requested, shows the host it will return to, Approve / Deny |
| `GET /oauth/authorize/preview` | Authenticated. App name + requested scopes, validated against what the app registered, so the screen never shows a scope the platform would refuse |
| `POST /oauth/authorize` | Client ACTIVE, redirect URI an **exact** registered match, every scope one the app holds; stores a single-use code, returns it on the redirect URI with `state` echoed |
| `POST /oauth/token` `authorization_code` | Client secret + code + the **same** redirect URI; code unused and unexpired; the token carries **only the approved scopes** |
| Storage | `V133` `ecosystem.oauth_code` — SHA-256 of the code (256 random bits, 5-minute life), client, app, approving user, redirect URI, scopes, expiry, `used_at` |
| Deny | `error=access_denied` back to the redirect URI with `state` |

## Test

`authorizationCodeCoverage`:

- preview names the app and echoes the requested scope
- an unregistered scope → 400; an unregistered redirect → 400
- approval returns a code on the registered URI with `state`
- exchange with a different redirect URI → 400
- exchanged token reads `/api/v1/patients` → 200
- same token hits `/api/v1/fhir/DiagnosticReport` → **403**: `laboratory:read:lab` was registered for the app but never approved
- replaying the code → 400

That 403 is the point of the whole slice: consent narrows the token below what the app is allowed in principle.

Frontend `consent.test.tsx`: 5 tests — query parsing, preview render, approval POST body + navigation, deny redirect. Full frontend suite 141.

## Honest limitation

The access token is an `api_credential`, so it is presented as `X-Api-Key`, not `Authorization: Bearer`. That is deliberate — one authentication path, and the API-key filter is the only one that understands it — but it is not what an OAuth client library expects out of the box.

## Incidental defect fixed (not part of this slice)

Running the suite across local midnight failed `BiTests`: the BI KPI period came from the **local** date while its boundaries were computed in **UTC**, so an admission at 00:52 local on the 1st fell into the previous UTC month and `ADMISSIONS` reported 0. `BiService.periodRange` now derives both boundaries from the system zone; `BiPeriodRangeTest` (3 tests) covers the boundary. CI never saw it because it runs in UTC.
## Note on #225

PR #225 was squash-merged **empty**: its portal commit never reached the PR branch (it had landed on the local `main` instead), so GitHub saw no diff against `main`. The portal page, the sidebar entry and the axe route are therefore included **here**, re-landed from that commit, and the portal's 10 tests now run alongside the consent screen's 5.