Three of 08.03's owed items, all backend and all testable: **search**, **version upgrade**, **country-module gating**.

## What is built (`V125`)

| Deliverable | How |
|---|---|
| Search | `GET /api/v1/marketplace/listings?q=&type=&status=` filters by name, code or description, case-insensitive, on top of type/status |
| Version upgrade | An install records `installedVersion`; `POST /installs/{id}/upgrade {listingId}` moves it to a **newer published** listing with the same code. Downgrade and cross-code swaps are refused (`INSTALL_UPGRADE_NOT_NEWER`, `INSTALL_UPGRADE_CODE_MISMATCH`) |
| Country gating | A `COUNTRY_MODULE` declares `countryCode`; install requires the hospital's country to match (`LISTING_COUNTRY_MISMATCH`). Missing country is `LISTING_COUNTRY_REQUIRED`, not a silent global module |

## Why the upgrade is a separate call

Silently swapping a listing's version under an existing install would mean a hospital's behaviour changes without anyone deciding it. The upgrade is explicit, records the new version on the install, and leaves the old listing row intact — so "what was installed when" survives the change.

## Tests

`marketplaceVersionsCoverage`: search matches both versions by code; v1 installs then upgrades to v2 with `installedVersion` updated; downgrading is refused with the version guard; an India country module is refused at a Qatar hospital with the country guard.

One test bug worth noting: my first search assertion queried `?q=cardio%20pack`, and the HTTP client re-encoded the `%`, so it matched nothing. The product code was right; the test was asking the wrong question. It now searches by code, which needs no encoding.

## What this does not include

Human content review of what is listed, invoicing the fee (`exp:E4`), and the portal UI. Section stays at **SECTION REVIEW** for those.

Full chain: see CI on this PR.
