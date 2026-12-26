-- V363: Configuration, Implementation & Adoption Studio (CONFIGPLUS)
-- Forms, rules, print templates, workflows, config versions, SOP mapping, training,
-- super users, cutover, hypercare, release notes, help, SLA, extensions, ROI and pilot criteria.
CREATE SCHEMA IF NOT EXISTS configplus;

CREATE TABLE IF NOT EXISTS configplus.form_definition (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    form_code VARCHAR(80) NOT NULL,
    name VARCHAR(200) NOT NULL,
    schema_json TEXT,
    version INT NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'RETIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID
);
CREATE INDEX IF NOT EXISTS idx_configplus_form_hospital ON configplus.form_definition (hospital_id, status);

CREATE TABLE IF NOT EXISTS configplus.rule_definition (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    rule_code VARCHAR(80) NOT NULL,
    name VARCHAR(200) NOT NULL,
    expression TEXT,
    version INT NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'RETIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID
);
CREATE INDEX IF NOT EXISTS idx_configplus_rule_hospital ON configplus.rule_definition (hospital_id, status);

CREATE TABLE IF NOT EXISTS configplus.print_template (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    template_code VARCHAR(80) NOT NULL,
    name VARCHAR(200) NOT NULL,
    format VARCHAR(20) NOT NULL DEFAULT 'HTML',
    version INT NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'RETIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID
);
CREATE INDEX IF NOT EXISTS idx_configplus_print_template_hospital ON configplus.print_template (hospital_id, status);

CREATE TABLE IF NOT EXISTS configplus.workflow_definition (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    workflow_code VARCHAR(80) NOT NULL,
    name VARCHAR(200) NOT NULL,
    states TEXT,
    version INT NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'RETIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID
);
CREATE INDEX IF NOT EXISTS idx_configplus_workflow_hospital ON configplus.workflow_definition (hospital_id, status);

CREATE TABLE IF NOT EXISTS configplus.config_version (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    config_type VARCHAR(40) NOT NULL,
    config_code VARCHAR(80) NOT NULL,
    version INT NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED', 'ROLLED_BACK')),
    published_by UUID,
    published_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID
);
CREATE INDEX IF NOT EXISTS idx_configplus_config_version_hospital ON configplus.config_version (hospital_id, config_type, status);

CREATE TABLE IF NOT EXISTS configplus.sop_mapping (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    sop_code VARCHAR(80) NOT NULL,
    process_name VARCHAR(200) NOT NULL,
    module_code VARCHAR(80),
    owner VARCHAR(160),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'MAPPED', 'APPROVED')),
    mapped_by UUID,
    mapped_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_configplus_sop_hospital ON configplus.sop_mapping (hospital_id, status);

CREATE TABLE IF NOT EXISTS configplus.training_course (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    course_code VARCHAR(80) NOT NULL,
    title VARCHAR(200) NOT NULL,
    role_code VARCHAR(80),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'RETIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_configplus_course_hospital ON configplus.training_course (hospital_id, status);

CREATE TABLE IF NOT EXISTS configplus.training_assignment (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    course_id UUID REFERENCES configplus.training_course(id) ON DELETE SET NULL,
    staff_name VARCHAR(160) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ASSIGNED' CHECK (status IN ('ASSIGNED', 'IN_PROGRESS', 'COMPLETED', 'FAILED')),
    score_pct INT CHECK (score_pct IS NULL OR (score_pct >= 0 AND score_pct <= 100)),
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_configplus_assignment_hospital ON configplus.training_assignment (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_configplus_assignment_course ON configplus.training_assignment (course_id);

CREATE TABLE IF NOT EXISTS configplus.super_user_certification (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    staff_name VARCHAR(160) NOT NULL,
    role_code VARCHAR(80) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'CERTIFIED', 'EXPIRED')),
    certified_by UUID,
    certified_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_configplus_super_user_hospital ON configplus.super_user_certification (hospital_id, status);

CREATE TABLE IF NOT EXISTS configplus.cutover_plan (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    plan_name VARCHAR(200) NOT NULL,
    go_live_date DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'APPROVED', 'IN_PROGRESS', 'COMPLETED')),
    approved_by UUID,
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_configplus_cutover_plan_hospital ON configplus.cutover_plan (hospital_id, status);

CREATE TABLE IF NOT EXISTS configplus.cutover_task (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    cutover_plan_id UUID REFERENCES configplus.cutover_plan(id) ON DELETE SET NULL,
    task_name VARCHAR(200) NOT NULL,
    owner VARCHAR(160),
    due_date DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'IN_PROGRESS', 'DONE', 'BLOCKED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_configplus_cutover_task_hospital ON configplus.cutover_task (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_configplus_cutover_task_plan ON configplus.cutover_task (cutover_plan_id);

CREATE TABLE IF NOT EXISTS configplus.hypercare_ticket (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    title VARCHAR(200) NOT NULL,
    severity VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'RESOLVED')),
    raised_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    resolved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_configplus_hypercare_hospital ON configplus.hypercare_ticket (hospital_id, status);

CREATE TABLE IF NOT EXISTS configplus.release_note (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    version VARCHAR(60) NOT NULL,
    title VARCHAR(200) NOT NULL,
    body TEXT,
    published_at TIMESTAMPTZ,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    lock_version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_configplus_release_note_hospital ON configplus.release_note (hospital_id, status);

CREATE TABLE IF NOT EXISTS configplus.help_article (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    slug VARCHAR(120) NOT NULL,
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
CREATE INDEX IF NOT EXISTS idx_configplus_help_article_hospital ON configplus.help_article (hospital_id, status);

CREATE TABLE IF NOT EXISTS configplus.sla_ticket (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    ticket_no VARCHAR(60) NOT NULL,
    subject VARCHAR(200) NOT NULL,
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    sla_hours INT,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'IN_PROGRESS', 'RESOLVED', 'BREACHED')),
    due_at TIMESTAMPTZ,
    resolved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_configplus_sla_ticket_hospital ON configplus.sla_ticket (hospital_id, status);

CREATE TABLE IF NOT EXISTS configplus.marketplace_extension (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    extension_code VARCHAR(80) NOT NULL,
    name VARCHAR(200) NOT NULL,
    category VARCHAR(80),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED', 'INSTALLED')),
    installed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_configplus_extension_hospital ON configplus.marketplace_extension (hospital_id, status);

CREATE TABLE IF NOT EXISTS configplus.roi_metric (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    metric_code VARCHAR(80) NOT NULL,
    baseline_value NUMERIC(14, 2),
    current_value NUMERIC(14, 2),
    period VARCHAR(40) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED' CHECK (status IN ('PUBLISHED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_configplus_roi_metric_hospital ON configplus.roi_metric (hospital_id, period);

CREATE TABLE IF NOT EXISTS configplus.pilot_success_criterion (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    criterion VARCHAR(240) NOT NULL,
    target_value VARCHAR(120),
    actual_value VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'MET', 'NOT_MET')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_configplus_pilot_criterion_hospital ON configplus.pilot_success_criterion (hospital_id, status);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'configplus', 'read', 'studio', 'Read configuration, implementation and adoption studio records'),
    (gen_random_uuid(), 'configplus', 'write', 'studio', 'Manage configuration, implementation and adoption studio records'),
    (gen_random_uuid(), 'configplus', 'manage', 'golive', 'Manage cutover plans, cutover tasks and hypercare tickets')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'configplus:read:studio'),
        ('SYSTEM_ADMIN', 'configplus:write:studio'),
        ('SYSTEM_ADMIN', 'configplus:manage:golive'),
        ('HOSPITAL_ADMIN', 'configplus:read:studio'),
        ('HOSPITAL_ADMIN', 'configplus:write:studio'),
        ('HOSPITAL_ADMIN', 'configplus:manage:golive'),
        ('DEPARTMENT_ADMIN', 'configplus:read:studio'),
        ('DEPARTMENT_ADMIN', 'configplus:write:studio'),
        ('DEPARTMENT_ADMIN', 'configplus:manage:golive')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
