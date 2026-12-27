'use client';

import { Badge, Button, ContentPanel, t } from '@squamed/ui';
import { Can } from '@/components/can';
import { BarcodeScannerInput, PrintLabelPreview } from '@/components/scan/barcode-scanner-input';

export interface DispensePanelQueue {
  id: string;
  patientId: string | null;
  prescriptionRef: string | null;
  priority: string;
  status: string;
}

export interface DispensePanelItem {
  id: string;
  drugName: string;
  dose: string | null;
  quantity: number;
  batchNo: string | null;
  expiryDate: string | null;
  barcode: string | null;
  status: string;
}

export interface DispensePanelFefo {
  id: string;
  batchNo: string;
  expiryDate: string;
  quantity: number;
  status: string;
}

export interface DispensePanelSubstitution {
  id: string;
  originalDrug: string;
  genericDrug: string;
  status: string;
}

export interface PharmacyDispensePanelProps {
  queue: DispensePanelQueue | null;
  items: DispensePanelItem[];
  fefoSuggestions: DispensePanelFefo[];
  substitution: DispensePanelSubstitution | null;
  labelText?: string | null;
  billAmount?: number | null;
  busy?: string | null;
  onQueueStatus?: (status: string) => void;
  onScan?: (code: string) => void;
  onConsumeFefo?: (id: string) => void;
  onSubstitutionDecision?: (id: string, status: 'ACCEPTED' | 'REJECTED') => void;
  onPrintLabel?: () => void;
  onBill?: () => void;
}

export function PharmacyDispensePanel({
  queue,
  items,
  fefoSuggestions,
  substitution,
  labelText,
  billAmount,
  busy,
  onQueueStatus,
  onScan,
  onConsumeFefo,
  onSubstitutionDecision,
  onPrintLabel,
  onBill,
}: PharmacyDispensePanelProps) {
  return (
    <div style={{ display: 'grid', gap: 12 }}>
      <ContentPanel>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
          <strong style={{ fontSize: 14 }}>{t('Queue card')}</strong>
          {queue ? <Badge variant="information">{queue.status}</Badge> : <Badge variant="neutral">{t('No patient called')}</Badge>}
        </div>
        {queue ? (
          <div style={{ display: 'grid', gap: 4, marginTop: 8, fontSize: 13 }}>
            <div>
              {t('Patient')}: {queue.patientId ? queue.patientId.slice(0, 8) : '-'}
            </div>
            <div>
              {t('Prescription')}: {queue.prescriptionRef ?? '-'}
            </div>
            <div>
              {t('Priority')}: {queue.priority}
            </div>
            <Can anyOf="pharmacycounter:write:counter">
              <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginTop: 6 }}>
                {queue.status === 'WAITING' ? (
                  <Button size="sm" disabled={busy === 'panel-call'} onClick={() => onQueueStatus?.('CALLED')}>
                    {t('Call patient')}
                  </Button>
                ) : null}
                {queue.status === 'CALLED' ? (
                  <Button size="sm" disabled={busy === 'panel-dispense'} onClick={() => onQueueStatus?.('DISPENSING')}>
                    {t('Start dispensing')}
                  </Button>
                ) : null}
                {queue.status === 'DISPENSING' ? (
                  <Button size="sm" disabled={busy === 'panel-complete'} onClick={() => onQueueStatus?.('COMPLETED')}>
                    {t('Complete')}
                  </Button>
                ) : null}
              </div>
            </Can>
          </div>
        ) : null}
      </ContentPanel>

      <ContentPanel>
        <strong style={{ fontSize: 14 }}>{t('Scan & dispense')}</strong>
        <div style={{ marginTop: 8 }}>
          <BarcodeScannerInput label={t('Scan barcode')} onScan={(code) => onScan?.(code)} busy={busy === 'panel-scan'} />
        </div>
        <div style={{ marginTop: 10, display: 'grid', gap: 6 }}>
          {items.length === 0 ? (
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('No dispense items for this queue.')}</div>
          ) : null}
          {items.map((item) => (
            <div key={item.id} style={{ display: 'flex', justifyContent: 'space-between', gap: 8, fontSize: 13 }}>
              <span>
                {item.drugName} {item.dose ? `(${item.dose})` : ''} x {item.quantity}
              </span>
              <Badge variant={item.status === 'DISPENSED' ? 'success' : item.status === 'OUT_OF_STOCK' ? 'critical' : 'warning'}>{item.status}</Badge>
            </div>
          ))}
        </div>
      </ContentPanel>

      <ContentPanel>
        <strong style={{ fontSize: 14 }}>{t('FEFO batch suggestion')}</strong>
        <div style={{ marginTop: 8, display: 'grid', gap: 6 }}>
          {fefoSuggestions.length === 0 ? (
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('No FEFO batches allocated.')}</div>
          ) : null}
          {fefoSuggestions.map((batch, index) => (
            <div key={batch.id} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, fontSize: 13 }}>
              <span>
                {batch.batchNo} · {t('Exp')} {batch.expiryDate} · {batch.quantity}
                {index === 0 && batch.status === 'ALLOCATED' ? ` · ${t('Next to expire')}` : ''}
              </span>
              {batch.status === 'ALLOCATED' ? (
                <Can anyOf="pharmacycounter:write:counter">
                  <Button size="sm" variant="outline" disabled={busy === `panel-fefo-${batch.id}`} onClick={() => onConsumeFefo?.(batch.id)}>
                    {t('Consume')}
                  </Button>
                </Can>
              ) : (
                <Badge variant="success">{batch.status}</Badge>
              )}
            </div>
          ))}
        </div>
      </ContentPanel>

      <ContentPanel>
        <strong style={{ fontSize: 14 }}>{t('Substitution prompt')}</strong>
        {substitution ? (
          <div style={{ marginTop: 8, display: 'grid', gap: 8 }}>
            <div style={{ fontSize: 13 }}>
              {substitution.originalDrug} → {substitution.genericDrug}{' '}
              <Badge variant={substitution.status === 'ACCEPTED' ? 'success' : substitution.status === 'REJECTED' ? 'critical' : 'warning'}>
                {substitution.status}
              </Badge>
            </div>
            {substitution.status === 'SUGGESTED' ? (
              <Can anyOf="pharmacycounter:write:counter">
                <div style={{ display: 'flex', gap: 6 }}>
                  <Button
                    size="sm"
                    disabled={busy === `panel-sub-${substitution.id}`}
                    onClick={() => onSubstitutionDecision?.(substitution.id, 'ACCEPTED')}
                  >
                    {t('Accept generic')}
                  </Button>
                  <Button
                    size="sm"
                    variant="outline"
                    disabled={busy === `panel-sub-${substitution.id}`}
                    onClick={() => onSubstitutionDecision?.(substitution.id, 'REJECTED')}
                  >
                    {t('Reject')}
                  </Button>
                </div>
              </Can>
            ) : null}
          </div>
        ) : (
          <div style={{ marginTop: 8, fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('No substitution suggested.')}</div>
        )}
      </ContentPanel>

      <ContentPanel>
        <strong style={{ fontSize: 14 }}>{t('Label preview')}</strong>
        <div style={{ marginTop: 8 }}>
          <PrintLabelPreview
            title={t('Pharmacy dispense label')}
            labelType="ZPL"
            lines={[
              { label: t('Patient'), value: queue?.patientId?.slice(0, 8) ?? '-' },
              { label: t('Label text'), value: labelText ?? '-' },
              { label: t('Items'), value: String(items.length) },
            ]}
          />
        </div>
        <div style={{ display: 'flex', gap: 8, alignItems: 'center', marginTop: 10 }}>
          <Can anyOf="pharmacycounter:write:counter">
            <Button size="sm" disabled={busy === 'panel-label'} onClick={() => onPrintLabel?.()}>
              {t('Print label')}
            </Button>
          </Can>
          <span style={{ fontSize: 13 }}>{t('Bill')}: ₹{billAmount != null ? billAmount.toFixed(2) : '0.00'}</span>
          <Can anyOf="pharmacycounter:write:counter">
            <Button size="sm" variant="outline" disabled={busy === 'panel-bill'} onClick={() => onBill?.()}>
              {t('Bill now')}
            </Button>
          </Can>
        </div>
      </ContentPanel>
    </div>
  );
}
