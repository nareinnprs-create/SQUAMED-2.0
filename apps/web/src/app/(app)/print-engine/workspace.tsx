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

const PRINT_TYPES = ['INVOICE', 'RECEIPT', 'DISCHARGE', 'CONSENT', 'STATUTORY', 'LABEL', 'REPORT'];
const STATUTORY_CODES = ['MLC', 'PCPNDT_FORM_F', 'PCPNDT_FORM_III', 'BMW', 'NDPS', 'AERB', 'BIRTH_DEATH', 'IDSP', 'NABH'];
const REPORT_FORMATS = ['PDF', 'XLSX', 'CSV'];
const REPORT_RUN_STATUSES = ['QUEUED', 'COMPLETED', 'FAILED'];
const MIS_STATUSES = ['GENERATED', 'PUBLISHED'];

interface Template {
  id: string;
  templateCode: string;
  name: string;
  printType: string;
  paperSize: string;
  version: number;
  status: string;
}

interface PrintJob {
  id: string;
  templateCode: string;
  referenceRef: string | null;
  status: string;
  requestedAt: string | null;
  completedAt: string | null;
  fileRef: string | null;
}

interface StatutoryItem {
  id: string;
  printCode: string;
  title: string;
  status: string;
}

interface ScheduledReport {
  id: string;
  reportCode: string;
  name: string;
  cronExpr: string | null;
  format: string;
  status: string;
  lastRunAt: string | null;
}

interface ReportRun {
  id: string;
  scheduledReportId: string | null;
  period: string;
  status: string;
  outputRef: string | null;
  ranAt: string | null;
}

interface MisExport {
  id: string;
  period: string;
  status: string;
  generatedAt: string | null;
}

interface Summary {
  templates: number;
  activeTemplates: number;
  queuedJobs: number;
  printedJobs: number;
  failedJobs: number;
  activeStatutory: number;
  activeScheduledReports: number;
  completedReportRuns: number;
  publishedMisExports: number;
}

const emptyTemplateForm = { templateCode: '', name: '', printType: 'INVOICE', paperSize: 'A4', bodyHtml: '' };
const emptyJobForm = { templateCode: '', referenceRef: '', payloadJson: '' };
const emptyStatutoryForm = { printCode: 'MLC', title: '' };
const emptyScheduledForm = { reportCode: '', name: '', cronExpr: '', format: 'PDF' };
const emptyRunForm = { scheduledReportId: '', period: '', status: 'QUEUED', outputRef: '' };
const emptyMisForm = { period: '', payloadJson: '', status: 'GENERATED' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'PRINTED', 'COMPLETED', 'PUBLISHED', 'GENERATED'].includes(upper)) return 'success';
  if (['FAILED'].includes(upper)) return 'critical';
  if (['QUEUED', 'DRAFT'].includes(upper)) return 'warning';
  if (['RETIRED', 'INACTIVE'].includes(upper)) return 'neutral';
  return 'neutral';
}

export function PrintEngineWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('templates');
  const [templates, setTemplates] = useState<Template[]>([]);
  const [jobs, setJobs] = useState<PrintJob[]>([]);
  const [statutory, setStatutory] = useState<StatutoryItem[]>([]);
  const [scheduledReports, setScheduledReports] = useState<ScheduledReport[]>([]);
  const [reportRuns, setReportRuns] = useState<ReportRun[]>([]);
  const [misExports, setMisExports] = useState<MisExport[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [templateForm, setTemplateForm] = useState(emptyTemplateForm);
  const [jobForm, setJobForm] = useState(emptyJobForm);
  const [statutoryForm, setStatutoryForm] = useState(emptyStatutoryForm);
  const [scheduledForm, setScheduledForm] = useState(emptyScheduledForm);
  const [runForm, setRunForm] = useState(emptyRunForm);
  const [misForm, setMisForm] = useState(emptyMisForm);

  const load = useCallback(async () => {
    try {
      const [tpl, jb, st, sr, rr, mis, sum] = await Promise.all([
        apiFetch<Template[]>('/print-engine/templates').catch(() => [] as Template[]),
        apiFetch<PrintJob[]>('/print-engine/jobs').catch(() => [] as PrintJob[]),
        apiFetch<StatutoryItem[]>('/print-engine/statutory-library').catch(() => [] as StatutoryItem[]),
        apiFetch<ScheduledReport[]>('/print-engine/scheduled-reports').catch(() => [] as ScheduledReport[]),
        apiFetch<ReportRun[]>('/print-engine/report-runs').catch(() => [] as ReportRun[]),
        apiFetch<MisExport[]>('/print-engine/mis-exports').catch(() => [] as MisExport[]),
        apiFetch<Summary>('/print-engine/summary').catch(() => null),
      ]);
      setTemplates(Array.isArray(tpl) ? tpl : []);
      setJobs(Array.isArray(jb) ? jb : []);
      setStatutory(Array.isArray(st) ? st : []);
      setScheduledReports(Array.isArray(sr) ? sr : []);
      setReportRuns(Array.isArray(rr) ? rr : []);
      setMisExports(Array.isArray(mis) ? mis : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load print engine workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['printengine'], load);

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

  async function createTemplate() {
    const ok = await act('/print-engine/templates', 'template', {
      templateCode: templateForm.templateCode,
      name: templateForm.name,
      printType: templateForm.printType,
      paperSize: templateForm.paperSize,
      bodyHtml: templateForm.bodyHtml || null,
    });
    if (ok) {
      setTemplateForm(emptyTemplateForm);
      setNotice('Template created.');
    }
  }

  async function createJob() {
    const ok = await act('/print-engine/jobs', 'job', {
      templateCode: jobForm.templateCode,
      referenceRef: jobForm.referenceRef || null,
      payloadJson: jobForm.payloadJson || null,
    });
    if (ok) {
      setJobForm(emptyJobForm);
      setNotice('Print job queued.');
    }
  }

  async function createStatutory() {
    const ok = await act('/print-engine/statutory-library', 'statutory', {
      printCode: statutoryForm.printCode,
      title: statutoryForm.title,
    });
    if (ok) {
      setStatutoryForm(emptyStatutoryForm);
      setNotice('Statutory entry added.');
    }
  }

  async function createScheduledReport() {
    const ok = await act('/print-engine/scheduled-reports', 'scheduled', {
      reportCode: scheduledForm.reportCode,
      name: scheduledForm.name,
      cronExpr: scheduledForm.cronExpr || null,
      format: scheduledForm.format,
    });
    if (ok) {
      setScheduledForm(emptyScheduledForm);
      setNotice('Scheduled report created.');
    }
  }

  async function createReportRun() {
    const ok = await act('/print-engine/report-runs', 'run', {
      scheduledReportId: runForm.scheduledReportId || null,
      period: runForm.period,
      status: runForm.status,
      outputRef: runForm.outputRef || null,
    });
    if (ok) {
      setRunForm(emptyRunForm);
      setNotice('Report run recorded.');
    }
  }

  async function createMisExport() {
    const ok = await act('/print-engine/mis-exports', 'mis', {
      period: misForm.period,
      payloadJson: misForm.payloadJson || null,
      status: misForm.status,
    });
    if (ok) {
      setMisForm(emptyMisForm);
      setNotice('MIS export recorded.');
    }
  }

  const cards = summary
    ? [
        { label: 'Templates', value: String(summary.templates ?? 0) },
        { label: 'Active templates', value: String(summary.activeTemplates ?? 0) },
        { label: 'Queued jobs', value: String(summary.queuedJobs ?? 0) },
        { label: 'Printed jobs', value: String(summary.printedJobs ?? 0) },
        { label: 'Failed jobs', value: String(summary.failedJobs ?? 0) },
        { label: 'Active statutory', value: String(summary.activeStatutory ?? 0) },
        { label: 'Active scheduled reports', value: String(summary.activeScheduledReports ?? 0) },
        { label: 'Completed report runs', value: String(summary.completedReportRuns ?? 0) },
        { label: 'Published MIS exports', value: String(summary.publishedMisExports ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Print, PDF & Report Engine')}
        description="Print templates, PDF jobs, statutory print library, scheduled reports, report runs and MIS exports."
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
            <TabsTrigger value="templates">Templates</TabsTrigger>
            <TabsTrigger value="jobs">Jobs</TabsTrigger>
            <TabsTrigger value="statutory">Statutory library</TabsTrigger>
            <TabsTrigger value="scheduled">Scheduled reports</TabsTrigger>
            <TabsTrigger value="runs">Report runs</TabsTrigger>
            <TabsTrigger value="mis">MIS exports</TabsTrigger>
          </TabsList>

          <TabsContent value="templates">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Paper</TableHead>
                      <TableHead>Version</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {templates.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No print templates configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {templates.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.templateCode}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.printType}</TableCell>
                        <TableCell>{row.paperSize}</TableCell>
                        <TableCell>{row.version}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="printengine:manage:template">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'ACTIVE' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `tpl-${row.id}`}
                                  onClick={() => void act(`/print-engine/templates/${row.id}/status`, `tpl-${row.id}`, { status: 'ACTIVE' }, 'PATCH')}
                                >
                                  Activate
                                </Button>
                              ) : null}
                              {row.status !== 'RETIRED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `tpl-${row.id}`}
                                  onClick={() => void act(`/print-engine/templates/${row.id}/status`, `tpl-${row.id}`, { status: 'RETIRED' }, 'PATCH')}
                                >
                                  Retire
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

              <Can anyOf="printengine:manage:template">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New template</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Template code" value={templateForm.templateCode} onChange={(e) => setTemplateForm({ ...templateForm, templateCode: e.target.value })} />
                      <Input label="Template name" value={templateForm.name} onChange={(e) => setTemplateForm({ ...templateForm, name: e.target.value })} />
                      <Select label="Print type" value={templateForm.printType} onChange={(e) => setTemplateForm({ ...templateForm, printType: e.target.value })}>
                        {PRINT_TYPES.map((p) => (
                          <option key={p} value={p}>
                            {p}
                          </option>
                        ))}
                      </Select>
                      <Input label="Paper size" value={templateForm.paperSize} onChange={(e) => setTemplateForm({ ...templateForm, paperSize: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Template body HTML"
                      rows={2}
                      value={templateForm.bodyHtml}
                      onChange={(e) => setTemplateForm({ ...templateForm, bodyHtml: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'template' || !templateForm.templateCode.trim() || !templateForm.name.trim()}
                        onClick={() => void createTemplate()}
                      >
                        Create template
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="jobs">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Template</TableHead>
                      <TableHead>Reference</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Requested at</TableHead>
                      <TableHead>Completed at</TableHead>
                      <TableHead>File</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {jobs.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No print jobs recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {jobs.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.templateCode}</TableCell>
                        <TableCell>{row.referenceRef ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.requestedAt ?? '-'}</TableCell>
                        <TableCell>{row.completedAt ?? '-'}</TableCell>
                        <TableCell>{row.fileRef ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="printengine:write:print">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'QUEUED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `job-${row.id}`}
                                    onClick={() => void act(`/print-engine/jobs/${row.id}/status`, `job-${row.id}`, { status: 'PRINTED' }, 'PATCH')}
                                  >
                                    Mark printed
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `job-${row.id}`}
                                    onClick={() => void act(`/print-engine/jobs/${row.id}/status`, `job-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                  >
                                    Mark failed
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

              <Can anyOf="printengine:write:print">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Queue print job</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Job template code" value={jobForm.templateCode} onChange={(e) => setJobForm({ ...jobForm, templateCode: e.target.value })} />
                      <Input label="Job reference" value={jobForm.referenceRef} onChange={(e) => setJobForm({ ...jobForm, referenceRef: e.target.value })} />
                    </div>
                    <Input label="Job payload JSON" value={jobForm.payloadJson} onChange={(e) => setJobForm({ ...jobForm, payloadJson: e.target.value })} />
                    <div>
                      <Button disabled={busy === 'job' || !jobForm.templateCode.trim()} onClick={() => void createJob()}>
                        Queue job
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="statutory">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Title</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {statutory.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No statutory print entries.</TableCell>
                      </TableRow>
                    ) : null}
                    {statutory.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.printCode}</TableCell>
                        <TableCell>{row.title}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="printengine:write:print">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `st-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/print-engine/statutory-library/${row.id}/status`,
                                  `st-${row.id}`,
                                  { status: row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="printengine:write:print">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add statutory entry</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Select label="Statutory print code" value={statutoryForm.printCode} onChange={(e) => setStatutoryForm({ ...statutoryForm, printCode: e.target.value })}>
                        {STATUTORY_CODES.map((c) => (
                          <option key={c} value={c}>
                            {c}
                          </option>
                        ))}
                      </Select>
                      <Input label="Statutory title" value={statutoryForm.title} onChange={(e) => setStatutoryForm({ ...statutoryForm, title: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'statutory' || !statutoryForm.title.trim()} onClick={() => void createStatutory()}>
                        Add statutory entry
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="scheduled">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Cron</TableHead>
                      <TableHead>Format</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Last run</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {scheduledReports.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No scheduled reports configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {scheduledReports.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.reportCode}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.cronExpr ?? '-'}</TableCell>
                        <TableCell>{row.format}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.lastRunAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="printengine:write:print">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `sr-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/print-engine/scheduled-reports/${row.id}/status`,
                                  `sr-${row.id}`,
                                  { status: row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="printengine:write:print">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New scheduled report</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Report code" value={scheduledForm.reportCode} onChange={(e) => setScheduledForm({ ...scheduledForm, reportCode: e.target.value })} />
                      <Input label="Report name" value={scheduledForm.name} onChange={(e) => setScheduledForm({ ...scheduledForm, name: e.target.value })} />
                      <Input label="Cron expression" value={scheduledForm.cronExpr} onChange={(e) => setScheduledForm({ ...scheduledForm, cronExpr: e.target.value })} />
                      <Select label="Report format" value={scheduledForm.format} onChange={(e) => setScheduledForm({ ...scheduledForm, format: e.target.value })}>
                        {REPORT_FORMATS.map((f) => (
                          <option key={f} value={f}>
                            {f}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'scheduled' || !scheduledForm.reportCode.trim() || !scheduledForm.name.trim()}
                        onClick={() => void createScheduledReport()}
                      >
                        Create scheduled report
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="runs">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Period</TableHead>
                      <TableHead>Scheduled report</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Output</TableHead>
                      <TableHead>Ran at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {reportRuns.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No report runs recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {reportRuns.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.period}</TableCell>
                        <TableCell>{row.scheduledReportId ? row.scheduledReportId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.outputRef ?? '-'}</TableCell>
                        <TableCell>{row.ranAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="printengine:write:print">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record report run</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Run scheduled report ID" value={runForm.scheduledReportId} onChange={(e) => setRunForm({ ...runForm, scheduledReportId: e.target.value })} />
                      <Input label="Run period" value={runForm.period} onChange={(e) => setRunForm({ ...runForm, period: e.target.value })} />
                      <Select label="Run status" value={runForm.status} onChange={(e) => setRunForm({ ...runForm, status: e.target.value })}>
                        {REPORT_RUN_STATUSES.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                      <Input label="Run output reference" value={runForm.outputRef} onChange={(e) => setRunForm({ ...runForm, outputRef: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'run' || !runForm.period.trim()} onClick={() => void createReportRun()}>
                        Record report run
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="mis">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Period</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Generated at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {misExports.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={3}>No MIS exports recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {misExports.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.period}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.generatedAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="printengine:write:print">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New MIS export</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="MIS period" value={misForm.period} onChange={(e) => setMisForm({ ...misForm, period: e.target.value })} />
                      <Select label="MIS status" value={misForm.status} onChange={(e) => setMisForm({ ...misForm, status: e.target.value })}>
                        {MIS_STATUSES.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <Input label="MIS payload JSON" value={misForm.payloadJson} onChange={(e) => setMisForm({ ...misForm, payloadJson: e.target.value })} />
                    <div>
                      <Button disabled={busy === 'mis' || !misForm.period.trim()} onClick={() => void createMisExport()}>
                        Create MIS export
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
