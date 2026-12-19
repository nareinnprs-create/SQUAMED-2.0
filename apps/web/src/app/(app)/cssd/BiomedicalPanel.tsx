'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, ContentPanel, Input, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';
import { Can } from '@/components/can';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
// eslint-disable-next-line @typescript-eslint/no-explicit-any
type Row = Record<string, any>;
const asArray = (v: unknown): Row[] => (Array.isArray(v) ? (v as Row[]) : []);

const TABS = ['PM & calibration', 'Downtime', 'Vendor SLA', 'Safety checks'] as const;
type Tab = (typeof TABS)[number];

export function BiomedicalPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState<Tab>('PM & calibration');
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [assets, setAssets] = useState<Row[]>([]);
  const [vendors, setVendors] = useState<Row[]>([]);
  const [schedules, setSchedules] = useState<Row[]>([]);
  const [downtimes, setDowntimes] = useState<Row[]>([]);
  const [slas, setSlas] = useState<Row[]>([]);
  const [slaPerf, setSlaPerf] = useState<Row[]>([]);
  const [checks, setChecks] = useState<Row[]>([]);

  const [pmForm, setPmForm] = useState({ assetId: '', scheduleType: 'PM', frequencyDays: '90', nextDueOn: '', vendorId: '', notes: '' });
  const [downForm, setDownForm] = useState({ assetId: '', reason: '', impact: 'MEDIUM', notes: '' });
  const [slaForm, setSlaForm] = useState({ vendorId: '', contractRef: '', responseHours: '4', resolutionHours: '24', uptimeTargetPct: '98', penaltyPct: '0', startsOn: '', endsOn: '' });
  const [checkForm, setCheckForm] = useState({ checkType: 'FIRE', location: '', checklistItem: '', frequency: 'MONTHLY', dueOn: '' });

  const load = useCallback(async () => {
    try {
      const [a, v, pm, dt, sla, perf, sc] = await Promise.all([
        apiFetch<Row[]>('/ops/facilities/assets').catch(() => []),
        apiFetch<Row[]>('/ops/procurement/vendors').catch(() => []),
        apiFetch<Row[]>('/ops/biomedical/pm-schedules').catch(() => []),
        apiFetch<Row[]>('/ops/biomedical/downtime').catch(() => []),
        apiFetch<Row[]>('/ops/biomedical/vendor-slas').catch(() => []),
        apiFetch<Row[]>('/ops/biomedical/vendor-slas/performance').catch(() => []),
        apiFetch<Row[]>('/ops/biomedical/safety-checks').catch(() => []),
      ]);
      setAssets(asArray(a));
      setVendors(asArray(v));
      setSchedules(asArray(pm));
      setDowntimes(asArray(dt));
      setSlas(asArray(sla));
      setSlaPerf(asArray(perf));
      setChecks(asArray(sc));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load biomedical data');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  async function run(action: () => Promise<unknown>, message: string) {
    setBusy(true);
    setError(null);
    try {
      await action();
      setNotice(message);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Action failed');
    } finally {
      setBusy(false);
    }
  }

  return (
    <ContentPanel>
      <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Biomedical & facilities engineering</h2>
      <div style={{ display: 'flex', gap: 8, marginBottom: 12, flexWrap: 'wrap' }}>
        {TABS.map((name) => (
          <Button key={name} size="sm" variant={tab === name ? 'primary' : 'outline'} onClick={() => setTab(name)}>
            {name}
          </Button>
        ))}
      </div>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      {tab === 'PM & calibration' ? (
        <Stack gap={12}>
          <Can anyOf="ops:write:facilities">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 220 }}>
                <Select label="Asset" value={pmForm.assetId} onChange={(e) => setPmForm({ ...pmForm, assetId: e.target.value })}>
                  <option value="">Select asset</option>
                  {assets.map((a) => (
                    <option key={a.id} value={a.id}>
                      {a.code} - {a.name}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 150 }}>
                <Select label="Type" value={pmForm.scheduleType} onChange={(e) => setPmForm({ ...pmForm, scheduleType: e.target.value })}>
                  {['PM', 'CALIBRATION', 'INSPECTION'].map((v) => (
                    <option key={v} value={v}>
                      {v}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 130 }}>
                <Input label="Frequency (days)" type="number" value={pmForm.frequencyDays} onChange={(e) => setPmForm({ ...pmForm, frequencyDays: e.target.value })} />
              </div>
              <div style={{ width: 160 }}>
                <Input label="Next due" type="date" value={pmForm.nextDueOn} onChange={(e) => setPmForm({ ...pmForm, nextDueOn: e.target.value })} />
              </div>
              <div style={{ width: 220 }}>
                <Select label="Vendor (optional)" value={pmForm.vendorId} onChange={(e) => setPmForm({ ...pmForm, vendorId: e.target.value })}>
                  <option value="">None</option>
                  {vendors.map((v) => (
                    <option key={v.id} value={v.id}>
                      {v.name}
                    </option>
                  ))}
                </Select>
              </div>
              <Button
                loading={busy}
                disabled={!pmForm.assetId}
                onClick={() =>
                  void run(
                    () =>
                      apiFetch('/ops/biomedical/pm-schedules', {
                        method: 'POST',
                        body: JSON.stringify({
                          assetId: pmForm.assetId,
                          scheduleType: pmForm.scheduleType,
                          frequencyDays: Number(pmForm.frequencyDays) || 90,
                          nextDueOn: pmForm.nextDueOn || undefined,
                          vendorId: pmForm.vendorId || undefined,
                          notes: pmForm.notes || undefined,
                        }),
                      }),
                    'PM schedule created',
                  )
                }
              >
                Add schedule
              </Button>
            </div>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Asset</TableHead>
                <TableHead>Type</TableHead>
                <TableHead>Next due</TableHead>
                <TableHead>Frequency</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {schedules.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No PM schedules yet.</TableCell>
                </TableRow>
              ) : null}
              {schedules.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{assets.find((a) => a.id === row.assetId)?.name ?? String(row.assetId).slice(0, 8)}</TableCell>
                  <TableCell>{row.scheduleType}</TableCell>
                  <TableCell>{row.nextDueOn}</TableCell>
                  <TableCell>{row.frequencyDays} days</TableCell>
                  <TableCell>
                    <Badge variant={row.overdue ? 'critical' : row.active ? 'success' : 'neutral'}>{row.overdue ? 'OVERDUE' : row.active ? 'ACTIVE' : 'INACTIVE'}</Badge>
                  </TableCell>
                  <TableCell>
                    <Can anyOf="ops:write:facilities">
                      <div style={{ display: 'flex', gap: 6 }}>
                        <Button size="sm" variant="outline" disabled={busy} onClick={() => void run(() => apiFetch(`/ops/biomedical/pm-schedules/${row.id}/complete`, { method: 'POST', body: '{}' }), 'PM completed')}>
                          Mark done
                        </Button>
                        <Button size="sm" variant="ghost" disabled={busy} onClick={() => void run(() => apiFetch(`/ops/biomedical/pm-schedules/${row.id}/toggle?active=${!row.active}`, { method: 'POST', body: '{}' }), 'Schedule updated')}>
                          {row.active ? 'Disable' : 'Enable'}
                        </Button>
                      </div>
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </Stack>
      ) : null}

      {tab === 'Downtime' ? (
        <Stack gap={12}>
          <Can anyOf="ops:write:facilities">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 220 }}>
                <Select label="Asset" value={downForm.assetId} onChange={(e) => setDownForm({ ...downForm, assetId: e.target.value })}>
                  <option value="">Select asset</option>
                  {assets.map((a) => (
                    <option key={a.id} value={a.id}>
                      {a.code} - {a.name}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 260 }}>
                <Input label="Reason" value={downForm.reason} onChange={(e) => setDownForm({ ...downForm, reason: e.target.value })} />
              </div>
              <div style={{ width: 140 }}>
                <Select label="Impact" value={downForm.impact} onChange={(e) => setDownForm({ ...downForm, impact: e.target.value })}>
                  {['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'].map((v) => (
                    <option key={v} value={v}>
                      {v}
                    </option>
                  ))}
                </Select>
              </div>
              <Button
                loading={busy}
                disabled={!downForm.assetId || !downForm.reason.trim()}
                onClick={() => void run(() => apiFetch('/ops/biomedical/downtime', { method: 'POST', body: JSON.stringify({ assetId: downForm.assetId, reason: downForm.reason, impact: downForm.impact, notes: downForm.notes || undefined }) }), 'Downtime recorded')}
              >
                Record downtime
              </Button>
            </div>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Asset</TableHead>
                <TableHead>Reason</TableHead>
                <TableHead>Started</TableHead>
                <TableHead>Minutes</TableHead>
                <TableHead>Impact</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {downtimes.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No downtime recorded.</TableCell>
                </TableRow>
              ) : null}
              {downtimes.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{assets.find((a) => a.id === row.assetId)?.name ?? String(row.assetId).slice(0, 8)}</TableCell>
                  <TableCell>{row.reason}</TableCell>
                  <TableCell>{row.startedAt ? new Date(row.startedAt).toLocaleString() : '-'}</TableCell>
                  <TableCell>{row.downtimeMinutes ?? 'open'}</TableCell>
                  <TableCell>{row.impact}</TableCell>
                  <TableCell>
                    <Can anyOf="ops:write:facilities">
                      {row.endedAt == null ? (
                        <Button size="sm" disabled={busy} onClick={() => void run(() => apiFetch(`/ops/biomedical/downtime/${row.id}/end`, { method: 'POST', body: '{}' }), 'Downtime closed')}>
                          End downtime
                        </Button>
                      ) : (
                        '-'
                      )}
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </Stack>
      ) : null}

      {tab === 'Vendor SLA' ? (
        <Stack gap={12}>
          <Can anyOf="ops:write:facilities">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 220 }}>
                <Select label="Vendor" value={slaForm.vendorId} onChange={(e) => setSlaForm({ ...slaForm, vendorId: e.target.value })}>
                  <option value="">Select vendor</option>
                  {vendors.map((v) => (
                    <option key={v.id} value={v.id}>
                      {v.name}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 160 }}>
                <Input label="Contract ref" value={slaForm.contractRef} onChange={(e) => setSlaForm({ ...slaForm, contractRef: e.target.value })} />
              </div>
              <div style={{ width: 130 }}>
                <Input label="Response (h)" type="number" value={slaForm.responseHours} onChange={(e) => setSlaForm({ ...slaForm, responseHours: e.target.value })} />
              </div>
              <div style={{ width: 130 }}>
                <Input label="Resolution (h)" type="number" value={slaForm.resolutionHours} onChange={(e) => setSlaForm({ ...slaForm, resolutionHours: e.target.value })} />
              </div>
              <div style={{ width: 130 }}>
                <Input label="Uptime %" type="number" value={slaForm.uptimeTargetPct} onChange={(e) => setSlaForm({ ...slaForm, uptimeTargetPct: e.target.value })} />
              </div>
              <Button
                loading={busy}
                disabled={!slaForm.vendorId}
                onClick={() =>
                  void run(
                    () =>
                      apiFetch('/ops/biomedical/vendor-slas', {
                        method: 'POST',
                        body: JSON.stringify({
                          vendorId: slaForm.vendorId,
                          contractRef: slaForm.contractRef || undefined,
                          responseHours: Number(slaForm.responseHours) || 4,
                          resolutionHours: Number(slaForm.resolutionHours) || 24,
                          uptimeTargetPct: Number(slaForm.uptimeTargetPct) || 98,
                          penaltyPct: Number(slaForm.penaltyPct) || 0,
                          startsOn: slaForm.startsOn || undefined,
                          endsOn: slaForm.endsOn || undefined,
                        }),
                      }),
                    'Vendor SLA created',
                  )
                }
              >
                Add SLA
              </Button>
            </div>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Vendor</TableHead>
                <TableHead>Contract</TableHead>
                <TableHead>Response / Resolution</TableHead>
                <TableHead>Uptime target</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {slas.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No vendor SLAs yet.</TableCell>
                </TableRow>
              ) : null}
              {slas.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{vendors.find((v) => v.id === row.vendorId)?.name ?? String(row.vendorId).slice(0, 8)}</TableCell>
                  <TableCell>{row.contractRef ?? '-'}</TableCell>
                  <TableCell>
                    {row.responseHours}h / {row.resolutionHours}h
                  </TableCell>
                  <TableCell>{row.uptimeTargetPct}%</TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'ACTIVE' ? 'success' : 'neutral'}>{row.status}</Badge>
                  </TableCell>
                  <TableCell>
                    <Can anyOf="ops:write:facilities">
                      <Button size="sm" variant="outline" disabled={busy} onClick={() => void run(() => apiFetch(`/ops/biomedical/vendor-slas/${row.id}/status`, { method: 'POST', body: JSON.stringify({ status: row.status === 'ACTIVE' ? 'SUSPENDED' : 'ACTIVE' }) }), 'SLA status updated')}>
                        {row.status === 'ACTIVE' ? 'Suspend' : 'Activate'}
                      </Button>
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <h3 style={{ margin: '8px 0 0', fontSize: 14 }}>SLA compliance</h3>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Vendor</TableHead>
                <TableHead>PM schedules</TableHead>
                <TableHead>Overdue</TableHead>
                <TableHead>Compliance</TableHead>
                <TableHead>Status</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {slaPerf.map((row) => (
                <TableRow key={row.slaId ?? row.vendorId}>
                  <TableCell>{vendors.find((v) => v.id === row.vendorId)?.name ?? String(row.vendorId).slice(0, 8)}</TableCell>
                  <TableCell>{row.pmSchedules}</TableCell>
                  <TableCell>{row.overdueSchedules}</TableCell>
                  <TableCell>{row.compliancePct}%</TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'COMPLIANT' ? 'success' : row.status === 'BREACH' ? 'critical' : 'warning'}>{row.status}</Badge>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </Stack>
      ) : null}

      {tab === 'Safety checks' ? (
        <Stack gap={12}>
          <Can anyOf="ops:write:facilities">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 150 }}>
                <Select label="Type" value={checkForm.checkType} onChange={(e) => setCheckForm({ ...checkForm, checkType: e.target.value })}>
                  {['FIRE', 'UTILITY', 'GAS', 'WATER', 'ELECTRICAL', 'LIFT', 'HVAC', 'OTHER'].map((v) => (
                    <option key={v} value={v}>
                      {v}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 180 }}>
                <Input label="Location" value={checkForm.location} onChange={(e) => setCheckForm({ ...checkForm, location: e.target.value })} />
              </div>
              <div style={{ width: 260 }}>
                <Input label="Checklist item" value={checkForm.checklistItem} onChange={(e) => setCheckForm({ ...checkForm, checklistItem: e.target.value })} />
              </div>
              <div style={{ width: 140 }}>
                <Select label="Frequency" value={checkForm.frequency} onChange={(e) => setCheckForm({ ...checkForm, frequency: e.target.value })}>
                  {['DAILY', 'WEEKLY', 'MONTHLY', 'QUARTERLY', 'ANNUAL'].map((v) => (
                    <option key={v} value={v}>
                      {v}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 160 }}>
                <Input label="Due on" type="date" value={checkForm.dueOn} onChange={(e) => setCheckForm({ ...checkForm, dueOn: e.target.value })} />
              </div>
              <Button
                loading={busy}
                disabled={!checkForm.location.trim() || !checkForm.checklistItem.trim()}
                onClick={() => void run(() => apiFetch('/ops/biomedical/safety-checks', { method: 'POST', body: JSON.stringify({ checkType: checkForm.checkType, location: checkForm.location, checklistItem: checkForm.checklistItem, frequency: checkForm.frequency, dueOn: checkForm.dueOn || undefined }) }), 'Safety check created')}
              >
                Add check
              </Button>
            </div>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Type</TableHead>
                <TableHead>Location</TableHead>
                <TableHead>Item</TableHead>
                <TableHead>Due</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {checks.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No safety checks scheduled.</TableCell>
                </TableRow>
              ) : null}
              {checks.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{row.checkType}</TableCell>
                  <TableCell>{row.location}</TableCell>
                  <TableCell>{row.checklistItem}</TableCell>
                  <TableCell>{row.dueOn ?? '-'}</TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'PASS' ? 'success' : row.status === 'FAIL' || row.status === 'OVERDUE' ? 'critical' : 'warning'}>{row.status}</Badge>
                  </TableCell>
                  <TableCell>
                    <Can anyOf="ops:write:facilities">
                      <div style={{ display: 'flex', gap: 6 }}>
                        <Button size="sm" variant="outline" disabled={busy} onClick={() => void run(() => apiFetch(`/ops/biomedical/safety-checks/${row.id}/perform`, { method: 'POST', body: JSON.stringify({ result: 'PASS' }) }), 'Check passed')}>
                          Pass
                        </Button>
                        <Button size="sm" variant="ghost" disabled={busy} onClick={() => void run(() => apiFetch(`/ops/biomedical/safety-checks/${row.id}/perform`, { method: 'POST', body: JSON.stringify({ result: 'FAIL', resultNotes: 'Failed inspection' }) }), 'Check failed')}>
                          Fail
                        </Button>
                      </div>
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </Stack>
      ) : null}
    </ContentPanel>
  );
}
