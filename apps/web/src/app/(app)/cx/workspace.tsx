'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, ContentPanel, PageHeader, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow,
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { DataTable } from '@/components/data-table';

type Row = Record<string, unknown>;

interface Feedback {
  id: string;
  patientId: string;
  score: number;
  category: string;
  comment: string | null;
  status: string;
}

export function CxWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [feedback, setFeedback] = useState<Feedback[]>([]);
  const [summary, setSummary] = useState<Row[] | Row | null>(null);
  const [interactions, setInteractions] = useState<Row[]>([]);
  const [intlCases, setIntlCases] = useState<Row[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const [fb, sum, inter, intl] = await Promise.all([
        apiFetch<Feedback[]>('/cx/feedback').catch(() => [] as Feedback[]),
        apiFetch<Row[] | Row>('/cx/feedback/summary').catch(() => null),
        apiFetch<Row[]>('/cx/interactions').catch(() => [] as Row[]),
        apiFetch<Row[]>('/cx/intl-cases').catch(() => [] as Row[]),
      ]);
      setFeedback(fb ?? []);
      setSummary(sum);
      setInteractions(inter ?? []);
      setIntlCases(intl ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load patient experience');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  // Realtime: another seat's write repaints this screen without waiting for a reload.
  useRealtimeRefresh(['patient', 'encounter', 'notification'], load);

  async function act(path: string, key: string, body: Record<string, unknown> = {}) {
    setBusy(key);
    try {
      await apiFetch(path, { method: 'POST', body: JSON.stringify(body) });
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed');
    } finally {
      setBusy(null);
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Patient experience')}
        description={t('Feedback, contact interactions and international patients.')}
        actions={
          <Button variant="outline" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}

      <Stack gap={16}>
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Feedback</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>Score</TableHead>
                <TableHead>{t('Category')}</TableHead>
                <TableHead>Comment</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {feedback.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No feedback.</TableCell>
                </TableRow>
              ) : null}
              {feedback.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{row.score}</TableCell>
                  <TableCell>{row.category}</TableCell>
                  <TableCell>{row.comment ?? '—'}</TableCell>
                  <TableCell>
                    <Badge variant={String(row.status).toUpperCase() === 'RESOLVED' ? 'success' : String(row.status).toUpperCase() === 'ACKNOWLEDGED' ? 'information' : 'warning'}>{row.status}</Badge>
                  </TableCell>
                  <TableCell>
                    <Can anyOf="cx:write:cx">
                      <div style={{ display: 'flex', gap: 6 }}>
                        {['NEW', 'OPEN'].includes(String(row.status).toUpperCase()) ? (
                          <Button size="sm" variant="outline" disabled={busy === row.id} onClick={() => void act(`/cx/feedback/${row.id}/acknowledge`, row.id)}>
                            {t('Acknowledge')}
                          </Button>
                        ) : null}
                        {String(row.status).toUpperCase() !== 'RESOLVED' ? (
                          <Button
                            size="sm"
                            disabled={busy === row.id}
                            onClick={() =>
                              void act(`/cx/feedback/${row.id}/resolve`, row.id, {
                                resolution: 'Resolved by the patient experience team',
                              })
                            }
                          >
                            Resolve
                          </Button>
                        ) : null}
                      </div>
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Feedback summary</h2>
          <DataTable rows={summary} empty="No summary." />
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Contact interactions</h2>
          <DataTable rows={interactions} empty="No interactions." />
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>International cases</h2>
          <DataTable rows={intlCases} empty="No international cases." />
        </ContentPanel>
      </Stack>
    </div>
  );
}
