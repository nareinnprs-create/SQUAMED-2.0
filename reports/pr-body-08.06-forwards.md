Forward cover: a commitment to exchange a notional at a fixed rate on a maturity date, marked to the closing rate until it settles.

## What is built

| Deliverable | How |
|---|---|
| `POST /api/v1/finance/fx-forwards` | Counterparty, pair, notional, contracted rate, maturity. Refused: past maturity, zero/negative notional or rate, same-currency pair |
| `GET /api/v1/finance/fx-forwards?asOf` | The desk, with the closing rate and mark-to-market `notional × (closing − contracted)`. No rate for the pair means **no valuation**, never 1:1 |
| `GET /api/v1/finance/fx-exposure?asOf` | Open contracts grouped by pair: notional and mark-to-market |
| `POST /api/v1/finance/fx-forwards/{id}/settle` | A settled contract leaves the open exposure |
| Storage | `V134` `finance.fx_forward` |

**Not posted to the ledger, deliberately.** An open forward is a commitment; booking an unrealised gain on it at every close is an accounting policy the hospital must choose. This computes the number and does not decide what to do with it — the same restraint as the procurement award workflow.

## A precision bug this caught

The first version derived the closing rate with `convert(1, base, quote)`, which rounds money to two decimals: 0.026 became 0.03, and the mark-to-market on a 100,000 JPY contract was wrong by 500 QAR. The rate is now read from the rate table at full precision (8 dp), with the inverse pair handled explicitly.

## Test

`fxForwardCoverage`: 100,000 JPY at 0.025 → unvalued when no rate exists at the valuation date → closing 0.026 gives mark-to-market **100 QAR** → the exposure line carries the notional and the same 100 → settling empties the open exposure. Past maturity and a same-currency pair are refused with 400.

The unvalued case is asserted at a *past* valuation date because the rate table is global and persists between runs — a rate recorded once stays.
