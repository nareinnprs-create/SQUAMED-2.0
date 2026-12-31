'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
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
  Textarea,
  t,
} from '@squamed/ui';
import type { BadgeVariant, StatusTone } from '@squamed/ui';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { statusLabel } from '@/lib/labels';
import { Can } from '@/components/can';
import { StaffPicker, type StaffOption } from '@/components/staff-picker';
import {
  RadiologyAerbPanel,
  RadiologyConnectorPanel,
  RadiologyContrastPanel,
  RadiologyCriticalPanel,
  RadiologyReportPrintButton,
  RadiologyTeleradPanel,
} from './radiology-india-panels';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

const TABS = [
  'Radiologist worklist',
  'Modality worklist',
  'Critical findings',
  'Critical communication',
  'Contrast consent',
  'Dose tracking',
  'PACS / DICOM config',
  'AERB & equipment',
  'Teleradiology',
];

interface ReportView {
  id: string;
  reportVersion: number;
  templateCode: string | null;
  findings: string;
  impression: string;
  icdCodes: string[];
  snomedCodes: string[];
  status: string;
  signedAt: string | null;
  amendsReportId: string | null;
}

interface StudyView {
  id: string;
  studyInstanceUid: string;
  orthancStudyId: string | null;
  seriesCount: number | null;
  completedAt: string | null;
  pacsUrl: string | null;
}

interface RadOrder {
  id: string;
  patientId: string;
  accession: string;
  modality: string;
  bodyPart: string;
  priority: string;
  status: string;
  scheduledAt: string | null;
  orderedAt: string | null;
  study: StudyView | null;
  reports: ReportView[];
  contrastRequired?: boolean;
  contrastAgent?: string | null;
}

interface CriticalFinding {
  id: string;
  reportId: string;
  severity: string;
  finding: string;
  slaMinutes: number;
  status: string;
  escalationLevel: number;
  escalationRole: string;
  raisedAt: string | null;
  acknowledgedBy: string | null;
  acknowledgedAt: string | null;
  ackNote: string | null;
}

interface CriticalAck {
  id: string;
  criticalFindingId: string;
  actorId: string | null;
  note: string | null;
  occurredAt: string | null;
}

interface ReportTemplate {
  id: string;
  hospitalId: string | null;
  code: string;
  name: string;
  modality: string | null;
  bodyPart: string | null;
  findingsTemplate: string;
  impressionTemplate: string;
  defaultIcdCodes: string[];
  defaultSnomedCodes: string[];
  isActive: boolean;
}

interface MwlRow {
  accession: string;
  modality: string;
  bodyPart: string;
  priority: string;
  patientId: string;
  patientName: string;
  status: string;
  patientMrn: string | null;
  patientSex: string | null;
  patientDob: string | null;
  scheduledAt: string | null;
  clinicalNote: string | null;
}

interface RadiationDose {
  id: string;
  orderId: string;
  studyId: string | null;
  patientId: string;
  modality: string;
  bodyPart: string | null;
  doseLengthProduct: number | null;
  ctdiVol: number | null;
  doseAreaProduct: number | null;
  entranceSkinDose: number | null;
  effectiveDose: number | null;
  exposureCount: number;
  acquisitionDatetime: string | null;
  recordedBy: string | null;
  notes: string | null;
}

interface DicomConfig {
  id: string;
  configType: string;
  name: string;
  aeTitle: string;
  host: string;
  port: number;
  tlsEnabled: boolean;
  pacsUrl: string | null;
  mwlEnabled: boolean;
  notes: string | null;
  isActive: boolean;
}

interface TeleradAssignment {
  id: string;
  orderId: string;
  accession: string | null;
  modality: string | null;
  assignedTo: string;
  assignedBy: string | null;
  assignedAt: string | null;
  status: string;
  remoteOrganization: string | null;
  dueAt: string | null;
  acceptedAt: string | null;
  startedAt: string | null;
  completedAt: string | null;
  notes: string | null;
  statusNote: string | null;
}

interface Notice {
  tone: StatusTone;
  label: string;
}

const statusVariants: Record<string, BadgeVariant> = {
  ordered: 'neutral',
  scheduled: 'information',
  in_progress: 'warning',
  completed: 'information',
  reported: 'warning',
  signed: 'success',
};

function formatDateTime(value: string | null | undefined): string {
  if (!value) return '-';
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString();
}

function shortId(value: string | null | undefined): string {
  if (!value) return '-';
  return value.length > 8 ? `${value.slice(0, 8)}...` : value;
}

export function RadiologyWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState('Radiologist worklist');
  const [orders, setOrders] = useState<RadOrder[]>([]);
  const [loadingOrders, setLoadingOrders] = useState(true);
  const [critical, setCritical] = useState<CriticalFinding[]>([]);
  const [criticalStatus, setCriticalStatus] = useState('OPEN');
  const [templates, setTemplates] = useState<ReportTemplate[]>([]);
  const [selected, setSelected] = useState<RadOrder | null>(null);
  const [findings, setFindings] = useState('');
  const [impression, setImpression] = useState('');
  const [icd, setIcd] = useState('');
  const [snomed, setSnomed] = useState('');
  const [templateCode, setTemplateCode] = useState('');
  const [studyUid, setStudyUid] = useState('');
  const [pacsUrl, setPacsUrl] = useState('');
  const [seriesCount, setSeriesCount] = useState('1');
  const [viewer, setViewer] = useState<{ token: string; viewerUrl: string | null; pacsUrl: string | null } | null>(null);
  const [working, setWorking] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [modalError, setModalError] = useState<string | null>(null);
  const [notice, setNotice] = useState<Notice | null>(null);

  const [mwlModality, setMwlModality] = useState('CT');
  const [mwlRows, setMwlRows] = useState<MwlRow[]>([]);

  const [criticalOpen, setCriticalOpen] = useState(false);
  const [criticalSeverity, setCriticalSeverity] = useState('critical');
  const [criticalFinding, setCriticalFinding] = useState('');
  const [criticalSla, setCriticalSla] = useState('30');

  const [ackTarget, setAckTarget] = useState<CriticalFinding | null>(null);
  const [ackNote, setAckNote] = useState('');

  const [historyTarget, setHistoryTarget] = useState<CriticalFinding | null>(null);
  const [historyRows, setHistoryRows] = useState<CriticalAck[]>([]);

  const [templateOpen, setTemplateOpen] = useState(false);
  const [templateForm, setTemplateForm] = useState({
    code: '',
    name: '',
    modality: '',
    bodyPart: '',
    findingsTemplate: '',
    impressionTemplate: '',
  });

  // Dose tracking
  const [doses, setDoses] = useState<RadiationDose[]>([]);
  const [doseOrderId, setDoseOrderId] = useState('');
  const [doseForm, setDoseForm] = useState({
    bodyPart: '',
    doseLengthProduct: '',
    ctdiVol: '',
    doseAreaProduct: '',
    entranceSkinDose: '',
    effectiveDose: '',
    exposureCount: '1',
    acquisitionDatetime: '',
    notes: '',
  });

  // DICOM / PACS / MWL configuration records
  const [dicomConfigs, setDicomConfigs] = useState<DicomConfig[]>([]);
  const [dicomForm, setDicomForm] = useState({
    configType: 'PACS',
    name: '',
    aeTitle: '',
    host: '',
    port: '11112',
    tlsEnabled: false,
    pacsUrl: '',
    mwlEnabled: true,
    notes: '',
    isActive: true,
  });

  // Teleradiology assignments
  const [assignments, setAssignments] = useState<TeleradAssignment[]>([]);
  const [assignmentStatusFilter, setAssignmentStatusFilter] = useState('ALL');
  const [assignOrderId, setAssignOrderId] = useState('');
  const [assignForm, setAssignForm] = useState({
    assignedTo: '',
    remoteOrganization: '',
    dueAt: '',
    notes: '',
  });
  const [assignee, setAssignee] = useState<StaffOption[]>([]);
  const [assignmentTarget, setAssignmentTarget] = useState<{ row: TeleradAssignment; next: string } | null>(null);
  const [assignmentNote, setAssignmentNote] = useState('');

  const load = useCallback(async () => {
    setLoadingOrders(true);
    try {
      const [worklist, findingsRows, templateRows] = await Promise.all([
        apiFetch<RadOrder[]>('/radiology/worklist'),
        apiFetch<CriticalFinding[]>(
          criticalStatus === 'ALL' ? '/radiology/critical-findings' : `/radiology/critical-findings?status=${encodeURIComponent(criticalStatus)}`,
        ),
        apiFetch<ReportTemplate[]>('/radiology/report-templates'),
      ]);
      setOrders(worklist ?? []);
      setCritical(findingsRows ?? []);
      setTemplates(templateRows ?? []);
      setSelected((current) => (current ? (worklist ?? []).find((order) => order.id === current.id) ?? current : current));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load radiology data');
    } finally {
      setLoadingOrders(false);
    }
  }, [apiFetch, criticalStatus]);

  const loadMwl = useCallback(async () => {
    try {
      setMwlRows((await apiFetch<MwlRow[]>(`/radiology/mwl?modality=${encodeURIComponent(mwlModality)}`)) ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load modality worklist');
    }
  }, [apiFetch, mwlModality]);

  const loadDoses = useCallback(async () => {
    try {
      setDoses((await apiFetch<RadiationDose[]>('/radiology/doses')) ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load radiation doses');
    }
  }, [apiFetch]);

  const loadDicomConfigs = useCallback(async () => {
    try {
      setDicomConfigs((await apiFetch<DicomConfig[]>('/radiology/dicom-config')) ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load DICOM configuration');
    }
  }, [apiFetch]);

  const loadAssignments = useCallback(async () => {
    try {
      const query = assignmentStatusFilter !== 'ALL' ? `?status=${encodeURIComponent(assignmentStatusFilter)}` : '';
      setAssignments((await apiFetch<TeleradAssignment[]>(`/radiology/teleradiology/assignments${query}`)) ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load teleradiology assignments');
    }
  }, [apiFetch, assignmentStatusFilter]);

  useEffect(() => {
    void load();
  }, [load]);

  useEffect(() => {
    if (tab === 'Modality worklist') void loadMwl();
  }, [tab, loadMwl]);

  useEffect(() => {
    if (tab === 'Dose tracking') void loadDoses();
  }, [tab, loadDoses]);

  useEffect(() => {
    if (tab === 'Dose tracking' && !doseOrderId && orders.length > 0) {
      setDoseOrderId(orders[0].id);
    }
  }, [tab, doseOrderId, orders]);

  useEffect(() => {
    if (tab === 'PACS / DICOM config') void loadDicomConfigs();
  }, [tab, loadDicomConfigs]);

  useEffect(() => {
    if (tab === 'Teleradiology') void loadAssignments();
  }, [tab, loadAssignments]);

  useEffect(() => {
    if (tab === 'Teleradiology' && !assignOrderId && orders.length > 0) {
      setAssignOrderId(orders[0].id);
    }
  }, [tab, assignOrderId, orders]);

  useRealtimeRefresh(['radiology', 'imaging', 'encounter'], load);

  const select = (order: RadOrder) => {
    setSelected(order);
    setViewer(null);
    setModalError(null);
    const draft = order.reports.find((r) => r.status === 'draft');
    const latest = draft ?? order.reports[0];
    setFindings(latest?.findings ?? '');
    setImpression(latest?.impression ?? '');
    setIcd(latest?.icdCodes.join(', ') ?? '');
    setSnomed(latest?.snomedCodes.join(', ') ?? '');
    setTemplateCode(latest?.templateCode ?? '');
    setStudyUid(order.study?.studyInstanceUid ?? '');
    setPacsUrl(order.study?.pacsUrl ?? '');
    setSeriesCount(String(order.study?.seriesCount ?? 1));
  };

  const run = async (key: string, fn: () => Promise<void>) => {
    setWorking(key);
    setError(null);
    try {
      await fn();
      await load();
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setWorking(null);
    }
  };

  const updateStatus = (order: RadOrder, status: string) =>
    run(`status-${order.id}-${status}`, async () => {
      await apiFetch(`/radiology/orders/${order.id}/status`, {
        method: 'POST',
        body: JSON.stringify({ status }),
      });
      setNotice({ tone: 'success', label: `Order marked ${statusLabel(status)}` });
    });

  const completeStudy = () => {
    if (!selected) return;
    if (!studyUid.trim()) {
      setModalError('DICOM study instance UID is required.');
      return;
    }
    setModalError(null);
    void run('complete', async () => {
      await apiFetch(`/radiology/orders/${selected.id}/study:complete`, {
        method: 'POST',
        body: JSON.stringify({
          studyInstanceUid: studyUid.trim(),
          seriesCount: Number(seriesCount) || 1,
          pacsUrl: pacsUrl.trim() || undefined,
        }),
      });
      setNotice({ tone: 'success', label: `Study completed for ${selected.accession}` });
    });
  };

  const applyTemplate = (code: string) => {
    setTemplateCode(code);
    const template = templates.find((entry) => entry.code === code);
    if (!template) return;
    setFindings(template.findingsTemplate);
    setImpression(template.impressionTemplate);
    setIcd(template.defaultIcdCodes.join(', '));
    setSnomed(template.defaultSnomedCodes.join(', '));
  };

  const saveDraft = () =>
    selected &&
    run('draft', async () => {
      const body = JSON.stringify({
        templateCode: templateCode || undefined,
        findings,
        impression,
        icdCodes: icd.split(',').map((c) => c.trim()).filter(Boolean),
        snomedCodes: snomed.split(',').map((c) => c.trim()).filter(Boolean),
      });
      const draft = selected.reports.find((r) => r.status === 'draft');
      if (draft) {
        await apiFetch(`/radiology/reports/${draft.id}`, { method: 'PUT', body });
      } else {
        await apiFetch(`/radiology/orders/${selected.id}/reports`, { method: 'POST', body });
      }
      setNotice({ tone: 'success', label: 'Draft saved' });
    });

  const sign = () =>
    selected &&
    run('sign', async () => {
      const draft = selected.reports.find((r) => r.status === 'draft');
      if (!draft) throw new Error('No draft to sign');
      await apiFetch(`/radiology/reports/${draft.id}/sign`, { method: 'POST' });
      setNotice({ tone: 'success', label: 'Report signed' });
    });

  const raiseCritical = () => {
    if (!selected) return;
    setModalError(null);
    if (!criticalFinding.trim()) {
      setModalError('Finding description is required.');
      return;
    }
    const signed = selected.reports.find((r) => r.status === 'signed');
    if (!signed) {
      setModalError('Sign the report before raising a critical finding.');
      return;
    }
    setWorking('critical');
    void apiFetch(`/radiology/reports/${signed.id}/critical-findings`, {
      method: 'POST',
      body: JSON.stringify({
        severity: criticalSeverity,
        finding: criticalFinding.trim(),
        slaMinutes: Number(criticalSla) || 60,
      }),
    })
      .then(async () => {
        setCriticalOpen(false);
        setCriticalFinding('');
        setNotice({ tone: 'warning', label: `Critical finding raised (SLA ${Number(criticalSla) || 60} min)` });
        await load();
      })
      .catch((e: Error) => setModalError(e.message))
      .finally(() => setWorking(null));
  };

  const acknowledge = () => {
    if (!ackTarget) return;
    setModalError(null);
    setWorking(`ack-${ackTarget.id}`);
    void apiFetch(`/radiology/critical-findings/${ackTarget.id}/ack`, {
      method: 'POST',
      body: JSON.stringify({ note: ackNote.trim() || undefined }),
    })
      .then(async () => {
        setAckTarget(null);
        setAckNote('');
        setNotice({ tone: 'success', label: 'Critical finding acknowledged' });
        await load();
      })
      .catch((e: Error) => setModalError(e.message))
      .finally(() => setWorking(null));
  };

  const openHistory = (row: CriticalFinding) => {
    setHistoryTarget(row);
    setHistoryRows([]);
    setModalError(null);
    void apiFetch<CriticalAck[]>(`/radiology/critical-findings/${row.id}/acks`)
      .then((rows) => setHistoryRows(rows ?? []))
      .catch((e: Error) => setModalError(e.message));
  };

  const openViewer = () =>
    selected?.study &&
    run('viewer', async () => {
      const res = await apiFetch<{ token: string; viewerUrl: string | null; pacsUrl: string | null }>(
        `/radiology/studies/${selected.study?.id}/viewer-token`,
        { method: 'POST' },
      );
      setViewer(res);
      setNotice({ tone: 'information', label: 'Study-scoped viewer token issued (5 min)' });
    });

  const saveTemplate = () => {
    setModalError(null);
    if (!templateForm.code.trim() || !templateForm.name.trim()) {
      setModalError('Template code and name are required.');
      return;
    }
    setWorking('template');
    void apiFetch('/radiology/report-templates', {
      method: 'POST',
      body: JSON.stringify({
        code: templateForm.code.trim(),
        name: templateForm.name.trim(),
        modality: templateForm.modality.trim() || undefined,
        bodyPart: templateForm.bodyPart.trim() || undefined,
        findingsTemplate: templateForm.findingsTemplate,
        impressionTemplate: templateForm.impressionTemplate,
        defaultIcdCodes: icd.split(',').map((c) => c.trim()).filter(Boolean),
        defaultSnomedCodes: snomed.split(',').map((c) => c.trim()).filter(Boolean),
      }),
    })
      .then(async () => {
        setTemplateOpen(false);
        setTemplateForm({ code: '', name: '', modality: '', bodyPart: '', findingsTemplate: '', impressionTemplate: '' });
        setNotice({ tone: 'success', label: 'Report template saved' });
        await load();
      })
      .catch((e: Error) => setModalError(e.message))
      .finally(() => setWorking(null));
  };

  // ---- Dose tracking ----
  const recordDose = () => {
    setError(null);
    if (!doseOrderId) {
      setError('Select an imaging order.');
      return;
    }
    const numericFields = {
      doseLengthProduct: doseForm.doseLengthProduct,
      ctdiVol: doseForm.ctdiVol,
      doseAreaProduct: doseForm.doseAreaProduct,
      entranceSkinDose: doseForm.entranceSkinDose,
      effectiveDose: doseForm.effectiveDose,
    };
    const body: Record<string, unknown> = {};
    let hasMetric = false;
    for (const [key, raw] of Object.entries(numericFields)) {
      if (raw.trim() !== '') {
        const value = Number(raw);
        if (!Number.isFinite(value) || value < 0) {
          setError('Dose metrics must be non-negative numbers.');
          return;
        }
        body[key] = value;
        hasMetric = true;
      }
    }
    if (!hasMetric) {
      setError('Enter at least one dose metric (DLP, CTDIvol, DAP, ESD or effective dose).');
      return;
    }
    const exposures = Number(doseForm.exposureCount || '1');
    if (!Number.isInteger(exposures) || exposures < 0) {
      setError('Exposure count must be a non-negative whole number.');
      return;
    }
    body.exposureCount = exposures;
    if (doseForm.bodyPart.trim()) body.bodyPart = doseForm.bodyPart.trim();
    if (doseForm.notes.trim()) body.notes = doseForm.notes.trim();
    if (doseForm.acquisitionDatetime) body.acquisitionDatetime = new Date(doseForm.acquisitionDatetime).toISOString();
    setWorking('dose');
    void apiFetch(`/radiology/orders/${doseOrderId}/doses`, { method: 'POST', body: JSON.stringify(body) })
      .then(async () => {
        setDoseForm({
          bodyPart: '',
          doseLengthProduct: '',
          ctdiVol: '',
          doseAreaProduct: '',
          entranceSkinDose: '',
          effectiveDose: '',
          exposureCount: '1',
          acquisitionDatetime: '',
          notes: '',
        });
        setNotice({ tone: 'success', label: 'Radiation dose recorded' });
        await loadDoses();
      })
      .catch((e: Error) => setError(e.message))
      .finally(() => setWorking(null));
  };

  // ---- DICOM / PACS / MWL configuration ----
  const saveDicomConfig = () => {
    setError(null);
    const port = Number(dicomForm.port);
    if (!dicomForm.name.trim() || !dicomForm.aeTitle.trim() || !dicomForm.host.trim()) {
      setError('Name, AE title and host are required.');
      return;
    }
    if (dicomForm.aeTitle.trim().length > 16) {
      setError('AE title must be 16 characters or fewer.');
      return;
    }
    if (!Number.isInteger(port) || port < 1 || port > 65535) {
      setError('Port must be between 1 and 65535.');
      return;
    }
    setWorking('dicom');
    void apiFetch('/radiology/dicom-config', {
      method: 'POST',
      body: JSON.stringify({
        configType: dicomForm.configType,
        name: dicomForm.name.trim(),
        aeTitle: dicomForm.aeTitle.trim().toUpperCase(),
        host: dicomForm.host.trim(),
        port,
        tlsEnabled: dicomForm.tlsEnabled,
        pacsUrl: dicomForm.pacsUrl.trim() || undefined,
        mwlEnabled: dicomForm.mwlEnabled,
        notes: dicomForm.notes.trim() || undefined,
        isActive: dicomForm.isActive,
      }),
    })
      .then(async () => {
        setDicomForm({
          configType: dicomForm.configType,
          name: '',
          aeTitle: '',
          host: '',
          port: '11112',
          tlsEnabled: false,
          pacsUrl: '',
          mwlEnabled: true,
          notes: '',
          isActive: true,
        });
        setNotice({ tone: 'success', label: 'DICOM configuration saved' });
        await loadDicomConfigs();
      })
      .catch((e: Error) => setError(e.message))
      .finally(() => setWorking(null));
  };

  const toggleDicomConfig = (config: DicomConfig) => {
    setError(null);
    setWorking(`dicom-${config.id}`);
    void apiFetch(`/radiology/dicom-config/${config.id}`, {
      method: 'PUT',
      body: JSON.stringify({
        configType: config.configType,
        name: config.name,
        aeTitle: config.aeTitle,
        host: config.host,
        port: config.port,
        tlsEnabled: config.tlsEnabled,
        pacsUrl: config.pacsUrl ?? undefined,
        mwlEnabled: config.mwlEnabled,
        notes: config.notes ?? undefined,
        isActive: !config.isActive,
      }),
    })
      .then(async () => {
        setNotice({ tone: 'success', label: config.isActive ? 'Configuration deactivated' : 'Configuration activated' });
        await loadDicomConfigs();
      })
      .catch((e: Error) => setError(e.message))
      .finally(() => setWorking(null));
  };

  // ---- Teleradiology ----
  const assignTeleradiology = () => {
    setError(null);
    const assignedTo = assignForm.assignedTo || assignee[0]?.id || '';
    if (!assignOrderId || !assignedTo.trim()) {
      setError('Select an order and the assigned radiologist.');
      return;
    }
    setWorking('assign');
    void apiFetch(`/radiology/orders/${assignOrderId}/teleradiology/assignments`, {
      method: 'POST',
      body: JSON.stringify({
        assignedTo: assignedTo.trim(),
        remoteOrganization: assignForm.remoteOrganization.trim() || undefined,
        dueAt: assignForm.dueAt ? new Date(assignForm.dueAt).toISOString() : undefined,
        notes: assignForm.notes.trim() || undefined,
      }),
    })
      .then(async () => {
        setAssignForm({ assignedTo: '', remoteOrganization: '', dueAt: '', notes: '' });
        setAssignee([]);
        setNotice({ tone: 'success', label: 'Teleradiology case assigned' });
        await loadAssignments();
      })
      .catch((e: Error) => setError(e.message))
      .finally(() => setWorking(null));
  };

  const confirmAssignmentTransition = () => {
    if (!assignmentTarget) return;
    const { row, next } = assignmentTarget;
    setError(null);
    setWorking(`assignment-${row.id}`);
    void apiFetch(`/radiology/teleradiology/assignments/${row.id}/status`, {
      method: 'POST',
      body: JSON.stringify({ status: next, note: assignmentNote.trim() || undefined }),
    })
      .then(async () => {
        setAssignmentTarget(null);
        setAssignmentNote('');
        setNotice({ tone: 'success', label: `Case marked ${statusLabel(next)}` });
        await loadAssignments();
      })
      .catch((e: Error) => setError(e.message))
      .finally(() => setWorking(null));
  };

  const latestSigned = selected?.reports.find((r) => r.status === 'signed') ?? null;
  const totalEffectiveDose = doses.reduce((sum, row) => sum + (row.effectiveDose ?? 0), 0);
  const totalDlp = doses.reduce((sum, row) => sum + (row.doseLengthProduct ?? 0), 0);
  const orderLabel = (orderId: string) => {
    const match = orders.find((entry) => entry.id === orderId);
    return match ? `${match.accession} · ${match.modality}` : shortId(orderId);
  };

  return (
    <Stack gap="lg" style={{ padding: 24 }}>
      <PageHeader
        title={t('Radiology')}
        description={t('Modality worklist, structured reporting with templates, PACS links and critical finding acknowledgement.')}
      />
      {error && (
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
          <StatusIndicator tone="critical" label={error} />
          <Button size="sm" variant="outline" onClick={() => void load()}>
            {t('Retry')}
          </Button>
        </div>
      )}
      {notice && <StatusIndicator tone={notice.tone} label={notice.label} />}

      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
        {TABS.map((name) => (
          <button
            key={name}
            type="button"
            onClick={() => setTab(name)}
            style={{
              padding: '7px 14px',
              border: '1px solid var(--sq-border)',
              borderRadius: 8,
              background: tab === name ? 'var(--sq-primary-soft)' : 'var(--sq-surface)',
              color: 'var(--sq-fg)',
              fontWeight: 600,
              fontSize: 13,
              fontFamily: 'inherit',
              cursor: 'pointer',
            }}
          >
            {name}
          </button>
        ))}
      </div>

      {tab === 'Radiologist worklist' ? (
        <>
          {loadingOrders && orders.length > 0 ? <StatusIndicator tone="information" label="Loading radiology worklist..." /> : null}
          <ContentPanel>
            <h3 style={{ marginTop: 0 }}>Radiologist worklist</h3>
            {loadingOrders && orders.length === 0 ? (
              <StatusIndicator tone="information" label="Loading radiology worklist..." />
            ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Accession')}</TableHead>
                  <TableHead>{t('Modality')}</TableHead>
                  <TableHead>{t('Body part')}</TableHead>
                  <TableHead>{t('Priority')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Scheduled')}</TableHead>
                  <TableHead>Reports</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {orders.map((order) => (
                  <TableRow key={order.id}>
                    <TableCell>{order.accession}</TableCell>
                    <TableCell>{order.modality}</TableCell>
                    <TableCell>{order.bodyPart}</TableCell>
                    <TableCell>
                      <Badge variant={order.priority === 'routine' ? 'neutral' : 'warning'}>{statusLabel(order.priority)}</Badge>
                    </TableCell>
                    <TableCell>
                      <Badge variant={statusVariants[order.status] ?? 'neutral'}>{statusLabel(order.status)}</Badge>
                    </TableCell>
                    <TableCell>{formatDateTime(order.scheduledAt)}</TableCell>
                    <TableCell>{order.reports.length}</TableCell>
                    <TableCell>
                      <Stack direction="row" gap={6} wrap>
                        <Button variant="secondary" size="sm" onClick={() => select(order)}>
                          {t('Open')}
                        </Button>
                        {order.status === 'ordered' ? (
                          <Can anyOf="radiology:order:study">
                            <Button size="sm" variant="outline" loading={working === `status-${order.id}-scheduled`} onClick={() => void updateStatus(order, 'scheduled')}>
                              {t('Schedule')}
                            </Button>
                          </Can>
                        ) : null}
                        {order.status === 'scheduled' ? (
                          <Can anyOf="radiology:order:study">
                            <Button size="sm" variant="outline" loading={working === `status-${order.id}-in_progress`} onClick={() => void updateStatus(order, 'in_progress')}>
                              {t('Start')}
                            </Button>
                          </Can>
                        ) : null}
                        <a href={`/patients/${encodeURIComponent(order.patientId)}`} style={{ fontSize: 12 }}>
                          Patient
                        </a>
                        <a href={`/billing?patientId=${encodeURIComponent(order.patientId)}`} style={{ fontSize: 12 }}>
                          Billing
                        </a>
                      </Stack>
                    </TableCell>
                  </TableRow>
                ))}
                {orders.length === 0 && (
                  <TableRow>
                    <TableCell>No imaging orders on the worklist yet.</TableCell>
                  </TableRow>
                )}
              </TableBody>
            </Table>
            )}
          </ContentPanel>

          {selected && (
            <ContentPanel>
              <h3 style={{ marginTop: 0 }}>{`Study ${selected.accession} - ${selected.modality} ${selected.bodyPart}`}</h3>
              <Stack direction="row" gap={12} wrap>
                <a href={`/patients/${encodeURIComponent(selected.patientId)}`} style={{ fontSize: 12 }}>
                  Open patient chart
                </a>
                <a href={`/billing?patientId=${encodeURIComponent(selected.patientId)}`} style={{ fontSize: 12 }}>
                  Open billing charges / invoices
                </a>
              </Stack>
              <Stack gap="md">
                {!selected.study && (
                  <Stack gap={10}>
                    {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
                    <Stack direction="row" gap="sm" align="end" wrap>
                      <div style={{ flex: 2, minWidth: 260 }}>
                        <Input label="DICOM study instance UID" value={studyUid} onChange={(e) => setStudyUid(e.target.value)} />
                      </div>
                      <div style={{ width: 120 }}>
                        <Input label="Series count" type="number" value={seriesCount} onChange={(e) => setSeriesCount(e.target.value)} />
                      </div>
                    </Stack>
                    <Input label="PACS study URL (optional)" value={pacsUrl} onChange={(e) => setPacsUrl(e.target.value)} />
                    <div>
                      <Can anyOf="radiology:order:study">
                        <Button onClick={completeStudy} disabled={working === 'complete' || !studyUid}>
                          Complete study
                        </Button>
                      </Can>
                    </div>
                  </Stack>
                )}
                {selected.study && (
                  <Stack gap={6}>
                    <StatusIndicator
                      tone="information"
                      label={`Study ${selected.study.studyInstanceUid} - ${selected.study.seriesCount ?? 0} series`}
                    />
                    {selected.study.pacsUrl ? (
                      <a href={selected.study.pacsUrl} target="_blank" rel="noreferrer" style={{ fontSize: 13 }}>
                        Open PACS study link
                      </a>
                    ) : null}
                  </Stack>
                )}

                <Stack direction="row" gap={8} align="flex-end" wrap>
                  <div style={{ flex: 1, minWidth: 240 }}>
                    <Select label="Report template" value={templateCode} onChange={(e) => applyTemplate(e.target.value)}>
                      <option value="">Select a template</option>
                      {templates.map((template) => (
                        <option key={template.id} value={template.code}>
                          {template.name} ({template.code})
                        </option>
                      ))}
                    </Select>
                  </div>
                  <Can anyOf="radiology:sign:report">
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={() => {
                        setModalError(null);
                        setTemplateForm({
                          code: templateCode || '',
                          name: '',
                          modality: selected.modality,
                          bodyPart: selected.bodyPart,
                          findingsTemplate: findings,
                          impressionTemplate: impression,
                        });
                        setTemplateOpen(true);
                      }}
                    >
                      Save as template
                    </Button>
                  </Can>
                </Stack>

                <Textarea label={t('Findings')} rows={4} value={findings} onChange={(e) => setFindings(e.target.value)} />
                <Textarea label={t('Impression')} rows={3} value={impression} onChange={(e) => setImpression(e.target.value)} />
                <Stack direction="row" gap={8} wrap>
                  <div style={{ flex: 1, minWidth: 180 }}>
                    <Input label="ICD codes (comma separated)" value={icd} onChange={(e) => setIcd(e.target.value)} />
                  </div>
                  <div style={{ flex: 1, minWidth: 180 }}>
                    <Input label="SNOMED codes (comma separated)" value={snomed} onChange={(e) => setSnomed(e.target.value)} />
                  </div>
                </Stack>

                <Stack direction="row" gap="sm" wrap>
                  <Can anyOf="radiology:draft:report">
                    <Button onClick={saveDraft} disabled={working === 'draft'}>
                      Save draft
                    </Button>
                  </Can>
                  <Can anyOf="radiology:sign:report">
                    <Button onClick={sign} disabled={working === 'sign'}>
                      Sign report
                    </Button>
                  </Can>
                  <Can anyOf="radiology:sign:report">
                    <Button
                      variant="secondary"
                      onClick={() => {
                        setModalError(null);
                        setCriticalSeverity('critical');
                        setCriticalFinding(latestSigned?.impression ?? impression);
                        setCriticalSla('30');
                        setCriticalOpen(true);
                      }}
                      disabled={!latestSigned}
                    >
                      {t('Raise critical finding')}
                    </Button>
                  </Can>
                  <Button variant="secondary" onClick={openViewer} disabled={!selected.study || working === 'viewer'}>
                    Open in OHIF
                  </Button>
                  <RadiologyReportPrintButton apiFetch={apiFetch} orderId={selected.id} />
                </Stack>

                {viewer &&
                  (viewer.viewerUrl ? (
                    <iframe
                      title="OHIF viewer"
                      src={`${viewer.viewerUrl}?StudyInstanceUIDs=${selected.study?.studyInstanceUid ?? ''}&token=${viewer.token}`}
                      style={{ width: '100%', height: 520, border: 0 }}
                    />
                  ) : (
                    <StatusIndicator
                      tone="warning"
                      label={`OHIF URL not configured (squamed.radiology.ohif-url). Study-scoped token: ${viewer.token.slice(0, 24)}...`}
                    />
                  ))}

                {selected.reports.length > 0 && (
                  <Table>
                    <TableHeader>
                      <TableRow>
                        <TableHead>{t('Version')}</TableHead>
                        <TableHead>{t('Status')}</TableHead>
                        <TableHead>Template</TableHead>
                        <TableHead>{t('Impression')}</TableHead>
                        <TableHead>Amends</TableHead>
                      </TableRow>
                    </TableHeader>
                    <TableBody>
                      {selected.reports.map((report) => (
                        <TableRow key={report.id}>
                          <TableCell>v{report.reportVersion}</TableCell>
                          <TableCell>
                            <Badge variant={report.status === 'signed' ? 'success' : 'neutral'}>{statusLabel(report.status)}</Badge>
                          </TableCell>
                          <TableCell>{report.templateCode ?? '-'}</TableCell>
                          <TableCell>{report.impression}</TableCell>
                          <TableCell>{report.amendsReportId ? 'yes' : '-'}</TableCell>
                        </TableRow>
                      ))}
                    </TableBody>
                  </Table>
                )}
              </Stack>
            </ContentPanel>
          )}
        </>
      ) : null}

      {tab === 'Modality worklist' ? (
        <ContentPanel>
          <Stack direction="row" gap={8} align="flex-end" wrap>
            <div style={{ width: 140 }}>
              <Select label={t('Modality')} value={mwlModality} onChange={(e) => setMwlModality(e.target.value)}>
                {['CT', 'MR', 'XR', 'US', 'MG'].map((value) => (
                  <option key={value} value={value}>
                    {value}
                  </option>
                ))}
              </Select>
            </div>
            <Button variant="outline" onClick={() => void loadMwl()}>
              {t('Refresh')}
            </Button>
          </Stack>
          <div style={{ height: 12 }} />
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Accession')}</TableHead>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>{t('MRN')}</TableHead>
                <TableHead>{t('Sex')}</TableHead>
                <TableHead>DOB</TableHead>
                <TableHead>{t('Body part')}</TableHead>
                <TableHead>{t('Priority')}</TableHead>
                <TableHead>{t('Scheduled')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {mwlRows.length === 0 ? (
                <TableRow>
                  <TableCell>No orders on the modality worklist.</TableCell>
                </TableRow>
              ) : (
                mwlRows.map((row) => (
                  <TableRow key={row.accession}>
                    <TableCell>{row.accession}</TableCell>
                    <TableCell>{row.patientName}</TableCell>
                    <TableCell>{row.patientMrn ?? '-'}</TableCell>
                    <TableCell>{row.patientSex ?? '-'}</TableCell>
                    <TableCell>{row.patientDob ?? '-'}</TableCell>
                    <TableCell>{row.bodyPart}</TableCell>
                    <TableCell>{statusLabel(row.priority)}</TableCell>
                    <TableCell>{formatDateTime(row.scheduledAt)}</TableCell>
                    <TableCell>
                      <Badge variant={statusVariants[row.status] ?? 'neutral'}>{statusLabel(row.status)}</Badge>
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </ContentPanel>
      ) : null}

      {tab === 'Critical findings' ? (
        <ContentPanel>
          <Stack direction="row" gap={8} align="flex-end" wrap>
            <div style={{ width: 180 }}>
              <Select label={t('Status')} value={criticalStatus} onChange={(e) => setCriticalStatus(e.target.value)}>
                <option value="OPEN">{t('Open')}</option>
                <option value="ACKNOWLEDGED">{t('Acknowledged')}</option>
                <option value="ALL">{t('All')}</option>
              </Select>
            </div>
            <Button variant="outline" onClick={() => void load()}>
              {t('Refresh')}
            </Button>
          </Stack>
          <div style={{ height: 12 }} />
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Severity')}</TableHead>
                <TableHead>{t('Finding')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead>SLA</TableHead>
                <TableHead>Escalation</TableHead>
                <TableHead>{t('Acknowledged')}</TableHead>
                <TableHead>{t('Actions')}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {critical.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>
                    <Badge variant={row.severity === 'critical' ? 'critical' : 'warning'}>{statusLabel(row.severity)}</Badge>
                  </TableCell>
                  <TableCell>{row.finding}</TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'OPEN' ? 'critical' : 'success'}>{statusLabel(row.status)}</Badge>
                  </TableCell>
                  <TableCell>{row.slaMinutes} min</TableCell>
                  <TableCell>{row.escalationLevel === 0 ? 'none' : `L${row.escalationLevel} ${row.escalationRole}`}</TableCell>
                  <TableCell>
                    {row.acknowledgedAt ? `${formatDateTime(row.acknowledgedAt)} (${shortId(row.acknowledgedBy)})` : '-'}
                  </TableCell>
                  <TableCell>
                    <Stack direction="row" gap={6} wrap>
                      {row.status === 'OPEN' ? (
                        <Can anyOf="radiology:ack:critical">
                          <Button
                            variant="secondary"
                            size="sm"
                            onClick={() => {
                              setModalError(null);
                              setAckTarget(row);
                              setAckNote('');
                            }}
                          >
                            {t('Acknowledge')}
                          </Button>
                        </Can>
                      ) : null}
                      <Button variant="ghost" size="sm" onClick={() => openHistory(row)}>
                        History
                      </Button>
                    </Stack>
                  </TableCell>
                </TableRow>
              ))}
              {critical.length === 0 && (
                <TableRow>
                  <TableCell>No critical findings for this filter.</TableCell>
                </TableRow>
              )}
            </TableBody>
          </Table>
        </ContentPanel>
      ) : null}

      {tab === 'Critical communication' ? <RadiologyCriticalPanel apiFetch={apiFetch} onNotice={setNotice} /> : null}

      {tab === 'Contrast consent' ? <RadiologyContrastPanel apiFetch={apiFetch} orders={orders} onNotice={setNotice} /> : null}

      {tab === 'AERB & equipment' ? <RadiologyAerbPanel apiFetch={apiFetch} onNotice={setNotice} /> : null}

      {tab === 'Dose tracking' ? (
        <Stack gap={12}>
          <Can anyOf="radiology:record:dose">
            <ContentPanel>
              <h3 style={{ marginTop: 0 }}>Record radiation dose</h3>
              <Stack gap={10}>
                <Stack direction="row" gap={8} wrap align="flex-end">
                  <div style={{ width: 280 }}>
                    <Select label="Imaging order" value={doseOrderId} onChange={(e) => setDoseOrderId(e.target.value)}>
                      <option value="">Select order</option>
                      {orders.map((order) => (
                        <option key={order.id} value={order.id}>
                          {order.accession} · {order.modality} {order.bodyPart}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 160 }}>
                    <Input
                      label="Body part override"
                      value={doseForm.bodyPart}
                      onChange={(e) => setDoseForm({ ...doseForm, bodyPart: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 120 }}>
                    <Input
                      label="DLP (mGy·cm)"
                      type="number"
                      value={doseForm.doseLengthProduct}
                      onChange={(e) => setDoseForm({ ...doseForm, doseLengthProduct: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 120 }}>
                    <Input
                      label="CTDIvol (mGy)"
                      type="number"
                      value={doseForm.ctdiVol}
                      onChange={(e) => setDoseForm({ ...doseForm, ctdiVol: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 130 }}>
                    <Input
                      label="DAP (Gy·cm²)"
                      type="number"
                      value={doseForm.doseAreaProduct}
                      onChange={(e) => setDoseForm({ ...doseForm, doseAreaProduct: e.target.value })}
                    />
                  </div>
                </Stack>
                <Stack direction="row" gap={8} wrap align="flex-end">
                  <div style={{ width: 140 }}>
                    <Input
                      label="Entrance skin dose (mGy)"
                      type="number"
                      value={doseForm.entranceSkinDose}
                      onChange={(e) => setDoseForm({ ...doseForm, entranceSkinDose: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 140 }}>
                    <Input
                      label="Effective dose (mSv)"
                      type="number"
                      value={doseForm.effectiveDose}
                      onChange={(e) => setDoseForm({ ...doseForm, effectiveDose: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 110 }}>
                    <Input
                      label="Exposures"
                      type="number"
                      value={doseForm.exposureCount}
                      onChange={(e) => setDoseForm({ ...doseForm, exposureCount: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 220 }}>
                    <Input
                      label="Acquisition time"
                      type="datetime-local"
                      value={doseForm.acquisitionDatetime}
                      onChange={(e) => setDoseForm({ ...doseForm, acquisitionDatetime: e.target.value })}
                    />
                  </div>
                  <div style={{ flex: 1, minWidth: 180 }}>
                    <Input label="Notes" value={doseForm.notes} onChange={(e) => setDoseForm({ ...doseForm, notes: e.target.value })} />
                  </div>
                  <Button loading={working === 'dose'} onClick={() => void recordDose()}>
                    Save dose
                  </Button>
                </Stack>
              </Stack>
            </ContentPanel>
          </Can>

          <ContentPanel>
            <Stack direction="row" gap={8} align="flex-end" wrap>
              <h3 style={{ margin: 0 }}>Radiation dose records</h3>
              <Button variant="outline" onClick={() => void loadDoses()}>
                {t('Refresh')}
              </Button>
              <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                Total effective dose {totalEffectiveDose.toFixed(3)} mSv · Total DLP {totalDlp.toFixed(1)} mGy·cm
              </span>
            </Stack>
            <div style={{ height: 12 }} />
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Order</TableHead>
                  <TableHead>{t('Modality')}</TableHead>
                  <TableHead>Body part</TableHead>
                  <TableHead>DLP</TableHead>
                  <TableHead>CTDIvol</TableHead>
                  <TableHead>DAP</TableHead>
                  <TableHead>ESD</TableHead>
                  <TableHead>Effective dose</TableHead>
                  <TableHead>Exposures</TableHead>
                  <TableHead>Acquired</TableHead>
                  <TableHead>Notes</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {doses.length === 0 ? (
                  <TableRow>
                    <TableCell>No radiation dose records yet.</TableCell>
                  </TableRow>
                ) : (
                  doses.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{orderLabel(row.orderId)}</TableCell>
                      <TableCell>{row.modality}</TableCell>
                      <TableCell>{row.bodyPart ?? '-'}</TableCell>
                      <TableCell>{row.doseLengthProduct ?? '-'}</TableCell>
                      <TableCell>{row.ctdiVol ?? '-'}</TableCell>
                      <TableCell>{row.doseAreaProduct ?? '-'}</TableCell>
                      <TableCell>{row.entranceSkinDose ?? '-'}</TableCell>
                      <TableCell>{row.effectiveDose ?? '-'}</TableCell>
                      <TableCell>{row.exposureCount}</TableCell>
                      <TableCell>{formatDateTime(row.acquisitionDatetime)}</TableCell>
                      <TableCell>{row.notes ?? '-'}</TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'PACS / DICOM config' ? (
        <Stack gap={12}>
          <RadiologyConnectorPanel apiFetch={apiFetch} onNotice={setNotice} />
          <Can anyOf="radiology:manage:config">
            <ContentPanel>
              <h3 style={{ marginTop: 0 }}>Add DICOM / PACS / MWL configuration</h3>
              <Stack gap={10}>
                <Stack direction="row" gap={8} wrap align="flex-end">
                  <div style={{ width: 120 }}>
                    <Select
                      label="Config type"
                      value={dicomForm.configType}
                      onChange={(e) => setDicomForm({ ...dicomForm, configType: e.target.value })}
                    >
                      {['PACS', 'MWL', 'DICOM'].map((value) => (
                        <option key={value} value={value}>
                          {value}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 180 }}>
                    <Input label="Name" value={dicomForm.name} onChange={(e) => setDicomForm({ ...dicomForm, name: e.target.value })} />
                  </div>
                  <div style={{ width: 130 }}>
                    <Input
                      label="AE title"
                      value={dicomForm.aeTitle}
                      onChange={(e) => setDicomForm({ ...dicomForm, aeTitle: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 160 }}>
                    <Input label="Host" value={dicomForm.host} onChange={(e) => setDicomForm({ ...dicomForm, host: e.target.value })} />
                  </div>
                  <div style={{ width: 100 }}>
                    <Input label="Port" type="number" value={dicomForm.port} onChange={(e) => setDicomForm({ ...dicomForm, port: e.target.value })} />
                  </div>
                  <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                    <input type="checkbox" checked={dicomForm.tlsEnabled} onChange={(e) => setDicomForm({ ...dicomForm, tlsEnabled: e.target.checked })} />
                    TLS
                  </label>
                  <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                    <input type="checkbox" checked={dicomForm.mwlEnabled} onChange={(e) => setDicomForm({ ...dicomForm, mwlEnabled: e.target.checked })} />
                    MWL enabled
                  </label>
                  <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                    <input type="checkbox" checked={dicomForm.isActive} onChange={(e) => setDicomForm({ ...dicomForm, isActive: e.target.checked })} />
                    Active
                  </label>
                </Stack>
                <Stack direction="row" gap={8} wrap align="flex-end">
                  <div style={{ flex: 1, minWidth: 240 }}>
                    <Input
                      label="PACS URL"
                      placeholder="https://pacs.example.org"
                      value={dicomForm.pacsUrl}
                      onChange={(e) => setDicomForm({ ...dicomForm, pacsUrl: e.target.value })}
                    />
                  </div>
                  <div style={{ flex: 1, minWidth: 200 }}>
                    <Input label="Notes" value={dicomForm.notes} onChange={(e) => setDicomForm({ ...dicomForm, notes: e.target.value })} />
                  </div>
                  <Button loading={working === 'dicom'} onClick={() => void saveDicomConfig()}>
                    Save config
                  </Button>
                </Stack>
              </Stack>
            </ContentPanel>
          </Can>

          <ContentPanel>
            <Stack direction="row" gap={8} align="flex-end" wrap>
              <h3 style={{ margin: 0 }}>Configuration records</h3>
              <Button variant="outline" onClick={() => void loadDicomConfigs()}>
                {t('Refresh')}
              </Button>
            </Stack>
            <div style={{ height: 12 }} />
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Type</TableHead>
                  <TableHead>Name</TableHead>
                  <TableHead>AE title</TableHead>
                  <TableHead>Endpoint</TableHead>
                  <TableHead>TLS</TableHead>
                  <TableHead>MWL</TableHead>
                  <TableHead>PACS URL</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {dicomConfigs.length === 0 ? (
                  <TableRow>
                    <TableCell>No DICOM configuration records.</TableCell>
                  </TableRow>
                ) : (
                  dicomConfigs.map((config) => (
                    <TableRow key={config.id}>
                      <TableCell>
                        <Badge variant="information">{config.configType}</Badge>
                      </TableCell>
                      <TableCell>{config.name}</TableCell>
                      <TableCell>{config.aeTitle}</TableCell>
                      <TableCell>{`${config.host}:${config.port}`}</TableCell>
                      <TableCell>{config.tlsEnabled ? 'Yes' : 'No'}</TableCell>
                      <TableCell>{config.mwlEnabled ? 'Yes' : 'No'}</TableCell>
                      <TableCell>{config.pacsUrl ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={config.isActive ? 'success' : 'neutral'}>{statusLabel(config.isActive ? 'ACTIVE' : 'INACTIVE')}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="radiology:manage:config">
                          <Button
                            size="sm"
                            variant="outline"
                            loading={working === `dicom-${config.id}`}
                            onClick={() => void toggleDicomConfig(config)}
                          >
                            {config.isActive ? 'Deactivate' : 'Activate'}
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
      ) : null}

      {tab === 'Teleradiology' ? (
        <Stack gap={12}>
          <RadiologyTeleradPanel apiFetch={apiFetch} onNotice={setNotice} />
          <Can anyOf="radiology:assign:telerad">
            <ContentPanel>
              <h3 style={{ marginTop: 0 }}>Assign teleradiology case</h3>
              <Stack direction="row" gap={8} wrap align="flex-end">
                <div style={{ width: 280 }}>
                  <Select label="Imaging order" value={assignOrderId} onChange={(e) => setAssignOrderId(e.target.value)}>
                    <option value="">Select order</option>
                    {orders.map((order) => (
                      <option key={order.id} value={order.id}>
                        {order.accession} · {order.modality} {order.bodyPart}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 260 }}>
                  <StaffPicker
                    apiFetch={apiFetch}
                    value={assignee}
                    onChange={(next) => {
                      setAssignee(next);
                      setAssignForm((prev) => ({ ...prev, assignedTo: next[0]?.id ?? '' }));
                    }}
                    label="Assigned radiologist"
                  />
                </div>
                <div style={{ width: 180 }}>
                  <Input
                    label="Remote organization"
                    value={assignForm.remoteOrganization}
                    onChange={(e) => setAssignForm({ ...assignForm, remoteOrganization: e.target.value })}
                  />
                </div>
                <div style={{ width: 210 }}>
                  <Input
                    label="Due"
                    type="datetime-local"
                    value={assignForm.dueAt}
                    onChange={(e) => setAssignForm({ ...assignForm, dueAt: e.target.value })}
                  />
                </div>
                <div style={{ flex: 1, minWidth: 140 }}>
                  <Input label="Notes" value={assignForm.notes} onChange={(e) => setAssignForm({ ...assignForm, notes: e.target.value })} />
                </div>
                <Button loading={working === 'assign'} onClick={() => void assignTeleradiology()}>
                  Assign case
                </Button>
              </Stack>
            </ContentPanel>
          </Can>

          <ContentPanel>
            <Stack direction="row" gap={8} align="flex-end" wrap>
              <div style={{ width: 180 }}>
                <Select label="Assignment status" value={assignmentStatusFilter} onChange={(e) => setAssignmentStatusFilter(e.target.value)}>
                  {['ALL', 'ASSIGNED', 'ACCEPTED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'].map((value) => (
                    <option key={value} value={value}>
                      {value === 'ALL' ? 'All statuses' : statusLabel(value)}
                    </option>
                  ))}
                </Select>
              </div>
              <Button variant="outline" onClick={() => void loadAssignments()}>
                {t('Refresh')}
              </Button>
            </Stack>
            <div style={{ height: 12 }} />
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Order</TableHead>
                  <TableHead>Assigned to</TableHead>
                  <TableHead>Organization</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>Assigned</TableHead>
                  <TableHead>Due</TableHead>
                  <TableHead>Completed</TableHead>
                  <TableHead>Note</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {assignments.length === 0 ? (
                  <TableRow>
                    <TableCell>No teleradiology assignments.</TableCell>
                  </TableRow>
                ) : (
                  assignments.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.accession ? `${row.accession} · ${row.modality ?? ''}` : shortId(row.orderId)}</TableCell>
                      <TableCell>{shortId(row.assignedTo)}</TableCell>
                      <TableCell>{row.remoteOrganization ?? '-'}</TableCell>
                      <TableCell>
                        <Badge
                          variant={
                            row.status === 'COMPLETED'
                              ? 'success'
                              : row.status === 'CANCELLED'
                                ? 'neutral'
                                : row.status === 'ASSIGNED'
                                  ? 'warning'
                                  : 'information'
                          }
                        >
                          {statusLabel(row.status)}
                        </Badge>
                      </TableCell>
                      <TableCell>{formatDateTime(row.assignedAt)}</TableCell>
                      <TableCell>{formatDateTime(row.dueAt)}</TableCell>
                      <TableCell>{formatDateTime(row.completedAt)}</TableCell>
                      <TableCell>{row.statusNote ?? row.notes ?? '-'}</TableCell>
                      <TableCell>
                        <Can anyOf="radiology:assign:telerad">
                          <Stack direction="row" gap={6} wrap>
                            {row.status === 'ASSIGNED' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                onClick={() => {
                                  setAssignmentNote('');
                                  setAssignmentTarget({ row, next: 'ACCEPTED' });
                                }}
                              >
                                Accept
                              </Button>
                            ) : null}
                            {row.status === 'ACCEPTED' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                onClick={() => {
                                  setAssignmentNote('');
                                  setAssignmentTarget({ row, next: 'IN_PROGRESS' });
                                }}
                              >
                                Start
                              </Button>
                            ) : null}
                            {row.status === 'IN_PROGRESS' ? (
                              <Button
                                size="sm"
                                onClick={() => {
                                  setAssignmentNote('');
                                  setAssignmentTarget({ row, next: 'COMPLETED' });
                                }}
                              >
                                Complete
                              </Button>
                            ) : null}
                            {['ASSIGNED', 'ACCEPTED', 'IN_PROGRESS'].includes(row.status) ? (
                              <Button
                                size="sm"
                                variant="ghost"
                                onClick={() => {
                                  setAssignmentNote('');
                                  setAssignmentTarget({ row, next: 'CANCELLED' });
                                }}
                              >
                                Cancel
                              </Button>
                            ) : null}
                          </Stack>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      <Modal
        open={criticalOpen}
        onClose={() => setCriticalOpen(false)}
        title={t('Raise critical finding')}
        footer={
          <>
            <Button variant="outline" onClick={() => setCriticalOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={working === 'critical'} onClick={() => void raiseCritical()}>
              Raise finding
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <Select label={t('Severity')} value={criticalSeverity} onChange={(e) => setCriticalSeverity(e.target.value)}>
            <option value="critical">{t('Critical')}</option>
            <option value="urgent">{t('Urgent')}</option>
          </Select>
          <Textarea label={t('Finding')} rows={3} value={criticalFinding} onChange={(e) => setCriticalFinding(e.target.value)} />
          <Input label="SLA minutes" type="number" value={criticalSla} onChange={(e) => setCriticalSla(e.target.value)} />
        </Stack>
      </Modal>

      <Modal
        open={ackTarget !== null}
        onClose={() => setAckTarget(null)}
        title="Acknowledge critical finding"
        description={ackTarget?.finding}
        footer={
          <>
            <Button variant="outline" onClick={() => setAckTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={working === `ack-${ackTarget?.id}`} onClick={() => void acknowledge()}>
              Confirm acknowledgement
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <Input label="Acknowledgement note" value={ackNote} onChange={(e) => setAckNote(e.target.value)} />
        </Stack>
      </Modal>

      <Modal
        open={historyTarget !== null}
        onClose={() => setHistoryTarget(null)}
        title="Critical finding acknowledgement history"
        footer={
          <Button variant="outline" onClick={() => setHistoryTarget(null)}>
            {t('Close')}
          </Button>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          {historyRows.length === 0 ? (
            <StatusIndicator tone="information" label="No acknowledgement entries." />
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Actor')}</TableHead>
                  <TableHead>{t('Note')}</TableHead>
                  <TableHead>{t('Occurred')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {historyRows.map((entry) => (
                  <TableRow key={entry.id}>
                    <TableCell>{shortId(entry.actorId)}</TableCell>
                    <TableCell>{entry.note ?? '-'}</TableCell>
                    <TableCell>{formatDateTime(entry.occurredAt)}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
        </Stack>
      </Modal>

      <Modal
        open={assignmentTarget !== null}
        onClose={() => setAssignmentTarget(null)}
        title={assignmentTarget ? `Mark case ${statusLabel(assignmentTarget.next)}` : 'Update teleradiology case'}
        description={assignmentTarget ? orderLabel(assignmentTarget.row.orderId) : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setAssignmentTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={working === `assignment-${assignmentTarget?.row.id}`} onClick={() => void confirmAssignmentTransition()}>
              Confirm
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          <Input label="Status note (optional)" value={assignmentNote} onChange={(e) => setAssignmentNote(e.target.value)} />
        </Stack>
      </Modal>

      <Modal
        open={templateOpen}
        onClose={() => setTemplateOpen(false)}
        title="Save report template"
        footer={
          <>
            <Button variant="outline" onClick={() => setTemplateOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={working === 'template'} onClick={() => void saveTemplate()}>
              Save template
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <Stack direction="row" gap={8}>
            <div style={{ flex: 1 }}>
              <Input label="Template code" value={templateForm.code} onChange={(e) => setTemplateForm({ ...templateForm, code: e.target.value })} />
            </div>
            <div style={{ flex: 2 }}>
              <Input label="Template name" value={templateForm.name} onChange={(e) => setTemplateForm({ ...templateForm, name: e.target.value })} />
            </div>
          </Stack>
          <Stack direction="row" gap={8}>
            <div style={{ flex: 1 }}>
              <Input label={t('Modality')} value={templateForm.modality} onChange={(e) => setTemplateForm({ ...templateForm, modality: e.target.value })} />
            </div>
            <div style={{ flex: 1 }}>
              <Input label={t('Body part')} value={templateForm.bodyPart} onChange={(e) => setTemplateForm({ ...templateForm, bodyPart: e.target.value })} />
            </div>
          </Stack>
          <Textarea
            label="Findings template"
            rows={4}
            value={templateForm.findingsTemplate}
            onChange={(e) => setTemplateForm({ ...templateForm, findingsTemplate: e.target.value })}
          />
          <Textarea
            label="Impression template"
            rows={2}
            value={templateForm.impressionTemplate}
            onChange={(e) => setTemplateForm({ ...templateForm, impressionTemplate: e.target.value })}
          />
        </Stack>
      </Modal>
    </Stack>
  );
}
