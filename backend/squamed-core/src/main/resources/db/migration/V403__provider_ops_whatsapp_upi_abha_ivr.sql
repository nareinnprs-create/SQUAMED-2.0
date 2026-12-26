-- V403: Provider Ops - WhatsApp/DLT, UPI QR, ABHA OAuth, IVR
-- Provider accounts, outbound messages/attempts, callbacks, UPI QR codes,
-- ABHA OAuth sessions and IVR call requests.
CREATE SCHEMA IF NOT EXISTS providerops;

CREATE TABLE IF NOT EXISTS providerops.provider_account (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    provider_type VARCHAR(20) NOT NULL CHECK (provider_type IN ('WHATSAPP', 'DLT', 'UPI', 'ABHA', 'IVR', 'SMS', 'PAYMENT')),
    provider_name VARCHAR(160) NOT NULL,
    endpoint_url VARCHAR(500),
    credential_ref VARCHAR(200),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_providerops_account_hospital
    ON providerops.provider_account (hospital_id, provider_type, status);

CREATE TABLE IF NOT EXISTS providerops.provider_message (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    provider_account_id UUID REFERENCES providerops.provider_account(id) ON DELETE SET NULL,
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    channel VARCHAR(20) NOT NULL,
    template_code VARCHAR(80),
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    recipient VARCHAR(160),
    body TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'SENT', 'DELIVERED', 'FAILED')),
    sent_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_providerops_message_hospital
    ON providerops.provider_message (hospital_id, status, channel);
CREATE INDEX IF NOT EXISTS idx_providerops_message_patient
    ON providerops.provider_message (hospital_id, patient_id);
CREATE INDEX IF NOT EXISTS idx_providerops_message_account
    ON providerops.provider_message (hospital_id, provider_account_id);

CREATE TABLE IF NOT EXISTS providerops.send_attempt (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    message_id UUID REFERENCES providerops.provider_message(id) ON DELETE SET NULL,
    attempt_no INT NOT NULL DEFAULT 1,
    response_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'SUCCESS', 'FAILED')),
    attempted_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_providerops_attempt_hospital
    ON providerops.send_attempt (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_providerops_attempt_message
    ON providerops.send_attempt (hospital_id, message_id);

CREATE TABLE IF NOT EXISTS providerops.provider_callback (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    provider_type VARCHAR(20) NOT NULL CHECK (provider_type IN ('WHATSAPP', 'DLT', 'UPI', 'ABHA', 'IVR', 'SMS', 'PAYMENT')),
    callback_ref VARCHAR(160),
    payload TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'RECEIVED' CHECK (status IN ('RECEIVED', 'PROCESSED', 'FAILED')),
    received_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_providerops_callback_hospital
    ON providerops.provider_callback (hospital_id, provider_type, status);

CREATE TABLE IF NOT EXISTS providerops.upi_qr (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    invoice_ref VARCHAR(120),
    amount_inr NUMERIC(14, 2) NOT NULL CHECK (amount_inr >= 0),
    upi_uri VARCHAR(500),
    status VARCHAR(20) NOT NULL DEFAULT 'GENERATED' CHECK (status IN ('GENERATED', 'PAID', 'EXPIRED')),
    paid_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_providerops_upi_hospital
    ON providerops.upi_qr (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_providerops_upi_patient
    ON providerops.upi_qr (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS providerops.abha_oauth_session (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    abha_address VARCHAR(100),
    state_token VARCHAR(160),
    status VARCHAR(20) NOT NULL DEFAULT 'INITIATED' CHECK (status IN ('INITIATED', 'LINKED', 'FAILED')),
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_providerops_abha_session_hospital
    ON providerops.abha_oauth_session (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_providerops_abha_session_patient
    ON providerops.abha_oauth_session (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS providerops.ivr_call_request (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    phone VARCHAR(20) NOT NULL,
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    purpose VARCHAR(200),
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'CALLED', 'COMPLETED', 'FAILED')),
    called_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_providerops_ivr_hospital
    ON providerops.ivr_call_request (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_providerops_ivr_patient
    ON providerops.ivr_call_request (hospital_id, patient_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'providerops', 'read', 'provider', 'Read provider ops accounts, messages, attempts, callbacks, UPI QR, ABHA sessions and IVR calls'),
    (gen_random_uuid(), 'providerops', 'write', 'provider', 'Manage provider ops accounts, attempts, callbacks, UPI QR, ABHA sessions and IVR calls'),
    (gen_random_uuid(), 'providerops', 'send', 'message', 'Send and update provider ops messages')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'providerops:read:provider'),
        ('SYSTEM_ADMIN', 'providerops:write:provider'),
        ('SYSTEM_ADMIN', 'providerops:send:message'),
        ('HOSPITAL_ADMIN', 'providerops:read:provider'),
        ('HOSPITAL_ADMIN', 'providerops:write:provider'),
        ('HOSPITAL_ADMIN', 'providerops:send:message'),
        ('RECEPTIONIST', 'providerops:read:provider'),
        ('RECEPTIONIST', 'providerops:write:provider'),
        ('RECEPTIONIST', 'providerops:send:message'),
        ('FRONT_DESK', 'providerops:read:provider'),
        ('FRONT_DESK', 'providerops:write:provider'),
        ('FRONT_DESK', 'providerops:send:message'),
        ('PATIENT_EXPERIENCE_OFFICER', 'providerops:read:provider'),
        ('PATIENT_EXPERIENCE_OFFICER', 'providerops:write:provider'),
        ('PATIENT_EXPERIENCE_OFFICER', 'providerops:send:message'),
        ('DOCTOR', 'providerops:read:provider'),
        ('DOCTOR', 'providerops:send:message'),
        ('NURSE', 'providerops:read:provider'),
        ('NURSE', 'providerops:send:message'),
        ('DPO', 'providerops:read:provider')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
