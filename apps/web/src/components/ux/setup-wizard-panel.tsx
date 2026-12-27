'use client';

import { Badge, Button, ContentPanel, Progress, t } from '@squamed/ui';

export interface SetupWizardPanelStep {
  id: string;
  stepCode: string;
  title: string;
  status: string;
  routePath?: string | null;
}

export interface SetupWizardNextStep {
  id?: string | null;
  stepCode?: string | null;
  title: string;
  routePath?: string | null;
}

export interface SetupWizardPanelProps {
  steps: SetupWizardPanelStep[];
  checklistTotal: number;
  checklistCompleted: number;
  readinessPct: number;
  readinessStatus: string;
  nextStep?: SetupWizardNextStep | null;
  onNextStep?: () => void;
}

function stepTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (upper === 'COMPLETED') return 'success';
  if (upper === 'BLOCKED') return 'critical';
  if (upper === 'IN_PROGRESS') return 'information';
  if (upper === 'PENDING') return 'warning';
  return 'neutral';
}

export function SetupWizardPanel({
  steps,
  checklistTotal,
  checklistCompleted,
  readinessPct,
  readinessStatus,
  nextStep,
  onNextStep,
}: SetupWizardPanelProps) {
  const checklistPct = checklistTotal > 0 ? Math.round((checklistCompleted / checklistTotal) * 100) : 0;
  const readinessValue = Math.max(0, Math.min(100, Number(readinessPct) || 0));
  const readinessVariant = readinessStatus === 'READY' ? 'success' : readinessStatus === 'BLOCKED' ? 'critical' : 'warning';
  const currentStepId = steps.find((step) => step.status !== 'COMPLETED')?.id;

  return (
    <ContentPanel>
      <div style={{ display: 'grid', gap: 16 }}>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(240px, 1fr))', gap: 16 }}>
          <div>
            <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 12, marginBottom: 6 }}>
              <span>{t('Checklist progress')}</span>
              <span>
                {checklistCompleted} / {checklistTotal}
              </span>
            </div>
            <Progress value={checklistPct} label={t('Checklist progress')} variant={checklistPct === 100 ? 'success' : 'default'} />
          </div>
          <div>
            <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 12, marginBottom: 6 }}>
              <span>{t('Go-live readiness')}</span>
              <span>
                {readinessValue}% · {readinessStatus}
              </span>
            </div>
            <Progress value={readinessValue} label={t('Go-live readiness')} variant={readinessVariant} />
          </div>
        </div>

        <div>
          <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>{t('Setup progress')}</div>
          {steps.length === 0 ? (
            <div style={{ fontSize: 13 }}>{t('No setup steps yet.')}</div>
          ) : (
            <ol style={{ display: 'flex', flexWrap: 'wrap', gap: 8, listStyle: 'none', margin: 0, padding: 0 }}>
              {steps.map((step, index) => {
                const isCurrent = step.id === currentStepId;
                return (
                  <li
                    key={step.id}
                    style={{
                      display: 'flex',
                      alignItems: 'center',
                      gap: 8,
                      padding: '6px 10px',
                      borderRadius: 8,
                      border: isCurrent ? '1px solid var(--sq-primary)' : '1px solid var(--sq-border, #e2e8f0)',
                    }}
                  >
                    <span style={{ fontSize: 12, fontWeight: 600 }}>{index + 1}</span>
                    <span style={{ fontSize: 13 }}>{step.title}</span>
                    <Badge variant={stepTone(step.status)}>{step.status}</Badge>
                  </li>
                );
              })}
            </ol>
          )}
        </div>

        <div style={{ display: 'flex', alignItems: 'center', gap: 10, flexWrap: 'wrap' }}>
          {nextStep ? (
            <>
              <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Next step')}</span>
              <Button size="sm" disabled={!onNextStep} onClick={onNextStep}>
                {t('Continue')}: {nextStep.title}
              </Button>
              {nextStep.routePath ? (
                <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{nextStep.routePath}</span>
              ) : null}
            </>
          ) : (
            <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('All setup steps complete.')}</span>
          )}
        </div>
      </div>
    </ContentPanel>
  );
}
