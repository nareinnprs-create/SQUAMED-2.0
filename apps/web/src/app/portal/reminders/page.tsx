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
  useI18n,
} from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { humanizeStatus } from '../portal-display';

interface Reminder {
  id: string;
  title: string;
  remindAt: string;
  channel: string;
  category: string;
  status: string;
}

export default function PortalReminders() {
  const { t } = useI18n();
  const { apiFetch, isReady } = useApi();
  const [rows, setRows] = useState<Reminder[]>([]);
  const [form, setForm] = useState({ title: '', remindAt: '', channel: 'in_app', category: 'medication' });
  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    try {
      setLoading(true);
      setRows((await apiFetch<Reminder[]>('/portal/reminders')) ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not load reminders'));
    } finally {
      setLoading(false);
    }
  }, [apiFetch, t]);

  useEffect(() => {
    if (isReady) void load();
  }, [isReady, load]);

  async function create() {
    setBusy('create');
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/portal/reminders', {
        method: 'POST',
        body: JSON.stringify({
          title: form.title,
          remindAt: new Date(form.remindAt).toISOString(),
          channel: form.channel,
          category: form.category,
        }),
      });
      setForm({ title: '', remindAt: '', channel: 'in_app', category: 'medication' });
      setNotice(t('Reminder saved.'));
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not save reminder'));
    } finally {
      setBusy(null);
    }
  }

  async function dismiss(id: string) {
    setBusy(id);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(`/portal/reminders/${id}/dismiss`, { method: 'POST', body: '{}' });
      setNotice(t('Reminder dismissed.'));
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not dismiss reminder'));
    } finally {
      setBusy(null);
    }
  }

  return (
    <div style={{ display: 'grid', gap: 18 }}>
      <PageHeader title={t('Reminders')} description={t('Medication, appointment and test reminders.')} />
      {error && <StatusIndicator tone="critical" label={error} />}
      {notice && <StatusIndicator tone="success" label={notice} />}
      {loading && <StatusIndicator tone="information" label={t('Loading...')} />}

      <ContentPanel bordered>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>{t('Reminder')}</TableHead>
              <TableHead>{t('When')}</TableHead>
              <TableHead>{t('Channel')}</TableHead>
              <TableHead>{t('Category')}</TableHead>
              <TableHead>{t('Status')}</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {!loading && rows.length === 0 && (
              <TableRow>
                <TableCell colSpan={6}>{t('No reminders yet.')}</TableCell>
              </TableRow>
            )}
            {rows.map((row) => (
              <TableRow key={row.id}>
                <TableCell>{row.title}</TableCell>
                <TableCell>{new Date(row.remindAt).toLocaleString()}</TableCell>
                <TableCell>{t(humanizeStatus(row.channel))}</TableCell>
                <TableCell>{t(humanizeStatus(row.category))}</TableCell>
                <TableCell>
                  <Badge variant={row.status === 'DISMISSED' ? 'neutral' : row.status === 'DONE' ? 'success' : 'information'}>
                    {t(humanizeStatus(row.status))}
                  </Badge>
                </TableCell>
                <TableCell>
                  {row.status === 'SCHEDULED' && (
                    <Button size="sm" variant="outline" disabled={busy === row.id} onClick={() => void dismiss(row.id)}>
                      {t('Dismiss')}
                    </Button>
                  )}
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>

      <ContentPanel bordered>
        <h2 style={{ margin: '0 0 12px', fontSize: 17 }}>{t('Add a reminder')}</h2>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 12 }}>
          <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
            {t('Title')}
            <Input aria-label={t('Reminder title')} value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} />
          </label>
          <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
            {t('When')}
            <Input
              aria-label={t('Remind at')}
              type="datetime-local"
              value={form.remindAt}
              onChange={(e) => setForm({ ...form, remindAt: e.target.value })}
            />
          </label>
          <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
            {t('Channel')}
            <Select aria-label={t('Channel')} value={form.channel} onChange={(e) => setForm({ ...form, channel: e.target.value })}>
              <option value="in_app">{t('In app')}</option>
              <option value="sms">SMS</option>
              <option value="whatsapp">WhatsApp</option>
              <option value="email">{t('Email')}</option>
            </Select>
          </label>
          <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
            {t('Category')}
            <Select aria-label={t('Category')} value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })}>
              <option value="medication">{t('Medication')}</option>
              <option value="appointment">{t('Appointment')}</option>
              <option value="test">{t('Test')}</option>
              <option value="follow_up">{t('Follow-up')}</option>
            </Select>
          </label>
        </div>
        <div style={{ marginTop: 12 }}>
          <Button disabled={busy === 'create' || !form.title.trim() || !form.remindAt} onClick={() => void create()}>
            {busy === 'create' ? t('Saving.') : t('Save reminder')}
          </Button>
        </div>
      </ContentPanel>
    </div>
  );
}
