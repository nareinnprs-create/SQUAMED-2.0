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
import { humanizeStatus } from '../portal-display';

interface IntlCase {
  id: string;
  country: string;
  language: string;
  interpreterNeeded: boolean;
  status: string;
  notes: string | null;
  visaSupportNeeded?: boolean;
  visaStatus?: string | null;
  visaNotes?: string | null;
  translatorLanguage?: string | null;
  translatorAssigned?: string | null;
  translatorContact?: string | null;
  airportPickupRequired?: boolean;
  airportPickupAt?: string | null;
  airportPickupDetails?: string | null;
  packageEstimateNeeded?: boolean;
  packageEstimateInr?: number | null;
  packageNotes?: string | null;
  recordsRequested?: string | null;
  recordsStatus?: string | null;
  recordsSharedAt?: string | null;
  createdAt: string | null;
}

const EMPTY_FORM = {
  country: '',
  language: '',
  interpreterNeeded: false,
  notes: '',
  visaSupportNeeded: false,
  translatorLanguage: '',
  airportPickupRequired: false,
  airportPickupAt: '',
  airportPickupDetails: '',
  packageEstimateNeeded: false,
  recordsRequested: '',
};

export default function PortalInternational() {
  const { t } = useI18n();
  const { apiFetch, isReady } = useApi();
  const [rows, setRows] = useState<IntlCase[]>([]);
  const [form, setForm] = useState(EMPTY_FORM);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    try {
      setLoading(true);
      setRows((await apiFetch<IntlCase[]>('/portal/international-desk')) ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not load international desk cases'));
    } finally {
      setLoading(false);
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
          visaSupportNeeded: form.visaSupportNeeded,
          translatorLanguage: form.translatorLanguage || null,
          airportPickupRequired: form.airportPickupRequired,
          airportPickupAt: form.airportPickupAt ? new Date(form.airportPickupAt).toISOString() : null,
          airportPickupDetails: form.airportPickupDetails || null,
          packageEstimateNeeded: form.packageEstimateNeeded,
          recordsRequested: form.recordsRequested || null,
        }),
      });
      setForm(EMPTY_FORM);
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
        description={t('Visa letters, translator and interpreter support, airport pickup, treatment package estimate and medical records for international patients.')}
      />
      {error && <StatusIndicator tone="critical" label={error} />}
      {notice && <StatusIndicator tone="success" label={notice} />}
      {loading && <StatusIndicator tone="information" label={t('Loading...')} />}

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
            <input type="checkbox" checked={form.interpreterNeeded} onChange={(e) => setForm({ ...form, interpreterNeeded: e.target.checked })} />
            {t('Interpreter needed')}
          </label>
          <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 13, paddingTop: 22 }}>
            <input type="checkbox" checked={form.visaSupportNeeded} onChange={(e) => setForm({ ...form, visaSupportNeeded: e.target.checked })} />
            {t('Visa invitation letter needed')}
          </label>
        </div>

        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 12, marginTop: 12 }}>
          <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
            {t('Translator language')}
            <Input
              aria-label={t('Translator language')}
              value={form.translatorLanguage}
              placeholder={t('For example: Arabic, French, Russian')}
              onChange={(e) => setForm({ ...form, translatorLanguage: e.target.value })}
            />
          </label>
          <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 13, paddingTop: 22 }}>
            <input type="checkbox" checked={form.airportPickupRequired} onChange={(e) => setForm({ ...form, airportPickupRequired: e.target.checked })} />
            {t('Airport pickup required')}
          </label>
          <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 13, paddingTop: 22 }}>
            <input type="checkbox" checked={form.packageEstimateNeeded} onChange={(e) => setForm({ ...form, packageEstimateNeeded: e.target.checked })} />
            {t('Treatment package estimate needed')}
          </label>
        </div>

        {form.airportPickupRequired && (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 12, marginTop: 12 }}>
            <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
              {t('Arrival date and time')}
              <Input
                aria-label={t('Arrival date and time')}
                type="datetime-local"
                value={form.airportPickupAt}
                onChange={(e) => setForm({ ...form, airportPickupAt: e.target.value })}
              />
            </label>
            <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
              {t('Airport / flight details')}
              <Input
                aria-label={t('Airport / flight details')}
                value={form.airportPickupDetails}
                onChange={(e) => setForm({ ...form, airportPickupDetails: e.target.value })}
              />
            </label>
          </div>
        )}

        {form.recordsRequested !== undefined && (
          <label style={{ display: 'grid', gap: 4, fontSize: 13, marginTop: 12 }}>
            {t('Medical records to be shared with my home doctor')}
            <Textarea
              aria-label={t('Medical records to be shared with my home doctor')}
              rows={2}
              value={form.recordsRequested}
              onChange={(e) => setForm({ ...form, recordsRequested: e.target.value })}
            />
          </label>
        )}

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
        {!loading && rows.length === 0 && <p style={{ margin: 0, color: 'var(--sq-fg-muted)' }}>{t('No requests yet.')}</p>}
        <div style={{ display: 'grid', gap: 12 }}>
          {rows.map((row) => (
            <div key={row.id} style={{ borderTop: '1px solid var(--sq-border)', paddingTop: 10 }}>
              <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
                <strong>
                  {row.country} - {row.language}
                </strong>
                <Badge variant={row.status === 'CLOSED' ? 'neutral' : 'information'}>{t(humanizeStatus(row.status))}</Badge>
                {row.interpreterNeeded && <Badge variant="warning">{t('Interpreter')}</Badge>}
                {row.visaSupportNeeded && (
                  <Badge variant="information">{t('Visa')}: {t(humanizeStatus(row.visaStatus ?? 'REQUESTED'))}</Badge>
                )}
                {row.airportPickupRequired && <Badge variant="neutral">{t('Airport pickup')}</Badge>}
                {row.packageEstimateNeeded && (
                  <Badge variant={row.packageEstimateInr ? 'success' : 'warning'}>
                    {row.packageEstimateInr ? `INR ${Number(row.packageEstimateInr).toFixed(2)}` : t('Estimate pending')}
                  </Badge>
                )}
                {row.recordsStatus && row.recordsStatus !== 'NOT_REQUESTED' && (
                  <Badge variant={row.recordsStatus === 'SHARED' ? 'success' : 'warning'}>
                    {t('Records')}: {t(humanizeStatus(row.recordsStatus))}
                  </Badge>
                )}
              </div>
              {row.translatorLanguage && (
                <p style={{ margin: '6px 0 0', fontSize: 13 }}>
                  {t('Translator')}: {row.translatorAssigned ?? t('To be assigned')} ({row.translatorLanguage})
                </p>
              )}
              {row.airportPickupDetails && (
                <p style={{ margin: '4px 0 0', fontSize: 13 }}>
                  {t('Airport pickup')}: {row.airportPickupDetails}
                  {row.airportPickupAt ? ` - ${new Date(row.airportPickupAt).toLocaleString()}` : ''}
                </p>
              )}
              {row.packageNotes && <p style={{ margin: '4px 0 0', fontSize: 13 }}>{row.packageNotes}</p>}
              {row.recordsRequested && <p style={{ margin: '4px 0 0', fontSize: 13 }}>{t('Records requested')}: {row.recordsRequested}</p>}
              {row.notes && <p style={{ margin: '4px 0 0', fontSize: 13 }}>{row.notes}</p>}
            </div>
          ))}
        </div>
      </ContentPanel>
    </div>
  );
}
