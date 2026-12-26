-- V381: Staff Experience Plus - role cockpits, training, support, saved views
CREATE SCHEMA IF NOT EXISTS staffexp;

CREATE TABLE IF NOT EXISTS staffexp.role_cockpit_config (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    role_code VARCHAR(60) NOT NULL,
    name VARCHAR(160) NOT NULL,
    landing_path VARCHAR(240),
    widgets TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_staffexp_cockpit_hospital
    ON staffexp.role_cockpit_config (hospital_id, status, role_code);

CREATE TABLE IF NOT EXISTS staffexp.training_course (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    course_code VARCHAR(60) NOT NULL,
    title VARCHAR(200) NOT NULL,
    role_code VARCHAR(60),
    duration_minutes INT,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'RETIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_staffexp_course_hospital
    ON staffexp.training_course (hospital_id, status, role_code);

CREATE TABLE IF NOT EXISTS staffexp.training_assignment (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    course_id UUID REFERENCES staffexp.training_course(id) ON DELETE SET NULL,
    staff_name VARCHAR(160) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ASSIGNED' CHECK (status IN ('ASSIGNED', 'COMPLETED', 'FAILED')),
    score_pct INT,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_staffexp_assignment_hospital
    ON staffexp.training_assignment (hospital_id, status, staff_name);
CREATE INDEX IF NOT EXISTS idx_staffexp_assignment_course
    ON staffexp.training_assignment (hospital_id, course_id);

CREATE TABLE IF NOT EXISTS staffexp.super_user_certification (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    staff_name VARCHAR(160) NOT NULL,
    role_code VARCHAR(60) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'CERTIFIED', 'EXPIRED')),
    certified_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    certified_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_staffexp_superuser_hospital
    ON staffexp.super_user_certification (hospital_id, status, role_code);

CREATE TABLE IF NOT EXISTS staffexp.support_ticket (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    ticket_no VARCHAR(60) NOT NULL,
    subject VARCHAR(200) NOT NULL,
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    sla_hours INT,
    due_at TIMESTAMPTZ,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'IN_PROGRESS', 'RESOLVED', 'BREACHED')),
    resolved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_staffexp_ticket_hospital
    ON staffexp.support_ticket (hospital_id, status, priority);
CREATE INDEX IF NOT EXISTS idx_staffexp_ticket_no
    ON staffexp.support_ticket (hospital_id, ticket_no);

CREATE TABLE IF NOT EXISTS staffexp.saved_view (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    user_id UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    module_code VARCHAR(60) NOT NULL,
    name VARCHAR(160) NOT NULL,
    filter_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_staffexp_savedview_hospital
    ON staffexp.saved_view (hospital_id, module_code, status);

CREATE TABLE IF NOT EXISTS staffexp.help_article (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    slug VARCHAR(160) NOT NULL,
    title VARCHAR(200) NOT NULL,
    body TEXT,
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    status VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED' CHECK (status IN ('PUBLISHED', 'DRAFT')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_staffexp_help_hospital
    ON staffexp.help_article (hospital_id, status, slug);

CREATE TABLE IF NOT EXISTS staffexp.guided_tour (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    tour_code VARCHAR(60) NOT NULL,
    role_code VARCHAR(60),
    steps_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_staffexp_tour_hospital
    ON staffexp.guided_tour (hospital_id, status, role_code);

CREATE TABLE IF NOT EXISTS staffexp.notification_preference (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    user_id UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    channel VARCHAR(40) NOT NULL,
    event_type VARCHAR(80) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_staffexp_notifpref_hospital
    ON staffexp.notification_preference (hospital_id, status, event_type);

CREATE TABLE IF NOT EXISTS staffexp.release_note (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    release_version VARCHAR(40) NOT NULL,
    title VARCHAR(200) NOT NULL,
    body TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED')),
    published_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_staffexp_release_hospital
    ON staffexp.release_note (hospital_id, status, release_version);

CREATE TABLE IF NOT EXISTS staffexp.shift_handover_note (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    ward VARCHAR(120) NOT NULL,
    shift VARCHAR(40) NOT NULL,
    staff_name VARCHAR(160) NOT NULL,
    notes TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACCEPTED')),
    accepted_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    accepted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_staffexp_handover_hospital
    ON staffexp.shift_handover_note (hospital_id, status, ward);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'staffexp', 'read', 'staff', 'Read staff experience role cockpits, training, support, saved views, help and handovers'),
    (gen_random_uuid(), 'staffexp', 'write', 'staff', 'Manage staff experience role cockpits, training, saved views, help, tours, notification prefs, release notes and handovers'),
    (gen_random_uuid(), 'staffexp', 'manage', 'support', 'Manage staff support tickets and super-user certifications')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'staffexp:read:staff'),
        ('SYSTEM_ADMIN', 'staffexp:write:staff'),
        ('SYSTEM_ADMIN', 'staffexp:manage:support'),
        ('HOSPITAL_ADMIN', 'staffexp:read:staff'),
        ('HOSPITAL_ADMIN', 'staffexp:write:staff'),
        ('HOSPITAL_ADMIN', 'staffexp:manage:support'),
        ('DOCTOR', 'staffexp:read:staff'),
        ('DOCTOR', 'staffexp:write:staff'),
        ('DOCTOR', 'staffexp:manage:support'),
        ('NURSE', 'staffexp:read:staff'),
        ('NURSE', 'staffexp:write:staff'),
        ('NURSE', 'staffexp:manage:support'),
        ('RECEPTIONIST', 'staffexp:read:staff'),
        ('RECEPTIONIST', 'staffexp:write:staff'),
        ('RECEPTIONIST', 'staffexp:manage:support'),
        ('FRONT_DESK', 'staffexp:read:staff'),
        ('FRONT_DESK', 'staffexp:write:staff'),
        ('FRONT_DESK', 'staffexp:manage:support')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;

