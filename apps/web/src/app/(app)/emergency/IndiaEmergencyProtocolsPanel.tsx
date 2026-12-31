'use client';

import { statusLabel } from '@/lib/labels';

import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  Select,
  Stack,
  StatusIndicator,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { EntityPicker } from '@/components/ux/entity-picker';
import type { PickerOption } from '@/components/pickers/types';
import { humanizeLabel } from '@/lib/labels';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

function PatientPicker({
  apiFetch,
  value,
  onChange,
}: {
  apiFetch: ApiFetch;
  value: string;
  onChange: (patientId: string) => void;
}) {
  const [selected, setSelected] = useState<PickerOption | null>(null);
  useEffect(() => {
    if (!value) setSelected(null);
  }, [value]);
  return (
    <EntityPicker
      apiFetch={apiFetch}
      kind="patients"
      label="Patient"
      value={selected}
      onChange={(option) => {
        setSelected(option);
        onChange(option?.id ?? '');
      }}
    />
  );
}

export interface ProtocolStep {
  step: number;
  title: string;
  detail: string;
  critical: boolean;
}

export interface IndiaProtocolTemplate {
  code: string;
  name: string;
  category: string;
  description: string | null;
  steps: ProtocolStep[];
  firstLineDrugs: string[];
  escalation: string | null;
  isActive: boolean;
  sortOrder: number;
}

export interface IndiaProtocolApplication {
  id: string;
  hospitalId: string | null;
  registrationId: string | null;
  patientId: string | null;
  protocolCode: string;
  status: string;
  stepsCompleted: number[];
  appliedBy: string | null;
  appliedAt: string | null;
  completedAt: string | null;
  notes: string | null;
  template: IndiaProtocolTemplate | null;
}

const WRITE_PERMS = ['emergency:write:india_protocol', 'emergency:manage:india_protocol'];
const asList = <T,>(value: unknown): T[] => (Array.isArray(value) ? (value as T[]) : []);
const fmt = (value: string | null | undefined) => (value ? new Date(value).toLocaleString() : '—');

export function IndiaEmergencyProtocolsPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [protocols, setProtocols] = useState<IndiaProtocolTemplate[]>([]);
  const [applications, setApplications] = useState<IndiaProtocolApplication[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [protocolCode, setProtocolCode] = useState('');
  const [registrationId, setRegistrationId] = useState('');
  const [patientId, setPatientId] = useState('');
  const [notes, setNotes] = useState('');

  const load = useCallback(async () => {
    try {
      const [templates, apps] = await Promise.all([
        apiFetch<unknown>('/emergency/india/protocols'),
        apiFetch<unknown>('/emergency/india/applications'),
      ]);
      setProtocols(asList<IndiaProtocolTemplate>(templates));
      setApplications(asList<IndiaProtocolApplication>(apps));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load India emergency protocols');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  const grouped = useMemo(() => {
    const map = new Map<string, IndiaProtocolTemplate[]>();
    protocols.forEach((p) => {
      const key = p.category || 'general';
      map.set(key, [...(map.get(key) ?? []), p]);
    });
    return [...map.entries()];
  }, [protocols]);

  async function mutate(path: string, method: string, body: unknown, message: string) {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(path, { method, body: JSON.stringify(body ?? {}) });
      setNotice(message);
      await load();
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : message);
      return false;
    } finally {
      setBusy(false);
    }
  }

  async function applyProtocol() {
    if (!protocolCode) return;
    if (!registrationId.trim() && !patientId.trim()) {
      setError('Enter a registration ID or patient ID before applying a protocol.');
      return;
    }
    const ok = await mutate(
      `/emergency/india/protocols/${encodeURIComponent(protocolCode)}/apply`,
      'POST',
      {
        registrationId: registrationId.trim() || undefined,
        patientId: patientId.trim() || undefined,
        notes: notes.trim() || undefined,
      },
      'Protocol applied',
    );
    if (ok) {
      setRegistrationId('');
      setPatientId('');
      setNotes('');
    }
  }

  async function toggleStep(app: IndiaProtocolApplication, step: number, completed: boolean) {
    await mutate(
      `/emergency/india/applications/${app.id}/step`,
      'PATCH',
      { step, completed },
      `Step ${step} ${completed ? 'completed' : 'reopened'}`,
    );
  }

  return (
    <ContentPanel>
      <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>India emergency protocols</h2>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <Can anyOf={WRITE_PERMS}>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
            <Select label="Protocol" value={protocolCode} onChange={(e) => setProtocolCode(e.target.value)}>
              <option value="">Choose protocol</option>
              {protocols.map((p) => (
                <option key={p.code} value={p.code}>
                  {p.name}
                </option>
              ))}
            </Select>
            <Input
              label="Registration ID"
              value={registrationId}
              onChange={(e) => setRegistrationId(e.target.value)}
              placeholder="ED registration UUID (optional)"
            />
            <PatientPicker apiFetch={apiFetch} value={patientId} onChange={setPatientId} />
            <Input
              label="Application notes"
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              placeholder="Context, time of onset, allergies"
            />
          </div>
          <div>
            <Button loading={busy} disabled={!protocolCode} onClick={() => void applyProtocol()}>
              Apply protocol
            </Button>
          </div>
        </Can>

        {grouped.length === 0 ? (
          <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No India emergency protocols configured.</span>
        ) : null}

        {grouped.map(([category, items]) => (
          <div key={category}>
            <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>{humanizeLabel(category)}</h3>
            <div style={{ display: 'grid', gap: 10 }}>
              {items.map((p) => (
                <div key={p.code} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 12 }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, flexWrap: 'wrap' }}>
                    <strong>{p.name}</strong>
                    <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{p.code}</span>
                  </div>
                  {p.description ? <div style={{ fontSize: 13, marginTop: 4 }}>{p.description}</div> : null}
                  <ol style={{ margin: '8px 0 0', paddingLeft: 20, fontSize: 13 }}>
                    {(p.steps ?? []).map((step) => (
                      <li key={step.step} style={{ marginBottom: 4 }}>
                        <strong>{step.title}</strong>
                        {step.critical ? <Badge variant="critical">critical</Badge> : null}
                        <div style={{ color: 'var(--sq-fg-muted)' }}>{step.detail}</div>
                      </li>
                    ))}
                  </ol>
                  <div style={{ marginTop: 8, display: 'flex', gap: 6, flexWrap: 'wrap', alignItems: 'center' }}>
                    <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>First-line drugs:</span>
                    {(p.firstLineDrugs ?? []).map((drug) => (
                      <Badge key={drug} variant="information">
                        {drug}
                      </Badge>
                    ))}
                  </div>
                  {p.escalation ? (
                    <div style={{ fontSize: 12, marginTop: 6 }}>
                      <strong>Escalation:</strong> {p.escalation}
                    </div>
                  ) : null}
                </div>
              ))}
            </div>
          </div>
        ))}

        <div>
          <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Applied protocols</h3>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Protocol</TableHead>
                <TableHead>Patient / registration</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Applied</TableHead>
                <TableHead>Checklist</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {applications.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No protocol applications yet.</TableCell>
                </TableRow>
              ) : null}
              {applications.map((app) => {
                const steps = app.template?.steps ?? [];
                const done = new Set(app.stepsCompleted ?? []);
                return (
                  <TableRow key={app.id}>
                    <TableCell>
                      {app.template?.name ?? app.protocolCode}
                      <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{app.protocolCode}</div>
                      {app.notes ? <div style={{ fontSize: 12 }}>{app.notes}</div> : null}
                    </TableCell>
                    <TableCell>
                      {app.patientId ? app.patientId.slice(0, 8) : '—'}
                      {app.registrationId ? (
                        <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>
                          Reg {app.registrationId.slice(0, 8)}
                        </div>
                      ) : null}
                    </TableCell>
                    <TableCell>
                      <Badge
                        variant={
                          app.status === 'COMPLETED' ? 'success' : app.status === 'CANCELLED' ? 'neutral' : 'warning'
                        }
                      >
                        {statusLabel(app.status)}
                      </Badge>
                    </TableCell>
                    <TableCell>
                      {fmt(app.appliedAt)}
                      {app.completedAt ? (
                        <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>Done {fmt(app.completedAt)}</div>
                      ) : null}
                    </TableCell>
                    <TableCell>
                      <div style={{ display: 'grid', gap: 4 }}>
                        {steps.map((step) => (
                          <label key={step.step} style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 12 }}>
                            <input
                              type="checkbox"
                              checked={done.has(step.step)}
                              disabled={busy || app.status !== 'ACTIVE'}
                              onChange={(e) => void toggleStep(app, step.step, e.target.checked)}
                            />
                            {step.step}. {step.title}
                          </label>
                        ))}
                        {steps.length === 0 ? <span style={{ fontSize: 12 }}>{done.size} steps completed</span> : null}
                      </div>
                    </TableCell>
                    <TableCell>
                      <Can anyOf={WRITE_PERMS}>
                        {app.status === 'ACTIVE' ? (
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy}
                              onClick={() =>
                                void mutate(
                                  `/emergency/india/applications/${app.id}/complete`,
                                  'POST',
                                  {},
                                  'Protocol completed',
                                )
                              }
                            >
                              Complete
                            </Button>
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy}
                              onClick={() =>
                                void mutate(
                                  `/emergency/india/applications/${app.id}/cancel`,
                                  'POST',
                                  {},
                                  'Protocol cancelled',
                                )
                              }
                            >
                              Cancel
                            </Button>
                          </div>
                        ) : null}
                      </Can>
                    </TableCell>
                  </TableRow>
                );
              })}
            </TableBody>
          </Table>
        </div>
      </Stack>
    </ContentPanel>
  );
}
