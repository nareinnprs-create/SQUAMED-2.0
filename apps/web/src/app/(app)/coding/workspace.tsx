'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, ContentPanel, Input, Modal, PageHeader, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { DataTable } from '@/components/data-table';

type Row = Record<string, unknown>;

interface Query {
  id: string;
  encounterId: string;
  question: string;
  status: string;
  answer: string | null;
}

export function CodingWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [queue, setQueue] = useState<Row[]>([]);
  const [assignments, setAssignments] = useState<Row[]>([]);
  const [queries, setQueries] = useState<Query[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      const [q, a, qq] = await Promise.all([
        apiFetch<Row[]>('/him/coding-queue').catch(() => [] as Row[]),
        apiFetch<Row[]>('/him/coding-assignments').catch(() => [] as Row[]),
        apiFetch<Query[]>('/him/queries').catch(() => [] as Query[]),
      ]);
      setQueue(q ?? []);
      setAssignments(a ?? []);
      setQueries(qq ?? []);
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

  const [answerTarget, setAnswerTarget] = useState<Query | null>(null);
  const [answer, setAnswer] = useState('');

  async function sendAnswer() {
    if (!answerTarget) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/him/queries/${answerTarget.id}/answer`, { method: 'POST', body: JSON.stringify({ answer }) });
      setAnswerTarget(null);
      setAnswer('');
      setNotice('Query answered');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to answer the query');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title="Coding"
        description="Coding queue, assignments and clinician queries."
        actions={
          <Button variant="outline" onClick={() => void load()}>
            Refresh
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Coding queue</h2>
          <DataTable rows={queue} empty="Nothing to code." />
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Assignments</h2>
          <DataTable rows={assignments} empty="No coded encounters." />
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Queries</h2>
          <Table>
            <TableHead>
              <TableRow>
                <TableHeader>Encounter</TableHeader>
                <TableHeader>Question</TableHeader>
                <TableHeader>Status</TableHeader>
                <TableHeader>Answer</TableHeader>
                <TableHeader />
              </TableRow>
            </TableHead>
            <TableBody>
              {queries.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={5}>No queries.</TableCell>
                </TableRow>
              ) : null}
              {queries.map((query) => (
                <TableRow key={query.id}>
                  <TableCell>{query.encounterId.slice(0, 8)}</TableCell>
                  <TableCell>{query.question}</TableCell>
                  <TableCell>
                    <Badge variant={String(query.status).toUpperCase() === 'ANSWERED' ? 'success' : 'warning'}>{query.status}</Badge>
                  </TableCell>
                  <TableCell>{query.answer ?? '—'}</TableCell>
                  <TableCell>
                    {String(query.status).toUpperCase() !== 'ANSWERED' ? (
                      <Can anyOf="him:answer:query">
                        <Button
                          size="sm"
                          variant="outline"
                          disabled={busy}
                          onClick={() => {
                            setError(null);
                            setAnswerTarget(query);
                          }}
                        >
                          Answer
                        </Button>
                      </Can>
                    ) : null}
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>
      </Stack>

      <Modal
        open={Boolean(answerTarget)}
        onClose={() => setAnswerTarget(null)}
        title="Answer query"
        description={answerTarget?.question}
        footer={
          <>
            <Button variant="outline" onClick={() => setAnswerTarget(null)}>
              Cancel
            </Button>
            <Button loading={busy} disabled={!answer} onClick={() => void sendAnswer()}>
              Answer
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input label="Answer" value={answer} onChange={(e) => setAnswer(e.target.value)} />
        </Stack>
      </Modal>
    </div>
  );
}
