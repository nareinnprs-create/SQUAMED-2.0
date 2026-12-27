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
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { DataTable } from '@/components/data-table';
import { EntityPicker } from '@/components/ux/entity-picker';
import type { PickerOption } from '@/components/pickers/types';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { formatInr } from '@/lib/format-inr';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
type Row = Record<string, unknown>;

const TABS = ['Schemes', 'Preauth', 'Claims', 'Denials & appeals', 'AR follow-up'] as const;
type Tab = (typeof TABS)[number];

const PREAUTH_STATUSES = ['DRAFT', 'SUBMITTED', 'QUERY', 'APPROVED', 'REJECTED', 'EXPIRED'];
const CLAIM_STATUSES = ['DRAFT', 'SUBMITTED', 'QUERY', 'APPROVED', 'PARTIALLY_APPROVED', 'REJECTED', 'SETTLED'];
const APPEAL_DECISIONS = ['UPHELD', 'OVERTURNED', 'CLOSED'];
const AR_STATUSES = ['OPEN', 'PROMISED', 'ESCALATED', 'RESOLVED'];
const AGING_BUCKETS = ['0_30', '31_60', '61_90', '90_PLUS'];

const asRows = (value: unknown): Row[] => (Array.isArray(value) ? (value as Row[]) : []);

function money(value: unknown): string {
  return formatInr(value as number | string | null | undefined);
}

interface Summary {
  pendingPreauths?: number;
  submittedClaims?: number;
  deniedAmountInr?: number;
  arOutstandingByBucket?: Record<string, number>;
  collectionRate?: number;
  arOutstandingTotalInr?: number;
}

function SummaryCard({ label, value, hint }: { label: string; value: string; hint?: string }) {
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
      <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{label}</div>
      <div style={{ fontSize: 20, fontWeight: 700 }}>{value}</div>
      {hint ? <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{hint}</div> : null}
    </div>
  );
}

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

export function RcmWorkbenchWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState<Tab>('Schemes');
  const [summary, setSummary] = useState<Summary | null>(null);
  const [schemes, setSchemes] = useState<Row[]>([]);
  const [preauths, setPreauths] = useState<Row[]>([]);
  const [claims, setClaims] = useState<Row[]>([]);
  const [appeals, setAppeals] = useState<Row[]>([]);
  const [arRows, setArRows] = useState<Row[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [preauthForm, setPreauthForm] = useState({
    patientId: '',
    schemeCode: 'PM_JAY',
    packageCode: '',
    diagnosis: '',
    estimatedCostInr: '',
  });
  const [preauthDecision, setPreauthDecision] = useState({
    id: '',
    status: 'SUBMITTED',
    referenceNumber: '',
    approvedAmountInr: '',
    queryNotes: '',
    decisionNotes: '',
  });
  const [claimForm, setClaimForm] = useState({
    patientId: '',
    schemeCode: 'PM_JAY',
    claimAmountInr: '',
    claimNumber: '',
    invoiceId: '',
  });
  const [claimStatus, setClaimStatus] = useState({
    id: '',
    status: 'SUBMITTED',
    approvedAmountInr: '',
    denialReason: '',
    shortfallInr: '',
    notes: '',
  });
  const [settleForm, setSettleForm] = useState({ id: '', settledAmount: '' });
  const [appealForm, setAppealForm] = useState({ claimId: '', reasonCode: '', reason: '' });
  const [appealDecision, setAppealDecision] = useState({ id: '', status: 'OVERTURNED', recoveredAmountInr: '', notes: '' });
  const [arForm, setArForm] = useState({
    payerName: '',
    outstandingInr: '',
    agingBucket: '0_30',
    nextActionDate: '',
    claimId: '',
    notes: '',
  });
  const [arStatus, setArStatus] = useState({ id: '', status: 'PROMISED', notes: '', nextActionDate: '' });

  const load = useCallback(async () => {
    try {
      const [summaryRow, schemeRows, preauthRows, claimRows, appealRows, arList] = await Promise.all([
        apiFetch<Summary>('/rcm-ops/summary').catch(() => null),
        apiFetch<Row[]>('/rcm-ops/schemes').catch(() => [] as Row[]),
        apiFetch<Row[]>('/rcm-ops/preauths').catch(() => [] as Row[]),
        apiFetch<Row[]>('/rcm-ops/claims').catch(() => [] as Row[]),
        apiFetch<Row[]>('/rcm-ops/appeals').catch(() => [] as Row[]),
        apiFetch<Row[]>('/rcm-ops/ar').catch(() => [] as Row[]),
      ]);
      setSummary(summaryRow && typeof summaryRow === 'object' ? (summaryRow as Summary) : null);
      setSchemes(asRows(schemeRows));
      setPreauths(asRows(preauthRows));
      setClaims(asRows(claimRows));
      setAppeals(asRows(appealRows));
      setArRows(asRows(arList));
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load RCM workbench');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['rcmops', 'billing'], load);

  async function run(path: string, body: unknown, done: string, method = 'POST') {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<Row>(path, { method, body: JSON.stringify(body) });
      setNotice(done);
      await load();
      return result;
    } catch (e) {
      setError(e instanceof Error ? e.message : done);
      return null;
    } finally {
      setBusy(false);
    }
  }

  async function createPreauth() {
    if (!preauthForm.patientId.trim() || !preauthForm.schemeCode) return;
    const result = await run(
      '/rcm-ops/preauths',
      {
        patientId: preauthForm.patientId.trim(),
        schemeCode: preauthForm.schemeCode,
        packageCode: preauthForm.packageCode.trim() || undefined,
        diagnosis: preauthForm.diagnosis.trim() || undefined,
        estimatedCostInr: preauthForm.estimatedCostInr.trim() ? Number(preauthForm.estimatedCostInr) : undefined,
      },
      'Preauth request created',
    );
    if (result) setPreauthForm({ ...preauthForm, patientId: '', packageCode: '', diagnosis: '', estimatedCostInr: '' });
  }

  async function updatePreauthStatus() {
    if (!preauthDecision.id) return;
    const result = await run(
      `/rcm-ops/preauths/${encodeURIComponent(preauthDecision.id)}/status`,
      {
        status: preauthDecision.status,
        referenceNumber: preauthDecision.referenceNumber.trim() || undefined,
        approvedAmountInr: preauthDecision.approvedAmountInr.trim() ? Number(preauthDecision.approvedAmountInr) : undefined,
        queryNotes: preauthDecision.queryNotes.trim() || undefined,
        decisionNotes: preauthDecision.decisionNotes.trim() || undefined,
      },
      `Preauth marked ${preauthDecision.status}`,
      'PATCH',
    );
    if (result) {
      setPreauthDecision({ ...preauthDecision, referenceNumber: '', approvedAmountInr: '', queryNotes: '', decisionNotes: '' });
    }
  }

  async function createClaim() {
    if (!claimForm.patientId.trim() || !claimForm.schemeCode || !(Number(claimForm.claimAmountInr) > 0)) return;
    const result = await run(
      '/rcm-ops/claims',
      {
        patientId: claimForm.patientId.trim(),
        schemeCode: claimForm.schemeCode,
        invoiceId: claimForm.invoiceId.trim() || undefined,
        claimAmountInr: Number(claimForm.claimAmountInr),
        claimNumber: claimForm.claimNumber.trim() || undefined,
      },
      'Claim created',
    );
    if (result) setClaimForm({ ...claimForm, patientId: '', claimAmountInr: '', claimNumber: '', invoiceId: '' });
  }

  async function updateClaimStatus() {
    if (!claimStatus.id) return;
    const result = await run(
      `/rcm-ops/claims/${encodeURIComponent(claimStatus.id)}/status`,
      {
        status: claimStatus.status,
        approvedAmountInr: claimStatus.approvedAmountInr.trim() ? Number(claimStatus.approvedAmountInr) : undefined,
        denialReason: claimStatus.denialReason.trim() || undefined,
        shortfallInr: claimStatus.shortfallInr.trim() ? Number(claimStatus.shortfallInr) : undefined,
        notes: claimStatus.notes.trim() || undefined,
      },
      `Claim marked ${claimStatus.status}`,
      'PATCH',
    );
    if (result) {
      setClaimStatus({ ...claimStatus, approvedAmountInr: '', denialReason: '', shortfallInr: '', notes: '' });
    }
  }

  async function settleClaim() {
    if (!settleForm.id) return;
    const result = await run(
      `/rcm-ops/claims/${encodeURIComponent(settleForm.id)}/settle`,
      { settledAmount: settleForm.settledAmount.trim() ? Number(settleForm.settledAmount) : undefined },
      'Claim settled',
    );
    if (result) setSettleForm({ ...settleForm, settledAmount: '' });
  }

  async function createAppeal() {
    if (!appealForm.claimId || !appealForm.reasonCode.trim() || !appealForm.reason.trim()) return;
    const result = await run(
      '/rcm-ops/appeals',
      {
        claimId: appealForm.claimId,
        reasonCode: appealForm.reasonCode.trim(),
        reason: appealForm.reason.trim(),
      },
      'Denial appeal created',
    );
    if (result) setAppealForm({ ...appealForm, reasonCode: '', reason: '' });
  }

  async function decideAppeal() {
    if (!appealDecision.id) return;
    const result = await run(
      `/rcm-ops/appeals/${encodeURIComponent(appealDecision.id)}/decision`,
      {
        status: appealDecision.status,
        recoveredAmountInr: appealDecision.recoveredAmountInr.trim() ? Number(appealDecision.recoveredAmountInr) : undefined,
        notes: appealDecision.notes.trim() || undefined,
      },
      `Appeal marked ${appealDecision.status}`,
      'PATCH',
    );
    if (result) setAppealDecision({ ...appealDecision, recoveredAmountInr: '', notes: '' });
  }

  async function createAr() {
    if (!arForm.payerName.trim() || !(Number(arForm.outstandingInr) > 0)) return;
    const result = await run(
      '/rcm-ops/ar',
      {
        claimId: arForm.claimId || undefined,
        payerName: arForm.payerName.trim(),
        outstandingInr: Number(arForm.outstandingInr),
        agingBucket: arForm.agingBucket,
        nextActionDate: arForm.nextActionDate || undefined,
        notes: arForm.notes.trim() || undefined,
      },
      'AR follow-up created',
    );
    if (result) setArForm({ ...arForm, payerName: '', outstandingInr: '', nextActionDate: '', claimId: '', notes: '' });
  }

  async function updateArStatus() {
    if (!arStatus.id) return;
    const result = await run(
      `/rcm-ops/ar/${encodeURIComponent(arStatus.id)}/status`,
      {
        status: arStatus.status,
        notes: arStatus.notes.trim() || undefined,
        nextActionDate: arStatus.nextActionDate || undefined,
      },
      `AR follow-up marked ${arStatus.status}`,
      'PATCH',
    );
    if (result) setArStatus({ ...arStatus, notes: '', nextActionDate: '' });
  }

  const schemeRows = schemes.map((row) => ({
    code: row.code,
    name: row.name,
    authority: row.authority,
    packageCode: row.packageCode,
    packageName: row.packageName,
    ceilingInr: money(row.ceilingInr),
    preauthRequired: row.preauthRequired ? 'yes' : 'no',
    isActive: row.isActive ? 'yes' : 'no',
  }));

  const preauthRows = preauths.map((row) => ({
    id: row.id,
    patientId: row.patientId,
    schemeCode: row.schemeCode,
    packageCode: row.packageCode,
    diagnosis: row.diagnosis,
    estimatedCostInr: money(row.estimatedCostInr),
    status: row.status,
    referenceNumber: row.referenceNumber,
    approvedAmountInr: money(row.approvedAmountInr),
  }));

  const claimRows = claims.map((row) => ({
    id: row.id,
    claimNumber: row.claimNumber,
    patientId: row.patientId,
    schemeCode: row.schemeCode,
    claimAmountInr: money(row.claimAmountInr),
    approvedAmountInr: money(row.approvedAmountInr),
    status: row.status,
    shortfallInr: money(row.shortfallInr),
    denialReason: row.denialReason,
  }));

  const appealRows = appeals.map((row) => ({
    id: row.id,
    appealNumber: row.appealNumber,
    claimId: row.claimId,
    reasonCode: row.reasonCode,
    reason: row.reason,
    status: row.status,
    recoveredAmountInr: money(row.recoveredAmountInr),
    decidedAt: row.decidedAt,
  }));

  const arTableRows = arRows.map((row) => ({
    id: row.id,
    payerName: row.payerName,
    claimId: row.claimId,
    outstandingInr: money(row.outstandingInr),
    agingBucket: row.agingBucket,
    nextActionDate: row.nextActionDate,
    status: row.status,
    notes: row.notes,
  }));

  const buckets = summary?.arOutstandingByBucket ?? {};
  const bucketHint = AGING_BUCKETS.map((bucket) => `${bucket.replace('_', '-')}: ${money(buckets[bucket])}`).join(' · ');
  const collectionRate = `${(Number(summary?.collectionRate ?? 0) * 100).toFixed(1)}%`;

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('RCM & denial/AR workbench')}
        description={t('India payer/scheme catalogue, preauth, claims, denials/appeals and AR follow-up.')}
        actions={
          <Button variant="outline" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack direction="row" gap={8} wrap style={{ marginTop: 12, marginBottom: 12 }}>
        <SummaryCard label="Pending preauths" value={String(summary?.pendingPreauths ?? 0)} />
        <SummaryCard label="Submitted claims" value={String(summary?.submittedClaims ?? 0)} />
        <SummaryCard label="Denied amount" value={money(summary?.deniedAmountInr)} />
        <SummaryCard
          label="AR outstanding"
          value={money(summary?.arOutstandingTotalInr)}
          hint={bucketHint}
        />
        <SummaryCard label="Collection rate" value={collectionRate} />
      </Stack>

      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginBottom: 12 }}>
        {TABS.map((entry) => (
          <Button key={entry} variant={tab === entry ? 'primary' : 'outline'} onClick={() => setTab(entry)}>
            {t(entry)}
          </Button>
        ))}
      </div>

      {tab === 'Schemes' ? (
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Payer / scheme programmes</h2>
          <DataTable rows={schemeRows} empty="No scheme programmes loaded." />
        </ContentPanel>
      ) : null}

      {tab === 'Preauth' ? (
        <Stack gap={16}>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Pre-authorisation requests</h2>
            <DataTable rows={preauthRows} empty="No pre-authorisation requests." />
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New pre-authorisation</h2>
            <Can anyOf="rcmops:write:case">
              <Stack direction="row" gap={8} align="flex-end" wrap>
                <div style={{ width: 260 }}>
                  <PatientPicker
                    apiFetch={apiFetch}
                    value={preauthForm.patientId}
                    onChange={(patientId) => setPreauthForm({ ...preauthForm, patientId })}
                  />
                </div>
                <div style={{ width: 170 }}>
                  <Select
                    label="Scheme"
                    value={preauthForm.schemeCode}
                    onChange={(e) => setPreauthForm({ ...preauthForm, schemeCode: e.target.value })}
                  >
                    {schemes.map((row) => (
                      <option key={String(row.code)} value={String(row.code)}>
                        {String(row.code)} — {String(row.name)}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 180 }}>
                  <Input
                    label="Package code"
                    value={preauthForm.packageCode}
                    onChange={(e) => setPreauthForm({ ...preauthForm, packageCode: e.target.value })}
                  />
                </div>
                <div style={{ width: 200 }}>
                  <Input
                    label="Diagnosis"
                    value={preauthForm.diagnosis}
                    onChange={(e) => setPreauthForm({ ...preauthForm, diagnosis: e.target.value })}
                  />
                </div>
                <div style={{ width: 150 }}>
                  <Input
                    label="Estimated cost (₹)"
                    type="number"
                    min={0}
                    value={preauthForm.estimatedCostInr}
                    onChange={(e) => setPreauthForm({ ...preauthForm, estimatedCostInr: e.target.value })}
                  />
                </div>
                <Button
                  variant="outline"
                  loading={busy}
                  disabled={!preauthForm.patientId.trim() || !preauthForm.schemeCode}
                  onClick={() => void createPreauth()}
                >
                  Create preauth
                </Button>
              </Stack>
            </Can>
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Pre-authorisation status</h2>
            <Can anyOf="rcmops:approve:claim">
              <Stack direction="row" gap={8} align="flex-end" wrap>
                <div style={{ width: 280 }}>
                  <Select
                    label="Preauth"
                    value={preauthDecision.id}
                    onChange={(e) => setPreauthDecision({ ...preauthDecision, id: e.target.value })}
                  >
                    <option value="">Select preauth</option>
                    {preauths.map((row) => (
                      <option key={String(row.id)} value={String(row.id)}>
                        {String(row.schemeCode ?? '')} · {String(row.status ?? '')} · {String(row.id).slice(0, 8)}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 160 }}>
                  <Select
                    label="Preauth status"
                    value={preauthDecision.status}
                    onChange={(e) => setPreauthDecision({ ...preauthDecision, status: e.target.value })}
                  >
                    {PREAUTH_STATUSES.map((status) => (
                      <option key={status} value={status}>
                        {status}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 160 }}>
                  <Input
                    label="Reference number"
                    value={preauthDecision.referenceNumber}
                    onChange={(e) => setPreauthDecision({ ...preauthDecision, referenceNumber: e.target.value })}
                  />
                </div>
                <div style={{ width: 150 }}>
                  <Input
                    label="Approved amount (₹)"
                    type="number"
                    min={0}
                    value={preauthDecision.approvedAmountInr}
                    onChange={(e) => setPreauthDecision({ ...preauthDecision, approvedAmountInr: e.target.value })}
                  />
                </div>
                <div style={{ width: 190 }}>
                  <Input
                    label="Query notes"
                    value={preauthDecision.queryNotes}
                    onChange={(e) => setPreauthDecision({ ...preauthDecision, queryNotes: e.target.value })}
                  />
                </div>
                <div style={{ width: 190 }}>
                  <Input
                    label="Decision notes"
                    value={preauthDecision.decisionNotes}
                    onChange={(e) => setPreauthDecision({ ...preauthDecision, decisionNotes: e.target.value })}
                  />
                </div>
                <Button variant="outline" loading={busy} disabled={!preauthDecision.id} onClick={() => void updatePreauthStatus()}>
                  Update preauth
                </Button>
              </Stack>
            </Can>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Claims' ? (
        <Stack gap={16}>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Claim submissions</h2>
            <DataTable rows={claimRows} empty="No claims." />
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New claim</h2>
            <Can anyOf="rcmops:write:case">
              <Stack direction="row" gap={8} align="flex-end" wrap>
                <div style={{ width: 260 }}>
                  <PatientPicker
                    apiFetch={apiFetch}
                    value={claimForm.patientId}
                    onChange={(patientId) => setClaimForm({ ...claimForm, patientId })}
                  />
                </div>
                <div style={{ width: 170 }}>
                  <Select
                    label="Claim scheme"
                    value={claimForm.schemeCode}
                    onChange={(e) => setClaimForm({ ...claimForm, schemeCode: e.target.value })}
                  >
                    {schemes.map((row) => (
                      <option key={String(row.code)} value={String(row.code)}>
                        {String(row.code)} — {String(row.name)}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 150 }}>
                  <Input
                    label="Claim amount (₹)"
                    type="number"
                    min={0}
                    value={claimForm.claimAmountInr}
                    onChange={(e) => setClaimForm({ ...claimForm, claimAmountInr: e.target.value })}
                  />
                </div>
                <div style={{ width: 170 }}>
                  <Input
                    label="Claim number"
                    value={claimForm.claimNumber}
                    onChange={(e) => setClaimForm({ ...claimForm, claimNumber: e.target.value })}
                  />
                </div>
                <div style={{ width: 220 }}>
                  <Input
                    label="Invoice ID"
                    value={claimForm.invoiceId}
                    onChange={(e) => setClaimForm({ ...claimForm, invoiceId: e.target.value })}
                  />
                </div>
                <Button
                  variant="outline"
                  loading={busy}
                  disabled={!claimForm.patientId.trim() || !claimForm.schemeCode || !(Number(claimForm.claimAmountInr) > 0)}
                  onClick={() => void createClaim()}
                >
                  Create claim
                </Button>
              </Stack>
            </Can>
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Claim decision &amp; settlement</h2>
            <Can anyOf="rcmops:approve:claim">
              <Stack direction="row" gap={8} align="flex-end" wrap>
                <div style={{ width: 280 }}>
                  <Select
                    label="Claim"
                    value={claimStatus.id}
                    onChange={(e) => setClaimStatus({ ...claimStatus, id: e.target.value })}
                  >
                    <option value="">Select claim</option>
                    {claims.map((row) => (
                      <option key={String(row.id)} value={String(row.id)}>
                        {String(row.claimNumber ?? '')} · {String(row.status ?? '')} · {money(row.claimAmountInr)}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 170 }}>
                  <Select
                    label="Claim status"
                    value={claimStatus.status}
                    onChange={(e) => setClaimStatus({ ...claimStatus, status: e.target.value })}
                  >
                    {CLAIM_STATUSES.map((status) => (
                      <option key={status} value={status}>
                        {status}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 150 }}>
                  <Input
                    label="Approved claim amount (₹)"
                    type="number"
                    min={0}
                    value={claimStatus.approvedAmountInr}
                    onChange={(e) => setClaimStatus({ ...claimStatus, approvedAmountInr: e.target.value })}
                  />
                </div>
                <div style={{ width: 140 }}>
                  <Input
                    label="Shortfall (₹)"
                    type="number"
                    min={0}
                    value={claimStatus.shortfallInr}
                    onChange={(e) => setClaimStatus({ ...claimStatus, shortfallInr: e.target.value })}
                  />
                </div>
                <div style={{ width: 200 }}>
                  <Input
                    label="Denial reason"
                    value={claimStatus.denialReason}
                    onChange={(e) => setClaimStatus({ ...claimStatus, denialReason: e.target.value })}
                  />
                </div>
                <div style={{ width: 180 }}>
                  <Input
                    label="Claim notes"
                    value={claimStatus.notes}
                    onChange={(e) => setClaimStatus({ ...claimStatus, notes: e.target.value })}
                  />
                </div>
                <Button variant="outline" loading={busy} disabled={!claimStatus.id} onClick={() => void updateClaimStatus()}>
                  Update claim
                </Button>
              </Stack>
              <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginTop: 10 }}>
                <div style={{ width: 280 }}>
                  <Select
                    label="Settle claim"
                    value={settleForm.id}
                    onChange={(e) => setSettleForm({ ...settleForm, id: e.target.value })}
                  >
                    <option value="">Select claim</option>
                    {claims.map((row) => (
                      <option key={String(row.id)} value={String(row.id)}>
                        {String(row.claimNumber ?? '')} · {String(row.status ?? '')}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 170 }}>
                  <Input
                    label="Settled amount (₹)"
                    type="number"
                    min={0}
                    value={settleForm.settledAmount}
                    onChange={(e) => setSettleForm({ ...settleForm, settledAmount: e.target.value })}
                  />
                </div>
                <Button variant="outline" loading={busy} disabled={!settleForm.id} onClick={() => void settleClaim()}>
                  Settle claim
                </Button>
              </Stack>
            </Can>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Denials & appeals' ? (
        <Stack gap={16}>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Denial appeals</h2>
            <DataTable rows={appealRows} empty="No denial appeals." />
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New denial appeal</h2>
            <Can anyOf="rcmops:write:case">
              <Stack direction="row" gap={8} align="flex-end" wrap>
                <div style={{ width: 280 }}>
                  <Select
                    label="Appeal claim"
                    value={appealForm.claimId}
                    onChange={(e) => setAppealForm({ ...appealForm, claimId: e.target.value })}
                  >
                    <option value="">Select claim</option>
                    {claims.map((row) => (
                      <option key={String(row.id)} value={String(row.id)}>
                        {String(row.claimNumber ?? '')} · {String(row.status ?? '')}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 150 }}>
                  <Input
                    label="Reason code"
                    value={appealForm.reasonCode}
                    onChange={(e) => setAppealForm({ ...appealForm, reasonCode: e.target.value })}
                  />
                </div>
                <div style={{ flex: 1, minWidth: 220 }}>
                  <Input
                    label="Appeal reason"
                    value={appealForm.reason}
                    onChange={(e) => setAppealForm({ ...appealForm, reason: e.target.value })}
                  />
                </div>
                <Button
                  variant="outline"
                  loading={busy}
                  disabled={!appealForm.claimId || !appealForm.reasonCode.trim() || !appealForm.reason.trim()}
                  onClick={() => void createAppeal()}
                >
                  Create appeal
                </Button>
              </Stack>
            </Can>
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Appeal decision</h2>
            <Can anyOf="rcmops:approve:claim">
              <Stack direction="row" gap={8} align="flex-end" wrap>
                <div style={{ width: 280 }}>
                  <Select
                    label="Appeal"
                    value={appealDecision.id}
                    onChange={(e) => setAppealDecision({ ...appealDecision, id: e.target.value })}
                  >
                    <option value="">Select appeal</option>
                    {appeals.map((row) => (
                      <option key={String(row.id)} value={String(row.id)}>
                        {String(row.appealNumber ?? '')} · {String(row.reasonCode ?? '')} · {String(row.status ?? '')}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 160 }}>
                  <Select
                    label="Appeal outcome"
                    value={appealDecision.status}
                    onChange={(e) => setAppealDecision({ ...appealDecision, status: e.target.value })}
                  >
                    {APPEAL_DECISIONS.map((status) => (
                      <option key={status} value={status}>
                        {status}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 170 }}>
                  <Input
                    label="Recovered amount (₹)"
                    type="number"
                    min={0}
                    value={appealDecision.recoveredAmountInr}
                    onChange={(e) => setAppealDecision({ ...appealDecision, recoveredAmountInr: e.target.value })}
                  />
                </div>
                <div style={{ width: 220 }}>
                  <Input
                    label="Appeal notes"
                    value={appealDecision.notes}
                    onChange={(e) => setAppealDecision({ ...appealDecision, notes: e.target.value })}
                  />
                </div>
                <Button variant="outline" loading={busy} disabled={!appealDecision.id} onClick={() => void decideAppeal()}>
                  Decide appeal
                </Button>
              </Stack>
            </Can>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'AR follow-up' ? (
        <Stack gap={16}>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>AR follow-up worklist</h2>
            <DataTable rows={arTableRows} empty="No AR follow-ups." />
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New AR follow-up</h2>
            <Can anyOf="rcmops:write:case">
              <Stack direction="row" gap={8} align="flex-end" wrap>
                <div style={{ width: 220 }}>
                  <Input
                    label="Payer name"
                    value={arForm.payerName}
                    onChange={(e) => setArForm({ ...arForm, payerName: e.target.value })}
                  />
                </div>
                <div style={{ width: 150 }}>
                  <Input
                    label="Outstanding (₹)"
                    type="number"
                    min={0}
                    value={arForm.outstandingInr}
                    onChange={(e) => setArForm({ ...arForm, outstandingInr: e.target.value })}
                  />
                </div>
                <div style={{ width: 140 }}>
                  <Select
                    label="Aging bucket"
                    value={arForm.agingBucket}
                    onChange={(e) => setArForm({ ...arForm, agingBucket: e.target.value })}
                  >
                    {AGING_BUCKETS.map((bucket) => (
                      <option key={bucket} value={bucket}>
                        {bucket}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 160 }}>
                  <Input
                    label="Next action date"
                    type="date"
                    value={arForm.nextActionDate}
                    onChange={(e) => setArForm({ ...arForm, nextActionDate: e.target.value })}
                  />
                </div>
                <div style={{ width: 220 }}>
                  <Select
                    label="AR claim"
                    value={arForm.claimId}
                    onChange={(e) => setArForm({ ...arForm, claimId: e.target.value })}
                  >
                    <option value="">No claim link</option>
                    {claims.map((row) => (
                      <option key={String(row.id)} value={String(row.id)}>
                        {String(row.claimNumber ?? '')} · {String(row.status ?? '')}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 180 }}>
                  <Input
                    label="AR notes"
                    value={arForm.notes}
                    onChange={(e) => setArForm({ ...arForm, notes: e.target.value })}
                  />
                </div>
                <Button
                  variant="outline"
                  loading={busy}
                  disabled={!arForm.payerName.trim() || !(Number(arForm.outstandingInr) > 0)}
                  onClick={() => void createAr()}
                >
                  Create AR follow-up
                </Button>
              </Stack>
            </Can>
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Update AR status</h2>
            <Can anyOf="rcmops:write:case">
              <Stack direction="row" gap={8} align="flex-end" wrap>
                <div style={{ width: 280 }}>
                  <Select
                    label="AR item"
                    value={arStatus.id}
                    onChange={(e) => setArStatus({ ...arStatus, id: e.target.value })}
                  >
                    <option value="">Select AR item</option>
                    {arRows.map((row) => (
                      <option key={String(row.id)} value={String(row.id)}>
                        {String(row.payerName ?? '')} · {String(row.agingBucket ?? '')} · {String(row.status ?? '')}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 160 }}>
                  <Select
                    label="AR status"
                    value={arStatus.status}
                    onChange={(e) => setArStatus({ ...arStatus, status: e.target.value })}
                  >
                    {AR_STATUSES.map((status) => (
                      <option key={status} value={status}>
                        {status}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 160 }}>
                  <Input
                    label="AR status next date"
                    type="date"
                    value={arStatus.nextActionDate}
                    onChange={(e) => setArStatus({ ...arStatus, nextActionDate: e.target.value })}
                  />
                </div>
                <div style={{ width: 220 }}>
                  <Input
                    label="AR status notes"
                    value={arStatus.notes}
                    onChange={(e) => setArStatus({ ...arStatus, notes: e.target.value })}
                  />
                </div>
                <Button variant="outline" loading={busy} disabled={!arStatus.id} onClick={() => void updateArStatus()}>
                  Update AR
                </Button>
              </Stack>
            </Can>
          </ContentPanel>
        </Stack>
      ) : null}
    </div>
  );
}
