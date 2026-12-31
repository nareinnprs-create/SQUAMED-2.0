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

interface ChannelOptIn {
  channel: string | null;
  optedIn: boolean | null;
}

interface Consent {
  id: string;
  patientId: string;
  purpose: string;
  status: string;
  scope: string | null;
  signedByName: string | null;
  signedAt: string | null;
  expiresAt: string | null;
  withdrawnAt: string | null;
  channelOptIns: ChannelOptIn[];
}

const CHANNELS = ['sms', 'whatsapp', 'email', 'push'];
const PURPOSES = ['communications', 'treatment', 'data_sharing'];

function formatDateTime(value: string | null | undefined): string {
  if (!value) return '-';
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString();
}

function statusVariant(status: string): 'success' | 'critical' | 'warning' | 'neutral' {
  if (status === 'granted') return 'success';
  if (status === 'withdrawn' || status === 'expired') return 'critical';
  if (status === 'pending') return 'warning';
  return 'neutral';
}

export default function PortalConsents() {
  const { t } = useI18n();
  const { apiFetch, isReady } = useApi();
  const [consents, setConsents] = useState<Consent[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState<string | null>(null);
  const [purpose, setPurpose] = useState('communications');
  const [scope, setScope] = useState('appointment and result notifications');
  const [signedByName, setSignedByName] = useState('');
  const [channels, setChannels] = useState<Record<string, boolean>>({
    sms: true,
    whatsapp: true,
    email: true,
    push: false,
  });

  const load = useCallback(async () => {
    try {
      setLoading(true);
      const rows = await apiFetch<Consent[]>('/portal/consents');
      setConsents(Array.isArray(rows) ? rows : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not load your consents'));
    } finally {
      setLoading(false);
    }
  }, [apiFetch, t]);

  useEffect(() => {
    if (isReady) void load();
  }, [isReady, load]);

  async function grantConsent() {
    setBusy('grant');
    setError(null);
    setNotice(null);
    try {
      await apiFetch<Consent>('/portal/consents', {
        method: 'POST',
        body: JSON.stringify({
          purpose,
          scope: scope.trim() || undefined,
          signedByName: signedByName.trim() || undefined,
          channelOptIns: CHANNELS.map((channel) => ({ channel, optedIn: Boolean(channels[channel]) })),
        }),
      });
      setNotice(t('Consent recorded.'));
      setSignedByName('');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not record your consent'));
    } finally {
      setBusy(null);
    }
  }

  async function withdraw(consent: Consent) {
    setBusy(consent.id);
    setError(null);
    setNotice(null);
    try {
      await apiFetch<Consent>(`/portal/consents/${consent.id}/withdraw`, {
        method: 'POST',
        body: JSON.stringify({ reason: 'Withdrawn by patient from portal' }),
      });
      setNotice(t('Consent withdrawn.'));
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not withdraw the consent'));
    } finally {
      setBusy(null);
    }
  }

  return (
    <div style={{ display: 'grid', gap: 18 }}>
      <PageHeader
        title={t('Consents')}
        description={t('What you have agreed to, and how your hospital may contact you.')}
      />
      {error && <StatusIndicator tone="critical" label={error} />}
      {notice && <StatusIndicator tone="success" label={notice} />}
      {loading && <StatusIndicator tone="information" label={t('Loading...')} />}

      <ContentPanel bordered>
        <h2 style={{ margin: '0 0 12px', fontSize: 17 }}>{t('Record a consent')}</h2>
        <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap', alignItems: 'flex-end' }}>
          <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
            {t('Purpose')}
            <Select aria-label={t('Purpose')} value={purpose} onChange={(e) => setPurpose(e.target.value)}>
              {PURPOSES.map((entry) => (
                <option key={entry} value={entry}>
                  {entry}
                </option>
              ))}
            </Select>
          </label>
          <div style={{ flex: 1, minWidth: 220 }}>
            <Input label={t('Scope')} value={scope} onChange={(e) => setScope(e.target.value)} />
          </div>
          <div style={{ width: 220 }}>
            <Input
              label={t('Signed by')}
              value={signedByName}
              onChange={(e) => setSignedByName(e.target.value)}
              placeholder={t('Your name')}
            />
          </div>
        </div>
        <div style={{ display: 'flex', gap: 14, flexWrap: 'wrap', marginTop: 12 }}>
          {CHANNELS.map((channel) => (
            <label key={channel} style={{ display: 'inline-flex', alignItems: 'center', gap: 6, fontSize: 13 }}>
              <input
                type="checkbox"
                checked={Boolean(channels[channel])}
                onChange={(e) => setChannels({ ...channels, [channel]: e.target.checked })}
              />
              {channel.toUpperCase()}
            </label>
          ))}
        </div>
        <div style={{ marginTop: 14 }}>
          <Button loading={busy === 'grant'} onClick={() => void grantConsent()}>
            {t('Record consent')}
          </Button>
        </div>
      </ContentPanel>

      <ContentPanel bordered>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>{t('Purpose')}</TableHead>
              <TableHead>{t('Status')}</TableHead>
              <TableHead>{t('Scope')}</TableHead>
              <TableHead>{t('Channels')}</TableHead>
              <TableHead>{t('Signed')}</TableHead>
              <TableHead>{t('Expires')}</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {!loading && consents.length === 0 && (
              <TableRow>
                <TableCell colSpan={7}>{t('No consents recorded yet.')}</TableCell>
              </TableRow>
            )}
            {consents.map((consent) => (
              <TableRow key={consent.id}>
                <TableCell>{t(humanizeStatus(consent.purpose))}</TableCell>
                <TableCell>
                  <Badge variant={statusVariant(consent.status)} size="sm">
                    {t(humanizeStatus(consent.status))}
                  </Badge>
                </TableCell>
                <TableCell>{consent.scope ?? '-'}</TableCell>
                <TableCell>
                  {consent.channelOptIns.filter((optIn) => optIn.optedIn).map((optIn) => optIn.channel).filter(Boolean).join(', ') || '-'}
                </TableCell>
                <TableCell>{formatDateTime(consent.signedAt)}</TableCell>
                <TableCell>{formatDateTime(consent.expiresAt)}</TableCell>
                <TableCell>
                  {consent.status === 'granted' && (
                    <Button size="sm" variant="outline" disabled={busy === consent.id} onClick={() => void withdraw(consent)}>
                      {t('Withdraw')}
                    </Button>
                  )}
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>
    </div>
  );
}
