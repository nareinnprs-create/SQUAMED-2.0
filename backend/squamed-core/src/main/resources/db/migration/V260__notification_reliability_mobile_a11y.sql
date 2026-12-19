-- V260: notification failover/receipts/preferences, mobile/PWA metadata,
-- Indian language catalog metadata and WCAG 2.2 AA audit metadata.
-- Additive only; every statement is idempotent. Rollback note: drop the new tables/columns.

-- ---------------------------------------------------------------------------
-- Notification provider failover, delivery receipts, preference centre
-- ---------------------------------------------------------------------------
ALTER TABLE notifications.provider_config
    ADD COLUMN IF NOT EXISTS failover_provider VARCHAR(40),
    ADD COLUMN IF NOT EXISTS failover_config JSONB NOT NULL DEFAULT '{}'::jsonb;

ALTER TABLE notifications.notification_request
    ADD COLUMN IF NOT EXISTS delivered_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS receipt_status VARCHAR(20);

CREATE TABLE IF NOT EXISTS notifications.delivery_receipt (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID,
    request_id   UUID NOT NULL,
    provider     VARCHAR(40),
    provider_ref VARCHAR(255),
    status       VARCHAR(20) NOT NULL,
    detail       VARCHAR(1000),
    received_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_delivery_receipt_request ON notifications.delivery_receipt (request_id, received_at DESC);
CREATE INDEX IF NOT EXISTS idx_delivery_receipt_ref ON notifications.delivery_receipt (provider_ref);

CREATE TABLE IF NOT EXISTS notifications.preference (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID,
    patient_id       UUID,
    user_id          UUID,
    category         VARCHAR(60) NOT NULL DEFAULT 'all',
    channel          VARCHAR(20) NOT NULL,
    enabled          BOOLEAN NOT NULL DEFAULT TRUE,
    quiet_start_hour INTEGER,
    quiet_end_hour   INTEGER,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_notification_preference
    ON notifications.preference (
        COALESCE(hospital_id, '00000000-0000-0000-0000-000000000000'::uuid),
        COALESCE(patient_id, '00000000-0000-0000-0000-000000000000'::uuid),
        COALESCE(user_id, '00000000-0000-0000-0000-000000000000'::uuid),
        category,
        channel
    );

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'notification', 'manage', 'preference', 'Manage notification preference centre settings')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM identity.role r
JOIN identity.permission p ON p.domain = 'notification' AND p.action = 'manage' AND p.resource = 'preference'
WHERE r.name IN ('SYSTEM_ADMIN', 'HOSPITAL_ADMIN', 'CONTACT_CENTRE_AGENT', 'PATIENT_EXPERIENCE_OFFICER')
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------------------
-- Mobile / PWA push subscription metadata
-- ---------------------------------------------------------------------------
ALTER TABLE portal.push_subscription
    ADD COLUMN IF NOT EXISTS platform VARCHAR(20) NOT NULL DEFAULT 'web',
    ADD COLUMN IF NOT EXISTS device_name VARCHAR(120),
    ADD COLUMN IF NOT EXISTS last_seen_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS active BOOLEAN NOT NULL DEFAULT TRUE;

-- ---------------------------------------------------------------------------
-- Supported Indian languages metadata (i18n coverage registry)
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS portal.supported_locale (
    code          VARCHAR(10) PRIMARY KEY,
    english_name  VARCHAR(60) NOT NULL,
    native_name   VARCHAR(60) NOT NULL,
    direction     VARCHAR(3) NOT NULL DEFAULT 'ltr',
    coverage      VARCHAR(20) NOT NULL DEFAULT 'CORE',
    enabled       BOOLEAN NOT NULL DEFAULT TRUE,
    sort_order    INTEGER NOT NULL DEFAULT 0
);

INSERT INTO portal.supported_locale (code, english_name, native_name, direction, coverage, enabled, sort_order)
VALUES
    ('en', 'English', 'English', 'ltr', 'FULL', TRUE, 1),
    ('hi', 'Hindi', 'हिन्दी', 'ltr', 'FULL', TRUE, 2),
    ('ta', 'Tamil', 'தமிழ்', 'ltr', 'FULL', TRUE, 3),
    ('mr', 'Marathi', 'मराठी', 'ltr', 'CORE', TRUE, 4),
    ('bn', 'Bengali', 'বাংলা', 'ltr', 'CORE', TRUE, 5),
    ('te', 'Telugu', 'తెలుగు', 'ltr', 'CORE', TRUE, 6),
    ('kn', 'Kannada', 'ಕನ್ನಡ', 'ltr', 'CORE', TRUE, 7),
    ('ml', 'Malayalam', 'മലയാളം', 'ltr', 'CORE', TRUE, 8),
    ('gu', 'Gujarati', 'ગુજરાતી', 'ltr', 'CORE', TRUE, 9)
ON CONFLICT (code) DO NOTHING;

-- ---------------------------------------------------------------------------
-- WCAG 2.2 AA accessibility audit metadata
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS portal.a11y_audit (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    criterion   VARCHAR(20) NOT NULL UNIQUE,
    level       VARCHAR(4) NOT NULL DEFAULT 'AA',
    title       VARCHAR(200) NOT NULL,
    status      VARCHAR(20) NOT NULL DEFAULT 'IMPLEMENTED',
    notes       VARCHAR(600),
    verified_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO portal.a11y_audit (criterion, level, title, status, notes)
VALUES
    ('1.1.1', 'A',  'Non-text content has text alternatives', 'IMPLEMENTED', 'Icon-only controls carry aria-label; portal links and buttons use descriptive text.'),
    ('1.3.1', 'A',  'Info and relationships are programmatically determined', 'IMPLEMENTED', 'Semantic tables, labels tied to inputs, landmarks and aria-current on navigation.'),
    ('1.4.3', 'AA', 'Contrast (minimum) meets 4.5:1', 'IMPLEMENTED', 'Design tokens keep foreground/background contrast at or above 4.5:1 in light and dark themes.'),
    ('1.4.10', 'AA', 'Content reflows without loss at 320 CSS px', 'IMPLEMENTED', 'Portal and owned workspaces use wrapping grids and auto-fit layouts.'),
    ('2.1.1', 'A',  'All functionality is keyboard operable', 'IMPLEMENTED', 'Forms, tabs and dialogs use native controls and visible focus styles.'),
    ('2.4.1', 'A',  'Bypass blocks available', 'IMPLEMENTED', 'Portal shell provides a skip-to-content link.'),
    ('2.4.3', 'A',  'Focus order preserves meaning', 'IMPLEMENTED', 'DOM order matches visual reading order on portal and owned pages.'),
    ('2.4.7', 'AA', 'Focus visible', 'IMPLEMENTED', 'Focus-visible outline is applied to links and buttons in the portal shell.'),
    ('2.5.8', 'AA', 'Target size (minimum) 24x24 CSS px', 'IMPLEMENTED', 'Interactive controls keep a minimum 44px touch target on portal pages.'),
    ('3.3.1', 'A',  'Errors are identified and described', 'IMPLEMENTED', 'API errors surface as status indicators next to the affected form.'),
    ('3.3.7', 'A',  'Redundant entry avoided', 'IMPLEMENTED', 'Profile data and slot details are reused across portal booking and payment.'),
    ('3.3.8', 'AA', 'Accessible authentication (minimum)', 'IMPLEMENTED', 'Login supports paste and password managers without cognitive tests.'),
    ('4.1.2', 'A',  'Name, role, value exposed to assistive tech', 'IMPLEMENTED', 'Tabs, buttons, inputs and tables expose accessible names.'),
    ('4.1.3', 'AA', 'Status messages announced', 'IMPLEMENTED', 'Portal result and error indicators use role=status/alert semantics.')
ON CONFLICT (criterion) DO NOTHING;
