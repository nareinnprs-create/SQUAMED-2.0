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
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { statusLabel } from '@/lib/labels';

interface QueueRow {
  encounterId: string;
  patientId: string;
  doctorId?: string | null;
  startedAt?: string | null;
  diagnosisCount: number;
  assigned: boolean;
}

interface Assignment {
  id?: string;
  hospitalId?: string;
  encounterId: string;
  icdCodes: string[];
  snomedCodes: string[];
  coderId?: string | null;
  codedAt: string;
}

interface Query {
  id: string;
  encounterId: string;
  question: string;
  status: string;
  answer: string | null;
  raisedAt?: string;
  answeredAt?: string | null;
}

/** Coding codes are entered as a comma/space-separated line. */
export function parseCodes(input: string): string[] {
  const seen = new Set<string>();
  return input
    .split(/[,;\s]+/)
    .map((code) => code.trim())
    .filter((code) => {
      if (!code || seen.has(code)) return false;
      seen.add(code);
      return true;
    });
}

function shortId(value: string | null | undefined): string {
  if (!value) return '—';
  return value.length > 8 ? value.slice(0, 8) : value;
}

function formatMoment(value: string | null | undefined): string {
  if (!value) return '—';
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString();
}

export function CodingWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [queue, setQueue] = useState<QueueRow[]>([]);
  const [assignments, setAssignments] = useState<Assignment[]>([]);
  const [queries, setQueries] = useState<Query[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      const [q, a, qq] = await Promise.all([
        apiFetch<QueueRow[]>('/him/coding-queue').catch(() => [] as QueueRow[]),
        apiFetch<Assignment[]>('/him/coding-assignments').catch(() => [] as Assignment[]),
        apiFetch<Query[]>('/him/queries').catch(() => [] as Query[]),
      ]);
      setQueue(Array.isArray(q) ? q : []);
      setAssignments(Array.isArray(a) ? a : []);
      setQueries(Array.isArray(qq) ? qq : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load coding');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  // Realtime: another seat's write repaints this screen without waiting for a reload.
  useRealtimeRefresh(['encounter', 'patient'], load);

  const unassigned = queue.filter((row) => !row.assigned);

  const [assignOpen, setAssignOpen] = useState(false);
  const [assignForm, setAssignForm] = useState({ encounterId: '', icdCodes: '', snomedCodes: '' });
  const [assignError, setAssignError] = useState<string | null>(null);
  const [assignBusy, setAssignBusy] = useState(false);

  function openAssign(encounterId = '') {
    setAssignForm({ encounterId, icdCodes: '', snomedCodes: '' });
    setAssignError(null);
    setAssignOpen(true);
  }

  async function submitAssign() {
    const icdCodes = parseCodes(assignForm.icdCodes);
    const snomedCodes = parseCodes(assignForm.snomedCodes);
    if (!assignForm.encounterId || icdCodes.length === 0) {
      setAssignError('Select an encounter and enter at least one ICD-10 code.');
      return;
    }
    setAssignBusy(true);
    setAssignError(null);
    try {
      await apiFetch(`/him/encounters/${encodeURIComponent(assignForm.encounterId)}/coding`, {
        method: 'POST',
        body: JSON.stringify({ icdCodes, snomedCodes }),
      });
      setAssignOpen(false);
      setAssignForm({ encounterId: '', icdCodes: '', snomedCodes: '' });
      setNotice('Coding assignment saved');
      await load();
    } catch (e) {
      setAssignError(e instanceof Error ? e.message : 'Failed to save the coding assignment');
    } finally {
      setAssignBusy(false);
    }
  }

  const [queryOpen, setQueryOpen] = useState(false);
  const [queryForm, setQueryForm] = useState({ encounterId: '', question: '' });
  const [queryError, setQueryError] = useState<string | null>(null);
  const [queryBusy, setQueryBusy] = useState(false);

  function openQuery() {
    setQueryForm({ encounterId: '', question: '' });
    setQueryError(null);
    setQueryOpen(true);
  }

  async function submitQuery() {
    if (!queryForm.encounterId || !queryForm.question.trim()) {
      setQueryError('Select an encounter and enter a question.');
      return;
    }
    setQueryBusy(true);
    setQueryError(null);
    try {
      await apiFetch('/him/queries', {
        method: 'POST',
        body: JSON.stringify({ encounterId: queryForm.encounterId, question: queryForm.question.trim() }),
      });
      setQueryOpen(false);
      setQueryForm({ encounterId: '', question: '' });
      setNotice('Query sent to the clinician');
      await load();
    } catch (e) {
      setQueryError(e instanceof Error ? e.message : 'Failed to raise the query');
    } finally {
      setQueryBusy(false);
    }
  }

  const [answerTarget, setAnswerTarget] = useState<Query | null>(null);
  const [answer, setAnswer] = useState('');
  const [answerError, setAnswerError] = useState<string | null>(null);

  async function sendAnswer() {
    if (!answerTarget) return;
    if (!answer.trim()) {
      setAnswerError('Enter an answer.');
      return;
    }
    setBusy(true);
    setAnswerError(null);
    try {
      await apiFetch(`/him/queries/${encodeURIComponent(answerTarget.id)}/answer`, {
        method: 'POST',
        body: JSON.stringify({ answer: answer.trim() }),
      });
      setAnswerTarget(null);
      setAnswer('');
      setNotice('Query answered');
      await load();
    } catch (e) {
      setAnswerError(e instanceof Error ? e.message : 'Failed to answer the query');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Coding')}
        description={t('Coding queue, assignments and clinician queries.')}
        actions={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => void load()}>
              {t('Refresh')}
            </Button>
            <Can anyOf="him:code:encounter">
              <Button onClick={() => openAssign()} disabled={unassigned.length === 0}>
                {t('Assign coding')}
              </Button>
            </Can>
          </div>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Coding queue</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Encounter')}</TableHead>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>Diagnoses</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {queue.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={5}>Nothing to code.</TableCell>
                </TableRow>
              ) : null}
              {queue.map((row) => (
                <TableRow key={row.encounterId}>
                  <TableCell>{shortId(row.encounterId)}</TableCell>
                  <TableCell>{shortId(row.patientId)}</TableCell>
                  <TableCell>{row.diagnosisCount}</TableCell>
                  <TableCell>
                    <Badge variant={row.assigned ? 'success' : 'warning'}>{row.assigned ? 'Assigned' : 'Unassigned'}</Badge>
                  </TableCell>
                  <TableCell>
                    {!row.assigned ? (
                      <Can anyOf="him:code:encounter">
                        <Button size="sm" variant="outline" onClick={() => openAssign(row.encounterId)}>
                          {t('Assign')}
                        </Button>
                      </Can>
                    ) : null}
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Assignments</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Encounter')}</TableHead>
                <TableHead>{t('ICD-10 codes')}</TableHead>
                <TableHead>SNOMED codes</TableHead>
                <TableHead>Coder</TableHead>
                <TableHead>Coded at</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {assignments.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={5}>No coded encounters.</TableCell>
                </TableRow>
              ) : null}
              {assignments.map((assignment) => (
                <TableRow key={assignment.id ?? assignment.encounterId}>
                  <TableCell>{shortId(assignment.encounterId)}</TableCell>
                  <TableCell>{assignment.icdCodes?.join(', ') || '—'}</TableCell>
                  <TableCell>{assignment.snomedCodes?.length ? assignment.snomedCodes.join(', ') : '—'}</TableCell>
                  <TableCell>{shortId(assignment.coderId)}</TableCell>
                  <TableCell>{formatMoment(assignment.codedAt)}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>

        <ContentPanel>
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 12, marginBottom: 10 }}>
            <h2 style={{ margin: 0, fontSize: 16 }}>Queries</h2>
            <Can anyOf="him:query:clinician">
              <Button size="sm" variant="outline" onClick={() => openQuery()} disabled={queue.length === 0}>
                Raise query
              </Button>
            </Can>
          </div>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Encounter')}</TableHead>
                <TableHead>{t('Question')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead>{t('Answer')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {queries.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={5}>No queries.</TableCell>
                </TableRow>
              ) : null}
              {queries.map((query) => {
                const answered = String(query.status).toUpperCase() === 'ANSWERED';
                return (
                  <TableRow key={query.id}>
                    <TableCell>{shortId(query.encounterId)}</TableCell>
                    <TableCell>{query.question}</TableCell>
                    <TableCell>
                      <Badge variant={answered ? 'success' : 'warning'}>{statusLabel(query.status)}</Badge>
                    </TableCell>
                    <TableCell>{query.answer ?? '—'}</TableCell>
                    <TableCell>
                      {!answered ? (
                        <Can anyOf="him:answer:query">
                          <Button
                            size="sm"
                            variant="outline"
                            disabled={busy}
                            onClick={() => {
                              setAnswerError(null);
                              setAnswer('');
                              setAnswerTarget(query);
                            }}
                          >
                            {t('Answer')}
                          </Button>
                        </Can>
                      ) : null}
                    </TableCell>
                  </TableRow>
                );
              })}
            </TableBody>
          </Table>
        </ContentPanel>
      </Stack>

      <Modal
        open={assignOpen}
        onClose={() => setAssignOpen(false)}
        title={t('Assign coding')}
        description="Assign ICD-10 and SNOMED codes to a completed encounter."
        footer={
          <>
            <Button variant="outline" onClick={() => setAssignOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button
              loading={assignBusy}
              disabled={!assignForm.encounterId || parseCodes(assignForm.icdCodes).length === 0}
              onClick={() => void submitAssign()}
            >
              {t('Save assignment')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {assignError ? <StatusIndicator tone="critical" label={assignError} /> : null}
          <Select
            label={t('Encounter')}
            required
            value={assignForm.encounterId}
            onChange={(e) => setAssignForm({ ...assignForm, encounterId: e.target.value })}
          >
            <option value="">Select an encounter</option>
            {unassigned.map((row) => (
              <option key={row.encounterId} value={row.encounterId}>
                {`${shortId(row.encounterId)} · patient ${shortId(row.patientId)} · ${row.diagnosisCount} diagnosis${row.diagnosisCount === 1 ? '' : 'es'}`}
              </option>
            ))}
          </Select>
          <Input
            label={t('ICD-10 codes')}
            required
            hint="Comma-separated, e.g. R05, J18.9"
            value={assignForm.icdCodes}
            onChange={(e) => setAssignForm({ ...assignForm, icdCodes: e.target.value })}
          />
          <Input
            label="SNOMED codes"
            hint="Optional, comma-separated"
            value={assignForm.snomedCodes}
            onChange={(e) => setAssignForm({ ...assignForm, snomedCodes: e.target.value })}
          />
        </Stack>
      </Modal>

      <Modal
        open={queryOpen}
        onClose={() => setQueryOpen(false)}
        title="Raise coder query"
        description="Ask the treating clinician to clarify the documentation."
        footer={
          <>
            <Button variant="outline" onClick={() => setQueryOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button
              loading={queryBusy}
              disabled={!queryForm.encounterId || !queryForm.question.trim()}
              onClick={() => void submitQuery()}
            >
              Send query
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {queryError ? <StatusIndicator tone="critical" label={queryError} /> : null}
          <Select
            label={t('Encounter')}
            required
            value={queryForm.encounterId}
            onChange={(e) => setQueryForm({ ...queryForm, encounterId: e.target.value })}
          >
            <option value="">Select an encounter</option>
            {queue.map((row) => (
              <option key={row.encounterId} value={row.encounterId}>
                {`${shortId(row.encounterId)} · patient ${shortId(row.patientId)}`}
              </option>
            ))}
          </Select>
          <Input
            label={t('Question')}
            required
            value={queryForm.question}
            onChange={(e) => setQueryForm({ ...queryForm, question: e.target.value })}
          />
        </Stack>
      </Modal>

      <Modal
        open={Boolean(answerTarget)}
        onClose={() => setAnswerTarget(null)}
        title="Answer query"
        description={answerTarget?.question}
        footer={
          <>
            <Button variant="outline" onClick={() => setAnswerTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} disabled={!answer.trim()} onClick={() => void sendAnswer()}>
              {t('Answer')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {answerError ? <StatusIndicator tone="critical" label={answerError} /> : null}
          <Input label={t('Answer')} value={answer} onChange={(e) => setAnswer(e.target.value)} />
        </Stack>
      </Modal>
    </div>
  );
}
