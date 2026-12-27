'use client';

import { useState } from 'react';
import { Badge, Button, Input } from '@squamed/ui';
import type { ApiFetch } from '@/components/pickers/types';
import { EntityPicker } from '@/components/ux/entity-picker';

export interface EdBoardEntryView {
  id: string;
  patientId?: string | null;
  patientName?: string | null;
  triageColor: string;
  cubicleOrBed?: string | null;
  doctorId?: string | null;
  nurseId?: string | null;
  status: string;
  arrivedAt: string;
}

const TRIAGE_COLUMNS = ['RED', 'YELLOW', 'GREEN', 'BLACK'] as const;
const QUICK_DISPOSITIONS = ['ADMIT', 'DISCHARGE', 'TRANSFER', 'LAMA'] as const;

const columnTone: Record<string, string> = {
  RED: '#b42318',
  YELLOW: '#b54708',
  GREEN: '#027a48',
  BLACK: '#344054',
};

const statusTone: Record<string, 'success' | 'critical' | 'warning' | 'information' | 'neutral'> = {
  WAITING: 'warning',
  TRIAGED: 'information',
  IN_TREATMENT: 'information',
  OBSERVATION: 'warning',
  DISPOSITIONED: 'success',
};

function minutesInEd(arrivedAt: string, now: number): number | null {
  const arrived = Date.parse(arrivedAt);
  if (Number.isNaN(arrived)) return null;
  return Math.max(0, Math.floor((now - arrived) / 60000));
}

function statusLabel(status: string): string {
  return status
    .toLowerCase()
    .split(/[_\s]+/)
    .filter(Boolean)
    .map((word, index) => (index === 0 ? word.charAt(0).toUpperCase() + word.slice(1) : word))
    .join(' ');
}

function EdBoardCard({
  entry,
  busy,
  now,
  apiFetch,
  onAssign,
  onDisposition,
}: {
  entry: EdBoardEntryView;
  busy: boolean;
  now: number;
  apiFetch?: ApiFetch;
  onAssign?: (entry: EdBoardEntryView, doctorId: string, nurseId: string) => void;
  onDisposition?: (entry: EdBoardEntryView, disposition: string) => void;
}) {
  const [doctorId, setDoctorId] = useState(entry.doctorId ?? '');
  const [nurseId, setNurseId] = useState(entry.nurseId ?? '');
  const [doctor, setDoctor] = useState<{ id: string; label: string; subtitle?: string | null } | null>(null);
  const [nurse, setNurse] = useState<{ id: string; label: string; subtitle?: string | null } | null>(null);
  const minutes = minutesInEd(entry.arrivedAt, now);

  return (
    <div
      style={{
        border: '1px solid var(--sq-border, #e4e7ec)',
        borderRadius: 8,
        padding: 10,
        background: 'var(--sq-surface, #fff)',
        display: 'grid',
        gap: 6,
      }}
    >
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 6 }}>
        <strong style={{ fontSize: 14 }}>
          {entry.patientName?.trim() || (entry.patientId ? entry.patientId.slice(0, 8) : 'Unnamed patient')}
        </strong>
        <Badge variant={statusTone[entry.status] ?? 'neutral'}>{statusLabel(entry.status)}</Badge>
      </div>
      <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
        {entry.cubicleOrBed ? `Bed ${entry.cubicleOrBed} · ` : ''}
        {minutes === null ? 'Time in ED unknown' : `${minutes}m in ED`}
      </div>
      <div style={{ fontSize: 12 }}>
        Doctor: {entry.doctorId ? 'Assigned' : 'Unassigned'} · Nurse: {entry.nurseId ? 'Assigned' : 'Unassigned'}
      </div>
      {onAssign ? (
        <div style={{ display: 'grid', gap: 6 }}>
          {apiFetch ? (
            <>
              <EntityPicker
                apiFetch={apiFetch}
                kind="doctors"
                label="Assign doctor"
                value={doctor}
                onChange={(option) => {
                  setDoctor(option);
                  setDoctorId(option?.id ?? '');
                }}
              />
              <EntityPicker
                apiFetch={apiFetch}
                kind="staff"
                label="Assign nurse"
                value={nurse}
                onChange={(option) => {
                  setNurse(option);
                  setNurseId(option?.id ?? '');
                }}
              />
            </>
          ) : (
            <>
              <Input label="Doctor" value={doctorId} onChange={(e) => setDoctorId(e.target.value)} />
              <Input label="Nurse" value={nurseId} onChange={(e) => setNurseId(e.target.value)} />
            </>
          )}
          <Button
            size="sm"
            variant="outline"
            disabled={busy || (!doctorId.trim() && !nurseId.trim())}
            onClick={() => onAssign(entry, doctorId.trim(), nurseId.trim())}
          >
            Assign
          </Button>
        </div>
      ) : null}
      {onDisposition ? (
        <div style={{ display: 'flex', gap: 4, flexWrap: 'wrap' }}>
          {QUICK_DISPOSITIONS.map((disposition) => (
            <Button
              key={disposition}
              size="sm"
              variant={disposition === 'ADMIT' ? 'primary' : 'outline'}
              disabled={busy}
              onClick={() => onDisposition(entry, disposition)}
            >
              {disposition === 'ADMIT'
                ? 'Admit'
                : disposition === 'DISCHARGE'
                  ? 'Discharge'
                  : disposition === 'TRANSFER'
                    ? 'Transfer'
                    : 'LAMA'}
            </Button>
          ))}
        </div>
      ) : null}
    </div>
  );
}

export function EdBoard({
  entries,
  busyId,
  now = Date.now(),
  apiFetch,
  onAssign,
  onDisposition,
}: {
  entries: EdBoardEntryView[];
  busyId?: string | null;
  now?: number;
  apiFetch?: ApiFetch;
  onAssign?: (entry: EdBoardEntryView, doctorId: string, nurseId: string) => void;
  onDisposition?: (entry: EdBoardEntryView, disposition: string) => void;
}) {
  return (
    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 12 }}>
      {TRIAGE_COLUMNS.map((color) => {
        const columnEntries = entries.filter((entry) => entry.triageColor?.toUpperCase() === color);
        return (
          <section
            key={color}
            aria-label={`${color} triage column`}
            style={{
              border: '1px solid var(--sq-border, #e4e7ec)',
              borderTop: `4px solid ${columnTone[color]}`,
              borderRadius: 8,
              padding: 10,
              display: 'grid',
              gap: 8,
              alignContent: 'start',
            }}
          >
            <header style={{ display: 'flex', justifyContent: 'space-between', fontSize: 13, fontWeight: 600 }}>
              <span>{color}</span>
              <span>{columnEntries.length}</span>
            </header>
            {columnEntries.length === 0 ? (
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>No patients</div>
            ) : null}
            {columnEntries.map((entry) => (
              <EdBoardCard
                key={entry.id}
                entry={entry}
                busy={busyId === entry.id}
                now={now}
                apiFetch={apiFetch}
                onAssign={onAssign}
                onDisposition={onDisposition}
              />
            ))}
          </section>
        );
      })}
    </div>
  );
}
