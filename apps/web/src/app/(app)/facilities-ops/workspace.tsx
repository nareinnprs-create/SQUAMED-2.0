'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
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
  Tabs,
  TabsContent,
  TabsList,
  TabsTrigger,
  Textarea,
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const LAUNDRY_STATUSES = ['RECEIVED', 'WASHING', 'READY', 'DISPATCHED'];
const ENGINEERING_CATEGORIES = ['ELECTRICAL', 'HVAC', 'MEDICAL_GAS', 'WATER', 'CIVIL'];
const ENGINEERING_STATUSES = ['OPEN', 'ASSIGNED', 'IN_PROGRESS', 'RESOLVED', 'CLOSED'];
const PRIORITIES = ['LOW', 'MEDIUM', 'HIGH'];
const GAS_TYPES = ['OXYGEN', 'VACUUM', 'AIR', 'N2O'];
const GATE_TYPES = ['VISITOR', 'ATTENDANT', 'VENDOR', 'VEHICLE'];
const HELPDESK_CATEGORIES = ['IT', 'EHR', 'BIOMEDICAL', 'FACILITY', 'OTHER'];
const CALL_TYPES = ['APPOINTMENT', 'QUERY', 'GRIEVANCE', 'EMERGENCY'];

interface LaundryBatch {
  id: string;
  batchNo: string;
  linenType: string;
  soiledCount: number;
  cleanCount: number;
  status: string;
  receivedAt: string | null;
  completedAt: string | null;
}

interface WorkOrder {
  id: string;
  assetOrArea: string;
  category: string;
  issue: string;
  priority: string;
  status: string;
  assignedTo: string | null;
  resolvedAt: string | null;
  downtimeMinutes: number | null;
}

interface GasCheck {
  id: string;
  location: string;
  gasType: string;
  pressureBar: number;
  checkedAt: string | null;
  status: string;
  notes: string | null;
}

interface FireDrill {
  id: string;
  drillDate: string;
  conductedBy: string | null;
  evacuationTimeSec: number | null;
  participants: number | null;
  status: string;
  findings: string | null;
}

interface GatePass {
  id: string;
  passType: string;
  passNo: string;
  personName: string;
  purpose: string | null;
  validFrom: string | null;
  validUntil: string | null;
  status: string;
}

interface HelpdeskTicket {
  id: string;
  category: string;
  title: string;
  description: string | null;
  priority: string;
  status: string;
  assignedTo: string | null;
  resolvedAt: string | null;
}

interface CallLog {
  id: string;
  callerPhone: string | null;
  callerName: string | null;
  callType: string;
  languageCode: string;
  status: string;
  agentId: string | null;
  loggedAt: string | null;
}

interface Summary {
  laundryPending: number;
  openWorkOrders: number;
  gasAlerts: number;
  fireDrillsCompleted: number;
  activeGatePasses: number;
  openHelpdesk: number;
  openCalls: number;
}

const emptyLaundryForm = { batchNo: '', linenType: '', soiledCount: '', cleanCount: '0' };
const emptyEngineeringForm = { assetOrArea: '', category: 'ELECTRICAL', issue: '', priority: 'MEDIUM' };
const emptyGasForm = { location: '', gasType: 'OXYGEN', pressureBar: '', notes: '' };
const emptyFireForm = { drillDate: '', conductedBy: '', evacuationTimeSec: '', participants: '', findings: '' };
const emptyGateForm = { passType: 'VISITOR', passNo: '', personName: '', purpose: '', validUntil: '' };
const emptyHelpdeskForm = { category: 'IT', title: '', description: '', priority: 'MEDIUM' };
const emptyCallForm = { callerPhone: '', callerName: '', callType: 'APPOINTMENT', languageCode: 'en' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['READY', 'DISPATCHED', 'RESOLVED', 'CLOSED', 'COMPLETED', 'OK', 'EXITED', 'CONVERTED', 'ENTERED'].includes(upper)) {
    return 'success';
  }
  if (['LEAK', 'EXPIRED', 'FOLLOW_UP'].includes(upper)) return 'critical';
  if (['RECEIVED', 'OPEN', 'ISSUED', 'LOGGED', 'LOW'].includes(upper)) return 'warning';
  if (['WASHING', 'ASSIGNED', 'IN_PROGRESS', 'MAINTENANCE'].includes(upper)) return 'information';
  return 'neutral';
}

export function FacilitiesOpsWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('laundry');
  const [laundry, setLaundry] = useState<LaundryBatch[]>([]);
  const [workOrders, setWorkOrders] = useState<WorkOrder[]>([]);
  const [gasChecks, setGasChecks] = useState<GasCheck[]>([]);
  const [fireDrills, setFireDrills] = useState<FireDrill[]>([]);
  const [gatePasses, setGatePasses] = useState<GatePass[]>([]);
  const [tickets, setTickets] = useState<HelpdeskTicket[]>([]);
  const [callLogs, setCallLogs] = useState<CallLog[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [laundryForm, setLaundryForm] = useState(emptyLaundryForm);
  const [engineeringForm, setEngineeringForm] = useState(emptyEngineeringForm);
  const [gasForm, setGasForm] = useState(emptyGasForm);
  const [fireForm, setFireForm] = useState(emptyFireForm);
  const [gateForm, setGateForm] = useState(emptyGateForm);
  const [helpdeskForm, setHelpdeskForm] = useState(emptyHelpdeskForm);
  const [callForm, setCallForm] = useState(emptyCallForm);

  const load = useCallback(async () => {
    try {
      const [la, wo, gas, fire, gate, hd, calls, sum] = await Promise.all([
        apiFetch<LaundryBatch[]>('/facilities-ops/laundry').catch(() => [] as LaundryBatch[]),
        apiFetch<WorkOrder[]>('/facilities-ops/engineering').catch(() => [] as WorkOrder[]),
        apiFetch<GasCheck[]>('/facilities-ops/medical-gas').catch(() => [] as GasCheck[]),
        apiFetch<FireDrill[]>('/facilities-ops/fire-drills').catch(() => [] as FireDrill[]),
        apiFetch<GatePass[]>('/facilities-ops/gate-passes').catch(() => [] as GatePass[]),
        apiFetch<HelpdeskTicket[]>('/facilities-ops/helpdesk').catch(() => [] as HelpdeskTicket[]),
        apiFetch<CallLog[]>('/facilities-ops/call-centre').catch(() => [] as CallLog[]),
        apiFetch<Summary>('/facilities-ops/summary').catch(() => null),
      ]);
      setLaundry(Array.isArray(la) ? la : []);
      setWorkOrders(Array.isArray(wo) ? wo : []);
      setGasChecks(Array.isArray(gas) ? gas : []);
      setFireDrills(Array.isArray(fire) ? fire : []);
      setGatePasses(Array.isArray(gate) ? gate : []);
      setTickets(Array.isArray(hd) ? hd : []);
      setCallLogs(Array.isArray(calls) ? calls : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load facilities workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['facilitiesops'], load);

  async function act(path: string, key: string, body: Record<string, unknown> = {}, method = 'POST') {
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(path, { method, body: JSON.stringify(body) });
      await load();
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed');
      return false;
    } finally {
      setBusy(null);
    }
  }

  async function createLaundry() {
    const ok = await act('/facilities-ops/laundry', 'laundry', {
      batchNo: laundryForm.batchNo,
      linenType: laundryForm.linenType,
      soiledCount: Number(laundryForm.soiledCount),
      cleanCount: Number(laundryForm.cleanCount || 0),
    });
    if (ok) {
      setLaundryForm(emptyLaundryForm);
      setNotice('Laundry batch received.');
    }
  }

  async function createWorkOrder() {
    const ok = await act('/facilities-ops/engineering', 'engineering', {
      assetOrArea: engineeringForm.assetOrArea,
      category: engineeringForm.category,
      issue: engineeringForm.issue,
      priority: engineeringForm.priority,
    });
    if (ok) {
      setEngineeringForm(emptyEngineeringForm);
      setNotice('Work order raised.');
    }
  }

  async function createGasCheck() {
    const ok = await act('/facilities-ops/medical-gas', 'gas', {
      location: gasForm.location,
      gasType: gasForm.gasType,
      pressureBar: Number(gasForm.pressureBar),
      notes: gasForm.notes || null,
    });
    if (ok) {
      setGasForm(emptyGasForm);
      setNotice('Medical gas check recorded.');
    }
  }

  async function createFireDrill() {
    const ok = await act('/facilities-ops/fire-drills', 'fire', {
      drillDate: fireForm.drillDate,
      conductedBy: fireForm.conductedBy || null,
      evacuationTimeSec: fireForm.evacuationTimeSec ? Number(fireForm.evacuationTimeSec) : null,
      participants: fireForm.participants ? Number(fireForm.participants) : null,
      findings: fireForm.findings || null,
    });
    if (ok) {
      setFireForm(emptyFireForm);
      setNotice('Fire drill recorded.');
    }
  }

  async function createGatePass() {
    const ok = await act('/facilities-ops/gate-passes', 'gate', {
      passType: gateForm.passType,
      passNo: gateForm.passNo,
      personName: gateForm.personName,
      purpose: gateForm.purpose || null,
      validUntil: gateForm.validUntil ? new Date(gateForm.validUntil).toISOString() : null,
    });
    if (ok) {
      setGateForm(emptyGateForm);
      setNotice('Gate pass issued.');
    }
  }

  async function createHelpdesk() {
    const ok = await act('/facilities-ops/helpdesk', 'helpdesk', {
      category: helpdeskForm.category,
      title: helpdeskForm.title,
      description: helpdeskForm.description || null,
      priority: helpdeskForm.priority,
    });
    if (ok) {
      setHelpdeskForm(emptyHelpdeskForm);
      setNotice('Helpdesk ticket created.');
    }
  }

  async function createCallLog() {
    const ok = await act('/facilities-ops/call-centre', 'call', {
      callerPhone: callForm.callerPhone || null,
      callerName: callForm.callerName || null,
      callType: callForm.callType,
      languageCode: callForm.languageCode,
    });
    if (ok) {
      setCallForm(emptyCallForm);
      setNotice('Call logged.');
    }
  }

  const cards = summary
    ? [
        { label: 'Laundry pending', value: String(summary.laundryPending ?? 0) },
        { label: 'Open work orders', value: String(summary.openWorkOrders ?? 0) },
        { label: 'Gas alerts', value: String(summary.gasAlerts ?? 0) },
        { label: 'Fire drills completed', value: String(summary.fireDrillsCompleted ?? 0) },
        { label: 'Active gate passes', value: String(summary.activeGatePasses ?? 0) },
        { label: 'Open helpdesk', value: String(summary.openHelpdesk ?? 0) },
        { label: 'Open calls', value: String(summary.openCalls ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Facilities & Support Services Plus')}
        description="Laundry, engineering work orders, medical gas safety, fire drills, gate passes, helpdesk and call centre operations."
        actions={
          <Button variant="outline" size="sm" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        {summary ? (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(140px, 1fr))', gap: 10 }}>
            {cards.map((card) => (
              <ContentPanel key={card.label}>
                <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{card.label}</div>
                <div style={{ fontSize: 20, fontWeight: 600 }}>{card.value}</div>
              </ContentPanel>
            ))}
          </div>
        ) : null}

        <Tabs value={tab} onValueChange={setTab}>
          <TabsList>
            <TabsTrigger value="laundry">Laundry</TabsTrigger>
            <TabsTrigger value="engineering">Engineering</TabsTrigger>
            <TabsTrigger value="medical-gas">Medical gas</TabsTrigger>
            <TabsTrigger value="fire-safety">Fire safety</TabsTrigger>
            <TabsTrigger value="gate-passes">Gate passes</TabsTrigger>
            <TabsTrigger value="helpdesk">Helpdesk</TabsTrigger>
            <TabsTrigger value="call-centre">Call centre</TabsTrigger>
          </TabsList>

          <TabsContent value="laundry">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Batch</TableHead>
                      <TableHead>Linen</TableHead>
                      <TableHead>Soiled</TableHead>
                      <TableHead>Clean</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Completed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {laundry.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No laundry batches recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {laundry.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.batchNo}</TableCell>
                        <TableCell>{row.linenType}</TableCell>
                        <TableCell>{row.soiledCount}</TableCell>
                        <TableCell>{row.cleanCount}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.completedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="facilitiesops:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {LAUNDRY_STATUSES.indexOf(row.status) >= 0 && row.status !== 'DISPATCHED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `laundry-${row.id}`}
                                  onClick={() =>
                                    void act(
                                      `/facilities-ops/laundry/${row.id}/status`,
                                      `laundry-${row.id}`,
                                      { status: LAUNDRY_STATUSES[LAUNDRY_STATUSES.indexOf(row.status) + 1] },
                                      'PATCH',
                                    )
                                  }
                                >
                                  Advance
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

              <Can anyOf="facilitiesops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Receive laundry batch</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Laundry batch no" value={laundryForm.batchNo} onChange={(e) => setLaundryForm({ ...laundryForm, batchNo: e.target.value })} />
                      <Input label="Linen type" value={laundryForm.linenType} onChange={(e) => setLaundryForm({ ...laundryForm, linenType: e.target.value })} />
                      <Input label="Soiled count" value={laundryForm.soiledCount} onChange={(e) => setLaundryForm({ ...laundryForm, soiledCount: e.target.value })} />
                      <Input label="Clean count" value={laundryForm.cleanCount} onChange={(e) => setLaundryForm({ ...laundryForm, cleanCount: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'laundry' || !laundryForm.batchNo.trim() || !laundryForm.linenType.trim() || !laundryForm.soiledCount.trim()}
                        onClick={() => void createLaundry()}
                      >
                        Receive batch
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="engineering">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Asset / area</TableHead>
                      <TableHead>Category</TableHead>
                      <TableHead>Issue</TableHead>
                      <TableHead>Priority</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Downtime (min)</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {workOrders.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No engineering work orders.</TableCell>
                      </TableRow>
                    ) : null}
                    {workOrders.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.assetOrArea}</TableCell>
                        <TableCell>{row.category}</TableCell>
                        <TableCell>{row.issue}</TableCell>
                        <TableCell>{row.priority}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.downtimeMinutes ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="facilitiesops:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {ENGINEERING_STATUSES.indexOf(row.status) >= 0 && row.status !== 'CLOSED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `eng-${row.id}`}
                                  onClick={() =>
                                    void act(
                                      `/facilities-ops/engineering/${row.id}/status`,
                                      `eng-${row.id}`,
                                      { status: ENGINEERING_STATUSES[ENGINEERING_STATUSES.indexOf(row.status) + 1] },
                                      'PATCH',
                                    )
                                  }
                                >
                                  Advance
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

              <Can anyOf="facilitiesops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Raise work order</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Asset or area" value={engineeringForm.assetOrArea} onChange={(e) => setEngineeringForm({ ...engineeringForm, assetOrArea: e.target.value })} />
                      <Select label="Engineering category" value={engineeringForm.category} onChange={(e) => setEngineeringForm({ ...engineeringForm, category: e.target.value })}>
                        {ENGINEERING_CATEGORIES.map((c) => (
                          <option key={c} value={c}>
                            {c}
                          </option>
                        ))}
                      </Select>
                      <Select label="Work order priority" value={engineeringForm.priority} onChange={(e) => setEngineeringForm({ ...engineeringForm, priority: e.target.value })}>
                        {PRIORITIES.map((p) => (
                          <option key={p} value={p}>
                            {p}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <Textarea
                      aria-label="Work order issue"
                      rows={2}
                      value={engineeringForm.issue}
                      onChange={(e) => setEngineeringForm({ ...engineeringForm, issue: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'engineering' || !engineeringForm.assetOrArea.trim() || !engineeringForm.issue.trim()}
                        onClick={() => void createWorkOrder()}
                      >
                        Raise work order
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="medical-gas">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Location</TableHead>
                      <TableHead>Gas</TableHead>
                      <TableHead>Pressure (bar)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Checked at</TableHead>
                      <TableHead>Notes</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {gasChecks.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No medical gas checks recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {gasChecks.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.location}</TableCell>
                        <TableCell>{row.gasType}</TableCell>
                        <TableCell>{row.pressureBar}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.checkedAt ?? '-'}</TableCell>
                        <TableCell>{row.notes ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="facilitiesops:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'OK' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `gas-${row.id}`}
                                  onClick={() => void act(`/facilities-ops/medical-gas/${row.id}/status`, `gas-${row.id}`, { status: 'OK' }, 'PATCH')}
                                >
                                  Mark OK
                                </Button>
                              ) : null}
                              {row.status !== 'LOW' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `gas-${row.id}`}
                                  onClick={() => void act(`/facilities-ops/medical-gas/${row.id}/status`, `gas-${row.id}`, { status: 'LOW' }, 'PATCH')}
                                >
                                  Flag low
                                </Button>
                              ) : null}
                              {row.status !== 'LEAK' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `gas-${row.id}`}
                                  onClick={() => void act(`/facilities-ops/medical-gas/${row.id}/status`, `gas-${row.id}`, { status: 'LEAK' }, 'PATCH')}
                                >
                                  Report leak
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

              <Can anyOf="facilitiesops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record gas check</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Gas location" value={gasForm.location} onChange={(e) => setGasForm({ ...gasForm, location: e.target.value })} />
                      <Select label="Gas type" value={gasForm.gasType} onChange={(e) => setGasForm({ ...gasForm, gasType: e.target.value })}>
                        {GAS_TYPES.map((g) => (
                          <option key={g} value={g}>
                            {g}
                          </option>
                        ))}
                      </Select>
                      <Input label="Pressure bar" value={gasForm.pressureBar} onChange={(e) => setGasForm({ ...gasForm, pressureBar: e.target.value })} />
                      <Input label="Gas notes" value={gasForm.notes} onChange={(e) => setGasForm({ ...gasForm, notes: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'gas' || !gasForm.location.trim() || !gasForm.pressureBar.trim()}
                        onClick={() => void createGasCheck()}
                      >
                        Save gas check
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="fire-safety">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Date</TableHead>
                      <TableHead>Conducted by</TableHead>
                      <TableHead>Evacuation (sec)</TableHead>
                      <TableHead>Participants</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Findings</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {fireDrills.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No fire safety drills recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {fireDrills.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.drillDate}</TableCell>
                        <TableCell>{row.conductedBy ?? '-'}</TableCell>
                        <TableCell>{row.evacuationTimeSec ?? '-'}</TableCell>
                        <TableCell>{row.participants ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.findings ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="facilitiesops:manage:fire">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'COMPLETED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `fire-${row.id}`}
                                  onClick={() => void act(`/facilities-ops/fire-drills/${row.id}/status`, `fire-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                >
                                  Mark completed
                                </Button>
                              ) : null}
                              {row.status !== 'FOLLOW_UP' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `fire-${row.id}`}
                                  onClick={() => void act(`/facilities-ops/fire-drills/${row.id}/status`, `fire-${row.id}`, { status: 'FOLLOW_UP' }, 'PATCH')}
                                >
                                  Follow up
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

              <Can anyOf="facilitiesops:manage:fire">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record fire drill</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Drill date" type="date" value={fireForm.drillDate} onChange={(e) => setFireForm({ ...fireForm, drillDate: e.target.value })} />
                      <Input label="Conducted by" value={fireForm.conductedBy} onChange={(e) => setFireForm({ ...fireForm, conductedBy: e.target.value })} />
                      <Input label="Evacuation seconds" value={fireForm.evacuationTimeSec} onChange={(e) => setFireForm({ ...fireForm, evacuationTimeSec: e.target.value })} />
                      <Input label="Participants count" value={fireForm.participants} onChange={(e) => setFireForm({ ...fireForm, participants: e.target.value })} />
                    </div>
                    <Input label="Drill findings" value={fireForm.findings} onChange={(e) => setFireForm({ ...fireForm, findings: e.target.value })} />
                    <div>
                      <Button disabled={busy === 'fire' || !fireForm.drillDate} onClick={() => void createFireDrill()}>
                        Save fire drill
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="gate-passes">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Pass no</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Person</TableHead>
                      <TableHead>Purpose</TableHead>
                      <TableHead>Valid until</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {gatePasses.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No gate passes issued.</TableCell>
                      </TableRow>
                    ) : null}
                    {gatePasses.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.passNo}</TableCell>
                        <TableCell>{row.passType}</TableCell>
                        <TableCell>{row.personName}</TableCell>
                        <TableCell>{row.purpose ?? '-'}</TableCell>
                        <TableCell>{row.validUntil ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="facilitiesops:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'ISSUED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `gate-${row.id}`}
                                  onClick={() => void act(`/facilities-ops/gate-passes/${row.id}/status`, `gate-${row.id}`, { status: 'ENTERED' }, 'PATCH')}
                                >
                                  Mark entered
                                </Button>
                              ) : null}
                              {['ISSUED', 'ENTERED'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `gate-${row.id}`}
                                  onClick={() => void act(`/facilities-ops/gate-passes/${row.id}/status`, `gate-${row.id}`, { status: 'EXITED' }, 'PATCH')}
                                >
                                  Mark exited
                                </Button>
                              ) : null}
                              {row.status !== 'EXPIRED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `gate-${row.id}`}
                                  onClick={() => void act(`/facilities-ops/gate-passes/${row.id}/status`, `gate-${row.id}`, { status: 'EXPIRED' }, 'PATCH')}
                                >
                                  Expire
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

              <Can anyOf="facilitiesops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Issue gate pass</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Select label="Gate pass type" value={gateForm.passType} onChange={(e) => setGateForm({ ...gateForm, passType: e.target.value })}>
                        {GATE_TYPES.map((g) => (
                          <option key={g} value={g}>
                            {g}
                          </option>
                        ))}
                      </Select>
                      <Input label="Gate pass number" value={gateForm.passNo} onChange={(e) => setGateForm({ ...gateForm, passNo: e.target.value })} />
                      <Input label="Person name" value={gateForm.personName} onChange={(e) => setGateForm({ ...gateForm, personName: e.target.value })} />
                      <Input label="Pass valid until" type="datetime-local" value={gateForm.validUntil} onChange={(e) => setGateForm({ ...gateForm, validUntil: e.target.value })} />
                    </div>
                    <Input label="Pass purpose" value={gateForm.purpose} onChange={(e) => setGateForm({ ...gateForm, purpose: e.target.value })} />
                    <div>
                      <Button
                        disabled={busy === 'gate' || !gateForm.passNo.trim() || !gateForm.personName.trim() || !gateForm.validUntil}
                        onClick={() => void createGatePass()}
                      >
                        Issue pass
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="helpdesk">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Title</TableHead>
                      <TableHead>Category</TableHead>
                      <TableHead>Priority</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Resolved at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {tickets.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No helpdesk tickets.</TableCell>
                      </TableRow>
                    ) : null}
                    {tickets.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.title}</TableCell>
                        <TableCell>{row.category}</TableCell>
                        <TableCell>{row.priority}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.resolvedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="facilitiesops:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'OPEN' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `hd-${row.id}`}
                                  onClick={() => void act(`/facilities-ops/helpdesk/${row.id}/status`, `hd-${row.id}`, { status: 'ASSIGNED' }, 'PATCH')}
                                >
                                  Assign
                                </Button>
                              ) : null}
                              {['OPEN', 'ASSIGNED'].includes(row.status) ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `hd-${row.id}`}
                                    onClick={() => void act(`/facilities-ops/helpdesk/${row.id}/status`, `hd-${row.id}`, { status: 'RESOLVED' }, 'PATCH')}
                                  >
                                    Resolve
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `hd-${row.id}`}
                                    onClick={() => void act(`/facilities-ops/helpdesk/${row.id}/status`, `hd-${row.id}`, { status: 'CLOSED' }, 'PATCH')}
                                  >
                                    Close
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

              <Can anyOf="facilitiesops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Raise helpdesk ticket</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Select label="Helpdesk category" value={helpdeskForm.category} onChange={(e) => setHelpdeskForm({ ...helpdeskForm, category: e.target.value })}>
                        {HELPDESK_CATEGORIES.map((c) => (
                          <option key={c} value={c}>
                            {c}
                          </option>
                        ))}
                      </Select>
                      <Input label="Ticket title" value={helpdeskForm.title} onChange={(e) => setHelpdeskForm({ ...helpdeskForm, title: e.target.value })} />
                      <Select label="Ticket priority" value={helpdeskForm.priority} onChange={(e) => setHelpdeskForm({ ...helpdeskForm, priority: e.target.value })}>
                        {PRIORITIES.map((p) => (
                          <option key={p} value={p}>
                            {p}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <Textarea
                      aria-label="Ticket description"
                      rows={2}
                      value={helpdeskForm.description}
                      onChange={(e) => setHelpdeskForm({ ...helpdeskForm, description: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'helpdesk' || !helpdeskForm.title.trim()} onClick={() => void createHelpdesk()}>
                        Create ticket
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="call-centre">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Caller</TableHead>
                      <TableHead>Phone</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Logged at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {callLogs.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No call centre logs.</TableCell>
                      </TableRow>
                    ) : null}
                    {callLogs.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.callerName ?? '-'}</TableCell>
                        <TableCell>{row.callerPhone ?? '-'}</TableCell>
                        <TableCell>{row.callType}</TableCell>
                        <TableCell>{row.languageCode}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.loggedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="facilitiesops:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'LOGGED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `call-${row.id}`}
                                    onClick={() => void act(`/facilities-ops/call-centre/${row.id}/status`, `call-${row.id}`, { status: 'CONVERTED' }, 'PATCH')}
                                  >
                                    Mark converted
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `call-${row.id}`}
                                    onClick={() => void act(`/facilities-ops/call-centre/${row.id}/status`, `call-${row.id}`, { status: 'CLOSED' }, 'PATCH')}
                                  >
                                    Close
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

              <Can anyOf="facilitiesops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Log call</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Caller phone" value={callForm.callerPhone} onChange={(e) => setCallForm({ ...callForm, callerPhone: e.target.value })} />
                      <Input label="Caller name" value={callForm.callerName} onChange={(e) => setCallForm({ ...callForm, callerName: e.target.value })} />
                      <Select label="Call type" value={callForm.callType} onChange={(e) => setCallForm({ ...callForm, callType: e.target.value })}>
                        {CALL_TYPES.map((c) => (
                          <option key={c} value={c}>
                            {c}
                          </option>
                        ))}
                      </Select>
                      <Input label="Call language" value={callForm.languageCode} onChange={(e) => setCallForm({ ...callForm, languageCode: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'call'} onClick={() => void createCallLog()}>
                        Log call
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>
        </Tabs>
      </Stack>
    </div>
  );
}
