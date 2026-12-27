'use client';

import { useCallback, useEffect, useMemo, useState } from 'react';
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
import { useOptionalAuth } from '@squamed/auth';
import { Can } from '@/components/can';
import { EntityPicker } from '@/components/ux/entity-picker';
import type { PickerOption } from '@/components/pickers/types';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

interface TransplantCase {
  id: string;
  hospitalId?: string | null;
  patientId: string;
  donorPatientId?: string | null;
  caseNumber: string;
  organType: string;
  caseType: string;
  status: string;
  nottoReference?: string | null;
  brainDeathCertified: boolean;
  brainDeathCertifiedAt?: string | null;
  transplantDate?: string | null;
  surgeonName?: string | null;
  coordinatorName?: string | null;
  hlaMatching?: string | null;
  crossmatchResult?: string | null;
  notes?: string | null;
}

interface WorkupStep {
  id: string;
  transplantCaseId: string;
  stepCode: string;
  stepName: string;
  status: string;
  completedAt?: string | null;
  notes?: string | null;
}

interface ImmunosuppressionPlan {
  id: string;
  transplantCaseId: string;
  drugName: string;
  dose?: string | null;
  frequency?: string | null;
  startDate?: string | null;
  endDate?: string | null;
  status: string;
  notes?: string | null;
}

interface FollowupVisit {
  id: string;
  transplantCaseId: string;
  patientId: string;
  visitDate: string;
  creatinine?: number | null;
  egfr?: number | null;
  tacrolimusLevel?: number | null;
  bpSystolic?: number | null;
  bpDiastolic?: number | null;
  rejectionEpisode: boolean;
  infection: boolean;
  notes?: string | null;
}

interface TransplantSummary {
  totalCases: number;
  byStatus: Record<string, number>;
  byOrgan: Record<string, number>;
  activeImmunosuppression: number;
  pendingWorkup: number;
}

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
type TabKey = 'cases' | 'workup' | 'plans' | 'followups';

function PatientPicker({
  apiFetch,
  label = 'Patient',
  value,
  onChange,
}: {
  apiFetch: ApiFetch;
  label?: string;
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
      label={label}
      value={selected}
      onChange={(option) => {
        setSelected(option);
        onChange(option?.id ?? '');
      }}
    />
  );
}

const ORGAN_TYPES = ['KIDNEY', 'LIVER', 'HEART', 'LUNG', 'CORNEA', 'PANCREAS', 'BONE_MARROW', 'OTHER'];
const CASE_TYPES = ['LIVING_DONOR', 'DECEASED_DONOR'];
const CASE_STATUSES = ['WORKUP', 'APPROVED', 'WAITING', 'SCHEDULED', 'TRANSPLANTED', 'FOLLOW_UP', 'CANCELLED'];

function hasPermission(permissions: string[], required: string): boolean {
  if (permissions.length === 0) return true;
  const requiredParts = required.split(':');
  return permissions.some((granted) => {
    if (granted === required) return true;
    const grantedParts = granted.split(':');
    if (grantedParts.length < 2 || requiredParts.length < 2) return false;
    if (grantedParts[0] !== '*' && grantedParts[0] !== requiredParts[0]) return false;
    if (grantedParts[1] !== '*' && grantedParts[1] !== requiredParts[1]) return false;
    if (
      grantedParts.length > 2 &&
      requiredParts.length > 2 &&
      grantedParts[2] !== '*' &&
      grantedParts[2] !== requiredParts[2]
    ) {
      return false;
    }
    return true;
  });
}

function statusTone(status: string): BadgeVariant {
  switch (status) {
    case 'TRANSPLANTED':
      return 'success';
    case 'FOLLOW_UP':
      return 'information';
    case 'WAITING':
    case 'SCHEDULED':
      return 'warning';
    case 'CANCELLED':
      return 'critical';
    default:
      return 'neutral';
  }
}

function todayIso(): string {
  const now = new Date();
  const pad = (v: number) => String(v).padStart(2, '0');
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
}

const emptyCaseForm = {
  patientId: '',
  donorPatientId: '',
  organType: 'KIDNEY',
  caseType: 'LIVING_DONOR',
  surgeonName: '',
  coordinatorName: '',
  hlaMatching: '',
  crossmatchResult: '',
  nottoReference: '',
  notes: '',
};

const emptyPlanForm = {
  caseId: '',
  drugName: '',
  dose: '',
  frequency: '',
  startDate: '',
  endDate: '',
  notes: '',
};

export function TransplantWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const auth = useOptionalAuth();
  const permissions = auth?.user?.permissions ?? [];
  const canWriteCase = hasPermission(permissions, 'transplant:write:case');
  const [tab, setTab] = useState<TabKey>('cases');
  const [summary, setSummary] = useState<TransplantSummary | null>(null);
  const [cases, setCases] = useState<TransplantCase[]>([]);
  const [workup, setWorkup] = useState<WorkupStep[]>([]);
  const [plans, setPlans] = useState<ImmunosuppressionPlan[]>([]);
  const [followups, setFollowups] = useState<FollowupVisit[]>([]);
  const [statusFilter, setStatusFilter] = useState('');
  const [organFilter, setOrganFilter] = useState('');
  const [caseFilter, setCaseFilter] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const [caseModalOpen, setCaseModalOpen] = useState(false);
  const [caseForm, setCaseForm] = useState(emptyCaseForm);
  const [nottoCase, setNottoCase] = useState<TransplantCase | null>(null);
  const [nottoReference, setNottoReference] = useState('');
  const [brainDeathCertified, setBrainDeathCertified] = useState(false);
  const [planModalOpen, setPlanModalOpen] = useState(false);
  const [planForm, setPlanForm] = useState(emptyPlanForm);
  const [followupModalOpen, setFollowupModalOpen] = useState(false);
  const [followupForm, setFollowupForm] = useState({
    caseId: '',
    visitDate: todayIso(),
    creatinine: '',
    egfr: '',
    tacrolimusLevel: '',
    bpSystolic: '',
    bpDiastolic: '',
    rejectionEpisode: false,
    infection: false,
    notes: '',
  });

  const load = useCallback(async () => {
    try {
      const caseQuery = new URLSearchParams();
      if (statusFilter) caseQuery.set('status', statusFilter);
      if (organFilter) caseQuery.set('organType', organFilter);
      const caseQs = caseQuery.toString();
      const caseIdQs = caseFilter ? `?caseId=${encodeURIComponent(caseFilter)}` : '';
      const [s, c, w, p, f] = await Promise.all([
        apiFetch<TransplantSummary>('/transplant/summary'),
        apiFetch<TransplantCase[]>(`/transplant/cases${caseQs ? `?${caseQs}` : ''}`),
        apiFetch<WorkupStep[]>(`/transplant/workup${caseIdQs}`),
        apiFetch<ImmunosuppressionPlan[]>(`/transplant/plans${caseIdQs}`),
        apiFetch<FollowupVisit[]>(`/transplant/followups${caseIdQs}`),
      ]);
      setSummary(s ?? null);
      setCases(Array.isArray(c) ? c : []);
      setWorkup(Array.isArray(w) ? w : []);
      setPlans(Array.isArray(p) ? p : []);
      setFollowups(Array.isArray(f) ? f : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load transplant registry');
    }
  }, [apiFetch, statusFilter, organFilter, caseFilter]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['transplant'], load);

  const caseNumbers = useMemo(() => {
    const map = new Map<string, string>();
    cases.forEach((c) => map.set(c.id, c.caseNumber));
    return map;
  }, [cases]);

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

  function openCaseModal() {
    setCaseForm(emptyCaseForm);
    setCaseModalOpen(true);
  }

  function submitCase() {
    const body = {
      patientId: caseForm.patientId.trim(),
      ...(caseForm.donorPatientId.trim() ? { donorPatientId: caseForm.donorPatientId.trim() } : {}),
      organType: caseForm.organType,
      caseType: caseForm.caseType,
      ...(caseForm.surgeonName.trim() ? { surgeonName: caseForm.surgeonName.trim() } : {}),
      ...(caseForm.coordinatorName.trim() ? { coordinatorName: caseForm.coordinatorName.trim() } : {}),
      ...(caseForm.hlaMatching.trim() ? { hlaMatching: caseForm.hlaMatching.trim() } : {}),
      ...(caseForm.crossmatchResult.trim() ? { crossmatchResult: caseForm.crossmatchResult.trim() } : {}),
      ...(caseForm.nottoReference.trim() ? { nottoReference: caseForm.nottoReference.trim() } : {}),
      ...(caseForm.notes.trim() ? { notes: caseForm.notes.trim() } : {}),
    };
    void run(async () => {
      await apiFetch('/transplant/cases', { method: 'POST', body: JSON.stringify(body) });
      setCaseModalOpen(false);
    }, 'Transplant case created');
  }

  function updateStatus(caseId: string, status: string) {
    void run(
      () => apiFetch(`/transplant/cases/${caseId}/status`, { method: 'PATCH', body: JSON.stringify({ status }) }),
      `Case status updated to ${status}`,
    );
  }

  function openNottoModal(c: TransplantCase) {
    setNottoCase(c);
    setNottoReference(c.nottoReference ?? '');
    setBrainDeathCertified(c.brainDeathCertified);
  }

  function submitNotto() {
    if (!nottoCase) return;
    const body = {
      nottoReference: nottoReference.trim() || null,
      brainDeathCertified,
    };
    void run(async () => {
      await apiFetch(`/transplant/cases/${nottoCase.id}/notto`, { method: 'PATCH', body: JSON.stringify(body) });
      setNottoCase(null);
    }, 'NOTTO details saved');
  }

  function toggleWorkup(step: WorkupStep, completed: boolean) {
    const status = completed ? 'COMPLETED' : 'PENDING';
    void run(
      () => apiFetch(`/transplant/workup/${step.id}`, { method: 'PATCH', body: JSON.stringify({ status }) }),
      `${step.stepName} marked ${status.toLowerCase()}`,
    );
  }

  function openPlanModal() {
    setPlanForm({ ...emptyPlanForm, caseId: caseFilter || cases[0]?.id || '' });
    setPlanModalOpen(true);
  }

  function submitPlan() {
    const body = {
      caseId: planForm.caseId,
      drugName: planForm.drugName.trim(),
      ...(planForm.dose.trim() ? { dose: planForm.dose.trim() } : {}),
      ...(planForm.frequency.trim() ? { frequency: planForm.frequency.trim() } : {}),
      ...(planForm.startDate ? { startDate: planForm.startDate } : {}),
      ...(planForm.endDate ? { endDate: planForm.endDate } : {}),
      ...(planForm.notes.trim() ? { notes: planForm.notes.trim() } : {}),
    };
    void run(async () => {
      await apiFetch('/transplant/plans', { method: 'POST', body: JSON.stringify(body) });
      setPlanModalOpen(false);
    }, 'Immunosuppression plan created');
  }

  function stopPlan(planId: string) {
    void run(
      () => apiFetch(`/transplant/plans/${planId}/status`, { method: 'PATCH', body: JSON.stringify({ status: 'STOPPED' }) }),
      'Immunosuppression plan stopped',
    );
  }

  function openFollowupModal() {
    setFollowupForm({
      caseId: caseFilter || cases[0]?.id || '',
      visitDate: todayIso(),
      creatinine: '',
      egfr: '',
      tacrolimusLevel: '',
      bpSystolic: '',
      bpDiastolic: '',
      rejectionEpisode: false,
      infection: false,
      notes: '',
    });
    setFollowupModalOpen(true);
  }

  function submitFollowup() {
    const num = (v: string) => (v.trim() === '' ? undefined : Number(v));
    const body = {
      caseId: followupForm.caseId,
      visitDate: followupForm.visitDate,
      ...(num(followupForm.creatinine) !== undefined ? { creatinine: num(followupForm.creatinine) } : {}),
      ...(num(followupForm.egfr) !== undefined ? { egfr: num(followupForm.egfr) } : {}),
      ...(num(followupForm.tacrolimusLevel) !== undefined ? { tacrolimusLevel: num(followupForm.tacrolimusLevel) } : {}),
      ...(num(followupForm.bpSystolic) !== undefined ? { bpSystolic: num(followupForm.bpSystolic) } : {}),
      ...(num(followupForm.bpDiastolic) !== undefined ? { bpDiastolic: num(followupForm.bpDiastolic) } : {}),
      rejectionEpisode: followupForm.rejectionEpisode,
      infection: followupForm.infection,
      ...(followupForm.notes.trim() ? { notes: followupForm.notes.trim() } : {}),
    };
    void run(async () => {
      await apiFetch('/transplant/followups', { method: 'POST', body: JSON.stringify(body) });
      setFollowupModalOpen(false);
    }, 'Follow-up visit recorded');
  }

  const caseOptions = (
    <>
      <option value="">All cases</option>
      {cases.map((c) => (
        <option key={c.id} value={c.id}>
          {c.caseNumber}
        </option>
      ))}
    </>
  );

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Transplant & Organ Donation')}
        description="Transplant case registry, donor workup checklist, immunosuppression plans and post-transplant follow-up."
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
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Total cases</div>
              <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.totalCases ?? 0}</div>
            </div>
            <div>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Workup</div>
              <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.byStatus?.WORKUP ?? 0}</div>
            </div>
            <div>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Waiting</div>
              <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.byStatus?.WAITING ?? 0}</div>
            </div>
            <div>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Transplanted</div>
              <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.byStatus?.TRANSPLANTED ?? 0}</div>
            </div>
            <div>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Active immunosuppression</div>
              <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.activeImmunosuppression ?? 0}</div>
            </div>
            <div>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Pending workup</div>
              <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.pendingWorkup ?? 0}</div>
            </div>
          </div>
        </ContentPanel>

        <Tabs value={tab} onValueChange={(v) => setTab(v as TabKey)}>
          <TabsList>
            <TabsTrigger value="cases">Cases</TabsTrigger>
            <TabsTrigger value="workup">Workup</TabsTrigger>
            <TabsTrigger value="plans">Immunosuppression</TabsTrigger>
            <TabsTrigger value="followups">Follow-up</TabsTrigger>
          </TabsList>

          <TabsContent value="cases" style={{ paddingTop: 16 }}>
            <Stack gap={12}>
              <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
                <div style={{ width: 180 }}>
                  <Select aria-label="Status filter" value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
                    <option value="">All statuses</option>
                    {CASE_STATUSES.map((s) => (
                      <option key={s} value={s}>
                        {s}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 180 }}>
                  <Select aria-label="Organ filter" value={organFilter} onChange={(e) => setOrganFilter(e.target.value)}>
                    <option value="">All organs</option>
                    {ORGAN_TYPES.map((o) => (
                      <option key={o} value={o}>
                        {o}
                      </option>
                    ))}
                  </Select>
                </div>
                <Can anyOf="transplant:write:case">
                  <Button size="sm" onClick={openCaseModal}>
                    New case
                  </Button>
                </Can>
              </div>

              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Case</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Organ</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>NOTTO / brain death</TableHead>
                      <TableHead>Actions</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {cases.length === 0 ? (
                      <TableRow>
                        <TableCell>No transplant cases yet.</TableCell>
                      </TableRow>
                    ) : (
                      cases.map((c) => (
                        <TableRow key={c.id}>
                          <TableCell>
                            <div style={{ fontWeight: 600 }}>{c.caseNumber}</div>
                            {c.transplantDate ? <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Transplant {c.transplantDate}</div> : null}
                          </TableCell>
                          <TableCell style={{ fontSize: 12 }}>{c.patientId}</TableCell>
                          <TableCell>
                            <Badge variant="information">{c.organType}</Badge>
                          </TableCell>
                          <TableCell style={{ fontSize: 12 }}>{c.caseType}</TableCell>
                          <TableCell>
                            {canWriteCase ? (
                              <Can anyOf="transplant:write:case">
                                <Select
                                  aria-label={`Status for ${c.caseNumber}`}
                                  value={c.status}
                                  disabled={busy}
                                  onChange={(e) => updateStatus(c.id, e.target.value)}
                                >
                                  {CASE_STATUSES.map((s) => (
                                    <option key={s} value={s}>
                                      {s}
                                    </option>
                                  ))}
                                </Select>
                              </Can>
                            ) : (
                              <Badge variant={statusTone(c.status)}>{c.status}</Badge>
                            )}
                          </TableCell>
                          <TableCell style={{ fontSize: 12 }}>
                            <div>{c.nottoReference || '-'}</div>
                            {c.brainDeathCertified ? <Badge variant="warning">Brain death certified</Badge> : null}
                          </TableCell>
                          <TableCell>
                            <Can anyOf="transplant:manage:registry">
                              <Button variant="outline" size="sm" onClick={() => openNottoModal(c)}>
                                NOTTO
                              </Button>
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

          <TabsContent value="workup" style={{ paddingTop: 16 }}>
            <Stack gap={12}>
              <div style={{ width: 220 }}>
                <Select aria-label="Filter workup by case" value={caseFilter} onChange={(e) => setCaseFilter(e.target.value)}>
                  {caseOptions}
                </Select>
              </div>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Case</TableHead>
                      <TableHead>Step</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Completed</TableHead>
                      <TableHead>Done</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {workup.length === 0 ? (
                      <TableRow>
                        <TableCell>No donor workup steps yet.</TableCell>
                      </TableRow>
                    ) : (
                      workup.map((step) => (
                        <TableRow key={step.id}>
                          <TableCell style={{ fontSize: 12 }}>{caseNumbers.get(step.transplantCaseId) ?? step.transplantCaseId}</TableCell>
                          <TableCell>{step.stepName}</TableCell>
                          <TableCell>
                            <Badge variant={step.status === 'COMPLETED' ? 'success' : step.status === 'NOT_APPLICABLE' ? 'neutral' : 'warning'}>
                              {step.status}
                            </Badge>
                          </TableCell>
                          <TableCell style={{ fontSize: 12 }}>
                            {step.completedAt ? new Date(step.completedAt).toLocaleString() : '-'}
                          </TableCell>
                          <TableCell>
                            {canWriteCase ? (
                              <Can anyOf="transplant:write:case">
                                <Checkbox
                                  aria-label={`Toggle ${step.stepName}`}
                                  checked={step.status === 'COMPLETED'}
                                  disabled={busy}
                                  onCheckedChange={(checked) => toggleWorkup(step, checked)}
                                />
                              </Can>
                            ) : (
                              <span style={{ fontSize: 12 }}>{step.status === 'COMPLETED' ? 'done' : 'pending'}</span>
                            )}
                          </TableCell>
                        </TableRow>
                      ))
                    )}
                  </TableBody>
                </Table>
              </ContentPanel>
            </Stack>
          </TabsContent>

          <TabsContent value="plans" style={{ paddingTop: 16 }}>
            <Stack gap={12}>
              <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                <div style={{ width: 220 }}>
                  <Select aria-label="Filter plans by case" value={caseFilter} onChange={(e) => setCaseFilter(e.target.value)}>
                    {caseOptions}
                  </Select>
                </div>
                <Can anyOf="transplant:write:case">
                  <Button size="sm" onClick={openPlanModal}>
                    New plan
                  </Button>
                </Can>
              </div>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Case</TableHead>
                      <TableHead>Drug</TableHead>
                      <TableHead>Dose</TableHead>
                      <TableHead>Frequency</TableHead>
                      <TableHead>Start</TableHead>
                      <TableHead>End</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Actions</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {plans.length === 0 ? (
                      <TableRow>
                        <TableCell>No immunosuppression plans yet.</TableCell>
                      </TableRow>
                    ) : (
                      plans.map((p) => (
                        <TableRow key={p.id}>
                          <TableCell style={{ fontSize: 12 }}>{caseNumbers.get(p.transplantCaseId) ?? p.transplantCaseId}</TableCell>
                          <TableCell>{p.drugName}</TableCell>
                          <TableCell>{p.dose || '-'}</TableCell>
                          <TableCell>{p.frequency || '-'}</TableCell>
                          <TableCell style={{ fontSize: 12 }}>{p.startDate || '-'}</TableCell>
                          <TableCell style={{ fontSize: 12 }}>{p.endDate || '-'}</TableCell>
                          <TableCell>
                            <Badge variant={p.status === 'ACTIVE' ? 'success' : 'neutral'}>{p.status}</Badge>
                          </TableCell>
                          <TableCell>
                            {p.status === 'ACTIVE' ? (
                              <Can anyOf="transplant:write:case">
                                <Button variant="outline" size="sm" disabled={busy} onClick={() => stopPlan(p.id)}>
                                  Stop
                                </Button>
                              </Can>
                            ) : (
                              '-'
                            )}
                          </TableCell>
                        </TableRow>
                      ))
                    )}
                  </TableBody>
                </Table>
              </ContentPanel>
            </Stack>
          </TabsContent>

          <TabsContent value="followups" style={{ paddingTop: 16 }}>
            <Stack gap={12}>
              <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                <div style={{ width: 220 }}>
                  <Select aria-label="Filter follow-ups by case" value={caseFilter} onChange={(e) => setCaseFilter(e.target.value)}>
                    {caseOptions}
                  </Select>
                </div>
                <Can anyOf="transplant:write:case">
                  <Button size="sm" onClick={openFollowupModal}>
                    New follow-up
                  </Button>
                </Can>
              </div>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Case</TableHead>
                      <TableHead>Visit date</TableHead>
                      <TableHead>Creatinine</TableHead>
                      <TableHead>eGFR</TableHead>
                      <TableHead>Tacrolimus</TableHead>
                      <TableHead>BP</TableHead>
                      <TableHead>Flags</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {followups.length === 0 ? (
                      <TableRow>
                        <TableCell>No follow-up visits yet.</TableCell>
                      </TableRow>
                    ) : (
                      followups.map((v) => (
                        <TableRow key={v.id}>
                          <TableCell style={{ fontSize: 12 }}>{caseNumbers.get(v.transplantCaseId) ?? v.transplantCaseId}</TableCell>
                          <TableCell style={{ fontSize: 12 }}>{v.visitDate}</TableCell>
                          <TableCell>{v.creatinine ?? '-'}</TableCell>
                          <TableCell>{v.egfr ?? '-'}</TableCell>
                          <TableCell>{v.tacrolimusLevel ?? '-'}</TableCell>
                          <TableCell>
                            {v.bpSystolic && v.bpDiastolic ? `${v.bpSystolic}/${v.bpDiastolic}` : '-'}
                          </TableCell>
                          <TableCell>
                            <div style={{ display: 'flex', gap: 4, flexWrap: 'wrap' }}>
                              {v.rejectionEpisode ? <Badge variant="critical">Rejection</Badge> : null}
                              {v.infection ? <Badge variant="warning">Infection</Badge> : null}
                              {!v.rejectionEpisode && !v.infection ? '-' : null}
                            </div>
                          </TableCell>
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
        open={caseModalOpen}
        onClose={() => setCaseModalOpen(false)}
        title="New transplant case"
        footer={
          <>
            <Button variant="outline" onClick={() => setCaseModalOpen(false)}>
              Cancel
            </Button>
            <Button disabled={busy || !caseForm.patientId.trim()} onClick={submitCase}>
              Create case
            </Button>
          </>
        }
      >
        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12 }}>
          <PatientPicker
            apiFetch={apiFetch}
            value={caseForm.patientId}
            onChange={(patientId) => setCaseForm({ ...caseForm, patientId })}
          />
          <PatientPicker
            apiFetch={apiFetch}
            label="Donor patient"
            value={caseForm.donorPatientId}
            onChange={(donorPatientId) => setCaseForm({ ...caseForm, donorPatientId })}
          />
          <Field label="Organ type">
            <Select aria-label="Organ type" value={caseForm.organType} onChange={(e) => setCaseForm({ ...caseForm, organType: e.target.value })}>
              {ORGAN_TYPES.map((o) => (
                <option key={o} value={o}>
                  {o}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Case type">
            <Select aria-label="Case type" value={caseForm.caseType} onChange={(e) => setCaseForm({ ...caseForm, caseType: e.target.value })}>
              {CASE_TYPES.map((c) => (
                <option key={c} value={c}>
                  {c}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Surgeon name">
            <Input value={caseForm.surgeonName} onChange={(e) => setCaseForm({ ...caseForm, surgeonName: e.target.value })} />
          </Field>
          <Field label="Coordinator name">
            <Input value={caseForm.coordinatorName} onChange={(e) => setCaseForm({ ...caseForm, coordinatorName: e.target.value })} />
          </Field>
          <Field label="HLA matching">
            <Input value={caseForm.hlaMatching} onChange={(e) => setCaseForm({ ...caseForm, hlaMatching: e.target.value })} />
          </Field>
          <Field label="Crossmatch result">
            <Input value={caseForm.crossmatchResult} onChange={(e) => setCaseForm({ ...caseForm, crossmatchResult: e.target.value })} />
          </Field>
          <Field label="NOTTO reference">
            <Input value={caseForm.nottoReference} onChange={(e) => setCaseForm({ ...caseForm, nottoReference: e.target.value })} />
          </Field>
          <Field label="Notes">
            <Textarea rows={2} value={caseForm.notes} onChange={(e) => setCaseForm({ ...caseForm, notes: e.target.value })} />
          </Field>
        </div>
      </Modal>

      <Modal
        open={nottoCase !== null}
        onClose={() => setNottoCase(null)}
        title="NOTTO / legal details"
        footer={
          <>
            <Button variant="outline" onClick={() => setNottoCase(null)}>
              Cancel
            </Button>
            <Button disabled={busy} onClick={submitNotto}>
              Save NOTTO
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          <Field label="NOTTO reference">
            <Input value={nottoReference} onChange={(e) => setNottoReference(e.target.value)} />
          </Field>
          <Checkbox
            label="Brain death certified"
            checked={brainDeathCertified}
            onCheckedChange={setBrainDeathCertified}
          />
        </Stack>
      </Modal>

      <Modal
        open={planModalOpen}
        onClose={() => setPlanModalOpen(false)}
        title="New immunosuppression plan"
        footer={
          <>
            <Button variant="outline" onClick={() => setPlanModalOpen(false)}>
              Cancel
            </Button>
            <Button disabled={busy || !planForm.caseId || !planForm.drugName.trim()} onClick={submitPlan}>
              Create plan
            </Button>
          </>
        }
      >
        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12 }}>
          <Field label="Case">
            <Select aria-label="Plan case" value={planForm.caseId} onChange={(e) => setPlanForm({ ...planForm, caseId: e.target.value })}>
              <option value="">Select case</option>
              {cases.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.caseNumber}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Drug name">
            <Input value={planForm.drugName} onChange={(e) => setPlanForm({ ...planForm, drugName: e.target.value })} />
          </Field>
          <Field label="Dose">
            <Input value={planForm.dose} onChange={(e) => setPlanForm({ ...planForm, dose: e.target.value })} />
          </Field>
          <Field label="Frequency">
            <Input value={planForm.frequency} onChange={(e) => setPlanForm({ ...planForm, frequency: e.target.value })} />
          </Field>
          <Field label="Start date">
            <Input type="date" value={planForm.startDate} onChange={(e) => setPlanForm({ ...planForm, startDate: e.target.value })} />
          </Field>
          <Field label="End date">
            <Input type="date" value={planForm.endDate} onChange={(e) => setPlanForm({ ...planForm, endDate: e.target.value })} />
          </Field>
          <Field label="Notes">
            <Textarea rows={2} value={planForm.notes} onChange={(e) => setPlanForm({ ...planForm, notes: e.target.value })} />
          </Field>
        </div>
      </Modal>

      <Modal
        open={followupModalOpen}
        onClose={() => setFollowupModalOpen(false)}
        title="New follow-up visit"
        footer={
          <>
            <Button variant="outline" onClick={() => setFollowupModalOpen(false)}>
              Cancel
            </Button>
            <Button disabled={busy || !followupForm.caseId || !followupForm.visitDate} onClick={submitFollowup}>
              Create follow-up
            </Button>
          </>
        }
      >
        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12 }}>
          <Field label="Case">
            <Select aria-label="Follow-up case" value={followupForm.caseId} onChange={(e) => setFollowupForm({ ...followupForm, caseId: e.target.value })}>
              <option value="">Select case</option>
              {cases.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.caseNumber}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Visit date">
            <Input type="date" value={followupForm.visitDate} onChange={(e) => setFollowupForm({ ...followupForm, visitDate: e.target.value })} />
          </Field>
          <Field label="Creatinine">
            <Input type="number" value={followupForm.creatinine} onChange={(e) => setFollowupForm({ ...followupForm, creatinine: e.target.value })} />
          </Field>
          <Field label="eGFR">
            <Input type="number" value={followupForm.egfr} onChange={(e) => setFollowupForm({ ...followupForm, egfr: e.target.value })} />
          </Field>
          <Field label="Tacrolimus level">
            <Input type="number" value={followupForm.tacrolimusLevel} onChange={(e) => setFollowupForm({ ...followupForm, tacrolimusLevel: e.target.value })} />
          </Field>
          <Field label="BP systolic">
            <Input type="number" value={followupForm.bpSystolic} onChange={(e) => setFollowupForm({ ...followupForm, bpSystolic: e.target.value })} />
          </Field>
          <Field label="BP diastolic">
            <Input type="number" value={followupForm.bpDiastolic} onChange={(e) => setFollowupForm({ ...followupForm, bpDiastolic: e.target.value })} />
          </Field>
          <Field label="Notes">
            <Textarea rows={2} value={followupForm.notes} onChange={(e) => setFollowupForm({ ...followupForm, notes: e.target.value })} />
          </Field>
          <div style={{ display: 'flex', gap: 16, alignItems: 'center' }}>
            <Checkbox
              label="Rejection episode"
              checked={followupForm.rejectionEpisode}
              onCheckedChange={(checked) => setFollowupForm({ ...followupForm, rejectionEpisode: checked })}
            />
            <Checkbox
              label="Infection"
              checked={followupForm.infection}
              onCheckedChange={(checked) => setFollowupForm({ ...followupForm, infection: checked })}
            />
          </div>
        </div>
      </Modal>
    </div>
  );
}
