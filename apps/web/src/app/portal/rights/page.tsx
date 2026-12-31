'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  PageHeader,
  Select,
  StatusIndicator,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
  Textarea,
  useI18n,
} from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { Can } from '@/components/can';
import { PrintDocument, type PrintDocumentData } from '@/components/print';
import { humanizeStatus } from '../portal-display';

interface Grievance {
  id: string;
  grievanceNumber: string;
  category: string;
  subject: string;
  description: string | null;
  severity: string;
  status: string;
  slaHours: number;
  slaDueAt: string | null;
  overdue: boolean;
  escalationReason: string | null;
  resolution: string | null;
  createdAt: string | null;
}
interface MedicalRecordsRequest {
  id: string;
  requestNumber: string;
  recordsRequested: string;
  deliveryMode: string;
  pageCount: number;
  feeInr: number;
  paymentStatus: string;
  paymentReference: string | null;
  status: string;
  dueAt: string | null;
  rejectionReason: string | null;
  notes: string | null;
  createdAt: string | null;
}
interface DpdpRequest {
  id: string;
  requestType: string;
  details: string;
  status: string;
  response: string | null;
  dueAt: string | null;
  overdue: boolean;
  createdAt: string | null;
}
interface A11yCriterion {
  criterion: string;
  level: string;
  title: string;
  status: string;
  notes: string | null;
}
interface A11yPage {
  route: string;
  surface: string;
  status: string;
  notes: string | null;
}

function formatDate(value: string | null | undefined): string {
  if (!value) return '-';
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString();
}

export default function PortalRights() {
  const { t, locale } = useI18n();
  const { apiFetch, isReady } = useApi();
  const [charter, setCharter] = useState<PrintDocumentData | null>(null);
  const [grievances, setGrievances] = useState<Grievance[]>([]);
  const [records, setRecords] = useState<MedicalRecordsRequest[]>([]);
  const [dpdp, setDpdp] = useState<DpdpRequest[]>([]);
  const [criteria, setCriteria] = useState<A11yCriterion[]>([]);
  const [pages, setPages] = useState<A11yPage[]>([]);
  const [grievanceForm, setGrievanceForm] = useState({ category: 'general', severity: 'NORMAL', subject: '', description: '' });
  const [recordsForm, setRecordsForm] = useState({ recordsRequested: '', purpose: '', deliveryMode: 'PICKUP', pageCount: '1', notes: '' });
  const [dpdpForm, setDpdpForm] = useState({ requestType: 'ACCESS', details: '' });
  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    try {
      setLoading(true);
      const [charterDoc, grievanceRows, recordRows, dpdpRows, criteriaRows, pageRows] = await Promise.all([
        apiFetch<PrintDocumentData>(`/portal/rights-charter?lang=${encodeURIComponent(locale)}`).catch(() => null),
        apiFetch<Grievance[]>('/portal/grievances').catch(() => []),
        apiFetch<MedicalRecordsRequest[]>('/portal/medical-records-requests').catch(() => []),
        apiFetch<DpdpRequest[]>('/portal/dpdp-requests').catch(() => []),
        apiFetch<A11yCriterion[]>('/portal/accessibility').catch(() => []),
        apiFetch<A11yPage[]>('/portal/accessibility/pages').catch(() => []),
      ]);
      setCharter(charterDoc);
      setGrievances(Array.isArray(grievanceRows) ? grievanceRows : []);
      setRecords(Array.isArray(recordRows) ? recordRows : []);
      setDpdp(Array.isArray(dpdpRows) ? dpdpRows : []);
      setCriteria(Array.isArray(criteriaRows) ? criteriaRows : []);
      setPages(Array.isArray(pageRows) ? pageRows : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not load rights and requests'));
    } finally {
      setLoading(false);
    }
  }, [apiFetch, locale, t]);

  useEffect(() => {
    if (isReady) void load();
  }, [isReady, load]);

  async function submitGrievance() {
    setBusy('grievance');
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/portal/grievances', {
        method: 'POST',
        body: JSON.stringify({
          category: grievanceForm.category,
          severity: grievanceForm.severity,
          subject: grievanceForm.subject,
          description: grievanceForm.description || null,
        }),
      });
      setGrievanceForm({ category: 'general', severity: 'NORMAL', subject: '', description: '' });
      setNotice(t('Grievance submitted with an SLA due time.'));
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not submit grievance'));
    } finally {
      setBusy(null);
    }
  }

  async function submitRecords() {
    setBusy('records');
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/portal/medical-records-requests', {
        method: 'POST',
        body: JSON.stringify({
          recordsRequested: recordsForm.recordsRequested,
          purpose: recordsForm.purpose || null,
          deliveryMode: recordsForm.deliveryMode,
          pageCount: Number(recordsForm.pageCount) || 1,
          notes: recordsForm.notes || null,
        }),
      });
      setRecordsForm({ recordsRequested: '', purpose: '', deliveryMode: 'PICKUP', pageCount: '1', notes: '' });
      setNotice(t('Medical records request submitted. Pay the fee to start processing.'));
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not submit medical records request'));
    } finally {
      setBusy(null);
    }
  }

  async function payRecords(id: string) {
    setBusy(`pay-${id}`);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(`/portal/medical-records-requests/${id}/pay`, { method: 'POST', body: '{}' });
      setNotice(t('Medical records fee paid. The hospital will prepare your records.'));
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not pay medical records fee'));
    } finally {
      setBusy(null);
    }
  }

  async function submitDpdp() {
    setBusy('dpdp');
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/portal/dpdp-requests', {
        method: 'POST',
        body: JSON.stringify(dpdpForm),
      });
      setDpdpForm({ requestType: 'ACCESS', details: '' });
      setNotice(t('Privacy request submitted under the DPDP Act, 2023.'));
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not submit privacy request'));
    } finally {
      setBusy(null);
    }
  }

  return (
    <div style={{ display: 'grid', gap: 18 }}>
      <PageHeader
        title={t('Rights & requests')}
        description={t('Patient rights charter, grievance SLA tracking, medical records requests with fees, DPDP privacy rights and accessibility audit.')}
      />
      {error && <StatusIndicator tone="critical" label={error} />}
      {notice && <StatusIndicator tone="success" label={notice} />}
      {loading && <StatusIndicator tone="information" label={t('Loading...')} />}

      {charter ? <PrintDocument doc={charter} /> : null}

      <ContentPanel bordered>
        <h2 style={{ margin: '0 0 12px', fontSize: 17 }}>{t('Grievance / feedback')}</h2>
        <Can anyOf="portal:update:self">
          <div style={{ display: 'grid', gap: 12, marginBottom: 16 }}>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 12 }}>
              <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
                {t('Category')}
                <Select aria-label={t('Category')} value={grievanceForm.category} onChange={(e) => setGrievanceForm({ ...grievanceForm, category: e.target.value })}>
                  <option value="general">{t('General')}</option>
                  <option value="billing">{t('Billing')}</option>
                  <option value="staff_behaviour">{t('Staff behaviour')}</option>
                  <option value="waiting_time">{t('Waiting time')}</option>
                  <option value="cleanliness">{t('Cleanliness')}</option>
                  <option value="clinical_care">{t('Clinical care')}</option>
                  <option value="privacy">{t('Privacy')}</option>
                </Select>
              </label>
              <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
                {t('Priority')}
                <Select aria-label={t('Priority')} value={grievanceForm.severity} onChange={(e) => setGrievanceForm({ ...grievanceForm, severity: e.target.value })}>
                  <option value="LOW">{t('Low')}</option>
                  <option value="NORMAL">{t('Normal')}</option>
                  <option value="HIGH">{t('High')}</option>
                  <option value="CRITICAL">{t('Critical')}</option>
                </Select>
              </label>
              <div style={{ gridColumn: '1 / -1' }}>
                <Input label={t('Subject')} value={grievanceForm.subject} onChange={(e) => setGrievanceForm({ ...grievanceForm, subject: e.target.value })} />
              </div>
            </div>
            <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
              {t('Details')}
              <Textarea aria-label={t('Details')} rows={3} value={grievanceForm.description} onChange={(e) => setGrievanceForm({ ...grievanceForm, description: e.target.value })} />
            </label>
            <div>
              <Button loading={busy === 'grievance'} disabled={!grievanceForm.subject.trim()} onClick={() => void submitGrievance()}>
                {t('Submit grievance')}
              </Button>
            </div>
          </div>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>{t('Number')}</TableHead>
              <TableHead>{t('Subject')}</TableHead>
              <TableHead>{t('Priority')}</TableHead>
              <TableHead>{t('Status')}</TableHead>
              <TableHead>{t('SLA due')}</TableHead>
              <TableHead>{t('Resolution')}</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {!loading && grievances.length === 0 && (
              <TableRow>
                <TableCell colSpan={6}>{t('No grievances submitted.')}</TableCell>
              </TableRow>
            )}
            {grievances.map((row) => (
              <TableRow key={row.id}>
                <TableCell>{row.grievanceNumber}</TableCell>
                <TableCell>{row.subject}</TableCell>
                <TableCell>{t(humanizeStatus(row.severity))}</TableCell>
                <TableCell>
                  <Badge variant={row.status === 'RESOLVED' ? 'success' : row.overdue || row.status === 'ESCALATED' ? 'critical' : 'warning'}>
                    {row.overdue
                      ? `${t(humanizeStatus(row.status))} (${t('SLA breached')})`
                      : t(humanizeStatus(row.status))}
                  </Badge>
                </TableCell>
                <TableCell>{formatDate(row.slaDueAt)}</TableCell>
                <TableCell>{row.resolution ?? row.escalationReason ?? '-'}</TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>

      <ContentPanel bordered>
        <h2 style={{ margin: '0 0 12px', fontSize: 17 }}>{t('Medical records request')}</h2>
        <p style={{ margin: '0 0 12px', fontSize: 13, color: 'var(--sq-fg-muted)' }}>
          {t('Fee: base INR 200 + INR 10 per page, plus INR 100 for courier delivery.')}
        </p>
        <Can anyOf="portal:update:self">
          <div style={{ display: 'grid', gap: 12, marginBottom: 16 }}>
            <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
              {t('Records requested')}
              <Textarea
                aria-label={t('Records requested')}
                rows={3}
                value={recordsForm.recordsRequested}
                placeholder={t('For example: discharge summary, lab reports, imaging reports for admission date')}
                onChange={(e) => setRecordsForm({ ...recordsForm, recordsRequested: e.target.value })}
              />
            </label>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 12 }}>
              <Input label={t('Purpose')} value={recordsForm.purpose} onChange={(e) => setRecordsForm({ ...recordsForm, purpose: e.target.value })} />
              <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
                {t('Delivery mode')}
                <Select aria-label={t('Delivery mode')} value={recordsForm.deliveryMode} onChange={(e) => setRecordsForm({ ...recordsForm, deliveryMode: e.target.value })}>
                  <option value="PICKUP">{t('Pickup at hospital')}</option>
                  <option value="EMAIL">{t('Email')}</option>
                  <option value="COURIER">{t('Courier')}</option>
                </Select>
              </label>
              <Input
                label={t('Pages (approximate)')}
                type="number"
                min={1}
                max={500}
                value={recordsForm.pageCount}
                onChange={(e) => setRecordsForm({ ...recordsForm, pageCount: e.target.value })}
              />
            </div>
            <Input label={t('Notes')} value={recordsForm.notes} onChange={(e) => setRecordsForm({ ...recordsForm, notes: e.target.value })} />
            <div>
              <Button loading={busy === 'records'} disabled={!recordsForm.recordsRequested.trim()} onClick={() => void submitRecords()}>
                {t('Request medical records')}
              </Button>
            </div>
          </div>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>{t('Request')}</TableHead>
              <TableHead>{t('Records')}</TableHead>
              <TableHead>{t('Fee')}</TableHead>
              <TableHead>{t('Payment')}</TableHead>
              <TableHead>{t('Status')}</TableHead>
              <TableHead>{t('Due')}</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {!loading && records.length === 0 && (
              <TableRow>
                <TableCell colSpan={7}>{t('No medical records requests yet.')}</TableCell>
              </TableRow>
            )}
            {records.map((row) => (
              <TableRow key={row.id}>
                <TableCell>{row.requestNumber}</TableCell>
                <TableCell>{row.recordsRequested}</TableCell>
                <TableCell>INR {Number(row.feeInr).toFixed(2)}</TableCell>
                <TableCell>
                  <Badge variant={row.paymentStatus === 'PAID' || row.paymentStatus === 'WAIVED' ? 'success' : 'warning'}>
                    {t(humanizeStatus(row.paymentStatus))}
                  </Badge>
                </TableCell>
                <TableCell>{t(humanizeStatus(row.status))}</TableCell>
                <TableCell>{formatDate(row.dueAt)}</TableCell>
                <TableCell>
                  {row.paymentStatus === 'PENDING' && row.status !== 'REJECTED' && (
                    <Can anyOf="portal:pay:self">
                      <Button size="sm" loading={busy === `pay-${row.id}`} onClick={() => void payRecords(row.id)}>
                        {t('Pay fee')}
                      </Button>
                    </Can>
                  )}
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>

      <ContentPanel bordered>
        <h2 style={{ margin: '0 0 12px', fontSize: 17 }}>{t('DPDP privacy rights')}</h2>
        <p style={{ margin: '0 0 12px', fontSize: 13, color: 'var(--sq-fg-muted)' }}>
          {t('Requests under the Digital Personal Data Protection Act, 2023 receive a response within 30 days.')}
        </p>
        <Can anyOf="portal:update:self">
          <div style={{ display: 'grid', gap: 12, marginBottom: 16 }}>
            <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
              {t('Request type')}
              <Select aria-label={t('Request type')} value={dpdpForm.requestType} onChange={(e) => setDpdpForm({ ...dpdpForm, requestType: e.target.value })}>
                <option value="ACCESS">{t('Access my data')}</option>
                <option value="CORRECTION">{t('Correct my data')}</option>
                <option value="ERASURE">{t('Erase my data')}</option>
                <option value="NOMINATION">{t('Nominate a representative')}</option>
                <option value="CONSENT_WITHDRAWAL">{t('Withdraw consent')}</option>
                <option value="GRIEVANCE">{t('Privacy grievance')}</option>
              </Select>
            </label>
            <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
              {t('Details')}
              <Textarea aria-label={t('Details')} rows={3} value={dpdpForm.details} onChange={(e) => setDpdpForm({ ...dpdpForm, details: e.target.value })} />
            </label>
            <div>
              <Button loading={busy === 'dpdp'} disabled={!dpdpForm.details.trim()} onClick={() => void submitDpdp()}>
                {t('Submit privacy request')}
              </Button>
            </div>
          </div>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>{t('Request type')}</TableHead>
              <TableHead>{t('Details')}</TableHead>
              <TableHead>{t('Status')}</TableHead>
              <TableHead>{t('Response')}</TableHead>
              <TableHead>{t('Due')}</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {!loading && dpdp.length === 0 && (
              <TableRow>
                <TableCell colSpan={5}>{t('No privacy requests yet.')}</TableCell>
              </TableRow>
            )}
            {dpdp.map((row) => (
              <TableRow key={row.id}>
                <TableCell>{t(humanizeStatus(row.requestType))}</TableCell>
                <TableCell>{row.details}</TableCell>
                <TableCell>
                  <Badge variant={row.status === 'COMPLETED' ? 'success' : row.overdue ? 'critical' : 'warning'}>
                    {t(humanizeStatus(row.status))}
                  </Badge>
                </TableCell>
                <TableCell>{row.response ?? '-'}</TableCell>
                <TableCell>{formatDate(row.dueAt)}</TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>

      <ContentPanel bordered>
        <h2 style={{ margin: '0 0 8px', fontSize: 17 }}>{t('Accessibility statement')}</h2>
        <p style={{ margin: '0 0 12px', fontSize: 13, color: 'var(--sq-fg-muted)' }}>
          {t('This portal targets WCAG 2.2 AA. The audit metadata below is served by the hospital system.')}
        </p>
        {pages.length > 0 && (
          <div style={{ display: 'grid', gap: 6, marginBottom: 14 }}>
            {pages.map((page) => (
              <div key={page.route} style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'center', fontSize: 13 }}>
                <Badge variant={page.status === 'PASSED' ? 'success' : 'warning'}>{t(humanizeStatus(page.status))}</Badge>
                <code>{page.route}</code>
                <span style={{ color: 'var(--sq-fg-muted)' }}>{page.surface}</span>
                {page.notes ? <span>{page.notes}</span> : null}
              </div>
            ))}
          </div>
        )}
        {criteria.length > 0 && (
          <details>
            <summary style={{ cursor: 'pointer', fontSize: 14 }}>{t('WCAG 2.2 criteria checked')}</summary>
            <div style={{ display: 'grid', gap: 6, marginTop: 10 }}>
              {criteria.map((row) => (
                <div key={row.criterion} style={{ fontSize: 13 }}>
                  <strong>{row.criterion}</strong> ({row.level}) - {row.title}{' '}
                  <Badge variant={row.status === 'IMPLEMENTED' ? 'success' : 'warning'}>{t(humanizeStatus(row.status))}</Badge>
                </div>
              ))}
            </div>
          </details>
        )}
      </ContentPanel>
    </div>
  );
}
