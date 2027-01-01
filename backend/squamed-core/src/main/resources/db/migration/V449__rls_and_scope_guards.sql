-- V449: Postgres Row Level Security for high-sensitivity clinical/financial tables.
-- Policies read app.hospital_id and app.bypass_rls (set per borrowed connection by TenantAwareDataSource).
-- Safety escape hatch: when app.hospital_id is unset/blank (background jobs, migrations, platform admin
-- or tests without a request context) or app.bypass_rls = 'on', the row is visible - avoiding an outage
-- while the application context is not configured. Hospital-bound requests set a UUID and bypass off.
-- Idempotent: policies are created only when absent; ENABLE/FORCE RLS are repeatable.
-- Rollback: ALTER TABLE ... DISABLE ROW LEVEL SECURITY; DROP POLICY IF EXISTS tenant_isolation ON ...

DO $$
DECLARE
    target text;
    schema_name text;
    table_name text;
BEGIN
    FOREACH target IN ARRAY ARRAY[
        'patient.patient_record',
        'clinical.encounter',
        'billing.invoice',
        'pharmacy.dispensation',
        'ipd.admission'
    ]
    LOOP
        schema_name := split_part(target, '.', 1);
        table_name := split_part(target, '.', 2);
        IF NOT EXISTS (
            SELECT 1
            FROM pg_policies
            WHERE schemaname = schema_name
              AND tablename = table_name
              AND policyname = 'tenant_isolation'
        ) THEN
            EXECUTE format(
                'CREATE POLICY tenant_isolation ON %s
                 USING (
                   current_setting(''app.bypass_rls'', true) = ''on''
                   OR nullif(current_setting(''app.hospital_id'', true), '''') IS NULL
                   OR hospital_id IS NULL
                   OR hospital_id::text = current_setting(''app.hospital_id'', true)
                 )
                 WITH CHECK (
                   current_setting(''app.bypass_rls'', true) = ''on''
                   OR nullif(current_setting(''app.hospital_id'', true), '''') IS NULL
                   OR hospital_id IS NULL
                   OR hospital_id::text = current_setting(''app.hospital_id'', true)
                 )',
                target
            );
        END IF;
        EXECUTE format('ALTER TABLE %s ENABLE ROW LEVEL SECURITY', target);
        EXECUTE format('ALTER TABLE %s FORCE ROW LEVEL SECURITY', target);
    END LOOP;
END $$;

-- billing.payment has no hospital_id column: scope through its invoice.
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_policies
        WHERE schemaname = 'billing'
          AND tablename = 'payment'
          AND policyname = 'tenant_isolation'
    ) THEN
        CREATE POLICY tenant_isolation ON billing.payment
        USING (
          current_setting('app.bypass_rls', true) = 'on'
          OR nullif(current_setting('app.hospital_id', true), '') IS NULL
          OR EXISTS (
            SELECT 1 FROM billing.invoice i
            WHERE i.id = billing.payment.invoice_id
              AND (i.hospital_id IS NULL OR i.hospital_id::text = current_setting('app.hospital_id', true))
          )
        )
        WITH CHECK (
          current_setting('app.bypass_rls', true) = 'on'
          OR nullif(current_setting('app.hospital_id', true), '') IS NULL
          OR EXISTS (
            SELECT 1 FROM billing.invoice i
            WHERE i.id = billing.payment.invoice_id
              AND (i.hospital_id IS NULL OR i.hospital_id::text = current_setting('app.hospital_id', true))
          )
        );
    END IF;
    ALTER TABLE billing.payment ENABLE ROW LEVEL SECURITY;
    ALTER TABLE billing.payment FORCE ROW LEVEL SECURITY;
END $$;
