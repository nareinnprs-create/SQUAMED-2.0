'use client';

import { Badge, ContentPanel, t } from '@squamed/ui';

export interface IpdPatientCardProps {
  patientId?: string | null;
  bed?: string | null;
  ward?: string | null;
  losDays: number;
  pendingTasks: number;
  checklistDone: number;
  checklistTotal: number;
}

/** Compact IPD snapshot: bed, ward, length of stay, pending nursing tasks and discharge checklist progress. */
export function IpdPatientCard({
  patientId,
  bed,
  ward,
  losDays,
  pendingTasks,
  checklistDone,
  checklistTotal,
}: IpdPatientCardProps) {
  const pct = checklistTotal > 0 ? Math.min(100, Math.round((checklistDone / checklistTotal) * 100)) : 0;
  return (
    <ContentPanel>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
        <strong style={{ fontSize: 14 }}>{patientId ? `Patient ${patientId.slice(0, 8)}` : t('IPD patient')}</strong>
        <Badge variant={pendingTasks > 0 ? 'warning' : 'success'}>
          {pendingTasks} {t('pending tasks')}
        </Badge>
      </div>
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(110px, 1fr))', gap: 8, marginTop: 10 }}>
        <div>
          <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{t('Bed')}</div>
          <div style={{ fontWeight: 600 }}>{bed ?? '-'}</div>
        </div>
        <div>
          <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{t('Ward')}</div>
          <div style={{ fontWeight: 600 }}>{ward ?? '-'}</div>
        </div>
        <div>
          <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{t('LOS (days)')}</div>
          <div style={{ fontWeight: 600 }}>{losDays}</div>
        </div>
        <div>
          <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{t('Discharge checklist')}</div>
          <div style={{ fontWeight: 600 }}>
            {checklistDone}/{checklistTotal}
          </div>
        </div>
      </div>
      <div style={{ marginTop: 10, height: 6, borderRadius: 3, background: 'var(--sq-bg-subtle, #e5e7eb)' }}>
        <div style={{ width: `${pct}%`, height: 6, borderRadius: 3, background: 'var(--sq-accent, #2563eb)' }} />
      </div>
    </ContentPanel>
  );
}
