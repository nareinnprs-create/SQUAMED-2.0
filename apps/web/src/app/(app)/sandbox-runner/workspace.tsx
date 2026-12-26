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

const HTTP_METHODS = ['GET', 'POST', 'PUT', 'PATCH', 'DELETE'];

interface SandboxEndpoint {
  id: string;
  endpointCode: string;
  name: string;
  baseUrl: string | null;
  authRef: string | null;
  status: string;
}

interface SandboxCase {
  id: string;
  caseCode: string;
  name: string;
  endpointId: string | null;
  method: string;
  path: string | null;
  requestBody: string | null;
  expectedStatus: number | null;
  assertionsJson: string | null;
  status: string;
}

interface SandboxRun {
  id: string;
  caseId: string | null;
  status: string;
  actualStatus: number | null;
  responseBody: string | null;
  durationMs: number | null;
  startedAt: string | null;
  completedAt: string | null;
}

interface SandboxEvidence {
  id: string;
  runId: string | null;
  evidenceRef: string | null;
  status: string;
  attachedAt: string | null;
}

interface SandboxSchedule {
  id: string;
  suiteCode: string;
  cronExpr: string | null;
  status: string;
  lastRunAt: string | null;
}

interface SandboxCertificate {
  id: string;
  suiteCode: string;
  certificateRef: string | null;
  validUntil: string | null;
  status: string;
  issuedAt: string | null;
}

interface Summary {
  endpoints: number;
  activeEndpoints: number;
  cases: number;
  runs: number;
  runsPassed: number;
  runsFailed: number;
  evidenceAttached: number;
  activeSchedules: number;
  certifiedCertificates: number;
}

const emptyEndpointForm = { endpointCode: '', name: '', baseUrl: '', authRef: '' };
const emptyCaseForm = {
  caseCode: '',
  name: '',
  endpointId: '',
  method: 'GET',
  path: '',
  requestBody: '',
  expectedStatus: '200',
  assertionsJson: '',
};
const emptyRunForm = { caseId: '' };
const emptyEvidenceForm = { runId: '', evidenceRef: '' };
const emptyScheduleForm = { suiteCode: '', cronExpr: '' };
const emptyCertificateForm = { suiteCode: '', certificateRef: '', validUntil: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['PASSED', 'ACTIVE', 'VERIFIED', 'CERTIFIED'].includes(upper)) return 'success';
  if (['FAILED', 'INACTIVE', 'EXPIRED'].includes(upper)) return 'critical';
  if (['QUEUED', 'PENDING'].includes(upper)) return 'warning';
  if (['RUNNING'].includes(upper)) return 'information';
  return 'neutral';
}

export function SandboxRunnerWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('endpoints');
  const [endpoints, setEndpoints] = useState<SandboxEndpoint[]>([]);
  const [cases, setCases] = useState<SandboxCase[]>([]);
  const [runs, setRuns] = useState<SandboxRun[]>([]);
  const [evidence, setEvidence] = useState<SandboxEvidence[]>([]);
  const [schedules, setSchedules] = useState<SandboxSchedule[]>([]);
  const [certificates, setCertificates] = useState<SandboxCertificate[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [endpointForm, setEndpointForm] = useState(emptyEndpointForm);
  const [caseForm, setCaseForm] = useState(emptyCaseForm);
  const [runForm, setRunForm] = useState(emptyRunForm);
  const [evidenceForm, setEvidenceForm] = useState(emptyEvidenceForm);
  const [scheduleForm, setScheduleForm] = useState(emptyScheduleForm);
  const [certificateForm, setCertificateForm] = useState(emptyCertificateForm);

  const load = useCallback(async () => {
    try {
      const [ep, cs, rn, ev, sc, ct, sum] = await Promise.all([
        apiFetch<SandboxEndpoint[]>('/sandbox-runner/endpoints').catch(() => [] as SandboxEndpoint[]),
        apiFetch<SandboxCase[]>('/sandbox-runner/cases').catch(() => [] as SandboxCase[]),
        apiFetch<SandboxRun[]>('/sandbox-runner/runs').catch(() => [] as SandboxRun[]),
        apiFetch<SandboxEvidence[]>('/sandbox-runner/evidence').catch(() => [] as SandboxEvidence[]),
        apiFetch<SandboxSchedule[]>('/sandbox-runner/schedules').catch(() => [] as SandboxSchedule[]),
        apiFetch<SandboxCertificate[]>('/sandbox-runner/certificates').catch(() => [] as SandboxCertificate[]),
        apiFetch<Summary>('/sandbox-runner/summary').catch(() => null),
      ]);
      setEndpoints(Array.isArray(ep) ? ep : []);
      setCases(Array.isArray(cs) ? cs : []);
      setRuns(Array.isArray(rn) ? rn : []);
      setEvidence(Array.isArray(ev) ? ev : []);
      setSchedules(Array.isArray(sc) ? sc : []);
      setCertificates(Array.isArray(ct) ? ct : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load sandbox runner workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['sandboxrun'], load);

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

  async function createEndpoint() {
    const ok = await act('/sandbox-runner/endpoints', 'endpoint', {
      endpointCode: endpointForm.endpointCode,
      name: endpointForm.name,
      baseUrl: endpointForm.baseUrl || null,
      authRef: endpointForm.authRef || null,
    });
    if (ok) {
      setEndpointForm(emptyEndpointForm);
      setNotice('Endpoint saved.');
    }
  }

  async function createCase() {
    const ok = await act('/sandbox-runner/cases', 'case', {
      caseCode: caseForm.caseCode,
      name: caseForm.name,
      endpointId: caseForm.endpointId || null,
      method: caseForm.method,
      path: caseForm.path || null,
      requestBody: caseForm.requestBody || null,
      expectedStatus: caseForm.expectedStatus ? Number(caseForm.expectedStatus) : null,
      assertionsJson: caseForm.assertionsJson || null,
    });
    if (ok) {
      setCaseForm(emptyCaseForm);
      setNotice('Test case saved.');
    }
  }

  async function createRun() {
    const ok = await act('/sandbox-runner/runs', 'run', { caseId: runForm.caseId || null });
    if (ok) {
      setRunForm(emptyRunForm);
      setNotice('Run queued.');
    }
  }

  async function createEvidence() {
    const ok = await act('/sandbox-runner/evidence', 'evidence', {
      runId: evidenceForm.runId || null,
      evidenceRef: evidenceForm.evidenceRef || null,
    });
    if (ok) {
      setEvidenceForm(emptyEvidenceForm);
      setNotice('Evidence attached.');
    }
  }

  async function createSchedule() {
    const ok = await act('/sandbox-runner/schedules', 'schedule', {
      suiteCode: scheduleForm.suiteCode,
      cronExpr: scheduleForm.cronExpr || null,
    });
    if (ok) {
      setScheduleForm(emptyScheduleForm);
      setNotice('Schedule saved.');
    }
  }

  async function createCertificate() {
    const ok = await act('/sandbox-runner/certificates', 'certificate', {
      suiteCode: certificateForm.suiteCode,
      certificateRef: certificateForm.certificateRef || null,
      validUntil: certificateForm.validUntil || null,
    });
    if (ok) {
      setCertificateForm(emptyCertificateForm);
      setNotice('Certificate created.');
    }
  }

  const cards = summary
    ? [
        { label: 'Endpoints', value: String(summary.endpoints ?? 0) },
        { label: 'Active endpoints', value: String(summary.activeEndpoints ?? 0) },
        { label: 'Test cases', value: String(summary.cases ?? 0) },
        { label: 'Runs passed', value: String(summary.runsPassed ?? 0) },
        { label: 'Runs failed', value: String(summary.runsFailed ?? 0) },
        { label: 'Evidence attached', value: String(summary.evidenceAttached ?? 0) },
        { label: 'Active schedules', value: String(summary.activeSchedules ?? 0) },
        { label: 'Certified', value: String(summary.certifiedCertificates ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Sandbox Certification Runner')}
        description="Integration sandbox endpoints, test cases, dry-run and HTTP execution, evidence, schedules and certification."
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
            <TabsTrigger value="endpoints">Endpoints</TabsTrigger>
            <TabsTrigger value="cases">Cases</TabsTrigger>
            <TabsTrigger value="runs">Runs</TabsTrigger>
            <TabsTrigger value="evidence">Evidence</TabsTrigger>
            <TabsTrigger value="schedules">Schedules</TabsTrigger>
            <TabsTrigger value="certificates">Certificates</TabsTrigger>
          </TabsList>

          <TabsContent value="endpoints">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Base URL</TableHead>
                      <TableHead>Auth ref</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {endpoints.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No sandbox endpoints configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {endpoints.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.endpointCode}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.baseUrl ?? '-'}</TableCell>
                        <TableCell>{row.authRef ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="sandboxrun:write:sandbox">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `endpoint-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/sandbox-runner/endpoints/${row.id}/status`,
                                  `endpoint-${row.id}`,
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

              <Can anyOf="sandboxrun:write:sandbox">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New endpoint</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Endpoint code" value={endpointForm.endpointCode} onChange={(e) => setEndpointForm({ ...endpointForm, endpointCode: e.target.value })} />
                      <Input label="Endpoint name" value={endpointForm.name} onChange={(e) => setEndpointForm({ ...endpointForm, name: e.target.value })} />
                      <Input label="Base URL" value={endpointForm.baseUrl} onChange={(e) => setEndpointForm({ ...endpointForm, baseUrl: e.target.value })} />
                      <Input label="Auth ref" value={endpointForm.authRef} onChange={(e) => setEndpointForm({ ...endpointForm, authRef: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'endpoint' || !endpointForm.endpointCode.trim() || !endpointForm.name.trim()}
                        onClick={() => void createEndpoint()}
                      >
                        Create endpoint
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="cases">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Method</TableHead>
                      <TableHead>Path</TableHead>
                      <TableHead>Expected</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {cases.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No test cases defined.</TableCell>
                      </TableRow>
                    ) : null}
                    {cases.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.caseCode}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.method}</TableCell>
                        <TableCell>{row.path ?? '-'}</TableCell>
                        <TableCell>{row.expectedStatus ?? 200}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="sandboxrun:write:sandbox">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `case-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/sandbox-runner/cases/${row.id}/status`,
                                  `case-${row.id}`,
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

              <Can anyOf="sandboxrun:write:sandbox">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New test case</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Case code" value={caseForm.caseCode} onChange={(e) => setCaseForm({ ...caseForm, caseCode: e.target.value })} />
                      <Input label="Case name" value={caseForm.name} onChange={(e) => setCaseForm({ ...caseForm, name: e.target.value })} />
                      <Select label="Case endpoint" value={caseForm.endpointId} onChange={(e) => setCaseForm({ ...caseForm, endpointId: e.target.value })}>
                        <option value="">None</option>
                        {endpoints.map((ep) => (
                          <option key={ep.id} value={ep.id}>
                            {ep.endpointCode}
                          </option>
                        ))}
                      </Select>
                      <Select label="HTTP method" value={caseForm.method} onChange={(e) => setCaseForm({ ...caseForm, method: e.target.value })}>
                        {HTTP_METHODS.map((m) => (
                          <option key={m} value={m}>
                            {m}
                          </option>
                        ))}
                      </Select>
                      <Input label="Request path" value={caseForm.path} onChange={(e) => setCaseForm({ ...caseForm, path: e.target.value })} />
                      <Input label="Expected status" value={caseForm.expectedStatus} onChange={(e) => setCaseForm({ ...caseForm, expectedStatus: e.target.value })} />
                      <Input label="Assertions JSON" value={caseForm.assertionsJson} onChange={(e) => setCaseForm({ ...caseForm, assertionsJson: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Request body"
                      rows={2}
                      value={caseForm.requestBody}
                      onChange={(e) => setCaseForm({ ...caseForm, requestBody: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'case' || !caseForm.caseCode.trim() || !caseForm.name.trim()}
                        onClick={() => void createCase()}
                      >
                        Create case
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
                      <TableHead>Run</TableHead>
                      <TableHead>Case</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Actual</TableHead>
                      <TableHead>Duration (ms)</TableHead>
                      <TableHead>Response</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {runs.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No test runs recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {runs.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.id.slice(0, 8)}</TableCell>
                        <TableCell>{row.caseId ? row.caseId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.actualStatus ?? '-'}</TableCell>
                        <TableCell>{row.durationMs ?? '-'}</TableCell>
                        <TableCell>{row.responseBody ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="sandboxrun:execute:test">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {['QUEUED', 'RUNNING'].includes(row.status) ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `run-${row.id}`}
                                    onClick={() =>
                                      void act(`/sandbox-runner/runs/${row.id}/status`, `run-${row.id}`, { status: 'RUNNING' }, 'PATCH')
                                    }
                                  >
                                    Run
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `run-${row.id}`}
                                    onClick={() =>
                                      void act(`/sandbox-runner/runs/${row.id}/status`, `run-${row.id}`, { status: 'FAILED' }, 'PATCH')
                                    }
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

              <Can anyOf="sandboxrun:execute:test">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Queue run</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <Select label="Run case" value={runForm.caseId} onChange={(e) => setRunForm({ ...runForm, caseId: e.target.value })}>
                      <option value="">No case</option>
                      {cases.map((c) => (
                        <option key={c.id} value={c.id}>
                          {c.caseCode}
                        </option>
                      ))}
                    </Select>
                    <div>
                      <Button disabled={busy === 'run'} onClick={() => void createRun()}>
                        Queue run
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="evidence">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Run</TableHead>
                      <TableHead>Evidence ref</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Attached at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {evidence.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No evidence attached.</TableCell>
                      </TableRow>
                    ) : null}
                    {evidence.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.runId ? row.runId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.evidenceRef ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.attachedAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="sandboxrun:write:sandbox">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Attach evidence</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Select label="Evidence run" value={evidenceForm.runId} onChange={(e) => setEvidenceForm({ ...evidenceForm, runId: e.target.value })}>
                        <option value="">None</option>
                        {runs.map((r) => (
                          <option key={r.id} value={r.id}>
                            {r.id.slice(0, 8)}
                          </option>
                        ))}
                      </Select>
                      <Input label="Evidence ref" value={evidenceForm.evidenceRef} onChange={(e) => setEvidenceForm({ ...evidenceForm, evidenceRef: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'evidence' || !evidenceForm.evidenceRef.trim()} onClick={() => void createEvidence()}>
                        Attach evidence
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="schedules">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Suite</TableHead>
                      <TableHead>Cron</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Last run</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {schedules.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No schedules configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {schedules.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.suiteCode}</TableCell>
                        <TableCell>{row.cronExpr ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.lastRunAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="sandboxrun:write:sandbox">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `schedule-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/sandbox-runner/schedules/${row.id}/status`,
                                  `schedule-${row.id}`,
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

              <Can anyOf="sandboxrun:write:sandbox">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New schedule</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Schedule suite code" value={scheduleForm.suiteCode} onChange={(e) => setScheduleForm({ ...scheduleForm, suiteCode: e.target.value })} />
                      <Input label="Cron expression" value={scheduleForm.cronExpr} onChange={(e) => setScheduleForm({ ...scheduleForm, cronExpr: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'schedule' || !scheduleForm.suiteCode.trim()} onClick={() => void createSchedule()}>
                        Create schedule
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="certificates">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Suite</TableHead>
                      <TableHead>Certificate ref</TableHead>
                      <TableHead>Valid until</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Issued at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {certificates.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No certificates issued.</TableCell>
                      </TableRow>
                    ) : null}
                    {certificates.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.suiteCode}</TableCell>
                        <TableCell>{row.certificateRef ?? '-'}</TableCell>
                        <TableCell>{row.validUntil ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.issuedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="sandboxrun:write:sandbox">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'CERTIFIED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `cert-${row.id}`}
                                  onClick={() =>
                                    void act(`/sandbox-runner/certificates/${row.id}/status`, `cert-${row.id}`, { status: 'CERTIFIED' }, 'PATCH')
                                  }
                                >
                                  Certify
                                </Button>
                              ) : null}
                              {row.status !== 'EXPIRED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `cert-${row.id}`}
                                  onClick={() =>
                                    void act(`/sandbox-runner/certificates/${row.id}/status`, `cert-${row.id}`, { status: 'EXPIRED' }, 'PATCH')
                                  }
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

              <Can anyOf="sandboxrun:write:sandbox">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New certificate</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Certificate suite code" value={certificateForm.suiteCode} onChange={(e) => setCertificateForm({ ...certificateForm, suiteCode: e.target.value })} />
                      <Input label="Certificate ref" value={certificateForm.certificateRef} onChange={(e) => setCertificateForm({ ...certificateForm, certificateRef: e.target.value })} />
                      <Input
                        label="Valid until"
                        type="date"
                        value={certificateForm.validUntil}
                        onChange={(e) => setCertificateForm({ ...certificateForm, validUntil: e.target.value })}
                      />
                    </div>
                    <div>
                      <Button disabled={busy === 'certificate' || !certificateForm.suiteCode.trim()} onClick={() => void createCertificate()}>
                        Create certificate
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
