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

interface Caregiver {
  id: string;
  name: string;
  relation: string;
  phone: string | null;
  email: string | null;
  accessLevel: string;
  status: string;
  inviteCode: string;
  acceptedAt: string | null;
}

export default function PortalCaregivers() {
  const { t } = useI18n();
  const { apiFetch, isReady } = useApi();
  const [rows, setRows] = useState<Caregiver[]>([]);
  const [form, setForm] = useState({ name: '', relation: '', phone: '', email: '', accessLevel: 'VIEW' });
  const [code, setCode] = useState('');
  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    try {
      setLoading(true);
      setRows((await apiFetch<Caregiver[]>('/portal/caregivers')) ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not load caregivers'));
    } finally {
      setLoading(false);
    }
  }, [apiFetch, t]);

  useEffect(() => {
    if (isReady) void load();
  }, [isReady, load]);

  async function invite() {
    setBusy('invite');
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/portal/caregivers', {
        method: 'POST',
        body: JSON.stringify({
          name: form.name,
          relation: form.relation,
          phone: form.phone || null,
          email: form.email || null,
          accessLevel: form.accessLevel,
        }),
      });
      setForm({ name: '', relation: '', phone: '', email: '', accessLevel: 'VIEW' });
      setNotice(t('Caregiver invited. Share the invite code with them.'));
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not invite caregiver'));
    } finally {
      setBusy(null);
    }
  }

  async function revoke(id: string) {
    setBusy(id);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(`/portal/caregivers/${id}/revoke`, { method: 'POST', body: '{}' });
      setNotice(t('Caregiver access revoked.'));
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not revoke access'));
    } finally {
      setBusy(null);
    }
  }

  async function accept() {
    setBusy('accept');
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/portal/caregivers/accept', { method: 'POST', body: JSON.stringify({ inviteCode: code }) });
      setCode('');
      setNotice(t('Invite accepted. This portal now opens the shared record.'));
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not accept the invite'));
    } finally {
      setBusy(null);
    }
  }

  return (
    <div style={{ display: 'grid', gap: 18 }}>
      <PageHeader title={t('Family & caregivers')} description={t('Invite a family member or caregiver to access your portal.')} />
      {error && <StatusIndicator tone="critical" label={error} />}
      {notice && <StatusIndicator tone="success" label={notice} />}
      {loading && <StatusIndicator tone="information" label={t('Loading...')} />}

      <ContentPanel bordered>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>{t('Name')}</TableHead>
              <TableHead>{t('Relation')}</TableHead>
              <TableHead>{t('Contact')}</TableHead>
              <TableHead>{t('Access')}</TableHead>
              <TableHead>{t('Status')}</TableHead>
              <TableHead>{t('Invite code')}</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {!loading && rows.length === 0 && (
              <TableRow>
                <TableCell colSpan={7}>{t('No caregivers added yet.')}</TableCell>
              </TableRow>
            )}
            {rows.map((row) => (
              <TableRow key={row.id}>
                <TableCell>{row.name}</TableCell>
                <TableCell>{t(humanizeStatus(row.relation))}</TableCell>
                <TableCell>{row.phone || row.email || '-'}</TableCell>
                <TableCell>{t(humanizeStatus(row.accessLevel))}</TableCell>
                <TableCell>
                  <Badge variant={row.status === 'ACTIVE' ? 'success' : row.status === 'REVOKED' ? 'critical' : 'warning'}>
                    {t(humanizeStatus(row.status))}
                  </Badge>
                </TableCell>
                <TableCell>{row.status === 'INVITED' ? <code>{row.inviteCode}</code> : '-'}</TableCell>
                <TableCell>
                  {row.status !== 'REVOKED' && (
                    <Button size="sm" variant="outline" disabled={busy === row.id} onClick={() => void revoke(row.id)}>
                      {t('Revoke')}
                    </Button>
                  )}
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>

      <ContentPanel bordered>
        <h2 style={{ margin: '0 0 12px', fontSize: 17 }}>{t('Invite a caregiver')}</h2>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 12 }}>
          <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
            {t('Name')}
            <Input aria-label={t('Caregiver name')} value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
          </label>
          <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
            {t('Relation')}
            <Input
              aria-label={t('Relation')}
              value={form.relation}
              placeholder={t('Spouse, child, parent')}
              onChange={(e) => setForm({ ...form, relation: e.target.value })}
            />
          </label>
          <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
            {t('Phone')}
            <Input aria-label={t('Phone')} value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
          </label>
          <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
            {t('Email')}
            <Input aria-label={t('Email')} value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
          </label>
          <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
            {t('Access')}
            <Select
              aria-label={t('Access level')}
              value={form.accessLevel}
              onChange={(e) => setForm({ ...form, accessLevel: e.target.value })}
            >
              <option value="VIEW">{t('View only')}</option>
              <option value="FULL">{t('Full access')}</option>
            </Select>
          </label>
        </div>
        <div style={{ marginTop: 12 }}>
          <Button disabled={busy === 'invite' || !form.name.trim() || !form.relation.trim()} onClick={() => void invite()}>
            {busy === 'invite' ? t('Sending.') : t('Send invite')}
          </Button>
        </div>
      </ContentPanel>

      <ContentPanel bordered>
        <h2 style={{ margin: '0 0 12px', fontSize: 17 }}>{t('Have an invite code?')}</h2>
        <p style={{ margin: '0 0 10px', fontSize: 13, color: 'var(--sq-fg-muted)' }}>
          {t('Accepting an invite links this sign-in to the shared patient record.')}
        </p>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
          <Input
            aria-label={t('Invite code')}
            placeholder={t('Invite code')}
            value={code}
            onChange={(e) => setCode(e.target.value.toUpperCase())}
            style={{ maxWidth: 220 }}
          />
          <Button variant="outline" disabled={busy === 'accept' || code.trim().length < 4} onClick={() => void accept()}>
            {t('Accept invite')}
          </Button>
        </div>
      </ContentPanel>
    </div>
  );
}
