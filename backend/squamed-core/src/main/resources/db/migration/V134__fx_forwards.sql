-- 08.06: the international desk. A forward contract is a commitment to exchange a notional at a fixed
-- rate on a maturity date; until it settles, its value moves with the closing rate and the difference is
-- unrealised.
CREATE TABLE IF NOT EXISTS finance.fx_forward (
  id UUID PRIMARY KEY,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  created_by UUID,
  updated_by UUID,
  version BIGINT NOT NULL DEFAULT 0,
  hospital_id UUID NOT NULL,
  counterparty VARCHAR(200) NOT NULL,
  base_currency VARCHAR(10) NOT NULL,
  quote_currency VARCHAR(10) NOT NULL,
  notional NUMERIC(18, 2) NOT NULL,
  contracted_rate NUMERIC(18, 8) NOT NULL,
  maturity DATE NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
  settled_at TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS ix_fx_forward_hospital ON finance.fx_forward (hospital_id, status);
