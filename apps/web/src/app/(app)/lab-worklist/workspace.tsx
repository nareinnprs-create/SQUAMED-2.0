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
  Tabs,
  TabsContent,
  TabsList,
  TabsTrigger,
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { EntityField, PatientContextBanner, PatientField } from '../frontdesk/journey-ui';
import {
  LabWorklistBoard,
  type LabFlowAccession,
  type LabFlowCallback,
  type LabFlowReport,
  type LabFlowResult,
  type LabFlowRound,
  type LabFlowTask,
} from '@/components/ux/lab-worklist-board';

interface Summary {
  plannedRounds: number;
  activeRounds: number;
  pendingTasks: number;
  collectedTasks: number;
  accessionedSamples: number;
  criticalResults: number;
  pendingCallbacks: number;
  releasedReports: number;
}

const RESULT_FLAGS = ['NORMAL', 'HIGH', 'LOW', 'CRITICAL'];

const emptyRoundForm = { ward: '', roundDate: '', collectorId: '' };
const emptyTaskForm = { roundId: '', patientId: '', orderRef: '', sampleType: '', barcode: '' };
const emptyAccessionForm = { patientId: '', barcode: '', sampleType: '' };
const emptyResultForm = {
  accessionId: '',
  patientId: '',
  testName: '',
  resultValue: '',
  unit: '',
  flag: 'NORMAL',
};
const emptyCallbackForm = { resultId: '', patientId: '', calledTo: '' };
const emptyReportForm = { accessionId: '', patientId: '', reportRef: '' };

export function LabWorklistWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('rounds');
  const [rounds, setRounds] = useState<LabFlowRound[]>([]);
  const [tasks, setTasks] = useState<LabFlowTask[]>([]);
  const [accessions, setAccessions] = useState<LabFlowAccession[]>([]);
  const [results, setResults] = useState<LabFlowResult[]>([]);
  const [callbacks, setCallbacks] = useState<LabFlowCallback[]>([]);
  const [reports, setReports] = useState<LabFlowReport[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [roundForm, setRoundForm] = useState(emptyRoundForm);
  const [taskForm, setTaskForm] = useState(emptyTaskForm);
  const [accessionForm, setAccessionForm] = useState(emptyAccessionForm);
  const [resultForm, setResultForm] = useState(emptyResultForm);
  const [callbackForm, setCallbackForm] = useState(emptyCallbackForm);
  const [reportForm, setReportForm] = useState(emptyReportForm);

  const load = useCallback(async () => {
    try {
      const [rd, tk, ac, rs, cb, rp, sum] = await Promise.all([
        apiFetch<LabFlowRound[]>('/lab-flow/rounds').catch(() => [] as LabFlowRound[]),
        apiFetch<LabFlowTask[]>('/lab-flow/collection-tasks').catch(() => [] as LabFlowTask[]),
        apiFetch<LabFlowAccession[]>('/lab-flow/accessions').catch(() => [] as LabFlowAccession[]),
        apiFetch<LabFlowResult[]>('/lab-flow/results').catch(() => [] as LabFlowResult[]),
        apiFetch<LabFlowCallback[]>('/lab-flow/critical-callbacks').catch(() => [] as LabFlowCallback[]),
        apiFetch<LabFlowReport[]>('/lab-flow/reports').catch(() => [] as LabFlowReport[]),
        apiFetch<Summary>('/lab-flow/summary').catch(() => null),
      ]);
      setRounds(Array.isArray(rd) ? rd : []);
      setTasks(Array.isArray(tk) ? tk : []);
      setAccessions(Array.isArray(ac) ? ac : []);
      setResults(Array.isArray(rs) ? rs : []);
      setCallbacks(Array.isArray(cb) ? cb : []);
      setReports(Array.isArray(rp) ? rp : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load lab worklist');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['labflow'], load);

  async function act(path: string, key: string, body: Record<string, unknown>, method = 'POST') {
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

  async function createRound() {
    const ok = await act('/lab-flow/rounds', 'round', {
      ward: roundForm.ward || null,
      roundDate: roundForm.roundDate,
      collectorId: roundForm.collectorId || null,
    });
    if (ok) {
      setRoundForm(emptyRoundForm);
      setNotice('Collection round planned.');
    }
  }

  async function createTask() {
    const ok = await act('/lab-flow/collection-tasks', 'task', {
      roundId: taskForm.roundId || null,
      patientId: taskForm.patientId || null,
      orderRef: taskForm.orderRef || null,
      sampleType: taskForm.sampleType || null,
      barcode: taskForm.barcode || null,
    });
    if (ok) {
      setTaskForm(emptyTaskForm);
      setNotice('Collection task added.');
    }
  }

  async function createAccession() {
    const ok = await act('/lab-flow/accessions', 'accession', {
      patientId: accessionForm.patientId || null,
      barcode: accessionForm.barcode,
      sampleType: accessionForm.sampleType || null,
    });
    if (ok) {
      setAccessionForm(emptyAccessionForm);
      setNotice('Sample accessioned.');
    }
  }

  async function createResult() {
    const ok = await act('/lab-flow/results', 'result', {
      accessionId: resultForm.accessionId || null,
      patientId: resultForm.patientId || null,
      testName: resultForm.testName,
      resultValue: resultForm.resultValue || null,
      unit: resultForm.unit || null,
      flag: resultForm.flag,
    });
    if (ok) {
      setResultForm(emptyResultForm);
      setNotice('Result saved.');
    }
  }

  async function createCallback() {
    const ok = await act('/lab-flow/critical-callbacks', 'callback', {
      resultId: callbackForm.resultId || null,
      patientId: callbackForm.patientId || null,
      calledTo: callbackForm.calledTo || null,
    });
    if (ok) {
      setCallbackForm(emptyCallbackForm);
      setNotice('Critical callback logged.');
    }
  }

  async function createReport() {
    const ok = await act('/lab-flow/reports', 'report', {
      accessionId: reportForm.accessionId || null,
      patientId: reportForm.patientId || null,
      reportRef: reportForm.reportRef || null,
    });
    if (ok) {
      setReportForm(emptyReportForm);
      setNotice('Report created.');
    }
  }

  const cards = summary
    ? [
        { label: 'Planned rounds', value: String(summary.plannedRounds ?? 0) },
        { label: 'Active rounds', value: String(summary.activeRounds ?? 0) },
        { label: 'Pending tasks', value: String(summary.pendingTasks ?? 0) },
        { label: 'Collected tasks', value: String(summary.collectedTasks ?? 0) },
        { label: 'Accessioned samples', value: String(summary.accessionedSamples ?? 0) },
        { label: 'Critical results', value: String(summary.criticalResults ?? 0) },
        { label: 'Pending callbacks', value: String(summary.pendingCallbacks ?? 0) },
        { label: 'Released reports', value: String(summary.releasedReports ?? 0) },
      ]
    : [];

  const statusHandler =
    (base: string, prefix: string) =>
    (id: string, status: string) =>
      void act(`${base}/${id}/status`, `${prefix}-${id}`, { status }, 'PATCH');

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Lab Worklist & Collection')}
        description={t('Collection rounds, barcode accessioning, result entry, critical callbacks and report release.')}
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
                <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t(card.label)}</div>
                <div style={{ fontSize: 20, fontWeight: 600 }}>{card.value}</div>
              </ContentPanel>
            ))}
          </div>
        ) : null}

        <Tabs value={tab} onValueChange={setTab}>
          <TabsList>
            <TabsTrigger value="rounds">{t('Collection rounds')}</TabsTrigger>
            <TabsTrigger value="tasks">{t('Tasks')}</TabsTrigger>
            <TabsTrigger value="accessions">{t('Accessions')}</TabsTrigger>
            <TabsTrigger value="results">{t('Results')}</TabsTrigger>
            <TabsTrigger value="callbacks">{t('Critical callbacks')}</TabsTrigger>
            <TabsTrigger value="reports">{t('Reports')}</TabsTrigger>
          </TabsList>

          <TabsContent value="rounds">
            <Stack gap={16}>
              <LabWorklistBoard rounds={rounds} busy={busy} onRoundStatus={statusHandler('/lab-flow/rounds', 'round')} />
              <Can anyOf="labflow:write:lab">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Plan collection round')}</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Ward" value={roundForm.ward} onChange={(e) => setRoundForm({ ...roundForm, ward: e.target.value })} />
                      <Input
                        label="Round date"
                        type="date"
                        value={roundForm.roundDate}
                        onChange={(e) => setRoundForm({ ...roundForm, roundDate: e.target.value })}
                      />
                      <EntityField
                        apiFetch={apiFetch}
                        kind="staff"
                        label="Collector"
                        value={roundForm.collectorId}
                        onChange={(collectorId) => setRoundForm((f) => ({ ...f, collectorId }))}
                      />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'round' || !roundForm.roundDate}
                        onClick={() => void createRound()}
                      >
                        {t('Create round')}
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="tasks">
            <Stack gap={16}>
              <LabWorklistBoard tasks={tasks} busy={busy} onTaskStatus={statusHandler('/lab-flow/collection-tasks', 'task')} />
              <Can anyOf="labflow:write:lab">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Add collection task')}</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Round ID" value={taskForm.roundId} onChange={(e) => setTaskForm({ ...taskForm, roundId: e.target.value })} />
                      <PatientField
                        apiFetch={apiFetch}
                        label="Task patient"
                        value={taskForm.patientId}
                        onChange={(patientId) => setTaskForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Order ref" value={taskForm.orderRef} onChange={(e) => setTaskForm({ ...taskForm, orderRef: e.target.value })} />
                      <Input label="Task sample type" value={taskForm.sampleType} onChange={(e) => setTaskForm({ ...taskForm, sampleType: e.target.value })} />
                      <Input label="Task barcode" value={taskForm.barcode} onChange={(e) => setTaskForm({ ...taskForm, barcode: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'task' || (!taskForm.orderRef.trim() && !taskForm.barcode.trim())}
                        onClick={() => void createTask()}
                      >
                        {t('Create task')}
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="accessions">
            <Stack gap={16}>
              <LabWorklistBoard
                accessions={accessions}
                busy={busy}
                onAccessionStatus={statusHandler('/lab-flow/accessions', 'accession')}
              />
              <Can anyOf="labflow:write:lab">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Accession sample')}</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientField
                        apiFetch={apiFetch}
                        label="Accession patient"
                        value={accessionForm.patientId}
                        onChange={(patientId) => setAccessionForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Accession barcode" value={accessionForm.barcode} onChange={(e) => setAccessionForm({ ...accessionForm, barcode: e.target.value })} />
                      <Input label="Accession sample type" value={accessionForm.sampleType} onChange={(e) => setAccessionForm({ ...accessionForm, sampleType: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'accession' || !accessionForm.barcode.trim()}
                        onClick={() => void createAccession()}
                      >
                        {t('Create accession')}
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="results">
            <Stack gap={16}>
              <LabWorklistBoard results={results} busy={busy} onResultStatus={statusHandler('/lab-flow/results', 'result')} />
              <Can anyOf="labflow:write:lab">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Enter result')}</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Result accession ID" value={resultForm.accessionId} onChange={(e) => setResultForm({ ...resultForm, accessionId: e.target.value })} />
                      <PatientField
                        apiFetch={apiFetch}
                        label="Result patient"
                        value={resultForm.patientId}
                        onChange={(patientId) => setResultForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Test name" value={resultForm.testName} onChange={(e) => setResultForm({ ...resultForm, testName: e.target.value })} />
                      <Input label="Result value" value={resultForm.resultValue} onChange={(e) => setResultForm({ ...resultForm, resultValue: e.target.value })} />
                      <Input label="Result unit" value={resultForm.unit} onChange={(e) => setResultForm({ ...resultForm, unit: e.target.value })} />
                      <Select label="Result flag" value={resultForm.flag} onChange={(e) => setResultForm({ ...resultForm, flag: e.target.value })}>
                        {RESULT_FLAGS.map((f) => (
                          <option key={f} value={f}>
                            {f}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'result' || !resultForm.testName.trim()}
                        onClick={() => void createResult()}
                      >
                        {t('Save result')}
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="callbacks">
            <Stack gap={16}>
              <LabWorklistBoard
                callbacks={callbacks}
                busy={busy}
                onCallbackStatus={statusHandler('/lab-flow/critical-callbacks', 'callback')}
              />
              <Can anyOf="labflow:write:lab">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Log critical callback')}</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Callback result ID" value={callbackForm.resultId} onChange={(e) => setCallbackForm({ ...callbackForm, resultId: e.target.value })} />
                      <PatientField
                        apiFetch={apiFetch}
                        label="Callback patient"
                        value={callbackForm.patientId}
                        onChange={(patientId) => setCallbackForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Called to" value={callbackForm.calledTo} onChange={(e) => setCallbackForm({ ...callbackForm, calledTo: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'callback' || !callbackForm.calledTo.trim()}
                        onClick={() => void createCallback()}
                      >
                        {t('Create callback')}
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="reports">
            <Stack gap={16}>
              <LabWorklistBoard reports={reports} busy={busy} onReportStatus={statusHandler('/lab-flow/reports', 'report')} />
              <Can anyOf="labflow:write:lab">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Create report')}</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Report accession ID" value={reportForm.accessionId} onChange={(e) => setReportForm({ ...reportForm, accessionId: e.target.value })} />
                      <PatientField
                        apiFetch={apiFetch}
                        label="Report patient"
                        value={reportForm.patientId}
                        onChange={(patientId) => setReportForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Report ref" value={reportForm.reportRef} onChange={(e) => setReportForm({ ...reportForm, reportRef: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'report' || !reportForm.reportRef.trim()}
                        onClick={() => void createReport()}
                      >
                        {t('Create report')}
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
