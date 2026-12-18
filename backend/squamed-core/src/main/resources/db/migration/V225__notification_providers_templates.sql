-- V225: outbound notification providers, templates, dispatch retry metadata.
-- Providers are configurable per hospital + channel (Twilio SMS, WhatsApp Cloud API, SMTP,
-- generic HTTP, sandbox). Secrets stay in provider_config and are masked by the API; templates
-- are seeded globally and can be overridden per hospital. Rollback note: additive only.

ALTER TABLE notifications.notification_request
    ADD COLUMN IF NOT EXISTS template_code VARCHAR(60),
    ADD COLUMN IF NOT EXISTS provider VARCHAR(40),
    ADD COLUMN IF NOT EXISTS attempt_count INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS max_attempts INTEGER NOT NULL DEFAULT 8,
    ADD COLUMN IF NOT EXISTS last_attempt_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS next_attempt_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS payload TEXT;

CREATE TABLE IF NOT EXISTS notifications.provider_config (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    channel     VARCHAR(20) NOT NULL,
    provider    VARCHAR(40) NOT NULL DEFAULT 'sandbox',
    enabled     BOOLEAN NOT NULL DEFAULT TRUE,
    config      JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_by  UUID,
    version     BIGINT NOT NULL DEFAULT 0,
    UNIQUE (hospital_id, channel)
);

CREATE TABLE IF NOT EXISTS notifications.template (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID,
    code        VARCHAR(60) NOT NULL,
    name        VARCHAR(120) NOT NULL,
    subject     VARCHAR(255),
    body        TEXT NOT NULL,
    enabled     BOOLEAN NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_by  UUID,
    version     BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_notification_template_scope_code
    ON notifications.template (COALESCE(hospital_id, '00000000-0000-0000-0000-000000000000'::uuid), code);

INSERT INTO notifications.template (hospital_id, code, name, subject, body)
VALUES
    (NULL, 'appointment_confirmation', 'Appointment confirmation', 'Appointment confirmed',
     'Dear {{patientName}}, your appointment at {{hospitalName}} is confirmed for {{appointmentTime}}. Reference: {{appointmentId}}.'),
    (NULL, 'visit_token', 'Visit / token', 'Visit token {{tokenNumber}}',
     'Dear {{patientName}}, your visit at {{hospitalName}} is registered. Token: {{tokenNumber}}. Reference: {{visitNumber}}.'),
    (NULL, 'discharge_summary', 'Discharge summary', 'Discharge summary ready',
     'Dear {{patientName}}, you were discharged from {{hospitalName}} on {{dischargeDate}}. {{summary}} Follow-up: {{followUpPlan}}. Instructions: {{instructions}}.'),
    (NULL, 'critical_lab_alert', 'Critical lab alert', 'Urgent lab result',
     'Dear {{patientName}}, an urgent laboratory result ({{testName}}: {{resultValue}}) needs attention. Please contact {{hospitalName}} immediately.'),
    (NULL, 'payment_receipt', 'Payment receipt', 'Payment receipt {{invoiceNumber}}',
     'Dear {{patientName}}, we received {{amountPaid}} against invoice {{invoiceNumber}} at {{hospitalName}}. Outstanding balance: {{amountDue}}.')
ON CONFLICT DO NOTHING;

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'notification', 'manage', 'provider', 'Configure outbound notification providers'),
    (gen_random_uuid(), 'notification', 'manage', 'template', 'Manage outbound notification templates')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM identity.role r
JOIN identity.permission p
  ON p.domain = 'notification' AND p.action = 'manage' AND p.resource IN ('provider', 'template')
WHERE r.name IN ('SYSTEM_ADMIN', 'HOSPITAL_ADMIN')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM identity.role r
JOIN identity.permission p ON p.domain = 'notification' AND p.action = 'send' AND p.resource = 'notification'
WHERE r.name = 'HOSPITAL_ADMIN'
ON CONFLICT DO NOTHING;
