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
  t,
} from '@squamed/ui';
import type { BadgeVariant } from '@squamed/ui';
import { useOptionalAuth } from '@squamed/auth';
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
  const s = status.toLowerCase();
  if (s === 'completed') return 'success';
  if (s === 'in_progress' || s === 'scheduled') return 'information';
  if (s === 'cancelled') return 'critical';
  return 'neutral';
}

/** Therapy: referrals, sessions and outcome. */
export function TherapyWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const auth = useOptionalAuth();
  const therapistId = auth?.user?.userId ?? '';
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

  async function post(path: string, body: unknown, done: string): Promise<boolean> {
    setBusy(path);
    setError(null);
    try {
      await apiFetch(path, { method: 'POST', body: JSON.stringify(body) });
      setNotice(done);
      await load();
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : done);
      return false;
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

  const [scheduleTarget, setScheduleTarget] = useState<Referral | null>(null);
  const [scheduleAt, setScheduleAt] = useState('');

  async function scheduleReferral() {
    if (!scheduleTarget || !scheduleAt || !therapistId) return;
    const ok = await post(
      `/allied/referrals/${scheduleTarget.id}/schedule`,
      { scheduledAt: new Date(scheduleAt).toISOString(), therapistId },
      'Therapy scheduled',
    );
    if (ok) {
      setScheduleTarget(null);
      setScheduleAt('');
    }
  }

  async function signSession(referral: Referral) {
    setBusy(`sign-${referral.id}`);
    setError(null);
    try {
      const detail = await apiFetch<{ sessions: Array<{ id: string; status: string }> }>(`/allied/referrals/${referral.id}`);
      const unsigned = [...(detail.sessions ?? [])].reverse().find((session) => session.status !== 'SIGNED');
      if (!unsigned) {
        setError('No unsigned session to sign.');
        return;
      }
      await apiFetch(`/allied/referrals/${referral.id}/sessions/${unsigned.id}/sign`, { method: 'POST', body: '{}' });
      setNotice('Session signed');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to sign the session');
    } finally {
      setBusy(null);
    }
  }

  const [completeTarget, setCompleteTarget] = useState<Referral | null>(null);
  const [outcome, setOutcome] = useState('');

  async function complete() {
    if (!completeTarget) return;
    const ok = await post(`/allied/referrals/${completeTarget.id}/complete`, { outcome }, 'Referral completed');
    if (ok) {
      setCompleteTarget(null);
      setOutcome('');
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Therapy')}
        description={t('Allied health referrals, sessions and outcome.')}
        actions={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => void load()}>
              {t('Refresh')}
            </Button>
            <Can anyOf="allied:write:therapy">
              <Button onClick={() => setNewOpen(true)}>{t('New referral')}</Button>
            </Can>
          </div>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <ContentPanel>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>{t('Patient')}</TableHead>
              <TableHead>{t('Discipline')}</TableHead>
              <TableHead>{t('Reason')}</TableHead>
              <TableHead>Sessions</TableHead>
              <TableHead>{t('Status')}</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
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
                  <Can anyOf="allied:write:therapy">
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      {referral.status.toLowerCase() === 'referred' ? (
                        <Button
                          size="sm"
                          variant="outline"
                          disabled={Boolean(busy)}
                          onClick={() => {
                            setScheduleAt('');
                            setScheduleTarget(referral);
                          }}
                        >
                          {t('Schedule')}
                        </Button>
                      ) : null}
                      {referral.status.toLowerCase() === 'scheduled' ? (
                        <Button
                          size="sm"
                          variant="outline"
                          disabled={Boolean(busy)}
                          onClick={() => void post(`/allied/referrals/${referral.id}/start`, {}, 'Therapy started')}
                        >
                          {t('Start')}
                        </Button>
                      ) : null}
                      {referral.status.toLowerCase() === 'in_progress' ? (
                        <>
                          <Button
                            size="sm"
                            variant="outline"
                            disabled={Boolean(busy)}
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
                          <Button size="sm" variant="outline" disabled={Boolean(busy)} onClick={() => void signSession(referral)}>
                            Sign session
                          </Button>
                          <Button size="sm" disabled={Boolean(busy)} onClick={() => setCompleteTarget(referral)}>
                            {t('Complete')}
                          </Button>
                        </>
                      ) : null}
                    </div>
                  </Can>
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
              {t('Cancel')}
            </Button>
            <Button loading={busy === 'new'} disabled={!patient || !reason} onClick={() => void refer()}>
              {t('Refer')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
            <div style={{ flex: 1 }}>
              <Input label={t('Patient search')} value={query} onChange={(e) => setQuery(e.target.value)} placeholder={t('Name, MRN or phone')} />
            </div>
            <Button variant="outline" onClick={() => void searchPatients()}>
              {t('Search')}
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
          <Select label={t('Discipline')} value={discipline} onChange={(e) => setDiscipline(e.target.value)}>
            <option value="PHYSIO">Physiotherapy</option>
            <option value="OT">Occupational therapy</option>
            <option value="SPEECH">Speech therapy</option>
            <option value="REHAB">Rehabilitation</option>
          </Select>
          <Input label={t('Reason')} value={reason} onChange={(e) => setReason(e.target.value)} />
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
              {t('Cancel')}
            </Button>
            <Button loading={Boolean(busy)} disabled={!outcome} onClick={() => void complete()}>
              {t('Complete')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input label={t('Outcome')} value={outcome} onChange={(e) => setOutcome(e.target.value)} placeholder="e.g. independent mobility" />
        </Stack>
      </Modal>

      <Modal
        open={Boolean(scheduleTarget)}
        onClose={() => setScheduleTarget(null)}
        title="Schedule therapy"
        description={scheduleTarget ? `${scheduleTarget.discipline} — ${scheduleTarget.reason}` : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setScheduleTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button
              loading={Boolean(busy)}
              disabled={!scheduleAt || !therapistId}
              onClick={() => void scheduleReferral()}
            >
              {t('Schedule')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input label="Session date/time" type="datetime-local" value={scheduleAt} onChange={(e) => setScheduleAt(e.target.value)} />
          {!therapistId ? (
            <StatusIndicator tone="warning" label="Sign in as a therapist to schedule this referral." />
          ) : null}
        </Stack>
      </Modal>
    </div>
  );
}
