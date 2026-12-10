'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  Modal,
  PageHeader,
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
import type { BadgeVariant } from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

interface Referral {
  id: string;
  patientId: string;
  discipline: string;
  reason: string;
  status: string;
  sessionsPlanned: number;
  scheduledAt: string | null;
  outcome: string | null;
}

interface PatientSummary {
  id: string;
  firstName: string | null;
  lastName: string | null;
  mrn: string | null;
}

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

const fullName = (p: PatientSummary | null | undefined) =>
  p ? [p.firstName, p.lastName].filter(Boolean).join(' ') || p.mrn || p.id : '';

function statusTone(status: string): BadgeVariant {
  if (status === 'completed') return 'success';
  if (status === 'in_progress' || status === 'scheduled') return 'information';
  if (status === 'cancelled') return 'critical';
  return 'neutral';
}

/** Therapy: referrals, sessions and outcome. */
export function TherapyWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [referrals, setReferrals] = useState<Referral[]>([]);
  const [names, setNames] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      setReferrals((await apiFetch<Referral[]>('/allied/referrals')) ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load referrals');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  // Realtime: another seat's write repaints this screen without waiting for a reload.
  useRealtimeRefresh(['encounter', 'nursing', 'admission'], load);

  useEffect(() => {
    const ids = [...new Set(referrals.map((r) => r.patientId))].filter((id) => id && !names[id]);
    if (ids.length === 0) return;
    let cancelled = false;
    void Promise.all(
      ids.slice(0, 20).map((id) =>
        apiFetch<PatientSummary>(`/patients/${id}`)
          .then((p) => [id, fullName(p)] as const)
          .catch(() => [id, id.slice(0, 8)] as const),
      ),
    ).then((pairs) => {
      if (!cancelled) setNames((current) => ({ ...current, ...Object.fromEntries(pairs) }));
    });
    return () => {
      cancelled = true;
    };
  }, [apiFetch, referrals, names]);

  async function post(path: string, body: unknown, done: string) {
    setBusy(path);
    setError(null);
    try {
      await apiFetch(path, { method: 'POST', body: JSON.stringify(body) });
      setNotice(done);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : done);
    } finally {
      setBusy(null);
    }
  }

  const [newOpen, setNewOpen] = useState(false);
  const [query, setQuery] = useState('');
  const [results, setResults] = useState<PatientSummary[]>([]);
  const [patient, setPatient] = useState<PatientSummary | null>(null);
  const [discipline, setDiscipline] = useState('PHYSIO');
  const [reason, setReason] = useState('');
  const [sessions, setSessions] = useState('4');

  async function searchPatients() {
    if (query.trim().length < 2) return setResults([]);
    try {
      setResults((await apiFetch<PatientSummary[]>(`/patients?query=${encodeURIComponent(query.trim())}&size=8`)) ?? []);
    } catch {
      setResults([]);
    }
  }

  async function refer() {
    if (!patient) return;
    setBusy('new');
    try {
      await apiFetch('/allied/referrals', {
        method: 'POST',
        body: JSON.stringify({
          patientId: patient.id,
          discipline,
          reason,
          sessionsPlanned: Number(sessions) || 4,
        }),
      });
      setNewOpen(false);
      setPatient(null);
      setQuery('');
      setResults([]);
      setReason('');
      setNotice('Referral created');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to create the referral');
    } finally {
      setBusy(null);
    }
  }

  const [completeTarget, setCompleteTarget] = useState<Referral | null>(null);
  const [outcome, setOutcome] = useState('');

  async function complete() {
    if (!completeTarget) return;
    await post(`/allied/referrals/${completeTarget.id}/complete`, { outcome }, 'Referral completed');
    setCompleteTarget(null);
    setOutcome('');
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title="Therapy"
        description="Allied health referrals, sessions and outcome."
        actions={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => void load()}>
              Refresh
            </Button>
            <Can anyOf="allied:write:therapy">
              <Button onClick={() => setNewOpen(true)}>New referral</Button>
            </Can>
          </div>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <ContentPanel>
        <Table>
          <TableHead>
            <TableRow>
              <TableHeader>Patient</TableHeader>
              <TableHeader>Discipline</TableHeader>
              <TableHeader>Reason</TableHeader>
              <TableHeader>Sessions</TableHeader>
              <TableHeader>Status</TableHeader>
              <TableHeader />
            </TableRow>
          </TableHead>
          <TableBody>
            {referrals.length === 0 ? (
              <TableRow>
                <TableCell colSpan={6}>No referrals.</TableCell>
              </TableRow>
            ) : null}
            {referrals.map((referral) => (
              <TableRow key={referral.id}>
                <TableCell>{names[referral.patientId] ?? referral.patientId.slice(0, 8)}</TableCell>
                <TableCell>{referral.discipline}</TableCell>
                <TableCell>{referral.reason}</TableCell>
                <TableCell>{referral.sessionsPlanned}</TableCell>
                <TableCell>
                  <Badge variant={statusTone(referral.status)}>{referral.status}</Badge>
                </TableCell>
                <TableCell>
                  <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                    <Button size="sm" variant="outline" disabled={busy === referral.id} onClick={() => void post(`/allied/referrals/${referral.id}/start`, {}, 'Therapy started')}>
                      Start
                    </Button>
                    <Button
                      size="sm"
                      variant="outline"
                      disabled={busy === referral.id}
                      onClick={() =>
                        void post(
                          `/allied/referrals/${referral.id}/sessions`,
                          { sessionAt: new Date().toISOString(), durationMinutes: 45, notes: 'Therapy session' },
                          'Session recorded',
                        )
                      }
                    >
                      Add session
                    </Button>
                    <Button size="sm" disabled={busy === referral.id} onClick={() => setCompleteTarget(referral)}>
                      Complete
                    </Button>
                  </div>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>

      <Modal
        open={newOpen}
        onClose={() => setNewOpen(false)}
        title="New therapy referral"
        footer={
          <>
            <Button variant="outline" onClick={() => setNewOpen(false)}>
              Cancel
            </Button>
            <Button loading={busy === 'new'} disabled={!patient || !reason} onClick={() => void refer()}>
              Refer
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
            <div style={{ flex: 1 }}>
              <Input label="Patient search" value={query} onChange={(e) => setQuery(e.target.value)} placeholder="Name, MRN or phone" />
            </div>
            <Button variant="outline" onClick={() => void searchPatients()}>
              Search
            </Button>
          </div>
          {results.length > 0 ? (
            <div style={{ display: 'grid', gap: 6 }}>
              {results.map((p) => (
                <Button key={p.id} variant={patient?.id === p.id ? 'primary' : 'outline'} onClick={() => setPatient(p)}>
                  {fullName(p)} · {p.mrn ?? p.id.slice(0, 8)}
                </Button>
              ))}
            </div>
          ) : null}
          <Select label="Discipline" value={discipline} onChange={(e) => setDiscipline(e.target.value)}>
            <option value="PHYSIO">Physiotherapy</option>
            <option value="OT">Occupational therapy</option>
            <option value="SPEECH">Speech therapy</option>
            <option value="REHAB">Rehabilitation</option>
          </Select>
          <Input label="Reason" value={reason} onChange={(e) => setReason(e.target.value)} />
          <Input label="Sessions planned" type="number" value={sessions} onChange={(e) => setSessions(e.target.value)} />
        </Stack>
      </Modal>

      <Modal
        open={Boolean(completeTarget)}
        onClose={() => setCompleteTarget(null)}
        title="Complete referral"
        footer={
          <>
            <Button variant="outline" onClick={() => setCompleteTarget(null)}>
              Cancel
            </Button>
            <Button loading={Boolean(busy)} disabled={!outcome} onClick={() => void complete()}>
              Complete
            </Button>
          </>
        }
      >
        <Input label="Outcome" value={outcome} onChange={(e) => setOutcome(e.target.value)} placeholder="e.g. independent mobility" />
      </Modal>
    </div>
  );
}
