'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  Checkbox,
  ContentPanel,
  Field,
  Input,
  Modal,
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
import type { BadgeVariant } from '@squamed/ui';
import { Can } from '@/components/can';
import { EntityPicker } from '@/components/ux/entity-picker';
import type { PickerOption } from '@/components/pickers/types';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

interface AdrView {
  id: string;
  patientId: string;
  drugName: string;
  batchNumber?: string | null;
  reactionDescription: string;
  severity: string;
  seriousness: string;
  reporterName: string;
  status: string;
  pvpiReference?: string | null;
  reportedAt?: string | null;
  notes?: string | null;
}

interface RecallView {
  id: string;
  drugName: string;
  batchNumber?: string | null;
  manufacturer?: string | null;
  recallClass: string;
  reason?: string | null;
  status: string;
  initiatedAt?: string | null;
  closedAt?: string | null;
  affectedQuantity: number;
  recoveredQuantity: number;
  notes?: string | null;
}

interface QuarantineView {
  id: string;
  drugName: string;
  batchNumber?: string | null;
  expiryDate?: string | null;
  quantity: number;
  location?: string | null;
  status: string;
  actionDate?: string | null;
  notes?: string | null;
}

interface ControlledAuditView {
  id: string;
  registerType: string;
  auditDate: string;
  openingBalance: number;
  receivedQty: number;
  dispensedQty: number;
  closingBalance: number;
  variance: number;
  status: string;
  notes?: string | null;
}

interface SubstitutionView {
  id: string;
  patientId?: string | null;
  prescribedDrug: string;
  substitutedDrug: string;
  janAushadhi: boolean;
  priceSavedInr: number;
  doctorApproval: boolean;
  status: string;
  notes?: string | null;
}

interface ColdChainView {
  id: string;
  location: string;
  equipmentName: string;
  temperatureC: number;
  minC: number;
  maxC: number;
  recordedAt?: string | null;
  status: string;
  correctiveAction?: string | null;
  notes?: string | null;
}

interface PharmacyOpsSummary {
  openAdr: number;
  openRecalls: number;
  quarantinedQuantity: number;
  controlledAuditsWithVariance: number;
  pendingSubstitutions: number;
  coldChainExcursions: number;
}

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
type TabKey = 'adr' | 'recalls' | 'quarantine' | 'audits' | 'substitutions' | 'coldchain';
type ModalKind = 'adr' | 'recall' | 'quarantine' | 'audit' | 'substitution' | 'coldchain';

function PatientPicker({
  apiFetch,
  value,
  onChange,
}: {
  apiFetch: ApiFetch;
  value: string;
  onChange: (patientId: string) => void;
}) {
  const [selected, setSelected] = useState<PickerOption | null>(null);
  useEffect(() => {
    if (!value) setSelected(null);
  }, [value]);
  return (
    <EntityPicker
      apiFetch={apiFetch}
      kind="patients"
      label="Patient"
      value={selected}
      onChange={(option) => {
        setSelected(option);
        onChange(option?.id ?? '');
      }}
    />
  );
}

const ADR_STATUSES = ['DRAFT', 'SUBMITTED', 'PVPI_ACKNOWLEDGED', 'CLOSED'];
const ADR_SEVERITIES = ['MILD', 'MODERATE', 'SEVERE'];
const ADR_SERIOUSNESS = ['NON_SERIOUS', 'SERIOUS'];
const RECALL_STATUSES = ['OPEN', 'QUARANTINED', 'RETURNED', 'CLOSED'];
const RECALL_CLASSES = ['CLASS_I', 'CLASS_II', 'CLASS_III'];
const QUARANTINE_STATUSES = ['QUARANTINED', 'DESTROYED', 'RETURNED_TO_VENDOR'];
const REGISTER_TYPES = ['SCHEDULE_H', 'SCHEDULE_H1', 'SCHEDULE_X', 'NDPS'];
const AUDIT_STATUSES = ['BALANCED', 'VARIANCE', 'UNDER_REVIEW'];
const SUBSTITUTION_STATUSES = ['PENDING', 'APPROVED', 'REJECTED', 'DISPENSED'];

const MODAL_ENDPOINTS: Record<ModalKind, string> = {
  adr: '/pharmacy-ops/adr',
  recall: '/pharmacy-ops/recalls',
  quarantine: '/pharmacy-ops/quarantine',
  audit: '/pharmacy-ops/controlled-audits',
  substitution: '/pharmacy-ops/substitutions',
  coldchain: '/pharmacy-ops/cold-chain',
};

function todayIso(): string {
  const now = new Date();
  const pad = (v: number) => String(v).padStart(2, '0');
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
}

function defaultForm(kind: ModalKind): Record<string, string> {
  switch (kind) {
    case 'adr':
      return {
        patientId: '',
        drugName: '',
        batchNumber: '',
        reactionDescription: '',
        severity: 'MODERATE',
        seriousness: 'NON_SERIOUS',
        reporterName: '',
        notes: '',
      };
    case 'recall':
      return {
        drugName: '',
        batchNumber: '',
        manufacturer: '',
        recallClass: 'CLASS_II',
        reason: '',
        affectedQuantity: '',
        notes: '',
      };
    case 'quarantine':
      return {
        drugName: '',
        batchNumber: '',
        expiryDate: '',
        quantity: '',
        location: '',
        notes: '',
      };
    case 'audit':
      return {
        registerType: 'SCHEDULE_H',
        auditDate: todayIso(),
        openingBalance: '',
        receivedQty: '',
        dispensedQty: '',
        closingBalance: '',
        notes: '',
      };
    case 'substitution':
      return {
        patientId: '',
        prescribedDrug: '',
        substitutedDrug: '',
        janAushadhi: 'false',
        priceSavedInr: '',
        doctorApproval: 'false',
        notes: '',
      };
    case 'coldchain':
      return {
        location: '',
        equipmentName: '',
        temperatureC: '',
        minC: '2',
        maxC: '8',
        correctiveAction: '',
        notes: '',
      };
  }
}

function buildBody(kind: ModalKind, form: Record<string, string>): Record<string, unknown> {
  const text = (key: string) => {
    const value = form[key]?.trim();
    return value ? value : undefined;
  };
  const num = (key: string) => {
    const value = form[key]?.trim();
    return value ? Number(value) : undefined;
  };
  const bool = (key: string) => form[key] === 'true';
  const compact = (obj: Record<string, unknown>) =>
    Object.fromEntries(Object.entries(obj).filter(([, value]) => value !== undefined));

  switch (kind) {
    case 'adr':
      return compact({
        patientId: text('patientId'),
        drugName: text('drugName'),
        batchNumber: text('batchNumber'),
        reactionDescription: text('reactionDescription'),
        severity: form.severity,
        seriousness: form.seriousness,
        reporterName: text('reporterName'),
        notes: text('notes'),
      });
    case 'recall':
      return compact({
        drugName: text('drugName'),
        batchNumber: text('batchNumber'),
        manufacturer: text('manufacturer'),
        recallClass: form.recallClass,
        reason: text('reason'),
        affectedQuantity: num('affectedQuantity'),
        notes: text('notes'),
      });
    case 'quarantine':
      return compact({
        drugName: text('drugName'),
        batchNumber: text('batchNumber'),
        expiryDate: text('expiryDate'),
        quantity: num('quantity'),
        location: text('location'),
        notes: text('notes'),
      });
    case 'audit':
      return compact({
        registerType: form.registerType,
        auditDate: text('auditDate'),
        openingBalance: num('openingBalance'),
        receivedQty: num('receivedQty'),
        dispensedQty: num('dispensedQty'),
        closingBalance: num('closingBalance'),
        notes: text('notes'),
      });
    case 'substitution':
      return compact({
        patientId: text('patientId'),
        prescribedDrug: text('prescribedDrug'),
        substitutedDrug: text('substitutedDrug'),
        janAushadhi: bool('janAushadhi'),
        priceSavedInr: num('priceSavedInr'),
        doctorApproval: bool('doctorApproval'),
        notes: text('notes'),
      });
    case 'coldchain':
      return compact({
        location: text('location'),
        equipmentName: text('equipmentName'),
        temperatureC: num('temperatureC'),
        minC: num('minC'),
        maxC: num('maxC'),
        correctiveAction: text('correctiveAction'),
        notes: text('notes'),
      });
  }
}

function statusTone(status: string): BadgeVariant {
  switch (status) {
    case 'CLOSED':
    case 'BALANCED':
    case 'APPROVED':
    case 'DISPENSED':
    case 'OK':
    case 'DESTROYED':
    case 'RETURNED_TO_VENDOR':
      return 'success';
    case 'EXCURSION':
    case 'VARIANCE':
    case 'SEVERE':
    case 'SERIOUS':
    case 'CLASS_I':
      return 'critical';
    case 'SUBMITTED':
    case 'PVPI_ACKNOWLEDGED':
    case 'QUARANTINED':
    case 'UNDER_REVIEW':
    case 'RETURNED':
      return 'warning';
    default:
      return 'neutral';
  }
}

export function PharmacyOpsWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState<TabKey>('adr');
  const [summary, setSummary] = useState<PharmacyOpsSummary | null>(null);
  const [adr, setAdr] = useState<AdrView[]>([]);
  const [recalls, setRecalls] = useState<RecallView[]>([]);
  const [quarantine, setQuarantine] = useState<QuarantineView[]>([]);
  const [audits, setAudits] = useState<ControlledAuditView[]>([]);
  const [substitutions, setSubstitutions] = useState<SubstitutionView[]>([]);
  const [coldChain, setColdChain] = useState<ColdChainView[]>([]);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [modal, setModal] = useState<ModalKind | null>(null);
  const [form, setForm] = useState<Record<string, string>>({});

  const load = useCallback(async () => {
    try {
      const [s, a, r, q, c, sub, cc] = await Promise.all([
        apiFetch<PharmacyOpsSummary>('/pharmacy-ops/summary'),
        apiFetch<AdrView[]>('/pharmacy-ops/adr'),
        apiFetch<RecallView[]>('/pharmacy-ops/recalls'),
        apiFetch<QuarantineView[]>('/pharmacy-ops/quarantine'),
        apiFetch<ControlledAuditView[]>('/pharmacy-ops/controlled-audits'),
        apiFetch<SubstitutionView[]>('/pharmacy-ops/substitutions'),
        apiFetch<ColdChainView[]>('/pharmacy-ops/cold-chain'),
      ]);
      setSummary(s ?? null);
      setAdr(Array.isArray(a) ? a : []);
      setRecalls(Array.isArray(r) ? r : []);
      setQuarantine(Array.isArray(q) ? q : []);
      setAudits(Array.isArray(c) ? c : []);
      setSubstitutions(Array.isArray(sub) ? sub : []);
      setColdChain(Array.isArray(cc) ? cc : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load pharmacy operations');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['pharmacyops'], load);

  async function run(action: () => Promise<unknown>, message: string) {
    setBusy(true);
    setError(null);
    setNotice(null);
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

  function openModal(kind: ModalKind) {
    setForm(defaultForm(kind));
    setModal(kind);
  }

  function setField(key: string, value: string) {
    setForm((prev) => ({ ...prev, [key]: value }));
  }

  function submit() {
    if (!modal) return;
    const kind = modal;
    const body = buildBody(kind, form);
    void run(async () => {
      await apiFetch(MODAL_ENDPOINTS[kind], { method: 'POST', body: JSON.stringify(body) });
      setModal(null);
    }, `${kind === 'coldchain' ? 'Cold-chain log' : kind === 'audit' ? 'Controlled audit' : kind} recorded`);
  }

  function updateStatus(path: string, id: string, status: string, extra?: Record<string, unknown>) {
    void run(
      () =>
        apiFetch(`/pharmacy-ops/${path}/${id}/status`, {
          method: 'PATCH',
          body: JSON.stringify({ status, ...extra }),
        }),
      `Status updated to ${status}`,
    );
  }

  function submitDisabled(): boolean {
    if (busy || !modal) return true;
    switch (modal) {
      case 'adr':
        return !form.patientId?.trim() || !form.drugName?.trim() || !form.reactionDescription?.trim() || !form.reporterName?.trim();
      case 'recall':
        return !form.drugName?.trim();
      case 'quarantine':
        return !form.drugName?.trim() || !form.quantity?.trim();
      case 'audit':
        return !form.registerType;
      case 'substitution':
        return !form.prescribedDrug?.trim() || !form.substitutedDrug?.trim();
      case 'coldchain':
        return !form.location?.trim() || !form.equipmentName?.trim() || !form.temperatureC?.trim();
    }
  }

  const modalTitle: Record<ModalKind, string> = {
    adr: 'New ADR / PvPI report',
    recall: 'New drug recall',
    quarantine: 'New expiry quarantine',
    audit: 'New controlled substance audit',
    substitution: 'New generic substitution',
    coldchain: 'New cold-chain log',
  };

  const modalSubmitLabel: Record<ModalKind, string> = {
    adr: 'Create ADR',
    recall: 'Create recall',
    quarantine: 'Quarantine stock',
    audit: 'Create audit',
    substitution: 'Create substitution',
    coldchain: 'Record log',
  };

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Pharmacy Operations & Compliance')}
        description="ADR/PvPI reporting, drug recalls, expiry quarantine, controlled substance audits, generic substitution and cold-chain monitoring."
        actions={
          <Button variant="outline" size="sm" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <ContentPanel>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(150px, 1fr))', gap: 12 }}>
            <div>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Open ADRs</div>
              <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.openAdr ?? 0}</div>
            </div>
            <div>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Open recalls</div>
              <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.openRecalls ?? 0}</div>
            </div>
            <div>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Quarantined quantity</div>
              <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.quarantinedQuantity ?? 0}</div>
            </div>
            <div>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Audits with variance</div>
              <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.controlledAuditsWithVariance ?? 0}</div>
            </div>
            <div>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Pending substitutions</div>
              <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.pendingSubstitutions ?? 0}</div>
            </div>
            <div>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Cold-chain excursions</div>
              <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.coldChainExcursions ?? 0}</div>
            </div>
          </div>
        </ContentPanel>

        <Tabs value={tab} onValueChange={(v) => setTab(v as TabKey)}>
          <TabsList>
            <TabsTrigger value="adr">ADR / PvPI</TabsTrigger>
            <TabsTrigger value="recalls">Recalls</TabsTrigger>
            <TabsTrigger value="quarantine">Expiry quarantine</TabsTrigger>
            <TabsTrigger value="audits">Controlled audits</TabsTrigger>
            <TabsTrigger value="substitutions">Generic substitution</TabsTrigger>
            <TabsTrigger value="coldchain">Cold chain</TabsTrigger>
          </TabsList>

          <TabsContent value="adr" style={{ paddingTop: 16 }}>
            <Stack gap={12}>
              <Can anyOf="pharmacyops:write:case">
                <div>
                  <Button size="sm" onClick={() => openModal('adr')}>
                    New ADR
                  </Button>
                </div>
              </Can>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Drug / batch</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Reaction</TableHead>
                      <TableHead>Severity</TableHead>
                      <TableHead>Reporter</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>PvPI ref</TableHead>
                      <TableHead>Actions</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {adr.length === 0 ? (
                      <TableRow>
                        <TableCell>No ADR reports yet.</TableCell>
                      </TableRow>
                    ) : (
                      adr.map((row) => (
                        <TableRow key={row.id}>
                          <TableCell>
                            <div style={{ fontWeight: 600 }}>{row.drugName}</div>
                            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{row.batchNumber || '-'}</div>
                          </TableCell>
                          <TableCell style={{ fontSize: 12 }}>{row.patientId}</TableCell>
                          <TableCell style={{ maxWidth: 260 }}>{row.reactionDescription}</TableCell>
                          <TableCell>
                            <Badge variant={statusTone(row.severity)}>{row.severity}</Badge>
                            <div style={{ fontSize: 12 }}>{row.seriousness}</div>
                          </TableCell>
                          <TableCell style={{ fontSize: 12 }}>{row.reporterName}</TableCell>
                          <TableCell>
                            <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                          </TableCell>
                          <TableCell style={{ fontSize: 12 }}>{row.pvpiReference || '-'}</TableCell>
                          <TableCell>
                            <Can anyOf="pharmacyops:write:case">
                              <Select
                                aria-label={`Status for ${row.drugName}`}
                                value={row.status}
                                disabled={busy}
                                onChange={(e) => updateStatus('adr', row.id, e.target.value)}
                              >
                                {ADR_STATUSES.map((s) => (
                                  <option key={s} value={s}>
                                    {s}
                                  </option>
                                ))}
                              </Select>
                            </Can>
                          </TableCell>
                        </TableRow>
                      ))
                    )}
                  </TableBody>
                </Table>
              </ContentPanel>
            </Stack>
          </TabsContent>

          <TabsContent value="recalls" style={{ paddingTop: 16 }}>
            <Stack gap={12}>
              <Can anyOf="pharmacyops:write:case">
                <div>
                  <Button size="sm" onClick={() => openModal('recall')}>
                    New recall
                  </Button>
                </div>
              </Can>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Drug / batch</TableHead>
                      <TableHead>Manufacturer</TableHead>
                      <TableHead>Class</TableHead>
                      <TableHead>Reason</TableHead>
                      <TableHead>Affected / recovered</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Actions</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {recalls.length === 0 ? (
                      <TableRow>
                        <TableCell>No drug recalls yet.</TableCell>
                      </TableRow>
                    ) : (
                      recalls.map((row) => (
                        <TableRow key={row.id}>
                          <TableCell>
                            <div style={{ fontWeight: 600 }}>{row.drugName}</div>
                            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{row.batchNumber || '-'}</div>
                          </TableCell>
                          <TableCell style={{ fontSize: 12 }}>{row.manufacturer || '-'}</TableCell>
                          <TableCell>
                            <Badge variant={statusTone(row.recallClass)}>{row.recallClass}</Badge>
                          </TableCell>
                          <TableCell>{row.reason || '-'}</TableCell>
                          <TableCell style={{ fontSize: 12 }}>
                            {row.recoveredQuantity} / {row.affectedQuantity}
                          </TableCell>
                          <TableCell>
                            <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                          </TableCell>
                          <TableCell>
                            <Can anyOf="pharmacyops:write:case">
                              <Select
                                aria-label={`Status for ${row.drugName}`}
                                value={row.status}
                                disabled={busy}
                                onChange={(e) => updateStatus('recalls', row.id, e.target.value)}
                              >
                                {RECALL_STATUSES.map((s) => (
                                  <option key={s} value={s}>
                                    {s}
                                  </option>
                                ))}
                              </Select>
                            </Can>
                          </TableCell>
                        </TableRow>
                      ))
                    )}
                  </TableBody>
                </Table>
              </ContentPanel>
            </Stack>
          </TabsContent>

          <TabsContent value="quarantine" style={{ paddingTop: 16 }}>
            <Stack gap={12}>
              <Can anyOf="pharmacyops:write:case">
                <div>
                  <Button size="sm" onClick={() => openModal('quarantine')}>
                    Quarantine stock
                  </Button>
                </div>
              </Can>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Drug / batch</TableHead>
                      <TableHead>Expiry</TableHead>
                      <TableHead>Quantity</TableHead>
                      <TableHead>Location</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Action date</TableHead>
                      <TableHead>Actions</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {quarantine.length === 0 ? (
                      <TableRow>
                        <TableCell>No quarantined stock yet.</TableCell>
                      </TableRow>
                    ) : (
                      quarantine.map((row) => (
                        <TableRow key={row.id}>
                          <TableCell>
                            <div style={{ fontWeight: 600 }}>{row.drugName}</div>
                            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{row.batchNumber || '-'}</div>
                          </TableCell>
                          <TableCell style={{ fontSize: 12 }}>{row.expiryDate || '-'}</TableCell>
                          <TableCell>{row.quantity}</TableCell>
                          <TableCell style={{ fontSize: 12 }}>{row.location || '-'}</TableCell>
                          <TableCell>
                            <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                          </TableCell>
                          <TableCell style={{ fontSize: 12 }}>{row.actionDate || '-'}</TableCell>
                          <TableCell>
                            <Can anyOf="pharmacyops:write:case">
                              <Select
                                aria-label={`Status for ${row.drugName}`}
                                value={row.status}
                                disabled={busy}
                                onChange={(e) => updateStatus('quarantine', row.id, e.target.value)}
                              >
                                {QUARANTINE_STATUSES.map((s) => (
                                  <option key={s} value={s}>
                                    {s}
                                  </option>
                                ))}
                              </Select>
                            </Can>
                          </TableCell>
                        </TableRow>
                      ))
                    )}
                  </TableBody>
                </Table>
              </ContentPanel>
            </Stack>
          </TabsContent>

          <TabsContent value="audits" style={{ paddingTop: 16 }}>
            <Stack gap={12}>
              <Can anyOf="pharmacyops:write:case">
                <div>
                  <Button size="sm" onClick={() => openModal('audit')}>
                    New audit
                  </Button>
                </div>
              </Can>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Register</TableHead>
                      <TableHead>Audit date</TableHead>
                      <TableHead>Opening</TableHead>
                      <TableHead>Received</TableHead>
                      <TableHead>Dispensed</TableHead>
                      <TableHead>Closing</TableHead>
                      <TableHead>Variance</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Actions</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {audits.length === 0 ? (
                      <TableRow>
                        <TableCell>No controlled substance audits yet.</TableCell>
                      </TableRow>
                    ) : (
                      audits.map((row) => (
                        <TableRow key={row.id}>
                          <TableCell>
                            <Badge variant="information">{row.registerType}</Badge>
                          </TableCell>
                          <TableCell style={{ fontSize: 12 }}>{row.auditDate}</TableCell>
                          <TableCell>{row.openingBalance}</TableCell>
                          <TableCell>{row.receivedQty}</TableCell>
                          <TableCell>{row.dispensedQty}</TableCell>
                          <TableCell>{row.closingBalance}</TableCell>
                          <TableCell>
                            <Badge variant={row.variance === 0 ? 'success' : 'critical'}>{row.variance}</Badge>
                          </TableCell>
                          <TableCell>
                            <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                          </TableCell>
                          <TableCell>
                            <Can anyOf="pharmacyops:manage:regulatory">
                              <Select
                                aria-label={`Status for ${row.registerType} ${row.auditDate}`}
                                value={row.status}
                                disabled={busy}
                                onChange={(e) => updateStatus('controlled-audits', row.id, e.target.value)}
                              >
                                {AUDIT_STATUSES.map((s) => (
                                  <option key={s} value={s}>
                                    {s}
                                  </option>
                                ))}
                              </Select>
                            </Can>
                          </TableCell>
                        </TableRow>
                      ))
                    )}
                  </TableBody>
                </Table>
              </ContentPanel>
            </Stack>
          </TabsContent>

          <TabsContent value="substitutions" style={{ paddingTop: 16 }}>
            <Stack gap={12}>
              <Can anyOf="pharmacyops:write:case">
                <div>
                  <Button size="sm" onClick={() => openModal('substitution')}>
                    New substitution
                  </Button>
                </div>
              </Can>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Prescribed</TableHead>
                      <TableHead>Substituted</TableHead>
                      <TableHead>Jan Aushadhi</TableHead>
                      <TableHead>Price saved (INR)</TableHead>
                      <TableHead>Doctor approval</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Actions</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {substitutions.length === 0 ? (
                      <TableRow>
                        <TableCell>No generic substitutions yet.</TableCell>
                      </TableRow>
                    ) : (
                      substitutions.map((row) => (
                        <TableRow key={row.id}>
                          <TableCell>{row.prescribedDrug}</TableCell>
                          <TableCell>{row.substitutedDrug}</TableCell>
                          <TableCell>{row.janAushadhi ? <Badge variant="success">Jan Aushadhi</Badge> : '-'}</TableCell>
                          <TableCell>{row.priceSavedInr}</TableCell>
                          <TableCell>{row.doctorApproval ? 'Approved' : 'Pending'}</TableCell>
                          <TableCell>
                            <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                          </TableCell>
                          <TableCell>
                            <Can anyOf="pharmacyops:write:case">
                              <Select
                                aria-label={`Status for ${row.substitutedDrug}`}
                                value={row.status}
                                disabled={busy}
                                onChange={(e) => updateStatus('substitutions', row.id, e.target.value)}
                              >
                                {SUBSTITUTION_STATUSES.map((s) => (
                                  <option key={s} value={s}>
                                    {s}
                                  </option>
                                ))}
                              </Select>
                            </Can>
                          </TableCell>
                        </TableRow>
                      ))
                    )}
                  </TableBody>
                </Table>
              </ContentPanel>
            </Stack>
          </TabsContent>

          <TabsContent value="coldchain" style={{ paddingTop: 16 }}>
            <Stack gap={12}>
              <Can anyOf="pharmacyops:write:case">
                <div>
                  <Button size="sm" onClick={() => openModal('coldchain')}>
                    Record log
                  </Button>
                </div>
              </Can>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Location</TableHead>
                      <TableHead>Equipment</TableHead>
                      <TableHead>Temperature</TableHead>
                      <TableHead>Range</TableHead>
                      <TableHead>Recorded</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Corrective action</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {coldChain.length === 0 ? (
                      <TableRow>
                        <TableCell>No cold-chain logs yet.</TableCell>
                      </TableRow>
                    ) : (
                      coldChain.map((row) => (
                        <TableRow key={row.id}>
                          <TableCell>{row.location}</TableCell>
                          <TableCell>{row.equipmentName}</TableCell>
                          <TableCell>{row.temperatureC}°C</TableCell>
                          <TableCell style={{ fontSize: 12 }}>
                            {row.minC}–{row.maxC}°C
                          </TableCell>
                          <TableCell style={{ fontSize: 12 }}>
                            {row.recordedAt ? new Date(row.recordedAt).toLocaleString() : '-'}
                          </TableCell>
                          <TableCell>
                            <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                          </TableCell>
                          <TableCell>{row.correctiveAction || '-'}</TableCell>
                        </TableRow>
                      ))
                    )}
                  </TableBody>
                </Table>
              </ContentPanel>
            </Stack>
          </TabsContent>
        </Tabs>
      </Stack>

      <Modal
        open={modal !== null}
        onClose={() => setModal(null)}
        title={modal ? modalTitle[modal] : ''}
        footer={
          <>
            <Button variant="outline" onClick={() => setModal(null)}>
              Cancel
            </Button>
            <Button disabled={submitDisabled()} onClick={submit}>
              {modal ? modalSubmitLabel[modal] : 'Save'}
            </Button>
          </>
        }
      >
        {modal === 'adr' ? (
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12 }}>
            <PatientPicker
              apiFetch={apiFetch}
              value={form.patientId ?? ''}
              onChange={(patientId) => setField('patientId', patientId)}
            />
            <Field label="Drug name">
              <Input value={form.drugName ?? ''} onChange={(e) => setField('drugName', e.target.value)} />
            </Field>
            <Field label="Batch number">
              <Input value={form.batchNumber ?? ''} onChange={(e) => setField('batchNumber', e.target.value)} />
            </Field>
            <Field label="Reporter name">
              <Input value={form.reporterName ?? ''} onChange={(e) => setField('reporterName', e.target.value)} />
            </Field>
            <Field label="Severity">
              <Select aria-label="Severity" value={form.severity} onChange={(e) => setField('severity', e.target.value)}>
                {ADR_SEVERITIES.map((s) => (
                  <option key={s} value={s}>
                    {s}
                  </option>
                ))}
              </Select>
            </Field>
            <Field label="Seriousness">
              <Select aria-label="Seriousness" value={form.seriousness} onChange={(e) => setField('seriousness', e.target.value)}>
                {ADR_SERIOUSNESS.map((s) => (
                  <option key={s} value={s}>
                    {s}
                  </option>
                ))}
              </Select>
            </Field>
            <div style={{ gridColumn: '1 / -1' }}>
              <Field label="Reaction description">
                <Textarea rows={2} value={form.reactionDescription ?? ''} onChange={(e) => setField('reactionDescription', e.target.value)} />
              </Field>
            </div>
            <div style={{ gridColumn: '1 / -1' }}>
              <Field label="Notes">
                <Textarea rows={2} value={form.notes ?? ''} onChange={(e) => setField('notes', e.target.value)} />
              </Field>
            </div>
          </div>
        ) : null}

        {modal === 'recall' ? (
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12 }}>
            <Field label="Drug name">
              <Input value={form.drugName ?? ''} onChange={(e) => setField('drugName', e.target.value)} />
            </Field>
            <Field label="Batch number">
              <Input value={form.batchNumber ?? ''} onChange={(e) => setField('batchNumber', e.target.value)} />
            </Field>
            <Field label="Manufacturer">
              <Input value={form.manufacturer ?? ''} onChange={(e) => setField('manufacturer', e.target.value)} />
            </Field>
            <Field label="Recall class">
              <Select aria-label="Recall class" value={form.recallClass} onChange={(e) => setField('recallClass', e.target.value)}>
                {RECALL_CLASSES.map((c) => (
                  <option key={c} value={c}>
                    {c}
                  </option>
                ))}
              </Select>
            </Field>
            <Field label="Affected quantity">
              <Input type="number" value={form.affectedQuantity ?? ''} onChange={(e) => setField('affectedQuantity', e.target.value)} />
            </Field>
            <Field label="Reason">
              <Input value={form.reason ?? ''} onChange={(e) => setField('reason', e.target.value)} />
            </Field>
            <div style={{ gridColumn: '1 / -1' }}>
              <Field label="Notes">
                <Textarea rows={2} value={form.notes ?? ''} onChange={(e) => setField('notes', e.target.value)} />
              </Field>
            </div>
          </div>
        ) : null}

        {modal === 'quarantine' ? (
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12 }}>
            <Field label="Drug name">
              <Input value={form.drugName ?? ''} onChange={(e) => setField('drugName', e.target.value)} />
            </Field>
            <Field label="Batch number">
              <Input value={form.batchNumber ?? ''} onChange={(e) => setField('batchNumber', e.target.value)} />
            </Field>
            <Field label="Expiry date">
              <Input type="date" value={form.expiryDate ?? ''} onChange={(e) => setField('expiryDate', e.target.value)} />
            </Field>
            <Field label="Quantity">
              <Input type="number" value={form.quantity ?? ''} onChange={(e) => setField('quantity', e.target.value)} />
            </Field>
            <Field label="Location">
              <Input value={form.location ?? ''} onChange={(e) => setField('location', e.target.value)} />
            </Field>
            <Field label="Notes">
              <Textarea rows={2} value={form.notes ?? ''} onChange={(e) => setField('notes', e.target.value)} />
            </Field>
          </div>
        ) : null}

        {modal === 'audit' ? (
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12 }}>
            <Field label="Register type">
              <Select aria-label="Register type" value={form.registerType} onChange={(e) => setField('registerType', e.target.value)}>
                {REGISTER_TYPES.map((r) => (
                  <option key={r} value={r}>
                    {r}
                  </option>
                ))}
              </Select>
            </Field>
            <Field label="Audit date">
              <Input type="date" value={form.auditDate ?? ''} onChange={(e) => setField('auditDate', e.target.value)} />
            </Field>
            <Field label="Opening balance">
              <Input type="number" value={form.openingBalance ?? ''} onChange={(e) => setField('openingBalance', e.target.value)} />
            </Field>
            <Field label="Received quantity">
              <Input type="number" value={form.receivedQty ?? ''} onChange={(e) => setField('receivedQty', e.target.value)} />
            </Field>
            <Field label="Dispensed quantity">
              <Input type="number" value={form.dispensedQty ?? ''} onChange={(e) => setField('dispensedQty', e.target.value)} />
            </Field>
            <Field label="Closing balance">
              <Input type="number" value={form.closingBalance ?? ''} onChange={(e) => setField('closingBalance', e.target.value)} />
            </Field>
            <div style={{ gridColumn: '1 / -1' }}>
              <Field label="Notes">
                <Textarea rows={2} value={form.notes ?? ''} onChange={(e) => setField('notes', e.target.value)} />
              </Field>
            </div>
          </div>
        ) : null}

        {modal === 'substitution' ? (
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12 }}>
            <PatientPicker
              apiFetch={apiFetch}
              value={form.patientId ?? ''}
              onChange={(patientId) => setField('patientId', patientId)}
            />
            <Field label="Prescribed drug">
              <Input value={form.prescribedDrug ?? ''} onChange={(e) => setField('prescribedDrug', e.target.value)} />
            </Field>
            <Field label="Substituted drug">
              <Input value={form.substitutedDrug ?? ''} onChange={(e) => setField('substitutedDrug', e.target.value)} />
            </Field>
            <Field label="Price saved (INR)">
              <Input type="number" value={form.priceSavedInr ?? ''} onChange={(e) => setField('priceSavedInr', e.target.value)} />
            </Field>
            <div style={{ display: 'flex', gap: 16, alignItems: 'center' }}>
              <Checkbox
                label="Jan Aushadhi"
                checked={form.janAushadhi === 'true'}
                onCheckedChange={(checked) => setField('janAushadhi', checked ? 'true' : 'false')}
              />
              <Checkbox
                label="Doctor approval"
                checked={form.doctorApproval === 'true'}
                onCheckedChange={(checked) => setField('doctorApproval', checked ? 'true' : 'false')}
              />
            </div>
            <div style={{ gridColumn: '1 / -1' }}>
              <Field label="Notes">
                <Textarea rows={2} value={form.notes ?? ''} onChange={(e) => setField('notes', e.target.value)} />
              </Field>
            </div>
          </div>
        ) : null}

        {modal === 'coldchain' ? (
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12 }}>
            <Field label="Location">
              <Input value={form.location ?? ''} onChange={(e) => setField('location', e.target.value)} />
            </Field>
            <Field label="Equipment name">
              <Input value={form.equipmentName ?? ''} onChange={(e) => setField('equipmentName', e.target.value)} />
            </Field>
            <Field label="Temperature (°C)">
              <Input type="number" value={form.temperatureC ?? ''} onChange={(e) => setField('temperatureC', e.target.value)} />
            </Field>
            <Field label="Min (°C)">
              <Input type="number" value={form.minC ?? ''} onChange={(e) => setField('minC', e.target.value)} />
            </Field>
            <Field label="Max (°C)">
              <Input type="number" value={form.maxC ?? ''} onChange={(e) => setField('maxC', e.target.value)} />
            </Field>
            <Field label="Corrective action">
              <Input value={form.correctiveAction ?? ''} onChange={(e) => setField('correctiveAction', e.target.value)} />
            </Field>
            <div style={{ gridColumn: '1 / -1' }}>
              <Field label="Notes">
                <Textarea rows={2} value={form.notes ?? ''} onChange={(e) => setField('notes', e.target.value)} />
              </Field>
            </div>
          </div>
        ) : null}
      </Modal>
    </div>
  );
}
