# Squamed 2.0 — capability sheet for a hospital conversation

What this is: an honest one-pager. Left column is what a hospital can see working in the demo today.
Middle is what is built and waiting for *their* input. Right is what is not in v1 — say so before they ask.

Run the demo with `pwsh scripts/demo-all.ps1` against a running app: **seven chunk-exit demos, ~241
checks, zero failures**. It is the product doing the work over HTTP, not a slide.

## 1. Works today — show it

| Area | What the demo proves |
|---|---|
| Patient & front office | Registration, MRN, appointments, queue, kiosk check-in, TV display, consent, notifications |
| Clinical | Encounters, orders, laboratory (incl. HL7/ASTM ingest), radiology, pharmacy dispensing, eMAR with barcode hard-block and high-alert double check |
| Revenue cycle | Charges → invoice → payment → refund, package pricing, tax, insurance/TPA capture, collections, trial balance |
| Inpatient & surgery | ER → admission → bed → nursing assessment/care plan → ICU flowsheet → OT with WHO checklist → PACU → discharge → final bill |
| AI | Scribe draft + clinician correction capture, command path, governance (kill switch, token cap, cost) |
| Enterprise | Multi-hospital groups, consolidated finance with intercompany elimination, FX revaluation, translation reserve, per-hospital reporting timezone |
| Ecosystem | Developer portal (apps, keys, webhooks, agents), marketplace (certify → publish → install), generated SDK with a drift gate |
| Deployment | Docker compose (15 services), six k8s overlays, on-prem data component, digest-pinned dependencies |

## 2. Built, waiting for your input — say "this is wired, give us X"

| Needs from you | What is already there |
|---|---|
| **Payer claim files** (TPA / PM-JAY / CGHS) and a payment gateway | Canonical claim assembly, payer capture, recon, GST split with a validated state master |
| **DLT header + WABA sender** | Outbound channel with per-hospital consent gates and skip statuses |
| **eSign certificate** | PIN/ESIGN signing with an audited fallback |
| **ABDM HIP/HIU credentials** | Consent artefacts and the exchange surface, sandbox-ready |
| **Video SDK + payment link** for telemedicine | Consult lifecycle, RMP licence binding to the doctor, first-consult-video rule |
| **Device vendor code list** | Device gateway with per-hospital code maps; unmapped codes are refused, not guessed |
| **Your 22 specialty packs** | Pack schema + installer; contents are clinical, so they must be reviewed |
| **A second region** | Mode settings, sovereign egress block, licence states, residency-ready overlays |

## 3. Not in v1 — name it first

| Not included | Why |
|---|---|
| Prescriptive CDS | Needs a counsel opinion per jurisdiction |
| Group tender / split-award workflow | A purchasing policy decision, not a feature |
| Third-party tool code inside agents | Sandbox is closed-set until that is decided |
| Recorded-consult AI gold set | Needs ~200 consented recordings before the scribe gates can be enforced |

## 4. The two numbers to quote, and how

- **"Everything a ward, a lab, a pharmacy and a finance office does end to end is working and demonstrated
  by 241 automated checks."** True.
- **"Integrations are wired and waiting for your credentials."** True for the middle column.

Do **not** quote a "percent complete". If someone asks, the honest answer is: the product journey is
complete; each integration closes when the hospital supplies its own artefact. That is a normal hospital
software conversation, and it is the truth.
