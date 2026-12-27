'use client';

import { Badge, Button, ContentPanel, Stack, t } from '@squamed/ui';

export interface CockpitTaskCard {
  id?: string;
  taskCode: string;
  label: string;
  routePath: string;
  icon?: string | null;
  position?: number;
  status?: string;
}

export interface CockpitQueueSummary {
  id?: string;
  queueCode: string;
  label: string;
  sourceUrl: string;
  status?: string;
}

export interface CockpitMetricTile {
  id?: string;
  metricCode: string;
  label: string;
  sourceUrl: string;
  value?: string | number;
  status?: string;
}

export function TaskCockpit({
  roleCode,
  title,
  subtitle,
  primaryActionLabel,
  primaryActionRoute,
  tasks,
  queues,
  metrics,
  onPrimaryAction,
}: {
  roleCode: string;
  title: string;
  subtitle?: string | null;
  primaryActionLabel?: string | null;
  primaryActionRoute?: string | null;
  tasks: CockpitTaskCard[];
  queues: CockpitQueueSummary[];
  metrics: CockpitMetricTile[];
  onPrimaryAction?: () => void;
}) {
  return (
    <Stack gap={16}>
      <ContentPanel>
        <div style={{ display: 'flex', justifyContent: 'space-between', gap: 12, flexWrap: 'wrap', alignItems: 'center' }}>
          <div>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{roleCode}</div>
            <h2 style={{ margin: '2px 0', fontSize: 20 }}>{title}</h2>
            {subtitle ? <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{subtitle}</div> : null}
          </div>
          {primaryActionLabel && primaryActionRoute ? (
            onPrimaryAction ? (
              <Button onClick={onPrimaryAction}>{primaryActionLabel}</Button>
            ) : (
              <a href={primaryActionRoute}>
                <Button>{primaryActionLabel}</Button>
              </a>
            )
          ) : null}
        </div>
      </ContentPanel>

      {metrics.length > 0 ? (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(150px, 1fr))', gap: 10 }}>
          {metrics.map((metric) => (
            <ContentPanel key={metric.id ?? metric.metricCode}>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{metric.label}</div>
              <div style={{ fontSize: 22, fontWeight: 600 }}>{metric.value ?? '-'}</div>
              <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{metric.metricCode}</div>
            </ContentPanel>
          ))}
        </div>
      ) : null}

      <Stack gap={10}>
        <h3 style={{ margin: 0, fontSize: 16 }}>{t('Tasks')}</h3>
        {tasks.length === 0 ? (
          <ContentPanel>
            <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{t('No tasks configured.')}</span>
          </ContentPanel>
        ) : (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 10 }}>
            {tasks.map((task) => (
              <ContentPanel key={task.id ?? task.taskCode}>
                <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, alignItems: 'center' }}>
                  <strong>{task.label}</strong>
                  <Badge variant={task.status === 'INACTIVE' ? 'neutral' : 'success'}>{task.status ?? 'ACTIVE'}</Badge>
                </div>
                <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)', margin: '6px 0' }}>{task.taskCode}</div>
                <a href={task.routePath} style={{ fontSize: 13 }}>
                  {t('Open')} →
                </a>
              </ContentPanel>
            ))}
          </div>
        )}
      </Stack>

      <Stack gap={10}>
        <h3 style={{ margin: 0, fontSize: 16 }}>{t('Queues')}</h3>
        {queues.length === 0 ? (
          <ContentPanel>
            <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{t('No queues configured.')}</span>
          </ContentPanel>
        ) : (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 10 }}>
            {queues.map((queue) => (
              <ContentPanel key={queue.id ?? queue.queueCode}>
                <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, alignItems: 'center' }}>
                  <strong>{queue.label}</strong>
                  <Badge variant={queue.status === 'INACTIVE' ? 'neutral' : 'success'}>{queue.status ?? 'ACTIVE'}</Badge>
                </div>
                <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)', marginTop: 6 }}>{queue.sourceUrl}</div>
              </ContentPanel>
            ))}
          </div>
        )}
      </Stack>
    </Stack>
  );
}
