'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, ContentPanel, Input, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';

type Row = Record<string, unknown>;

export function BiExpansionPanel({
  apiFetch,
  apiFetchRaw,
  period,
  canManageExport,
  canWriteForecast,
  canReadTwin = false,
  canReadReport,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
  apiFetchRaw?: (p: string, o?: RequestInit) => Promise<Response>;
  period: string;
  canManageExport: boolean;
  canWriteForecast: boolean;
  canReadTwin?: boolean;
  canReadReport: boolean;
}) {
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [quality, setQuality] = useState<Row | null>(null);
  const [population, setPopulation] = useState<Row | null>(null);
  const [benchmark, setBenchmark] = useState<Row | null>(null);
  const [schedules, setSchedules] = useState<Row[]>([]);
  const [runs, setRuns] = useState<Row[]>([]);
  const [packs, setPacks] = useState<Row[]>([]);
  const [forecast, setForecast] = useState<Row | null>(null);
  const [horizon, setHorizon] = useState('24');
  const [scheduleForm, setScheduleForm] = useState({
    name: '',
    exportType: 'KPI_CSV',
    period: '',
    cadence: 'MONTHLY',
    recipients: '',
  });

  const load = useCallback(async () => {
    try {
      const [q, p, b, s, r, bp, f] = await Promise.all([
        canReadReport ? apiFetch<Row>('/analytics/quality-dashboard').catch(() => null) : Promise.resolve(null),
        canReadReport ? apiFetch<Row>('/analytics/population-health').catch(() => null) : Promise.resolve(null),
        canReadReport ? apiFetch<Row>('/analytics/group-benchmarking').catch(() => null) : Promise.resolve(null),
        apiFetch<Row[]>('/bi/export-schedules').catch(() => [] as Row[]),
        apiFetch<Row[]>('/bi/export-runs').catch(() => [] as Row[]),
        apiFetch<Row[]>('/bi/board-packs').catch(() => [] as Row[]),
        canReadTwin ? apiFetch<Row | null>('/twin/forecast/latest').catch(() => null) : Promise.resolve(null),
      ]);
      setQuality(q);
      setPopulation(p);
      setBenchmark(b);
      setSchedules(Array.isArray(s) ? s : []);
      setRuns(Array.isArray(r) ? r : []);
      setPacks(Array.isArray(bp) ? bp : []);
      setForecast(f);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load analytics expansion');
    }
  }, [apiFetch, canReadReport, canReadTwin]);

  useEffect(() => {
    void load();
  }, [load]);

  async function run(key: string, fn: () => Promise<void>) {
    setBusy(key);
    setError(null);
    try {
      await fn();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Request failed');
    } finally {
      setBusy(null);
    }
  }

  async function createSchedule() {
    if (!scheduleForm.name.trim()) {
      setError('Schedule name is required.');
      return;
    }
    await run('schedule-create', async () => {
      await apiFetch('/bi/export-schedules', {
        method: 'POST',
        body: JSON.stringify({
          name: scheduleForm.name.trim(),
          exportType: scheduleForm.exportType,
          period: scheduleForm.period.trim() || null,
          cadence: scheduleForm.cadence,
          recipients: scheduleForm.recipients.trim() || null,
        }),
      });
      setNotice('Export schedule created');
      setScheduleForm({ ...scheduleForm, name: '', period: '', recipients: '' });
      await load();
    });
  }

  async function runSchedule(row: Row) {
    await run(`schedule-run:${String(row.id)}`, async () => {
      await apiFetch(`/bi/export-schedules/${String(row.id)}/run`, { method: 'POST', body: '{}' });
      setNotice(`Export ${String(row.name ?? '')} generated`);
      await load();
    });
  }

  async function deleteSchedule(row: Row) {
    await run(`schedule-del:${String(row.id)}`, async () => {
      await apiFetch(`/bi/export-schedules/${String(row.id)}`, { method: 'DELETE' });
      await load();
    });
  }

  async function downloadRun(row: Row) {
    if (!apiFetchRaw) return;
    await run(`run-dl:${String(row.id)}`, async () => {
      const response = await apiFetchRaw(`/bi/export-runs/${String(row.id)}/download`);
      const blob = await response.blob();
      const url = URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      link.download = `bi-${String(row.exportType ?? 'export')}-${String(row.period ?? '')}.${row.exportType === 'BOARD_PACK' ? 'html' : 'csv'}`;
      link.click();
      URL.revokeObjectURL(url);
    });
  }

  async function generateBoardPack() {
    await run('board-pack', async () => {
      await apiFetch('/bi/board-packs', { method: 'POST', body: JSON.stringify({ period }) });
      setNotice(`Board pack stored for ${period}`);
      await load();
    });
  }

  async function openBoardPack(row: Row) {
    if (!apiFetchRaw) return;
    await run(`pack-open:${String(row.id)}`, async () => {
      const response = await apiFetchRaw(`/bi/board-packs/${String(row.id)}`);
      const html = await response.text();
      const url = URL.createObjectURL(new Blob([html], { type: 'text/html' }));
      window.open(url, '_blank');
    });
  }

  async function generateForecast() {
    await run('forecast', async () => {
      await apiFetch('/twin/forecast', {
        method: 'POST',
        body: JSON.stringify({ horizonHours: Number(horizon) || 24 }),
      });
      setNotice('Operational twin forecast generated');
      await load();
    });
  }

  const indicators = Array.isArray(quality?.indicators) ? (quality?.indicators as Row[]) : [];
  const boards = Array.isArray(benchmark?.boards) ? (benchmark?.boards as Row[]) : [];
  const ageBands = Array.isArray(population?.ageBands) ? (population?.ageBands as Row[]) : [];
  const topDiagnoses = Array.isArray(population?.topDiagnoses) ? (population?.topDiagnoses as Row[]) : [];
  const forecastNode = (forecast?.forecast ?? null) as Row | null;

  return (
    <Stack gap={16}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      {canReadTwin ? (
      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Operational twin forecast</h2>
        <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', marginBottom: 10 }}>
          <div style={{ width: 140 }}>
            <Input label="Horizon hours" value={horizon} onChange={(e) => setHorizon(e.target.value)} />
          </div>
          {canWriteForecast ? (
            <Button size="sm" loading={busy === 'forecast'} onClick={() => void generateForecast()}>
              Generate forecast
            </Button>
          ) : null}
        </div>
        {forecast ? (
          <div style={{ fontSize: 13 }}>
            <strong>{String(forecast.summary ?? '')}</strong>
            <div style={{ color: 'var(--sq-fg-muted)', fontSize: 12, marginTop: 4 }}>
              Generated {String(forecast.generatedAt ?? '')} · horizon {String(forecast.horizonHours ?? '')}h
              {forecastNode?.confidence != null ? ` · confidence ${String(forecastNode.confidence)}%` : ''}
            </div>
            {forecastNode
              ? Object.entries(forecastNode)
                  .filter(([flow]) => !['confidence', 'explanation'].includes(flow))
                  .map(([flow, values]) => (
                    <div key={flow} style={{ marginTop: 6 }}>
                      <strong style={{ textTransform: 'capitalize' }}>{flow}</strong>:{' '}
                      {Object.entries((values ?? {}) as Row)
                        .filter(([k]) => !['confidence', 'explanation'].includes(k))
                        .map(([k, v]) => `${k} ${String(v)}`)
                        .join(', ')}
                      {(values as Row)?.confidence != null ? ` · confidence ${String((values as Row).confidence)}%` : ''}
                      {Array.isArray((values as Row)?.explanation) ? (
                        <div style={{ color: 'var(--sq-fg-muted)', fontSize: 12 }}>
                          {((values as Row).explanation as string[]).join(' ')}
                        </div>
                      ) : null}
                    </div>
                  ))
              : null}
          </div>
        ) : (
          <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No forecast generated yet.</span>
        )}
      </ContentPanel>
      ) : null}

      {canReadReport ? (
        <>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Quality dashboard</h2>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Indicator</TableHead>
                  <TableHead>Value</TableHead>
                  <TableHead>Target</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Basis</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {indicators.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={5}>No quality indicators.</TableCell>
                  </TableRow>
                ) : null}
                {indicators.map((row) => (
                  <TableRow key={String(row.code)}>
                    <TableCell>{String(row.label ?? row.code ?? '-')}</TableCell>
                    <TableCell>
                      {String(row.value ?? '-')} {String(row.unit ?? '')}
                    </TableCell>
                    <TableCell>{String(row.target ?? '-')}</TableCell>
                    <TableCell>
                      <Badge variant={String(row.status) === 'ON_TARGET' ? 'success' : 'critical'}>{String(row.status ?? '-')}</Badge>
                    </TableCell>
                    <TableCell>{String(row.basis ?? '-')}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>

          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Population health</h2>
            {population ? (
              <Stack gap={10}>
                <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap', fontSize: 13 }}>
                  <Badge variant="neutral">{String(population.totalPatients ?? 0)} patients</Badge>
                  <Badge variant="information">{String(population.admissionsActive ?? 0)} active admissions</Badge>
                  <Badge variant="warning">{String(population.chronicDiseasePatients ?? 0)} chronic-disease patients</Badge>
                  <Badge variant="neutral">avg {String(population.avgEncountersPerPatient ?? 0)} encounters/patient</Badge>
                </div>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Age band</TableHead>
                      <TableHead>Patients</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {ageBands.map((row) => (
                      <TableRow key={String(row.label)}>
                        <TableCell>{String(row.label ?? '-')}</TableCell>
                        <TableCell>{String(row.count ?? 0)}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Top diagnosis</TableHead>
                      <TableHead>Code</TableHead>
                      <TableHead>Count</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {topDiagnoses.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={3}>No diagnosis data.</TableCell>
                      </TableRow>
                    ) : null}
                    {topDiagnoses.map((row, index) => (
                      <TableRow key={`${String(row.code ?? index)}-${index}`}>
                        <TableCell>{String(row.name ?? '-')}</TableCell>
                        <TableCell>{String(row.code ?? '-')}</TableCell>
                        <TableCell>{String(row.count ?? 0)}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </Stack>
            ) : (
              <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No population health data.</span>
            )}
          </ContentPanel>

          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Group benchmarking</h2>
            {benchmark?.available === true ? (
              <Stack gap={10}>
                {boards.map((board) => (
                  <div key={String(board.metric)}>
                    <h3 style={{ margin: '0 0 6px', fontSize: 14 }}>
                      {String(board.metric)} ({String(board.unit ?? '')}, {board.higherIsBetter ? 'higher is better' : 'lower is better'})
                    </h3>
                    <Table>
                      <TableHeader>
                        <TableRow>
                          <TableHead>Hospital</TableHead>
                          <TableHead>Value</TableHead>
                          <TableHead>Rank</TableHead>
                        </TableRow>
                      </TableHeader>
                      <TableBody>
                        {(Array.isArray(board.rows) ? (board.rows as Row[]) : []).map((row) => (
                          <TableRow key={`${String(board.metric)}-${String(row.rank)}-${String(row.label)}`}>
                            <TableCell>
                              {String(row.label ?? '-')} {row.you ? '(you)' : ''}
                            </TableCell>
                            <TableCell>{String(row.value ?? '-')}</TableCell>
                            <TableCell>#{String(row.rank ?? '-')}</TableCell>
                          </TableRow>
                        ))}
                      </TableBody>
                    </Table>
                  </div>
                ))}
              </Stack>
            ) : (
              <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>
                {String(benchmark?.reason ?? 'This hospital is not part of a group.')}
              </span>
            )}
          </ContentPanel>
        </>
      ) : null}

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Scheduled exports</h2>
        {canManageExport ? (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 8, marginBottom: 12 }}>
            <Input label="Name" value={scheduleForm.name} onChange={(e) => setScheduleForm({ ...scheduleForm, name: e.target.value })} />
            <label style={{ fontSize: 12 }}>
              Export type
              <select
                value={scheduleForm.exportType}
                onChange={(e) => setScheduleForm({ ...scheduleForm, exportType: e.target.value })}
                style={{ display: 'block', marginTop: 4, padding: 6, borderRadius: 6, width: '100%' }}
              >
                <option value="KPI_CSV">KPI_CSV</option>
                <option value="BOARD_PACK">BOARD_PACK</option>
                <option value="QUALITY_CSV">QUALITY_CSV</option>
                <option value="POPULATION_HEALTH_CSV">POPULATION_HEALTH_CSV</option>
              </select>
            </label>
            <label style={{ fontSize: 12 }}>
              Cadence
              <select
                value={scheduleForm.cadence}
                onChange={(e) => setScheduleForm({ ...scheduleForm, cadence: e.target.value })}
                style={{ display: 'block', marginTop: 4, padding: 6, borderRadius: 6, width: '100%' }}
              >
                <option value="DAILY">DAILY</option>
                <option value="WEEKLY">WEEKLY</option>
                <option value="MONTHLY">MONTHLY</option>
              </select>
            </label>
            <Input label="Period (YYYY-MM, optional)" value={scheduleForm.period} onChange={(e) => setScheduleForm({ ...scheduleForm, period: e.target.value })} />
            <Input label="Recipients (optional)" value={scheduleForm.recipients} onChange={(e) => setScheduleForm({ ...scheduleForm, recipients: e.target.value })} />
            <div>
              <Button loading={busy === 'schedule-create'} onClick={() => void createSchedule()}>
                Add schedule
              </Button>
            </div>
          </div>
        ) : null}
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Name</TableHead>
              <TableHead>Type</TableHead>
              <TableHead>Cadence</TableHead>
              <TableHead>Next run</TableHead>
              <TableHead>Enabled</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {schedules.length === 0 ? (
              <TableRow>
                <TableCell colSpan={6}>No export schedules.</TableCell>
              </TableRow>
            ) : null}
            {schedules.map((row) => (
              <TableRow key={String(row.id)}>
                <TableCell>{String(row.name ?? '-')}</TableCell>
                <TableCell>{String(row.exportType ?? '-')}</TableCell>
                <TableCell>{String(row.cadence ?? '-')}</TableCell>
                <TableCell>{String(row.nextRunAt ?? '-')}</TableCell>
                <TableCell>{row.enabled ? 'yes' : 'no'}</TableCell>
                <TableCell>
                  {canManageExport ? (
                    <div style={{ display: 'flex', gap: 6 }}>
                      <Button size="sm" loading={busy === `schedule-run:${String(row.id)}`} onClick={() => void runSchedule(row)}>
                        Run now
                      </Button>
                      <Button size="sm" variant="outline" loading={busy === `schedule-del:${String(row.id)}`} onClick={() => void deleteSchedule(row)}>
                        Delete
                      </Button>
                    </div>
                  ) : null}
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
        <h3 style={{ margin: '14px 0 6px', fontSize: 14 }}>Export runs</h3>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Type</TableHead>
              <TableHead>Period</TableHead>
              <TableHead>Rows</TableHead>
              <TableHead>Generated</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {runs.length === 0 ? (
              <TableRow>
                <TableCell colSpan={5}>No export runs yet.</TableCell>
              </TableRow>
            ) : null}
            {runs.slice(0, 20).map((row) => (
              <TableRow key={String(row.id)}>
                <TableCell>{String(row.exportType ?? '-')}</TableCell>
                <TableCell>{String(row.period ?? '-')}</TableCell>
                <TableCell>{String(row.rowCount ?? 0)}</TableCell>
                <TableCell>{String(row.generatedAt ?? '-')}</TableCell>
                <TableCell>
                  {apiFetchRaw ? (
                    <Button size="sm" variant="outline" loading={busy === `run-dl:${String(row.id)}`} onClick={() => void downloadRun(row)}>
                      Download
                    </Button>
                  ) : null}
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Persisted board packs</h2>
        {canManageExport ? (
          <div style={{ marginBottom: 10 }}>
            <Button size="sm" loading={busy === 'board-pack'} onClick={() => void generateBoardPack()}>
              Generate board pack for {period}
            </Button>
          </div>
        ) : null}
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Title</TableHead>
              <TableHead>Period</TableHead>
              <TableHead>Generated</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {packs.length === 0 ? (
              <TableRow>
                <TableCell colSpan={4}>No board packs stored yet.</TableCell>
              </TableRow>
            ) : null}
            {packs.slice(0, 20).map((row) => (
              <TableRow key={String(row.id)}>
                <TableCell>{String(row.title ?? '-')}</TableCell>
                <TableCell>{String(row.period ?? '-')}</TableCell>
                <TableCell>{String(row.generatedAt ?? '-')}</TableCell>
                <TableCell>
                  {apiFetchRaw ? (
                    <Button size="sm" variant="outline" loading={busy === `pack-open:${String(row.id)}`} onClick={() => void openBoardPack(row)}>
                      Open
                    </Button>
                  ) : null}
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>
    </Stack>
  );
}
