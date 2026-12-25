'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  Modal,
  PageHeader,
  Select,
  Stack,
  StatusIndicator,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
  t,
} from '@squamed/ui';
import type { BadgeVariant } from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { formatIndianDate, formatIndianDateTime } from '@/lib/format-inr';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

const TABS = ['Licences', 'Inspections', 'Corrective actions', 'Evidence'];
const LICENCE_TYPES = [
  'CLINICAL_ESTABLISHMENT',
  'DRUG_LICENCE',
  'BLOOD_BANK',
  'AERB',
  'FIRE',
  'POLLUTION',
  'BIOMEDICAL',
  'NDPS',
  'OTHER',
];
const INSPECTION_TYPES = ['NABH', 'STATE', 'DRUGS', 'FIRE', 'BMW', 'AERB', 'INTERNAL'];
const SEVERITIES = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];

interface Licence {
  id: string;
  hospitalId: string;
  licenceType: string;
  licenceNumber: string;
  issuingAuthority?: string | null;
  validFrom?: string | null;
  validUntil?: string | null;
  status: string;
  documentReference?: string | null;
  verifiedBy?: string | null;
  verifiedAt?: string | null;
  notes?: string | null;
}

interface Inspection {
  id: string;
  hospitalId: string;
  inspectionType: string;
  scheduledDate?: string | null;
  conductedDate?: string | null;
  inspectorName?: string | null;
  status: string;
  score?: number | null;
  findings?: string | null;
  notes?: string | null;
}

interface CorrectiveAction {
  id: string;
  hospitalId: string;
  inspectionId: string;
  finding: string;
  severity: string;
  correctiveAction?: string | null;
  dueDate?: string | null;
  status: string;
  closedAt?: string | null;
  evidenceReference?: string | null;
  notes?: string | null;
}

interface Evidence {
  id: string;
  hospitalId: string;
  licenceId?: string | null;
  inspectionId?: string | null;
  evidenceType: string;
  title: string;
  fileReference?: string | null;
  validUntil?: string | null;
  status: string;
  notes?: string | null;
}

interface Summary {
  validLicences: number;
  expiringLicences: number;
  expiredLicences: number;
  openInspections: number;
  openActionsLow: number;
  openActionsMedium: number;
  openActionsHigh: number;
  openActionsCritical: number;
  expiredEvidence: number;
}

function statusVariant(status: string): BadgeVariant {
  if (['VALID', 'COMPLETED', 'CLOSED'].includes(status)) return 'success';
  if (['EXPIRING', 'SCHEDULED', 'FOLLOW_UP', 'OPEN', 'IN_PROGRESS', 'PENDING', 'MEDIUM'].includes(status)) return 'warning';
  if (['EXPIRED', 'CANCELLED', 'SUSPENDED', 'CRITICAL', 'HIGH'].includes(status)) return 'critical';
  return 'neutral';
}

function label(value: string | null | undefined): string {
  if (!value) return '-';
  return value.replace(/_/g, ' ').toLowerCase().replace(/^\w/, (c) => c.toUpperCase());
}

function SummaryCard({ label: cardLabel, value }: { label: string; value: string | number }) {
  return (
    <div
      style={{
        border: '1px solid var(--sq-border)',
        borderRadius: 8,
        padding: '10px 14px',
        minWidth: 140,
        flex: '1 1 140px',
        background: 'var(--sq-surface)',
      }}
    >
      <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{cardLabel}</div>
      <div style={{ fontSize: 20, fontWeight: 700 }}>{value}</div>
    </div>
  );
}

export function LicenceOpsWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState('Licences');
  const [summary, setSummary] = useState<Summary | null>(null);
  const [licences, setLicences] = useState<Licence[]>([]);
  const [inspections, setInspections] = useState<Inspection[]>([]);
  const [actions, setActions] = useState<CorrectiveAction[]>([]);
  const [evidence, setEvidence] = useState<Evidence[]>([]);
  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const [sum, lic, insp, act, ev] = await Promise.all([
        apiFetch<Summary>('/licence-ops/summary').catch(() => null),
        apiFetch<Licence[]>('/licence-ops/licences').catch(() => [] as Licence[]),
        apiFetch<Inspection[]>('/licence-ops/inspections').catch(() => [] as Inspection[]),
        apiFetch<CorrectiveAction[]>('/licence-ops/actions').catch(() => [] as CorrectiveAction[]),
        apiFetch<Evidence[]>('/licence-ops/evidence').catch(() => [] as Evidence[]),
      ]);
      setSummary(sum);
      setLicences(Array.isArray(lic) ? lic : []);
      setInspections(Array.isArray(insp) ? insp : []);
      setActions(Array.isArray(act) ? act : []);
      setEvidence(Array.isArray(ev) ? ev : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load licence operations');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['licenceops'], load);

  async function send(path: string, method: string, body: unknown, key: string, done: string): Promise<boolean> {
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(path, { method, body: body === undefined ? undefined : JSON.stringify(body) });
      setNotice(done);
      await load();
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : done);
      return false;
    } finally {
      setBusy(null);
    }
  }

  // --- licence form ----------------------------------------------------------
  const [licenceOpen, setLicenceOpen] = useState(false);
  const [licenceForm, setLicenceForm] = useState({
    licenceType: 'CLINICAL_ESTABLISHMENT',
    licenceNumber: '',
    issuingAuthority: '',
    validFrom: '',
    validUntil: '',
    documentReference: '',
    notes: '',
  });

  async function createLicence() {
    if (!licenceForm.licenceNumber.trim()) {
      setError('Licence number is required.');
      return;
    }
    const ok = await send(
      '/licence-ops/licences',
      'POST',
      {
        licenceType: licenceForm.licenceType,
        licenceNumber: licenceForm.licenceNumber.trim(),
        issuingAuthority: licenceForm.issuingAuthority.trim() || undefined,
        validFrom: licenceForm.validFrom || undefined,
        validUntil: licenceForm.validUntil || undefined,
        documentReference: licenceForm.documentReference.trim() || undefined,
        notes: licenceForm.notes.trim() || undefined,
      },
      'licence',
      'Licence recorded',
    );
    if (ok) {
      setLicenceOpen(false);
      setLicenceForm({
        licenceType: 'CLINICAL_ESTABLISHMENT',
        licenceNumber: '',
        issuingAuthority: '',
        validFrom: '',
        validUntil: '',
        documentReference: '',
        notes: '',
      });
    }
  }

  function licenceActions(status: string): Array<{ status: string; label: string }> {
    if (status === 'SUSPENDED') {
      return [
        { status: 'VALID', label: 'Reinstate' },
        { status: 'CANCELLED', label: 'Cancel licence' },
      ];
    }
    if (status === 'CANCELLED') return [];
    return [
      { status: 'SUSPENDED', label: 'Suspend' },
      { status: 'CANCELLED', label: 'Cancel licence' },
    ];
  }

  // --- inspection form -------------------------------------------------------
  const [inspectionOpen, setInspectionOpen] = useState(false);
  const [inspectionForm, setInspectionForm] = useState({
    inspectionType: 'NABH',
    scheduledDate: '',
    inspectorName: '',
    notes: '',
  });

  async function createInspection() {
    const ok = await send(
      '/licence-ops/inspections',
      'POST',
      {
        inspectionType: inspectionForm.inspectionType,
        scheduledDate: inspectionForm.scheduledDate || undefined,
        inspectorName: inspectionForm.inspectorName.trim() || undefined,
        notes: inspectionForm.notes.trim() || undefined,
      },
      'inspection',
      'Inspection scheduled',
    );
    if (ok) {
      setInspectionOpen(false);
      setInspectionForm({ inspectionType: 'NABH', scheduledDate: '', inspectorName: '', notes: '' });
    }
  }

  function inspectionActions(status: string): Array<{ status: string; label: string }> {
    if (status === 'SCHEDULED') {
      return [
        { status: 'COMPLETED', label: 'Complete' },
        { status: 'CLOSED', label: 'Close inspection' },
      ];
    }
    if (status === 'COMPLETED') {
      return [
        { status: 'FOLLOW_UP', label: 'Mark follow-up' },
        { status: 'CLOSED', label: 'Close inspection' },
      ];
    }
    if (status === 'FOLLOW_UP') return [{ status: 'CLOSED', label: 'Close inspection' }];
    return [];
  }

  // --- corrective action form ------------------------------------------------
  const [actionOpen, setActionOpen] = useState(false);
  const [actionForm, setActionForm] = useState({
    inspectionId: '',
    finding: '',
    severity: 'MEDIUM',
    correctiveAction: '',
    dueDate: '',
    evidenceReference: '',
    notes: '',
  });

  async function createAction() {
    if (!actionForm.inspectionId.trim() || !actionForm.finding.trim()) {
      setError('Inspection ID and finding are required.');
      return;
    }
    const ok = await send(
      '/licence-ops/actions',
      'POST',
      {
        inspectionId: actionForm.inspectionId.trim(),
        finding: actionForm.finding.trim(),
        severity: actionForm.severity,
        correctiveAction: actionForm.correctiveAction.trim() || undefined,
        dueDate: actionForm.dueDate || undefined,
        evidenceReference: actionForm.evidenceReference.trim() || undefined,
        notes: actionForm.notes.trim() || undefined,
      },
      'action',
      'Corrective action recorded',
    );
    if (ok) {
      setActionOpen(false);
      setActionForm({
        inspectionId: '',
        finding: '',
        severity: 'MEDIUM',
        correctiveAction: '',
        dueDate: '',
        evidenceReference: '',
        notes: '',
      });
    }
  }

  function actionActions(status: string): Array<{ status: string; label: string }> {
    if (status === 'OPEN') {
      return [
        { status: 'IN_PROGRESS', label: 'Start work' },
        { status: 'CLOSED', label: 'Close action' },
      ];
    }
    if (status === 'IN_PROGRESS') return [{ status: 'CLOSED', label: 'Close action' }];
    return [];
  }

  // --- evidence form ---------------------------------------------------------
  const [evidenceOpen, setEvidenceOpen] = useState(false);
  const [evidenceForm, setEvidenceForm] = useState({
    licenceId: '',
    inspectionId: '',
    evidenceType: '',
    title: '',
    fileReference: '',
    validUntil: '',
    notes: '',
  });

  async function createEvidence() {
    if (!evidenceForm.evidenceType.trim() || !evidenceForm.title.trim()) {
      setError('Evidence type and title are required.');
      return;
    }
    const ok = await send(
      '/licence-ops/evidence',
      'POST',
      {
        licenceId: evidenceForm.licenceId.trim() || undefined,
        inspectionId: evidenceForm.inspectionId.trim() || undefined,
        evidenceType: evidenceForm.evidenceType.trim(),
        title: evidenceForm.title.trim(),
        fileReference: evidenceForm.fileReference.trim() || undefined,
        validUntil: evidenceForm.validUntil || undefined,
        notes: evidenceForm.notes.trim() || undefined,
      },
      'evidence',
      'Evidence recorded',
    );
    if (ok) {
      setEvidenceOpen(false);
      setEvidenceForm({
        licenceId: '',
        inspectionId: '',
        evidenceType: '',
        title: '',
        fileReference: '',
        validUntil: '',
        notes: '',
      });
    }
  }

  const openActions =
    (summary?.openActionsLow ?? 0) +
    (summary?.openActionsMedium ?? 0) +
    (summary?.openActionsHigh ?? 0) +
    (summary?.openActionsCritical ?? 0);

  return (
    <div>
      <PageHeader
        title={t('Licence & inspection readiness')}
        description={t('Statutory licences, inspections, corrective actions and compliance evidence.')}
      />
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack direction="row" gap={10} wrap style={{ marginBottom: 14 }}>
        <SummaryCard label={t('Valid licences')} value={summary?.validLicences ?? 0} />
        <SummaryCard label={t('Expiring soon')} value={summary?.expiringLicences ?? 0} />
        <SummaryCard label={t('Expired licences')} value={summary?.expiredLicences ?? 0} />
        <SummaryCard label={t('Open inspections')} value={summary?.openInspections ?? 0} />
        <SummaryCard label={t('Open actions')} value={openActions} />
        <SummaryCard label={t('Expired evidence')} value={summary?.expiredEvidence ?? 0} />
      </Stack>

      <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
        {TABS.map((name) => (
          <button
            key={name}
            type="button"
            onClick={() => setTab(name)}
            style={{
              padding: '7px 14px',
              border: '1px solid var(--sq-border)',
              borderRadius: 8,
              background: tab === name ? 'var(--sq-primary-soft)' : 'var(--sq-surface)',
              color: 'var(--sq-fg)',
              fontWeight: 600,
              fontSize: 13,
              fontFamily: 'inherit',
              cursor: 'pointer',
            }}
          >
            {name}
          </button>
        ))}
      </div>

      <div style={{ height: 16 }} />

      {tab === 'Licences' ? (
        <Stack gap={12}>
          <Can anyOf="licenceops:write:licence">
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <Button size="sm" onClick={() => setLicenceOpen(true)}>
                {t('New licence')}
              </Button>
            </div>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Licence')}</TableHead>
                  <TableHead>{t('Type')}</TableHead>
                  <TableHead>{t('Authority')}</TableHead>
                  <TableHead>{t('Valid until')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Verified')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {licences.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No hospital licences recorded.')}</TableCell>
                  </TableRow>
                ) : (
                  licences.map((licence) => (
                    <TableRow key={licence.id}>
                      <TableCell>
                        <strong>{licence.licenceNumber}</strong>
                      </TableCell>
                      <TableCell>{label(licence.licenceType)}</TableCell>
                      <TableCell>{licence.issuingAuthority ?? '-'}</TableCell>
                      <TableCell>{formatIndianDate(licence.validUntil)}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(licence.status)}>{label(licence.status)}</Badge>
                      </TableCell>
                      <TableCell>{licence.verifiedAt ? formatIndianDateTime(licence.verifiedAt) : '-'}</TableCell>
                      <TableCell>
                        <Can anyOf="licenceops:write:licence">
                          <Stack direction="row" gap={6} wrap>
                            <Button
                              size="sm"
                              loading={busy === `licence-verify-${licence.id}`}
                              onClick={() =>
                                void send(
                                  `/licence-ops/licences/${licence.id}/verify`,
                                  'PATCH',
                                  undefined,
                                  `licence-verify-${licence.id}`,
                                  'Licence verified',
                                )
                              }
                            >
                              {t('Verify')}
                            </Button>
                            {licenceActions(licence.status).map((action) => (
                              <Button
                                key={action.status}
                                size="sm"
                                variant="outline"
                                loading={busy === `licence-${licence.id}-${action.status}`}
                                onClick={() =>
                                  void send(
                                    `/licence-ops/licences/${licence.id}/status`,
                                    'PATCH',
                                    { status: action.status },
                                    `licence-${licence.id}-${action.status}`,
                                    `Licence ${action.status.toLowerCase()}`,
                                  )
                                }
                              >
                                {action.label}
                              </Button>
                            ))}
                          </Stack>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Inspections' ? (
        <Stack gap={12}>
          <Can anyOf="licenceops:write:licence">
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <Button size="sm" onClick={() => setInspectionOpen(true)}>
                {t('New inspection')}
              </Button>
            </div>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Type')}</TableHead>
                  <TableHead>{t('Scheduled')}</TableHead>
                  <TableHead>{t('Conducted')}</TableHead>
                  <TableHead>{t('Inspector')}</TableHead>
                  <TableHead>{t('Score')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {inspections.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No inspections recorded.')}</TableCell>
                  </TableRow>
                ) : (
                  inspections.map((inspection) => (
                    <TableRow key={inspection.id}>
                      <TableCell>
                        <strong>{label(inspection.inspectionType)}</strong>
                      </TableCell>
                      <TableCell>{formatIndianDate(inspection.scheduledDate)}</TableCell>
                      <TableCell>{formatIndianDate(inspection.conductedDate)}</TableCell>
                      <TableCell>{inspection.inspectorName ?? '-'}</TableCell>
                      <TableCell>{inspection.score ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(inspection.status)}>{label(inspection.status)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="licenceops:approve:inspection">
                          <Stack direction="row" gap={6} wrap>
                            {inspectionActions(inspection.status).map((action) => (
                              <Button
                                key={action.status}
                                size="sm"
                                variant={action.status === 'CLOSED' ? 'outline' : 'primary'}
                                loading={busy === `inspection-${inspection.id}-${action.status}`}
                                onClick={() =>
                                  void send(
                                    `/licence-ops/inspections/${inspection.id}/status`,
                                    'PATCH',
                                    { status: action.status },
                                    `inspection-${inspection.id}-${action.status}`,
                                    `Inspection ${action.status.toLowerCase()}`,
                                  )
                                }
                              >
                                {action.label}
                              </Button>
                            ))}
                          </Stack>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Corrective actions' ? (
        <Stack gap={12}>
          <Can anyOf="licenceops:write:licence">
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <Button size="sm" onClick={() => setActionOpen(true)}>
                {t('New corrective action')}
              </Button>
            </div>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Finding')}</TableHead>
                  <TableHead>{t('Severity')}</TableHead>
                  <TableHead>{t('Corrective action')}</TableHead>
                  <TableHead>{t('Due')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Evidence')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {actions.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No corrective actions recorded.')}</TableCell>
                  </TableRow>
                ) : (
                  actions.map((action) => (
                    <TableRow key={action.id}>
                      <TableCell>
                        <strong>{action.finding}</strong>
                      </TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(action.severity)}>{label(action.severity)}</Badge>
                      </TableCell>
                      <TableCell>{action.correctiveAction ?? '-'}</TableCell>
                      <TableCell>{formatIndianDate(action.dueDate)}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(action.status)}>{label(action.status)}</Badge>
                      </TableCell>
                      <TableCell>{action.evidenceReference ?? '-'}</TableCell>
                      <TableCell>
                        <Can anyOf="licenceops:write:licence">
                          <Stack direction="row" gap={6} wrap>
                            {actionActions(action.status).map((next) => (
                              <Button
                                key={next.status}
                                size="sm"
                                variant={next.status === 'CLOSED' ? 'outline' : 'primary'}
                                loading={busy === `action-${action.id}-${next.status}`}
                                onClick={() =>
                                  void send(
                                    `/licence-ops/actions/${action.id}/status`,
                                    'PATCH',
                                    { status: next.status },
                                    `action-${action.id}-${next.status}`,
                                    `Action ${next.status.toLowerCase()}`,
                                  )
                                }
                              >
                                {next.label}
                              </Button>
                            ))}
                          </Stack>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Evidence' ? (
        <Stack gap={12}>
          <Can anyOf="licenceops:write:licence">
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <Button size="sm" onClick={() => setEvidenceOpen(true)}>
                {t('New evidence')}
              </Button>
            </div>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Title')}</TableHead>
                  <TableHead>{t('Type')}</TableHead>
                  <TableHead>{t('Reference')}</TableHead>
                  <TableHead>{t('Valid until')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {evidence.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No compliance evidence recorded.')}</TableCell>
                  </TableRow>
                ) : (
                  evidence.map((item) => (
                    <TableRow key={item.id}>
                      <TableCell>
                        <strong>{item.title}</strong>
                      </TableCell>
                      <TableCell>{label(item.evidenceType)}</TableCell>
                      <TableCell>{item.fileReference ?? '-'}</TableCell>
                      <TableCell>{formatIndianDate(item.validUntil)}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(item.status)}>{label(item.status)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="licenceops:write:licence">
                          <Button
                            size="sm"
                            loading={busy === `evidence-${item.id}`}
                            onClick={() =>
                              void send(
                                `/licence-ops/evidence/${item.id}/status`,
                                'PATCH',
                                {},
                                `evidence-${item.id}`,
                                'Evidence status recomputed',
                              )
                            }
                          >
                            {t('Recheck')}
                          </Button>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {licenceOpen ? (
        <Modal
          open
          onClose={() => setLicenceOpen(false)}
          title={t('New hospital licence')}
          footer={
            <>
              <Button variant="outline" onClick={() => setLicenceOpen(false)}>
                {t('Cancel')}
              </Button>
              <Button loading={busy === 'licence'} onClick={() => void createLicence()}>
                {t('Save licence')}
              </Button>
            </>
          }
        >
          <Stack gap={12}>
            <Select
              label={t('Licence type')}
              value={licenceForm.licenceType}
              onChange={(e) => setLicenceForm({ ...licenceForm, licenceType: e.target.value })}
            >
              {LICENCE_TYPES.map((type) => (
                <option key={type} value={type}>
                  {label(type)}
                </option>
              ))}
            </Select>
            <Input
              label={t('Licence number')}
              value={licenceForm.licenceNumber}
              onChange={(e) => setLicenceForm({ ...licenceForm, licenceNumber: e.target.value })}
            />
            <Input
              label={t('Issuing authority')}
              value={licenceForm.issuingAuthority}
              onChange={(e) => setLicenceForm({ ...licenceForm, issuingAuthority: e.target.value })}
            />
            <Stack direction="row" gap={8}>
              <div style={{ flex: 1 }}>
                <Input
                  label={t('Valid from')}
                  type="date"
                  value={licenceForm.validFrom}
                  onChange={(e) => setLicenceForm({ ...licenceForm, validFrom: e.target.value })}
                />
              </div>
              <div style={{ flex: 1 }}>
                <Input
                  label={t('Valid until')}
                  type="date"
                  value={licenceForm.validUntil}
                  onChange={(e) => setLicenceForm({ ...licenceForm, validUntil: e.target.value })}
                />
              </div>
            </Stack>
            <Input
              label={t('Document reference')}
              value={licenceForm.documentReference}
              onChange={(e) => setLicenceForm({ ...licenceForm, documentReference: e.target.value })}
            />
            <Input
              label={t('Licence notes')}
              value={licenceForm.notes}
              onChange={(e) => setLicenceForm({ ...licenceForm, notes: e.target.value })}
            />
          </Stack>
        </Modal>
      ) : null}

      {inspectionOpen ? (
        <Modal
          open
          onClose={() => setInspectionOpen(false)}
          title={t('New inspection')}
          footer={
            <>
              <Button variant="outline" onClick={() => setInspectionOpen(false)}>
                {t('Cancel')}
              </Button>
              <Button loading={busy === 'inspection'} onClick={() => void createInspection()}>
                {t('Save inspection')}
              </Button>
            </>
          }
        >
          <Stack gap={12}>
            <Select
              label={t('Inspection type')}
              value={inspectionForm.inspectionType}
              onChange={(e) => setInspectionForm({ ...inspectionForm, inspectionType: e.target.value })}
            >
              {INSPECTION_TYPES.map((type) => (
                <option key={type} value={type}>
                  {label(type)}
                </option>
              ))}
            </Select>
            <Input
              label={t('Scheduled date')}
              type="date"
              value={inspectionForm.scheduledDate}
              onChange={(e) => setInspectionForm({ ...inspectionForm, scheduledDate: e.target.value })}
            />
            <Input
              label={t('Inspector name')}
              value={inspectionForm.inspectorName}
              onChange={(e) => setInspectionForm({ ...inspectionForm, inspectorName: e.target.value })}
            />
            <Input
              label={t('Inspection notes')}
              value={inspectionForm.notes}
              onChange={(e) => setInspectionForm({ ...inspectionForm, notes: e.target.value })}
            />
          </Stack>
        </Modal>
      ) : null}

      {actionOpen ? (
        <Modal
          open
          onClose={() => setActionOpen(false)}
          title={t('New corrective action')}
          footer={
            <>
              <Button variant="outline" onClick={() => setActionOpen(false)}>
                {t('Cancel')}
              </Button>
              <Button loading={busy === 'action'} onClick={() => void createAction()}>
                {t('Save action')}
              </Button>
            </>
          }
        >
          <Stack gap={12}>
            <Input
              label={t('Inspection ID')}
              value={actionForm.inspectionId}
              onChange={(e) => setActionForm({ ...actionForm, inspectionId: e.target.value })}
            />
            <Input
              label={t('Finding')}
              value={actionForm.finding}
              onChange={(e) => setActionForm({ ...actionForm, finding: e.target.value })}
            />
            <Select
              label={t('Severity')}
              value={actionForm.severity}
              onChange={(e) => setActionForm({ ...actionForm, severity: e.target.value })}
            >
              {SEVERITIES.map((severity) => (
                <option key={severity} value={severity}>
                  {label(severity)}
                </option>
              ))}
            </Select>
            <Input
              label={t('Corrective action')}
              value={actionForm.correctiveAction}
              onChange={(e) => setActionForm({ ...actionForm, correctiveAction: e.target.value })}
            />
            <Input
              label={t('Due date')}
              type="date"
              value={actionForm.dueDate}
              onChange={(e) => setActionForm({ ...actionForm, dueDate: e.target.value })}
            />
            <Input
              label={t('Evidence reference')}
              value={actionForm.evidenceReference}
              onChange={(e) => setActionForm({ ...actionForm, evidenceReference: e.target.value })}
            />
            <Input
              label={t('Action notes')}
              value={actionForm.notes}
              onChange={(e) => setActionForm({ ...actionForm, notes: e.target.value })}
            />
          </Stack>
        </Modal>
      ) : null}

      {evidenceOpen ? (
        <Modal
          open
          onClose={() => setEvidenceOpen(false)}
          title={t('New compliance evidence')}
          footer={
            <>
              <Button variant="outline" onClick={() => setEvidenceOpen(false)}>
                {t('Cancel')}
              </Button>
              <Button loading={busy === 'evidence'} onClick={() => void createEvidence()}>
                {t('Save evidence')}
              </Button>
            </>
          }
        >
          <Stack gap={12}>
            <Input
              label={t('Licence ID')}
              value={evidenceForm.licenceId}
              onChange={(e) => setEvidenceForm({ ...evidenceForm, licenceId: e.target.value })}
            />
            <Input
              label={t('Evidence inspection ID')}
              value={evidenceForm.inspectionId}
              onChange={(e) => setEvidenceForm({ ...evidenceForm, inspectionId: e.target.value })}
            />
            <Input
              label={t('Evidence type')}
              value={evidenceForm.evidenceType}
              onChange={(e) => setEvidenceForm({ ...evidenceForm, evidenceType: e.target.value })}
            />
            <Input
              label={t('Evidence title')}
              value={evidenceForm.title}
              onChange={(e) => setEvidenceForm({ ...evidenceForm, title: e.target.value })}
            />
            <Input
              label={t('File reference')}
              value={evidenceForm.fileReference}
              onChange={(e) => setEvidenceForm({ ...evidenceForm, fileReference: e.target.value })}
            />
            <Input
              label={t('Evidence valid until')}
              type="date"
              value={evidenceForm.validUntil}
              onChange={(e) => setEvidenceForm({ ...evidenceForm, validUntil: e.target.value })}
            />
            <Input
              label={t('Evidence notes')}
              value={evidenceForm.notes}
              onChange={(e) => setEvidenceForm({ ...evidenceForm, notes: e.target.value })}
            />
          </Stack>
        </Modal>
      ) : null}
    </div>
  );
}
