'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, ContentPanel, Input, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow, Textarea } from '@squamed/ui';
import { SearchPicker, type PickerOption } from './search-picker';

type Row = Record<string, unknown>;

export function AiExpansionPanel({
  apiFetch,
  canManage,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
  canManage: boolean;
}) {
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [suggestions, setSuggestions] = useState<Row[]>([]);
  const [denials, setDenials] = useState<Row[]>([]);
  const [noShows, setNoShows] = useState<Row[]>([]);
  const [bedForecast, setBedForecast] = useState<Row | null>(null);
  const [inventory, setInventory] = useState<Row[]>([]);
  const [leakage, setLeakage] = useState<Row[]>([]);

  const [encounter, setEncounter] = useState<PickerOption | null>(null);
  const [clinicalText, setClinicalText] = useState('');
  const [horizon, setHorizon] = useState('24');

  const load = useCallback(async () => {
    try {
      const [s, d, n, b, i, l] = await Promise.all([
        apiFetch<Row[]>('/ai/clinical/coding-suggestions').catch(() => [] as Row[]),
        apiFetch<Row[]>('/ai/revenue/denial-predictions').catch(() => [] as Row[]),
        apiFetch<Row[]>('/ai/operations/no-show-predictions').catch(() => [] as Row[]),
        apiFetch<Row | null>('/ai/operations/bed-forecast/latest').catch(() => null),
        apiFetch<Row[]>('/ai/operations/inventory-forecast').catch(() => [] as Row[]),
        apiFetch<Row[]>('/ai/revenue/leakage').catch(() => [] as Row[]),
      ]);
      setSuggestions(Array.isArray(s) ? s : []);
      setDenials(Array.isArray(d) ? d : []);
      setNoShows(Array.isArray(n) ? n : []);
      setBedForecast(b);
      setInventory(Array.isArray(i) ? i : []);
      setLeakage(Array.isArray(l) ? l : []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load AI expansion models');
    }
  }, [apiFetch]);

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

  async function codingAssist() {
    if (!clinicalText.trim() && !encounter) {
      setError('Enter clinical text or pick an encounter.');
      return;
    }
    await run('coding', async () => {
      await apiFetch('/ai/clinical/coding-assist', {
        method: 'POST',
        body: JSON.stringify({ encounterId: encounter?.id ?? null, clinicalText: clinicalText.trim() || null }),
      });
      setNotice('Coding suggestions generated');
      await load();
    });
  }

  async function reviewCoding(row: Row, decision: 'accept' | 'reject') {
    await run(`coding:${String(row.id)}`, async () => {
      await apiFetch(`/ai/clinical/coding-suggestions/${String(row.id)}/${decision}`, { method: 'POST', body: '{}' });
      await load();
    });
  }

  async function scan(key: string, path: string, label: string, body?: object) {
    await run(key, async () => {
      await apiFetch(path, { method: 'POST', body: JSON.stringify(body ?? {}) });
      setNotice(`${label} complete`);
      await load();
    });
  }

  async function updateLeakage(row: Row, status: string) {
    await run(`leak:${String(row.id)}`, async () => {
      await apiFetch(`/ai/revenue/leakage/${String(row.id)}`, { method: 'PATCH', body: JSON.stringify({ status }) });
      await load();
    });
  }

  return (
    <Stack gap={16}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Coding assist</h2>
        <div style={{ display: 'grid', gridTemplateColumns: '280px 1fr', gap: 8, marginBottom: 10 }}>
          <SearchPicker
            apiFetch={apiFetch}
            label="Encounter (optional)"
            endpoint="/ai/workflows/pickers/encounters"
            searchable={false}
            value={encounter}
            onChange={setEncounter}
          />
          <Textarea
            label="Clinical note / text"
            rows={2}
            value={clinicalText}
            onChange={(e) => setClinicalText(e.target.value)}
            placeholder="e.g. Type 2 diabetes with hypertension and cough"
          />
        </div>
        {canManage ? (
          <Button size="sm" loading={busy === 'coding'} onClick={() => void codingAssist()}>
            Suggest ICD-10 codes
          </Button>
        ) : null}
        <div style={{ height: 10 }} />
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Code</TableHead>
              <TableHead>Description</TableHead>
              <TableHead>Confidence</TableHead>
              <TableHead>Rationale</TableHead>
              <TableHead>Status</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {suggestions.length === 0 ? (
              <TableRow>
                <TableCell colSpan={6}>No coding suggestions yet.</TableCell>
              </TableRow>
            ) : null}
            {suggestions.slice(0, 20).map((row) => (
              <TableRow key={String(row.id)}>
                <TableCell>
                  {String(row.codeSystem ?? '')} {String(row.suggestedCode ?? '')}
                </TableCell>
                <TableCell>{String(row.description ?? '-')}</TableCell>
                <TableCell>{String(row.confidence ?? '-')}</TableCell>
                <TableCell>{String(row.rationale ?? '-')}</TableCell>
                <TableCell>{String(row.status ?? '-')}</TableCell>
                <TableCell>
                  {canManage && String(row.status) === 'SUGGESTED' ? (
                    <div style={{ display: 'flex', gap: 6 }}>
                      <Button size="sm" loading={busy === `coding:${String(row.id)}`} onClick={() => void reviewCoding(row, 'accept')}>
                        Accept
                      </Button>
                      <Button size="sm" variant="outline" loading={busy === `coding:${String(row.id)}`} onClick={() => void reviewCoding(row, 'reject')}>
                        Reject
                      </Button>
                    </div>
                  ) : null}
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Revenue leakage &amp; denial risk</h2>
        <div style={{ display: 'flex', gap: 8, marginBottom: 10, flexWrap: 'wrap' }}>
          {canManage ? (
            <>
              <Button size="sm" variant="outline" loading={busy === 'leak-scan'} onClick={() => void scan('leak-scan', '/ai/revenue/leakage/scan', 'Revenue leakage scan')}>
                Scan revenue leakage
              </Button>
              <Button size="sm" variant="outline" loading={busy === 'denial-scan'} onClick={() => void scan('denial-scan', '/ai/revenue/denial-predictions/scan', 'Denial prediction scan')}>
                Scan denial risk
              </Button>
            </>
          ) : null}
        </div>
        <h3 style={{ margin: '0 0 6px', fontSize: 14 }}>Leakage findings</h3>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Type</TableHead>
              <TableHead>Severity</TableHead>
              <TableHead>Amount (INR)</TableHead>
              <TableHead>Summary</TableHead>
              <TableHead>Status</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {leakage.length === 0 ? (
              <TableRow>
                <TableCell colSpan={6}>No revenue leakage findings.</TableCell>
              </TableRow>
            ) : null}
            {leakage.slice(0, 25).map((row) => (
              <TableRow key={String(row.id)}>
                <TableCell>{String(row.findingType ?? '-')}</TableCell>
                <TableCell>
                  <Badge variant={String(row.severity) === 'HIGH' ? 'critical' : 'warning'}>{String(row.severity ?? '-')}</Badge>
                </TableCell>
                <TableCell>{String(row.amountInr ?? '-')}</TableCell>
                <TableCell>{String(row.summary ?? '-')}</TableCell>
                <TableCell>{String(row.status ?? '-')}</TableCell>
                <TableCell>
                  {canManage && String(row.status) !== 'RESOLVED' ? (
                    <div style={{ display: 'flex', gap: 6 }}>
                      {String(row.status) === 'OPEN' ? (
                        <Button size="sm" variant="outline" loading={busy === `leak:${String(row.id)}`} onClick={() => void updateLeakage(row, 'ACKNOWLEDGED')}>
                          Acknowledge
                        </Button>
                      ) : null}
                      <Button size="sm" loading={busy === `leak:${String(row.id)}`} onClick={() => void updateLeakage(row, 'RESOLVED')}>
                        Resolve
                      </Button>
                    </div>
                  ) : null}
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
        <h3 style={{ margin: '14px 0 6px', fontSize: 14 }}>Denial predictions</h3>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Invoice</TableHead>
              <TableHead>Risk score</TableHead>
              <TableHead>Band</TableHead>
              <TableHead>Factors</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {denials.length === 0 ? (
              <TableRow>
                <TableCell colSpan={4}>No denial predictions yet.</TableCell>
              </TableRow>
            ) : null}
            {denials.slice(0, 25).map((row) => (
              <TableRow key={String(row.id)}>
                <TableCell>{String(row.invoiceId ?? '-')}</TableCell>
                <TableCell>{String(row.riskScore ?? '-')}</TableCell>
                <TableCell>
                  <Badge variant={String(row.riskBand) === 'HIGH' ? 'critical' : String(row.riskBand) === 'MEDIUM' ? 'warning' : 'success'}>
                    {String(row.riskBand ?? '-')}
                  </Badge>
                </TableCell>
                <TableCell>{String(row.factors ?? '-')}</TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Operations forecasts</h2>
        <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginBottom: 10 }}>
          <div style={{ width: 150 }}>
            <Input label="Horizon hours" value={horizon} onChange={(e) => setHorizon(e.target.value)} />
          </div>
          {canManage ? (
            <>
              <Button
                size="sm"
                variant="outline"
                loading={busy === 'bed'}
                onClick={() => void scan('bed', '/ai/operations/bed-forecast', 'Bed occupancy forecast', { horizonHours: Number(horizon) || 24 })}
              >
                Forecast beds
              </Button>
              <Button size="sm" variant="outline" loading={busy === 'noshow'} onClick={() => void scan('noshow', '/ai/operations/no-show-predictions/scan', 'No-show prediction scan')}>
                Scan no-shows
              </Button>
              <Button size="sm" variant="outline" loading={busy === 'inventory'} onClick={() => void scan('inventory', '/ai/operations/inventory-forecast', 'Inventory forecast')}>
                Forecast inventory
              </Button>
            </>
          ) : null}
        </div>
        {bedForecast ? (
          <div style={{ fontSize: 13, marginBottom: 10 }}>
            <strong>
              Beds {String(bedForecast.bedsOccupiedNow ?? 0)} now → {String(bedForecast.forecastOccupied ?? 0)}/{String(bedForecast.bedsTotal ?? 0)} (
              {String(bedForecast.forecastOccupancyPct ?? 0)}%) in {String(bedForecast.horizonHours ?? 0)}h
            </strong>
            <div style={{ color: 'var(--sq-fg-muted)', fontSize: 12 }}>{String(bedForecast.basis ?? '')}</div>
          </div>
        ) : (
          <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)', marginBottom: 10 }}>No bed forecast generated yet.</div>
        )}
        <h3 style={{ margin: '0 0 6px', fontSize: 14 }}>No-show risk</h3>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Appointment</TableHead>
              <TableHead>Risk score</TableHead>
              <TableHead>Band</TableHead>
              <TableHead>Factors</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {noShows.length === 0 ? (
              <TableRow>
                <TableCell colSpan={4}>No no-show predictions yet.</TableCell>
              </TableRow>
            ) : null}
            {noShows.slice(0, 25).map((row) => (
              <TableRow key={String(row.id)}>
                <TableCell>{String(row.appointmentId ?? '-')}</TableCell>
                <TableCell>{String(row.riskScore ?? '-')}</TableCell>
                <TableCell>
                  <Badge variant={String(row.riskBand) === 'HIGH' ? 'critical' : String(row.riskBand) === 'MEDIUM' ? 'warning' : 'success'}>
                    {String(row.riskBand ?? '-')}
                  </Badge>
                </TableCell>
                <TableCell>{String(row.factors ?? '-')}</TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
        <h3 style={{ margin: '14px 0 6px', fontSize: 14 }}>Inventory forecast</h3>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Item</TableHead>
              <TableHead>Stock</TableHead>
              <TableHead>Avg daily use</TableHead>
              <TableHead>Days to stockout</TableHead>
              <TableHead>Reorder qty</TableHead>
              <TableHead>Risk</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {inventory.length === 0 ? (
              <TableRow>
                <TableCell colSpan={6}>No inventory forecast yet.</TableCell>
              </TableRow>
            ) : null}
            {inventory.slice(0, 25).map((row, index) => (
              <TableRow key={`${String(row.itemRef ?? index)}-${index}`}>
                <TableCell>{String(row.itemName ?? '-')}</TableCell>
                <TableCell>{String(row.currentStock ?? '-')}</TableCell>
                <TableCell>{String(row.avgDailyUsage ?? '-')}</TableCell>
                <TableCell>{String(row.daysToStockout ?? '-')}</TableCell>
                <TableCell>{String(row.reorderSuggestedQty ?? '-')}</TableCell>
                <TableCell>
                  <Badge variant={String(row.risk) === 'HIGH' ? 'critical' : String(row.risk) === 'MEDIUM' ? 'warning' : 'success'}>
                    {String(row.risk ?? '-')}
                  </Badge>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>
    </Stack>
  );
}
