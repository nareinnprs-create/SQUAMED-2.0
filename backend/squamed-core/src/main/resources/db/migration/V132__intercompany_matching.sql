-- 08.06: intercompany matching. Each hospital books its own side of an intercompany transaction; the
-- counterparty confirms the amount it actually booked. Matched amounts are eliminated in full,
-- discrepant ones only up to the agreed amount, so the difference stays visible to the group CFO.
ALTER TABLE finance.intercompany_transaction
  ADD COLUMN IF NOT EXISTS counterparty_amount NUMERIC(14, 2),
  ADD COLUMN IF NOT EXISTS counterparty_confirmed_at TIMESTAMPTZ,
  ADD COLUMN IF NOT EXISTS counterparty_confirmed_by UUID;
