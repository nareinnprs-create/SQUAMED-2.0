'use client';

import { useState } from 'react';
import { Badge, t } from '@squamed/ui';
import { Can } from '@/components/can';

export const THEATRE_BOARD_STATUSES = ['SCHEDULED', 'IN_THEATRE', 'RECOVERY', 'COMPLETED', 'CANCELLED'] as const;

export interface TheatreBoardCase {
  id: string;
  patientId: string;
  theatre: string;
  procedureName: string;
  surgeonName: string | null;
  anaesthetistName: string | null;
  scheduledStart: string;
  status: string;
}

const STATUS_LABELS: Record<string, string> = {
  SCHEDULED: 'Scheduled',
  IN_THEATRE: 'In theatre',
  RECOVERY: 'Recovery',
  COMPLETED: 'Completed',
  CANCELLED: 'Cancelled',
};

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  switch (status) {
    case 'COMPLETED':
      return 'success';
    case 'CANCELLED':
      return 'critical';
    case 'SCHEDULED':
      return 'warning';
    case 'IN_THEATRE':
    case 'RECOVERY':
      return 'information';
    default:
      return 'neutral';
  }
}

export function WhoProgress({
  signIn,
  timeOut,
  signOut,
  status,
}: {
  signIn: boolean;
  timeOut: boolean;
  signOut: boolean;
  status?: string;
}) {
  const steps: Array<{ key: string; label: string; done: boolean }> = [
    { key: 'signIn', label: 'Sign in', done: signIn },
    { key: 'timeOut', label: 'Time out', done: timeOut },
    { key: 'signOut', label: 'Sign out', done: signOut },
  ];
  return (
    <div aria-label="WHO checklist progress" style={{ display: 'flex', gap: 6, alignItems: 'center', flexWrap: 'wrap' }}>
      {steps.map((step) => (
        <Badge key={step.key} variant={step.done ? 'success' : 'neutral'}>
          {step.label}: {step.done ? 'Done' : 'Pending'}
        </Badge>
      ))}
      {status ? <Badge variant={status === 'SIGNED' ? 'success' : 'warning'}>{status}</Badge> : null}
    </div>
  );
}

export function TheatreBoard({
  cases,
  canWrite = true,
  busyId,
  onStatusChange,
}: {
  cases: TheatreBoardCase[];
  canWrite?: boolean;
  busyId?: string | null;
  onStatusChange: (id: string, status: string) => void;
}) {
  const [dragOver, setDragOver] = useState<string | null>(null);

  return (
    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: 10 }}>
      {THEATRE_BOARD_STATUSES.map((column) => {
        const columnCases = cases.filter((c) => c.status === column);
        return (
          <div
            key={column}
            data-status={column}
            onDragOver={(e) => {
              if (canWrite) {
                e.preventDefault();
                setDragOver(column);
              }
            }}
            onDragLeave={() => setDragOver((prev) => (prev === column ? null : prev))}
            onDrop={(e) => {
              e.preventDefault();
              setDragOver(null);
              if (!canWrite) return;
              const id = e.dataTransfer.getData('text/plain');
              if (id) onStatusChange(id, column);
            }}
            style={{
              border: `1px solid ${dragOver === column ? 'var(--sq-accent, #2563eb)' : 'var(--sq-border, #e2e8f0)'}`,
              borderRadius: 8,
              padding: 10,
              minHeight: 140,
              background: 'var(--sq-bg-subtle, #f8fafc)',
            }}
          >
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8 }}>
              <strong style={{ fontSize: 13 }}>{t(STATUS_LABELS[column] ?? column)}</strong>
              <Badge variant={statusTone(column)}>{columnCases.length}</Badge>
            </div>
            <div style={{ display: 'grid', gap: 8 }}>
              {columnCases.length === 0 ? (
                <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('No cases')}</div>
              ) : null}
              {columnCases.map((item) => (
                <div
                  key={item.id}
                  draggable={canWrite}
                  onDragStart={(e) => {
                    e.dataTransfer.setData('text/plain', item.id);
                    e.dataTransfer.effectAllowed = 'move';
                  }}
                  style={{
                    border: '1px solid var(--sq-border, #e2e8f0)',
                    borderRadius: 6,
                    padding: 8,
                    background: 'var(--sq-bg, #fff)',
                    cursor: canWrite ? 'grab' : 'default',
                  }}
                >
                  <div style={{ display: 'flex', justifyContent: 'space-between', gap: 6 }}>
                    <strong style={{ fontSize: 13 }}>{item.procedureName}</strong>
                    <Badge variant={statusTone(item.status)}>{item.status}</Badge>
                  </div>
                  <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)', marginTop: 4 }}>
                    {t('Theatre')}: {item.theatre} · {t('Patient')}: {item.patientId.slice(0, 8)}
                  </div>
                  <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                    {item.surgeonName ?? '-'} / {item.anaesthetistName ?? '-'} · {item.scheduledStart}
                  </div>
                  {canWrite ? (
                    <Can anyOf="otflow:write:ot">
                      <div style={{ display: 'flex', gap: 4, flexWrap: 'wrap', marginTop: 6 }}>
                        {THEATRE_BOARD_STATUSES.filter((s) => s !== item.status).map((next) => (
                          <button
                            key={next}
                            type="button"
                            disabled={busyId === `board-${item.id}`}
                            onClick={() => onStatusChange(item.id, next)}
                            style={{
                              fontSize: 11,
                              padding: '2px 6px',
                              borderRadius: 999,
                              border: '1px solid var(--sq-border, #cbd5e1)',
                              background: 'transparent',
                              cursor: 'pointer',
                            }}
                          >
                            {t(STATUS_LABELS[next] ?? next)}
                          </button>
                        ))}
                      </div>
                    </Can>
                  ) : null}
                </div>
              ))}
            </div>
          </div>
        );
      })}
    </div>
  );
}
