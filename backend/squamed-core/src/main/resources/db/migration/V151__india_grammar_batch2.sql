-- India OPD/IPD grammar, batch 2:
--  * the prescriber's registration number and qualification travel with the prescription (Schedule H);
--  * the 1-0-1 (morning-afternoon-night) frequency the Indian desk writes;
--  * a free follow-up window on the visit;
--  * a per-room daily tariff for the inpatient bill.

ALTER TABLE clinical.prescription ADD COLUMN IF NOT EXISTS frequency_code varchar(20);
ALTER TABLE clinical.prescription ADD COLUMN IF NOT EXISTS prescriber_registration varchar(40);
ALTER TABLE clinical.prescription ADD COLUMN IF NOT EXISTS prescriber_qualification varchar(120);

ALTER TABLE identity.user_profile ADD COLUMN IF NOT EXISTS registration_number varchar(40);
ALTER TABLE identity.user_profile ADD COLUMN IF NOT EXISTS qualification varchar(120);

ALTER TABLE reception.visit_registration ADD COLUMN IF NOT EXISTS fee_waived boolean NOT NULL DEFAULT false;
ALTER TABLE reception.visit_registration ADD COLUMN IF NOT EXISTS follow_up_of uuid;

ALTER TABLE hospital_config.room ADD COLUMN IF NOT EXISTS tariff_per_day numeric(12, 2) NOT NULL DEFAULT 0;
