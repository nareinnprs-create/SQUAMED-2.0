The owed list said it plainly: "there is no asset store for hospital logos, so the brand payload is identity text only." That store now exists, scoped to the hospital it belongs to.

## What is built

| Deliverable | How |
|---|---|
| Storage | `V136` `hospital_config.hospital_asset` — one row per (hospital, kind), bytes in `BYTEA` with checksum, size and content type |
| Upload | `POST /hospital-config/hospitals/{id}/logo` (multipart) — PNG or JPEG, ≤ 256 KB |
| Content check | The **bytes must match the declared type**: a text file labelled `image/png` is refused with `HOSPITAL_ASSET_CONTENT_MISMATCH` (PNG signature / JPEG SOI) |
| Serve / remove | `GET` returns the bytes with their content type and a short private cache; `DELETE` returns 204 |
| Brand | `BrandView.hasLogo`, so a receipt renderer knows whether to draw one without a second call |

Bytes live beside the hospital rather than in an object store keyed by a path someone has to keep honest — a logo is small, and tenancy and deletion follow the row.

## Test

`hospitalLogoCoverage`:

- no logo initially (`hasLogo: false`)
- a PNG signature + payload uploads, comes back **byte-identical** with `image/png`
- the brand view flips to `hasLogo: true`
- non-image bytes claiming PNG → 400; `text/plain` → 400; 300 KB → 400
- delete → 204, brand view clears

## What 01.10 still owes

The per-tenant DLT/WABA sender (`exp:E2`) and eSign certificates (`exp:E5`). Both are contracts with third parties, not code.
