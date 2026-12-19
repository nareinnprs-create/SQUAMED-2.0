'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  Stack,
  StatusIndicator,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
  Textarea,
} from '@squamed/ui';
import { DataTable } from '@/components/data-table';
import { SearchPicker, type PickerOption } from './search-picker';

type Row = Record<string, unknown>;

const LANGUAGES = [
  ['en', 'English'],
  ['hi', 'Hindi'],
  ['ta', 'Tamil'],
  ['te', 'Telugu'],
  ['bn', 'Bengali'],
  ['mr', 'Marathi'],
  ['gu', 'Gujarati'],
  ['kn', 'Kannada'],
  ['ml', 'Malayalam'],
  ['pa', 'Punjabi'],
  ['or', 'Odia'],
  ['as', 'Assamese'],
  ['ur', 'Urdu'],
] as const;

const SUB_TABS = [
  ['triage', 'ED triage'],
  ['discharge', 'Discharge summary'],
  ['claims', 'Claim scrub'],
  ['priorauth', 'Prior-auth check'],
  ['forecast', 'Forecasts'],
  ['outputs', 'Audit & worklists'],
] as const;

type SubTab = (typeof SUB_TABS)[number][0];

function OutputMeta({ output }: { output: Row | null | undefined }) {
  if (!output) return null;
  return (
    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', alignItems: 'center', fontSize: 12 }}>
      <Badge size="sm" variant="information">
        {String(output.modelKey ?? 'model')}@{String(output.modelVersion ?? '1.0')}
      </Badge>
      <Badge size="sm" variant="neutral">
        prompt {String(output.promptVersion ?? '-')}
      </Badge>
      <Badge size="sm" variant="neutral">
        confidence {output.confidence != null ? `${String(output.confidence)}%` : '-'}
      </Badge>
      <Badge
        size="sm"
        variant={
          String(output.humanReviewStatus) === 'APPROVED'
            ? 'success'
            : String(output.humanReviewStatus) === 'REJECTED'
              ? 'critical'
              : String(output.humanReviewStatus) === 'EDITED'
                ? 'warning'
                : 'neutral'
        }
      >
        {String(output.humanReviewStatus ?? 'PENDING')}
      </Badge>
      <span style={{ color: 'var(--sq-fg-muted)' }}>
        provider {String(output.provider ?? '-')} · risk {String(output.riskClass ?? '-')}
        {output.worklist ? ` · worklist ${String(output.worklist)}` : ''}
        {output.taskId ? ` · task ${String(output.taskId).slice(0, 8)}` : ''}
      </span>
    </div>
  );
}

function OutputActions({
  apiFetch,
  apiFetchRaw,
  output,
  canReview,
  onUpdated,
  onNotice,
  onError,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
  apiFetchRaw?: (p: string, o?: RequestInit) => Promise<Response>;
  output: Row | null | undefined;
  canReview: boolean;
  onUpdated: (next: Row) => void;
  onNotice: (message: string) => void;
  onError: (message: string) => void;
}) {
  const [busy, setBusy] = useState<string | null>(null);
  const [worklist, setWorklist] = useState('');
  if (!output?.id) return null;
  const id = String(output.id);
  const status = String(output.humanReviewStatus ?? 'PENDING');

  async function review(decision: 'APPROVED' | 'REJECTED') {
    let notes: string | undefined;
    if (decision === 'REJECTED') {
      notes = window.prompt('Reason for rejection') ?? '';
      if (!notes.trim()) return;
    }
    setBusy(decision);
    onError('');
    try {
      const next = await apiFetch<Row>(`/ai/outputs/${id}/review`, {
        method: 'POST',
        body: JSON.stringify({ status: decision, notes: notes?.trim() || undefined }),
      });
      onUpdated(next);
      onNotice(`Output ${decision.toLowerCase()}`);
    } catch (e) {
      onError(e instanceof Error ? e.message : 'Review failed');
    } finally {
      setBusy(null);
    }
  }

  async function linkTask() {
    setBusy('task');
    onError('');
    try {
      const result = await apiFetch<{ output: Row; task: Row }>(`/ai/outputs/${id}/link-task`, {
        method: 'POST',
        body: JSON.stringify({}),
      });
      if (result?.output) onUpdated(result.output);
      onNotice(`Task linked (${String(result?.task?.id ?? '').slice(0, 8)})`);
    } catch (e) {
      onError(e instanceof Error ? e.message : 'Could not link task');
    } finally {
      setBusy(null);
    }
  }

  async function assignWorklist() {
    if (!worklist.trim()) return;
    setBusy('worklist');
    onError('');
    try {
      const next = await apiFetch<Row>(`/ai/outputs/${id}/worklist`, {
        method: 'POST',
        body: JSON.stringify({ worklist: worklist.trim(), status: 'OPEN' }),
      });
      onUpdated(next);
      setWorklist('');
      onNotice('Added to worklist');
    } catch (e) {
      onError(e instanceof Error ? e.message : 'Could not add to worklist');
    } finally {
      setBusy(null);
    }
  }

  async function print() {
    if (!apiFetchRaw) {
      window.print();
      return;
    }
    setBusy('print');
    onError('');
    try {
      const response = await apiFetchRaw(`/ai/outputs/${id}/print`);
      const html = await response.text();
      const url = URL.createObjectURL(new Blob([html], { type: 'text/html' }));
      window.open(url, '_blank');
    } catch (e) {
      onError(e instanceof Error ? e.message : 'Could not open print view');
    } finally {
      setBusy(null);
    }
  }

  return (
    <Stack gap={8}>
      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', alignItems: 'center' }}>
        {canReview && status === 'PENDING' ? (
          <>
            <Button size="sm" loading={busy === 'APPROVED'} onClick={() => void review('APPROVED')}>
              Approve
            </Button>
            <Button size="sm" variant="outline" loading={busy === 'REJECTED'} onClick={() => void review('REJECTED')}>
              Reject
            </Button>
          </>
        ) : null}
        {canReview ? (
          <>
            <Button size="sm" variant="outline" loading={busy === 'task'} onClick={() => void linkTask()}>
              Link task
            </Button>
            <div style={{ width: 170 }}>
              <Input label="Worklist" value={worklist} onChange={(e) => setWorklist(e.target.value)} placeholder="e.g. ed-triage" />
            </div>
            <Button size="sm" variant="outline" loading={busy === 'worklist'} onClick={() => void assignWorklist()}>
              Add to worklist
            </Button>
          </>
        ) : null}
        <Button size="sm" variant="ghost" loading={busy === 'print'} onClick={() => void print()}>
          Print
        </Button>
      </div>
    </Stack>
  );
}

export function AiWorkflowsPanel({
  apiFetch,
  apiFetchRaw,
  canRun,
  canReview,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
  apiFetchRaw?: (p: string, o?: RequestInit) => Promise<Response>;
  canRun: boolean;
  canReview: boolean;
}) {
  const [sub, setSub] = useState<SubTab>('triage');
  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  // ED triage
  const [edReg, setEdReg] = useState<PickerOption | null>(null);
  const [triageLocale, setTriageLocale] = useState('en');
  const [triage, setTriage] = useState<Row | null>(null);

  // Discharge summary
  const [admission, setAdmission] = useState<PickerOption | null>(null);
  const [language, setLanguage] = useState('en');
  const [discharge, setDischarge] = useState<Row | null>(null);
  const [draftText, setDraftText] = useState('');

  // Claim scrub
  const [claim, setClaim] = useState<PickerOption | null>(null);
  const [scrub, setScrub] = useState<Row | null>(null);

  // Prior auth
  const [preauth, setPreauth] = useState<PickerOption | null>(null);
  const [extraDocs, setExtraDocs] = useState('');
  const [priorAuth, setPriorAuth] = useState<Row | null>(null);

  // Forecasts
  const [forecastType, setForecastType] = useState('BED');
  const [horizon, setHorizon] = useState('24');
  const [forecast, setForecast] = useState<Row | null>(null);

  // Outputs audit
  const [outputs, setOutputs] = useState<Row[]>([]);
  const [outputTypeFilter, setOutputTypeFilter] = useState('');
  const [outputStatusFilter, setOutputStatusFilter] = useState('');
  const [worklistFilter, setWorklistFilter] = useState('');

  const loadOutputs = useCallback(async () => {
    setBusy('outputs');
    setError(null);
    try {
      const params = new URLSearchParams({ limit: '100' });
      if (outputTypeFilter) params.set('type', outputTypeFilter);
      if (outputStatusFilter) params.set('status', outputStatusFilter);
      if (worklistFilter.trim()) params.set('worklist', worklistFilter.trim());
      const rows = await apiFetch<Row[]>(`/ai/outputs?${params.toString()}`);
      setOutputs(Array.isArray(rows) ? rows : []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load AI outputs');
    } finally {
      setBusy(null);
    }
  }, [apiFetch, outputTypeFilter, outputStatusFilter, worklistFilter]);

  useEffect(() => {
    if (sub === 'outputs') void loadOutputs();
  }, [sub, loadOutputs]);

  async function run(key: string, fn: () => Promise<void>) {
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      await fn();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Request failed');
    } finally {
      setBusy(null);
    }
  }

  async function runTriage() {
    if (!edReg) return setError('Pick an ED registration first.');
    await run('triage', async () => {
      const result = await apiFetch<Row>('/ai/workflows/ed-triage', {
        method: 'POST',
        body: JSON.stringify({ registrationId: edReg.id, locale: triageLocale }),
      });
      setTriage(result);
      setNotice('ED triage suggestion saved to the audit trail');
    });
  }

  async function runDischarge() {
    if (!admission) return setError('Pick an admission first.');
    await run('discharge', async () => {
      const result = await apiFetch<Row>('/ai/workflows/discharge-summary', {
        method: 'POST',
        body: JSON.stringify({ admissionId: admission.id, language }),
      });
      setDischarge(result);
      setDraftText(String(result.summaryText ?? ''));
      setNotice('Discharge summary draft generated');
    });
  }

  async function saveEditedDraft() {
    const output = (discharge?.output ?? null) as Row | null;
    if (!output?.id || !draftText.trim()) return;
    await run('edit-discharge', async () => {
      const updated = await apiFetch<Row>(`/ai/outputs/${String(output.id)}/review`, {
        method: 'POST',
        body: JSON.stringify({ status: 'EDITED', editedOutputText: draftText, notes: 'Edited in AI workflow panel' }),
      });
      setDischarge((prev) => (prev ? { ...prev, output: updated, summaryText: draftText } : prev));
      setNotice('Edited discharge summary saved for review');
    });
  }

  async function runScrub() {
    if (!claim) return setError('Pick a claim first.');
    await run('scrub', async () => {
      const result = await apiFetch<Row>('/ai/workflows/claim-scrub', {
        method: 'POST',
        body: JSON.stringify({ claimId: claim.id }),
      });
      setScrub(result);
      setNotice('Claim scrub completed and denial risk stored');
    });
  }

  async function runPriorAuth() {
    if (!preauth) return setError('Pick a pre-authorisation first.');
    await run('priorauth', async () => {
      const result = await apiFetch<Row>('/ai/workflows/prior-auth-check', {
        method: 'POST',
        body: JSON.stringify({
          preauthId: preauth.id,
          providedDocumentTypes: extraDocs
            .split(',')
            .map((entry) => entry.trim())
            .filter(Boolean),
        }),
      });
      setPriorAuth(result);
      setNotice('Prior-auth document check completed');
    });
  }

  async function runForecast() {
    await run('forecast', async () => {
      const result = await apiFetch<Row>('/ai/workflows/forecasts', {
        method: 'POST',
        body: JSON.stringify({ forecastType, horizonHours: Number(horizon) || 24 }),
      });
      setForecast(result);
      setNotice(`${forecastType} forecast generated`);
    });
  }

  async function loadLatestForecast() {
    await run('forecast-latest', async () => {
      const result = await apiFetch<Row | null>(`/ai/workflows/forecasts/${forecastType}/latest`);
      setForecast(result);
      if (!result) setNotice(`No ${forecastType} forecast yet`);
    });
  }

  async function exportOutputs() {
    if (!apiFetchRaw) return;
    await run('export', async () => {
      const path = `/ai/outputs/export${outputTypeFilter ? `?type=${encodeURIComponent(outputTypeFilter)}` : ''}`;
      const response = await apiFetchRaw(path);
      const blob = await response.blob();
      const url = URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      link.download = 'ai-outputs.csv';
      link.click();
      URL.revokeObjectURL(url);
      setNotice('AI output audit exported');
    });
  }

  const triageOutput = (triage?.output ?? null) as Row | null;
  const dischargeOutput = (discharge?.output ?? null) as Row | null;
  const scrubOutput = (scrub?.output ?? null) as Row | null;
  const priorAuthOutput = (priorAuth?.output ?? null) as Row | null;

  return (
    <Stack gap={16}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
        {SUB_TABS.map(([key, label]) => (
          <Button key={key} size="sm" variant={sub === key ? 'primary' : 'outline'} onClick={() => setSub(key)}>
            {label}
          </Button>
        ))}
      </div>

      {!canRun ? (
        <StatusIndicator tone="information" label="Your role can read AI outputs but cannot run AI workflows." />
      ) : null}

      {sub === 'triage' ? (
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>ED triage &amp; deterioration suggestion</h2>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 180px 140px', gap: 10, alignItems: 'end', marginBottom: 12 }}>
            <SearchPicker
              apiFetch={apiFetch}
              label="ED registration"
              endpoint="/ai/workflows/pickers/ed-registrations"
              searchable={false}
              value={edReg}
              onChange={setEdReg}
              disabled={!canRun}
            />
            <label style={{ fontSize: 12 }}>
              Locale
              <select value={triageLocale} onChange={(e) => setTriageLocale(e.target.value)} style={{ display: 'block', marginTop: 4, padding: 6, borderRadius: 6, width: '100%' }}>
                {LANGUAGES.map(([code, name]) => (
                  <option key={code} value={code}>
                    {name}
                  </option>
                ))}
              </select>
            </label>
            <Button loading={busy === 'triage'} disabled={!canRun || !edReg} onClick={() => void runTriage()}>
              Suggest ESI
            </Button>
          </div>
          {triage ? (
            <Stack gap={10}>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'center' }}>
                <Badge variant={Number(triage.suggestedEsi) <= 2 ? 'critical' : 'warning'}>Suggested ESI {String(triage.suggestedEsi)}</Badge>
                <Badge variant={String(triage.deteriorationRisk) === 'CRITICAL' || String(triage.deteriorationRisk) === 'HIGH' ? 'critical' : 'neutral'}>
                  Deterioration {String(triage.deteriorationRisk)} ({String(triage.deteriorationScore)})
                </Badge>
                <span style={{ fontSize: 12 }}>Current ESI: {triage.currentEsi != null ? String(triage.currentEsi) : '-'}</span>
                <span style={{ fontSize: 12 }}>Patient: {String(triage.patientName ?? '-')}</span>
              </div>
              <OutputMeta output={triageOutput} />
              <div style={{ fontSize: 13, whiteSpace: 'pre-wrap' }}>{String(triage.localizedSummary ?? '')}</div>
              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12, fontSize: 13 }}>
                <div>
                  <strong>Contributing factors</strong>
                  <ul style={{ margin: '4px 0 0 18px' }}>
                    {(Array.isArray(triage.factors) ? (triage.factors as string[]) : []).map((factor) => (
                      <li key={factor}>{factor}</li>
                    ))}
                    {(Array.isArray(triage.factors) ? triage.factors : []).length === 0 ? <li>No abnormal findings recorded</li> : null}
                  </ul>
                </div>
                <div>
                  <strong>Recommended actions</strong>
                  <ul style={{ margin: '4px 0 0 18px' }}>
                    {(Array.isArray(triage.recommendations) ? (triage.recommendations as string[]) : []).map((item) => (
                      <li key={item}>{item}</li>
                    ))}
                  </ul>
                </div>
              </div>
              {(Array.isArray(triage.missingData) ? triage.missingData : []).length > 0 ? (
                <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Missing data: {(triage.missingData as string[]).join(', ')}</div>
              ) : null}
              <OutputActions
                apiFetch={apiFetch}
                apiFetchRaw={apiFetchRaw}
                output={triageOutput}
                canReview={canReview}
                onUpdated={(next) => setTriage((prev) => (prev ? { ...prev, output: next } : prev))}
                onNotice={setNotice}
                onError={setError}
              />
            </Stack>
          ) : null}
        </ContentPanel>
      ) : null}

      {sub === 'discharge' ? (
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Discharge summary in local language</h2>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 180px 180px', gap: 10, alignItems: 'end', marginBottom: 12 }}>
            <SearchPicker
              apiFetch={apiFetch}
              label="Admission"
              endpoint="/ai/workflows/pickers/admissions"
              searchable={false}
              value={admission}
              onChange={setAdmission}
              disabled={!canRun}
            />
            <label style={{ fontSize: 12 }}>
              Language
              <select value={language} onChange={(e) => setLanguage(e.target.value)} style={{ display: 'block', marginTop: 4, padding: 6, borderRadius: 6, width: '100%' }}>
                {LANGUAGES.map(([code, name]) => (
                  <option key={code} value={code}>
                    {name}
                  </option>
                ))}
              </select>
            </label>
            <Button loading={busy === 'discharge'} disabled={!canRun || !admission} onClick={() => void runDischarge()}>
              Generate summary
            </Button>
          </div>
          {discharge ? (
            <Stack gap={10}>
              <div style={{ fontSize: 13 }}>
                <strong>{String(discharge.patientName ?? 'Patient')}</strong> · {String(discharge.languageName ?? discharge.language)}
              </div>
              <OutputMeta output={dischargeOutput} />
              <Textarea
                label="Generated discharge summary (editable draft)"
                rows={12}
                value={draftText}
                onChange={(e) => setDraftText(e.target.value)}
                disabled={!canReview}
              />
              {canReview ? (
                <div>
                  <Button size="sm" variant="outline" loading={busy === 'edit-discharge'} onClick={() => void saveEditedDraft()}>
                    Save edited draft
                  </Button>
                </div>
              ) : null}
              <OutputActions
                apiFetch={apiFetch}
                apiFetchRaw={apiFetchRaw}
                output={dischargeOutput}
                canReview={canReview}
                onUpdated={(next) => setDischarge((prev) => (prev ? { ...prev, output: next } : prev))}
                onNotice={setNotice}
                onError={setError}
              />
            </Stack>
          ) : null}
        </ContentPanel>
      ) : null}

      {sub === 'claims' ? (
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Claim scrubbing &amp; denial prevention</h2>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 180px', gap: 10, alignItems: 'end', marginBottom: 12 }}>
            <SearchPicker
              apiFetch={apiFetch}
              label="Claim"
              endpoint="/ai/workflows/pickers/claims"
              searchable={false}
              value={claim}
              onChange={setClaim}
              disabled={!canRun}
            />
            <Button loading={busy === 'scrub'} disabled={!canRun || !claim} onClick={() => void runScrub()}>
              Scrub claim
            </Button>
          </div>
          {scrub ? (
            <Stack gap={10}>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'center' }}>
                <Badge variant={Number(scrub.score) >= 80 ? 'success' : Number(scrub.score) >= 50 ? 'warning' : 'critical'}>
                  Score {String(scrub.score)}/100
                </Badge>
                <Badge variant={String(scrub.riskBand) === 'HIGH' ? 'critical' : String(scrub.riskBand) === 'MEDIUM' ? 'warning' : 'success'}>
                  Denial risk {String(scrub.riskBand)} ({String(scrub.riskScore)})
                </Badge>
                <Badge variant={scrub.readyToSubmit ? 'success' : 'critical'}>{scrub.readyToSubmit ? 'READY TO SUBMIT' : 'FIX BEFORE SUBMIT'}</Badge>
                <span style={{ fontSize: 12 }}>{String(scrub.claimNumber ?? '')}</span>
              </div>
              <OutputMeta output={scrubOutput} />
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Severity</TableHead>
                    <TableHead>Code</TableHead>
                    <TableHead>Finding</TableHead>
                    <TableHead>Prevention hook</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {(Array.isArray(scrub.findings) ? (scrub.findings as Row[]) : []).map((finding, index) => (
                    <TableRow key={`${String(finding.code)}-${index}`}>
                      <TableCell>
                        <Badge size="sm" variant={String(finding.severity) === 'HIGH' ? 'critical' : String(finding.severity) === 'MEDIUM' ? 'warning' : 'neutral'}>
                          {String(finding.severity)}
                        </Badge>
                      </TableCell>
                      <TableCell>{String(finding.code)}</TableCell>
                      <TableCell>{String(finding.message)}</TableCell>
                      <TableCell>{String(finding.preventionHook)}</TableCell>
                    </TableRow>
                  ))}
                  {(Array.isArray(scrub.findings) ? scrub.findings : []).length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={4}>No scrub gaps found.</TableCell>
                    </TableRow>
                  ) : null}
                </TableBody>
              </Table>
              <OutputActions
                apiFetch={apiFetch}
                apiFetchRaw={apiFetchRaw}
                output={scrubOutput}
                canReview={canReview}
                onUpdated={(next) => setScrub((prev) => (prev ? { ...prev, output: next } : prev))}
                onNotice={setNotice}
                onError={setError}
              />
            </Stack>
          ) : null}
        </ContentPanel>
      ) : null}

      {sub === 'priorauth' ? (
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Prior-authorisation document check</h2>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr 180px', gap: 10, alignItems: 'end', marginBottom: 12 }}>
            <SearchPicker
              apiFetch={apiFetch}
              label="Pre-authorisation"
              endpoint="/ai/workflows/pickers/preauths"
              searchable={false}
              value={preauth}
              onChange={setPreauth}
              disabled={!canRun}
            />
            <Input
              label="Additional documents available (comma separated)"
              value={extraDocs}
              onChange={(e) => setExtraDocs(e.target.value)}
              placeholder="clinical notes, cost estimate, policy card"
              disabled={!canRun}
            />
            <Button loading={busy === 'priorauth'} disabled={!canRun || !preauth} onClick={() => void runPriorAuth()}>
              Check documents
            </Button>
          </div>
          {priorAuth ? (
            <Stack gap={10}>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'center' }}>
                <Badge variant={String(priorAuth.status) === 'READY' ? 'success' : 'warning'}>
                  {String(priorAuth.status)} · {String(priorAuth.readinessScore)}%
                </Badge>
                <span style={{ fontSize: 12 }}>{String(priorAuth.patientName ?? '')}</span>
              </div>
              <OutputMeta output={priorAuthOutput} />
              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12, fontSize: 13 }}>
                <div>
                  <strong>Provided documents</strong>
                  <ul style={{ margin: '4px 0 0 18px' }}>
                    {(Array.isArray(priorAuth.providedDocuments) ? (priorAuth.providedDocuments as string[]) : []).map((doc) => (
                      <li key={doc}>{doc}</li>
                    ))}
                    {(Array.isArray(priorAuth.providedDocuments) ? priorAuth.providedDocuments : []).length === 0 ? <li>None detected</li> : null}
                  </ul>
                </div>
                <div>
                  <strong>Missing documents</strong>
                  <ul style={{ margin: '4px 0 0 18px' }}>
                    {(Array.isArray(priorAuth.missingDocuments) ? (priorAuth.missingDocuments as string[]) : []).map((doc) => (
                      <li key={doc}>{doc}</li>
                    ))}
                    {(Array.isArray(priorAuth.missingDocuments) ? priorAuth.missingDocuments : []).length === 0 ? <li>All required documents present</li> : null}
                  </ul>
                </div>
              </div>
              {(Array.isArray(priorAuth.warnings) ? priorAuth.warnings : []).length > 0 ? (
                <div style={{ fontSize: 13 }}>
                  <strong>Warnings</strong>
                  <ul style={{ margin: '4px 0 0 18px' }}>
                    {(priorAuth.warnings as string[]).map((warning) => (
                      <li key={warning}>{warning}</li>
                    ))}
                  </ul>
                </div>
              ) : null}
              <div style={{ fontSize: 13 }}>
                <strong>Suggested actions</strong>
                <ul style={{ margin: '4px 0 0 18px' }}>
                  {(Array.isArray(priorAuth.suggestions) ? (priorAuth.suggestions as string[]) : []).map((item) => (
                    <li key={item}>{item}</li>
                  ))}
                </ul>
              </div>
              <OutputActions
                apiFetch={apiFetch}
                apiFetchRaw={apiFetchRaw}
                output={priorAuthOutput}
                canReview={canReview}
                onUpdated={(next) => setPriorAuth((prev) => (prev ? { ...prev, output: next } : prev))}
                onNotice={setNotice}
                onError={setError}
              />
            </Stack>
          ) : null}
        </ContentPanel>
      ) : null}

      {sub === 'forecast' ? (
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Bed / OT / inventory / no-show forecasts</h2>
          <div style={{ display: 'grid', gridTemplateColumns: '180px 140px 1fr 160px 160px', gap: 10, alignItems: 'end', marginBottom: 12 }}>
            <label style={{ fontSize: 12 }}>
              Forecast type
              <select value={forecastType} onChange={(e) => setForecastType(e.target.value)} style={{ display: 'block', marginTop: 4, padding: 6, borderRadius: 6, width: '100%' }}>
                <option value="BED">Beds</option>
                <option value="OT">Operation theatre</option>
                <option value="INVENTORY">Inventory</option>
                <option value="NO_SHOW">No-show</option>
              </select>
            </label>
            <Input label="Horizon hours" value={horizon} onChange={(e) => setHorizon(e.target.value)} />
            <div />
            <Button loading={busy === 'forecast'} disabled={!canRun} onClick={() => void runForecast()}>
              Generate forecast
            </Button>
            <Button variant="outline" loading={busy === 'forecast-latest'} onClick={() => void loadLatestForecast()}>
              Load latest
            </Button>
          </div>
          {forecast ? (
            <Stack gap={10}>
              <div style={{ fontSize: 14, fontWeight: 600 }}>{String(forecast.summary ?? '')}</div>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'center' }}>
                <Badge variant="information">Confidence {String(forecast.confidence ?? '-')}%</Badge>
                <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                  {String(forecast.forecastType ?? '')} · horizon {String(forecast.horizonHours ?? '')}h · {String(forecast.modelVersion ?? '')} / {String(forecast.promptVersion ?? '')}
                </span>
              </div>
              <div style={{ fontSize: 13 }}>
                <strong>Explanation</strong>
                <ul style={{ margin: '4px 0 0 18px' }}>
                  {(Array.isArray(forecast.explanation) ? (forecast.explanation as string[]) : []).map((line) => (
                    <li key={line}>{line}</li>
                  ))}
                </ul>
              </div>
              <DataTable rows={(forecast.metrics ?? null) as Row | null} empty="No metrics." />
            </Stack>
          ) : null}
        </ContentPanel>
      ) : null}

      {sub === 'outputs' ? (
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Auditable AI outputs, tasks &amp; worklists</h2>
          <div style={{ display: 'grid', gridTemplateColumns: '180px 180px 200px 1fr', gap: 10, alignItems: 'end', marginBottom: 12 }}>
            <label style={{ fontSize: 12 }}>
              Output type
              <select value={outputTypeFilter} onChange={(e) => setOutputTypeFilter(e.target.value)} style={{ display: 'block', marginTop: 4, padding: 6, borderRadius: 6, width: '100%' }}>
                <option value="">All types</option>
                <option value="ED_TRIAGE">ED triage</option>
                <option value="DISCHARGE_SUMMARY">Discharge summary</option>
                <option value="CLAIM_SCRUB">Claim scrub</option>
                <option value="PRIOR_AUTH_CHECK">Prior-auth check</option>
              </select>
            </label>
            <label style={{ fontSize: 12 }}>
              Review status
              <select value={outputStatusFilter} onChange={(e) => setOutputStatusFilter(e.target.value)} style={{ display: 'block', marginTop: 4, padding: 6, borderRadius: 6, width: '100%' }}>
                <option value="">All statuses</option>
                <option value="PENDING">Pending</option>
                <option value="APPROVED">Approved</option>
                <option value="REJECTED">Rejected</option>
                <option value="EDITED">Edited</option>
              </select>
            </label>
            <Input label="Worklist filter" value={worklistFilter} onChange={(e) => setWorklistFilter(e.target.value)} placeholder="e.g. ed-triage" />
            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
              <Button loading={busy === 'outputs'} onClick={() => void loadOutputs()}>
                Load outputs
              </Button>
              <Button variant="outline" loading={busy === 'export'} onClick={() => void exportOutputs()}>
                Export CSV
              </Button>
            </div>
          </div>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Type</TableHead>
                <TableHead>Model / prompt</TableHead>
                <TableHead>Confidence</TableHead>
                <TableHead>Review</TableHead>
                <TableHead>Worklist / task</TableHead>
                <TableHead>Created</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {outputs.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={7}>No AI outputs recorded yet.</TableCell>
                </TableRow>
              ) : null}
              {outputs.map((row) => (
                <TableRow key={String(row.id)}>
                  <TableCell>
                    {String(row.outputType ?? '-')}
                    <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{String(row.outputText ?? '').slice(0, 90)}</div>
                  </TableCell>
                  <TableCell>
                    {String(row.modelKey ?? '')}@{String(row.modelVersion ?? '')}
                    <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{String(row.promptVersion ?? '')}</div>
                  </TableCell>
                  <TableCell>{row.confidence != null ? `${String(row.confidence)}%` : '-'}</TableCell>
                  <TableCell>
                    <Badge
                      size="sm"
                      variant={
                        String(row.humanReviewStatus) === 'APPROVED'
                          ? 'success'
                          : String(row.humanReviewStatus) === 'REJECTED'
                            ? 'critical'
                            : String(row.humanReviewStatus) === 'EDITED'
                              ? 'warning'
                              : 'neutral'
                      }
                    >
                      {String(row.humanReviewStatus ?? '-')}
                    </Badge>
                  </TableCell>
                  <TableCell>
                    {String(row.worklist ?? '-')}
                    <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>
                      {row.taskId ? `task ${String(row.taskId).slice(0, 8)}` : 'no task'}
                    </div>
                  </TableCell>
                  <TableCell>{String(row.createdAt ?? '').slice(0, 19).replace('T', ' ')}</TableCell>
                  <TableCell>
                    <OutputActions
                      apiFetch={apiFetch}
                      apiFetchRaw={apiFetchRaw}
                      output={row}
                      canReview={canReview}
                      onUpdated={(next) => setOutputs((rows) => rows.map((entry) => (entry.id === next.id ? next : entry)))}
                      onNotice={setNotice}
                      onError={setError}
                    />
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>
      ) : null}
    </Stack>
  );
}
