04.04 was gated on `exp:E7` device specs. The **protocol** is a published standard — MLLP, ORU^R01, OBX — so the gateway can be built and tested without a vendor spec. What a spec adds is the vendor's own mnemonic codes and quirks, and that is what stays owed.

## What is built

| Deliverable | How |
|---|---|
| Monitor/ventilator gateway | `ORU*` messages route to a vitals importer; the ADT path is untouched |
| HL7 v2 → structured data | LOINC first (`8867-4`, `8480-6`, `8462-4`, `2708-6`, `9279-1`, `8310-5`, `19880-6`), then common vendor mnemonics (`HR`, `NIBPSYS`, `SPO2`, `TEMP`, …) |
| One message = one reading | All recognised OBX in a message become a single vital-sign row, so a monitor snapshot stays a snapshot |
| Traceability | MSH-3 stored as `clinical.vital_sign.source_device` (`V116`) |
| Idempotency | Device retries carry the same MSH-10; a second import is skipped, not double-charted |
| No silent drops | Unknown analyte, unknown MRN or no open encounter → `AE` with a reason code on the integration-error path |
| Tenant correctness | REST intake uses the caller's hospital; MLLP falls back to the primary hospital, stated in code |

## Two bugs found while building it

1. **`Hl7Segment.component(index, component)` is 0-based** while `field(index)` is 1-based. My first version asked for `component(3, 1)` and got the *second* component — the MRN silently came back empty and every message failed with `ORU_PATIENT_MRN_MISSING`. The existing code uses `component(3, 0)`; I matched it.
2. **A rejected ORU rolled back the message log.** The importer shared the receive transaction, so its exception marked it rollback-only and the record that the device message arrived could not be written — a 500 instead of an `AE`. Fixed with `REQUIRES_NEW`: the import has its own unit of work, the log always commits. This is the same trap the eval harness hit earlier in the session.

## Evidence

- PIT `deviceGatewayCoverage`: ORU with HR 88 / SpO2 97 / temp 37.2 → one vital sign tagged `PHILIPS_MX800`; replay → no duplicate; unknown analyte → `AE` + `ORU_NO_RECOGNISED_VITALS`.
- OpenAPI regenerated; api-client stamped `370a7396…`.
- Full chain: see CI on this PR.

## What this does not claim

- **No per-vendor code maps** (`exp:E7`) — each vendor's interface guide renames or adds codes; that is a spec, not a guess.
- **No hardware soak** — 24 h / 8 beds / exactly-once / alert latency < 10 s needs real monitors.
- **No per-tenant MLLP routing** — the listener has no request context; a device registry would close it and needs the vendor device list.
- **No ventilator-specific observations** beyond EtCO2.

Ledger: 04.04 PLANNED → SECTION REVIEW. That is the last unbuilt section outside chunk 8.
