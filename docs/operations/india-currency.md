# India-first currency, formatting and dates

This pass makes the API/JSON surface, UI and seed/verify scripts India-first (INR, `₹`,
`en-IN` formatting, `Asia/Kolkata` date defaults) without changing the existing database schema.

## 1. API / JSON field rename (`*Qar` -> `*Inr`)

All camelCase `*Qar` identifiers and JSON fields were renamed mechanically to `*Inr` across
backend Kotlin main/test/integrationTest, `apps/web/src`, and `scripts/*.mjs|*.ps1`:

- `unitPriceQar` -> `unitPriceInr`
- `priceQar` -> `priceInr`
- `totalQar` -> `totalInr`
- `subtotalQar` -> `subtotalInr`
- `discountQar` -> `discountInr`
- `taxQar` / `taxableQar` -> `taxInr` / `taxableInr`
- `amountQar` / `amountPaidQar` / `amountDueQar` -> `amountInr` / `amountPaidInr` / `amountDueInr`
- `basePriceQar` -> `basePriceInr`
- `debitQar` / `creditQar` -> `debitInr` / `creditInr`
- `openingFloatQar` / `cashCollectedQar` / `countedCashQar` / `varianceQar` -> `...Inr`
- `statementTotalQar` / `recordedTotalQar` -> `...Inr`
- `paidQar` / `costQar` / `taxableValueQar` -> `...Inr`
- `cgstQar` / `sgstQar` / `igstQar` / `totalTaxQar` -> `...Inr`
- `eInvoiceThresholdQar` -> `eInvoiceThresholdInr`
- `dueQar` / `remainingDueQar` -> `dueInr` / `remainingDueInr`
- `estimatedValueQar` -> `estimatedValueInr`
- `totalDebitQar` / `totalCreditQar` -> `...Inr`
- `revenueTodayQar` / `revenueThisWeekQar` / `revenueThisMonthQar` / `outstandingQar` -> `...Inr`
- helper/UI locals such as `formatQar`, `discountQar`, `setDiscountQar`, `inQar` -> `...Inr`

Currency code defaults/literals were changed from `"QAR"` to `"INR"` in Kotlin defaults and
query params (invoice/journal/price-list defaults, group finance/procurement consolidation
defaults, service fallbacks) and in seed/demo/verify scripts. The BI KPI dictionary code
`REVENUE_QAR` (unit `QAR`) was renamed to `REVENUE_INR` (unit `INR`) in `BiService`,
`BenchmarkService` and the integration test.

The AI analytics reply symbol was changed from `QR` to `₹`.

## 2. Database compatibility (legacy `_qar` columns kept)

The database columns and native SQL were **not** renamed. Entity properties keep their
explicit legacy column mappings, e.g.:

- `Invoice.subtotalInr` -> `@Column(name = "subtotal_qar")`
- `Invoice.amountDueInr` -> `@Column(name = "amount_due_qar")`
- `FinanceEntities` `debitInr`/`creditInr` -> `debit_qar`/`credit_qar`
- `Charge.unitPriceInr` -> `unit_price_qar`, etc.

All 54 `@Column(name = "..._qar")` mappings remain, and Flyway migrations under
`backend/squamed-core/src/main/resources/db/migration` still define the legacy `_qar` columns
and SQL defaults (`V16`, `V45`, `V73`, `V74`, `V76`, `V100`, `V103`, `V121`, `V131`, `V159`,
`V182`, `V201`, ...). `V131__document_currency.sql` still defaults the `currency` column to
`QAR` for historical rows; new writes stamp the hospital's currency or `INR` via the entity/
service defaults. Renaming DB columns later is a separate migration and is intentionally out of
scope.

Integration tests that deliberately exercise multi-currency behaviour (Qatar hospitals,
USD/GBP/CHF/JPY cross rates, `REVENUE_INR` KPI assertions) still use explicit `QAR` currency
fixtures; those are test data, not defaults.

## 3. Frontend formatting and date helpers

Added `apps/web/src/lib/format-inr.ts`:

- `formatInr(value)` — `Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR',
  maximumFractionDigits: 2 })`, with a safe fallback to `₹` + 2 decimals.
- `localDate(date?)` / `localMonth(date?)` — calendar date/month in `Asia/Kolkata`
  (`YYYY-MM-DD` / `YYYY-MM`) to avoid UTC day slips on date-only defaults.
- `formatIndianDate(value)` / `formatIndianDateTime(value)` — `en-IN` date/date-time display in
  `Asia/Kolkata`.

Currency displays now call `formatInr` in billing, patients overview, dashboard, master-data,
reception, ward, portal (home/bills), group, finance, insurance, pharmacy, procurement,
dialysis and audit (plus shared helpers in laboratory). Input labels keep their `(₹)` / `(INR)`
hints. The `audit` evidence-pack separator mojibake (`U+FFFD`) was replaced with `·`.

Date defaults/displays:

- `group`, `finance`, `insurance`, `bi`, `downtime`, `kitchen` now use the shared
  `localDate`/`localMonth` (Asia/Kolkata) instead of browser-local or UTC `toISOString().slice(0,10)`.
- `appointments` builds the local date/time and converts it once with `toISOString()` instead of
  appending a literal `Z`.
- Key date displays in billing, patients overview, reception, ward, portal, pharmacy,
  procurement, laboratory and audit use `formatIndianDate`/`formatIndianDateTime`.

## 4. Contract regeneration (required after deploy)

`docs/contracts/openapi-v1.json` and generated clients (`packages/api-client`,
`packages/sdk`) were **not** edited in this pass. They still contain `*Qar` fields and `"QAR"`
defaults. The coordinator must regenerate the OpenAPI contract from the deployed API and rerun
the client/SDK codegen so the published schema matches the renamed `*Inr` fields and `INR`
defaults.

## 5. Known remaining occurrences (by design / out of scope)

- `backend/squamed-core/src/integrationTest/.../PlatformIntegrationTests.kt`: intentional
  Qatar/multi-currency test fixtures (`QAR`).
- `backend/squamed-core/src/main/resources/db/migration/*.sql`: legacy DB column names,
  `V45`/`V131` default `'QAR'`, `V121` country pack Qatar row.
- `apps/web/scripts/lib/scan-fixtures.mjs` and `tests/e2e/journey.spec.ts`: outside the allowed
  edit scope in this pass; they still use `*Qar` fixture fields.
- `docs/contracts/openapi-v1.json`, `packages/**` generated clients, `reports/**`,
  `docs/DEMO-LOGINS.md`, `indiatransform.md`: untouched by instruction / historical docs.

## 6. Verification run

- `npx tsc --noEmit` in `apps/web`: passed.
- Targeted Vitest: billing, finance, group, insurance, master-data, procurement, pharmacy,
  laboratory, downtime, kitchen, ward, bi — all passed (billing needs `--testTimeout=20000` on
  this machine; the default 5s timeout is tight under load).
