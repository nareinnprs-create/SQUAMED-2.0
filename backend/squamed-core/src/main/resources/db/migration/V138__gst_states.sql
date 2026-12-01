-- 08.05: the GST split compared two free-text state strings, so "Karnataka" and "KA" were different
-- states and a typo silently produced IGST instead of CGST+SGST. These are the official state codes.
CREATE TABLE IF NOT EXISTS country.gst_state (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  created_by UUID,
  updated_by UUID,
  version BIGINT NOT NULL DEFAULT 0,
  country_code VARCHAR(2) NOT NULL,
  code VARCHAR(2) NOT NULL,
  name VARCHAR(80) NOT NULL
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_gst_state_code ON country.gst_state (country_code, code);
CREATE UNIQUE INDEX IF NOT EXISTS uq_gst_state_name ON country.gst_state (country_code, lower(name));

INSERT INTO country.gst_state (country_code, code, name) VALUES
  ('IN', '01', 'Jammu and Kashmir'),
  ('IN', '02', 'Himachal Pradesh'),
  ('IN', '03', 'Punjab'),
  ('IN', '04', 'Chandigarh'),
  ('IN', '05', 'Uttarakhand'),
  ('IN', '06', 'Haryana'),
  ('IN', '07', 'Delhi'),
  ('IN', '08', 'Rajasthan'),
  ('IN', '09', 'Uttar Pradesh'),
  ('IN', '10', 'Bihar'),
  ('IN', '11', 'Sikkim'),
  ('IN', '12', 'Arunachal Pradesh'),
  ('IN', '13', 'Nagaland'),
  ('IN', '14', 'Manipur'),
  ('IN', '15', 'Mizoram'),
  ('IN', '16', 'Tripura'),
  ('IN', '17', 'Meghalaya'),
  ('IN', '18', 'Assam'),
  ('IN', '19', 'West Bengal'),
  ('IN', '20', 'Jharkhand'),
  ('IN', '21', 'Odisha'),
  ('IN', '22', 'Chhattisgarh'),
  ('IN', '23', 'Madhya Pradesh'),
  ('IN', '24', 'Gujarat'),
  ('IN', '25', 'Daman and Diu'),
  ('IN', '26', 'Dadra and Nagar Haveli and Daman and Diu'),
  ('IN', '27', 'Maharashtra'),
  ('IN', '28', 'Andhra Pradesh (undivided)'),
  ('IN', '29', 'Karnataka'),
  ('IN', '30', 'Goa'),
  ('IN', '31', 'Lakshadweep'),
  ('IN', '32', 'Kerala'),
  ('IN', '33', 'Tamil Nadu'),
  ('IN', '34', 'Puducherry'),
  ('IN', '35', 'Andaman and Nicobar Islands'),
  ('IN', '36', 'Telangana'),
  ('IN', '37', 'Andhra Pradesh'),
  ('IN', '38', 'Ladakh'),
  ('IN', '97', 'Other Territory'),
  ('IN', '99', 'Centre Jurisdiction')
ON CONFLICT DO NOTHING;
