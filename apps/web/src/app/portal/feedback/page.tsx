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
  Textarea,
  useI18n,
} from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { humanizeStatus } from '../portal-display';

interface Loyalty {
  points: number;
  tier: string;
  ledger: Array<{ id: string; points: number; reason: string; createdAt: string | null }>;
}

export default function PortalFeedback() {
  const { t } = useI18n();
  const { apiFetch, isReady } = useApi();
  const [loyalty, setLoyalty] = useState<Loyalty | null>(null);
  const [form, setForm] = useState({ score: '9', category: 'overall', comment: '' });
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      setLoyalty(await apiFetch<Loyalty>('/portal/loyalty'));
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not load loyalty details'));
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
      const result = await apiFetch<{ pointsAwarded: number }>('/portal/feedback', {
        method: 'POST',
        body: JSON.stringify({ score: Number(form.score), category: form.category, comment: form.comment || null }),
      });
      setForm({ score: '9', category: 'overall', comment: '' });
      setNotice(`${t('Thank you for your feedback.')} +${result?.pointsAwarded ?? 0} ${t('points')}`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not submit feedback'));
    } finally {
      setBusy(false);
    }
  }

  return (
    <div style={{ display: 'grid', gap: 18 }}>
      <PageHeader title={t('Feedback')} description={t('Tell us about your visit and earn loyalty points.')} />
      {error && <StatusIndicator tone="critical" label={error} />}
      {notice && <StatusIndicator tone="success" label={notice} />}

      <ContentPanel bordered>
        <div style={{ display: 'flex', gap: 16, flexWrap: 'wrap', alignItems: 'center' }}>
          <div>
            <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{t('Loyalty points')}</div>
            <div style={{ fontSize: 24, fontWeight: 600 }}>{loyalty?.points ?? 0}</div>
          </div>
          <Badge variant="information">{t(humanizeStatus(loyalty?.tier ?? 'BRONZE'))}</Badge>
        </div>
        {(loyalty?.ledger?.length ?? 0) > 0 && (
          <div style={{ marginTop: 12, display: 'grid', gap: 6 }}>
            {loyalty!.ledger.map((entry) => (
              <div key={entry.id} style={{ fontSize: 13, display: 'flex', justifyContent: 'space-between', gap: 12 }}>
                <span>{entry.reason}</span>
                <span>
                  +{entry.points} · {entry.createdAt ? new Date(entry.createdAt).toLocaleDateString() : ''}
                </span>
              </div>
            ))}
          </div>
        )}
      </ContentPanel>

      <ContentPanel bordered>
        <h2 style={{ margin: '0 0 12px', fontSize: 17 }}>{t('Share your experience')}</h2>
        <div style={{ display: 'grid', gap: 12 }}>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 12 }}>
            <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
              {t('Score (0-10)')}
              <Input
                aria-label={t('Score (0-10)')}
                type="number"
                min={0}
                max={10}
                value={form.score}
                onChange={(e) => setForm({ ...form, score: e.target.value })}
              />
            </label>
            <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
              {t('Category')}
              <Select aria-label={t('Category')} value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })}>
                <option value="overall">{t('Overall')}</option>
                <option value="opd">{t('OPD')}</option>
                <option value="ipd">{t('Inpatient')}</option>
                <option value="diagnostics">{t('Diagnostics')}</option>
                <option value="pharmacy">{t('Pharmacy')}</option>
                <option value="billing">{t('Billing')}</option>
              </Select>
            </label>
          </div>
          <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
            {t('Comments')}
            <Textarea
              aria-label={t('Comments')}
              rows={3}
              value={form.comment}
              onChange={(e) => setForm({ ...form, comment: e.target.value })}
            />
          </label>
          <div>
            <Button disabled={busy} onClick={() => void submit()}>
              {busy ? t('Sending.') : t('Submit feedback')}
            </Button>
          </div>
        </div>
      </ContentPanel>
    </div>
  );
}
