Consolidation translated **everything** at the closing rate. Under IAS 21, income and expenses translate at the period's **average** rate, and the difference against the closing rate is the translation reserve.

## What is built

| Deliverable | How |
|---|---|
| Average rate | `averageRateFor` takes the mean of the rates recorded inside the period (direct pair, else inverse at 8 dp). No rate inside the period → the closing rate stands in, rather than inventing a number |
| Revenue and expenses | Translated at the **average** rate |
| Receivables and payables | Stay at the **closing** rate — correct for monetary balances |
| Reporting | Each hospital row carries `averageRate` and `translationAdjustment` (period result × (closing − average)); the group carries `totalTranslationReserve` |

**Reported, not posted.** The reserve is an equity movement; whether to book it and to which account is the hospital's accounting policy. This computes the number and stops.

## A precision fix that came with it

`rateFor` derived the displayed rate through `convert(1, …)`, which rounds to two decimals. Rates are now read from the table at 8 dp: 1/0.2747 is 3.640335, not 3.64 — the difference between 2548.2 and 2548.0 on a 700 invoice.

## Test

`translationReserveCoverage`: a CHF hospital reports in QAR over October with rates 4.00 and 4.10 →

- average **4.05**
- revenue 700 × 4.05 = **2835.00** (not 2870 at the close)
- translation adjustment **35.00**, and the same as the group reserve

The pair (CHF/QAR) and month (October) are unique to this test: the rate table is global and persists between runs, which is exactly how an earlier slice broke a neighbouring test. That lesson is now applied rather than re-learned.
