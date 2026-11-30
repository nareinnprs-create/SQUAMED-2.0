-- V131: document currency on invoices and journal entries (chunk-08 section 08.05)
-- The billing and finance tables were built for one currency and named their amount columns *_qar.
-- A second market needs the unit written down, so an invoice and a journal entry now carry the
-- currency their amounts are in. The column names are left alone: renaming them is a mechanical
-- follow-up across every query, view and client field, and doing it in the same migration as the
-- behaviour change would make both harder to review.
-- Rollback note: additive only - drop the two columns.

ALTER TABLE billing.invoice
    ADD COLUMN IF NOT EXISTS currency VARCHAR(10) NOT NULL DEFAULT 'QAR';

ALTER TABLE finance.journal_entry
    ADD COLUMN IF NOT EXISTS currency VARCHAR(10) NOT NULL DEFAULT 'QAR';

CREATE INDEX IF NOT EXISTS idx_billing_invoice_currency ON billing.invoice (hospital_id, currency);
