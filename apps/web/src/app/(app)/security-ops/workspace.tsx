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

const TABS = ['Vulnerabilities', 'Incidents', 'Access reviews', 'Key rotations', 'DR drills', 'Residency'];
const SCAN_TYPES = ['SAST', 'DAST', 'VAPT', 'DEPENDENCY', 'CONFIG'];
const SEVERITIES = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];
const INCIDENT_TYPES = ['BREACH', 'RANSOMWARE', 'UNAUTHORIZED_ACCESS', 'PHISHING', 'DDoS', 'OTHER'];
const KEY_TYPES = ['JWT', 'DATA', 'API', 'TLS'];
const DRILL_TYPES = ['BACKUP_RESTORE', 'FAILOVER', 'FULL_DR', 'RANSOMWARE'];

interface Vulnerability {
  id: string;
  hospitalId: string;
  scanType: string;
  title: string;
  severity: string;
  asset?: string | null;
  status: string;
  foundAt?: string | null;
  dueDate?: string | null;
  owner?: string | null;
  remediation?: string | null;
  evidenceReference?: string | null;
  notes?: string | null;
}

interface Incident {
  id: string;
  hospitalId: string;
  title: string;
  incidentType: string;
  severity: string;
  status: string;
  detectedAt?: string | null;
  containedAt?: string | null;
  closedAt?: string | null;
  affectedRecords?: number | null;
  dpdpNotified: boolean;
  notes?: string | null;
}

interface AccessReview {
  id: string;
  hospitalId: string;
  reviewPeriod: string;
  scope?: string | null;
  reviewer?: string | null;
  status: string;
  findings?: string | null;
  completedAt?: string | null;
  notes?: string | null;
}

interface KeyRotation {
  id: string;
  hospitalId: string;
  keyName: string;
  keyType: string;
  lastRotatedAt?: string | null;
  nextRotationDue?: string | null;
  status: string;
  owner?: string | null;
  notes?: string | null;
}

interface DrDrill {
  id: string;
  hospitalId: string;
  drillType: string;
  scheduledDate?: string | null;
  executedDate?: string | null;
  rpoMinutes?: number | null;
  rtoMinutes?: number | null;
  status: string;
  findings?: string | null;
  evidenceReference?: string | null;
  notes?: string | null;
}

interface Residency {
  id: string;
  hospitalId: string;
  region: string;
  cloudProvider?: string | null;
  dataCategories?: string | null;
  status: string;
  attestedBy?: string | null;
  attestedAt?: string | null;
  validUntil?: string | null;
  evidenceReference?: string | null;
  notes?: string | null;
}

interface Summary {
  openCriticalHighVulnerabilities: number;
  openIncidents: number;
  pendingAccessReviews: number;
  overdueKeyRotations: number;
  failedDrDrills: number;
  compliantResidencyAttestations: number;
}

function statusVariant(status: string): BadgeVariant {
  if (['FIXED', 'CLOSED', 'COMPLETED', 'CURRENT', 'COMPLIANT'].includes(status)) return 'success';
  if (['OPEN', 'TRIAGED', 'PENDING', 'IN_PROGRESS', 'SCHEDULED', 'DUE', 'REVIEW', 'MEDIUM', 'CONTAINED'].includes(status)) return 'warning';
  if (['CRITICAL', 'HIGH', 'OVERDUE', 'FAILED', 'NON_COMPLIANT', 'ERADICATED'].includes(status)) return 'critical';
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

export function SecurityOpsWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState('Vulnerabilities');
  const [summary, setSummary] = useState<Summary | null>(null);
  const [vulnerabilities, setVulnerabilities] = useState<Vulnerability[]>([]);
  const [incidents, setIncidents] = useState<Incident[]>([]);
  const [accessReviews, setAccessReviews] = useState<AccessReview[]>([]);
  const [keyRotations, setKeyRotations] = useState<KeyRotation[]>([]);
  const [drDrills, setDrDrills] = useState<DrDrill[]>([]);
  const [residency, setResidency] = useState<Residency[]>([]);
  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const [sum, vul, inc, rev, key, dr, res] = await Promise.all([
        apiFetch<Summary>('/security-ops/summary').catch(() => null),
        apiFetch<Vulnerability[]>('/security-ops/vulnerabilities').catch(() => [] as Vulnerability[]),
        apiFetch<Incident[]>('/security-ops/incidents').catch(() => [] as Incident[]),
        apiFetch<AccessReview[]>('/security-ops/access-reviews').catch(() => [] as AccessReview[]),
        apiFetch<KeyRotation[]>('/security-ops/key-rotations').catch(() => [] as KeyRotation[]),
        apiFetch<DrDrill[]>('/security-ops/dr-drills').catch(() => [] as DrDrill[]),
        apiFetch<Residency[]>('/security-ops/residency').catch(() => [] as Residency[]),
      ]);
      setSummary(sum);
      setVulnerabilities(Array.isArray(vul) ? vul : []);
      setIncidents(Array.isArray(inc) ? inc : []);
      setAccessReviews(Array.isArray(rev) ? rev : []);
      setKeyRotations(Array.isArray(key) ? key : []);
      setDrDrills(Array.isArray(dr) ? dr : []);
      setResidency(Array.isArray(res) ? res : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load security operations');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['securityops'], load);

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

  // --- vulnerability form ----------------------------------------------------
  const [vulnOpen, setVulnOpen] = useState(false);
  const [vulnForm, setVulnForm] = useState({
    scanType: 'VAPT',
    title: '',
    severity: 'HIGH',
    asset: '',
    dueDate: '',
    owner: '',
    remediation: '',
    evidenceReference: '',
    notes: '',
  });

  async function createVulnerability() {
    if (!vulnForm.title.trim()) {
      setError('Vulnerability title is required.');
      return;
    }
    const ok = await send(
      '/security-ops/vulnerabilities',
      'POST',
      {
        scanType: vulnForm.scanType,
        title: vulnForm.title.trim(),
        severity: vulnForm.severity,
        asset: vulnForm.asset.trim() || undefined,
        dueDate: vulnForm.dueDate || undefined,
        owner: vulnForm.owner.trim() || undefined,
        remediation: vulnForm.remediation.trim() || undefined,
        evidenceReference: vulnForm.evidenceReference.trim() || undefined,
        notes: vulnForm.notes.trim() || undefined,
      },
      'vulnerability',
      'Vulnerability recorded',
    );
    if (ok) {
      setVulnOpen(false);
      setVulnForm({ scanType: 'VAPT', title: '', severity: 'HIGH', asset: '', dueDate: '', owner: '', remediation: '', evidenceReference: '', notes: '' });
    }
  }

  function vulnerabilityActions(status: string): Array<{ status: string; label: string }> {
    if (['FIXED', 'ACCEPTED_RISK', 'CLOSED'].includes(status)) return [];
    return [
      { status: 'TRIAGED', label: 'Triage' },
      { status: 'FIXED', label: 'Mark fixed' },
      { status: 'ACCEPTED_RISK', label: 'Accept risk' },
      { status: 'CLOSED', label: 'Close' },
    ];
  }

  // --- incident form ---------------------------------------------------------
  const [incidentOpen, setIncidentOpen] = useState(false);
  const [incidentForm, setIncidentForm] = useState({
    title: '',
    incidentType: 'BREACH',
    severity: 'HIGH',
    affectedRecords: '',
    dpdpNotified: false,
    notes: '',
  });

  async function createIncident() {
    if (!incidentForm.title.trim()) {
      setError('Incident title is required.');
      return;
    }
    const ok = await send(
      '/security-ops/incidents',
      'POST',
      {
        title: incidentForm.title.trim(),
        incidentType: incidentForm.incidentType,
        severity: incidentForm.severity,
        affectedRecords: incidentForm.affectedRecords ? Number(incidentForm.affectedRecords) : undefined,
        dpdpNotified: incidentForm.dpdpNotified,
        notes: incidentForm.notes.trim() || undefined,
      },
      'incident',
      'Incident recorded',
    );
    if (ok) {
      setIncidentOpen(false);
      setIncidentForm({ title: '', incidentType: 'BREACH', severity: 'HIGH', affectedRecords: '', dpdpNotified: false, notes: '' });
    }
  }

  function incidentActions(status: string): Array<{ status: string; label: string }> {
    if (status === 'CLOSED') return [];
    if (status === 'OPEN') return [{ status: 'CONTAINED', label: 'Contain' }];
    if (status === 'CONTAINED') return [{ status: 'ERADICATED', label: 'Eradicate' }];
    if (status === 'ERADICATED') return [{ status: 'RECOVERED', label: 'Recover' }];
    return [{ status: 'CLOSED', label: 'Close' }];
  }

  // --- access review form ----------------------------------------------------
  const [reviewOpen, setReviewOpen] = useState(false);
  const [reviewForm, setReviewForm] = useState({ reviewPeriod: '', scope: '', reviewer: '', notes: '' });

  async function createAccessReview() {
    if (!reviewForm.reviewPeriod.trim()) {
      setError('Review period is required.');
      return;
    }
    const ok = await send(
      '/security-ops/access-reviews',
      'POST',
      {
        reviewPeriod: reviewForm.reviewPeriod.trim(),
        scope: reviewForm.scope.trim() || undefined,
        reviewer: reviewForm.reviewer.trim() || undefined,
        notes: reviewForm.notes.trim() || undefined,
      },
      'access-review',
      'Access review created',
    );
    if (ok) {
      setReviewOpen(false);
      setReviewForm({ reviewPeriod: '', scope: '', reviewer: '', notes: '' });
    }
  }

  function accessReviewActions(status: string): Array<{ status: string; label: string }> {
    if (status === 'COMPLETED') return [];
    if (status === 'PENDING') return [{ status: 'IN_PROGRESS', label: 'Start review' }];
    return [{ status: 'COMPLETED', label: 'Complete review' }];
  }

  // --- key rotation form -----------------------------------------------------
  const [keyOpen, setKeyOpen] = useState(false);
  const [keyForm, setKeyForm] = useState({ keyName: '', keyType: 'JWT', nextRotationDue: '', owner: '', notes: '' });

  async function createKeyRotation() {
    if (!keyForm.keyName.trim()) {
      setError('Key name is required.');
      return;
    }
    const ok = await send(
      '/security-ops/key-rotations',
      'POST',
      {
        keyName: keyForm.keyName.trim(),
        keyType: keyForm.keyType,
        nextRotationDue: keyForm.nextRotationDue || undefined,
        owner: keyForm.owner.trim() || undefined,
        notes: keyForm.notes.trim() || undefined,
      },
      'key-rotation',
      'Key rotation tracked',
    );
    if (ok) {
      setKeyOpen(false);
      setKeyForm({ keyName: '', keyType: 'JWT', nextRotationDue: '', owner: '', notes: '' });
    }
  }

  function keyRotationActions(status: string): Array<{ status: string; label: string }> {
    if (status === 'CURRENT') {
      return [
        { status: 'DUE', label: 'Mark due' },
        { status: 'OVERDUE', label: 'Mark overdue' },
      ];
    }
    return [{ status: 'CURRENT', label: 'Mark rotated' }];
  }

  // --- DR drill form ---------------------------------------------------------
  const [drillOpen, setDrillOpen] = useState(false);
  const [drillForm, setDrillForm] = useState({
    drillType: 'BACKUP_RESTORE',
    scheduledDate: '',
    rpoMinutes: '',
    rtoMinutes: '',
    evidenceReference: '',
    notes: '',
  });

  async function createDrDrill() {
    const ok = await send(
      '/security-ops/dr-drills',
      'POST',
      {
        drillType: drillForm.drillType,
        scheduledDate: drillForm.scheduledDate || undefined,
        rpoMinutes: drillForm.rpoMinutes ? Number(drillForm.rpoMinutes) : undefined,
        rtoMinutes: drillForm.rtoMinutes ? Number(drillForm.rtoMinutes) : undefined,
        evidenceReference: drillForm.evidenceReference.trim() || undefined,
        notes: drillForm.notes.trim() || undefined,
      },
      'dr-drill',
      'DR drill scheduled',
    );
    if (ok) {
      setDrillOpen(false);
      setDrillForm({ drillType: 'BACKUP_RESTORE', scheduledDate: '', rpoMinutes: '', rtoMinutes: '', evidenceReference: '', notes: '' });
    }
  }

  function drDrillActions(status: string): Array<{ status: string; label: string }> {
    if (status !== 'SCHEDULED') return [];
    return [
      { status: 'COMPLETED', label: 'Complete drill' },
      { status: 'FAILED', label: 'Mark failed' },
    ];
  }

  // --- residency form --------------------------------------------------------
  const [residencyOpen, setResidencyOpen] = useState(false);
  const [residencyForm, setResidencyForm] = useState({
    region: 'ap-south-1',
    cloudProvider: '',
    dataCategories: '',
    validUntil: '',
    attestedBy: '',
    evidenceReference: '',
    notes: '',
  });

  async function createResidency() {
    if (!residencyForm.region.trim()) {
      setError('Region is required.');
      return;
    }
    const ok = await send(
      '/security-ops/residency',
      'POST',
      {
        region: residencyForm.region.trim(),
        cloudProvider: residencyForm.cloudProvider.trim() || undefined,
        dataCategories: residencyForm.dataCategories.trim() || undefined,
        validUntil: residencyForm.validUntil || undefined,
        attestedBy: residencyForm.attestedBy.trim() || undefined,
        evidenceReference: residencyForm.evidenceReference.trim() || undefined,
        notes: residencyForm.notes.trim() || undefined,
      },
      'residency',
      'Residency attestation recorded',
    );
    if (ok) {
      setResidencyOpen(false);
      setResidencyForm({ region: 'ap-south-1', cloudProvider: '', dataCategories: '', validUntil: '', attestedBy: '', evidenceReference: '', notes: '' });
    }
  }

  function residencyActions(status: string): Array<{ status: string; label: string }> {
    if (status === 'COMPLIANT') return [{ status: 'REVIEW', label: 'Re-review' }];
    return [
      { status: 'COMPLIANT', label: 'Attest compliant' },
      { status: 'NON_COMPLIANT', label: 'Mark non-compliant' },
    ];
  }

  return (
    <div>
      <PageHeader
        title={t('Security, resilience & India residency assurance')}
        description={t('Vulnerabilities, security incidents, access reviews, key rotations, DR drills and data-residency attestations.')}
      />
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack direction="row" gap={10} wrap style={{ marginBottom: 14 }}>
        <SummaryCard label={t('Open critical/high vulns')} value={summary?.openCriticalHighVulnerabilities ?? 0} />
        <SummaryCard label={t('Open incidents')} value={summary?.openIncidents ?? 0} />
        <SummaryCard label={t('Pending access reviews')} value={summary?.pendingAccessReviews ?? 0} />
        <SummaryCard label={t('Overdue key rotations')} value={summary?.overdueKeyRotations ?? 0} />
        <SummaryCard label={t('Failed DR drills')} value={summary?.failedDrDrills ?? 0} />
        <SummaryCard label={t('Compliant residency')} value={summary?.compliantResidencyAttestations ?? 0} />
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

      {tab === 'Vulnerabilities' ? (
        <Stack gap={12}>
          <Can anyOf="securityops:write:assurance">
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <Button size="sm" onClick={() => setVulnOpen(true)}>
                {t('New vulnerability')}
              </Button>
            </div>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Title')}</TableHead>
                  <TableHead>{t('Scan')}</TableHead>
                  <TableHead>{t('Severity')}</TableHead>
                  <TableHead>{t('Asset')}</TableHead>
                  <TableHead>{t('Due')}</TableHead>
                  <TableHead>{t('Owner')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {vulnerabilities.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No vulnerability findings recorded.')}</TableCell>
                  </TableRow>
                ) : (
                  vulnerabilities.map((item) => (
                    <TableRow key={item.id}>
                      <TableCell>
                        <strong>{item.title}</strong>
                      </TableCell>
                      <TableCell>{label(item.scanType)}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(item.severity)}>{label(item.severity)}</Badge>
                      </TableCell>
                      <TableCell>{item.asset ?? '-'}</TableCell>
                      <TableCell>{formatIndianDate(item.dueDate)}</TableCell>
                      <TableCell>{item.owner ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(item.status)}>{label(item.status)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="securityops:write:assurance">
                          <Stack direction="row" gap={6} wrap>
                            {vulnerabilityActions(item.status).map((action) => (
                              <Button
                                key={action.status}
                                size="sm"
                                variant="outline"
                                loading={busy === `vuln-${item.id}-${action.status}`}
                                onClick={() =>
                                  void send(
                                    `/security-ops/vulnerabilities/${item.id}/status`,
                                    'PATCH',
                                    { status: action.status },
                                    `vuln-${item.id}-${action.status}`,
                                    `Vulnerability ${action.status.toLowerCase()}`,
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

      {tab === 'Incidents' ? (
        <Stack gap={12}>
          <Can anyOf="securityops:write:assurance">
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <Button size="sm" onClick={() => setIncidentOpen(true)}>
                {t('New incident')}
              </Button>
            </div>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Title')}</TableHead>
                  <TableHead>{t('Type')}</TableHead>
                  <TableHead>{t('Severity')}</TableHead>
                  <TableHead>{t('Detected')}</TableHead>
                  <TableHead>{t('Affected records')}</TableHead>
                  <TableHead>{t('DPDP notified')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {incidents.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No security incidents recorded.')}</TableCell>
                  </TableRow>
                ) : (
                  incidents.map((item) => (
                    <TableRow key={item.id}>
                      <TableCell>
                        <strong>{item.title}</strong>
                      </TableCell>
                      <TableCell>{label(item.incidentType)}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(item.severity)}>{label(item.severity)}</Badge>
                      </TableCell>
                      <TableCell>{formatIndianDateTime(item.detectedAt)}</TableCell>
                      <TableCell>{item.affectedRecords ?? '-'}</TableCell>
                      <TableCell>{item.dpdpNotified ? t('Yes') : t('No')}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(item.status)}>{label(item.status)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="securityops:approve:incident">
                          <Stack direction="row" gap={6} wrap>
                            {incidentActions(item.status).map((action) => (
                              <Button
                                key={action.status}
                                size="sm"
                                variant="outline"
                                loading={busy === `incident-${item.id}-${action.status}`}
                                onClick={() =>
                                  void send(
                                    `/security-ops/incidents/${item.id}/status`,
                                    'PATCH',
                                    { status: action.status },
                                    `incident-${item.id}-${action.status}`,
                                    `Incident ${action.status.toLowerCase()}`,
                                  )
                                }
                              >
                                {action.label}
                              </Button>
                            ))}
                            {!item.dpdpNotified && item.status !== 'CLOSED' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                loading={busy === `incident-${item.id}-dpdp`}
                                onClick={() =>
                                  void send(
                                    `/security-ops/incidents/${item.id}/status`,
                                    'PATCH',
                                    { status: item.status, dpdpNotified: true },
                                    `incident-${item.id}-dpdp`,
                                    'DPDP notification recorded',
                                  )
                                }
                              >
                                {t('Mark DPDP notified')}
                              </Button>
                            ) : null}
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

      {tab === 'Access reviews' ? (
        <Stack gap={12}>
          <Can anyOf="securityops:write:assurance">
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <Button size="sm" onClick={() => setReviewOpen(true)}>
                {t('New access review')}
              </Button>
            </div>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Period')}</TableHead>
                  <TableHead>{t('Scope')}</TableHead>
                  <TableHead>{t('Reviewer')}</TableHead>
                  <TableHead>{t('Findings')}</TableHead>
                  <TableHead>{t('Completed')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {accessReviews.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No access reviews recorded.')}</TableCell>
                  </TableRow>
                ) : (
                  accessReviews.map((item) => (
                    <TableRow key={item.id}>
                      <TableCell>
                        <strong>{item.reviewPeriod}</strong>
                      </TableCell>
                      <TableCell>{item.scope ?? '-'}</TableCell>
                      <TableCell>{item.reviewer ?? '-'}</TableCell>
                      <TableCell>{item.findings ?? '-'}</TableCell>
                      <TableCell>{item.completedAt ? formatIndianDateTime(item.completedAt) : '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(item.status)}>{label(item.status)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="securityops:write:assurance">
                          <Stack direction="row" gap={6} wrap>
                            {accessReviewActions(item.status).map((action) => (
                              <Button
                                key={action.status}
                                size="sm"
                                variant="outline"
                                loading={busy === `review-${item.id}-${action.status}`}
                                onClick={() =>
                                  void send(
                                    `/security-ops/access-reviews/${item.id}/status`,
                                    'PATCH',
                                    { status: action.status },
                                    `review-${item.id}-${action.status}`,
                                    `Access review ${action.status.toLowerCase()}`,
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

      {tab === 'Key rotations' ? (
        <Stack gap={12}>
          <Can anyOf="securityops:write:assurance">
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <Button size="sm" onClick={() => setKeyOpen(true)}>
                {t('New key rotation')}
              </Button>
            </div>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Key')}</TableHead>
                  <TableHead>{t('Type')}</TableHead>
                  <TableHead>{t('Last rotated')}</TableHead>
                  <TableHead>{t('Next due')}</TableHead>
                  <TableHead>{t('Owner')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {keyRotations.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No key rotations tracked.')}</TableCell>
                  </TableRow>
                ) : (
                  keyRotations.map((item) => (
                    <TableRow key={item.id}>
                      <TableCell>
                        <strong>{item.keyName}</strong>
                      </TableCell>
                      <TableCell>{label(item.keyType)}</TableCell>
                      <TableCell>{item.lastRotatedAt ? formatIndianDateTime(item.lastRotatedAt) : '-'}</TableCell>
                      <TableCell>{formatIndianDate(item.nextRotationDue)}</TableCell>
                      <TableCell>{item.owner ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(item.status)}>{label(item.status)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="securityops:write:assurance">
                          <Stack direction="row" gap={6} wrap>
                            {keyRotationActions(item.status).map((action) => (
                              <Button
                                key={action.status}
                                size="sm"
                                variant="outline"
                                loading={busy === `key-${item.id}-${action.status}`}
                                onClick={() =>
                                  void send(
                                    `/security-ops/key-rotations/${item.id}/status`,
                                    'PATCH',
                                    action.status === 'CURRENT' ? { status: action.status, lastRotatedAt: new Date().toISOString() } : { status: action.status },
                                    `key-${item.id}-${action.status}`,
                                    `Key rotation ${action.status.toLowerCase()}`,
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

      {tab === 'DR drills' ? (
        <Stack gap={12}>
          <Can anyOf="securityops:write:assurance">
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <Button size="sm" onClick={() => setDrillOpen(true)}>
                {t('New DR drill')}
              </Button>
            </div>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Type')}</TableHead>
                  <TableHead>{t('Scheduled')}</TableHead>
                  <TableHead>{t('Executed')}</TableHead>
                  <TableHead>{t('RPO (min)')}</TableHead>
                  <TableHead>{t('RTO (min)')}</TableHead>
                  <TableHead>{t('Findings')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {drDrills.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No DR drills recorded.')}</TableCell>
                  </TableRow>
                ) : (
                  drDrills.map((item) => (
                    <TableRow key={item.id}>
                      <TableCell>
                        <strong>{label(item.drillType)}</strong>
                      </TableCell>
                      <TableCell>{formatIndianDate(item.scheduledDate)}</TableCell>
                      <TableCell>{formatIndianDate(item.executedDate)}</TableCell>
                      <TableCell>{item.rpoMinutes ?? '-'}</TableCell>
                      <TableCell>{item.rtoMinutes ?? '-'}</TableCell>
                      <TableCell>{item.findings ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(item.status)}>{label(item.status)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="securityops:write:assurance">
                          <Stack direction="row" gap={6} wrap>
                            {drDrillActions(item.status).map((action) => (
                              <Button
                                key={action.status}
                                size="sm"
                                variant="outline"
                                loading={busy === `drill-${item.id}-${action.status}`}
                                onClick={() =>
                                  void send(
                                    `/security-ops/dr-drills/${item.id}/status`,
                                    'PATCH',
                                    { status: action.status },
                                    `drill-${item.id}-${action.status}`,
                                    `DR drill ${action.status.toLowerCase()}`,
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

      {tab === 'Residency' ? (
        <Stack gap={12}>
          <Can anyOf="securityops:write:assurance">
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <Button size="sm" onClick={() => setResidencyOpen(true)}>
                {t('New residency attestation')}
              </Button>
            </div>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Region')}</TableHead>
                  <TableHead>{t('Provider')}</TableHead>
                  <TableHead>{t('Data categories')}</TableHead>
                  <TableHead>{t('Attested by')}</TableHead>
                  <TableHead>{t('Valid until')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {residency.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No data-residency attestations recorded.')}</TableCell>
                  </TableRow>
                ) : (
                  residency.map((item) => (
                    <TableRow key={item.id}>
                      <TableCell>
                        <strong>{item.region}</strong>
                      </TableCell>
                      <TableCell>{item.cloudProvider ?? '-'}</TableCell>
                      <TableCell>{item.dataCategories ?? '-'}</TableCell>
                      <TableCell>{item.attestedBy ?? '-'}</TableCell>
                      <TableCell>{formatIndianDate(item.validUntil)}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(item.status)}>{label(item.status)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="securityops:write:assurance">
                          <Stack direction="row" gap={6} wrap>
                            {residencyActions(item.status).map((action) => (
                              <Button
                                key={action.status}
                                size="sm"
                                variant="outline"
                                loading={busy === `residency-${item.id}-${action.status}`}
                                onClick={() =>
                                  void send(
                                    `/security-ops/residency/${item.id}/status`,
                                    'PATCH',
                                    action.status === 'COMPLIANT'
                                      ? { status: action.status, attestedAt: new Date().toISOString() }
                                      : { status: action.status },
                                    `residency-${item.id}-${action.status}`,
                                    `Residency ${action.status.toLowerCase()}`,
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

      {vulnOpen ? (
        <Modal
          open
          onClose={() => setVulnOpen(false)}
          title={t('New vulnerability finding')}
          footer={
            <>
              <Button variant="outline" onClick={() => setVulnOpen(false)}>
                {t('Cancel')}
              </Button>
              <Button loading={busy === 'vulnerability'} onClick={() => void createVulnerability()}>
                {t('Save vulnerability')}
              </Button>
            </>
          }
        >
          <Stack gap={12}>
            <Select label={t('Scan type')} value={vulnForm.scanType} onChange={(e) => setVulnForm({ ...vulnForm, scanType: e.target.value })}>
              {SCAN_TYPES.map((type) => (
                <option key={type} value={type}>
                  {label(type)}
                </option>
              ))}
            </Select>
            <Input label={t('Title')} value={vulnForm.title} onChange={(e) => setVulnForm({ ...vulnForm, title: e.target.value })} />
            <Select label={t('Severity')} value={vulnForm.severity} onChange={(e) => setVulnForm({ ...vulnForm, severity: e.target.value })}>
              {SEVERITIES.map((severity) => (
                <option key={severity} value={severity}>
                  {label(severity)}
                </option>
              ))}
            </Select>
            <Input label={t('Asset')} value={vulnForm.asset} onChange={(e) => setVulnForm({ ...vulnForm, asset: e.target.value })} />
            <Input label={t('Due date')} type="date" value={vulnForm.dueDate} onChange={(e) => setVulnForm({ ...vulnForm, dueDate: e.target.value })} />
            <Input label={t('Owner')} value={vulnForm.owner} onChange={(e) => setVulnForm({ ...vulnForm, owner: e.target.value })} />
            <Input label={t('Remediation')} value={vulnForm.remediation} onChange={(e) => setVulnForm({ ...vulnForm, remediation: e.target.value })} />
            <Input
              label={t('Evidence reference')}
              value={vulnForm.evidenceReference}
              onChange={(e) => setVulnForm({ ...vulnForm, evidenceReference: e.target.value })}
            />
            <Input label={t('Notes')} value={vulnForm.notes} onChange={(e) => setVulnForm({ ...vulnForm, notes: e.target.value })} />
          </Stack>
        </Modal>
      ) : null}

      {incidentOpen ? (
        <Modal
          open
          onClose={() => setIncidentOpen(false)}
          title={t('New security incident')}
          footer={
            <>
              <Button variant="outline" onClick={() => setIncidentOpen(false)}>
                {t('Cancel')}
              </Button>
              <Button loading={busy === 'incident'} onClick={() => void createIncident()}>
                {t('Save incident')}
              </Button>
            </>
          }
        >
          <Stack gap={12}>
            <Input label={t('Title')} value={incidentForm.title} onChange={(e) => setIncidentForm({ ...incidentForm, title: e.target.value })} />
            <Select
              label={t('Incident type')}
              value={incidentForm.incidentType}
              onChange={(e) => setIncidentForm({ ...incidentForm, incidentType: e.target.value })}
            >
              {INCIDENT_TYPES.map((type) => (
                <option key={type} value={type}>
                  {label(type)}
                </option>
              ))}
            </Select>
            <Select label={t('Severity')} value={incidentForm.severity} onChange={(e) => setIncidentForm({ ...incidentForm, severity: e.target.value })}>
              {SEVERITIES.map((severity) => (
                <option key={severity} value={severity}>
                  {label(severity)}
                </option>
              ))}
            </Select>
            <Input
              label={t('Affected records')}
              type="number"
              value={incidentForm.affectedRecords}
              onChange={(e) => setIncidentForm({ ...incidentForm, affectedRecords: e.target.value })}
            />
            <Input label={t('Notes')} value={incidentForm.notes} onChange={(e) => setIncidentForm({ ...incidentForm, notes: e.target.value })} />
          </Stack>
        </Modal>
      ) : null}

      {reviewOpen ? (
        <Modal
          open
          onClose={() => setReviewOpen(false)}
          title={t('New access review')}
          footer={
            <>
              <Button variant="outline" onClick={() => setReviewOpen(false)}>
                {t('Cancel')}
              </Button>
              <Button loading={busy === 'access-review'} onClick={() => void createAccessReview()}>
                {t('Save access review')}
              </Button>
            </>
          }
        >
          <Stack gap={12}>
            <Input
              label={t('Review period')}
              value={reviewForm.reviewPeriod}
              onChange={(e) => setReviewForm({ ...reviewForm, reviewPeriod: e.target.value })}
            />
            <Input label={t('Scope')} value={reviewForm.scope} onChange={(e) => setReviewForm({ ...reviewForm, scope: e.target.value })} />
            <Input label={t('Reviewer')} value={reviewForm.reviewer} onChange={(e) => setReviewForm({ ...reviewForm, reviewer: e.target.value })} />
            <Input label={t('Notes')} value={reviewForm.notes} onChange={(e) => setReviewForm({ ...reviewForm, notes: e.target.value })} />
          </Stack>
        </Modal>
      ) : null}

      {keyOpen ? (
        <Modal
          open
          onClose={() => setKeyOpen(false)}
          title={t('New key rotation')}
          footer={
            <>
              <Button variant="outline" onClick={() => setKeyOpen(false)}>
                {t('Cancel')}
              </Button>
              <Button loading={busy === 'key-rotation'} onClick={() => void createKeyRotation()}>
                {t('Save key rotation')}
              </Button>
            </>
          }
        >
          <Stack gap={12}>
            <Input label={t('Key name')} value={keyForm.keyName} onChange={(e) => setKeyForm({ ...keyForm, keyName: e.target.value })} />
            <Select label={t('Key type')} value={keyForm.keyType} onChange={(e) => setKeyForm({ ...keyForm, keyType: e.target.value })}>
              {KEY_TYPES.map((type) => (
                <option key={type} value={type}>
                  {label(type)}
                </option>
              ))}
            </Select>
            <Input
              label={t('Next rotation due')}
              type="date"
              value={keyForm.nextRotationDue}
              onChange={(e) => setKeyForm({ ...keyForm, nextRotationDue: e.target.value })}
            />
            <Input label={t('Owner')} value={keyForm.owner} onChange={(e) => setKeyForm({ ...keyForm, owner: e.target.value })} />
            <Input label={t('Notes')} value={keyForm.notes} onChange={(e) => setKeyForm({ ...keyForm, notes: e.target.value })} />
          </Stack>
        </Modal>
      ) : null}

      {drillOpen ? (
        <Modal
          open
          onClose={() => setDrillOpen(false)}
          title={t('New DR drill')}
          footer={
            <>
              <Button variant="outline" onClick={() => setDrillOpen(false)}>
                {t('Cancel')}
              </Button>
              <Button loading={busy === 'dr-drill'} onClick={() => void createDrDrill()}>
                {t('Save DR drill')}
              </Button>
            </>
          }
        >
          <Stack gap={12}>
            <Select label={t('Drill type')} value={drillForm.drillType} onChange={(e) => setDrillForm({ ...drillForm, drillType: e.target.value })}>
              {DRILL_TYPES.map((type) => (
                <option key={type} value={type}>
                  {label(type)}
                </option>
              ))}
            </Select>
            <Input
              label={t('Scheduled date')}
              type="date"
              value={drillForm.scheduledDate}
              onChange={(e) => setDrillForm({ ...drillForm, scheduledDate: e.target.value })}
            />
            <Input
              label={t('RPO minutes')}
              type="number"
              value={drillForm.rpoMinutes}
              onChange={(e) => setDrillForm({ ...drillForm, rpoMinutes: e.target.value })}
            />
            <Input
              label={t('RTO minutes')}
              type="number"
              value={drillForm.rtoMinutes}
              onChange={(e) => setDrillForm({ ...drillForm, rtoMinutes: e.target.value })}
            />
            <Input
              label={t('Evidence reference')}
              value={drillForm.evidenceReference}
              onChange={(e) => setDrillForm({ ...drillForm, evidenceReference: e.target.value })}
            />
            <Input label={t('Notes')} value={drillForm.notes} onChange={(e) => setDrillForm({ ...drillForm, notes: e.target.value })} />
          </Stack>
        </Modal>
      ) : null}

      {residencyOpen ? (
        <Modal
          open
          onClose={() => setResidencyOpen(false)}
          title={t('New data-residency attestation')}
          footer={
            <>
              <Button variant="outline" onClick={() => setResidencyOpen(false)}>
                {t('Cancel')}
              </Button>
              <Button loading={busy === 'residency'} onClick={() => void createResidency()}>
                {t('Save attestation')}
              </Button>
            </>
          }
        >
          <Stack gap={12}>
            <Input label={t('Region')} value={residencyForm.region} onChange={(e) => setResidencyForm({ ...residencyForm, region: e.target.value })} />
            <Input
              label={t('Cloud provider')}
              value={residencyForm.cloudProvider}
              onChange={(e) => setResidencyForm({ ...residencyForm, cloudProvider: e.target.value })}
            />
            <Input
              label={t('Data categories')}
              value={residencyForm.dataCategories}
              onChange={(e) => setResidencyForm({ ...residencyForm, dataCategories: e.target.value })}
            />
            <Input
              label={t('Valid until')}
              type="date"
              value={residencyForm.validUntil}
              onChange={(e) => setResidencyForm({ ...residencyForm, validUntil: e.target.value })}
            />
            <Input
              label={t('Attested by')}
              value={residencyForm.attestedBy}
              onChange={(e) => setResidencyForm({ ...residencyForm, attestedBy: e.target.value })}
            />
            <Input
              label={t('Evidence reference')}
              value={residencyForm.evidenceReference}
              onChange={(e) => setResidencyForm({ ...residencyForm, evidenceReference: e.target.value })}
            />
            <Input label={t('Notes')} value={residencyForm.notes} onChange={(e) => setResidencyForm({ ...residencyForm, notes: e.target.value })} />
          </Stack>
        </Modal>
      ) : null}
    </div>
  );
}
