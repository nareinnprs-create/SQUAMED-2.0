'use client';

import { useCallback, useEffect, useMemo, useState } from 'react';
import { Button, ContentPanel, Input, PageHeader, Select, Stack, StatusIndicator,
  t,
} from '@squamed/ui';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { DataTable } from '@/components/data-table';
import { Can } from '@/components/can';
import { formatInr, localDate } from '@/lib/format-inr';

type Row = Record<string, unknown>;

interface PatientSummary {
  id: string;
  mrn: string | null;
  firstName: string | null;
  lastName: string | null;
}

function asRows(value: unknown): Row[] {
  return Array.isArray(value) ? (value as Row[]) : [];
}

function fullName(patient: PatientSummary | null): string {
  if (!patient) return '';
  return [patient.firstName, patient.lastName].filter(Boolean).join(' ') || patient.mrn || patient.id;
}

const UUID_RE = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

function withoutIds(rows: Row[]): Row[] {
  return rows.map((row) => {
    const out: Row = {};
    for (const [key, value] of Object.entries(row)) {
      if (value === null || value === undefined) continue;
      if (typeof value === 'string' && UUID_RE.test(value)) continue;
      if (Array.isArray(value)) {
        out[key] = value.map((item) =>
          item && typeof item === 'object'
            ? Object.fromEntries(
                Object.entries(item as Row).filter(
                  ([, v]) => !(typeof v === 'string' && UUID_RE.test(v)),
                ),
              )
            : item,
        );
        continue;
      }
      out[key] = value;
    }
    return out;
  });
}

function downloadFile(name: string, content: string, type: string) {
  if (typeof URL === 'undefined' || typeof URL.createObjectURL !== 'function') return;
  const blob = new Blob([content], { type });
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = name;
  anchor.click();
  URL.revokeObjectURL(url);
}

export function InsuranceWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [payers, setPayers] = useState<Row[]>([]);
  const [policies, setPolicies] = useState<Row[]>([]);
  const [preauth, setPreauth] = useState<Row[]>([]);
  const [claims, setClaims] = useState<Row[]>([]);
  const [invoices, setInvoices] = useState<Row[]>([]);
  const [schemePackages, setSchemePackages] = useState<Row[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [risk, setRisk] = useState<{ score: number; band: string; reasons: string[] } | null>(null);
  const [schemeFilter, setSchemeFilter] = useState('ALL');
  const [packageCode, setPackageCode] = useState('');

  const [payer, setPayer] = useState({ code: '', name: '', payerType: 'TPA' });
  const [patientQuery, setPatientQuery] = useState('');
  const [patientResults, setPatientResults] = useState<PatientSummary[]>([]);
  const [selectedPatient, setSelectedPatient] = useState<PatientSummary | null>(null);
  const [policy, setPolicy] = useState({
    payerId: '',
    policyNumber: '',
    validFrom: localDate(new Date()),
    validTo: '',
    coverageLimit: '50000',
  });
  const [preauthForm, setPreauthForm] = useState({ policyId: '', requestedAmount: '5000' });
  const [decisionForm, setDecisionForm] = useState({ preauthId: '', status: 'APPROVED', approvedAmount: '', reason: '' });
  const [claimForm, setClaimForm] = useState({ policyId: '', invoiceId: '', useEncounter: false });
  const [openEncounterId, setOpenEncounterId] = useState<string | null>(null);
  const [statusForm, setStatusForm] = useState({
    claimId: '',
    status: 'APPROVED',
    note: '',
    denialCode: '',
    denialReason: '',
    settledAmount: '',
  });
  const [appealNote, setAppealNote] = useState('');
  const [bundle, setBundle] = useState<Row | null>(null);

  const load = useCallback(async () => {
    try {
      const [payerList, policyList, preauthList, claimList, schemeList, invoiceList] = await Promise.all([
        apiFetch<Row[]>('/insurance/payers').catch(() => [] as Row[]),
        apiFetch<Row[]>('/insurance/policies').catch(() => [] as Row[]),
        apiFetch<Row[]>('/insurance/preauth').catch(() => [] as Row[]),
        apiFetch<Row[]>('/claims').catch(() => [] as Row[]),
        apiFetch<Row[]>('/billing/packages').catch(() => [] as Row[]),
        apiFetch<Row[]>('/billing/invoices').catch(() => [] as Row[]),
      ]);
      setPayers(asRows(payerList));
      setPolicies(asRows(policyList));
      setPreauth(asRows(preauthList));
      setClaims(asRows(claimList));
      setSchemePackages(asRows(schemeList).filter((row) => row.scheme === 'PMJAY' || row.scheme === 'CGHS'));
      setInvoices(asRows(invoiceList));
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load insurance');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  // Realtime: another seat's write repaints this screen without waiting for a reload.
  useRealtimeRefresh(['insurance', 'billing'], load);

  async function post(path: string, body: unknown, done: string) {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<Row>(path, { method: 'POST', body: JSON.stringify(body) });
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

  async function searchPatients() {
    const term = patientQuery.trim();
    if (!term) return;
    setBusy(true);
    setError(null);
    try {
      const data = await apiFetch<PatientSummary[]>(`/patients?query=${encodeURIComponent(term)}`);
      setPatientResults(Array.isArray(data) ? data : []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to search patients');
      setPatientResults([]);
    } finally {
      setBusy(false);
    }
  }

  async function selectPolicyForClaims(policyId: string) {
    setClaimForm((current) => ({ ...current, policyId }));
    setOpenEncounterId(null);
    const found = policies.find((p) => String(p.id) === policyId);
    const patientId = found?.patientId ? String(found.patientId) : '';
    if (!patientId) return;
    try {
      const context = await apiFetch<Row>(`/encounters/patient-context/${encodeURIComponent(patientId)}`).catch(() => null);
      if (context?.openEncounterId) setOpenEncounterId(String(context.openEncounterId));
    } catch {
      setOpenEncounterId(null);
    }
  }

  // H2.2: what the payer is likely to reject, before the claim is submitted.
  async function checkRisk() {
    if (!claimForm.policyId || !claimForm.invoiceId) return;
    setBusy(true);
    setError(null);
    try {
      const data = await apiFetch<{ score: number; band: string; reasons: string[] }>(
        `/claims/denial-risk?policyId=${encodeURIComponent(claimForm.policyId)}&invoiceId=${encodeURIComponent(claimForm.invoiceId)}`,
      );
      setRisk(data);
    } catch (e) {
      setRisk(null);
      setError(e instanceof Error ? e.message : 'Could not score the claim');
    } finally {
      setBusy(false);
    }
  }

  async function loadBundle() {
    if (!statusForm.claimId) return;
    setBusy(true);
    setError(null);
    try {
      const data = await apiFetch<Row>(`/nhcx/claims/${encodeURIComponent(statusForm.claimId)}/bundle`);
      setBundle(data);
      setNotice('NHCX bundle loaded');
    } catch (e) {
      setBundle(null);
      setError(e instanceof Error ? e.message : 'Failed to load NHCX bundle');
    } finally {
      setBusy(false);
    }
  }

  async function decidePreauth() {
    if (!decisionForm.preauthId) return;
    const body: Record<string, unknown> = {
      status: decisionForm.status,
      reason: decisionForm.reason.trim() || undefined,
    };
    if (decisionForm.status === 'APPROVED' && decisionForm.approvedAmount.trim()) {
      body.approvedAmount = Number(decisionForm.approvedAmount);
    }
    const result = await post(`/insurance/preauth/${encodeURIComponent(decisionForm.preauthId)}/decide`, body, `Pre-authorisation ${decisionForm.status.toLowerCase()}`);
    if (result) setDecisionForm({ ...decisionForm, preauthId: '', approvedAmount: '', reason: '' });
  }

  async function submitClaim() {
    if (!statusForm.claimId) return;
    await post(`/claims/${encodeURIComponent(statusForm.claimId)}/submit`, {}, 'Claim submitted');
  }

  async function recordClaimStatus() {
    if (!statusForm.claimId) return;
    const body: Record<string, unknown> = {
      status: statusForm.status,
      note: statusForm.note.trim() || undefined,
    };
    if (statusForm.status === 'REJECTED' || statusForm.status === 'DENIED') {
      body.denialCode = statusForm.denialCode.trim() || undefined;
      body.denialReason = statusForm.denialReason.trim() || undefined;
    }
    if (statusForm.status === 'SETTLED' && statusForm.settledAmount.trim()) {
      body.settledAmount = Number(statusForm.settledAmount);
    }
    const result = await post(`/claims/${encodeURIComponent(statusForm.claimId)}/status`, body, `Claim marked ${statusForm.status.toLowerCase()}`);
    if (result) setStatusForm({ ...statusForm, note: '', denialCode: '', denialReason: '', settledAmount: '' });
  }

  async function appealClaim() {
    if (!statusForm.claimId || !appealNote.trim()) return;
    const result = await post(`/claims/${encodeURIComponent(statusForm.claimId)}/appeal`, { note: appealNote.trim() }, 'Claim appealed and resubmitted');
    if (result) setAppealNote('');
  }

  const filteredPackages = useMemo(
    () => schemePackages.filter((row) => schemeFilter === 'ALL' || row.scheme === schemeFilter),
    [schemePackages, schemeFilter],
  );
  const selectedPackage = schemePackages.find((row) => row.code === packageCode) ?? null;
  const selectedPackagePrice = (() => {
    if (!selectedPackage) return null;
    const versions = asRows(selectedPackage.versions);
    return versions.length > 0 ? versions[0].priceInr : null;
  })();

  const policyLabel = (row: Row) => {
    const payerName = payers.find((p) => String(p.id) === String(row.payerId))?.name;
    return `${String(row.policyNumber ?? row.id)}${payerName ? ` — ${String(payerName)}` : ''}`;
  };
  const invoiceLabel = (row: Row) =>
    `${String(row.invoiceNumber ?? row.id)} — ${formatInr(row.totalInr as number | undefined)} (due ${formatInr(row.amountDueInr as number | undefined)}, ${String(row.status ?? '')})`;
  const claimLabel = (row: Row) => `${String(row.claimNumber ?? 'Claim')} - ${String(row.status ?? '')}`;
  const preauthLabel = (row: Row) => {
    const policy = policies.find((p) => String(p.id) === String(row.policyId));
    const base = policy ? policyLabel(policy) : 'Pre-authorisation';
    return `${base} - ${String(row.status ?? '')} - ${formatInr(row.requestedAmount as number | undefined)}`;
  };

  const policyInvoices = useMemo(() => {
    const found = policies.find((p) => String(p.id) === claimForm.policyId);
    const patientId = found?.patientId ? String(found.patientId) : '';
    if (!patientId) return invoices;
    return invoices.filter((invoice) => String(invoice.patientId) === patientId);
  }, [invoices, policies, claimForm.policyId]);

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Insurance')}
        description={t('Payers, policies, pre-authorisation decisions, claims, scheme packages and NHCX bundles.')}
        actions={
          <Button variant="outline" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        {/* H3.4: the published scheme rates a desk quotes against. */}
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Scheme packages (PM-JAY / CGHS)</h2>
          <Stack direction="row" gap={8} align="flex-end" wrap>
            <div style={{ width: 160 }}>
              <Select label="Scheme" value={schemeFilter} onChange={(e) => { setSchemeFilter(e.target.value); setPackageCode(''); }}>
                <option value="ALL">All schemes</option>
                <option value="PMJAY">PM-JAY</option>
                <option value="CGHS">CGHS</option>
              </Select>
            </div>
            <div style={{ width: 360 }}>
              <Select label="Package" value={packageCode} onChange={(e) => setPackageCode(e.target.value)}>
                <option value="">Select package</option>
                {filteredPackages.map((pkg) => (
                  <option key={String(pkg.code)} value={String(pkg.code)}>
                    {String(pkg.code)} — {String(pkg.name ?? '')} ({String(pkg.scheme ?? '')})
                  </option>
                ))}
              </Select>
            </div>
          </Stack>
          {selectedPackage ? (
            <div style={{ marginTop: 8 }}>
              <StatusIndicator
                tone="information"
                label={`${String(selectedPackage.code)} — ${String(selectedPackage.name ?? '')} (${String(selectedPackage.scheme ?? '')})${selectedPackagePrice != null ? ` — ${formatInr(selectedPackagePrice as number)}` : ''}`}
              />
            </div>
          ) : null}
          <div style={{ marginTop: 10 }}>
            <DataTable rows={withoutIds(filteredPackages)} empty="No scheme packages loaded." />
          </div>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Payers</h2>
          <DataTable rows={withoutIds(payers)} empty="No payers." />
          <Can anyOf="insurance:manage:claim">
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', marginTop: 12, flexWrap: 'wrap' }}>
              <div style={{ width: 120 }}>
                <Input label={t('Code')} value={payer.code} onChange={(e) => setPayer({ ...payer, code: e.target.value })} />
              </div>
              <div style={{ flex: 1, minWidth: 180 }}>
                <Input label={t('Name')} value={payer.name} onChange={(e) => setPayer({ ...payer, name: e.target.value })} />
              </div>
              <div style={{ width: 140 }}>
                <Select label={t('Type')} value={payer.payerType} onChange={(e) => setPayer({ ...payer, payerType: e.target.value })}>
                  <option value="TPA">TPA</option>
                  <option value="CORPORATE">Corporate</option>
                  <option value="GOVERNMENT">Government</option>
                  <option value="PMJAY">PMJAY</option>
                  <option value="CGHS">CGHS</option>
                </Select>
              </div>
              <Button
                variant="outline"
                disabled={busy || !payer.code || !payer.name}
                onClick={async () => {
                  const created = await post('/insurance/payers', payer, 'Payer added');
                  if (created) setPayer({ code: '', name: '', payerType: payer.payerType });
                }}
              >
                Add payer
              </Button>
            </div>
          </Can>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Policies</h2>
          <DataTable rows={withoutIds(policies)} empty="No policies." />
          <Can anyOf="insurance:manage:claim">
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', marginTop: 12, flexWrap: 'wrap' }}>
              <div style={{ flex: 1, minWidth: 200 }}>
                <Input
                  label={t('Find patient')}
                  placeholder={t('Name, MRN, phone...')}
                  value={patientQuery}
                  onChange={(e) => setPatientQuery(e.target.value)}
                  onKeyDown={(e) => {
                    if (e.key === 'Enter') void searchPatients();
                  }}
                />
              </div>
              <Button variant="outline" loading={busy} onClick={() => void searchPatients()}>
                Search patient
              </Button>
            </div>
            {patientResults.length > 0 ? (
              <Stack gap={4} style={{ marginTop: 8 }}>
                {patientResults.map((patient) => (
                  <button
                    key={patient.id}
                    type="button"
                    onClick={() => {
                      setSelectedPatient(patient);
                      setPatientResults([]);
                      setPatientQuery('');
                    }}
                    style={{
                      display: 'flex',
                      justifyContent: 'space-between',
                      gap: 12,
                      width: '100%',
                      padding: '8px 10px',
                      border: '1px solid var(--sq-border)',
                      borderRadius: 8,
                      background: 'var(--sq-surface)',
                      color: 'var(--sq-fg)',
                      textAlign: 'left',
                      fontFamily: 'inherit',
                      fontSize: 14,
                      cursor: 'pointer',
                    }}
                  >
                    <strong>{fullName(patient)}</strong>
                    <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>MRN {patient.mrn ?? '—'}</span>
                  </button>
                ))}
              </Stack>
            ) : null}
            {selectedPatient ? (
              <div style={{ marginTop: 8 }}>
                <StatusIndicator tone="success" label={`Patient: ${fullName(selectedPatient)} (MRN ${selectedPatient.mrn ?? '—'})`} />
              </div>
            ) : null}
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', marginTop: 12, flexWrap: 'wrap' }}>
              <div style={{ width: 240 }}>
                <Select label="Payer" value={policy.payerId} onChange={(e) => setPolicy({ ...policy, payerId: e.target.value })}>
                  <option value="">Select payer</option>
                  {payers.map((p) => (
                    <option key={String(p.id)} value={String(p.id)}>
                      {String(p.code ?? '')} — {String(p.name ?? '')}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 160 }}>
                <Input label="Policy number" value={policy.policyNumber} onChange={(e) => setPolicy({ ...policy, policyNumber: e.target.value })} />
              </div>
              <div style={{ width: 150 }}>
                <Input label="Valid from" type="date" value={policy.validFrom} onChange={(e) => setPolicy({ ...policy, validFrom: e.target.value })} />
              </div>
              <div style={{ width: 150 }}>
                <Input label="Valid to" type="date" value={policy.validTo} onChange={(e) => setPolicy({ ...policy, validTo: e.target.value })} />
              </div>
              <div style={{ width: 140 }}>
                <Input label="Cover limit (₹)" type="number" value={policy.coverageLimit} onChange={(e) => setPolicy({ ...policy, coverageLimit: e.target.value })} />
              </div>
              <Button
                variant="outline"
                disabled={
                  busy ||
                  !selectedPatient ||
                  !policy.payerId ||
                  !policy.policyNumber ||
                  !policy.validFrom ||
                  !(Number(policy.coverageLimit) > 0)
                }
                onClick={async () => {
                  if (!selectedPatient) return;
                  const created = await post(
                    '/insurance/policies',
                    {
                      patientId: selectedPatient.id,
                      payerId: policy.payerId,
                      policyNumber: policy.policyNumber,
                      validFrom: policy.validFrom,
                      validTo: policy.validTo || undefined,
                      coverageLimit: Number(policy.coverageLimit),
                    },
                    'Policy added',
                  );
                  if (created) setPolicy({ ...policy, policyNumber: '' });
                }}
              >
                Add policy
              </Button>
            </div>
          </Can>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Pre-authorisation')}</h2>
          <DataTable rows={withoutIds(preauth)} empty="No pre-authorisation requests." />
          <Can anyOf="insurance:manage:claim">
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', marginTop: 12, flexWrap: 'wrap' }}>
              <div style={{ width: 300 }}>
                <Select label="Preauth policy" value={preauthForm.policyId} onChange={(e) => setPreauthForm({ ...preauthForm, policyId: e.target.value })}>
                  <option value="">Select policy</option>
                  {policies.map((p) => (
                    <option key={String(p.id)} value={String(p.id)}>
                      {policyLabel(p)}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 160 }}>
                <Input label="Amount (₹)" type="number" value={preauthForm.requestedAmount} onChange={(e) => setPreauthForm({ ...preauthForm, requestedAmount: e.target.value })} />
              </div>
              <Button
                variant="outline"
                disabled={busy || !preauthForm.policyId || !(Number(preauthForm.requestedAmount) > 0)}
                onClick={() => void post('/insurance/preauth', { policyId: preauthForm.policyId, requestedAmount: Number(preauthForm.requestedAmount) }, 'Pre-authorisation requested')}
              >
                Request pre-authorisation
              </Button>
            </div>
            <div style={{ marginTop: 14 }}>
              <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Pre-authorisation decision</h3>
              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                <div style={{ width: 300 }}>
                  <Select label={t('Pre-authorisation')} value={decisionForm.preauthId} onChange={(e) => setDecisionForm({ ...decisionForm, preauthId: e.target.value })}>
                    <option value="">Select request</option>
                    {preauth.map((row) => (
                      <option key={String(row.id)} value={String(row.id)}>
                        {preauthLabel(row)}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 150 }}>
                  <Select label="Decision" value={decisionForm.status} onChange={(e) => setDecisionForm({ ...decisionForm, status: e.target.value })}>
                    <option value="APPROVED">{t('Approve')}</option>
                    <option value="REJECTED">Reject / deny</option>
                    <option value="QUERIED">{t('Query')}</option>
                  </Select>
                </div>
                <div style={{ width: 150 }}>
                  <Input label="Approved amount (₹)" type="number" value={decisionForm.approvedAmount} onChange={(e) => setDecisionForm({ ...decisionForm, approvedAmount: e.target.value })} />
                </div>
                <div style={{ flex: 1, minWidth: 200 }}>
                  <Input label="Decision reason" value={decisionForm.reason} onChange={(e) => setDecisionForm({ ...decisionForm, reason: e.target.value })} />
                </div>
                <Button
                  loading={busy}
                  disabled={
                    !decisionForm.preauthId ||
                    ((decisionForm.status === 'REJECTED' || decisionForm.status === 'QUERIED') && !decisionForm.reason.trim())
                  }
                  onClick={() => void decidePreauth()}
                >
                  Record decision
                </Button>
              </div>
            </div>
          </Can>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Claims</h2>
          <DataTable rows={withoutIds(claims)} empty="No claims." />
          <Can anyOf="insurance:manage:claim">
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', marginTop: 12, flexWrap: 'wrap' }}>
              <div style={{ width: 300 }}>
                <Select label="Claim policy" value={claimForm.policyId} onChange={(e) => void selectPolicyForClaims(e.target.value)}>
                  <option value="">Select policy</option>
                  {policies.map((p) => (
                    <option key={String(p.id)} value={String(p.id)}>
                      {policyLabel(p)}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 340 }}>
                <Select label={t('Invoice')} value={claimForm.invoiceId} onChange={(e) => setClaimForm({ ...claimForm, invoiceId: e.target.value })}>
                  <option value="">Select invoice</option>
                  {policyInvoices.map((invoice) => (
                    <option key={String(invoice.id)} value={String(invoice.id)}>
                      {invoiceLabel(invoice)}
                    </option>
                  ))}
                </Select>
              </div>
              {openEncounterId ? (
                <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                  <input
                    type="checkbox"
                    checked={claimForm.useEncounter}
                    onChange={(e) => setClaimForm({ ...claimForm, useEncounter: e.target.checked })}
                  />
                  Attach open encounter ICD codes
                </label>
              ) : null}
              <Button
                variant="outline"
                disabled={busy || !claimForm.policyId || !claimForm.invoiceId}
                onClick={() =>
                  void post(
                    '/claims/assemble',
                    {
                      policyId: claimForm.policyId,
                      invoiceId: claimForm.invoiceId,
                      encounterId: claimForm.useEncounter && openEncounterId ? openEncounterId : undefined,
                    },
                    'Claim assembled',
                  )
                }
              >
                Assemble claim
              </Button>
              <Button variant="outline" disabled={busy || !claimForm.policyId || !claimForm.invoiceId} onClick={() => void checkRisk()}>
                Check denial risk
              </Button>
            </div>
          </Can>
          {risk ? (
            <div style={{ marginTop: 8 }}>
              <StatusIndicator
                tone={risk.band === 'high' ? 'critical' : risk.band === 'medium' ? 'warning' : 'success'}
                label={`Denial risk ${risk.score}/100 (${risk.band})${risk.reasons.length ? `: ${risk.reasons.join('; ')}` : ''}`}
              />
            </div>
          ) : null}

          <div style={{ marginTop: 14 }}>
            <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Claim lifecycle</h3>
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
              <div style={{ width: 300 }}>
                <Select label="Claim" value={statusForm.claimId} onChange={(e) => { setStatusForm({ ...statusForm, claimId: e.target.value }); setBundle(null); }}>
                  <option value="">Select claim</option>
                  {claims.map((row) => (
                    <option key={String(row.id)} value={String(row.id)}>
                      {claimLabel(row)}
                    </option>
                  ))}
                </Select>
              </div>
              <Button variant="outline" disabled={!statusForm.claimId} loading={busy} onClick={() => void loadBundle()}>
                Load NHCX bundle
              </Button>
              <Can anyOf="insurance:manage:claim">
                <Button variant="outline" loading={busy} disabled={!statusForm.claimId} onClick={() => void submitClaim()}>
                  Submit claim
                </Button>
              </Can>
            </div>

            <Can anyOf="insurance:manage:claim">
              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginTop: 10 }}>
                <div style={{ width: 160 }}>
                  <Select label="New status" value={statusForm.status} onChange={(e) => setStatusForm({ ...statusForm, status: e.target.value })}>
                    <option value="QUERIED">{t('Query')}</option>
                    <option value="APPROVED">Approved</option>
                    <option value="REJECTED">Rejected</option>
                    <option value="SETTLED">Settled</option>
                  </Select>
                </div>
                <div style={{ width: 160 }}>
                  <Input label={t('Note')} value={statusForm.note} onChange={(e) => setStatusForm({ ...statusForm, note: e.target.value })} />
                </div>
                {statusForm.status === 'REJECTED' ? (
                  <>
                    <div style={{ width: 140 }}>
                      <Input label="Denial code" value={statusForm.denialCode} onChange={(e) => setStatusForm({ ...statusForm, denialCode: e.target.value })} />
                    </div>
                    <div style={{ width: 220 }}>
                      <Input label="Denial reason" value={statusForm.denialReason} onChange={(e) => setStatusForm({ ...statusForm, denialReason: e.target.value })} />
                    </div>
                  </>
                ) : null}
                {statusForm.status === 'SETTLED' ? (
                  <div style={{ width: 160 }}>
                    <Input label="Settled amount (₹)" type="number" value={statusForm.settledAmount} onChange={(e) => setStatusForm({ ...statusForm, settledAmount: e.target.value })} />
                  </div>
                ) : null}
                <Button
                  loading={busy}
                  disabled={
                    !statusForm.claimId ||
                    (statusForm.status === 'REJECTED' && (!statusForm.denialCode.trim() || !statusForm.denialReason.trim()))
                  }
                  onClick={() => void recordClaimStatus()}
                >
                  Record claim status
                </Button>
              </div>
              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginTop: 10 }}>
                <div style={{ flex: 1, minWidth: 240 }}>
                  <Input label="Appeal / rework note" value={appealNote} onChange={(e) => setAppealNote(e.target.value)} />
                </div>
                <Button variant="outline" loading={busy} disabled={!statusForm.claimId || !appealNote.trim()} onClick={() => void appealClaim()}>
                  Appeal / rework claim
                </Button>
              </div>
            </Can>
          </div>

          {bundle ? (
            <div style={{ marginTop: 12 }}>
              <Stack direction="row" gap={8} align="center">
                <h3 style={{ margin: 0, fontSize: 14 }}>NHCX bundle</h3>
                <Button
                  size="sm"
                  variant="outline"
                  onClick={() => downloadFile(`nhcx-claim-${statusForm.claimId}.json`, JSON.stringify(bundle, null, 2), 'application/json')}
                >
                  Download bundle JSON
                </Button>
              </Stack>
              <pre style={{ fontSize: 12, overflow: 'auto', padding: 8, border: '1px solid var(--sq-border)', borderRadius: 8 }}>
                {JSON.stringify(bundle, null, 2)}
              </pre>
            </div>
          ) : null}
        </ContentPanel>
      </Stack>
    </div>
  );
}
