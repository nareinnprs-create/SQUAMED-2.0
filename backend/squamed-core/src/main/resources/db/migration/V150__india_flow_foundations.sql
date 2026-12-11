-- India flow foundations (H1): registration can carry age instead of a date of birth, and the
-- family names an Indian registration desk uses; the queue can be doctor-wise; an invoice knows
-- whether it is an outpatient or inpatient bill.

ALTER TABLE patient.patient_record ADD COLUMN IF NOT EXISTS age_years integer;
ALTER TABLE patient.patient_record ADD COLUMN IF NOT EXISTS dob_estimated boolean NOT NULL DEFAULT false;
ALTER TABLE patient.patient_record ADD COLUMN IF NOT EXISTS father_name varchar(160);
ALTER TABLE patient.patient_record ADD COLUMN IF NOT EXISTS spouse_name varchar(160);

ALTER TABLE queue.queue_entry ADD COLUMN IF NOT EXISTS doctor_id uuid;

ALTER TABLE billing.invoice ADD COLUMN IF NOT EXISTS invoice_type varchar(20) NOT NULL DEFAULT 'OP';

CREATE INDEX IF NOT EXISTS idx_patient_record_father ON patient.patient_record (hospital_id, father_name);
