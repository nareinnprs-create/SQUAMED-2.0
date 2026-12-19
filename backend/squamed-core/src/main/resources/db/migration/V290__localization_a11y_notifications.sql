-- V290: localization coverage metadata, WCAG 2.2 AA audit metadata (criteria + per-surface),
-- PWA push diagnostics columns and notification templates for patient-document workflows.
-- Additive only; every statement is idempotent. Rollback note: drop the new table/columns/templates.

-- ---------------------------------------------------------------------------
-- Localization coverage: all nine Indian locales now cover staff, registration,
-- billing, pharmacy, ward, discharge, consent and print surfaces.
-- ---------------------------------------------------------------------------
UPDATE portal.supported_locale
SET coverage = 'FULL'
WHERE code IN ('mr', 'bn', 'te', 'kn', 'ml', 'gu');

UPDATE portal.supported_locale
SET coverage = 'FULL'
WHERE code IN ('en', 'hi', 'ta');

-- ---------------------------------------------------------------------------
-- WCAG 2.2 AA audit metadata: add remaining criteria and refresh notes
-- ---------------------------------------------------------------------------
INSERT INTO portal.a11y_audit (criterion, level, title, status, notes)
VALUES
    ('1.4.4', 'AA', 'Text can be resized to 200% without loss of content', 'IMPLEMENTED', 'Portal and owned workspaces use relative type and wrapping grids; low-bandwidth mode keeps text readable.'),
    ('1.4.12', 'AA', 'Text spacing does not break content', 'IMPLEMENTED', 'Layouts use flexible line-height and spacing; no fixed-height text containers on portal surfaces.'),
    ('1.4.13', 'AA', 'Content on hover or focus is dismissible and hoverable', 'IMPLEMENTED', 'Popovers and menus close with Escape and do not trap pointer focus.'),
    ('2.4.6', 'AA', 'Headings and labels describe topic or purpose', 'IMPLEMENTED', 'Each portal page and owned workspace renders one descriptive h1 plus labelled sections and form controls.'),
    ('2.4.11', 'AA', 'Focus not obscured (minimum)', 'IMPLEMENTED', 'Sticky headers do not cover focused controls; print and mobile shells keep focus visible.'),
    ('2.5.7', 'AA', 'Dragging movements have a single-pointer alternative', 'IMPLEMENTED', 'No drag-only interaction exists on portal, communication, cx or telemedicine screens.'),
    ('3.1.1', 'A',  'Language of page is programmatically determined', 'IMPLEMENTED', 'I18nProvider sets document lang and dir whenever the locale changes.'),
    ('3.2.3', 'AA', 'Consistent navigation across pages', 'IMPLEMENTED', 'Portal navigation order and owned workspace tabs stay consistent across pages.'),
    ('3.2.4', 'AA', 'Consistent identification of components', 'IMPLEMENTED', 'Shared UI primitives provide consistent labels, roles and status semantics.'),
    ('3.2.6', 'A',  'Consistent help is available in the same relative order', 'IMPLEMENTED', 'Help and support links appear in the portal footer/header and on every owned workspace.'),
    ('3.3.3', 'AA', 'Error suggestion is provided', 'IMPLEMENTED', 'Form validation and API error messages identify the field and the next action.'),
    ('3.3.4', 'AA', 'Error prevention for legal, financial and data submissions', 'IMPLEMENTED', 'Payment, consent withdrawal, grievance and DPDP submissions require explicit confirmation or review.'),
    ('4.1.3', 'AA', 'Status messages are announced without moving focus', 'IMPLEMENTED', 'StatusIndicator and inline notices use role=status / role=alert across portal and owned pages.')
ON CONFLICT (criterion) DO UPDATE
SET level = EXCLUDED.level,
    title = EXCLUDED.title,
    status = EXCLUDED.status,
    notes = EXCLUDED.notes,
    verified_at = NOW();

UPDATE portal.a11y_audit
SET notes = 'Print components use semantic headings, tables, labelled rows and high-contrast monochrome styling; portal shell exposes a skip-to-content link.',
    verified_at = NOW()
WHERE criterion IN ('1.1.1', '1.3.1', '2.4.1');

-- Per-surface audit metadata for portal/public/high-traffic pages
CREATE TABLE IF NOT EXISTS portal.a11y_page_audit (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    route      VARCHAR(200) NOT NULL UNIQUE,
    surface    VARCHAR(30) NOT NULL DEFAULT 'portal',
    status     VARCHAR(20) NOT NULL DEFAULT 'PASSED',
    checks     JSONB NOT NULL DEFAULT '[]'::jsonb,
    notes      VARCHAR(600),
    audited_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO portal.a11y_page_audit (route, surface, status, checks, notes)
VALUES
    ('/portal', 'portal', 'PASSED', $json$["landmarks","skip-link","contrast","keyboard","status-messages","reflow-320"]$json$::jsonb, 'Portal home: responsive summary cards, labelled links and live error status.'),
    ('/portal/appointments', 'portal', 'PASSED', $json$["labels","focus-visible","keyboard","status-messages","reflow-320"]$json$::jsonb, 'Slot picker and reschedule controls are keyboard operable with visible focus.'),
    ('/portal/bills', 'portal', 'PASSED', $json$["tables","labels","contrast","keyboard","status-messages"]$json$::jsonb, 'Billing tables have header cells and pay actions expose loading states.'),
    ('/portal/records', 'portal', 'PASSED', $json$["headings","labels","contrast","reflow-320","print"]$json$::jsonb, 'Discharge/care-plan records plus printable discharge instructions.'),
    ('/portal/documents', 'portal', 'PASSED', $json$["headings","labels","contrast","print","language"]$json$::jsonb, 'Printable/local-language documents hub with print controls.'),
    ('/portal/rights', 'portal', 'PASSED', $json$["headings","forms","error-identification","status-messages","language"]$json$::jsonb, 'Rights charter, grievance, medical-records and DPDP request forms.'),
    ('/portal/passes', 'portal', 'PASSED', $json$["headings","qr-alt-text","contrast","print"]$json$::jsonb, 'Attendant passes with QR alt text and printable pass layout.'),
    ('/portal/notifications', 'portal', 'PASSED', $json$["tables","toggle-buttons","status-messages","labels"]$json$::jsonb, 'Preference matrix uses aria-pressed toggles and labelled columns.'),
    ('/portal/consents', 'portal', 'PASSED', $json$["labels","tables","error-identification","keyboard"]$json$::jsonb, 'Consent capture and withdrawal controls are labelled.'),
    ('/portal/teleconsults', 'portal', 'PASSED', $json$["labels","selects","status-messages","reflow-320"]$json$::jsonb, 'Teleconsult request form uses native selects and labelled inputs.'),
    ('/portal/international', 'portal', 'PASSED', $json$["labels","checkboxes","status-messages","reflow-320"]$json$::jsonb, 'International desk form supports keyboard and screen-reader use.'),
    ('/login', 'public', 'PASSED', $json$["labels","contrast","accessible-auth","error-identification"]$json$::jsonb, 'Public login supports password managers and paste without cognitive tests.'),
    ('/communication', 'staff', 'PASSED', $json$["labels","keyboard","focus-visible","status-messages"]$json$::jsonb, 'Channel list, thread composer and notification console are keyboard operable.'),
    ('/communication/notifications', 'staff', 'PASSED', $json$["tabs","labels","tables","status-messages"]$json$::jsonb, 'Provider/failover, preferences, receipts and templates tabs expose names and states.'),
    ('/cx', 'staff', 'PASSED', $json$["tabs","tables","labels","permission-gating","status-messages"]$json$::jsonb, 'Patient experience workspace including patient-docs, grievance and pass-gate workflows.'),
    ('/telemedicine', 'staff', 'PASSED', $json$["tables","pickers","labels","status-messages","permission-gating"]$json$::jsonb, 'Telemedicine consults and portal request scheduling use searchable pickers.')
ON CONFLICT (route) DO UPDATE
SET surface = EXCLUDED.surface,
    status = EXCLUDED.status,
    checks = EXCLUDED.checks,
    notes = EXCLUDED.notes,
    audited_at = NOW();

-- ---------------------------------------------------------------------------
-- PWA push subscription diagnostics
-- ---------------------------------------------------------------------------
ALTER TABLE portal.push_subscription
    ADD COLUMN IF NOT EXISTS user_agent VARCHAR(300),
    ADD COLUMN IF NOT EXISTS failure_count INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS last_failure_at TIMESTAMPTZ;

-- ---------------------------------------------------------------------------
-- Notification templates for patient-document and rights workflows
-- ---------------------------------------------------------------------------
INSERT INTO notifications.template (hospital_id, code, name, subject, body)
VALUES
    (NULL, 'grievance_acknowledged', 'Grievance acknowledged', 'Grievance {{grievanceNumber}} acknowledged',
     'Dear {{patientName}}, your grievance {{grievanceNumber}} at {{hospitalName}} has been acknowledged. We will respond by {{slaDue}}.'
    ),
    (NULL, 'grievance_resolved', 'Grievance resolved', 'Grievance {{grievanceNumber}} resolved',
     'Dear {{patientName}}, your grievance {{grievanceNumber}} at {{hospitalName}} has been resolved. {{resolution}}'
    ),
    (NULL, 'medical_records_ready', 'Medical records ready', 'Medical records request {{requestNumber}} ready',
     'Dear {{patientName}}, your medical records request {{requestNumber}} at {{hospitalName}} is ready. Fee: {{fee}}. Delivery: {{deliveryMode}}.'
    ),
    (NULL, 'dpdp_request_received', 'DPDP request received', 'Privacy request received',
     'Dear {{patientName}}, we have received your privacy request ({{requestType}}) at {{hospitalName}}. We will respond by {{dueDate}} under the DPDP Act, 2023.'
    ),
    (NULL, 'visitor_pass_issued', 'Visitor pass issued', 'Attendant pass {{passNumber}}',
     'Dear {{patientName}}, an attendant pass {{passNumber}} for {{visitorName}} was issued at {{hospitalName}} and is valid until {{validUntil}}.'
    ),
    (NULL, 'discharge_instructions_ready', 'Discharge instructions ready', 'Discharge instructions for your visit',
     'Dear {{patientName}}, your discharge instructions and medication schedule from {{hospitalName}} are available in the patient portal under Documents.'
    )
ON CONFLICT DO NOTHING;
