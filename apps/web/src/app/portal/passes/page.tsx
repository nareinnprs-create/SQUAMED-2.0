'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, ContentPanel, PageHeader, StatusIndicator, useI18n } from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { PrintDocument, QrCode, type PrintDocumentData } from '@/components/print';
import { humanizeStatus } from '../portal-display';

interface PassRow {
  id: string;
  passNumber: string;
  visitorName: string;
  relation: string;
  phone: string | null;
  purpose: string | null;
  qrToken: string;
  status: string;
  validFrom: string | null;
  validUntil: string | null;
}

export default function PortalPasses() {
  const { t, locale } = useI18n();
  const { apiFetch, isReady } = useApi();
  const [rows, setRows] = useState<PassRow[]>([]);
  const [doc, setDoc] = useState<PrintDocumentData | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    try {
      setLoading(true);
      const data = await apiFetch<PassRow[]>('/portal/visitor-passes');
      setRows(Array.isArray(data) ? data : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not load attendant passes'));
    } finally {
      setLoading(false);
    }
  }, [apiFetch, t]);

  useEffect(() => {
    if (isReady) void load();
  }, [isReady, load]);

  async function printPass(id: string) {
    setBusy(id);
    setError(null);
    try {
      setDoc(await apiFetch<PrintDocumentData>(`/portal/documents/pass/${id}?lang=${encodeURIComponent(locale)}`));
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not load the pass for printing'));
    } finally {
      setBusy(null);
    }
  }

  return (
    <div style={{ display: 'grid', gap: 18 }}>
      <PageHeader
        title={t('Attendant passes')}
        description={t('Visitor and attendant passes linked to your admission, with QR for hospital gate entry and exit.')}
      />
      {error && <StatusIndicator tone="critical" label={error} />}
      {loading && <StatusIndicator tone="information" label={t('Loading...')} />}
      <ContentPanel bordered>
        {!loading && rows.length === 0 ? (
          <p style={{ margin: 0, color: 'var(--sq-fg-muted)', fontSize: 13 }}>
            {t('No attendant passes yet. Reception issues a pass when an attendant is registered.')}
          </p>
        ) : (
          <div style={{ display: 'grid', gap: 14 }}>
            {rows.map((row) => (
              <div
                key={row.id}
                style={{
                  borderTop: '1px solid var(--sq-border)',
                  paddingTop: 12,
                  display: 'flex',
                  gap: 16,
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  flexWrap: 'wrap',
                }}
              >
                <div style={{ display: 'flex', gap: 14, alignItems: 'center', flexWrap: 'wrap' }}>
                  <QrCode value={row.qrToken} size={110} alt={`${t('QR code for pass')} ${row.passNumber}`} />
                  <div style={{ display: 'grid', gap: 4, fontSize: 13 }}>
                    <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
                      <strong>{row.passNumber}</strong>
                      <Badge variant={row.status === 'active' ? 'success' : row.status === 'expired' ? 'critical' : 'neutral'}>
                        {t(humanizeStatus(row.status))}
                      </Badge>
                    </div>
                    <div>{row.visitorName} ({row.relation})</div>
                    {row.validUntil ? <div>{t('Valid until')}: {new Date(row.validUntil).toLocaleString()}</div> : null}
                    {row.purpose ? <div>{t('Purpose')}: {row.purpose}</div> : null}
                  </div>
                </div>
                <Button size="sm" variant="outline" loading={busy === row.id} onClick={() => void printPass(row.id)}>
                  {t('Print pass')}
                </Button>
              </div>
            ))}
          </div>
        )}
      </ContentPanel>
      {doc ? <PrintDocument doc={doc} /> : null}
    </div>
  );
}
