The code-level half of 04.04's `exp:E7` gap: each vendor's own mnemonics are now **rows, not a release**.

## What is built (`V127`)

| Deliverable | How |
|---|---|
| Code map | `imaging.device_code_map` maps one vendor code to one canonical field (`HEART_RATE`, `SYSTOLIC`, `DIASTOLIC`, `SPO2`, `RESP_RATE`, `TEMPERATURE`, `ETCO2`), per hospital |
| API | `POST /api/v1/imaging/device-code-maps {vendorCode, vitalField}` upserts; a target outside the canonical set is a 400 |
| Resolution order | The gateway asks the hospital's map **first**, then the built-in LOINC/mnemonic table — an unmapped vendor code is still refused rather than guessed |

## Tests

`deviceCodeMapCoverage`:

1. An ORU with `ACME_HR` is refused (`AE`, `ORU_NO_RECOGNISED_VITALS`) — the gateway does not guess.
2. Map `ACME_HR → HEART_RATE` once; the same message now charts **77** as a heart rate, still traced to `sourceDevice = ACME_MONITOR`.
3. An unknown target field is a 400.
4. The map is listed for the hospital.

That is the difference between "waiting for a vendor release" and "waiting for a vendor list": the mechanism is done, only the content is owed.

## What this does not include

The vendor's actual code list (`exp:E7` content), the 24 h / 8-bed hardware soak, and per-tenant MLLP routing (the listener still resolves the primary hospital because it has no request context).

Full chain: see CI on this PR.
