'use client';

import { useCallback, useEffect, useState } from 'react';
import {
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
import { EdBoard, type EdBoardEntryView } from '@/components/ux/ed-board';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { EntityField, PatientContextBanner, PatientField, StatusBadge, type StatusVariant } from '../frontdesk/journey-ui';

const TRIAGE_COLORS = ['RED', 'YELLOW', 'GREEN', 'BLACK'];
const ORDER_TYPES = ['LAB', 'RADIOLOGY', 'DRUG', 'PROCEDURE'];
const DISPOSITIONS = ['ADMIT', 'DISCHARGE', 'TRANSFER', 'LAMA', 'DEATH', 'MLC'];
const CRASH_CART_STATUSES = ['OK', 'LOW', 'EXPIRED'];

interface BoardEntry extends EdBoardEntryView {
  dispositionAt: string | null;
}

interface Assessment {
  id: string;
  entryId: string | null;
  patientId: string | null;
  chiefComplaint: string | null;
  vitalsJson: string | null;
  esiLevel: number | null;
  status: string;
  assessedBy: string | null;
  assessedAt: string | null;
}

interface Order {
  id: string;
  entryId: string | null;
  orderType: string;
  itemName: string;
  status: string;
  orderedAt: string | null;
}

interface Disposition {
  id: string;
  entryId: string | null;
  patientId: string | null;
  disposition: string;
  destination: string | null;
  status: string;
  decidedBy: string | null;
  decidedAt: string | null;
}

interface CrashCartItem {
  id: string;
  cartCode: string;
  itemName: string;
  quantity: number;
  status: string;
  checkedAt: string | null;
}

interface MlcDetail {
  id: string;
  entryId: string | null;
  mlcNo: string;
  policeStation: string | null;
  firNo: string | null;
  status: string;
  reportedAt: string | null;
}

interface EmsHandover {
  id: string;
  entryId: string | null;
  ambulanceCode: string | null;
  prearrivalNotes: string | null;
  status: string;
  handoverAt: string | null;
}

interface Summary {
  boardTotal: number;
  waiting: number;
  inTreatment: number;
  observation: number;
  redAlerts: number;
  recordedAssessments: number;
  pendingOrders: number;
  plannedDispositions: number;
  crashCartAlerts: number;
  openMlc: number;
  emsPending: number;
}

const emptyBoardForm = {
  patientName: '',
  patientId: '',
  triageColor: 'YELLOW',
  cubicleOrBed: '',
  doctorId: '',
  nurseId: '',
};
const emptyAssessmentForm = {
  entryId: '',
  patientId: '',
  chiefComplaint: '',
  vitalsJson: '',
  esiLevel: '3',
  assessedBy: '',
};
const emptyOrderForm = { entryId: '', orderType: 'LAB', itemName: '' };
const emptyDispositionForm = {
  entryId: '',
  patientId: '',
  disposition: 'ADMIT',
  destination: '',
  decidedBy: '',
};
const emptyCrashCartForm = { cartCode: '', itemName: '', quantity: '0', status: 'OK' };
const emptyMlcForm = { entryId: '', mlcNo: '', policeStation: '', firNo: '' };
const emptyEmsForm = { entryId: '', ambulanceCode: '', prearrivalNotes: '' };

function statusTone(status: string): StatusVariant {
  const upper = status.toUpperCase();
  if (['DISPOSITIONED', 'REVIEWED', 'COMPLETED', 'OK', 'CLOSED', 'ACCEPTED'].includes(upper)) return 'success';
  if (['CANCELLED', 'EXPIRED', 'BLACK'].includes(upper)) return 'critical';
  if (['WAITING', 'OBSERVATION', 'PLANNED', 'LOW', 'REGISTERED', 'RECEIVED', 'RED'].includes(upper)) return 'warning';
  if (['TRIAGED', 'IN_TREATMENT', 'ORDERED', 'REPORTED', 'YELLOW'].includes(upper)) return 'information';
  return 'neutral';
}

function shortId(value: string | null | undefined): string {
  return value ? value.slice(0, 8) : '-';
}

export function EdFlowWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('board');
  const [board, setBoard] = useState<BoardEntry[]>([]);
  const [assessments, setAssessments] = useState<Assessment[]>([]);
  const [orders, setOrders] = useState<Order[]>([]);
  const [dispositions, setDispositions] = useState<Disposition[]>([]);
  const [crashCart, setCrashCart] = useState<CrashCartItem[]>([]);
  const [mlc, setMlc] = useState<MlcDetail[]>([]);
  const [emsHandovers, setEmsHandovers] = useState<EmsHandover[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [boardForm, setBoardForm] = useState(emptyBoardForm);
  const [assessmentForm, setAssessmentForm] = useState(emptyAssessmentForm);
  const [orderForm, setOrderForm] = useState(emptyOrderForm);
  const [dispositionForm, setDispositionForm] = useState(emptyDispositionForm);
  const [crashCartForm, setCrashCartForm] = useState(emptyCrashCartForm);
  const [mlcForm, setMlcForm] = useState(emptyMlcForm);
  const [emsForm, setEmsForm] = useState(emptyEmsForm);

  const load = useCallback(async () => {
    try {
      const [bd, as, or, di, cc, ml, em, sum] = await Promise.all([
        apiFetch<BoardEntry[]>('/ed-flow/board').catch(() => [] as BoardEntry[]),
        apiFetch<Assessment[]>('/ed-flow/assessments').catch(() => [] as Assessment[]),
        apiFetch<Order[]>('/ed-flow/orders').catch(() => [] as Order[]),
        apiFetch<Disposition[]>('/ed-flow/dispositions').catch(() => [] as Disposition[]),
        apiFetch<CrashCartItem[]>('/ed-flow/crash-cart').catch(() => [] as CrashCartItem[]),
        apiFetch<MlcDetail[]>('/ed-flow/mlc').catch(() => [] as MlcDetail[]),
        apiFetch<EmsHandover[]>('/ed-flow/ems-handovers').catch(() => [] as EmsHandover[]),
        apiFetch<Summary>('/ed-flow/summary').catch(() => null),
      ]);
      setBoard(Array.isArray(bd) ? bd : []);
      setAssessments(Array.isArray(as) ? as : []);
      setOrders(Array.isArray(or) ? or : []);
      setDispositions(Array.isArray(di) ? di : []);
      setCrashCart(Array.isArray(cc) ? cc : []);
      setMlc(Array.isArray(ml) ? ml : []);
      setEmsHandovers(Array.isArray(em) ? em : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load ED flow workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['edflow'], load);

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

  async function createBoardEntry() {
    const ok = await act('/ed-flow/board', 'board', {
      patientName: boardForm.patientName.trim() || null,
      patientId: boardForm.patientId.trim() || null,
      triageColor: boardForm.triageColor,
      cubicleOrBed: boardForm.cubicleOrBed.trim() || null,
      doctorId: boardForm.doctorId.trim() || null,
      nurseId: boardForm.nurseId.trim() || null,
    });
    if (ok) {
      setBoardForm(emptyBoardForm);
      setNotice('Patient added to ED board.');
    }
  }

  async function createAssessment() {
    const ok = await act('/ed-flow/assessments', 'assessment', {
      entryId: assessmentForm.entryId.trim() || null,
      patientId: assessmentForm.patientId.trim() || null,
      chiefComplaint: assessmentForm.chiefComplaint.trim() || null,
      vitalsJson: assessmentForm.vitalsJson.trim() || null,
      esiLevel: assessmentForm.esiLevel.trim() ? Number(assessmentForm.esiLevel) : null,
      assessedBy: assessmentForm.assessedBy.trim() || null,
    });
    if (ok) {
      setAssessmentForm(emptyAssessmentForm);
      setNotice('Assessment recorded.');
    }
  }

  async function createOrder() {
    const ok = await act('/ed-flow/orders', 'order', {
      entryId: orderForm.entryId.trim() || null,
      orderType: orderForm.orderType,
      itemName: orderForm.itemName.trim(),
    });
    if (ok) {
      setOrderForm(emptyOrderForm);
      setNotice('Order placed.');
    }
  }

  async function createDisposition() {
    const ok = await act('/ed-flow/dispositions', 'disposition', {
      entryId: dispositionForm.entryId.trim() || null,
      patientId: dispositionForm.patientId.trim() || null,
      disposition: dispositionForm.disposition,
      destination: dispositionForm.destination.trim() || null,
      decidedBy: dispositionForm.decidedBy.trim() || null,
    });
    if (ok) {
      setDispositionForm(emptyDispositionForm);
      setNotice('Disposition planned.');
    }
  }

  async function createCrashCartItem() {
    const ok = await act('/ed-flow/crash-cart', 'crash-cart', {
      cartCode: crashCartForm.cartCode.trim(),
      itemName: crashCartForm.itemName.trim(),
      quantity: Number(crashCartForm.quantity || '0'),
      status: crashCartForm.status,
    });
    if (ok) {
      setCrashCartForm(emptyCrashCartForm);
      setNotice('Crash cart item recorded.');
    }
  }

  async function createMlc() {
    const ok = await act('/ed-flow/mlc', 'mlc', {
      entryId: mlcForm.entryId.trim() || null,
      mlcNo: mlcForm.mlcNo.trim(),
      policeStation: mlcForm.policeStation.trim() || null,
      firNo: mlcForm.firNo.trim() || null,
    });
    if (ok) {
      setMlcForm(emptyMlcForm);
      setNotice('MLC registered.');
    }
  }

  async function createEmsHandover() {
    const ok = await act('/ed-flow/ems-handovers', 'ems', {
      entryId: emsForm.entryId.trim() || null,
      ambulanceCode: emsForm.ambulanceCode.trim() || null,
      prearrivalNotes: emsForm.prearrivalNotes.trim() || null,
    });
    if (ok) {
      setEmsForm(emptyEmsForm);
      setNotice('EMS handover recorded.');
    }
  }

  async function assignEntry(entry: BoardEntry, doctorId: string, nurseId: string) {
    const ok = await act(
      `/ed-flow/board/${entry.id}/status`,
      entry.id,
      {
        status: entry.status,
        doctorId: doctorId || null,
        nurseId: nurseId || null,
      },
      'PATCH',
    );
    if (ok) setNotice('Assignment updated.');
  }

  async function quickDisposition(entry: BoardEntry, disposition: string) {
    setBusy(entry.id);
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/ed-flow/dispositions', {
        method: 'POST',
        body: JSON.stringify({
          entryId: entry.id,
          patientId: entry.patientId ?? null,
          disposition,
        }),
      });
      await apiFetch(`/ed-flow/board/${entry.id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status: 'DISPOSITIONED' }),
      });
      await load();
      setNotice(`${disposition} planned.`);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed');
    } finally {
      setBusy(null);
    }
  }

  const cards = summary
    ? [
        { label: 'Active board', value: String(summary.boardTotal ?? 0) },
        { label: 'Waiting', value: String(summary.waiting ?? 0) },
        { label: 'In treatment', value: String(summary.inTreatment ?? 0) },
        { label: 'Observation', value: String(summary.observation ?? 0) },
        { label: 'Red alerts', value: String(summary.redAlerts ?? 0) },
        { label: 'Recorded assessments', value: String(summary.recordedAssessments ?? 0) },
        { label: 'Pending orders', value: String(summary.pendingOrders ?? 0) },
        { label: 'Planned dispositions', value: String(summary.plannedDispositions ?? 0) },
        { label: 'Crash cart alerts', value: String(summary.crashCartAlerts ?? 0) },
        { label: 'Open MLC', value: String(summary.openMlc ?? 0) },
        { label: 'EMS pending', value: String(summary.emsPending ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('ED Flow Board')}
        description="Single emergency board: triage -> bed -> orders -> disposition, plus crash cart, MLC and EMS handover."
        actions={
          <Button variant="outline" size="sm" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <PatientContextBanner />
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
            <TabsTrigger value="board">Board</TabsTrigger>
            <TabsTrigger value="assessments">Assessments</TabsTrigger>
            <TabsTrigger value="orders">Orders</TabsTrigger>
            <TabsTrigger value="dispositions">Dispositions</TabsTrigger>
            <TabsTrigger value="crash-cart">Crash cart</TabsTrigger>
            <TabsTrigger value="mlc">MLC</TabsTrigger>
            <TabsTrigger value="ems-handovers">EMS handover</TabsTrigger>
          </TabsList>

          <TabsContent value="board">
            <Stack gap={16}>
              <ContentPanel>
                <EdBoard
                  entries={board}
                  busyId={busy}
                  apiFetch={apiFetch}
                  onAssign={(entry, doctorId, nurseId) => void assignEntry(entry as BoardEntry, doctorId, nurseId)}
                  onDisposition={(entry, disposition) => void quickDisposition(entry as BoardEntry, disposition)}
                />
              </ContentPanel>

              <Can anyOf="edflow:write:ed">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add patient to board</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="Board patient name"
                        value={boardForm.patientName}
                        onChange={(e) => setBoardForm({ ...boardForm, patientName: e.target.value })}
                      />
                      <PatientField
                        apiFetch={apiFetch}
                        label="Board patient"
                        value={boardForm.patientId}
                        onChange={(patientId) => setBoardForm((f) => ({ ...f, patientId }))}
                        onSelect={(option) => {
                          if (option) setBoardForm((f) => ({ ...f, patientName: f.patientName || option.label }));
                        }}
                      />
                      <Select
                        label="Triage color"
                        value={boardForm.triageColor}
                        onChange={(e) => setBoardForm({ ...boardForm, triageColor: e.target.value })}
                      >
                        {TRIAGE_COLORS.map((color) => (
                          <option key={color} value={color}>
                            {color}
                          </option>
                        ))}
                      </Select>
                      <Input
                        label="Cubicle or bed"
                        value={boardForm.cubicleOrBed}
                        onChange={(e) => setBoardForm({ ...boardForm, cubicleOrBed: e.target.value })}
                      />
                      <EntityField
                        apiFetch={apiFetch}
                        kind="doctors"
                        label="Board doctor"
                        value={boardForm.doctorId}
                        onChange={(doctorId) => setBoardForm((f) => ({ ...f, doctorId }))}
                      />
                      <EntityField
                        apiFetch={apiFetch}
                        kind="staff"
                        label="Board nurse"
                        value={boardForm.nurseId}
                        onChange={(nurseId) => setBoardForm((f) => ({ ...f, nurseId }))}
                      />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'board' || (!boardForm.patientName.trim() && !boardForm.patientId.trim())}
                        onClick={() => void createBoardEntry()}
                      >
                        Add to board
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="assessments">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Entry</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Chief complaint</TableHead>
                      <TableHead>ESI</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Assessed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {assessments.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No assessments recorded yet — record the first assessment below.</TableCell>
                      </TableRow>
                    ) : null}
                    {assessments.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.entryId)}</TableCell>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{row.chiefComplaint ?? '-'}</TableCell>
                        <TableCell>{row.esiLevel ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.assessedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="edflow:write:ed">
                            {row.status === 'RECORDED' ? (
                              <Button
                                size="sm"
                                disabled={busy === `as-${row.id}`}
                                onClick={() => void act(`/ed-flow/assessments/${row.id}/status`, `as-${row.id}`, { status: 'REVIEWED' }, 'PATCH')}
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

              <Can anyOf="edflow:write:ed">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New assessment</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="Assessment entry ID"
                        value={assessmentForm.entryId}
                        onChange={(e) => setAssessmentForm({ ...assessmentForm, entryId: e.target.value })}
                      />
                      <PatientField
                        apiFetch={apiFetch}
                        label="Assessment patient"
                        value={assessmentForm.patientId}
                        onChange={(patientId) => setAssessmentForm((f) => ({ ...f, patientId }))}
                      />
                      <Input
                        label="ESI level"
                        value={assessmentForm.esiLevel}
                        onChange={(e) => setAssessmentForm({ ...assessmentForm, esiLevel: e.target.value })}
                      />
                      <EntityField
                        apiFetch={apiFetch}
                        kind="staff"
                        label="Assessed by"
                        value={assessmentForm.assessedBy}
                        onChange={(assessedBy) => setAssessmentForm((f) => ({ ...f, assessedBy }))}
                      />
                    </div>
                    <Input
                      label="Chief complaint"
                      value={assessmentForm.chiefComplaint}
                      onChange={(e) => setAssessmentForm({ ...assessmentForm, chiefComplaint: e.target.value })}
                    />
                    <Textarea
                      label="Vitals JSON"
                      value={assessmentForm.vitalsJson}
                      onChange={(e) => setAssessmentForm({ ...assessmentForm, vitalsJson: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'assessment' || !assessmentForm.patientId.trim()} onClick={() => void createAssessment()}>
                        Record assessment
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="orders">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Entry</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Item</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Ordered at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {orders.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No orders placed yet — place the first order below.</TableCell>
                      </TableRow>
                    ) : null}
                    {orders.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.entryId)}</TableCell>
                        <TableCell>{row.orderType}</TableCell>
                        <TableCell>{row.itemName}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.orderedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="edflow:write:ed">
                            {row.status === 'ORDERED' ? (
                              <div style={{ display: 'flex', gap: 6 }}>
                                <Button
                                  size="sm"
                                  disabled={busy === `or-${row.id}`}
                                  onClick={() => void act(`/ed-flow/orders/${row.id}/status`, `or-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                >
                                  Complete order
                                </Button>
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `or-${row.id}`}
                                  onClick={() => void act(`/ed-flow/orders/${row.id}/status`, `or-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
                                >
                                  Cancel order
                                </Button>
                              </div>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="edflow:write:ed">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New order</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="Order entry ID"
                        value={orderForm.entryId}
                        onChange={(e) => setOrderForm({ ...orderForm, entryId: e.target.value })}
                      />
                      <Select
                        label="Order type"
                        value={orderForm.orderType}
                        onChange={(e) => setOrderForm({ ...orderForm, orderType: e.target.value })}
                      >
                        {ORDER_TYPES.map((type) => (
                          <option key={type} value={type}>
                            {type}
                          </option>
                        ))}
                      </Select>
                      <Input
                        label="Order item name"
                        value={orderForm.itemName}
                        onChange={(e) => setOrderForm({ ...orderForm, itemName: e.target.value })}
                      />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'order' || !orderForm.itemName.trim()}
                        onClick={() => void createOrder()}
                      >
                        Place order
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="dispositions">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Entry</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Disposition</TableHead>
                      <TableHead>Destination</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Decided at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {dispositions.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No dispositions planned yet — plan the first disposition below.</TableCell>
                      </TableRow>
                    ) : null}
                    {dispositions.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.entryId)}</TableCell>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{row.disposition}</TableCell>
                        <TableCell>{row.destination ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.decidedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="edflow:manage:disposition">
                            {row.status === 'PLANNED' ? (
                              <div style={{ display: 'flex', gap: 6 }}>
                                <Button
                                  size="sm"
                                  disabled={busy === `di-${row.id}`}
                                  onClick={() => void act(`/ed-flow/dispositions/${row.id}/status`, `di-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                >
                                  Complete disposition
                                </Button>
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `di-${row.id}`}
                                  onClick={() => void act(`/ed-flow/dispositions/${row.id}/status`, `di-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
                                >
                                  Cancel disposition
                                </Button>
                              </div>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="edflow:manage:disposition">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Plan disposition</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="Disposition entry ID"
                        value={dispositionForm.entryId}
                        onChange={(e) => setDispositionForm({ ...dispositionForm, entryId: e.target.value })}
                      />
                      <PatientField
                        apiFetch={apiFetch}
                        label="Disposition patient"
                        value={dispositionForm.patientId}
                        onChange={(patientId) => setDispositionForm((f) => ({ ...f, patientId }))}
                      />
                      <Select
                        label="Disposition"
                        value={dispositionForm.disposition}
                        onChange={(e) => setDispositionForm({ ...dispositionForm, disposition: e.target.value })}
                      >
                        {DISPOSITIONS.map((d) => (
                          <option key={d} value={d}>
                            {d}
                          </option>
                        ))}
                      </Select>
                      <Input
                        label="Destination"
                        value={dispositionForm.destination}
                        onChange={(e) => setDispositionForm({ ...dispositionForm, destination: e.target.value })}
                      />
                      <EntityField
                        apiFetch={apiFetch}
                        kind="doctors"
                        label="Decided by"
                        value={dispositionForm.decidedBy}
                        onChange={(decidedBy) => setDispositionForm((f) => ({ ...f, decidedBy }))}
                      />
                    </div>
                    <div>
                      <Button disabled={busy === 'disposition' || !dispositionForm.patientId.trim()} onClick={() => void createDisposition()}>
                        Plan disposition
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="crash-cart">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Cart</TableHead>
                      <TableHead>Item</TableHead>
                      <TableHead>Quantity</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Checked at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {crashCart.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No crash cart items yet — add the first item below.</TableCell>
                      </TableRow>
                    ) : null}
                    {crashCart.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.cartCode}</TableCell>
                        <TableCell>{row.itemName}</TableCell>
                        <TableCell>{row.quantity}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.checkedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="edflow:write:ed">
                            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                              {row.status !== 'OK' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `cc-${row.id}`}
                                  onClick={() => void act(`/ed-flow/crash-cart/${row.id}/status`, `cc-${row.id}`, { status: 'OK' }, 'PATCH')}
                                >
                                  Mark OK
                                </Button>
                              ) : null}
                              {row.status !== 'LOW' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `cc-${row.id}`}
                                  onClick={() => void act(`/ed-flow/crash-cart/${row.id}/status`, `cc-${row.id}`, { status: 'LOW' }, 'PATCH')}
                                >
                                  Mark low
                                </Button>
                              ) : null}
                              {row.status !== 'EXPIRED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `cc-${row.id}`}
                                  onClick={() => void act(`/ed-flow/crash-cart/${row.id}/status`, `cc-${row.id}`, { status: 'EXPIRED' }, 'PATCH')}
                                >
                                  Mark expired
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

              <Can anyOf="edflow:write:ed">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add crash cart item</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="Cart code"
                        value={crashCartForm.cartCode}
                        onChange={(e) => setCrashCartForm({ ...crashCartForm, cartCode: e.target.value })}
                      />
                      <Input
                        label="Crash cart item name"
                        value={crashCartForm.itemName}
                        onChange={(e) => setCrashCartForm({ ...crashCartForm, itemName: e.target.value })}
                      />
                      <Input
                        label="Quantity"
                        value={crashCartForm.quantity}
                        onChange={(e) => setCrashCartForm({ ...crashCartForm, quantity: e.target.value })}
                      />
                      <Select
                        label="Cart status"
                        value={crashCartForm.status}
                        onChange={(e) => setCrashCartForm({ ...crashCartForm, status: e.target.value })}
                      >
                        {CRASH_CART_STATUSES.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'crash-cart' || !crashCartForm.cartCode.trim() || !crashCartForm.itemName.trim()}
                        onClick={() => void createCrashCartItem()}
                      >
                        Add crash cart item
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="mlc">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Entry</TableHead>
                      <TableHead>MLC no</TableHead>
                      <TableHead>Police station</TableHead>
                      <TableHead>FIR no</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Reported at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {mlc.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No MLCs registered yet — register the first MLC below.</TableCell>
                      </TableRow>
                    ) : null}
                    {mlc.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.entryId)}</TableCell>
                        <TableCell>{row.mlcNo}</TableCell>
                        <TableCell>{row.policeStation ?? '-'}</TableCell>
                        <TableCell>{row.firNo ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.reportedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="edflow:write:ed">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'REGISTERED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `ml-${row.id}`}
                                  onClick={() => void act(`/ed-flow/mlc/${row.id}/status`, `ml-${row.id}`, { status: 'REPORTED' }, 'PATCH')}
                                >
                                  Mark reported
                                </Button>
                              ) : null}
                              {row.status === 'REPORTED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `ml-${row.id}`}
                                  onClick={() => void act(`/ed-flow/mlc/${row.id}/status`, `ml-${row.id}`, { status: 'CLOSED' }, 'PATCH')}
                                >
                                  Mark closed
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

              <Can anyOf="edflow:write:ed">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Register MLC</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="MLC entry ID"
                        value={mlcForm.entryId}
                        onChange={(e) => setMlcForm({ ...mlcForm, entryId: e.target.value })}
                      />
                      <Input
                        label="MLC number"
                        value={mlcForm.mlcNo}
                        onChange={(e) => setMlcForm({ ...mlcForm, mlcNo: e.target.value })}
                      />
                      <Input
                        label="Police station"
                        value={mlcForm.policeStation}
                        onChange={(e) => setMlcForm({ ...mlcForm, policeStation: e.target.value })}
                      />
                      <Input
                        label="FIR number"
                        value={mlcForm.firNo}
                        onChange={(e) => setMlcForm({ ...mlcForm, firNo: e.target.value })}
                      />
                    </div>
                    <div>
                      <Button disabled={busy === 'mlc' || !mlcForm.mlcNo.trim()} onClick={() => void createMlc()}>
                        Register MLC
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="ems-handovers">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Entry</TableHead>
                      <TableHead>Ambulance</TableHead>
                      <TableHead>Prearrival notes</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Handover at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {emsHandovers.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No EMS handovers yet — record the first handover below.</TableCell>
                      </TableRow>
                    ) : null}
                    {emsHandovers.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.entryId)}</TableCell>
                        <TableCell>{row.ambulanceCode ?? '-'}</TableCell>
                        <TableCell>{row.prearrivalNotes ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.handoverAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="edflow:write:ed">
                            {row.status === 'RECEIVED' ? (
                              <Button
                                size="sm"
                                disabled={busy === `em-${row.id}`}
                                onClick={() => void act(`/ed-flow/ems-handovers/${row.id}/status`, `em-${row.id}`, { status: 'ACCEPTED' }, 'PATCH')}
                              >
                                Accept handover
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="edflow:write:ed">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record EMS handover</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="EMS entry ID"
                        value={emsForm.entryId}
                        onChange={(e) => setEmsForm({ ...emsForm, entryId: e.target.value })}
                      />
                      <Input
                        label="Ambulance code"
                        value={emsForm.ambulanceCode}
                        onChange={(e) => setEmsForm({ ...emsForm, ambulanceCode: e.target.value })}
                      />
                    </div>
                    <Textarea
                      label="Prearrival notes"
                      value={emsForm.prearrivalNotes}
                      onChange={(e) => setEmsForm({ ...emsForm, prearrivalNotes: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'ems'} onClick={() => void createEmsHandover()}>
                        Record handover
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
