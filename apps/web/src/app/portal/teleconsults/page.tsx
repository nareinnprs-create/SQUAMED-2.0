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
import { humanizeStatus } from '../portal-display';

interface Consult {
  id: string;
  scheduledAt: string;
  consultType: string;
  mode: string;
  status: string;
  meetingRef: string | null;
}
interface RequestRow {
  id: string;
  preferredAt: string | null;
  mode: string;
  reason: string;
  status: string;
  createdAt: string | null;
}

export default function PortalTeleconsults() {
  const { t } = useI18n();
  const { apiFetch, isReady } = useApi();
  const [consults, setConsults] = useState<Consult[]>([]);
  const [requests, setRequests] = useState<RequestRow[]>([]);
  const [form, setForm] = useState({ reason: '', mode: 'VIDEO', preferredAt: '' });
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    try {
      setLoading(true);
      const data = await apiFetch<{ consults: Consult[]; requests: RequestRow[] }>('/portal/teleconsults');
      setConsults(data?.consults ?? []);
      setRequests(data?.requests ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not load teleconsults'));
    } finally {
      setLoading(false);
    }
  }, [apiFetch, t]);

  useEffect(() => {
    if (isReady) void load();
  }, [isReady, load]);

  async function request() {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/portal/teleconsults', {
        method: 'POST',
        body: JSON.stringify({
          reason: form.reason,
          mode: form.mode,
          preferredAt: form.preferredAt ? new Date(form.preferredAt).toISOString() : null,
        }),
      });
      setForm({ reason: '', mode: 'VIDEO', preferredAt: '' });
      setNotice(t('Teleconsult requested. The hospital will confirm a time.'));
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not request a teleconsult'));
    } finally {
      setBusy(false);
    }
  }

  return (
    <div style={{ display: 'grid', gap: 18 }}>
      <PageHeader title={t('Teleconsult')} description={t('Video, audio or chat consultations from home.')} />
      {error && <StatusIndicator tone="critical" label={error} />}
      {notice && <StatusIndicator tone="success" label={notice} />}
      {loading && <StatusIndicator tone="information" label={t('Loading...')} />}

      <ContentPanel bordered>
        <h2 style={{ margin: '0 0 12px', fontSize: 17 }}>{t('Your consultations')}</h2>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>{t('When')}</TableHead>
              <TableHead>{t('Type')}</TableHead>
              <TableHead>{t('Mode')}</TableHead>
              <TableHead>{t('Status')}</TableHead>
              <TableHead>{t('Meeting reference')}</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {!loading && consults.length === 0 && (
              <TableRow>
                <TableCell colSpan={5}>{t('No teleconsults scheduled yet.')}</TableCell>
              </TableRow>
            )}
            {consults.map((row) => (
              <TableRow key={row.id}>
                <TableCell>{new Date(row.scheduledAt).toLocaleString()}</TableCell>
                <TableCell>{t(humanizeStatus(row.consultType))}</TableCell>
                <TableCell>{t(humanizeStatus(row.mode))}</TableCell>
                <TableCell>
                  <Badge variant={row.status === 'COMPLETED' ? 'success' : row.status === 'CANCELLED' ? 'critical' : 'information'}>
                    {t(humanizeStatus(row.status))}
                  </Badge>
                </TableCell>
                <TableCell>{row.meetingRef || '-'}</TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>

      <ContentPanel bordered>
        <h2 style={{ margin: '0 0 12px', fontSize: 17 }}>{t('Request a teleconsult')}</h2>
        <div style={{ display: 'grid', gap: 12 }}>
          <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
            {t('Reason')}
            <Textarea
              aria-label={t('Reason for teleconsult')}
              rows={3}
              value={form.reason}
              onChange={(e) => setForm({ ...form, reason: e.target.value })}
            />
          </label>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 12 }}>
            <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
              {t('Mode')}
              <Select aria-label={t('Mode')} value={form.mode} onChange={(e) => setForm({ ...form, mode: e.target.value })}>
                <option value="VIDEO">{t('Video')}</option>
                <option value="AUDIO">{t('Audio')}</option>
                <option value="CHAT">{t('Chat')}</option>
              </Select>
            </label>
            <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
              {t('Preferred time')}
              <Input
                aria-label={t('Preferred time')}
                type="datetime-local"
                value={form.preferredAt}
                onChange={(e) => setForm({ ...form, preferredAt: e.target.value })}
              />
            </label>
          </div>
          <div>
            <Button disabled={busy || !form.reason.trim()} onClick={() => void request()}>
              {busy ? t('Sending.') : t('Request teleconsult')}
            </Button>
          </div>
        </div>
      </ContentPanel>

      <ContentPanel bordered>
        <h2 style={{ margin: '0 0 12px', fontSize: 17 }}>{t('Your requests')}</h2>
        {!loading && requests.length === 0 && <p style={{ margin: 0, color: 'var(--sq-fg-muted)' }}>{t('No requests yet.')}</p>}
        <div style={{ display: 'grid', gap: 10 }}>
          {requests.map((row) => (
            <div key={row.id} style={{ borderTop: '1px solid var(--sq-border)', paddingTop: 10 }}>
              <div style={{ fontWeight: 600 }}>{row.reason}</div>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)', marginTop: 4 }}>
                {t(humanizeStatus(row.mode))} · {t(humanizeStatus(row.status))}
                {row.preferredAt ? ` · ${new Date(row.preferredAt).toLocaleString()}` : ''}
              </div>
            </div>
          ))}
        </div>
      </ContentPanel>
    </div>
  );
}
