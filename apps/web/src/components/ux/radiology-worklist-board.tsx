'use client';

import { Badge, Button, ContentPanel, t } from '@squamed/ui';

export interface RadiologyWorklistBoardEntry {
  id: string;
  patientId: string;
  modality: string;
  studyType: string;
  priority: string;
  accessionNo: string;
  status: string;
  scheduledAt?: string | null;
}

interface QuickAction {
  label: string;
  nextStatus: string;
}

function quickAction(status: string): QuickAction | null {
  if (status === 'SCHEDULED') return { label: 'Acquire', nextStatus: 'ACQUIRED' };
  if (status === 'ACQUIRED') return { label: 'Start reading', nextStatus: 'READING' };
  if (status === 'READING') return { label: 'Report', nextStatus: 'REPORTED' };
  return null;
}

function priorityTone(priority: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = priority.toUpperCase();
  if (upper === 'STAT') return 'critical';
  if (upper === 'URGENT') return 'warning';
  return 'neutral';
}

export function RadiologyWorklistBoard({
  entries,
  busyId,
  onQuickAction,
}: {
  entries: RadiologyWorklistBoardEntry[];
  busyId?: string | null;
  onQuickAction?: (entry: RadiologyWorklistBoardEntry, nextStatus: string) => void;
}) {
  const modalities = Array.from(new Set(entries.map((entry) => entry.modality))).sort();
  if (entries.length === 0) {
    return (
      <ContentPanel>
        <div style={{ color: 'var(--sq-fg-muted)' }}>{t('No worklist entries scheduled.')}</div>
      </ContentPanel>
    );
  }
  return (
    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(240px, 1fr))', gap: 12 }}>
      {modalities.map((modality) => {
        const columnEntries = entries.filter((entry) => entry.modality === modality);
        return (
          <ContentPanel key={modality}>
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 8 }}>
              <h3 style={{ margin: 0, fontSize: 14 }}>{modality}</h3>
              <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{columnEntries.length}</span>
            </div>
            <div style={{ display: 'grid', gap: 8 }}>
              {columnEntries.map((entry) => {
                const action = quickAction(entry.status);
                return (
                  <div
                    key={entry.id}
                    style={{
                      border: '1px solid var(--sq-border)',
                      borderRadius: 8,
                      padding: 8,
                      display: 'grid',
                      gap: 4,
                    }}
                  >
                    <div style={{ display: 'flex', justifyContent: 'space-between', gap: 6, alignItems: 'center' }}>
                      <strong style={{ fontSize: 13 }}>{entry.accessionNo}</strong>
                      <Badge variant={priorityTone(entry.priority)}>{entry.priority}</Badge>
                    </div>
                    <div style={{ fontSize: 12 }}>{entry.studyType}</div>
                    <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>
                      {entry.patientId.slice(0, 8)} · {entry.status}
                    </div>
                    {action && onQuickAction ? (
                      <div>
                        <Button
                          size="sm"
                          disabled={busyId === entry.id}
                          onClick={() => onQuickAction(entry, action.nextStatus)}
                        >
                          {t(action.label)}
                        </Button>
                      </div>
                    ) : null}
                  </div>
                );
              })}
            </div>
          </ContentPanel>
        );
      })}
    </div>
  );
}
