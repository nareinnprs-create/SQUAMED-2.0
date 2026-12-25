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
import type { BadgeVariant } from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { formatIndianDateTime } from '@/lib/format-inr';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

const TABS = ['Drafts', 'Generate', 'Evaluations', 'Audit'] as const;
type Tab = (typeof TABS)[number];

const DRAFT_TYPES = ['AMBIENT_NOTE', 'DISCHARGE_SUMMARY', 'CLAIM_SCRUB', 'PRIOR_AUTH', 'REFERRAL'];
const AUDIT_EVENTS = ['GENERATED', 'EDITED', 'APPROVED', 'REJECTED', 'REDACTED'];
const EVALUATION_STATUSES = ['REVIEW', 'PASS', 'FAIL'];

interface Draft {
  id: string;
  hospitalId: string;
  patientId: string;
  encounterId?: string | null;
  draftType: string;
  status: string;
  sourceText?: string | null;
  output?: Record<string, unknown> | null;
  modelName?: string | null;
  confidence?: number | null;
  phiRedacted?: boolean;
  humanReviewedBy?: string | null;
  reviewedAt?: string | null;
  notes?: string | null;
  createdAt?: string | null;
  updatedAt?: string | null;
}

interface Evaluation {
  id: string;
  hospitalId: string;
  modelName: string;
  taskType: string;
  datasetReference?: string | null;
  accuracy?: number | null;
  precisionScore?: number | null;
  recallScore?: number | null;
  f1Score?: number | null;
  sampleSize?: number | null;
  evaluatedAt?: string | null;
  status: string;
  notes?: string | null;
}

interface AuditEvent {
  id: string;
  hospitalId: string;
  draftId?: string | null;
  eventType: string;
  actorId?: string | null;
  modelName?: string | null;
  details?: Record<string, unknown> | null;
  occurredAt?: string | null;
}

interface Summary {
  totalDrafts: number;
  draftsByStatus: Record<string, number>;
  approvedRate: number;
  totalEvaluations: number;
  evaluationsPassCount: number;
  auditEvents: number;
}

function statusVariant(status: string): BadgeVariant {
  if (['APPROVED', 'PASS'].includes(status)) return 'success';
  if (['PENDING_REVIEW', 'REVIEW'].includes(status)) return 'warning';
  if (['REJECTED', 'FAIL'].includes(status)) return 'critical';
  return 'neutral';
}

function label(value: string | null | undefined): string {
  if (!value) return '-';
  return value.replace(/_/g, ' ').toLowerCase().replace(/^\w/, (c) => c.toUpperCase());
}

function SummaryCard({ cardLabel, value }: { cardLabel: string; value: string | number }) {
  return (
    <div
      style={{
        border: '1px solid var(--sq-border)',
        borderRadius: 8,
        padding: '10px 14px',
        minWidth: 140,
        flex: '1 1 140px',
        background: 'var(--sq-surface)',
      }}
    >
      <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{cardLabel}</div>
      <div style={{ fontSize: 20, fontWeight: 700 }}>{value}</div>
    </div>
  );
}

function numberOrUndefined(value: string): number | undefined {
  const trimmed = value.trim();
  if (!trimmed) return undefined;
  const parsed = Number(trimmed);
  return Number.isFinite(parsed) ? parsed : undefined;
}

export function AiClinicalWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState<Tab>('Drafts');
  const [summary, setSummary] = useState<Summary | null>(null);
  const [drafts, setDrafts] = useState<Draft[]>([]);
  const [evaluations, setEvaluations] = useState<Evaluation[]>([]);
  const [audits, setAudits] = useState<AuditEvent[]>([]);
  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const [sum, dr, ev, au] = await Promise.all([
        apiFetch<Summary>('/ai-clinical/summary').catch(() => null),
        apiFetch<Draft[]>('/ai-clinical/drafts').catch(() => [] as Draft[]),
        apiFetch<Evaluation[]>('/ai-clinical/evaluations').catch(() => [] as Evaluation[]),
        apiFetch<AuditEvent[]>('/ai-clinical/audit').catch(() => [] as AuditEvent[]),
      ]);
      setSummary(sum);
      setDrafts(Array.isArray(dr) ? dr : []);
      setEvaluations(Array.isArray(ev) ? ev : []);
      setAudits(Array.isArray(au) ? au : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load AI clinical copilot');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['aiclinical'], load);

  async function send(path: string, method: string, body: unknown, key: string, done: string): Promise<boolean> {
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(path, { method, body: body === undefined ? undefined : JSON.stringify(body) });
      setNotice(done);
      await load();
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : done);
      return false;
    } finally {
      setBusy(null);
    }
  }

  // --- generate -------------------------------------------------------------
  const [genType, setGenType] = useState('AMBIENT_NOTE');
  const [genPatientId, setGenPatientId] = useState('');
  const [genEncounterId, setGenEncounterId] = useState('');
  const [genSourceText, setGenSourceText] = useState('');

  async function generateDraft() {
    if (!genPatientId.trim()) {
      setError('Patient ID is required.');
      return;
    }
    setBusy('generate');
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/ai-clinical/drafts/generate', {
        method: 'POST',
        body: JSON.stringify({
          draftType: genType,
          patientId: genPatientId.trim(),
          encounterId: genEncounterId.trim() || undefined,
          sourceText: genSourceText.trim() || undefined,
        }),
      });
      setNotice('Draft generated');
      setGenPatientId('');
      setGenEncounterId('');
      setGenSourceText('');
      setTab('Drafts');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to generate draft');
    } finally {
      setBusy(null);
    }
  }

  // --- draft actions --------------------------------------------------------
  const [viewTarget, setViewTarget] = useState<Draft | null>(null);
  const [editTarget, setEditTarget] = useState<Draft | null>(null);
  const [editOutput, setEditOutput] = useState('');
  const [editNotes, setEditNotes] = useState('');
  const [rejectTarget, setRejectTarget] = useState<Draft | null>(null);
  const [rejectReason, setRejectReason] = useState('');

  function openEdit(draft: Draft) {
    setEditTarget(draft);
    setEditOutput(JSON.stringify(draft.output ?? {}, null, 2));
    setEditNotes(draft.notes ?? '');
  }

  async function saveEdit() {
    if (!editTarget) return;
    let parsed: unknown;
    try {
      parsed = editOutput.trim() ? JSON.parse(editOutput) : {};
    } catch {
      setError('Output must be valid JSON.');
      return;
    }
    const ok = await send(
      `/ai-clinical/drafts/${editTarget.id}/edit`,
      'PATCH',
      { output: parsed, notes: editNotes.trim() || undefined },
      `edit:${editTarget.id}`,
      'Draft updated',
    );
    if (ok) setEditTarget(null);
  }

  async function approveDraft(draft: Draft) {
    await send(`/ai-clinical/drafts/${draft.id}/approve`, 'POST', {}, `approve:${draft.id}`, 'Draft approved');
  }

  async function confirmReject() {
    if (!rejectTarget) return;
    const ok = await send(
      `/ai-clinical/drafts/${rejectTarget.id}/reject`,
      'POST',
      { reason: rejectReason.trim() || undefined },
      `reject:${rejectTarget.id}`,
      'Draft rejected',
    );
    if (ok) {
      setRejectTarget(null);
      setRejectReason('');
    }
  }

  // --- evaluations ----------------------------------------------------------
  const [evalForm, setEvalForm] = useState({
    modelName: 'rules-engine-v1',
    taskType: 'AMBIENT_NOTE',
    datasetReference: '',
    accuracy: '',
    precisionScore: '',
    recallScore: '',
    f1Score: '',
    sampleSize: '',
    status: 'REVIEW',
    notes: '',
  });

  async function saveEvaluation() {
    if (!evalForm.modelName.trim() || !evalForm.taskType.trim()) {
      setError('Model name and task type are required.');
      return;
    }
    const ok = await send(
      '/ai-clinical/evaluations',
      'POST',
      {
        modelName: evalForm.modelName.trim(),
        taskType: evalForm.taskType.trim(),
        datasetReference: evalForm.datasetReference.trim() || undefined,
        accuracy: numberOrUndefined(evalForm.accuracy),
        precisionScore: numberOrUndefined(evalForm.precisionScore),
        recallScore: numberOrUndefined(evalForm.recallScore),
        f1Score: numberOrUndefined(evalForm.f1Score),
        sampleSize: numberOrUndefined(evalForm.sampleSize),
        status: evalForm.status,
        notes: evalForm.notes.trim() || undefined,
      },
      'evaluation',
      'Evaluation recorded',
    );
    if (ok) {
      setEvalForm({
        modelName: 'rules-engine-v1',
        taskType: 'AMBIENT_NOTE',
        datasetReference: '',
        accuracy: '',
        precisionScore: '',
        recallScore: '',
        f1Score: '',
        sampleSize: '',
        status: 'REVIEW',
        notes: '',
      });
    }
  }

  // --- audit ----------------------------------------------------------------
  const [auditFilter, setAuditFilter] = useState('ALL');
  const filteredAudits = audits.filter((entry) => auditFilter === 'ALL' || entry.eventType === auditFilter);

  const rawRate = summary?.approvedRate ?? 0;
  const approvedRatePercent = `${Math.round((rawRate <= 1 ? rawRate * 100 : rawRate) * 10) / 10}%`;
  const pendingReview = summary?.draftsByStatus?.PENDING_REVIEW ?? 0;

  return (
    <div>
      <PageHeader
        title={t('AI Clinical Copilot')}
        description={t('Deterministic clinical drafts with PHI redaction, human approval, evaluation and audit.')}
      />
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack direction="row" gap={10} wrap style={{ marginBottom: 14 }}>
        <SummaryCard cardLabel={t('Total drafts')} value={summary?.totalDrafts ?? 0} />
        <SummaryCard cardLabel={t('Pending review')} value={pendingReview} />
        <SummaryCard cardLabel={t('Approved rate')} value={approvedRatePercent} />
        <SummaryCard cardLabel={t('Evaluations passed')} value={summary?.evaluationsPassCount ?? 0} />
        <SummaryCard cardLabel={t('Audit events')} value={summary?.auditEvents ?? 0} />
      </Stack>

      <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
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

      <div style={{ height: 16 }} />

      {tab === 'Drafts' ? (
        <ContentPanel>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Type')}</TableHead>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead>{t('Model')}</TableHead>
                <TableHead>{t('Confidence')}</TableHead>
                <TableHead>{t('PHI')}</TableHead>
                <TableHead>{t('Created')}</TableHead>
                <TableHead>{t('Actions')}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {drafts.length === 0 ? (
                <TableRow>
                  <TableCell>{t('No AI clinical drafts yet.')}</TableCell>
                </TableRow>
              ) : (
                drafts.map((draft) => (
                  <TableRow key={draft.id}>
                    <TableCell>{label(draft.draftType)}</TableCell>
                    <TableCell>{draft.patientId}</TableCell>
                    <TableCell>
                      <Badge variant={statusVariant(draft.status)}>{label(draft.status)}</Badge>
                    </TableCell>
                    <TableCell>{draft.modelName ?? '-'}</TableCell>
                    <TableCell>{draft.confidence ?? '-'}</TableCell>
                    <TableCell>
                      {draft.phiRedacted ? <Badge variant="information">{t('Redacted')}</Badge> : '-'}
                    </TableCell>
                    <TableCell>{formatIndianDateTime(draft.createdAt)}</TableCell>
                    <TableCell>
                      <Stack direction="row" gap={6} wrap>
                        <Button size="sm" variant="outline" onClick={() => setViewTarget(draft)}>
                          {t('View')}
                        </Button>
                        <Can anyOf="aiclinical:write:draft">
                          <Button size="sm" variant="outline" onClick={() => openEdit(draft)}>
                            {t('Edit')}
                          </Button>
                        </Can>
                        {draft.status !== 'APPROVED' && draft.status !== 'REJECTED' ? (
                          <Can anyOf="aiclinical:approve:draft">
                            <Button
                              size="sm"
                              loading={busy === `approve:${draft.id}`}
                              onClick={() => void approveDraft(draft)}
                            >
                              {t('Approve')}
                            </Button>
                            <Button size="sm" variant="outline" onClick={() => setRejectTarget(draft)}>
                              {t('Reject')}
                            </Button>
                          </Can>
                        ) : null}
                      </Stack>
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </ContentPanel>
      ) : null}

      {tab === 'Generate' ? (
        <ContentPanel>
          <Can anyOf="aiclinical:write:draft">
            <Stack gap={12}>
              <Select label={t('Draft type')} value={genType} onChange={(e) => setGenType(e.target.value)}>
                {DRAFT_TYPES.map((type) => (
                  <option key={type} value={type}>
                    {label(type)}
                  </option>
                ))}
              </Select>
              <Input
                label={t('Patient ID')}
                value={genPatientId}
                onChange={(e) => setGenPatientId(e.target.value)}
              />
              <Input
                label={t('Encounter ID')}
                value={genEncounterId}
                onChange={(e) => setGenEncounterId(e.target.value)}
              />
              <Textarea
                label={t('Source text')}
                rows={6}
                value={genSourceText}
                onChange={(e) => setGenSourceText(e.target.value)}
                hint={t('Aadhaar, ABHA, PAN, mobile numbers and email addresses are redacted before drafting.')}
              />
              <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
                <Button loading={busy === 'generate'} onClick={() => void generateDraft()}>
                  {t('Generate draft')}
                </Button>
              </div>
            </Stack>
          </Can>
        </ContentPanel>
      ) : null}

      {tab === 'Evaluations' ? (
        <Stack gap={12}>
          <Can anyOf="aiclinical:write:draft">
            <ContentPanel>
              <Stack gap={12}>
                <strong>{t('Record evaluation')}</strong>
                <Stack direction="row" gap={8} wrap>
                  <div style={{ flex: 1, minWidth: 180 }}>
                    <Input
                      label={t('Model name')}
                      value={evalForm.modelName}
                      onChange={(e) => setEvalForm({ ...evalForm, modelName: e.target.value })}
                    />
                  </div>
                  <div style={{ flex: 1, minWidth: 180 }}>
                    <Select
                      label={t('Task type')}
                      value={evalForm.taskType}
                      onChange={(e) => setEvalForm({ ...evalForm, taskType: e.target.value })}
                    >
                      {DRAFT_TYPES.map((type) => (
                        <option key={type} value={type}>
                          {label(type)}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ flex: 1, minWidth: 180 }}>
                    <Select
                      label={t('Evaluation status')}
                      value={evalForm.status}
                      onChange={(e) => setEvalForm({ ...evalForm, status: e.target.value })}
                    >
                      {EVALUATION_STATUSES.map((status) => (
                        <option key={status} value={status}>
                          {label(status)}
                        </option>
                      ))}
                    </Select>
                  </div>
                </Stack>
                <Input
                  label={t('Dataset reference')}
                  value={evalForm.datasetReference}
                  onChange={(e) => setEvalForm({ ...evalForm, datasetReference: e.target.value })}
                />
                <Stack direction="row" gap={8} wrap>
                  <div style={{ flex: 1, minWidth: 120 }}>
                    <Input
                      label={t('Accuracy')}
                      type="number"
                      value={evalForm.accuracy}
                      onChange={(e) => setEvalForm({ ...evalForm, accuracy: e.target.value })}
                    />
                  </div>
                  <div style={{ flex: 1, minWidth: 120 }}>
                    <Input
                      label={t('Precision')}
                      type="number"
                      value={evalForm.precisionScore}
                      onChange={(e) => setEvalForm({ ...evalForm, precisionScore: e.target.value })}
                    />
                  </div>
                  <div style={{ flex: 1, minWidth: 120 }}>
                    <Input
                      label={t('Recall')}
                      type="number"
                      value={evalForm.recallScore}
                      onChange={(e) => setEvalForm({ ...evalForm, recallScore: e.target.value })}
                    />
                  </div>
                  <div style={{ flex: 1, minWidth: 120 }}>
                    <Input
                      label={t('F1 score')}
                      type="number"
                      value={evalForm.f1Score}
                      onChange={(e) => setEvalForm({ ...evalForm, f1Score: e.target.value })}
                    />
                  </div>
                  <div style={{ flex: 1, minWidth: 120 }}>
                    <Input
                      label={t('Sample size')}
                      type="number"
                      value={evalForm.sampleSize}
                      onChange={(e) => setEvalForm({ ...evalForm, sampleSize: e.target.value })}
                    />
                  </div>
                </Stack>
                <Input
                  label={t('Evaluation notes')}
                  value={evalForm.notes}
                  onChange={(e) => setEvalForm({ ...evalForm, notes: e.target.value })}
                />
                <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
                  <Button loading={busy === 'evaluation'} onClick={() => void saveEvaluation()}>
                    {t('Save evaluation')}
                  </Button>
                </div>
              </Stack>
            </ContentPanel>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Model')}</TableHead>
                  <TableHead>{t('Task')}</TableHead>
                  <TableHead>{t('Dataset')}</TableHead>
                  <TableHead>{t('Accuracy')}</TableHead>
                  <TableHead>{t('Precision')}</TableHead>
                  <TableHead>{t('Recall')}</TableHead>
                  <TableHead>{t('F1')}</TableHead>
                  <TableHead>{t('Samples')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Evaluated')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {evaluations.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No evaluations recorded.')}</TableCell>
                  </TableRow>
                ) : (
                  evaluations.map((evaluation) => (
                    <TableRow key={evaluation.id}>
                      <TableCell>{evaluation.modelName}</TableCell>
                      <TableCell>{label(evaluation.taskType)}</TableCell>
                      <TableCell>{evaluation.datasetReference ?? '-'}</TableCell>
                      <TableCell>{evaluation.accuracy ?? '-'}</TableCell>
                      <TableCell>{evaluation.precisionScore ?? '-'}</TableCell>
                      <TableCell>{evaluation.recallScore ?? '-'}</TableCell>
                      <TableCell>{evaluation.f1Score ?? '-'}</TableCell>
                      <TableCell>{evaluation.sampleSize ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(evaluation.status)}>{label(evaluation.status)}</Badge>
                      </TableCell>
                      <TableCell>{formatIndianDateTime(evaluation.evaluatedAt)}</TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Audit' ? (
        <Stack gap={12}>
          <div style={{ maxWidth: 240 }}>
            <Select label={t('Event type')} value={auditFilter} onChange={(e) => setAuditFilter(e.target.value)}>
              <option value="ALL">{t('All events')}</option>
              {AUDIT_EVENTS.map((event) => (
                <option key={event} value={event}>
                  {label(event)}
                </option>
              ))}
            </Select>
          </div>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Occurred')}</TableHead>
                  <TableHead>{t('Event')}</TableHead>
                  <TableHead>{t('Draft')}</TableHead>
                  <TableHead>{t('Actor')}</TableHead>
                  <TableHead>{t('Model')}</TableHead>
                  <TableHead>{t('Details')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {filteredAudits.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No audit events recorded.')}</TableCell>
                  </TableRow>
                ) : (
                  filteredAudits.map((event) => (
                    <TableRow key={event.id}>
                      <TableCell>{formatIndianDateTime(event.occurredAt)}</TableCell>
                      <TableCell>
                        <Badge variant="information">{label(event.eventType)}</Badge>
                      </TableCell>
                      <TableCell>{event.draftId ?? '-'}</TableCell>
                      <TableCell>{event.actorId ?? '-'}</TableCell>
                      <TableCell>{event.modelName ?? '-'}</TableCell>
                      <TableCell>{event.details ? JSON.stringify(event.details) : '-'}</TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {viewTarget ? (
        <Modal
          open
          size="lg"
          onClose={() => setViewTarget(null)}
          title={`${label(viewTarget.draftType)} - ${label(viewTarget.status)}`}
          footer={
            <Button variant="outline" onClick={() => setViewTarget(null)}>
              {t('Close')}
            </Button>
          }
        >
          <Stack gap={10}>
            <div>
              <strong>{t('Patient')}:</strong> {viewTarget.patientId}
            </div>
            <div>
              <strong>{t('Model')}:</strong> {viewTarget.modelName ?? '-'} ({viewTarget.confidence ?? '-'})
            </div>
            {viewTarget.phiRedacted ? <Badge variant="information">{t('PHI redacted')}</Badge> : null}
            {viewTarget.sourceText ? (
              <div>
                <strong>{t('Source text')}</strong>
                <div style={{ whiteSpace: 'pre-wrap', marginTop: 4 }}>{viewTarget.sourceText}</div>
              </div>
            ) : null}
            <div>
              <strong>{t('Output')}</strong>
              <pre style={{ whiteSpace: 'pre-wrap', marginTop: 4, fontSize: 12 }}>
                {JSON.stringify(viewTarget.output ?? {}, null, 2)}
              </pre>
            </div>
            {viewTarget.notes ? (
              <div>
                <strong>{t('Notes')}:</strong> {viewTarget.notes}
              </div>
            ) : null}
          </Stack>
        </Modal>
      ) : null}

      {editTarget ? (
        <Modal
          open
          size="lg"
          onClose={() => setEditTarget(null)}
          title={t('Edit draft')}
          footer={
            <>
              <Button variant="outline" onClick={() => setEditTarget(null)}>
                {t('Cancel')}
              </Button>
              <Button loading={busy === `edit:${editTarget.id}`} onClick={() => void saveEdit()}>
                {t('Save draft')}
              </Button>
            </>
          }
        >
          <Stack gap={12}>
            <Textarea
              label={t('Draft output (JSON)')}
              rows={10}
              value={editOutput}
              onChange={(e) => setEditOutput(e.target.value)}
            />
            <Input
              label={t('Review notes')}
              value={editNotes}
              onChange={(e) => setEditNotes(e.target.value)}
            />
          </Stack>
        </Modal>
      ) : null}

      {rejectTarget ? (
        <Modal
          open
          onClose={() => setRejectTarget(null)}
          title={t('Reject draft')}
          footer={
            <>
              <Button variant="outline" onClick={() => setRejectTarget(null)}>
                {t('Cancel')}
              </Button>
              <Button loading={busy === `reject:${rejectTarget.id}`} onClick={() => void confirmReject()}>
                {t('Confirm reject')}
              </Button>
            </>
          }
        >
          <Textarea
            label={t('Rejection reason')}
            rows={3}
            value={rejectReason}
            onChange={(e) => setRejectReason(e.target.value)}
          />
        </Modal>
      ) : null}
    </div>
  );
}
