'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, ContentPanel, PageHeader, Select, StatusIndicator, useI18n } from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { PrintDocument, type PrintDocumentData } from '@/components/print';
import { humanizeStatus } from '../portal-display';

interface PaymentRow {
  id: string;
  invoiceNumber: string;
  amountInr: number;
  receivedAt: string | null;
  method: string;
}
interface PassRow {
  id: string;
  passNumber: string;
  visitorName: string;
  status: string;
  validUntil: string | null;
}

export default function PortalDocuments() {
  const { t, locale } = useI18n();
  const { apiFetch, isReady } = useApi();
  const [doc, setDoc] = useState<PrintDocumentData | null>(null);
  const [dischargeDocs, setDischargeDocs] = useState<PrintDocumentData[]>([]);
  const [payments, setPayments] = useState<PaymentRow[]>([]);
  const [passes, setPasses] = useState<PassRow[]>([]);
  const [panel, setPanel] = useState<'discharge' | 'medications' | 'receipt' | 'pass' | 'charter' | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const loadLists = useCallback(async () => {
    try {
      const [paymentRows, passRows] = await Promise.all([
        apiFetch<PaymentRow[]>('/portal/payments').catch(() => []),
        apiFetch<PassRow[]>('/portal/visitor-passes').catch(() => []),
      ]);
      setPayments(Array.isArray(paymentRows) ? paymentRows : []);
      setPasses(Array.isArray(passRows) ? passRows : []);
    } catch {
      // Lists are optional; individual documents still load on demand.
    }
  }, [apiFetch]);

  useEffect(() => {
    if (isReady) void loadLists();
  }, [isReady, loadLists]);

  async function loadDischarge() {
    setBusy('discharge');
    setError(null);
    setPanel('discharge');
    setDoc(null);
    try {
      const rows = await apiFetch<PrintDocumentData[]>(`/portal/documents/discharge?lang=${encodeURIComponent(locale)}`);
      const list = Array.isArray(rows) ? rows : [];
      setDischargeDocs(list);
      setDoc(list[0] ?? null);
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not load discharge instructions'));
    } finally {
      setBusy(null);
    }
  }

  async function loadMedications() {
    setBusy('medications');
    setError(null);
    setPanel('medications');
    try {
      setDoc(await apiFetch<PrintDocumentData>(`/portal/documents/medications?lang=${encodeURIComponent(locale)}`));
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not load medication schedule'));
    } finally {
      setBusy(null);
    }
  }

  async function loadCharter() {
    setBusy('charter');
    setError(null);
    setPanel('charter');
    try {
      setDoc(await apiFetch<PrintDocumentData>(`/portal/rights-charter?lang=${encodeURIComponent(locale)}`));
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not load patient rights charter'));
    } finally {
      setBusy(null);
    }
  }

  async function loadReceipt(paymentId: string) {
    setBusy(`receipt-${paymentId}`);
    setError(null);
    setPanel('receipt');
    try {
      setDoc(await apiFetch<PrintDocumentData>(`/portal/documents/receipt/${paymentId}?lang=${encodeURIComponent(locale)}`));
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not load payment receipt'));
    } finally {
      setBusy(null);
    }
  }

  async function loadPass(passId: string) {
    setBusy(`pass-${passId}`);
    setError(null);
    setPanel('pass');
    try {
      setDoc(await apiFetch<PrintDocumentData>(`/portal/documents/pass/${passId}?lang=${encodeURIComponent(locale)}`));
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not load attendant pass'));
    } finally {
      setBusy(null);
    }
  }

  return (
    <div style={{ display: 'grid', gap: 18 }}>
      <PageHeader
        title={t('Documents')}
        description={t('Printable discharge instructions, medication schedule, visitor pass, payment receipt and patient rights charter in your language.')}
      />
      {error && <StatusIndicator tone="critical" label={error} />}

      <ContentPanel bordered>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          <Button variant={panel === 'discharge' ? 'primary' : 'outline'} loading={busy === 'discharge'} onClick={() => void loadDischarge()}>
            {t('Discharge instructions')}
          </Button>
          <Button variant={panel === 'medications' ? 'primary' : 'outline'} loading={busy === 'medications'} onClick={() => void loadMedications()}>
            {t('Medication schedule')}
          </Button>
          <Button variant={panel === 'receipt' ? 'primary' : 'outline'} onClick={() => setPanel('receipt')}>
            {t('Payment receipts')}
          </Button>
          <Button variant={panel === 'pass' ? 'primary' : 'outline'} onClick={() => setPanel('pass')}>
            {t('Attendant passes')}
          </Button>
          <Button variant={panel === 'charter' ? 'primary' : 'outline'} loading={busy === 'charter'} onClick={() => void loadCharter()}>
            {t('Patient rights charter')}
          </Button>
        </div>
      </ContentPanel>

      {panel === 'discharge' && dischargeDocs.length > 0 && (
        <ContentPanel bordered>
          <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
            {t('Choose a discharge')}
            <Select
              aria-label={t('Choose a discharge')}
              value={String(doc?.meta?.admissionId ?? '')}
              onChange={(e) => {
                const selected = dischargeDocs.find((entry) => String(entry.meta?.admissionId ?? '') === e.target.value);
                if (selected) setDoc(selected);
              }}
            >
              {dischargeDocs.map((entry, index) => (
                <option key={String(entry.meta?.admissionId ?? index)} value={String(entry.meta?.admissionId ?? '')}>
                  {t('Discharge')} {String(entry.meta?.admissionId ?? index).slice(0, 8)} - {entry.patientName ?? ''}
                </option>
              ))}
            </Select>
          </label>
        </ContentPanel>
      )}

      {panel === 'receipt' && (
        <ContentPanel bordered>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Choose a payment')}</h2>
          {payments.length === 0 ? (
            <p style={{ margin: 0, color: 'var(--sq-fg-muted)', fontSize: 13 }}>{t('No payments yet.')}</p>
          ) : (
            <div style={{ display: 'grid', gap: 8 }}>
              {payments.map((payment) => (
                <div key={payment.id} style={{ display: 'flex', justifyContent: 'space-between', gap: 10, alignItems: 'center', flexWrap: 'wrap', fontSize: 13 }}>
                  <span>
                    {payment.invoiceNumber} - INR {Number(payment.amountInr).toFixed(2)}
                    {payment.receivedAt ? ` - ${new Date(payment.receivedAt).toLocaleDateString()}` : ''}
                  </span>
                  <Button size="sm" variant="outline" loading={busy === `receipt-${payment.id}`} onClick={() => void loadReceipt(payment.id)}>
                    {t('Print receipt')}
                  </Button>
                </div>
              ))}
            </div>
          )}
        </ContentPanel>
      )}

      {panel === 'pass' && (
        <ContentPanel bordered>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Choose an attendant pass')}</h2>
          {passes.length === 0 ? (
            <p style={{ margin: 0, color: 'var(--sq-fg-muted)', fontSize: 13 }}>
              {t('No attendant passes yet. Reception issues a pass when an attendant is registered.')}
            </p>
          ) : (
            <div style={{ display: 'grid', gap: 8 }}>
              {passes.map((pass) => (
                <div key={pass.id} style={{ display: 'flex', justifyContent: 'space-between', gap: 10, alignItems: 'center', flexWrap: 'wrap', fontSize: 13 }}>
                  <span style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
                    <strong>{pass.passNumber}</strong> {pass.visitorName}
                    <Badge variant={pass.status === 'active' ? 'success' : pass.status === 'expired' ? 'critical' : 'neutral'}>
                      {t(humanizeStatus(pass.status))}
                    </Badge>
                  </span>
                  <Button size="sm" variant="outline" loading={busy === `pass-${pass.id}`} onClick={() => void loadPass(pass.id)}>
                    {t('Print pass')}
                  </Button>
                </div>
              ))}
            </div>
          )}
        </ContentPanel>
      )}

      {doc ? <PrintDocument doc={doc} /> : null}
    </div>
  );
}
