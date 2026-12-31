'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, ContentPanel, Input, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';

type Row = Record<string, unknown>;

function humanize(value: unknown): string {
  return String(value ?? '-')
    .replace(/_/g, ' ')
    .toLowerCase()
    .replace(/\b\w/g, (c) => c.toUpperCase());
}

export function AnalyticsExpansion({
  apiFetch,
  canReadTwin = true,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
  canReadTwin?: boolean;
}) {
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [quality, setQuality] = useState<Row | null>(null);
  const [population, setPopulation] = useState<Row | null>(null);
  const [benchmark, setBenchmark] = useState<Row | null>(null);
  const [forecast, setForecast] = useState<Row | null>(null);
  const [horizon, setHorizon] = useState('24');

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [q, p, b, f] = await Promise.all([
        apiFetch<Row>('/analytics/quality-dashboard'),
        apiFetch<Row>('/analytics/population-health'),
        apiFetch<Row>('/analytics/group-benchmarking'),
        canReadTwin ? apiFetch<Row | null>('/twin/forecast/latest') : Promise.resolve(null),
      ]);
      setQuality(q);
      setPopulation(p);
      setBenchmark(b);
      setForecast(f);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load expanded analytics');
    } finally {
      setLoading(false);
    }
  }, [apiFetch, canReadTwin]);

  useEffect(() => {
    void load();
  }, [load]);

  async function generateForecast() {
    setBusy('forecast');
    setError(null);
    try {
      await apiFetch('/twin/forecast', { method: 'POST', body: JSON.stringify({ horizonHours: Number(horizon) || 24 }) });
      setNotice('Operational twin forecast generated');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to generate the forecast');
    } finally {
      setBusy(null);
    }
  }

  const indicators = Array.isArray(quality?.indicators) ? (quality?.indicators as Row[]) : [];
  const boards = Array.isArray(benchmark?.boards) ? (benchmark?.boards as Row[]) : [];
  const ageBands = Array.isArray(population?.ageBands) ? (population?.ageBands as Row[]) : [];
  const forecastNode = (forecast?.forecast ?? null) as Row | null;

  return (
    <Stack gap={16}>
      {loading && !quality && !population && !benchmark ? (
        <StatusIndicator tone="information" label="Loading expanded analytics..." />
      ) : null}
      {error ? (
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
          <StatusIndicator tone="critical" label={error} />
          <Button size="sm" variant="outline" onClick={() => void load()}>
            Retry
          </Button>
        </div>
      ) : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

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
                <TableCell colSpan={5}>No quality indicators available.</TableCell>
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
                  <Badge variant={String(row.status) === 'ON_TARGET' ? 'success' : 'critical'}>{humanize(row.status)}</Badge>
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
          <Stack gap={8}>
            <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap' }}>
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
                <h3 style={{ margin: '0 0 6px', fontSize: 14 }}>{humanize(board.metric)}</h3>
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

      {canReadTwin ? (
      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Operational twin forecast</h2>
        <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', marginBottom: 10 }}>
          <div style={{ width: 140 }}>
            <Input label="Horizon hours" value={horizon} onChange={(e) => setHorizon(e.target.value)} />
          </div>
          <Button size="sm" loading={busy === 'forecast'} onClick={() => void generateForecast()}>
            Generate forecast
          </Button>
        </div>
        {forecast ? (
          <div style={{ fontSize: 13 }}>
            <strong>{String(forecast.summary ?? '')}</strong>
            {forecastNode
              ? Object.entries(forecastNode).map(([flow, values]) => (
                  <div key={flow} style={{ marginTop: 6 }}>
                    <strong style={{ textTransform: 'capitalize' }}>{flow}</strong>:{' '}
                    {Object.entries((values ?? {}) as Row)
                      .map(([k, v]) => `${k.replace(/_/g, ' ').toLowerCase()} ${String(v)}`)
                      .join(', ')}
                  </div>
                ))
              : null}
          </div>
        ) : (
          <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No forecast generated yet.</span>
        )}
      </ContentPanel>
      ) : null}
    </Stack>
  );
}
