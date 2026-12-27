'use client';

import { Badge, t } from '@squamed/ui';

export interface JourneyProgressStep {
  code: string;
  name: string;
  status?: string;
  routePath?: string | null;
  slaMinutes?: number | null;
}

export interface JourneyProgressProps {
  patient?: { id: string; name?: string | null; context?: string | null } | null;
  steps: JourneyProgressStep[];
  currentStepOrder: number;
  elapsedMinutes?: number | null;
  nextAction?: { label: string; href: string } | null;
}

function slaBadge(step: JourneyProgressStep | undefined, elapsedMinutes: number | null | undefined) {
  if (!step || step.slaMinutes == null) return { tone: 'neutral' as const, label: t('No SLA') };
  if (elapsedMinutes == null) return { tone: 'information' as const, label: `${t('SLA')} ${step.slaMinutes}m` };
  if (elapsedMinutes > step.slaMinutes) {
    return { tone: 'critical' as const, label: `${t('SLA breached')} (${elapsedMinutes}/${step.slaMinutes}m)` };
  }
  return { tone: 'success' as const, label: `${t('Within SLA')} (${elapsedMinutes}/${step.slaMinutes}m)` };
}

export function JourneyProgress({
  patient,
  steps,
  currentStepOrder,
  elapsedMinutes,
  nextAction,
}: JourneyProgressProps) {
  const current = steps[currentStepOrder - 1];
  const badge = slaBadge(current, elapsedMinutes);

  return (
    <section aria-label={t('Journey progress')} style={{ display: 'grid', gap: 12 }}>
      {patient ? (
        <header
          style={{
            display: 'flex',
            flexWrap: 'wrap',
            gap: 8,
            alignItems: 'center',
            justifyContent: 'space-between',
            padding: '8px 12px',
            border: '1px solid var(--sq-border, #e5e7eb)',
            borderRadius: 8,
          }}
        >
          <div style={{ display: 'flex', gap: 8, alignItems: 'baseline' }}>
            <strong>{patient.name ?? patient.id.slice(0, 8)}</strong>
            {patient.name ? <span style={{ color: 'var(--sq-fg-muted)' }}>{patient.id.slice(0, 8)}</span> : null}
            {patient.context ? <span style={{ color: 'var(--sq-fg-muted)' }}>{patient.context}</span> : null}
          </div>
          <Badge variant={badge.tone}>{badge.label}</Badge>
        </header>
      ) : null}

      <ol style={{ display: 'flex', flexWrap: 'wrap', gap: 8, listStyle: 'none', margin: 0, padding: 0 }}>
        {steps.map((step, index) => {
          const order = index + 1;
          const state = order < currentStepOrder ? 'done' : order === currentStepOrder ? 'current' : 'upcoming';
          return (
            <li
              key={`${order}-${step.code}`}
              aria-current={state === 'current' ? 'step' : undefined}
              style={{
                display: 'flex',
                gap: 6,
                alignItems: 'center',
                padding: '6px 10px',
                borderRadius: 999,
                border: '1px solid var(--sq-border, #e5e7eb)',
                fontWeight: state === 'current' ? 600 : 400,
                opacity: state === 'upcoming' ? 0.6 : 1,
              }}
            >
              <span>{order}.</span>
              <span>{step.name}</span>
              {state === 'done' ? <Badge variant="success">{t('Done')}</Badge> : null}
              {state === 'current' ? <Badge variant="information">{t('Current')}</Badge> : null}
            </li>
          );
        })}
      </ol>

      {nextAction ? (
        <a href={nextAction.href} style={{ fontWeight: 600 }}>
          {nextAction.label}
        </a>
      ) : null}
    </section>
  );
}
