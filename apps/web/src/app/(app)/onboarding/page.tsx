'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  PageHeader,
  Select,
  Spinner,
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
} from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { Can } from '@/components/can';
import { formatIndianDateTime } from '@/lib/format-inr';

interface WizardState {
  hospitalId: string;
  currentStep: string;
  completedSteps: string[];
  goLiveDate: string | null;
  owner: string | null;
  status: string;
  notes: string | null;
}

interface ImportJob {
  id: string;
  entityType: string;
  sourceName: string | null;
  status: string;
  totalRows: number;
  validRows: number;
  errorRows: number;
  importedRows: number;
  importedAt: string | null;
  createdAt: string | null;
}

interface ImportRow {
  id: string;
  rowNo: number;
  payload: Record<string, unknown>;
  status: string;
  errorMessage: string | null;
  targetId: string | null;
}

interface ImportDetail {
  job: ImportJob;
  rows: ImportRow[];
}

interface ImportTemplate {
  entityType: string;
  columns: string[];
  sampleCsv: string;
  notes: string;
}

interface ReconciliationReport {
  jobId: string;
  entityType: string;
  status: string;
  totalRows: number;
  validRows: number;
  errorRows: number;
  importedRows: number;
  targetTable: string;
  targetCountForHospital: number;
  errors: ImportRow[];
  generatedAt: string;
}

interface TrainingItem {
  id: string;
  roleName: string;
  title: string;
  description: string | null;
  required: boolean;
  status: string;
  completedAt: string | null;
}

interface CutoverItem {
  id: string;
  phase: string;
  title: string;
  owner: string | null;
  status: string;
  sortOrder: number;
  dueAt: string | null;
  completedAt: string | null;
  notes: string | null;
}

interface Readiness {
  wizard: WizardState;
  trainingTotal: number;
  trainingDone: number;
  requiredTrainingOpen: number;
  cutoverTotal: number;
  cutoverDone: number;
  blockedCutover: number;
  importJobs: ImportJob[];
  readyForGoLive: boolean;
}

const STEPS = ['imports', 'validation', 'masters', 'training', 'cutover', 'go-live'];

function parseCsv(text: string): Record<string, string>[] {
  const rows: string[][] = [];
  let current = '';
  let row: string[] = [];
  let inQuotes = false;
  for (let i = 0; i < text.length; i += 1) {
    const ch = text[i];
    if (inQuotes) {
      if (ch === '"' && text[i + 1] === '"') {
        current += '"';
        i += 1;
      } else if (ch === '"') {
        inQuotes = false;
      } else {
        current += ch;
      }
    } else if (ch === '"') {
      inQuotes = true;
    } else if (ch === ',') {
      row.push(current);
      current = '';
    } else if (ch === '\n' || ch === '\r') {
      if (ch === '\r' && text[i + 1] === '\n') i += 1;
      row.push(current);
      current = '';
      if (row.some((cell) => cell.trim() !== '')) rows.push(row);
      row = [];
    } else {
      current += ch;
    }
  }
  row.push(current);
  if (row.some((cell) => cell.trim() !== '')) rows.push(row);
  if (rows.length < 2) return [];
  const headers = (rows[0] ?? []).map((h) => h.trim());
  return rows.slice(1).map((cells) => {
    const record: Record<string, string> = {};
    headers.forEach((header, index) => {
      if (header) record[header] = (cells[index] ?? '').trim();
    });
    return record;
  });
}

function statusVariant(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  if (['IMPORTED', 'COMPLETED', 'DONE', 'LIVE', 'READY'].includes(status)) return 'success';
  if (['FAILED', 'ERROR', 'BLOCKED'].includes(status)) return 'critical';
  if (['VALIDATED', 'PENDING', 'IN_PROGRESS'].includes(status)) return 'warning';
  return 'neutral';
}

function errText(e: unknown, fallback: string): string {
  return e instanceof Error ? e.message : fallback;
}

export default function OnboardingPage() {
  const { apiFetch, isReady } = useApi();
  const [tab, setTab] = useState('wizard');
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const [wizard, setWizard] = useState<WizardState | null>(null);
  const [readiness, setReadiness] = useState<Readiness | null>(null);
  const [wizardForm, setWizardForm] = useState({
    currentStep: 'imports',
    completedSteps: [] as string[],
    goLiveDate: '',
    owner: '',
    status: 'IN_PROGRESS',
    notes: '',
  });
  const [wizardBusy, setWizardBusy] = useState(false);

  const [templates, setTemplates] = useState<ImportTemplate[]>([]);
  const [jobs, setJobs] = useState<ImportJob[]>([]);
  const [selectedJob, setSelectedJob] = useState<ImportDetail | null>(null);
  const [report, setReport] = useState<ReconciliationReport | null>(null);
  const [importEntity, setImportEntity] = useState('PATIENT');
  const [importSource, setImportSource] = useState('');
  const [csvText, setCsvText] = useState('');
  const [importBusy, setImportBusy] = useState<string | null>(null);

  const [training, setTraining] = useState<TrainingItem[]>([]);
  const [trainingForm, setTrainingForm] = useState({ roleName: 'RECEPTIONIST', title: '', description: '' });
  const [trainingBusy, setTrainingBusy] = useState<string | null>(null);

  const [cutover, setCutover] = useState<CutoverItem[]>([]);
  const [cutoverForm, setCutoverForm] = useState({ phase: 'T-1', title: '', owner: '', sortOrder: '10' });
  const [cutoverBusy, setCutoverBusy] = useState<string | null>(null);

  const loadWizard = useCallback(async () => {
    try {
      const [state, ready] = await Promise.all([
        apiFetch<WizardState>('/onboarding/wizard'),
        apiFetch<Readiness>('/onboarding/readiness'),
      ]);
      setWizard(state);
      setReadiness(ready);
      setWizardForm({
        currentStep: state.currentStep,
        completedSteps: state.completedSteps,
        goLiveDate: state.goLiveDate ?? '',
        owner: state.owner ?? '',
        status: state.status,
        notes: state.notes ?? '',
      });
    } catch (e) {
      setError(errText(e, 'Failed to load onboarding state'));
    }
  }, [apiFetch]);

  const loadImports = useCallback(async () => {
    try {
      const [tpl, list] = await Promise.all([
        apiFetch<ImportTemplate[]>('/onboarding/import-templates'),
        apiFetch<ImportJob[]>('/onboarding/imports'),
      ]);
      setTemplates(tpl ?? []);
      setJobs(list ?? []);
    } catch (e) {
      setError(errText(e, 'Failed to load imports'));
    }
  }, [apiFetch]);

  const loadChecklists = useCallback(async () => {
    try {
      const [trainingRows, cutoverRows] = await Promise.all([
        apiFetch<TrainingItem[]>('/onboarding/training'),
        apiFetch<CutoverItem[]>('/onboarding/cutover'),
      ]);
      setTraining(trainingRows ?? []);
      setCutover(cutoverRows ?? []);
    } catch (e) {
      setError(errText(e, 'Failed to load checklists'));
    }
  }, [apiFetch]);

  useEffect(() => {
    if (!isReady) return;
    setLoading(true);
    void Promise.all([loadWizard(), loadImports(), loadChecklists()]).finally(() => setLoading(false));
  }, [isReady, loadWizard, loadImports, loadChecklists]);

  async function saveWizard() {
    setWizardBusy(true);
    setError(null);
    setMessage(null);
    try {
      const saved = await apiFetch<WizardState>('/onboarding/wizard', {
        method: 'PUT',
        body: JSON.stringify({
          currentStep: wizardForm.currentStep,
          completedSteps: wizardForm.completedSteps,
          goLiveDate: wizardForm.goLiveDate || undefined,
          owner: wizardForm.owner,
          status: wizardForm.status,
          notes: wizardForm.notes,
        }),
      });
      setWizard(saved);
      setMessage('Onboarding wizard saved.');
      await loadWizard();
    } catch (e) {
      setError(errText(e, 'Failed to save wizard'));
    } finally {
      setWizardBusy(false);
    }
  }

  function toggleStep(step: string) {
    setWizardForm((prev) => ({
      ...prev,
      completedSteps: prev.completedSteps.includes(step)
        ? prev.completedSteps.filter((s) => s !== step)
        : [...prev.completedSteps, step],
    }));
  }

  async function createImport() {
    const rows = parseCsv(csvText);
    if (rows.length === 0) {
      setError('Paste or upload a CSV with a header row and at least one data row');
      return;
    }
    setImportBusy('create');
    setError(null);
    setMessage(null);
    setReport(null);
    try {
      const detail = await apiFetch<ImportDetail>('/onboarding/imports', {
        method: 'POST',
        body: JSON.stringify({ entityType: importEntity, sourceName: importSource || undefined, rows }),
      });
      setSelectedJob(detail);
      setMessage(`Validated ${detail.job.totalRows} rows: ${detail.job.validRows} valid, ${detail.job.errorRows} errors.`);
      await loadImports();
    } catch (e) {
      setError(errText(e, 'Failed to create import job'));
    } finally {
      setImportBusy(null);
    }
  }

  async function openJob(job: ImportJob) {
    setError(null);
    setReport(null);
    try {
      const detail = await apiFetch<ImportDetail>(`/onboarding/imports/${job.id}`);
      setSelectedJob(detail);
    } catch (e) {
      setError(errText(e, 'Failed to load import job'));
    }
  }

  async function runImport(jobId: string) {
    setImportBusy(`import:${jobId}`);
    setError(null);
    setMessage(null);
    try {
      const detail = await apiFetch<ImportDetail>(`/onboarding/imports/${jobId}/import`, { method: 'POST' });
      setSelectedJob(detail);
      setMessage(`Imported ${detail.job.importedRows} rows (${detail.job.errorRows} errors).`);
      await loadImports();
    } catch (e) {
      setError(errText(e, 'Import failed'));
    } finally {
      setImportBusy(null);
    }
  }

  async function loadReconciliation(jobId: string) {
    setImportBusy(`recon:${jobId}`);
    setError(null);
    try {
      const data = await apiFetch<ReconciliationReport>(`/onboarding/imports/${jobId}/reconciliation`);
      setReport(data);
    } catch (e) {
      setError(errText(e, 'Failed to load reconciliation report'));
    } finally {
      setImportBusy(null);
    }
  }

  async function addTraining() {
    if (!trainingForm.title.trim()) {
      setError('Training title is required');
      return;
    }
    setTrainingBusy('add');
    setError(null);
    try {
      await apiFetch<TrainingItem>('/onboarding/training', {
        method: 'POST',
        body: JSON.stringify({
          roleName: trainingForm.roleName,
          title: trainingForm.title.trim(),
          description: trainingForm.description.trim() || undefined,
        }),
      });
      setTrainingForm({ ...trainingForm, title: '', description: '' });
      await loadChecklists();
    } catch (e) {
      setError(errText(e, 'Failed to add training item'));
    } finally {
      setTrainingBusy(null);
    }
  }

  async function updateTraining(id: string, status: string) {
    setTrainingBusy(id);
    setError(null);
    try {
      await apiFetch<TrainingItem>(`/onboarding/training/${id}`, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      });
      await loadChecklists();
    } catch (e) {
      setError(errText(e, 'Failed to update training item'));
    } finally {
      setTrainingBusy(null);
    }
  }

  async function addCutover() {
    if (!cutoverForm.title.trim()) {
      setError('Cutover title is required');
      return;
    }
    setCutoverBusy('add');
    setError(null);
    try {
      const order = Number(cutoverForm.sortOrder);
      await apiFetch<CutoverItem>('/onboarding/cutover', {
        method: 'POST',
        body: JSON.stringify({
          phase: cutoverForm.phase,
          title: cutoverForm.title.trim(),
          owner: cutoverForm.owner.trim() || undefined,
          sortOrder: Number.isFinite(order) ? order : 10,
        }),
      });
      setCutoverForm({ ...cutoverForm, title: '', owner: '' });
      await loadChecklists();
    } catch (e) {
      setError(errText(e, 'Failed to add cutover item'));
    } finally {
      setCutoverBusy(null);
    }
  }

  async function updateCutover(id: string, status: string) {
    setCutoverBusy(id);
    setError(null);
    try {
      await apiFetch<CutoverItem>(`/onboarding/cutover/${id}`, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      });
      await loadChecklists();
    } catch (e) {
      setError(errText(e, 'Failed to update cutover item'));
    } finally {
      setCutoverBusy(null);
    }
  }

  const activeTemplate = templates.find((t) => t.entityType === importEntity);

  if (!isReady) {
    return (
      <div style={{ padding: 24, display: 'flex', alignItems: 'center', gap: 12 }}>
        <Spinner size="sm" />
        <span style={{ fontSize: 14, color: 'var(--sq-fg-muted)' }}>Loading onboarding workspace.</span>
      </div>
    );
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title="Migration & go-live"
        description="Import legacy data, reconcile, track training and run the cutover checklist."
        actions={
          readiness ? (
            <Badge variant={readiness.readyForGoLive ? 'success' : 'warning'} size="md">
              {readiness.readyForGoLive ? 'Ready for go-live' : 'Go-live checks open'}
            </Badge>
          ) : null
        }
      />
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {message ? <StatusIndicator tone="success" label={message} /> : null}
      {loading ? (
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 12 }}>
          <Spinner size="sm" />
          <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>Refreshing…</span>
        </div>
      ) : null}

      <Tabs value={tab} onValueChange={setTab}>
        <TabsList style={{ marginBottom: 16 }}>
          <TabsTrigger value="wizard">Wizard</TabsTrigger>
          <TabsTrigger value="imports">Data imports</TabsTrigger>
          <TabsTrigger value="training">Training checklist</TabsTrigger>
          <TabsTrigger value="cutover">Cutover checklist</TabsTrigger>
        </TabsList>

        <TabsContent value="wizard">
          <ContentPanel>
            <Stack gap={12}>
              {readiness ? (
                <div style={{ display: 'flex', gap: 16, flexWrap: 'wrap', fontSize: 13 }}>
                  <span>
                    Training: <strong>{readiness.trainingDone}/{readiness.trainingTotal}</strong> done ({readiness.requiredTrainingOpen} required open)
                  </span>
                  <span>
                    Cutover: <strong>{readiness.cutoverDone}/{readiness.cutoverTotal}</strong> done ({readiness.blockedCutover} blocked)
                  </span>
                  <span>
                    Import jobs: <strong>{readiness.importJobs.length}</strong>
                  </span>
                </div>
              ) : null}
              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                <div style={{ width: 180 }}>
                  <Select
                    label="Current step"
                    value={wizardForm.currentStep}
                    onChange={(e) => setWizardForm({ ...wizardForm, currentStep: e.target.value })}
                  >
                    {STEPS.map((step) => (
                      <option key={step} value={step}>
                        {step}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 180 }}>
                  <Select
                    label="Status"
                    value={wizardForm.status}
                    onChange={(e) => setWizardForm({ ...wizardForm, status: e.target.value })}
                  >
                    <option value="IN_PROGRESS">In progress</option>
                    <option value="READY">Ready</option>
                    <option value="LIVE">Live</option>
                  </Select>
                </div>
                <div style={{ width: 180 }}>
                  <Input
                    label="Go-live date"
                    type="date"
                    value={wizardForm.goLiveDate}
                    onChange={(e) => setWizardForm({ ...wizardForm, goLiveDate: e.target.value })}
                  />
                </div>
                <div style={{ width: 200 }}>
                  <Input
                    label="Owner"
                    value={wizardForm.owner}
                    onChange={(e) => setWizardForm({ ...wizardForm, owner: e.target.value })}
                  />
                </div>
              </div>
              <div>
                <div style={{ fontSize: 13, fontWeight: 500, marginBottom: 6 }}>Completed steps</div>
                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                  {STEPS.map((step) => {
                    const active = wizardForm.completedSteps.includes(step);
                    return (
                      <Button
                        key={step}
                        size="sm"
                        variant={active ? 'success' : 'outline'}
                        onClick={() => toggleStep(step)}
                      >
                        {active ? '✓ ' : ''}
                        {step}
                      </Button>
                    );
                  })}
                </div>
              </div>
              <Textarea
                label="Notes"
                rows={3}
                value={wizardForm.notes}
                onChange={(e) => setWizardForm({ ...wizardForm, notes: e.target.value })}
              />
              <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                <Can anyOf="onboarding:write:onboarding">
                  <Button loading={wizardBusy} onClick={() => void saveWizard()}>
                    Save wizard
                  </Button>
                </Can>
                {wizard?.hospitalId ? (
                  <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Hospital {wizard.hospitalId.slice(0, 8)}</span>
                ) : null}
              </div>
            </Stack>
          </ContentPanel>
        </TabsContent>

        <TabsContent value="imports">
          <Stack gap={12}>
            <ContentPanel>
              <Stack gap={10}>
                <strong style={{ fontSize: 14 }}>New import job</strong>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <div style={{ width: 170 }}>
                    <Select
                      label="Entity"
                      value={importEntity}
                      onChange={(e) => setImportEntity(e.target.value)}
                    >
                      <option value="PATIENT">Patients</option>
                      <option value="MASTER">Masters</option>
                      <option value="TARIFF">Tariffs</option>
                      <option value="STOCK">Stock</option>
                      <option value="VENDOR">Vendors</option>
                    </Select>
                  </div>
                  <div style={{ width: 220 }}>
                    <Input
                      label="Source name"
                      placeholder="Legacy HIS export"
                      value={importSource}
                      onChange={(e) => setImportSource(e.target.value)}
                    />
                  </div>
                  <input
                    type="file"
                    accept=".csv,text/csv,text/plain"
                    onChange={(e) => {
                      const f = e.target.files?.[0];
                      if (!f) return;
                      void f.text().then((text) => setCsvText(text));
                    }}
                  />
                </div>
                {activeTemplate ? (
                  <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                    <div>
                      <strong>Columns:</strong> {activeTemplate.columns.join(', ')}
                    </div>
                    <div style={{ marginTop: 4 }}>{activeTemplate.notes}</div>
                    <pre style={{ margin: '6px 0 0', fontSize: 11, overflowX: 'auto' }}>{activeTemplate.sampleCsv}</pre>
                    <Button size="sm" variant="ghost" onClick={() => setCsvText(activeTemplate.sampleCsv)}>
                      Use sample CSV
                    </Button>
                  </div>
                ) : null}
                <Textarea
                  label="CSV rows"
                  rows={6}
                  placeholder="Paste CSV with a header row"
                  value={csvText}
                  onChange={(e) => setCsvText(e.target.value)}
                />
                <div>
                  <Can anyOf="onboarding:write:onboarding">
                    <Button loading={importBusy === 'create'} onClick={() => void createImport()}>
                      Validate &amp; stage rows
                    </Button>
                  </Can>
                </div>
              </Stack>
            </ContentPanel>

            <ContentPanel>
              <strong style={{ fontSize: 14 }}>Import jobs</strong>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Entity</TableHead>
                    <TableHead>Source</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead>Total</TableHead>
                    <TableHead>Valid</TableHead>
                    <TableHead>Errors</TableHead>
                    <TableHead>Imported</TableHead>
                    <TableHead>Created</TableHead>
                    <TableHead>Actions</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {jobs.length === 0 ? (
                    <TableRow>
                      <TableCell>No import jobs yet.</TableCell>
                    </TableRow>
                  ) : (
                    jobs.map((job) => (
                      <TableRow key={job.id}>
                        <TableCell>{job.entityType}</TableCell>
                        <TableCell>{job.sourceName ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusVariant(job.status)}>{job.status}</Badge>
                        </TableCell>
                        <TableCell>{job.totalRows}</TableCell>
                        <TableCell>{job.validRows}</TableCell>
                        <TableCell>{job.errorRows}</TableCell>
                        <TableCell>{job.importedRows}</TableCell>
                        <TableCell>{job.createdAt ? formatIndianDateTime(job.createdAt) : '-'}</TableCell>
                        <TableCell>
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            <Button size="sm" variant="outline" onClick={() => void openJob(job)}>
                              View
                            </Button>
                            <Can anyOf="onboarding:write:onboarding">
                              {job.status === 'VALIDATED' || job.status === 'FAILED' ? (
                                <Button
                                  size="sm"
                                  loading={importBusy === `import:${job.id}`}
                                  onClick={() => void runImport(job.id)}
                                >
                                  Run import
                                </Button>
                              ) : null}
                            </Can>
                            <Button
                              size="sm"
                              variant="outline"
                              loading={importBusy === `recon:${job.id}`}
                              onClick={() => void loadReconciliation(job.id)}
                            >
                              Reconcile
                            </Button>
                          </div>
                        </TableCell>
                      </TableRow>
                    ))
                  )}
                </TableBody>
              </Table>
            </ContentPanel>

            {selectedJob ? (
              <ContentPanel>
                <Stack gap={8}>
                  <strong style={{ fontSize: 14 }}>
                    Job {selectedJob.job.entityType} · {selectedJob.job.status} ({selectedJob.job.validRows} valid,{' '}
                    {selectedJob.job.errorRows} errors)
                  </strong>
                  <Table>
                    <TableHeader>
                      <TableRow>
                        <TableHead>#</TableHead>
                        <TableHead>Status</TableHead>
                        <TableHead>Error</TableHead>
                        <TableHead>Target</TableHead>
                        <TableHead>Payload</TableHead>
                      </TableRow>
                    </TableHeader>
                    <TableBody>
                      {selectedJob.rows.map((row) => (
                        <TableRow key={row.id}>
                          <TableCell>{row.rowNo}</TableCell>
                          <TableCell>
                            <Badge variant={statusVariant(row.status)}>{row.status}</Badge>
                          </TableCell>
                          <TableCell>{row.errorMessage ?? '-'}</TableCell>
                          <TableCell>{row.targetId ? row.targetId.slice(0, 8) : '-'}</TableCell>
                          <TableCell>
                            <code style={{ fontSize: 11 }}>{JSON.stringify(row.payload)}</code>
                          </TableCell>
                        </TableRow>
                      ))}
                    </TableBody>
                  </Table>
                </Stack>
              </ContentPanel>
            ) : null}

            {report ? (
              <ContentPanel>
                <Stack gap={8}>
                  <strong style={{ fontSize: 14 }}>Reconciliation report</strong>
                  <div style={{ display: 'flex', gap: 16, flexWrap: 'wrap', fontSize: 13 }}>
                    <span>Entity: {report.entityType}</span>
                    <span>Status: {report.status}</span>
                    <span>Total: {report.totalRows}</span>
                    <span>Valid: {report.validRows}</span>
                    <span>Errors: {report.errorRows}</span>
                    <span>Imported: {report.importedRows}</span>
                    <span>
                      Target {report.targetTable}: <strong>{report.targetCountForHospital}</strong> records
                    </span>
                  </div>
                  {report.errors.length > 0 ? (
                    <Table>
                      <TableHeader>
                        <TableRow>
                          <TableHead>#</TableHead>
                          <TableHead>Error</TableHead>
                        </TableRow>
                      </TableHeader>
                      <TableBody>
                        {report.errors.map((row) => (
                          <TableRow key={row.id}>
                            <TableCell>{row.rowNo}</TableCell>
                            <TableCell>{row.errorMessage ?? 'Invalid row'}</TableCell>
                          </TableRow>
                        ))}
                      </TableBody>
                    </Table>
                  ) : (
                    <StatusIndicator tone="success" label="No validation errors in this job." />
                  )}
                </Stack>
              </ContentPanel>
            ) : null}
          </Stack>
        </TabsContent>

        <TabsContent value="training">
          <ContentPanel>
            <Stack gap={12}>
              <Can anyOf="onboarding:write:onboarding">
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <div style={{ width: 170 }}>
                    <Select
                      label="Role"
                      value={trainingForm.roleName}
                      onChange={(e) => setTrainingForm({ ...trainingForm, roleName: e.target.value })}
                    >
                      <option value="RECEPTIONIST">Receptionist</option>
                      <option value="DOCTOR">Doctor</option>
                      <option value="NURSE">Nurse</option>
                      <option value="BILLING_STAFF">Billing staff</option>
                      <option value="PHARMACIST">Pharmacist</option>
                      <option value="HOSPITAL_ADMIN">Hospital admin</option>
                    </Select>
                  </div>
                  <div style={{ width: 240 }}>
                    <Input
                      label="Title"
                      value={trainingForm.title}
                      onChange={(e) => setTrainingForm({ ...trainingForm, title: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 280 }}>
                    <Input
                      label="Description"
                      value={trainingForm.description}
                      onChange={(e) => setTrainingForm({ ...trainingForm, description: e.target.value })}
                    />
                  </div>
                  <Button loading={trainingBusy === 'add'} onClick={() => void addTraining()}>
                    Add training item
                  </Button>
                </div>
              </Can>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Role</TableHead>
                    <TableHead>Title</TableHead>
                    <TableHead>Required</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead>Completed</TableHead>
                    <TableHead>Actions</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {training.length === 0 ? (
                    <TableRow>
                      <TableCell>No training items configured.</TableCell>
                    </TableRow>
                  ) : (
                    training.map((item) => (
                      <TableRow key={item.id}>
                        <TableCell>{item.roleName}</TableCell>
                        <TableCell>
                          {item.title}
                          {item.description ? (
                            <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{item.description}</div>
                          ) : null}
                        </TableCell>
                        <TableCell>{item.required ? 'Yes' : 'No'}</TableCell>
                        <TableCell>
                          <Badge variant={statusVariant(item.status)}>{item.status}</Badge>
                        </TableCell>
                        <TableCell>{item.completedAt ? formatIndianDateTime(item.completedAt) : '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="onboarding:write:onboarding">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {item.status !== 'COMPLETED' ? (
                                <Button
                                  size="sm"
                                  loading={trainingBusy === item.id}
                                  onClick={() => void updateTraining(item.id, 'COMPLETED')}
                                >
                                  Mark complete
                                </Button>
                              ) : (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  loading={trainingBusy === item.id}
                                  onClick={() => void updateTraining(item.id, 'PENDING')}
                                >
                                  Reopen
                                </Button>
                              )}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))
                  )}
                </TableBody>
              </Table>
            </Stack>
          </ContentPanel>
        </TabsContent>

        <TabsContent value="cutover">
          <ContentPanel>
            <Stack gap={12}>
              <Can anyOf="onboarding:write:onboarding">
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <div style={{ width: 120 }}>
                    <Select
                      label="Phase"
                      value={cutoverForm.phase}
                      onChange={(e) => setCutoverForm({ ...cutoverForm, phase: e.target.value })}
                    >
                      <option value="T-7">T-7</option>
                      <option value="T-3">T-3</option>
                      <option value="T-1">T-1</option>
                      <option value="GO-LIVE">GO-LIVE</option>
                      <option value="T+1">T+1</option>
                    </Select>
                  </div>
                  <div style={{ width: 280 }}>
                    <Input
                      label="Title"
                      value={cutoverForm.title}
                      onChange={(e) => setCutoverForm({ ...cutoverForm, title: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 170 }}>
                    <Input
                      label="Owner"
                      value={cutoverForm.owner}
                      onChange={(e) => setCutoverForm({ ...cutoverForm, owner: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 90 }}>
                    <Input
                      label="Order"
                      type="number"
                      value={cutoverForm.sortOrder}
                      onChange={(e) => setCutoverForm({ ...cutoverForm, sortOrder: e.target.value })}
                    />
                  </div>
                  <Button loading={cutoverBusy === 'add'} onClick={() => void addCutover()}>
                    Add cutover item
                  </Button>
                </div>
              </Can>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Order</TableHead>
                    <TableHead>Phase</TableHead>
                    <TableHead>Title</TableHead>
                    <TableHead>Owner</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead>Completed</TableHead>
                    <TableHead>Actions</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {cutover.length === 0 ? (
                    <TableRow>
                      <TableCell>No cutover items configured.</TableCell>
                    </TableRow>
                  ) : (
                    cutover.map((item) => (
                      <TableRow key={item.id}>
                        <TableCell>{item.sortOrder}</TableCell>
                        <TableCell>{item.phase}</TableCell>
                        <TableCell>{item.title}</TableCell>
                        <TableCell>{item.owner ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusVariant(item.status)}>{item.status}</Badge>
                        </TableCell>
                        <TableCell>{item.completedAt ? formatIndianDateTime(item.completedAt) : '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="onboarding:write:onboarding">
                            <Select
                              aria-label="Cutover status"
                              value={item.status}
                              disabled={cutoverBusy === item.id}
                              onChange={(e) => void updateCutover(item.id, e.target.value)}
                              style={{ width: 140 }}
                            >
                              <option value="PENDING">Pending</option>
                              <option value="IN_PROGRESS">In progress</option>
                              <option value="DONE">Done</option>
                              <option value="BLOCKED">Blocked</option>
                            </Select>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))
                  )}
                </TableBody>
              </Table>
            </Stack>
          </ContentPanel>
        </TabsContent>
      </Tabs>
    </div>
  );
}
