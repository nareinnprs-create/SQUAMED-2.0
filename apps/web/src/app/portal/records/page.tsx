'use client';

import { useEffect, useState } from 'react';
import { ContentPanel, PageHeader, StatusIndicator, useI18n } from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { humanizeStatus } from '../portal-display';

interface Discharge {
  admissionId: string;
  status: string;
  signedAt?: string | null;
  summaryText?: string | null;
  followUpPlan?: string | null;
  medicationsAtDischarge?: string | null;
  instructions?: string | null;
}
interface CarePlan {
  id?: string | null;
  title: string;
  problem?: string | null;
  goal?: string | null;
  interventions?: string | null;
  status: string;
}

export default function PortalRecords() {
  const { t } = useI18n();
  const { apiFetch, isReady } = useApi();
  const [discharges, setDischarges] = useState<Discharge[]>([]);
  const [carePlans, setCarePlans] = useState<CarePlan[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!isReady) return;
    void (async () => {
      try {
        setLoading(true);
        const [d, c] = await Promise.all([
          apiFetch<Discharge[]>('/portal/discharge'),
          apiFetch<CarePlan[]>('/portal/careplans'),
        ]);
        setDischarges(d ?? []);
        setCarePlans(c ?? []);
        setError(null);
      } catch (e) {
        setError(e instanceof Error ? e.message : t('Could not load records'));
      } finally {
        setLoading(false);
      }
    })();
  }, [apiFetch, isReady, t]);

  return (
    <div style={{ display: 'grid', gap: 18 }}>
      <PageHeader title={t('Records')} description={t('Discharge summaries and care plans.')} />
      {error && <StatusIndicator tone="critical" label={error} />}
      {loading && <StatusIndicator tone="information" label={t('Loading...')} />}

      <ContentPanel bordered>
        <h2 style={{ margin: '0 0 12px', fontSize: 17 }}>{t('Discharge summaries')}</h2>
        {!loading && discharges.length === 0 && <p style={{ margin: 0, color: 'var(--sq-fg-muted)' }}>{t('No discharges on record.')}</p>}
        <div style={{ display: 'grid', gap: 14 }}>
          {discharges.map((d) => (
            <div key={d.admissionId} style={{ borderTop: '1px solid var(--sq-border)', paddingTop: 12 }}>
              <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>
                {t(humanizeStatus(d.status))}
                {d.signedAt ? ` · ${t('Signed')} ${new Date(d.signedAt).toLocaleDateString()}` : ''}
              </div>
              {d.summaryText && <p style={{ margin: '8px 0 0' }}>{d.summaryText}</p>}
              {d.medicationsAtDischarge && (
                <p style={{ margin: '6px 0 0' }}>
                  <strong>{t('Medicines:')}</strong> {d.medicationsAtDischarge}
                </p>
              )}
              {d.followUpPlan && (
                <p style={{ margin: '6px 0 0' }}>
                  <strong>{t('Follow-up:')}</strong> {d.followUpPlan}
                </p>
              )}
              {d.instructions && (
                <p style={{ margin: '6px 0 0' }}>
                  <strong>{t('Instructions:')}</strong> {d.instructions}
                </p>
              )}
            </div>
          ))}
        </div>
      </ContentPanel>

      <ContentPanel bordered>
        <h2 style={{ margin: '0 0 12px', fontSize: 17 }}>{t('Care plans')}</h2>
        {!loading && carePlans.length === 0 && <p style={{ margin: 0, color: 'var(--sq-fg-muted)' }}>{t('No care plans.')}</p>}
        <div style={{ display: 'grid', gap: 14 }}>
          {carePlans.map((c) => (
            <div key={c.id ?? c.title} style={{ borderTop: '1px solid var(--sq-border)', paddingTop: 12 }}>
              <div style={{ fontWeight: 600 }}>
                {c.title} <span style={{ fontWeight: 400, color: 'var(--sq-fg-muted)' }}>({t(humanizeStatus(c.status))})</span>
              </div>
              {c.problem && <p style={{ margin: '6px 0 0' }}>{t('Problem')}: {c.problem}</p>}
              {c.goal && <p style={{ margin: '4px 0 0' }}>{t('Goal')}: {c.goal}</p>}
              {c.interventions && <p style={{ margin: '4px 0 0' }}>{t('Plan')}: {c.interventions}</p>}
            </div>
          ))}
        </div>
      </ContentPanel>
    </div>
  );
}
