'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  PageHeader,
  StatusIndicator,
  Textarea,
  useI18n,
} from '@squamed/ui';
import { useApi } from '@/lib/use-api';

interface IntlCase {
  id: string;
  country: string;
  language: string;
  interpreterNeeded: boolean;
  status: string;
  notes: string | null;
  createdAt: string | null;
}

export default function PortalInternational() {
  const { t } = useI18n();
  const { apiFetch, isReady } = useApi();
  const [rows, setRows] = useState<IntlCase[]>([]);
  const [form, setForm] = useState({ country: '', language: '', interpreterNeeded: false, notes: '' });
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      setRows((await apiFetch<IntlCase[]>('/portal/international-desk')) ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not load international desk cases'));
    }
  }, [apiFetch, t]);

  useEffect(() => {
    if (isReady) void load();
  }, [isReady, load]);

  async function submit() {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/portal/international-desk', {
        method: 'POST',
        body: JSON.stringify({
          country: form.country,
          language: form.language,
          interpreterNeeded: form.interpreterNeeded,
          notes: form.notes || null,
        }),
      });
      setForm({ country: '', language: '', interpreterNeeded: false, notes: '' });
      setNotice(t('International patient desk request submitted.'));
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not submit the request'));
    } finally {
      setBusy(false);
    }
  }

  return (
    <div style={{ display: 'grid', gap: 18 }}>
      <PageHeader
        title={t('International desk')}
        description={t('Coordinator support, language help and interpreter requests for international patients.')}
      />
      {error && <StatusIndicator tone="critical" label={error} />}
      {notice && <StatusIndicator tone="success" label={notice} />}

      <ContentPanel bordered>
        <h2 style={{ margin: '0 0 12px', fontSize: 17 }}>{t('Request coordinator support')}</h2>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 12 }}>
          <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
            {t('Country')}
            <Input aria-label={t('Country')} value={form.country} onChange={(e) => setForm({ ...form, country: e.target.value })} />
          </label>
          <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
            {t('Language')}
            <Input aria-label={t('Language')} value={form.language} onChange={(e) => setForm({ ...form, language: e.target.value })} />
          </label>
          <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 13, paddingTop: 22 }}>
            <input
              type="checkbox"
              checked={form.interpreterNeeded}
              onChange={(e) => setForm({ ...form, interpreterNeeded: e.target.checked })}
            />
            {t('Interpreter needed')}
          </label>
        </div>
        <label style={{ display: 'grid', gap: 4, fontSize: 13, marginTop: 12 }}>
          {t('Notes')}
          <Textarea aria-label={t('Notes')} rows={3} value={form.notes} onChange={(e) => setForm({ ...form, notes: e.target.value })} />
        </label>
        <div style={{ marginTop: 12 }}>
          <Button disabled={busy || !form.country.trim() || !form.language.trim()} onClick={() => void submit()}>
            {busy ? t('Sending.') : t('Submit request')}
          </Button>
        </div>
      </ContentPanel>

      <ContentPanel bordered>
        <h2 style={{ margin: '0 0 12px', fontSize: 17 }}>{t('Your requests')}</h2>
        {rows.length === 0 && <p style={{ margin: 0, color: 'var(--sq-fg-muted)' }}>{t('No requests yet.')}</p>}
        <div style={{ display: 'grid', gap: 10 }}>
          {rows.map((row) => (
            <div key={row.id} style={{ borderTop: '1px solid var(--sq-border)', paddingTop: 10 }}>
              <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
                <strong>
                  {row.country} · {row.language}
                </strong>
                <Badge variant={row.status === 'CLOSED' ? 'neutral' : 'information'}>{row.status}</Badge>
                {row.interpreterNeeded && <Badge variant="warning">{t('Interpreter')}</Badge>}
              </div>
              {row.notes && <p style={{ margin: '6px 0 0', fontSize: 13 }}>{row.notes}</p>}
            </div>
          ))}
        </div>
      </ContentPanel>
    </div>
  );
}
