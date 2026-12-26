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
  t,
} from '@squamed/ui';
import type { BadgeVariant } from '@squamed/ui';
import { Can } from '@/components/can';
import { humanizeLabel } from '@/lib/labels';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
type TabKey = 'assets' | 'work-orders' | 'housekeeping' | 'transport' | 'mortuary' | 'diets';

interface Summary {
  assetsDown: number;
  calibrationDue: number;
  openWorkOrders: number;
  housekeepingOpen: number;
  transportPending: number;
  mortuaryBodiesIn: number;
  dietOrdersPending: number;
}

interface Asset {
  id: string;
  assetCode: string;
  name: string;
  category: string;
  location: string | null;
  status: string;
  nextPmDate: string | null;
}

interface WorkOrder {
  id: string;
  assetName: string;
  issueType: string;
  priority: string;
  status: string;
  assignedTo: string | null;
}

interface HousekeepingTask {
  id: string;
  area: string;
  taskType: string;
  priority: string;
  status: string;
  completedAt: string | null;
}

interface TransportRow {
  id: string;
  requestType: string;
  fromLocation: string;
  toLocation: string;
  priority: string;
  status: string;
}

interface MortuaryRow {
  id: string;
  bodyTag: string;
  causeOfDeath: string | null;
  policeCase: boolean;
  mlcNumber: string | null;
  status: string;
}

interface DietOrder {
  id: string;
  patientId: string;
  dietType: string;
  allergies: string | null;
  status: string;
}

const TABS: { key: TabKey; label: string }[] = [
  { key: 'assets', label: 'Biomedical assets' },
  { key: 'work-orders', label: 'Work orders' },
  { key: 'housekeeping', label: 'Housekeeping' },
  { key: 'transport', label: 'Transport' },
  { key: 'mortuary', label: 'Mortuary' },
  { key: 'diets', label: 'Kitchen diets' },
];

const ASSET_WRITE = 'supportops:write:asset';
const SUPPORT_WRITE = 'supportops:manage:support';

function statusTone(status: string): BadgeVariant {
  const s = status.toUpperCase();
  if (['ACTIVE', 'RESOLVED', 'CLOSED', 'COMPLETED', 'RELEASED', 'DELIVERED'].includes(s)) return 'success';
  if (['DOWN', 'CRITICAL', 'CANCELLED'].includes(s)) return 'critical';
  if (['CALIBRATION_DUE', 'UNDER_REPAIR', 'HIGH', 'STAT', 'URGENT', 'OPEN', 'REQUESTED'].includes(s)) return 'warning';
  return 'neutral';
}

export function SupportOpsWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState<TabKey>('assets');
  const [summary, setSummary] = useState<Summary | null>(null);
  const [assets, setAssets] = useState<Asset[]>([]);
  const [workOrders, setWorkOrders] = useState<WorkOrder[]>([]);
  const [housekeeping, setHousekeeping] = useState<HousekeepingTask[]>([]);
  const [transport, setTransport] = useState<TransportRow[]>([]);
  const [mortuary, setMortuary] = useState<MortuaryRow[]>([]);
  const [diets, setDiets] = useState<DietOrder[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const [summaryView, assetList, orderList, hkList, transportList, mortuaryList, dietList] = await Promise.all([
        apiFetch<Summary>('/support-ops/summary').catch(() => null),
        apiFetch<Asset[]>('/support-ops/assets').catch(() => [] as Asset[]),
        apiFetch<WorkOrder[]>('/support-ops/work-orders').catch(() => [] as WorkOrder[]),
        apiFetch<HousekeepingTask[]>('/support-ops/housekeeping').catch(() => [] as HousekeepingTask[]),
        apiFetch<TransportRow[]>('/support-ops/transport').catch(() => [] as TransportRow[]),
        apiFetch<MortuaryRow[]>('/support-ops/mortuary').catch(() => [] as MortuaryRow[]),
        apiFetch<DietOrder[]>('/support-ops/diet-orders').catch(() => [] as DietOrder[]),
      ]);
      setSummary(summaryView ?? null);
      setAssets(assetList ?? []);
      setWorkOrders(orderList ?? []);
      setHousekeeping(hkList ?? []);
      setTransport(transportList ?? []);
      setMortuary(mortuaryList ?? []);
      setDiets(dietList ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load support operations');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['supportops'], load);

  async function send(method: 'POST' | 'PATCH', path: string, body: unknown, done: string, key = path): Promise<boolean> {
    setBusy(key);
    setError(null);
    try {
      await apiFetch(path, { method, body: JSON.stringify(body) });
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

  // --- forms ---
  const [assetForm, setAssetForm] = useState({ assetCode: '', name: '', category: 'OTHER', location: '' });
  const [orderForm, setOrderForm] = useState({ assetName: '', issueType: 'BREAKDOWN', priority: 'MEDIUM' });
  const [hkForm, setHkForm] = useState({ area: '', taskType: 'CLEANING', priority: 'MEDIUM' });
  const [transportForm, setTransportForm] = useState({ requestType: 'PATIENT', fromLocation: '', toLocation: '', priority: 'ROUTINE' });
  const [mortuaryForm, setMortuaryForm] = useState({ bodyTag: '', causeOfDeath: '', mlcNumber: '' });
  const [dietForm, setDietForm] = useState({ patientId: '', dietType: 'NORMAL', allergies: '' });

  async function createAsset() {
    const ok = await send(
      'POST',
      '/support-ops/assets',
      {
        assetCode: assetForm.assetCode,
        name: assetForm.name,
        category: assetForm.category,
        location: assetForm.location || undefined,
      },
      'Asset added',
      'asset-new',
    );
    if (ok) setAssetForm({ assetCode: '', name: '', category: 'OTHER', location: '' });
  }

  async function createOrder() {
    const ok = await send(
      'POST',
      '/support-ops/work-orders',
      { assetName: orderForm.assetName, issueType: orderForm.issueType, priority: orderForm.priority },
      'Work order created',
      'order-new',
    );
    if (ok) setOrderForm({ ...orderForm, assetName: '' });
  }

  async function createHousekeeping() {
    const ok = await send(
      'POST',
      '/support-ops/housekeeping',
      { area: hkForm.area, taskType: hkForm.taskType, priority: hkForm.priority },
      'Housekeeping task added',
      'hk-new',
    );
    if (ok) setHkForm({ ...hkForm, area: '' });
  }

  async function createTransport() {
    const ok = await send(
      'POST',
      '/support-ops/transport',
      {
        requestType: transportForm.requestType,
        fromLocation: transportForm.fromLocation,
        toLocation: transportForm.toLocation,
        priority: transportForm.priority,
      },
      'Transport requested',
      'transport-new',
    );
    if (ok) setTransportForm({ ...transportForm, fromLocation: '', toLocation: '' });
  }

  async function createMortuary() {
    const ok = await send(
      'POST',
      '/support-ops/mortuary',
      {
        bodyTag: mortuaryForm.bodyTag,
        causeOfDeath: mortuaryForm.causeOfDeath || undefined,
        mlcNumber: mortuaryForm.mlcNumber || undefined,
      },
      'Mortuary record created',
      'mortuary-new',
    );
    if (ok) setMortuaryForm({ bodyTag: '', causeOfDeath: '', mlcNumber: '' });
  }

  async function createDiet() {
    const ok = await send(
      'POST',
      '/support-ops/diet-orders',
      { patientId: dietForm.patientId, dietType: dietForm.dietType, allergies: dietForm.allergies || undefined },
      'Diet order placed',
      'diet-new',
    );
    if (ok) setDietForm({ ...dietForm, patientId: '', allergies: '' });
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Biomedical & Support Services')}
        description={t('Biomedical assets, work orders, housekeeping, transport, mortuary and kitchen diet orders.')}
        actions={
          <Button variant="outline" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 12 }}>
          {[
            ['Assets down', summary?.assetsDown],
            ['Calibration due', summary?.calibrationDue],
            ['Open work orders', summary?.openWorkOrders],
            ['Housekeeping open', summary?.housekeepingOpen],
            ['Transport pending', summary?.transportPending],
            ['Mortuary bodies in', summary?.mortuaryBodiesIn],
            ['Diet orders pending', summary?.dietOrdersPending],
          ].map(([label, value]) => (
            <ContentPanel key={String(label)}>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t(String(label))}</div>
              <div style={{ fontSize: 22, fontWeight: 700 }}>{value ?? 0}</div>
            </ContentPanel>
          ))}
        </div>

        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
          {TABS.map((entry) => (
            <Button key={entry.key} size="sm" variant={tab === entry.key ? 'primary' : 'outline'} onClick={() => setTab(entry.key)}>
              {t(entry.label)}
            </Button>
          ))}
        </div>

        {tab === 'assets' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Add biomedical asset')}</h2>
              <Can anyOf={ASSET_WRITE}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Asset code')} value={assetForm.assetCode} onChange={(e) => setAssetForm({ ...assetForm, assetCode: e.target.value })} />
                  <Input label={t('Asset name')} value={assetForm.name} onChange={(e) => setAssetForm({ ...assetForm, name: e.target.value })} />
                  <div style={{ width: 150 }}>
                    <Select label={t('Category')} value={assetForm.category} onChange={(e) => setAssetForm({ ...assetForm, category: e.target.value })}>
                      {['IMAGING', 'ICU', 'LAB', 'SURGICAL', 'OTHER'].map((v) => (
                        <option key={v} value={v}>
                          {humanizeLabel(v)}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <Input label={t('Location')} value={assetForm.location} onChange={(e) => setAssetForm({ ...assetForm, location: e.target.value })} />
                  <Button loading={busy === 'asset-new'} disabled={!assetForm.assetCode.trim() || !assetForm.name.trim()} onClick={() => void createAsset()}>
                    {t('Add asset')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Biomedical assets')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Code')}</TableHead>
                    <TableHead>{t('Name')}</TableHead>
                    <TableHead>{t('Category')}</TableHead>
                    <TableHead>{t('Location')}</TableHead>
                    <TableHead>{t('Next PM')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {assets.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={7}>{t('No biomedical assets.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {assets.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.assetCode}</TableCell>
                      <TableCell>{row.name}</TableCell>
                      <TableCell>{humanizeLabel(row.category)}</TableCell>
                      <TableCell>{row.location ?? '—'}</TableCell>
                      <TableCell>{row.nextPmDate ?? '—'}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{humanizeLabel(row.status)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf={ASSET_WRITE}>
                          <div style={{ display: 'flex', gap: 6 }}>
                            {row.status !== 'DOWN' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === row.id}
                                onClick={() => void send('PATCH', `/support-ops/assets/${row.id}/status`, { status: 'DOWN' }, 'Asset marked down', row.id)}
                              >
                                {t('Mark down')}
                              </Button>
                            ) : null}
                            {row.status !== 'ACTIVE' ? (
                              <Button
                                size="sm"
                                variant="ghost"
                                disabled={busy === row.id}
                                onClick={() => void send('PATCH', `/support-ops/assets/${row.id}/status`, { status: 'ACTIVE' }, 'Asset active', row.id)}
                              >
                                {t('Mark active')}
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
          </>
        ) : null}

        {tab === 'work-orders' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Create work order')}</h2>
              <Can anyOf={ASSET_WRITE}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Asset name')} value={orderForm.assetName} onChange={(e) => setOrderForm({ ...orderForm, assetName: e.target.value })} />
                  <div style={{ width: 160 }}>
                    <Select label={t('Issue type')} value={orderForm.issueType} onChange={(e) => setOrderForm({ ...orderForm, issueType: e.target.value })}>
                      {['PM', 'CALIBRATION', 'BREAKDOWN', 'INSPECTION'].map((v) => (
                        <option key={v} value={v}>
                          {humanizeLabel(v)}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 140 }}>
                    <Select label={t('Priority')} value={orderForm.priority} onChange={(e) => setOrderForm({ ...orderForm, priority: e.target.value })}>
                      {['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'].map((v) => (
                        <option key={v} value={v}>
                          {humanizeLabel(v)}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <Button loading={busy === 'order-new'} disabled={!orderForm.assetName.trim()} onClick={() => void createOrder()}>
                    {t('Create work order')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Work orders')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Asset')}</TableHead>
                    <TableHead>{t('Issue')}</TableHead>
                    <TableHead>{t('Priority')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {workOrders.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={5}>{t('No work orders.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {workOrders.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.assetName}</TableCell>
                      <TableCell>{humanizeLabel(row.issueType)}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.priority)}>{humanizeLabel(row.priority)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{humanizeLabel(row.status)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf={ASSET_WRITE}>
                          <div style={{ display: 'flex', gap: 6 }}>
                            {['OPEN', 'ASSIGNED'].includes(row.status) ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === row.id}
                                onClick={() => void send('PATCH', `/support-ops/work-orders/${row.id}/status`, { status: 'IN_PROGRESS' }, 'Work order started', row.id)}
                              >
                                {t('Start')}
                              </Button>
                            ) : null}
                            {!['RESOLVED', 'CLOSED'].includes(row.status) ? (
                              <Button
                                size="sm"
                                disabled={busy === row.id}
                                onClick={() => void send('PATCH', `/support-ops/work-orders/${row.id}/status`, { status: 'RESOLVED' }, 'Work order resolved', row.id)}
                              >
                                {t('Resolve')}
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
          </>
        ) : null}

        {tab === 'housekeeping' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Add housekeeping task')}</h2>
              <Can anyOf={SUPPORT_WRITE}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Area')} value={hkForm.area} onChange={(e) => setHkForm({ ...hkForm, area: e.target.value })} />
                  <div style={{ width: 170 }}>
                    <Select label={t('Task type')} value={hkForm.taskType} onChange={(e) => setHkForm({ ...hkForm, taskType: e.target.value })}>
                      {['CLEANING', 'DISINFECTION', 'WASTE', 'LINEN', 'OTHER'].map((v) => (
                        <option key={v} value={v}>
                          {humanizeLabel(v)}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 140 }}>
                    <Select label={t('Priority')} value={hkForm.priority} onChange={(e) => setHkForm({ ...hkForm, priority: e.target.value })}>
                      {['LOW', 'MEDIUM', 'HIGH'].map((v) => (
                        <option key={v} value={v}>
                          {humanizeLabel(v)}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <Button loading={busy === 'hk-new'} disabled={!hkForm.area.trim()} onClick={() => void createHousekeeping()}>
                    {t('Add task')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Housekeeping')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Area')}</TableHead>
                    <TableHead>{t('Task')}</TableHead>
                    <TableHead>{t('Priority')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {housekeeping.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={5}>{t('No housekeeping tasks.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {housekeeping.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.area}</TableCell>
                      <TableCell>{humanizeLabel(row.taskType)}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.priority)}>{humanizeLabel(row.priority)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{humanizeLabel(row.status)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf={SUPPORT_WRITE}>
                          <div style={{ display: 'flex', gap: 6 }}>
                            {row.status === 'OPEN' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === row.id}
                                onClick={() => void send('PATCH', `/support-ops/housekeeping/${row.id}/status`, { status: 'IN_PROGRESS' }, 'Task started', row.id)}
                              >
                                {t('Start')}
                              </Button>
                            ) : null}
                            {row.status !== 'COMPLETED' ? (
                              <Button
                                size="sm"
                                disabled={busy === row.id}
                                onClick={() => void send('PATCH', `/support-ops/housekeeping/${row.id}/status`, { status: 'COMPLETED' }, 'Task completed', row.id)}
                              >
                                {t('Complete')}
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
          </>
        ) : null}

        {tab === 'transport' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Request transport')}</h2>
              <Can anyOf={SUPPORT_WRITE}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <div style={{ width: 150 }}>
                    <Select label={t('Request type')} value={transportForm.requestType} onChange={(e) => setTransportForm({ ...transportForm, requestType: e.target.value })}>
                      {['PATIENT', 'SPECIMEN', 'EQUIPMENT', 'DOCUMENT', 'MORTUARY'].map((v) => (
                        <option key={v} value={v}>
                          {humanizeLabel(v)}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <Input label={t('From')} value={transportForm.fromLocation} onChange={(e) => setTransportForm({ ...transportForm, fromLocation: e.target.value })} />
                  <Input label={t('To')} value={transportForm.toLocation} onChange={(e) => setTransportForm({ ...transportForm, toLocation: e.target.value })} />
                  <div style={{ width: 140 }}>
                    <Select label={t('Priority')} value={transportForm.priority} onChange={(e) => setTransportForm({ ...transportForm, priority: e.target.value })}>
                      {['ROUTINE', 'URGENT', 'STAT'].map((v) => (
                        <option key={v} value={v}>
                          {humanizeLabel(v)}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <Button
                    loading={busy === 'transport-new'}
                    disabled={!transportForm.fromLocation.trim() || !transportForm.toLocation.trim()}
                    onClick={() => void createTransport()}
                  >
                    {t('Request transport')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Transport')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Type')}</TableHead>
                    <TableHead>{t('From')}</TableHead>
                    <TableHead>{t('To')}</TableHead>
                    <TableHead>{t('Priority')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {transport.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={6}>{t('No transport requests.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {transport.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{humanizeLabel(row.requestType)}</TableCell>
                      <TableCell>{row.fromLocation}</TableCell>
                      <TableCell>{row.toLocation}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.priority)}>{humanizeLabel(row.priority)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{humanizeLabel(row.status)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf={SUPPORT_WRITE}>
                          <div style={{ display: 'flex', gap: 6 }}>
                            {['REQUESTED', 'ASSIGNED'].includes(row.status) ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === row.id}
                                onClick={() => void send('PATCH', `/support-ops/transport/${row.id}/status`, { status: 'IN_TRANSIT' }, 'Transport in transit', row.id)}
                              >
                                {t('Start transit')}
                              </Button>
                            ) : null}
                            {['REQUESTED', 'ASSIGNED', 'IN_TRANSIT'].includes(row.status) ? (
                              <Button
                                size="sm"
                                disabled={busy === row.id}
                                onClick={() => void send('PATCH', `/support-ops/transport/${row.id}/status`, { status: 'COMPLETED' }, 'Transport completed', row.id)}
                              >
                                {t('Complete')}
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
          </>
        ) : null}

        {tab === 'mortuary' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Record mortuary intake')}</h2>
              <Can anyOf={SUPPORT_WRITE}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Body tag')} value={mortuaryForm.bodyTag} onChange={(e) => setMortuaryForm({ ...mortuaryForm, bodyTag: e.target.value })} />
                  <Input label={t('Cause of death')} value={mortuaryForm.causeOfDeath} onChange={(e) => setMortuaryForm({ ...mortuaryForm, causeOfDeath: e.target.value })} />
                  <Input label={t('MLC number')} value={mortuaryForm.mlcNumber} onChange={(e) => setMortuaryForm({ ...mortuaryForm, mlcNumber: e.target.value })} />
                  <Button loading={busy === 'mortuary-new'} disabled={!mortuaryForm.bodyTag.trim()} onClick={() => void createMortuary()}>
                    {t('Record body')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Mortuary')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Body tag')}</TableHead>
                    <TableHead>{t('Cause of death')}</TableHead>
                    <TableHead>{t('MLC')}</TableHead>
                    <TableHead>{t('Police case')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {mortuary.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={6}>{t('No mortuary records.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {mortuary.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.bodyTag}</TableCell>
                      <TableCell>{row.causeOfDeath ?? '—'}</TableCell>
                      <TableCell>{row.mlcNumber ?? '—'}</TableCell>
                      <TableCell>{row.policeCase ? t('Yes') : t('No')}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{humanizeLabel(row.status)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf={SUPPORT_WRITE}>
                          {row.status === 'IN_MORTUARY' ? (
                            <Button
                              size="sm"
                              disabled={busy === row.id}
                              onClick={() => void send('PATCH', `/support-ops/mortuary/${row.id}/status`, { status: 'RELEASED' }, 'Body released', row.id)}
                            >
                              {t('Release')}
                            </Button>
                          ) : null}
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
          </>
        ) : null}

        {tab === 'diets' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Order diet')}</h2>
              <Can anyOf={SUPPORT_WRITE}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={dietForm.patientId} onChange={(e) => setDietForm({ ...dietForm, patientId: e.target.value })} />
                  <div style={{ width: 160 }}>
                    <Select label={t('Diet type')} value={dietForm.dietType} onChange={(e) => setDietForm({ ...dietForm, dietType: e.target.value })}>
                      {['NORMAL', 'DIABETIC', 'RENAL', 'LOW_SALT', 'LIQUID', 'NPO', 'OTHER'].map((v) => (
                        <option key={v} value={v}>
                          {humanizeLabel(v)}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <Input label={t('Allergies')} value={dietForm.allergies} onChange={(e) => setDietForm({ ...dietForm, allergies: e.target.value })} />
                  <Button loading={busy === 'diet-new'} disabled={!dietForm.patientId.trim()} onClick={() => void createDiet()}>
                    {t('Order diet')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Kitchen diet orders')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Diet')}</TableHead>
                    <TableHead>{t('Allergies')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {diets.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={5}>{t('No diet orders.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {diets.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                      <TableCell>{humanizeLabel(row.dietType)}</TableCell>
                      <TableCell>{row.allergies ?? '—'}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{humanizeLabel(row.status)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf={SUPPORT_WRITE}>
                          <div style={{ display: 'flex', gap: 6 }}>
                            {row.status === 'ORDERED' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === row.id}
                                onClick={() => void send('PATCH', `/support-ops/diet-orders/${row.id}/status`, { status: 'PREPARING' }, 'Diet order preparing', row.id)}
                              >
                                {t('Prepare')}
                              </Button>
                            ) : null}
                            {['ORDERED', 'PREPARING'].includes(row.status) ? (
                              <Button
                                size="sm"
                                disabled={busy === row.id}
                                onClick={() => void send('PATCH', `/support-ops/diet-orders/${row.id}/status`, { status: 'DELIVERED' }, 'Diet order delivered', row.id)}
                              >
                                {t('Deliver')}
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
          </>
        ) : null}
      </Stack>
    </div>
  );
}
