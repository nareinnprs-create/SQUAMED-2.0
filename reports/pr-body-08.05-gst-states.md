The owed list named "a validated state-code master". Without it the split compared two free-text strings: `"Karnataka"` and `"KA"` were different states, and a typo silently chose IGST over CGST+SGST — the wrong tax head, with nothing to catch it.

## What is built

| Deliverable | How |
|---|---|
| Master | `V138` `country.gst_state` — the 40 official codes (01–38, 97, 99) with names, unique by code and by lower(name) |
| Resolution | `gstQuote` resolves both sides first: a two-digit code or the exact state name, case-insensitive |
| Refusal | Anything else → `GST_STATE_UNKNOWN`, rather than guessed |
| Transparency | `GstQuote.supplierStateCode` / `placeOfSupplyCode`, so a caller sees what was matched |
| Abbreviations | Deliberately **not** accepted: "KA" is not an official code, and "AP" is ambiguous between Andhra Pradesh and Arunachal Pradesh — guessing is exactly how the old behaviour went wrong |

## Test

`gstStateMasterCoverage`:

- `29` vs `29`, and `29` vs `Karnataka` → intra-state, CGST 90, IGST 0, both resolved to `29`
- `Karnataka` vs `27` → inter-state, IGST 180, CGST 0
- `Karnatak` → 400 `GST_STATE_UNKNOWN`; `KA` → 400 (not guessed)

The existing India-pack PIT was updated to use names instead of `KA`/`MH`, which were never official codes.

## What 08.05 still owes

PM-JAY/CGHS claim adapters, the licensed India drug master, and Hindi clinical content — all external content.
