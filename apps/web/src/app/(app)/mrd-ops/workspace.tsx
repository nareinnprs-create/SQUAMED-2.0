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

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
type TabKey = 'charts' | 'releases' | 'certificates' | 'court' | 'consent';

const WRITE_PERM = 'mrdops:write:case';
const RELEASE_PERM = 'mrdops:manage:release';
const TABS: { key: TabKey; label: string }[] = [
  { key: 'charts', label: 'Charts' },
  { key: 'releases', label: 'Record release' },
  { key: 'certificates', label: 'Certificates' },
  { key: 'court', label: 'Court summons' },
  { key: 'consent', label: 'Consent' },
];

interface PatientSummary {
  id: string;
  firstName: string | null;
  lastName: string | null;
  mrn: string | null;
}

interface Summary {
  activeCharts: number;
  pendingReleases: number;
  certificatesIssued: number;
  openCourtSummons: number;
  signedConsents: number;
  pendingConsents: number;
}

interface Chart {
  id: string;
  patientId: string;
  mrNumber: string;
  status: string;
  location: string | null;
  receivedAt: string | null;
  archivedAt: string | null;
  notes: string | null;
}

interface Release {
  id: string;
  patientId: string;
  chartId: string | null;
  requesterName: string;
  requesterRelation: string | null;
  purpose: string | null;
  status: string;
  requestedAt: string | null;
  releasedAt: string | null;
  copies: number | null;
  feeInr: number | null;
  notes: string | null;
}

interface Certificate {
  id: string;
  patientId: string;
  certificateType: string;
  certificateNumber: string;
  issuedAt: string | null;
  validFrom: string | null;
  validTo: string | null;
  content: string | null;
  status: string;
  notes: string | null;
}

interface CourtSummons {
  id: string;
  patientId: string;
  caseNumber: string;
  courtName: string;
  receivedDate: string | null;
  dueDate: string | null;
  status: string;
  submittedAt: string | null;
  notes: string | null;
}

interface Consent {
  id: string;
  patientId: string;
  consentType: string;
  languageCode: string;
  status: string;
  consentedBy: string | null;
  witnessName: string | null;
  surrogateRelation: string | null;
  evidenceType: string | null;
  signedAt: string | null;
  expiresAt: string | null;
  notes: string | null;
}

const fullName = (p: PatientSummary | null | undefined) =>
  p ? [p.firstName, p.lastName].filter(Boolean).join(' ') || p.mrn || p.id : '';

const label = (v: string | null | undefined) => (v ? v.replace(/_/g, ' ') : '-');
const num = (v: string): number | undefined => (v.trim() === '' ? undefined : Number(v));
const iso = (v: string): string | undefined => (v ? new Date(v).toISOString() : undefined);
const dateText = (v: string | null | undefined) => (v ? new Date(v).toLocaleString() : '-');

const statusTone = (status: string): BadgeVariant => {
  if (['ARCHIVED', 'REJECTED', 'CANCELLED', 'WITHDRAWN', 'REFUSED'].includes(status)) return 'critical';
  if (['PENDING', 'REQUESTED', 'RECEIVED', 'ACTIVE'].includes(status)) return 'warning';
  return 'success';
};

const emptyChart = { patientId: '', mrNumber: '', location: '', notes: '' };
const emptyRelease = {
  patientId: '',
  requesterName: '',
  requesterRelation: '',
  purpose: '',
  copies: '',
  feeInr: '',
  notes: '',
};
const emptyCertificate = {
  patientId: '',
  certificateType: 'FITNESS',
  validFrom: '',
  validTo: '',
  content: '',
  notes: '',
};
const emptyCourt = { patientId: '', caseNumber: '', courtName: '', receivedDate: '', dueDate: '', notes: '' };
const emptyConsent = { patientId: '', consentType: 'GENERAL', languageCode: 'en', expiresAt: '', notes: '' };
const emptySign = { consentedBy: '', witnessName: '', surrogateRelation: '', evidenceType: 'SIGNATURE', evidenceReference: '' };

export function MrdOpsWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState<TabKey>('charts');
  const [summary, setSummary] = useState<Summary | null>(null);
  const [charts, setCharts] = useState<Chart[]>([]);
  const [releases, setReleases] = useState<Release[]>([]);
  const [certificates, setCertificates] = useState<Certificate[]>([]);
  const [summons, setSummons] = useState<CourtSummons[]>([]);
  const [consents, setConsents] = useState<Consent[]>([]);
  const [names, setNames] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      const [sum, chartList, releaseList, certList, courtList, consentList] = await Promise.all([
        apiFetch<Summary>('/mrd-ops/summary').catch(() => null),
        apiFetch<Chart[]>('/mrd-ops/charts').catch(() => [] as Chart[]),
        apiFetch<Release[]>('/mrd-ops/releases').catch(() => [] as Release[]),
        apiFetch<Certificate[]>('/mrd-ops/certificates').catch(() => [] as Certificate[]),
        apiFetch<CourtSummons[]>('/mrd-ops/court-summons').catch(() => [] as CourtSummons[]),
        apiFetch<Consent[]>('/mrd-ops/consents').catch(() => [] as Consent[]),
      ]);
      setSummary(sum ?? null);
      setCharts(chartList ?? []);
      setReleases(releaseList ?? []);
      setCertificates(certList ?? []);
      setSummons(courtList ?? []);
      setConsents(consentList ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load MRD operations');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
    const timer = setInterval(() => void load(), 15000);
    return () => clearInterval(timer);
  }, [load]);

  useRealtimeRefresh(['mrdops'], load);

  useEffect(() => {
    const ids = [
      ...new Set([
        ...charts.map((r) => r.patientId),
        ...releases.map((r) => r.patientId),
        ...certificates.map((r) => r.patientId),
        ...summons.map((r) => r.patientId),
        ...consents.map((r) => r.patientId),
      ]),
    ].filter((id) => id && names[id] === undefined);
    if (ids.length === 0) return;
    let cancelled = false;
    void Promise.all(
      ids.slice(0, 25).map((id) =>
        apiFetch<PatientSummary>(`/patients/${id}`)
          .then((p) => [id, fullName(p) || id.slice(0, 8)] as const)
          .catch(() => [id, id.slice(0, 8)] as const),
      ),
    ).then((pairs) => {
      if (!cancelled) setNames((current) => ({ ...current, ...Object.fromEntries(pairs) }));
    });
    return () => {
      cancelled = true;
    };
  }, [apiFetch, charts, releases, certificates, summons, consents, names]);

  const patientLabel = (patientId: string) => names[patientId] ?? patientId.slice(0, 8);

  const run = async (action: () => Promise<unknown>, success: string, fallback: string) => {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await action();
      setNotice(success);
      await load();
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : fallback);
      return false;
    } finally {
      setBusy(false);
    }
  };

  // --- Charts ----------------------------------------------------------------
  const [chartOpen, setChartOpen] = useState(false);
  const [chartForm, setChartForm] = useState(emptyChart);

  async function createChart() {
    if (!chartForm.patientId.trim()) return setError('Patient ID is required.');
    if (!chartForm.mrNumber.trim()) return setError('MR number is required.');
    const ok = await run(
      () =>
        apiFetch('/mrd-ops/charts', {
          method: 'POST',
          body: JSON.stringify({
            patientId: chartForm.patientId.trim(),
            mrNumber: chartForm.mrNumber.trim(),
            location: chartForm.location.trim() || undefined,
            notes: chartForm.notes.trim() || undefined,
          }),
        }),
      'Medical record chart created',
      'Failed to create the medical record chart',
    );
    if (ok) {
      setChartOpen(false);
      setChartForm(emptyChart);
    }
  }

  async function setChartStatus(row: Chart, status: string) {
    await run(
      () => apiFetch(`/mrd-ops/charts/${row.id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) }),
      `Chart marked ${label(status).toLowerCase()}`,
      'Failed to update the chart status',
    );
  }

  // --- Releases --------------------------------------------------------------
  const [releaseOpen, setReleaseOpen] = useState(false);
  const [releaseForm, setReleaseForm] = useState(emptyRelease);

  async function createRelease() {
    if (!releaseForm.patientId.trim()) return setError('Patient ID is required.');
    if (!releaseForm.requesterName.trim()) return setError('Requester name is required.');
    const ok = await run(
      () =>
        apiFetch('/mrd-ops/releases', {
          method: 'POST',
          body: JSON.stringify({
            patientId: releaseForm.patientId.trim(),
            requesterName: releaseForm.requesterName.trim(),
            requesterRelation: releaseForm.requesterRelation.trim() || undefined,
            purpose: releaseForm.purpose.trim() || undefined,
            copies: num(releaseForm.copies),
            feeInr: num(releaseForm.feeInr),
            notes: releaseForm.notes.trim() || undefined,
          }),
        }),
      'Record release request recorded',
      'Failed to create the record release request',
    );
    if (ok) {
      setReleaseOpen(false);
      setReleaseForm(emptyRelease);
    }
  }

  async function setReleaseStatus(row: Release, status: string) {
    await run(
      () => apiFetch(`/mrd-ops/releases/${row.id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) }),
      `Release ${label(status).toLowerCase()}`,
      'Failed to update the release status',
    );
  }

  // --- Certificates ----------------------------------------------------------
  const [certOpen, setCertOpen] = useState(false);
  const [certForm, setCertForm] = useState(emptyCertificate);

  async function createCertificate() {
    if (!certForm.patientId.trim()) return setError('Patient ID is required.');
    const ok = await run(
      () =>
        apiFetch('/mrd-ops/certificates', {
          method: 'POST',
          body: JSON.stringify({
            patientId: certForm.patientId.trim(),
            certificateType: certForm.certificateType,
            validFrom: certForm.validFrom || undefined,
            validTo: certForm.validTo || undefined,
            content: certForm.content.trim() || undefined,
            notes: certForm.notes.trim() || undefined,
          }),
        }),
      'Medical certificate issued',
      'Failed to issue the medical certificate',
    );
    if (ok) {
      setCertOpen(false);
      setCertForm(emptyCertificate);
    }
  }

  async function cancelCertificate(row: Certificate) {
    await run(
      () => apiFetch(`/mrd-ops/certificates/${row.id}/cancel`, { method: 'PATCH', body: JSON.stringify({}) }),
      'Certificate cancelled',
      'Failed to cancel the certificate',
    );
  }

  // --- Court summons ---------------------------------------------------------
  const [courtOpen, setCourtOpen] = useState(false);
  const [courtForm, setCourtForm] = useState(emptyCourt);

  async function createCourtSummons() {
    if (!courtForm.patientId.trim()) return setError('Patient ID is required.');
    if (!courtForm.caseNumber.trim()) return setError('Case number is required.');
    if (!courtForm.courtName.trim()) return setError('Court name is required.');
    const ok = await run(
      () =>
        apiFetch('/mrd-ops/court-summons', {
          method: 'POST',
          body: JSON.stringify({
            patientId: courtForm.patientId.trim(),
            caseNumber: courtForm.caseNumber.trim(),
            courtName: courtForm.courtName.trim(),
            receivedDate: courtForm.receivedDate || undefined,
            dueDate: courtForm.dueDate || undefined,
            notes: courtForm.notes.trim() || undefined,
          }),
        }),
      'Court summons recorded',
      'Failed to record the court summons',
    );
    if (ok) {
      setCourtOpen(false);
      setCourtForm(emptyCourt);
    }
  }

  async function setCourtStatus(row: CourtSummons, status: string) {
    await run(
      () => apiFetch(`/mrd-ops/court-summons/${row.id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) }),
      `Summons ${label(status).toLowerCase()}`,
      'Failed to update the court summons',
    );
  }

  // --- Consents --------------------------------------------------------------
  const [consentOpen, setConsentOpen] = useState(false);
  const [consentForm, setConsentForm] = useState(emptyConsent);
  const [signRow, setSignRow] = useState<Consent | null>(null);
  const [signForm, setSignForm] = useState(emptySign);

  async function createConsent() {
    if (!consentForm.patientId.trim()) return setError('Patient ID is required.');
    const ok = await run(
      () =>
        apiFetch('/mrd-ops/consents', {
          method: 'POST',
          body: JSON.stringify({
            patientId: consentForm.patientId.trim(),
            consentType: consentForm.consentType,
            languageCode: consentForm.languageCode.trim() || undefined,
            expiresAt: iso(consentForm.expiresAt),
            notes: consentForm.notes.trim() || undefined,
          }),
        }),
      'Consent record created',
      'Failed to create the consent record',
    );
    if (ok) {
      setConsentOpen(false);
      setConsentForm(emptyConsent);
    }
  }

  async function signConsent() {
    if (!signRow) return;
    const ok = await run(
      () =>
        apiFetch(`/mrd-ops/consents/${signRow.id}/sign`, {
          method: 'PATCH',
          body: JSON.stringify({
            consentedBy: signForm.consentedBy.trim() || undefined,
            witnessName: signForm.witnessName.trim() || undefined,
            surrogateRelation: signForm.surrogateRelation.trim() || undefined,
            evidenceType: signForm.evidenceType,
            evidenceReference: signForm.evidenceReference.trim() || undefined,
          }),
        }),
      'Consent signed',
      'Failed to sign the consent',
    );
    if (ok) {
      setSignRow(null);
      setSignForm(emptySign);
    }
  }

  async function withdrawConsent(row: Consent) {
    await run(
      () => apiFetch(`/mrd-ops/consents/${row.id}/withdraw`, { method: 'PATCH', body: JSON.stringify({}) }),
      'Consent withdrawn',
      'Failed to withdraw the consent',
    );
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Consent & MRD / Medico-Legal')}
        description={t('Medical record charts, record release, medical certificates, court summons and consent capture.')}
        actions={
          <Button variant="outline" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 12 }}>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Active charts')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.activeCharts ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Pending releases')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.pendingReleases ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Certificates issued')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.certificatesIssued ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Open court summons')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.openCourtSummons ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Signed consents')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.signedConsents ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Pending consents')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.pendingConsents ?? 0}</div>
          </ContentPanel>
        </div>

        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
          {TABS.map((entry) => (
            <Button key={entry.key} size="sm" variant={tab === entry.key ? 'primary' : 'outline'} onClick={() => setTab(entry.key)}>
              {t(entry.label)}
            </Button>
          ))}
        </div>

        {tab === 'charts' ? (
          <ContentPanel>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
              <h2 style={{ margin: 0, fontSize: 16 }}>{t('Medical record charts')}</h2>
              <Can anyOf={WRITE_PERM}>
                <Button
                  size="sm"
                  onClick={() => {
                    setChartForm(emptyChart);
                    setChartOpen(true);
                  }}
                >
                  {t('New chart')}
                </Button>
              </Can>
            </div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Patient')}</TableHead>
                  <TableHead>{t('MR number')}</TableHead>
                  <TableHead>{t('Location')}</TableHead>
                  <TableHead>{t('Received at')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {charts.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={6}>{t('No medical record charts recorded.')}</TableCell>
                  </TableRow>
                ) : null}
                {charts.map((row) => (
                  <TableRow key={row.id}>
                    <TableCell>{patientLabel(row.patientId)}</TableCell>
                    <TableCell>{row.mrNumber}</TableCell>
                    <TableCell>{row.location ?? '-'}</TableCell>
                    <TableCell>{dateText(row.receivedAt)}</TableCell>
                    <TableCell>
                      <Badge variant={statusTone(row.status)}>{label(row.status)}</Badge>
                    </TableCell>
                    <TableCell>
                      {row.status !== 'RELEASED' ? (
                        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                          <Can anyOf={WRITE_PERM}>
                            {row.status === 'ACTIVE' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void setChartStatus(row, 'ARCHIVED')}>
                                {t('Archive')}
                              </Button>
                            ) : (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void setChartStatus(row, 'ACTIVE')}>
                                {t('Reactivate')}
                              </Button>
                            )}
                            <Button size="sm" disabled={busy} onClick={() => void setChartStatus(row, 'RELEASED')}>
                              {t('Mark released')}
                            </Button>
                          </Can>
                        </div>
                      ) : (
                        <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>-</span>
                      )}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>
        ) : null}

        {tab === 'releases' ? (
          <ContentPanel>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
              <h2 style={{ margin: 0, fontSize: 16 }}>{t('Record release requests')}</h2>
              <Can anyOf={WRITE_PERM}>
                <Button
                  size="sm"
                  onClick={() => {
                    setReleaseForm(emptyRelease);
                    setReleaseOpen(true);
                  }}
                >
                  {t('New release request')}
                </Button>
              </Can>
            </div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Patient')}</TableHead>
                  <TableHead>{t('Requester')}</TableHead>
                  <TableHead>{t('Purpose')}</TableHead>
                  <TableHead>{t('Copies')}</TableHead>
                  <TableHead>{t('Fee (INR)')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {releases.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={7}>{t('No record release requests recorded.')}</TableCell>
                  </TableRow>
                ) : null}
                {releases.map((row) => (
                  <TableRow key={row.id}>
                    <TableCell>{patientLabel(row.patientId)}</TableCell>
                    <TableCell>
                      {row.requesterName}
                      {row.requesterRelation ? ` (${row.requesterRelation})` : ''}
                    </TableCell>
                    <TableCell>{row.purpose ?? '-'}</TableCell>
                    <TableCell>{row.copies ?? '-'}</TableCell>
                    <TableCell>{row.feeInr ?? '-'}</TableCell>
                    <TableCell>
                      <Badge variant={statusTone(row.status)}>{label(row.status)}</Badge>
                    </TableCell>
                    <TableCell>
                      {row.status === 'REQUESTED' || row.status === 'APPROVED' ? (
                        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                          <Can anyOf={RELEASE_PERM}>
                            {row.status === 'REQUESTED' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void setReleaseStatus(row, 'APPROVED')}>
                                {t('Approve')}
                              </Button>
                            ) : null}
                            <Button size="sm" disabled={busy} onClick={() => void setReleaseStatus(row, 'RELEASED')}>
                              {t('Release')}
                            </Button>
                            <Button size="sm" variant="outline" disabled={busy} onClick={() => void setReleaseStatus(row, 'REJECTED')}>
                              {t('Reject')}
                            </Button>
                          </Can>
                        </div>
                      ) : (
                        <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>-</span>
                      )}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>
        ) : null}

        {tab === 'certificates' ? (
          <ContentPanel>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
              <h2 style={{ margin: 0, fontSize: 16 }}>{t('Medical certificates')}</h2>
              <Can anyOf={WRITE_PERM}>
                <Button
                  size="sm"
                  onClick={() => {
                    setCertForm(emptyCertificate);
                    setCertOpen(true);
                  }}
                >
                  {t('New certificate')}
                </Button>
              </Can>
            </div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Patient')}</TableHead>
                  <TableHead>{t('Certificate')}</TableHead>
                  <TableHead>{t('Type')}</TableHead>
                  <TableHead>{t('Issued at')}</TableHead>
                  <TableHead>{t('Validity')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {certificates.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={7}>{t('No medical certificates issued.')}</TableCell>
                  </TableRow>
                ) : null}
                {certificates.map((row) => (
                  <TableRow key={row.id}>
                    <TableCell>{patientLabel(row.patientId)}</TableCell>
                    <TableCell>{row.certificateNumber}</TableCell>
                    <TableCell>{label(row.certificateType)}</TableCell>
                    <TableCell>{dateText(row.issuedAt)}</TableCell>
                    <TableCell>
                      {[row.validFrom, row.validTo].filter(Boolean).join(' to ') || '-'}
                    </TableCell>
                    <TableCell>
                      <Badge variant={statusTone(row.status)}>{label(row.status)}</Badge>
                    </TableCell>
                    <TableCell>
                      {row.status === 'ISSUED' ? (
                        <Can anyOf={WRITE_PERM}>
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void cancelCertificate(row)}>
                            {t('Cancel')}
                          </Button>
                        </Can>
                      ) : (
                        <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>-</span>
                      )}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>
        ) : null}

        {tab === 'court' ? (
          <ContentPanel>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
              <h2 style={{ margin: 0, fontSize: 16 }}>{t('Court summons')}</h2>
              <Can anyOf={WRITE_PERM}>
                <Button
                  size="sm"
                  onClick={() => {
                    setCourtForm(emptyCourt);
                    setCourtOpen(true);
                  }}
                >
                  {t('New summons')}
                </Button>
              </Can>
            </div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Patient')}</TableHead>
                  <TableHead>{t('Case number')}</TableHead>
                  <TableHead>{t('Court')}</TableHead>
                  <TableHead>{t('Received')}</TableHead>
                  <TableHead>{t('Due')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {summons.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={7}>{t('No court summons recorded.')}</TableCell>
                  </TableRow>
                ) : null}
                {summons.map((row) => (
                  <TableRow key={row.id}>
                    <TableCell>{patientLabel(row.patientId)}</TableCell>
                    <TableCell>{row.caseNumber}</TableCell>
                    <TableCell>{row.courtName}</TableCell>
                    <TableCell>{row.receivedDate ?? '-'}</TableCell>
                    <TableCell>{row.dueDate ?? '-'}</TableCell>
                    <TableCell>
                      <Badge variant={statusTone(row.status)}>{label(row.status)}</Badge>
                    </TableCell>
                    <TableCell>
                      {row.status !== 'CLOSED' ? (
                        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                          <Can anyOf={WRITE_PERM}>
                            {row.status === 'RECEIVED' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void setCourtStatus(row, 'SUBMITTED')}>
                                {t('Mark submitted')}
                              </Button>
                            ) : null}
                            <Button size="sm" disabled={busy} onClick={() => void setCourtStatus(row, 'CLOSED')}>
                              {t('Close')}
                            </Button>
                          </Can>
                        </div>
                      ) : (
                        <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>-</span>
                      )}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>
        ) : null}

        {tab === 'consent' ? (
          <ContentPanel>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
              <h2 style={{ margin: 0, fontSize: 16 }}>{t('Consent records')}</h2>
              <Can anyOf={WRITE_PERM}>
                <Button
                  size="sm"
                  onClick={() => {
                    setConsentForm(emptyConsent);
                    setConsentOpen(true);
                  }}
                >
                  {t('New consent')}
                </Button>
              </Can>
            </div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Patient')}</TableHead>
                  <TableHead>{t('Consent type')}</TableHead>
                  <TableHead>{t('Language')}</TableHead>
                  <TableHead>{t('Consented by')}</TableHead>
                  <TableHead>{t('Evidence')}</TableHead>
                  <TableHead>{t('Signed at')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {consents.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={8}>{t('No consent records recorded.')}</TableCell>
                  </TableRow>
                ) : null}
                {consents.map((row) => (
                  <TableRow key={row.id}>
                    <TableCell>{patientLabel(row.patientId)}</TableCell>
                    <TableCell>{label(row.consentType)}</TableCell>
                    <TableCell>{row.languageCode}</TableCell>
                    <TableCell>
                      {row.consentedBy ?? '-'}
                      {row.surrogateRelation ? ` (${row.surrogateRelation})` : ''}
                    </TableCell>
                    <TableCell>{label(row.evidenceType)}</TableCell>
                    <TableCell>{dateText(row.signedAt)}</TableCell>
                    <TableCell>
                      <Badge variant={statusTone(row.status)}>{label(row.status)}</Badge>
                    </TableCell>
                    <TableCell>
                      {row.status !== 'WITHDRAWN' ? (
                        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                          <Can anyOf={WRITE_PERM}>
                            {row.status === 'PENDING' ? (
                              <Button
                                size="sm"
                                disabled={busy}
                                onClick={() => {
                                  setSignForm(emptySign);
                                  setSignRow(row);
                                }}
                              >
                                {t('Sign')}
                              </Button>
                            ) : null}
                            <Button size="sm" variant="outline" disabled={busy} onClick={() => void withdrawConsent(row)}>
                              {t('Withdraw')}
                            </Button>
                          </Can>
                        </div>
                      ) : (
                        <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>-</span>
                      )}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>
        ) : null}
      </Stack>

      <Modal
        open={chartOpen}
        onClose={() => setChartOpen(false)}
        title={t('New medical record chart')}
        footer={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => setChartOpen(false)}>
              {t('Close')}
            </Button>
            <Button loading={busy} disabled={!chartForm.patientId.trim() || !chartForm.mrNumber.trim()} onClick={() => void createChart()}>
              {t('Save chart')}
            </Button>
          </div>
        }
      >
        <Stack gap={10}>
          <Input label={t('Patient ID')} value={chartForm.patientId} onChange={(e) => setChartForm({ ...chartForm, patientId: e.target.value })} placeholder="Patient UUID" />
          <Input label={t('MR number')} value={chartForm.mrNumber} onChange={(e) => setChartForm({ ...chartForm, mrNumber: e.target.value })} placeholder="MR-2026-0001" />
          <Input label={t('Location')} value={chartForm.location} onChange={(e) => setChartForm({ ...chartForm, location: e.target.value })} placeholder="MRD rack / room" />
          <Input label={t('Notes')} value={chartForm.notes} onChange={(e) => setChartForm({ ...chartForm, notes: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={releaseOpen}
        onClose={() => setReleaseOpen(false)}
        title={t('New record release request')}
        footer={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => setReleaseOpen(false)}>
              {t('Close')}
            </Button>
            <Button loading={busy} disabled={!releaseForm.patientId.trim() || !releaseForm.requesterName.trim()} onClick={() => void createRelease()}>
              {t('Save release request')}
            </Button>
          </div>
        }
      >
        <Stack gap={10}>
          <Input label={t('Patient ID')} value={releaseForm.patientId} onChange={(e) => setReleaseForm({ ...releaseForm, patientId: e.target.value })} placeholder="Patient UUID" />
          <Input label={t('Requester name')} value={releaseForm.requesterName} onChange={(e) => setReleaseForm({ ...releaseForm, requesterName: e.target.value })} />
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
            <Input label={t('Requester relation')} value={releaseForm.requesterRelation} onChange={(e) => setReleaseForm({ ...releaseForm, requesterRelation: e.target.value })} placeholder="Self / spouse / court" />
            <Input label={t('Copies')} type="number" value={releaseForm.copies} onChange={(e) => setReleaseForm({ ...releaseForm, copies: e.target.value })} />
            <Input label={t('Fee (INR)')} type="number" step="0.01" value={releaseForm.feeInr} onChange={(e) => setReleaseForm({ ...releaseForm, feeInr: e.target.value })} />
          </div>
          <Input label={t('Purpose')} value={releaseForm.purpose} onChange={(e) => setReleaseForm({ ...releaseForm, purpose: e.target.value })} />
          <Input label={t('Notes')} value={releaseForm.notes} onChange={(e) => setReleaseForm({ ...releaseForm, notes: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={certOpen}
        onClose={() => setCertOpen(false)}
        title={t('New medical certificate')}
        footer={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => setCertOpen(false)}>
              {t('Close')}
            </Button>
            <Button loading={busy} disabled={!certForm.patientId.trim()} onClick={() => void createCertificate()}>
              {t('Save certificate')}
            </Button>
          </div>
        }
      >
        <Stack gap={10}>
          <Input label={t('Patient ID')} value={certForm.patientId} onChange={(e) => setCertForm({ ...certForm, patientId: e.target.value })} placeholder="Patient UUID" />
          <Select label={t('Certificate type')} value={certForm.certificateType} onChange={(e) => setCertForm({ ...certForm, certificateType: e.target.value })}>
            <option value="FITNESS">Fitness</option>
            <option value="SICK_LEAVE">Sick leave</option>
            <option value="DISABILITY">Disability</option>
            <option value="BIRTH">Birth</option>
            <option value="DEATH">Death</option>
            <option value="MEDICAL">Medical</option>
          </Select>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
            <Input label={t('Valid from')} type="date" value={certForm.validFrom} onChange={(e) => setCertForm({ ...certForm, validFrom: e.target.value })} />
            <Input label={t('Valid to')} type="date" value={certForm.validTo} onChange={(e) => setCertForm({ ...certForm, validTo: e.target.value })} />
          </div>
          <Input label={t('Content')} value={certForm.content} onChange={(e) => setCertForm({ ...certForm, content: e.target.value })} />
          <Input label={t('Notes')} value={certForm.notes} onChange={(e) => setCertForm({ ...certForm, notes: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={courtOpen}
        onClose={() => setCourtOpen(false)}
        title={t('New court summons')}
        footer={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => setCourtOpen(false)}>
              {t('Close')}
            </Button>
            <Button
              loading={busy}
              disabled={!courtForm.patientId.trim() || !courtForm.caseNumber.trim() || !courtForm.courtName.trim()}
              onClick={() => void createCourtSummons()}
            >
              {t('Save summons')}
            </Button>
          </div>
        }
      >
        <Stack gap={10}>
          <Input label={t('Patient ID')} value={courtForm.patientId} onChange={(e) => setCourtForm({ ...courtForm, patientId: e.target.value })} placeholder="Patient UUID" />
          <Input label={t('Case number')} value={courtForm.caseNumber} onChange={(e) => setCourtForm({ ...courtForm, caseNumber: e.target.value })} />
          <Input label={t('Court name')} value={courtForm.courtName} onChange={(e) => setCourtForm({ ...courtForm, courtName: e.target.value })} />
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
            <Input label={t('Received date')} type="date" value={courtForm.receivedDate} onChange={(e) => setCourtForm({ ...courtForm, receivedDate: e.target.value })} />
            <Input label={t('Due date')} type="date" value={courtForm.dueDate} onChange={(e) => setCourtForm({ ...courtForm, dueDate: e.target.value })} />
          </div>
          <Input label={t('Notes')} value={courtForm.notes} onChange={(e) => setCourtForm({ ...courtForm, notes: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={consentOpen}
        onClose={() => setConsentOpen(false)}
        title={t('New consent record')}
        footer={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => setConsentOpen(false)}>
              {t('Close')}
            </Button>
            <Button loading={busy} disabled={!consentForm.patientId.trim()} onClick={() => void createConsent()}>
              {t('Save consent')}
            </Button>
          </div>
        }
      >
        <Stack gap={10}>
          <Input label={t('Patient ID')} value={consentForm.patientId} onChange={(e) => setConsentForm({ ...consentForm, patientId: e.target.value })} placeholder="Patient UUID" />
          <Select label={t('Consent type')} value={consentForm.consentType} onChange={(e) => setConsentForm({ ...consentForm, consentType: e.target.value })}>
            <option value="GENERAL">General</option>
            <option value="PROCEDURE">Procedure</option>
            <option value="ANESTHESIA">Anesthesia</option>
            <option value="BLOOD_TRANSFUSION">Blood transfusion</option>
            <option value="TELEMEDICINE">Telemedicine</option>
            <option value="DPDP">DPDP</option>
          </Select>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
            <Input label={t('Language code')} value={consentForm.languageCode} onChange={(e) => setConsentForm({ ...consentForm, languageCode: e.target.value })} placeholder="en / hi / ta" />
            <Input label={t('Expires at')} type="datetime-local" value={consentForm.expiresAt} onChange={(e) => setConsentForm({ ...consentForm, expiresAt: e.target.value })} />
          </div>
          <Input label={t('Notes')} value={consentForm.notes} onChange={(e) => setConsentForm({ ...consentForm, notes: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={signRow !== null}
        onClose={() => setSignRow(null)}
        title={t('Sign consent')}
        footer={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => setSignRow(null)}>
              {t('Close')}
            </Button>
            <Button loading={busy} onClick={() => void signConsent()}>
              {t('Confirm signature')}
            </Button>
          </div>
        }
      >
        <Stack gap={10}>
          <Input label={t('Consented by')} value={signForm.consentedBy} onChange={(e) => setSignForm({ ...signForm, consentedBy: e.target.value })} placeholder="Patient / surrogate name" />
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
            <Input label={t('Witness name')} value={signForm.witnessName} onChange={(e) => setSignForm({ ...signForm, witnessName: e.target.value })} />
            <Input label={t('Surrogate relation')} value={signForm.surrogateRelation} onChange={(e) => setSignForm({ ...signForm, surrogateRelation: e.target.value })} placeholder="Parent / spouse" />
          </div>
          <Select label={t('Evidence type')} value={signForm.evidenceType} onChange={(e) => setSignForm({ ...signForm, evidenceType: e.target.value })}>
            <option value="SIGNATURE">Signature</option>
            <option value="OTP">OTP</option>
            <option value="AUDIO_VIDEO">Audio / video</option>
          </Select>
          <Input label={t('Evidence reference')} value={signForm.evidenceReference} onChange={(e) => setSignForm({ ...signForm, evidenceReference: e.target.value })} placeholder="Document / OTP / recording reference" />
        </Stack>
      </Modal>
    </div>
  );
}
