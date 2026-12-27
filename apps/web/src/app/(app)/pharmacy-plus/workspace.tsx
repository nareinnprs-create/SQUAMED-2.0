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
import type { PickerOption } from '@/components/pickers/types';
import { EntityPicker } from '@/components/ux/entity-picker';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const COMPOUNDING_TYPES = ['IV', 'CHEMO', 'TPN'];
const NDPS_TYPES = ['RECEIPT', 'ISSUE', 'DESTRUCTION', 'BALANCE'];
const SCHEDULE_CLASSES = ['H', 'H1', 'X'];
const SEVERITIES = ['MINOR', 'MODERATE', 'MAJOR', 'CONTRAINDICATED'];

interface CompoundingOrder {
  id: string;
  patientId: string;
  orderType: string;
  formula: string;
  dose: string | null;
  status: string;
  preparedAt: string | null;
  expiryAt: string | null;
}

interface UnitDoseCart {
  id: string;
  ward: string;
  patientId: string;
  drugName: string;
  dose: string;
  frequency: string | null;
  status: string;
}

interface NdpsEntry {
  id: string;
  drugName: string;
  batchNo: string | null;
  quantity: number;
  transactionType: string;
  patientId: string | null;
  witnessId: string | null;
  status: string;
  recordedAt: string | null;
}

interface ScheduleHEntry {
  id: string;
  drugName: string;
  scheduleClass: string;
  patientId: string | null;
  prescriberName: string | null;
  quantity: number;
  status: string;
}

interface MedRec {
  id: string;
  patientId: string;
  encounterId: string | null;
  medicationList: string | null;
  discrepancies: string | null;
  recommendations: string | null;
  status: string;
}

interface Interaction {
  id: string;
  patientId: string;
  drugA: string;
  drugB: string;
  severity: string;
  recommendation: string | null;
  overrideReason: string | null;
  status: string;
}

interface PharmacyReturn {
  id: string;
  patientId: string | null;
  drugName: string;
  quantity: number;
  reason: string | null;
  status: string;
}

interface Summary {
  pendingCompounding: number;
  pendingUnitDose: number;
  unverifiedNdps: number;
  scheduleHDispensed: number;
  pendingMedRec: number;
  flaggedInteractions: number;
  openReturns: number;
}

const emptyCompoundingForm = { patientId: '', orderType: 'IV', formula: '', dose: '' };
const emptyUnitDoseForm = { ward: '', patientId: '', drugName: '', dose: '', frequency: '' };
const emptyNdpsForm = { drugName: '', batchNo: '', quantity: '', transactionType: 'RECEIPT', patientId: '', witnessId: '' };
const emptyScheduleHForm = { drugName: '', scheduleClass: 'H', patientId: '', prescriberName: '', quantity: '' };
const emptyMedRecForm = { patientId: '', encounterId: '', medicationList: '', discrepancies: '', recommendations: '' };
const emptyInteractionForm = { patientId: '', drugA: '', drugB: '', severity: 'MODERATE', recommendation: '' };
const emptyReturnForm = { patientId: '', drugName: '', quantity: '', reason: '' };

function PatientPickerField({
  apiFetch,
  label,
  value,
  onChange,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
  label: string;
  value: string;
  onChange: (id: string) => void;
}) {
  const [selected, setSelected] = useState<PickerOption | null>(null);
  return (
    <EntityPicker
      apiFetch={apiFetch}
      kind="patients"
      label={label}
      value={selected && selected.id === value ? selected : null}
      onChange={(option) => {
        setSelected(option);
        onChange(option?.id ?? '');
      }}
    />
  );
}

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['CHECKED', 'DISPENSED', 'VERIFIED', 'COMPLETED', 'RESOLVED', 'APPROVED', 'CREDITED'].includes(upper)) return 'success';
  if (['CANCELLED', 'REJECTED', 'CONTRAINDICATED'].includes(upper)) return 'critical';
  if (['ORDERED', 'PENDING', 'REQUESTED', 'FLAGGED', 'RECORDED'].includes(upper)) return 'warning';
  if (['PREPARED', 'FILLED', 'REVIEWED', 'OVERRIDDEN'].includes(upper)) return 'information';
  return 'neutral';
}

export function PharmacyPlusWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('compounding');
  const [compounding, setCompounding] = useState<CompoundingOrder[]>([]);
  const [unitDose, setUnitDose] = useState<UnitDoseCart[]>([]);
  const [ndps, setNdps] = useState<NdpsEntry[]>([]);
  const [scheduleH, setScheduleH] = useState<ScheduleHEntry[]>([]);
  const [medRecs, setMedRecs] = useState<MedRec[]>([]);
  const [interactions, setInteractions] = useState<Interaction[]>([]);
  const [returns, setReturns] = useState<PharmacyReturn[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [compoundingForm, setCompoundingForm] = useState(emptyCompoundingForm);
  const [unitDoseForm, setUnitDoseForm] = useState(emptyUnitDoseForm);
  const [ndpsForm, setNdpsForm] = useState(emptyNdpsForm);
  const [scheduleHForm, setScheduleHForm] = useState(emptyScheduleHForm);
  const [medRecForm, setMedRecForm] = useState(emptyMedRecForm);
  const [interactionForm, setInteractionForm] = useState(emptyInteractionForm);
  const [overrideReason, setOverrideReason] = useState('');
  const [returnForm, setReturnForm] = useState(emptyReturnForm);

  const load = useCallback(async () => {
    try {
      const [co, ud, nd, sh, mr, ix, rt, sum] = await Promise.all([
        apiFetch<CompoundingOrder[]>('/pharmacy-plus/compounding').catch(() => [] as CompoundingOrder[]),
        apiFetch<UnitDoseCart[]>('/pharmacy-plus/unit-dose').catch(() => [] as UnitDoseCart[]),
        apiFetch<NdpsEntry[]>('/pharmacy-plus/ndps-register').catch(() => [] as NdpsEntry[]),
        apiFetch<ScheduleHEntry[]>('/pharmacy-plus/schedule-h').catch(() => [] as ScheduleHEntry[]),
        apiFetch<MedRec[]>('/pharmacy-plus/med-rec').catch(() => [] as MedRec[]),
        apiFetch<Interaction[]>('/pharmacy-plus/interactions').catch(() => [] as Interaction[]),
        apiFetch<PharmacyReturn[]>('/pharmacy-plus/returns').catch(() => [] as PharmacyReturn[]),
        apiFetch<Summary>('/pharmacy-plus/summary').catch(() => null),
      ]);
      setCompounding(Array.isArray(co) ? co : []);
      setUnitDose(Array.isArray(ud) ? ud : []);
      setNdps(Array.isArray(nd) ? nd : []);
      setScheduleH(Array.isArray(sh) ? sh : []);
      setMedRecs(Array.isArray(mr) ? mr : []);
      setInteractions(Array.isArray(ix) ? ix : []);
      setReturns(Array.isArray(rt) ? rt : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load pharmacy workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['pharmacyplus'], load);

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

  async function createCompounding() {
    const ok = await act('/pharmacy-plus/compounding', 'compounding', {
      patientId: compoundingForm.patientId,
      orderType: compoundingForm.orderType,
      formula: compoundingForm.formula,
      dose: compoundingForm.dose || null,
    });
    if (ok) {
      setCompoundingForm(emptyCompoundingForm);
      setNotice('Compounding order created.');
    }
  }

  async function createUnitDose() {
    const ok = await act('/pharmacy-plus/unit-dose', 'unit-dose', {
      ward: unitDoseForm.ward,
      patientId: unitDoseForm.patientId,
      drugName: unitDoseForm.drugName,
      dose: unitDoseForm.dose,
      frequency: unitDoseForm.frequency || null,
    });
    if (ok) {
      setUnitDoseForm(emptyUnitDoseForm);
      setNotice('Unit-dose cart entry created.');
    }
  }

  async function createNdps() {
    const ok = await act('/pharmacy-plus/ndps-register', 'ndps', {
      drugName: ndpsForm.drugName,
      batchNo: ndpsForm.batchNo || null,
      quantity: Number(ndpsForm.quantity),
      transactionType: ndpsForm.transactionType,
      patientId: ndpsForm.patientId || null,
      witnessId: ndpsForm.witnessId || null,
    });
    if (ok) {
      setNdpsForm(emptyNdpsForm);
      setNotice('NDPS register entry recorded.');
    }
  }

  async function createScheduleH() {
    const ok = await act('/pharmacy-plus/schedule-h', 'schedule-h', {
      drugName: scheduleHForm.drugName,
      scheduleClass: scheduleHForm.scheduleClass,
      patientId: scheduleHForm.patientId || null,
      prescriberName: scheduleHForm.prescriberName || null,
      quantity: Number(scheduleHForm.quantity),
    });
    if (ok) {
      setScheduleHForm(emptyScheduleHForm);
      setNotice('Schedule H entry recorded.');
    }
  }

  async function createMedRec() {
    const ok = await act('/pharmacy-plus/med-rec', 'med-rec', {
      patientId: medRecForm.patientId,
      encounterId: medRecForm.encounterId || null,
      medicationList: medRecForm.medicationList || null,
      discrepancies: medRecForm.discrepancies || null,
      recommendations: medRecForm.recommendations || null,
    });
    if (ok) {
      setMedRecForm(emptyMedRecForm);
      setNotice('Medication reconciliation created.');
    }
  }

  async function createInteraction() {
    const ok = await act('/pharmacy-plus/interactions', 'interaction', {
      patientId: interactionForm.patientId,
      drugA: interactionForm.drugA,
      drugB: interactionForm.drugB,
      severity: interactionForm.severity,
      recommendation: interactionForm.recommendation || null,
    });
    if (ok) {
      setInteractionForm(emptyInteractionForm);
      setNotice('Interaction check recorded.');
    }
  }

  async function createReturn() {
    const ok = await act('/pharmacy-plus/returns', 'return', {
      patientId: returnForm.patientId || null,
      drugName: returnForm.drugName,
      quantity: Number(returnForm.quantity),
      reason: returnForm.reason || null,
    });
    if (ok) {
      setReturnForm(emptyReturnForm);
      setNotice('Return request created.');
    }
  }

  const cards = summary
    ? [
        { label: 'Pending compounding', value: String(summary.pendingCompounding ?? 0) },
        { label: 'Pending unit-dose', value: String(summary.pendingUnitDose ?? 0) },
        { label: 'Unverified NDPS', value: String(summary.unverifiedNdps ?? 0) },
        { label: 'Schedule H dispensed', value: String(summary.scheduleHDispensed ?? 0) },
        { label: 'Pending med rec', value: String(summary.pendingMedRec ?? 0) },
        { label: 'Flagged interactions', value: String(summary.flaggedInteractions ?? 0) },
        { label: 'Open returns', value: String(summary.openReturns ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Pharmacy Clinical & Compounding')}
        description="Compounding orders, unit-dose carts, NDPS and Schedule H registers, medication reconciliation, interaction checks and pharmacy returns."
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
            <TabsTrigger value="compounding">Compounding</TabsTrigger>
            <TabsTrigger value="unit-dose">Unit-dose</TabsTrigger>
            <TabsTrigger value="ndps">NDPS</TabsTrigger>
            <TabsTrigger value="schedule-h">Schedule H</TabsTrigger>
            <TabsTrigger value="med-rec">Med rec</TabsTrigger>
            <TabsTrigger value="interactions">Interactions</TabsTrigger>
            <TabsTrigger value="returns">Returns</TabsTrigger>
          </TabsList>

          <TabsContent value="compounding">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Formula</TableHead>
                      <TableHead>Dose</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {compounding.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No compounding orders.</TableCell>
                      </TableRow>
                    ) : null}
                    {compounding.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.orderType}</TableCell>
                        <TableCell>{row.formula}</TableCell>
                        <TableCell>{row.dose ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="pharmacyplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'ORDERED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `co-${row.id}`}
                                  onClick={() => void act(`/pharmacy-plus/compounding/${row.id}/status`, `co-${row.id}`, { status: 'PREPARED' }, 'PATCH')}
                                >
                                  Mark prepared
                                </Button>
                              ) : null}
                              {row.status === 'PREPARED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `co-${row.id}`}
                                  onClick={() => void act(`/pharmacy-plus/compounding/${row.id}/status`, `co-${row.id}`, { status: 'CHECKED' }, 'PATCH')}
                                >
                                  Mark checked
                                </Button>
                              ) : null}
                              {row.status === 'CHECKED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `co-${row.id}`}
                                  onClick={() => void act(`/pharmacy-plus/compounding/${row.id}/status`, `co-${row.id}`, { status: 'DISPENSED' }, 'PATCH')}
                                >
                                  Dispense
                                </Button>
                              ) : null}
                              {['ORDERED', 'PREPARED'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `co-${row.id}`}
                                  onClick={() => void act(`/pharmacy-plus/compounding/${row.id}/status`, `co-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
                                >
                                  Cancel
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

              <Can anyOf="pharmacyplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New compounding order</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientPickerField
                        apiFetch={apiFetch}
                        label="Compounding patient"
                        value={compoundingForm.patientId}
                        onChange={(patientId) => setCompoundingForm((f) => ({ ...f, patientId }))}
                      />
                      <Select label="Order type" value={compoundingForm.orderType} onChange={(e) => setCompoundingForm({ ...compoundingForm, orderType: e.target.value })}>
                        {COMPOUNDING_TYPES.map((o) => (
                          <option key={o} value={o}>
                            {o}
                          </option>
                        ))}
                      </Select>
                      <Input label="Dose" value={compoundingForm.dose} onChange={(e) => setCompoundingForm({ ...compoundingForm, dose: e.target.value })} />
                    </div>
                    <Input label="Formula" value={compoundingForm.formula} onChange={(e) => setCompoundingForm({ ...compoundingForm, formula: e.target.value })} />
                    <div>
                      <Button
                        disabled={busy === 'compounding' || !compoundingForm.patientId.trim() || !compoundingForm.formula.trim()}
                        onClick={() => void createCompounding()}
                      >
                        Create compounding order
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="unit-dose">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Ward</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Drug</TableHead>
                      <TableHead>Dose</TableHead>
                      <TableHead>Frequency</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {unitDose.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No unit-dose cart entries.</TableCell>
                      </TableRow>
                    ) : null}
                    {unitDose.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.ward}</TableCell>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.drugName}</TableCell>
                        <TableCell>{row.dose}</TableCell>
                        <TableCell>{row.frequency ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="pharmacyplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `ud-${row.id}`}
                                  onClick={() => void act(`/pharmacy-plus/unit-dose/${row.id}/status`, `ud-${row.id}`, { status: 'FILLED' }, 'PATCH')}
                                >
                                  Mark filled
                                </Button>
                              ) : null}
                              {row.status === 'FILLED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `ud-${row.id}`}
                                  onClick={() => void act(`/pharmacy-plus/unit-dose/${row.id}/status`, `ud-${row.id}`, { status: 'VERIFIED' }, 'PATCH')}
                                >
                                  Verify
                                </Button>
                              ) : null}
                              {row.status === 'VERIFIED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `ud-${row.id}`}
                                  onClick={() => void act(`/pharmacy-plus/unit-dose/${row.id}/status`, `ud-${row.id}`, { status: 'DISPENSED' }, 'PATCH')}
                                >
                                  Dispense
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

              <Can anyOf="pharmacyplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New unit-dose entry</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Ward" value={unitDoseForm.ward} onChange={(e) => setUnitDoseForm({ ...unitDoseForm, ward: e.target.value })} />
                      <PatientPickerField
                        apiFetch={apiFetch}
                        label="Unit-dose patient"
                        value={unitDoseForm.patientId}
                        onChange={(patientId) => setUnitDoseForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Drug name" value={unitDoseForm.drugName} onChange={(e) => setUnitDoseForm({ ...unitDoseForm, drugName: e.target.value })} />
                      <Input label="Unit-dose dose" value={unitDoseForm.dose} onChange={(e) => setUnitDoseForm({ ...unitDoseForm, dose: e.target.value })} />
                      <Input label="Frequency" value={unitDoseForm.frequency} onChange={(e) => setUnitDoseForm({ ...unitDoseForm, frequency: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={
                          busy === 'unit-dose' ||
                          !unitDoseForm.ward.trim() ||
                          !unitDoseForm.patientId.trim() ||
                          !unitDoseForm.drugName.trim() ||
                          !unitDoseForm.dose.trim()
                        }
                        onClick={() => void createUnitDose()}
                      >
                        Create unit-dose entry
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="ndps">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Drug</TableHead>
                      <TableHead>Batch</TableHead>
                      <TableHead>Quantity</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Witness</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {ndps.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No NDPS register entries.</TableCell>
                      </TableRow>
                    ) : null}
                    {ndps.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.drugName}</TableCell>
                        <TableCell>{row.batchNo ?? '-'}</TableCell>
                        <TableCell>{row.quantity}</TableCell>
                        <TableCell>{row.transactionType}</TableCell>
                        <TableCell>{row.witnessId ? row.witnessId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="pharmacyplus:manage:ndps">
                            {row.status === 'RECORDED' ? (
                              <Button
                                size="sm"
                                disabled={busy === `nd-${row.id}`}
                                onClick={() => void act(`/pharmacy-plus/ndps-register/${row.id}/status`, `nd-${row.id}`, { status: 'VERIFIED' }, 'PATCH')}
                              >
                                Verify
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="pharmacyplus:manage:ndps">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New NDPS entry</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="NDPS drug name" value={ndpsForm.drugName} onChange={(e) => setNdpsForm({ ...ndpsForm, drugName: e.target.value })} />
                      <Input label="Batch number" value={ndpsForm.batchNo} onChange={(e) => setNdpsForm({ ...ndpsForm, batchNo: e.target.value })} />
                      <Input label="NDPS quantity" value={ndpsForm.quantity} onChange={(e) => setNdpsForm({ ...ndpsForm, quantity: e.target.value })} />
                      <Select label="Transaction type" value={ndpsForm.transactionType} onChange={(e) => setNdpsForm({ ...ndpsForm, transactionType: e.target.value })}>
                        {NDPS_TYPES.map((tr) => (
                          <option key={tr} value={tr}>
                            {tr}
                          </option>
                        ))}
                      </Select>
                      <PatientPickerField
                        apiFetch={apiFetch}
                        label="NDPS patient"
                        value={ndpsForm.patientId}
                        onChange={(patientId) => setNdpsForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Witness ID" value={ndpsForm.witnessId} onChange={(e) => setNdpsForm({ ...ndpsForm, witnessId: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'ndps' || !ndpsForm.drugName.trim() || !ndpsForm.quantity.trim()}
                        onClick={() => void createNdps()}
                      >
                        Record NDPS entry
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="schedule-h">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Drug</TableHead>
                      <TableHead>Schedule</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Prescriber</TableHead>
                      <TableHead>Quantity</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {scheduleH.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No Schedule H entries.</TableCell>
                      </TableRow>
                    ) : null}
                    {scheduleH.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.drugName}</TableCell>
                        <TableCell>{row.scheduleClass}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.prescriberName ?? '-'}</TableCell>
                        <TableCell>{row.quantity}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="pharmacyplus:write:case">
                            {row.status === 'DISPENSED' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `sh-${row.id}`}
                                onClick={() => void act(`/pharmacy-plus/schedule-h/${row.id}/status`, `sh-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
                              >
                                Cancel
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="pharmacyplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New Schedule H entry</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Schedule H drug name" value={scheduleHForm.drugName} onChange={(e) => setScheduleHForm({ ...scheduleHForm, drugName: e.target.value })} />
                      <Select label="Schedule class" value={scheduleHForm.scheduleClass} onChange={(e) => setScheduleHForm({ ...scheduleHForm, scheduleClass: e.target.value })}>
                        {SCHEDULE_CLASSES.map((sc) => (
                          <option key={sc} value={sc}>
                            {sc}
                          </option>
                        ))}
                      </Select>
                      <PatientPickerField
                        apiFetch={apiFetch}
                        label="Schedule H patient"
                        value={scheduleHForm.patientId}
                        onChange={(patientId) => setScheduleHForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Prescriber name" value={scheduleHForm.prescriberName} onChange={(e) => setScheduleHForm({ ...scheduleHForm, prescriberName: e.target.value })} />
                      <Input label="Schedule H quantity" value={scheduleHForm.quantity} onChange={(e) => setScheduleHForm({ ...scheduleHForm, quantity: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'schedule-h' || !scheduleHForm.drugName.trim() || !scheduleHForm.quantity.trim()}
                        onClick={() => void createScheduleH()}
                      >
                        Record Schedule H entry
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="med-rec">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Medications</TableHead>
                      <TableHead>Discrepancies</TableHead>
                      <TableHead>Recommendations</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {medRecs.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No medication reconciliations.</TableCell>
                      </TableRow>
                    ) : null}
                    {medRecs.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.medicationList ?? '-'}</TableCell>
                        <TableCell>{row.discrepancies ?? '-'}</TableCell>
                        <TableCell>{row.recommendations ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="pharmacyplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `mr-${row.id}`}
                                  onClick={() => void act(`/pharmacy-plus/med-rec/${row.id}/status`, `mr-${row.id}`, { status: 'REVIEWED' }, 'PATCH')}
                                >
                                  Mark reviewed
                                </Button>
                              ) : null}
                              {row.status === 'REVIEWED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `mr-${row.id}`}
                                  onClick={() => void act(`/pharmacy-plus/med-rec/${row.id}/status`, `mr-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                >
                                  Complete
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

              <Can anyOf="pharmacyplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New medication reconciliation</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientPickerField
                        apiFetch={apiFetch}
                        label="Med rec patient"
                        value={medRecForm.patientId}
                        onChange={(patientId) => setMedRecForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Encounter ID" value={medRecForm.encounterId} onChange={(e) => setMedRecForm({ ...medRecForm, encounterId: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Medication list"
                      rows={2}
                      value={medRecForm.medicationList}
                      onChange={(e) => setMedRecForm({ ...medRecForm, medicationList: e.target.value })}
                    />
                    <Textarea
                      aria-label="Discrepancies"
                      rows={2}
                      value={medRecForm.discrepancies}
                      onChange={(e) => setMedRecForm({ ...medRecForm, discrepancies: e.target.value })}
                    />
                    <Textarea
                      aria-label="Recommendations"
                      rows={2}
                      value={medRecForm.recommendations}
                      onChange={(e) => setMedRecForm({ ...medRecForm, recommendations: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'med-rec' || !medRecForm.patientId.trim()} onClick={() => void createMedRec()}>
                        Create med rec
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="interactions">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Drug A</TableHead>
                      <TableHead>Drug B</TableHead>
                      <TableHead>Severity</TableHead>
                      <TableHead>Override reason</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {interactions.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No interaction checks.</TableCell>
                      </TableRow>
                    ) : null}
                    {interactions.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.drugA}</TableCell>
                        <TableCell>{row.drugB}</TableCell>
                        <TableCell>{row.severity}</TableCell>
                        <TableCell>{row.overrideReason ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="pharmacyplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'FLAGGED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `ix-${row.id}` || !overrideReason.trim()}
                                    onClick={() =>
                                      void act(`/pharmacy-plus/interactions/${row.id}/status`, `ix-${row.id}`, { status: 'OVERRIDDEN', overrideReason }, 'PATCH')
                                    }
                                  >
                                    Override
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `ix-${row.id}`}
                                    onClick={() => void act(`/pharmacy-plus/interactions/${row.id}/status`, `ix-${row.id}`, { status: 'RESOLVED' }, 'PATCH')}
                                  >
                                    Resolve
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

              <Can anyOf="pharmacyplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New interaction check</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientPickerField
                        apiFetch={apiFetch}
                        label="Interaction patient"
                        value={interactionForm.patientId}
                        onChange={(patientId) => setInteractionForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Drug A" value={interactionForm.drugA} onChange={(e) => setInteractionForm({ ...interactionForm, drugA: e.target.value })} />
                      <Input label="Drug B" value={interactionForm.drugB} onChange={(e) => setInteractionForm({ ...interactionForm, drugB: e.target.value })} />
                      <Select label="Severity" value={interactionForm.severity} onChange={(e) => setInteractionForm({ ...interactionForm, severity: e.target.value })}>
                        {SEVERITIES.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                      <Input label="Override reason" value={overrideReason} onChange={(e) => setOverrideReason(e.target.value)} />
                    </div>
                    <Textarea
                      aria-label="Interaction recommendation"
                      rows={2}
                      value={interactionForm.recommendation}
                      onChange={(e) => setInteractionForm({ ...interactionForm, recommendation: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={
                          busy === 'interaction' ||
                          !interactionForm.patientId.trim() ||
                          !interactionForm.drugA.trim() ||
                          !interactionForm.drugB.trim()
                        }
                        onClick={() => void createInteraction()}
                      >
                        Record interaction
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="returns">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Drug</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Quantity</TableHead>
                      <TableHead>Reason</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {returns.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No pharmacy returns.</TableCell>
                      </TableRow>
                    ) : null}
                    {returns.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.drugName}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.quantity}</TableCell>
                        <TableCell>{row.reason ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="pharmacyplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'REQUESTED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `rt-${row.id}`}
                                    onClick={() => void act(`/pharmacy-plus/returns/${row.id}/status`, `rt-${row.id}`, { status: 'APPROVED' }, 'PATCH')}
                                  >
                                    Approve
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `rt-${row.id}`}
                                    onClick={() => void act(`/pharmacy-plus/returns/${row.id}/status`, `rt-${row.id}`, { status: 'REJECTED' }, 'PATCH')}
                                  >
                                    Reject
                                  </Button>
                                </>
                              ) : null}
                              {row.status === 'APPROVED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `rt-${row.id}`}
                                  onClick={() => void act(`/pharmacy-plus/returns/${row.id}/status`, `rt-${row.id}`, { status: 'CREDITED' }, 'PATCH')}
                                >
                                  Credit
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

              <Can anyOf="pharmacyplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New return request</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientPickerField
                        apiFetch={apiFetch}
                        label="Return patient"
                        value={returnForm.patientId}
                        onChange={(patientId) => setReturnForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Return drug name" value={returnForm.drugName} onChange={(e) => setReturnForm({ ...returnForm, drugName: e.target.value })} />
                      <Input label="Return quantity" value={returnForm.quantity} onChange={(e) => setReturnForm({ ...returnForm, quantity: e.target.value })} />
                      <Input label="Return reason" value={returnForm.reason} onChange={(e) => setReturnForm({ ...returnForm, reason: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'return' || !returnForm.drugName.trim() || !returnForm.quantity.trim()}
                        onClick={() => void createReturn()}
                      >
                        Request return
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
