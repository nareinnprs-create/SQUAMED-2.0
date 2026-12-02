-- 00.02 follow-up: receipt and accession numbers were `max + 1` over a *global* maximum, so two kiosks or
-- two accessioning desks could take the same number - and one hospital's numbering leaked into another's.
-- A counter row per (hospital, kind) makes the increment atomic.
CREATE TABLE IF NOT EXISTS platform.document_counter (
  hospital_id UUID NOT NULL,
  kind VARCHAR(40) NOT NULL,
  value BIGINT NOT NULL,
  PRIMARY KEY (hospital_id, kind)
);
