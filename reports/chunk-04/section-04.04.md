# Section 04.04 - Device integration v1 (chunk 4)

**Verdict: SECTION REVIEW — a standards-based monitor/ventilator gateway is built and green; per-vendor code maps and the 24 h / 8-bed hardware soak remain `exp:E7`.**

## 1. Scope

Per `17-CHUNK4-SECTIONS.md` 04.04: *"Device integration v1 (monitor/ventilator gateways, HL7 v2 -> JSON)"*, gated on vendor interface specs.

The protocol is a published standard — MLLP, ORU^R01, OBX — so the gateway can be built and tested without a vendor. What a vendor spec adds is its own mnemonic codes and its quirks; that is what stays owed.

## 2. Key artifacts

**Migration `V116`**: `clinical.vital_sign.source_device` — the sending application, so a reading can be traced to the machine that produced it. Additive, nullable.

**Backend**
- `interop/hl7/OruVitalsImporter.kt` — parses ORU^R01, maps recognised observations, writes one vital sign.
- `interop/hl7/Hl7Service.kt` — routes `ORU*` to the importer, leaving the ADT path untouched; `receive()` now takes the caller's hospital so a REST intake lands in the right tenant.
- `interop/repository/InteropRepositories.kt` — `existsByControlIdAndDirection` for MSH-10 idempotency.
- `encounter` — `VitalSign.sourceDevice` and its view field.

## 3. Gap closure

- **HL7 v2 → JSON** — the existing MLLP listener and parser are reused; ORU messages now produce a structured result instead of being routed at an ADT importer that ignores them.
- **Observation mapping** — LOINC identifiers first (`8867-4`, `8480-6`, `8462-4`, `2708-6`, `9279-1`, `8310-5`, `19880-6`), then the mnemonics vendors commonly emit (`HR`, `NIBPSYS`, `SPO2`, `TEMP`, …). One message becomes one vital-sign row, so a monitor's snapshot stays a snapshot.
- **Traceability** — MSH-3 is stored as `sourceDevice`.
- **Idempotency** — a device retry carries the same MSH-10; a second import is skipped rather than double-charting the patient.
- **No silent drops** — an ORU with no recognised vital code, an unknown MRN, or no open encounter returns `AE` with a reason code and lands on the integration-error path. It is not ACKed as if it had been charted.
- **Tenant correctness** — the REST intake uses the caller's hospital; the MLLP listener (no request context) falls back to the primary hospital and says so in the code.

## 4. Gates 1-12

| Gate | Result | Evidence |
|---|---|---|
| 1 Functional completeness | PASS (partial) | `deviceGatewayCoverage` green; vendor code maps + hardware soak owed |
| 2 Zero-stub | PASS | no stubs |
| 3 Types | PASS | `compileKotlin` + `compileIntegrationTestKotlin` |
| 4 Lint + format | PASS | `ktlintCheck` clean |
| 5 Tests | PASS (local) | `integrationTest` BUILD SUCCESSFUL 29m23s (second slice, cold stack) - 132 PIT, 0 failures; `test jacocoTestReport jacocoTestCoverageVerification` BUILD SUCCESSFUL - 57 unit, 0 failures; JaCoCo instruction 84.85% (>=0.80) |
| 6 Accessibility | PASS | no UI change |
| 7 Design system | PASS | no UI change |
| 8 Contracts | PASS | OpenAPI regenerated; api-client stamped `370a7396…` |
| 9 Data | PASS | `V116` additive; one vital sign per message; retry does not duplicate |
| 10 Audit | PASS | the message log records every inbound ORU with its ACK code |
| 11 Docs | PASS | this report; LEDGER row; chunk-04 FINAL |
| 12 Exit item | PASS (partial) | 04.09 exit's device slice |

## 5. Tests

Named PIT **`deviceGatewayCoverage`** (full chain: 121 PIT + 57 unit, 0 failures; JaCoCo 84.85%):

1. An ORU^R01 with HR, SpO2 and temperature produces **one** vital sign with all three values and `sourceDevice = PHILIPS_MX800`.
2. The same message replayed (same MSH-10) does not add a second vital sign.
3. An ORU with only an unknown analyte code returns `AE` with `ORU_NO_RECOGNISED_VITALS` — an error, not a silent drop.

## 6. What is still owed

- **Per-vendor code maps** (`exp:E7`) — the mnemonics above are common ones; each vendor's interface guide adds or renames codes, and that is a spec, not a guess.
- **24 h / 8-bed device soak, exactly-once charting, alert latency < 10 s** — needs real monitors and ventilators.
- **Per-tenant MLLP routing** — the listener has no request context, so it resolves the primary hospital. A device registry (which device belongs to which hospital) would close this; it needs the vendor device list.
- **Ventilator-specific observations** (vent mode, PEEP, tidal volume) — recorded as `ETCO2` only today; the rest belong to the per-vendor map.

## 7. Deviations

- **A rejected ORU imports in its own transaction** (`REQUIRES_NEW`). Without it, the failure marked the receive transaction rollback-only and the message log — the record that the device message arrived at all — could not be written. The eval harness hit the same trap; this is the second place it mattered.
- **Unrecognised ORU content is an error, not a no-op.** ACKing a message the platform did not chart would be the silent drop 02.01 forbids.

## 8. Second slice: per-vendor code maps are data

The section's remaining code-level gap was "each vendor's own mnemonic codes". Those are now rows, not a release (`V127`).

- `imaging.device_code_map` maps one vendor code to one canonical field (`HEART_RATE`, `SYSTOLIC`, `DIASTOLIC`, `SPO2`, `RESP_RATE`, `TEMPERATURE`, `ETCO2`), per hospital.
- `POST /api/v1/imaging/device-code-maps {vendorCode, vitalField}` upserts; a field outside the canonical set is a 400.
- The gateway asks the hospital's map **first** and falls back to the built-in LOINC/mnemonic table, so an unmapped vendor code is still refused rather than guessed.

**PIT `deviceCodeMapCoverage`:** an ORU with `ACME_HR` is refused (`AE`, `ORU_NO_RECOGNISED_VITALS`) until the hospital maps `ACME_HR → HEART_RATE`; the same message then charts 77 as a heart rate with `sourceDevice = ACME_MONITOR`; an unknown target field is refused; the map is listed.

**Still owed:** the vendor's actual code list (`exp:E7` content), the 24 h / 8-bed hardware soak, and per-tenant MLLP routing (the listener still resolves the primary hospital).