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

const DEVICE_TYPES = ['VENTILATOR', 'PUMP', 'MONITOR', 'OXYGEN', 'ANALYZER'];
const DEVICE_STATUSES = ['ONLINE', 'OFFLINE', 'MAINTENANCE', 'ALARM'];
const ALARM_SEVERITIES = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];
const OBSERVATION_TYPES = ['VITALS', 'INFUSION', 'VENTILATOR', 'GLUCOSE'];
const MAINTENANCE_TYPES = ['PM', 'CALIBRATION', 'REPAIR'];

interface Device {
  id: string;
  deviceCode: string;
  deviceName: string;
  deviceType: string;
  location: string | null;
  status: string;
  lastSeenAt: string | null;
}

interface Telemetry {
  id: string;
  deviceId: string | null;
  patientId: string | null;
  metricName: string;
  metricValue: number;
  unit: string | null;
  status: string;
  recordedAt: string | null;
}

interface Alarm {
  id: string;
  deviceId: string | null;
  patientId: string | null;
  alarmCode: string;
  severity: string;
  message: string | null;
  status: string;
  acknowledgedBy: string | null;
  acknowledgedAt: string | null;
}

interface Command {
  id: string;
  deviceId: string | null;
  commandType: string;
  payload: string | null;
  status: string;
  issuedBy: string | null;
  issuedAt: string | null;
}

interface Mapping {
  id: string;
  deviceId: string | null;
  vendorCode: string;
  internalCode: string;
  status: string;
}

interface Bedside {
  id: string;
  patientId: string;
  deviceId: string | null;
  observationType: string;
  payload: string | null;
  status: string;
  recordedAt: string | null;
}

interface Maintenance {
  id: string;
  deviceId: string | null;
  maintenanceType: string;
  dueDate: string | null;
  status: string;
  completedAt: string | null;
}

interface Summary {
  totalDevices: number;
  onlineDevices: number;
  offlineDevices: number;
  activeAlarms: number;
  criticalAlarms: number;
  queuedCommands: number;
  activeMappings: number;
  bedsideObservations: number;
  pendingMaintenance: number;
}

const emptyDeviceForm = { deviceCode: '', deviceName: '', deviceType: 'MONITOR', location: '', status: 'ONLINE' };
const emptyTelemetryForm = { deviceId: '', patientId: '', metricName: '', metricValue: '', unit: '' };
const emptyAlarmForm = { deviceId: '', patientId: '', alarmCode: '', severity: 'MEDIUM', message: '' };
const emptyCommandForm = { deviceId: '', commandType: '', payload: '' };
const emptyMappingForm = { deviceId: '', vendorCode: '', internalCode: '' };
const emptyBedsideForm = { patientId: '', deviceId: '', observationType: 'VITALS', payload: '' };
const emptyMaintenanceForm = { deviceId: '', maintenanceType: 'PM', dueDate: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ONLINE', 'ACTIVE', 'ACKNOWLEDGED', 'COMPLETED', 'REVIEWED', 'RECORDED', 'SENT'].includes(upper)) return 'success';
  if (['OFFLINE', 'FAILED', 'CRITICAL', 'CLEARED', 'INACTIVE', 'OVERDUE'].includes(upper)) return 'critical';
  if (['PENDING', 'QUEUED', 'FLAGGED', 'MAINTENANCE', 'HIGH'].includes(upper)) return 'warning';
  if (['ALARM', 'MEDIUM'].includes(upper)) return 'information';
  return 'neutral';
}

export function DeviceOpsWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('devices');
  const [devices, setDevices] = useState<Device[]>([]);
  const [telemetry, setTelemetry] = useState<Telemetry[]>([]);
  const [alarms, setAlarms] = useState<Alarm[]>([]);
  const [commands, setCommands] = useState<Command[]>([]);
  const [mappings, setMappings] = useState<Mapping[]>([]);
  const [bedside, setBedside] = useState<Bedside[]>([]);
  const [maintenance, setMaintenance] = useState<Maintenance[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [deviceForm, setDeviceForm] = useState(emptyDeviceForm);
  const [telemetryForm, setTelemetryForm] = useState(emptyTelemetryForm);
  const [alarmForm, setAlarmForm] = useState(emptyAlarmForm);
  const [commandForm, setCommandForm] = useState(emptyCommandForm);
  const [mappingForm, setMappingForm] = useState(emptyMappingForm);
  const [bedsideForm, setBedsideForm] = useState(emptyBedsideForm);
  const [maintenanceForm, setMaintenanceForm] = useState(emptyMaintenanceForm);

  const load = useCallback(async () => {
    try {
      const [dev, tel, alm, cmd, map, bed, mnt, sum] = await Promise.all([
        apiFetch<Device[]>('/device-ops/devices').catch(() => [] as Device[]),
        apiFetch<Telemetry[]>('/device-ops/telemetry').catch(() => [] as Telemetry[]),
        apiFetch<Alarm[]>('/device-ops/alarms').catch(() => [] as Alarm[]),
        apiFetch<Command[]>('/device-ops/commands').catch(() => [] as Command[]),
        apiFetch<Mapping[]>('/device-ops/mappings').catch(() => [] as Mapping[]),
        apiFetch<Bedside[]>('/device-ops/bedside').catch(() => [] as Bedside[]),
        apiFetch<Maintenance[]>('/device-ops/maintenance').catch(() => [] as Maintenance[]),
        apiFetch<Summary>('/device-ops/summary').catch(() => null),
      ]);
      setDevices(Array.isArray(dev) ? dev : []);
      setTelemetry(Array.isArray(tel) ? tel : []);
      setAlarms(Array.isArray(alm) ? alm : []);
      setCommands(Array.isArray(cmd) ? cmd : []);
      setMappings(Array.isArray(map) ? map : []);
      setBedside(Array.isArray(bed) ? bed : []);
      setMaintenance(Array.isArray(mnt) ? mnt : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load device operations workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['deviceops'], load);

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

  async function createDevice() {
    const ok = await act('/device-ops/devices', 'device', {
      deviceCode: deviceForm.deviceCode,
      deviceName: deviceForm.deviceName,
      deviceType: deviceForm.deviceType,
      location: deviceForm.location || null,
      status: deviceForm.status,
    });
    if (ok) {
      setDeviceForm(emptyDeviceForm);
      setNotice('Device registered.');
    }
  }

  async function createTelemetry() {
    const ok = await act('/device-ops/telemetry', 'telemetry', {
      deviceId: telemetryForm.deviceId || null,
      patientId: telemetryForm.patientId || null,
      metricName: telemetryForm.metricName,
      metricValue: Number(telemetryForm.metricValue),
      unit: telemetryForm.unit || null,
    });
    if (ok) {
      setTelemetryForm(emptyTelemetryForm);
      setNotice('Telemetry recorded.');
    }
  }

  async function createAlarm() {
    const ok = await act('/device-ops/alarms', 'alarm', {
      deviceId: alarmForm.deviceId || null,
      patientId: alarmForm.patientId || null,
      alarmCode: alarmForm.alarmCode,
      severity: alarmForm.severity,
      message: alarmForm.message || null,
    });
    if (ok) {
      setAlarmForm(emptyAlarmForm);
      setNotice('Alarm raised.');
    }
  }

  async function createCommand() {
    const ok = await act('/device-ops/commands', 'command', {
      deviceId: commandForm.deviceId || null,
      commandType: commandForm.commandType,
      payload: commandForm.payload || null,
    });
    if (ok) {
      setCommandForm(emptyCommandForm);
      setNotice('Command queued.');
    }
  }

  async function createMapping() {
    const ok = await act('/device-ops/mappings', 'mapping', {
      deviceId: mappingForm.deviceId || null,
      vendorCode: mappingForm.vendorCode,
      internalCode: mappingForm.internalCode,
    });
    if (ok) {
      setMappingForm(emptyMappingForm);
      setNotice('Mapping saved.');
    }
  }

  async function createBedside() {
    const ok = await act('/device-ops/bedside', 'bedside', {
      patientId: bedsideForm.patientId,
      deviceId: bedsideForm.deviceId || null,
      observationType: bedsideForm.observationType,
      payload: bedsideForm.payload || null,
    });
    if (ok) {
      setBedsideForm(emptyBedsideForm);
      setNotice('Bedside observation recorded.');
    }
  }

  async function createMaintenance() {
    const ok = await act('/device-ops/maintenance', 'maintenance', {
      deviceId: maintenanceForm.deviceId || null,
      maintenanceType: maintenanceForm.maintenanceType,
      dueDate: maintenanceForm.dueDate || null,
    });
    if (ok) {
      setMaintenanceForm(emptyMaintenanceForm);
      setNotice('Maintenance scheduled.');
    }
  }

  const cards = summary
    ? [
        { label: 'Total devices', value: String(summary.totalDevices ?? 0) },
        { label: 'Online devices', value: String(summary.onlineDevices ?? 0) },
        { label: 'Offline devices', value: String(summary.offlineDevices ?? 0) },
        { label: 'Active alarms', value: String(summary.activeAlarms ?? 0) },
        { label: 'Critical alarms', value: String(summary.criticalAlarms ?? 0) },
        { label: 'Queued commands', value: String(summary.queuedCommands ?? 0) },
        { label: 'Active mappings', value: String(summary.activeMappings ?? 0) },
        { label: 'Bedside observations', value: String(summary.bedsideObservations ?? 0) },
        { label: 'Pending maintenance', value: String(summary.pendingMaintenance ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Device Telemetry & Bedside Connectivity')}
        description="Device registry, live telemetry, alarms, remote commands, vendor mappings, bedside observations and maintenance."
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
            <TabsTrigger value="devices">Devices</TabsTrigger>
            <TabsTrigger value="telemetry">Telemetry</TabsTrigger>
            <TabsTrigger value="alarms">Alarms</TabsTrigger>
            <TabsTrigger value="commands">Commands</TabsTrigger>
            <TabsTrigger value="mappings">Mappings</TabsTrigger>
            <TabsTrigger value="bedside">Bedside</TabsTrigger>
            <TabsTrigger value="maintenance">Maintenance</TabsTrigger>
          </TabsList>

          <TabsContent value="devices">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Location</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Last seen</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {devices.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No devices registered.</TableCell>
                      </TableRow>
                    ) : null}
                    {devices.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.deviceCode}</TableCell>
                        <TableCell>{row.deviceName}</TableCell>
                        <TableCell>{row.deviceType}</TableCell>
                        <TableCell>{row.location ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.lastSeenAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="deviceops:write:device">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'ONLINE' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `dev-${row.id}`}
                                  onClick={() => void act(`/device-ops/devices/${row.id}/status`, `dev-${row.id}`, { status: 'ONLINE' }, 'PATCH')}
                                >
                                  Mark online
                                </Button>
                              ) : null}
                              {row.status !== 'OFFLINE' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `dev-${row.id}`}
                                  onClick={() => void act(`/device-ops/devices/${row.id}/status`, `dev-${row.id}`, { status: 'OFFLINE' }, 'PATCH')}
                                >
                                  Mark offline
                                </Button>
                              ) : null}
                              {row.status !== 'MAINTENANCE' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `dev-${row.id}`}
                                  onClick={() => void act(`/device-ops/devices/${row.id}/status`, `dev-${row.id}`, { status: 'MAINTENANCE' }, 'PATCH')}
                                >
                                  Maintenance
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

              <Can anyOf="deviceops:write:device">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Register device</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Device code" value={deviceForm.deviceCode} onChange={(e) => setDeviceForm({ ...deviceForm, deviceCode: e.target.value })} />
                      <Input label="Device name" value={deviceForm.deviceName} onChange={(e) => setDeviceForm({ ...deviceForm, deviceName: e.target.value })} />
                      <Select label="Device type" value={deviceForm.deviceType} onChange={(e) => setDeviceForm({ ...deviceForm, deviceType: e.target.value })}>
                        {DEVICE_TYPES.map((d) => (
                          <option key={d} value={d}>
                            {d}
                          </option>
                        ))}
                      </Select>
                      <Input label="Device location" value={deviceForm.location} onChange={(e) => setDeviceForm({ ...deviceForm, location: e.target.value })} />
                      <Select label="Device status" value={deviceForm.status} onChange={(e) => setDeviceForm({ ...deviceForm, status: e.target.value })}>
                        {DEVICE_STATUSES.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'device' || !deviceForm.deviceCode.trim() || !deviceForm.deviceName.trim()}
                        onClick={() => void createDevice()}
                      >
                        Register device
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="telemetry">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Device</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Metric</TableHead>
                      <TableHead>Value</TableHead>
                      <TableHead>Unit</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Recorded at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {telemetry.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No telemetry recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {telemetry.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.deviceId ? row.deviceId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.metricName}</TableCell>
                        <TableCell>{row.metricValue}</TableCell>
                        <TableCell>{row.unit ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.recordedAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="deviceops:write:device">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record telemetry</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Telemetry device ID" value={telemetryForm.deviceId} onChange={(e) => setTelemetryForm({ ...telemetryForm, deviceId: e.target.value })} />
                      <Input label="Telemetry patient ID" value={telemetryForm.patientId} onChange={(e) => setTelemetryForm({ ...telemetryForm, patientId: e.target.value })} />
                      <Input label="Metric name" value={telemetryForm.metricName} onChange={(e) => setTelemetryForm({ ...telemetryForm, metricName: e.target.value })} />
                      <Input label="Metric value" value={telemetryForm.metricValue} onChange={(e) => setTelemetryForm({ ...telemetryForm, metricValue: e.target.value })} />
                      <Input label="Metric unit" value={telemetryForm.unit} onChange={(e) => setTelemetryForm({ ...telemetryForm, unit: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'telemetry' || !telemetryForm.metricName.trim() || !telemetryForm.metricValue.trim()}
                        onClick={() => void createTelemetry()}
                      >
                        Record telemetry
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="alarms">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Alarm code</TableHead>
                      <TableHead>Device</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Severity</TableHead>
                      <TableHead>Message</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Acknowledged</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {alarms.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No alarms recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {alarms.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.alarmCode}</TableCell>
                        <TableCell>{row.deviceId ? row.deviceId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.severity)}>{row.severity}</Badge>
                        </TableCell>
                        <TableCell>{row.message ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.acknowledgedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="deviceops:manage:alarm">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'ACTIVE' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `alm-${row.id}`}
                                  onClick={() => void act(`/device-ops/alarms/${row.id}/status`, `alm-${row.id}`, { status: 'ACKNOWLEDGED' }, 'PATCH')}
                                >
                                  Acknowledge
                                </Button>
                              ) : null}
                              {row.status !== 'CLEARED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `alm-${row.id}`}
                                  onClick={() => void act(`/device-ops/alarms/${row.id}/status`, `alm-${row.id}`, { status: 'CLEARED' }, 'PATCH')}
                                >
                                  Clear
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

              <Can anyOf="deviceops:manage:alarm">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Raise alarm</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Alarm device ID" value={alarmForm.deviceId} onChange={(e) => setAlarmForm({ ...alarmForm, deviceId: e.target.value })} />
                      <Input label="Alarm patient ID" value={alarmForm.patientId} onChange={(e) => setAlarmForm({ ...alarmForm, patientId: e.target.value })} />
                      <Input label="Alarm code" value={alarmForm.alarmCode} onChange={(e) => setAlarmForm({ ...alarmForm, alarmCode: e.target.value })} />
                      <Select label="Alarm severity" value={alarmForm.severity} onChange={(e) => setAlarmForm({ ...alarmForm, severity: e.target.value })}>
                        {ALARM_SEVERITIES.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <Input label="Alarm message" value={alarmForm.message} onChange={(e) => setAlarmForm({ ...alarmForm, message: e.target.value })} />
                    <div>
                      <Button disabled={busy === 'alarm' || !alarmForm.alarmCode.trim()} onClick={() => void createAlarm()}>
                        Raise alarm
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="commands">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Command type</TableHead>
                      <TableHead>Device</TableHead>
                      <TableHead>Payload</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Issued at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {commands.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No commands issued.</TableCell>
                      </TableRow>
                    ) : null}
                    {commands.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.commandType}</TableCell>
                        <TableCell>{row.deviceId ? row.deviceId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.payload ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.issuedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="deviceops:write:device">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'QUEUED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `cmd-${row.id}`}
                                  onClick={() => void act(`/device-ops/commands/${row.id}/status`, `cmd-${row.id}`, { status: 'SENT' }, 'PATCH')}
                                >
                                  Send
                                </Button>
                              ) : null}
                              {row.status === 'SENT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `cmd-${row.id}`}
                                  onClick={() => void act(`/device-ops/commands/${row.id}/status`, `cmd-${row.id}`, { status: 'ACKNOWLEDGED' }, 'PATCH')}
                                >
                                  Acknowledge
                                </Button>
                              ) : null}
                              {['QUEUED', 'SENT'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `cmd-${row.id}`}
                                  onClick={() => void act(`/device-ops/commands/${row.id}/status`, `cmd-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                >
                                  Fail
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

              <Can anyOf="deviceops:write:device">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Issue command</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Command device ID" value={commandForm.deviceId} onChange={(e) => setCommandForm({ ...commandForm, deviceId: e.target.value })} />
                      <Input label="Command type" value={commandForm.commandType} onChange={(e) => setCommandForm({ ...commandForm, commandType: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Command payload"
                      rows={2}
                      value={commandForm.payload}
                      onChange={(e) => setCommandForm({ ...commandForm, payload: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'command' || !commandForm.commandType.trim()} onClick={() => void createCommand()}>
                        Issue command
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="mappings">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Vendor code</TableHead>
                      <TableHead>Internal code</TableHead>
                      <TableHead>Device</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {mappings.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No vendor mappings configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {mappings.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.vendorCode}</TableCell>
                        <TableCell>{row.internalCode}</TableCell>
                        <TableCell>{row.deviceId ? row.deviceId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="deviceops:write:device">
                            {row.status === 'ACTIVE' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `map-${row.id}`}
                                onClick={() => void act(`/device-ops/mappings/${row.id}/status`, `map-${row.id}`, { status: 'INACTIVE' }, 'PATCH')}
                              >
                                Deactivate
                              </Button>
                            ) : (
                              <Button
                                size="sm"
                                disabled={busy === `map-${row.id}`}
                                onClick={() => void act(`/device-ops/mappings/${row.id}/status`, `map-${row.id}`, { status: 'ACTIVE' }, 'PATCH')}
                              >
                                Activate
                              </Button>
                            )}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="deviceops:write:device">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add mapping</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Mapping device ID" value={mappingForm.deviceId} onChange={(e) => setMappingForm({ ...mappingForm, deviceId: e.target.value })} />
                      <Input label="Vendor code" value={mappingForm.vendorCode} onChange={(e) => setMappingForm({ ...mappingForm, vendorCode: e.target.value })} />
                      <Input label="Internal code" value={mappingForm.internalCode} onChange={(e) => setMappingForm({ ...mappingForm, internalCode: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'mapping' || !mappingForm.vendorCode.trim() || !mappingForm.internalCode.trim()}
                        onClick={() => void createMapping()}
                      >
                        Add mapping
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="bedside">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Device</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Payload</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Recorded at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {bedside.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No bedside observations recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {bedside.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.deviceId ? row.deviceId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.observationType}</TableCell>
                        <TableCell>{row.payload ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.recordedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="deviceops:write:device">
                            {row.status === 'RECORDED' ? (
                              <Button
                                size="sm"
                                disabled={busy === `bed-${row.id}`}
                                onClick={() => void act(`/device-ops/bedside/${row.id}/status`, `bed-${row.id}`, { status: 'REVIEWED' }, 'PATCH')}
                              >
                                Mark reviewed
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="deviceops:write:device">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record bedside observation</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Bedside patient ID" value={bedsideForm.patientId} onChange={(e) => setBedsideForm({ ...bedsideForm, patientId: e.target.value })} />
                      <Input label="Bedside device ID" value={bedsideForm.deviceId} onChange={(e) => setBedsideForm({ ...bedsideForm, deviceId: e.target.value })} />
                      <Select label="Observation type" value={bedsideForm.observationType} onChange={(e) => setBedsideForm({ ...bedsideForm, observationType: e.target.value })}>
                        {OBSERVATION_TYPES.map((o) => (
                          <option key={o} value={o}>
                            {o}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <Textarea
                      aria-label="Observation payload"
                      rows={2}
                      value={bedsideForm.payload}
                      onChange={(e) => setBedsideForm({ ...bedsideForm, payload: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'bedside' || !bedsideForm.patientId.trim()} onClick={() => void createBedside()}>
                        Record observation
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="maintenance">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Type</TableHead>
                      <TableHead>Device</TableHead>
                      <TableHead>Due date</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Completed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {maintenance.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No maintenance scheduled.</TableCell>
                      </TableRow>
                    ) : null}
                    {maintenance.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.maintenanceType}</TableCell>
                        <TableCell>{row.deviceId ? row.deviceId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.dueDate ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.completedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="deviceops:write:device">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'COMPLETED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `mnt-${row.id}`}
                                  onClick={() => void act(`/device-ops/maintenance/${row.id}/status`, `mnt-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                >
                                  Complete
                                </Button>
                              ) : null}
                              {row.status === 'PENDING' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `mnt-${row.id}`}
                                  onClick={() => void act(`/device-ops/maintenance/${row.id}/status`, `mnt-${row.id}`, { status: 'OVERDUE' }, 'PATCH')}
                                >
                                  Mark overdue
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

              <Can anyOf="deviceops:write:device">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Schedule maintenance</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Maintenance device ID" value={maintenanceForm.deviceId} onChange={(e) => setMaintenanceForm({ ...maintenanceForm, deviceId: e.target.value })} />
                      <Select label="Maintenance type" value={maintenanceForm.maintenanceType} onChange={(e) => setMaintenanceForm({ ...maintenanceForm, maintenanceType: e.target.value })}>
                        {MAINTENANCE_TYPES.map((m) => (
                          <option key={m} value={m}>
                            {m}
                          </option>
                        ))}
                      </Select>
                      <Input label="Maintenance due date" value={maintenanceForm.dueDate} onChange={(e) => setMaintenanceForm({ ...maintenanceForm, dueDate: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'maintenance'} onClick={() => void createMaintenance()}>
                        Schedule maintenance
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
