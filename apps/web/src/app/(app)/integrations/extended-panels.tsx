'use client';

import { useCallback, useEffect, useState } from 'react';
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
  Textarea,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { PatientPicker, type PatientOption } from '@/components/patient-picker';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

interface Concept {
  system: string;
  code: string;
  display: string;
  description: string | null;
}

export function TerminologyPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [systems, setSystems] = useState<Array<{ system: string; concepts: number }>>([]);
  const [system, setSystem] = useState('');
  const [query, setQuery] = useState('');
  const [rows, setRows] = useState<Concept[]>([]);
  const [metadata, setMetadata] = useState<Record<string, unknown> | null>(null);
  const [smart, setSmart] = useState<Record<string, unknown> | null>(null);
  const [error, setError] = useState<string | null>(null);

  const search = useCallback(async () => {
    try {
      const params = new URLSearchParams();
      if (query.trim()) params.set('q', query.trim());
      if (system) params.set('system', system);
      const data = await apiFetch<Concept[]>(`/interop/terminology/search?${params.toString()}`);
      setRows(Array.isArray(data) ? data : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Terminology search failed');
    }
  }, [apiFetch, query, system]);

  useEffect(() => {
    void apiFetch<Array<{ system: string; concepts: number }>>('/interop/terminology/systems')
      .then((data) => setSystems(Array.isArray(data) ? data : []))
      .catch(() => setSystems([]));
    void search();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [apiFetch]);

  async function loadMetadata() {
    try {
      const [cap, cfg] = await Promise.all([
        apiFetch<Record<string, unknown>>('/fhir/metadata'),
        apiFetch<Record<string, unknown>>('/fhir/.well-known/smart-configuration'),
      ]);
      setMetadata(cap);
      setSmart(cfg);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not load FHIR metadata');
    }
  }

  return (
    <Stack gap={16}>
      {error && <StatusIndicator tone="critical" label={error} />}
      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Terminology services (SNOMED / LOINC / ICD / CPT)</h2>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end', marginBottom: 12 }}>
          <label style={{ display: 'grid', gap: 4, fontSize: 12 }}>
            System
            <Select aria-label="Terminology system" value={system} onChange={(e) => setSystem(e.target.value)}>
              <option value="">All systems</option>
              {systems.map((s) => (
                <option key={s.system} value={s.system}>
                  {s.system} ({s.concepts})
                </option>
              ))}
            </Select>
          </label>
          <label style={{ display: 'grid', gap: 4, fontSize: 12, flex: 1, minWidth: 220 }}>
            Search
            <Input
              aria-label="Search terminology"
              value={query}
              placeholder="e.g. diabetes, 4548-4, I10"
              onChange={(e) => setQuery(e.target.value)}
              onKeyDown={(e) => {
                if (e.key === 'Enter') void search();
              }}
            />
          </label>
          <Button onClick={() => void search()}>Search</Button>
          <Button variant="outline" onClick={() => void loadMetadata()}>
            FHIR / SMART metadata
          </Button>
        </div>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>System</TableHead>
              <TableHead>Code</TableHead>
              <TableHead>Display</TableHead>
              <TableHead>Description</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {rows.length === 0 && (
              <TableRow>
                <TableCell colSpan={4}>No concepts found.</TableCell>
              </TableRow>
            )}
            {rows.map((row) => (
              <TableRow key={`${row.system}-${row.code}`}>
                <TableCell>
                  <Badge variant="information">{row.system}</Badge>
                </TableCell>
                <TableCell>
                  <code>{row.code}</code>
                </TableCell>
                <TableCell>{row.display}</TableCell>
                <TableCell>{row.description ?? '-'}</TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>

      {(metadata || smart) && (
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>SMART on FHIR discovery</h2>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(260px, 1fr))', gap: 12 }}>
            <div>
              <strong style={{ fontSize: 13 }}>CapabilityStatement</strong>
              <pre style={{ overflow: 'auto', fontSize: 12, maxHeight: 260, background: 'var(--sq-surface)', padding: 10, borderRadius: 8 }}>
                {JSON.stringify(metadata, null, 2)}
              </pre>
            </div>
            <div>
              <strong style={{ fontSize: 13 }}>SMART configuration</strong>
              <pre style={{ overflow: 'auto', fontSize: 12, maxHeight: 260, background: 'var(--sq-surface)', padding: 10, borderRadius: 8 }}>
                {JSON.stringify(smart, null, 2)}
              </pre>
            </div>
          </div>
        </ContentPanel>
      )}
    </Stack>
  );
}

interface HieExchange {
  id: string;
  patientId: string;
  direction: string;
  exchangeType: string;
  peer: string;
  status: string;
  externalRef: string | null;
  attempts: number;
  payloadSummary: string | null;
  createdAt: string | null;
}

export function HiePanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [rows, setRows] = useState<HieExchange[]>([]);
  const [patient, setPatient] = useState<PatientOption | null>(null);
  const [form, setForm] = useState({ exchangeType: 'DISCHARGE_SUMMARY', peer: '', payloadSummary: '' });
  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const data = await apiFetch<HieExchange[]>('/interop/hie/exchanges');
      setRows(Array.isArray(data) ? data : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load HIE exchanges');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  async function create() {
    if (!patient) {
      setError('Choose a patient first.');
      return;
    }
    setBusy('create');
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/interop/hie/exchanges', {
        method: 'POST',
        body: JSON.stringify({
          patientId: patient.id,
          direction: 'OUTBOUND',
          exchangeType: form.exchangeType,
          peer: form.peer,
          payloadSummary: form.payloadSummary || null,
        }),
      });
      setForm({ exchangeType: form.exchangeType, peer: form.peer, payloadSummary: '' });
      setNotice('HIE exchange record queued.');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not create exchange');
    } finally {
      setBusy(null);
    }
  }

  async function act(id: string, action: 'dispatch' | 'ack') {
    setBusy(id);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(`/interop/hie/exchanges/${id}/${action}`, { method: 'POST', body: '{}' });
      setNotice(action === 'dispatch' ? 'Exchange dispatched.' : 'Exchange acknowledged.');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Action failed');
    } finally {
      setBusy(null);
    }
  }

  return (
    <Stack gap={16}>
      {error && <StatusIndicator tone="critical" label={error} />}
      {notice && <StatusIndicator tone="success" label={notice} />}
      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>HIE exchange records</h2>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Patient</TableHead>
              <TableHead>Type</TableHead>
              <TableHead>Peer</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Attempts</TableHead>
              <TableHead>Reference</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {rows.length === 0 && (
              <TableRow>
                <TableCell colSpan={7}>No HIE exchanges yet.</TableCell>
              </TableRow>
            )}
            {rows.map((row) => (
              <TableRow key={row.id}>
                <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                <TableCell>{row.exchangeType}</TableCell>
                <TableCell>{row.peer}</TableCell>
                <TableCell>
                  <Badge variant={row.status === 'ACKNOWLEDGED' ? 'success' : row.status === 'SENT' ? 'information' : 'warning'}>
                    {row.status}
                  </Badge>
                </TableCell>
                <TableCell>{row.attempts}</TableCell>
                <TableCell>{row.externalRef ?? '-'}</TableCell>
                <TableCell>
                  <Can anyOf="integration:manage:hie">
                    <div style={{ display: 'flex', gap: 6 }}>
                      {row.status === 'QUEUED' && (
                        <Button size="sm" disabled={busy === row.id} onClick={() => void act(row.id, 'dispatch')}>
                          Dispatch
                        </Button>
                      )}
                      {row.status === 'SENT' && (
                        <Button size="sm" variant="outline" disabled={busy === row.id} onClick={() => void act(row.id, 'ack')}>
                          Acknowledge
                        </Button>
                      )}
                    </div>
                  </Can>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>

      <Can anyOf="integration:manage:hie">
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record an outbound exchange</h2>
          <div style={{ display: 'grid', gap: 10 }}>
            <PatientPicker apiFetch={apiFetch} value={patient} onSelect={setPatient} onClear={() => setPatient(null)} label="Patient" />
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
              <label style={{ display: 'grid', gap: 4, fontSize: 12 }}>
                Exchange type
                <Select aria-label="Exchange type" value={form.exchangeType} onChange={(e) => setForm({ ...form, exchangeType: e.target.value })}>
                  {['ADT', 'DISCHARGE_SUMMARY', 'LAB_RESULT', 'RADIOLOGY_REPORT', 'PRESCRIPTION', 'REFERRAL', 'CONSENT', 'OTHER'].map((type) => (
                    <option key={type} value={type}>
                      {type}
                    </option>
                  ))}
                </Select>
              </label>
              <label style={{ display: 'grid', gap: 4, fontSize: 12 }}>
                Peer / HIE node
                <Input value={form.peer} onChange={(e) => setForm({ ...form, peer: e.target.value })} placeholder="e.g. State HIE" />
              </label>
            </div>
            <Textarea
              rows={2}
              value={form.payloadSummary}
              placeholder="Payload summary"
              onChange={(e) => setForm({ ...form, payloadSummary: e.target.value })}
            />
            <div>
              <Button disabled={busy === 'create' || !form.peer.trim() || !patient} onClick={() => void create()}>
                Queue exchange
              </Button>
            </div>
          </div>
        </ContentPanel>
      </Can>
    </Stack>
  );
}

export function ReliabilityPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [outboxStatus, setOutboxStatus] = useState('');
  const [outbox, setOutbox] = useState<Array<Record<string, unknown>>>([]);
  const [dlq, setDlq] = useState<Array<Record<string, unknown>>>([]);
  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const query = outboxStatus ? `?status=${encodeURIComponent(outboxStatus)}&limit=50` : '?limit=50';
      const [out, dead] = await Promise.all([
        apiFetch<Array<Record<string, unknown>>>(`/interop/reliability/outbox${query}`),
        apiFetch<Array<Record<string, unknown>>>('/interop/reliability/dlq?limit=50'),
      ]);
      setOutbox(Array.isArray(out) ? out : []);
      setDlq(Array.isArray(dead) ? dead : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load reliability queue');
    }
  }, [apiFetch, outboxStatus]);

  useEffect(() => {
    void load();
  }, [load]);

  async function replayOutbox(eventId?: string) {
    setBusy(eventId ?? 'all');
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<{ requeued?: number }>('/interop/reliability/outbox/replay', {
        method: 'POST',
        body: JSON.stringify({ eventId: eventId ?? null }),
      });
      setNotice(`Requeued ${result?.requeued ?? 0} outbox event(s).`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Replay failed');
    } finally {
      setBusy(null);
    }
  }

  async function replayDlq(id: string) {
    setBusy(id);
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<{ ok?: boolean; status?: string }>(`/interop/reliability/dlq/${id}/replay`, {
        method: 'POST',
        body: '{}',
      });
      setNotice(`DLQ replay: ${result?.status ?? 'done'}${result?.ok === false ? ' (failed)' : ''}`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'DLQ replay failed');
    } finally {
      setBusy(null);
    }
  }

  return (
    <Stack gap={16}>
      {error && <StatusIndicator tone="critical" label={error} />}
      {notice && <StatusIndicator tone="success" label={notice} />}
      <ContentPanel>
        <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, flexWrap: 'wrap', marginBottom: 10 }}>
          <h2 style={{ margin: 0, fontSize: 16 }}>Event outbox (retry queue)</h2>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <Select aria-label="Outbox status" value={outboxStatus} onChange={(e) => setOutboxStatus(e.target.value)}>
              <option value="">All statuses</option>
              <option value="PENDING">PENDING</option>
              <option value="DISPATCHING">DISPATCHING</option>
              <option value="FAILED">FAILED</option>
              <option value="SENT">SENT</option>
            </Select>
            <Button variant="outline" onClick={() => void load()}>
              Refresh
            </Button>
            <Can anyOf="integration:manage:reliability">
              <Button disabled={busy === 'all'} onClick={() => void replayOutbox()}>
                Replay all FAILED
              </Button>
            </Can>
          </div>
        </div>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Event</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Attempts</TableHead>
              <TableHead>Last error</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {outbox.length === 0 && (
              <TableRow>
                <TableCell colSpan={5}>Outbox is empty.</TableCell>
              </TableRow>
            )}
            {outbox.map((row) => (
              <TableRow key={String(row.id)}>
                <TableCell>{String(row.eventType ?? '-')}</TableCell>
                <TableCell>
                  <Badge variant={String(row.status) === 'SENT' ? 'success' : String(row.status) === 'FAILED' ? 'critical' : 'warning'}>
                    {String(row.status)}
                  </Badge>
                </TableCell>
                <TableCell>
                  {String(row.attempts ?? 0)} / {String(row.maxAttempts ?? 8)}
                </TableCell>
                <TableCell>{String(row.lastError ?? '-')}</TableCell>
                <TableCell>
                  {String(row.status) === 'FAILED' && (
                    <Can anyOf="integration:manage:reliability">
                      <Button size="sm" disabled={busy === String(row.eventId)} onClick={() => void replayOutbox(String(row.eventId))}>
                        Replay
                      </Button>
                    </Can>
                  )}
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Dead-letter queue (integration errors)</h2>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Integration</TableHead>
              <TableHead>Message</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Replays</TableHead>
              <TableHead>Error</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {dlq.length === 0 && (
              <TableRow>
                <TableCell colSpan={6}>DLQ is empty.</TableCell>
              </TableRow>
            )}
            {dlq.map((row) => (
              <TableRow key={String(row.id)}>
                <TableCell>{String(row.integration ?? '-')}</TableCell>
                <TableCell>{String(row.messageType ?? '-')}</TableCell>
                <TableCell>
                  <Badge variant={String(row.status) === 'REPLAYED' ? 'success' : 'warning'}>{String(row.status)}</Badge>
                </TableCell>
                <TableCell>{String(row.replayCount ?? 0)}</TableCell>
                <TableCell>{String(row.error ?? '-').slice(0, 80)}</TableCell>
                <TableCell>
                  <Can anyOf="integration:manage:reliability">
                    <Button size="sm" disabled={busy === String(row.id)} onClick={() => void replayDlq(String(row.id))}>
                      Replay
                    </Button>
                  </Can>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>
    </Stack>
  );
}
