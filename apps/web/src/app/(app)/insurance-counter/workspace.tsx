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
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { InsuranceCasePanel } from '@/components/ux/insurance-case-panel';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { PatientContextBanner, PatientField, StatusBadge, type StatusVariant } from '../frontdesk/journey-ui';

const PAYER_SCHEMES = ['PMJAY', 'STATE', 'CGHS', 'ESIC', 'ECHS', 'RAILWAYS', 'DEFENCE', 'CORPORATE', 'TPA', 'INTERNATIONAL'];

interface SchemeCase {
  id: string;
  patientId: string;
  payerCode: string;
  schemePackage: string | null;
  estimatedAmountInr: number;
  status: string;
}

interface ChecklistItem {
  id: string;
  caseId: string | null;
  documentName: string;
  mandatory: boolean;
  status: string;
}

interface Preauth {
  id: string;
  caseId: string | null;
  patientId: string | null;
  referenceNo: string | null;
  requestedAmountInr: number;
  approvedAmountInr: number | null;
  status: string;
}

interface Claim {
  id: string;
  caseId: string | null;
  preauthId: string | null;
  claimNo: string | null;
  claimedInr: number;
  settledInr: number | null;
  status: string;
}

interface Denial {
  id: string;
  claimId: string | null;
  denialCode: string | null;
  reason: string | null;
  status: string;
  appealNotes: string | null;
}

interface Settlement {
  id: string;
  claimId: string | null;
  settlementRef: string | null;
  settledInr: number;
  tdsInr: number;
  status: string;
}

interface Summary {
  openCases: number;
  pendingChecklists: number;
  pendingPreauths: number;
  openClaims: number;
  openDenials: number;
  pendingSettlements: number;
}

const emptyCaseForm = { patientId: '', payerCode: 'PMJAY', schemePackage: '', estimatedAmountInr: '' };
const emptyChecklistForm = { caseId: '', documentName: '', mandatory: 'true' };
const emptyPreauthForm = { caseId: '', patientId: '', referenceNo: '', requestedAmountInr: '' };
const emptyClaimForm = { caseId: '', preauthId: '', claimNo: '', claimedInr: '' };
const emptyDenialForm = { claimId: '', denialCode: '', reason: '' };
const emptySettlementForm = { claimId: '', settlementRef: '', settledInr: '', tdsInr: '0' };

function statusTone(status: string): StatusVariant {
  const upper = status.toUpperCase();
  if (['APPROVED', 'VERIFIED', 'SETTLED', 'RESOLVED', 'CLOSED'].includes(upper)) return 'success';
  if (['REJECTED', 'UPHELD'].includes(upper)) return 'critical';
  if (['OPEN', 'PENDING', 'DRAFT', 'SUBMITTED', 'PARTIAL', 'APPEALED', 'QUERY'].includes(upper)) return 'warning';
  return 'neutral';
}

export function InsuranceCounterWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('cases');
  const [cases, setCases] = useState<SchemeCase[]>([]);
  const [checklists, setChecklists] = useState<ChecklistItem[]>([]);
  const [preauths, setPreauths] = useState<Preauth[]>([]);
  const [claims, setClaims] = useState<Claim[]>([]);
  const [denials, setDenials] = useState<Denial[]>([]);
  const [settlements, setSettlements] = useState<Settlement[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [selectedCaseId, setSelectedCaseId] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [caseForm, setCaseForm] = useState(emptyCaseForm);
  const [checklistForm, setChecklistForm] = useState(emptyChecklistForm);
  const [preauthForm, setPreauthForm] = useState(emptyPreauthForm);
  const [claimForm, setClaimForm] = useState(emptyClaimForm);
  const [denialForm, setDenialForm] = useState(emptyDenialForm);
  const [settlementForm, setSettlementForm] = useState(emptySettlementForm);

  const load = useCallback(async () => {
    try {
      const [cs, ck, pa, cl, dn, st, sum] = await Promise.all([
        apiFetch<SchemeCase[]>('/insurance-counter/cases').catch(() => [] as SchemeCase[]),
        apiFetch<ChecklistItem[]>('/insurance-counter/checklists').catch(() => [] as ChecklistItem[]),
        apiFetch<Preauth[]>('/insurance-counter/preauths').catch(() => [] as Preauth[]),
        apiFetch<Claim[]>('/insurance-counter/claims').catch(() => [] as Claim[]),
        apiFetch<Denial[]>('/insurance-counter/denials').catch(() => [] as Denial[]),
        apiFetch<Settlement[]>('/insurance-counter/settlements').catch(() => [] as Settlement[]),
        apiFetch<Summary>('/insurance-counter/summary').catch(() => null),
      ]);
      setCases(Array.isArray(cs) ? cs : []);
      setChecklists(Array.isArray(ck) ? ck : []);
      setPreauths(Array.isArray(pa) ? pa : []);
      setClaims(Array.isArray(cl) ? cl : []);
      setDenials(Array.isArray(dn) ? dn : []);
      setSettlements(Array.isArray(st) ? st : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load insurance counter workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['inscounter'], load);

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

  async function createCase() {
    const ok = await act('/insurance-counter/cases', 'case', {
      patientId: caseForm.patientId,
      payerCode: caseForm.payerCode,
      schemePackage: caseForm.schemePackage || null,
      estimatedAmountInr: Number(caseForm.estimatedAmountInr || 0),
    });
    if (ok) {
      setCaseForm(emptyCaseForm);
      setNotice('Case opened.');
    }
  }

  async function createChecklist() {
    const ok = await act('/insurance-counter/checklists', 'checklist', {
      caseId: checklistForm.caseId || null,
      documentName: checklistForm.documentName,
      mandatory: checklistForm.mandatory === 'true',
    });
    if (ok) {
      setChecklistForm(emptyChecklistForm);
      setNotice('Checklist item added.');
    }
  }

  async function createPreauth() {
    const ok = await act('/insurance-counter/preauths', 'preauth', {
      caseId: preauthForm.caseId || null,
      patientId: preauthForm.patientId || null,
      referenceNo: preauthForm.referenceNo || null,
      requestedAmountInr: Number(preauthForm.requestedAmountInr || 0),
    });
    if (ok) {
      setPreauthForm(emptyPreauthForm);
      setNotice('Preauth created.');
    }
  }

  async function createClaim() {
    const ok = await act('/insurance-counter/claims', 'claim', {
      caseId: claimForm.caseId || null,
      preauthId: claimForm.preauthId || null,
      claimNo: claimForm.claimNo || null,
      claimedInr: Number(claimForm.claimedInr || 0),
    });
    if (ok) {
      setClaimForm(emptyClaimForm);
      setNotice('Claim created.');
    }
  }

  async function createDenial() {
    const ok = await act('/insurance-counter/denials', 'denial', {
      claimId: denialForm.claimId || null,
      denialCode: denialForm.denialCode || null,
      reason: denialForm.reason || null,
    });
    if (ok) {
      setDenialForm(emptyDenialForm);
      setNotice('Denial recorded.');
    }
  }

  async function createSettlement() {
    const ok = await act('/insurance-counter/settlements', 'settlement', {
      claimId: settlementForm.claimId || null,
      settlementRef: settlementForm.settlementRef || null,
      settledInr: Number(settlementForm.settledInr || 0),
      tdsInr: Number(settlementForm.tdsInr || 0),
    });
    if (ok) {
      setSettlementForm(emptySettlementForm);
      setNotice('Settlement recorded.');
    }
  }

  const selectedCase = selectedCaseId ? cases.find((c) => c.id === selectedCaseId) ?? null : null;

  const cards = summary
    ? [
        { label: 'Open cases', value: String(summary.openCases ?? 0) },
        { label: 'Pending checklists', value: String(summary.pendingChecklists ?? 0) },
        { label: 'Pending preauths', value: String(summary.pendingPreauths ?? 0) },
        { label: 'Open claims', value: String(summary.openClaims ?? 0) },
        { label: 'Open denials', value: String(summary.openDenials ?? 0) },
        { label: 'Pending settlements', value: String(summary.pendingSettlements ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Insurance Counter Flow')}
        description="Scheme and package capture, document checklist, preauth, claim, denial and settlement reconciliation."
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
                <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{card.label}</div>
                <div style={{ fontSize: 20, fontWeight: 600 }}>{card.value}</div>
              </ContentPanel>
            ))}
          </div>
        ) : null}

        <Tabs value={tab} onValueChange={setTab}>
          <TabsList>
            <TabsTrigger value="cases">Cases</TabsTrigger>
            <TabsTrigger value="checklists">Checklists</TabsTrigger>
            <TabsTrigger value="preauths">Preauths</TabsTrigger>
            <TabsTrigger value="claims">Claims</TabsTrigger>
            <TabsTrigger value="denials">Denials</TabsTrigger>
            <TabsTrigger value="settlements">Settlements</TabsTrigger>
          </TabsList>

          <TabsContent value="cases">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Payer</TableHead>
                      <TableHead>Package</TableHead>
                      <TableHead>Estimated (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {cases.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No insurance cases opened yet — open the first case below.</TableCell>
                      </TableRow>
                    ) : null}
                    {cases.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.payerCode}</TableCell>
                        <TableCell>{row.schemePackage ?? '-'}</TableCell>
                        <TableCell>{row.estimatedAmountInr}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>
                          <div style={{ display: 'flex', gap: 6 }}>
                            <Button size="sm" variant="outline" onClick={() => setSelectedCaseId(row.id)}>
                              Case panel
                            </Button>
                            <Can anyOf="inscounter:write:case">
                              {row.status === 'OPEN' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `case-${row.id}`}
                                  onClick={() => void act(`/insurance-counter/cases/${row.id}/status`, `case-${row.id}`, { status: 'SUBMITTED' }, 'PATCH')}
                                >
                                  Submit
                                </Button>
                              ) : null}
                              {row.status === 'SUBMITTED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `case-${row.id}`}
                                  onClick={() => void act(`/insurance-counter/cases/${row.id}/status`, `case-${row.id}`, { status: 'APPROVED' }, 'PATCH')}
                                >
                                  Approve
                                </Button>
                              ) : null}
                              {row.status !== 'CLOSED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `case-${row.id}`}
                                  onClick={() => void act(`/insurance-counter/cases/${row.id}/status`, `case-${row.id}`, { status: 'CLOSED' }, 'PATCH')}
                                >
                                  Close
                                </Button>
                              ) : null}
                            </Can>
                          </div>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              {selectedCase ? (
                <InsuranceCasePanel
                  apiFetch={apiFetch}
                  caseId={selectedCase.id}
                  patientId={selectedCase.patientId}
                  payerCode={selectedCase.payerCode}
                  schemePackage={selectedCase.schemePackage}
                  checklist={checklists.filter((i) => i.caseId === selectedCase.id)}
                  preauths={preauths.filter((p) => p.caseId === selectedCase.id)}
                  claims={claims.filter((c) => c.caseId === selectedCase.id)}
                  denials={denials.filter((d) => claims.some((c) => c.id === d.claimId && c.caseId === selectedCase.id))}
                  onChanged={load}
                />
              ) : null}

              <Can anyOf="inscounter:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Open case</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <PatientField
                      apiFetch={apiFetch}
                      label="Case patient"
                      value={caseForm.patientId}
                      onChange={(patientId) => setCaseForm((f) => ({ ...f, patientId }))}
                    />
                    <Select label="Payer scheme" value={caseForm.payerCode} onChange={(e) => setCaseForm({ ...caseForm, payerCode: e.target.value })}>
                      {PAYER_SCHEMES.map((scheme) => (
                        <option key={scheme} value={scheme}>
                          {scheme}
                        </option>
                      ))}
                    </Select>
                    <Input label="Scheme package" value={caseForm.schemePackage} onChange={(e) => setCaseForm({ ...caseForm, schemePackage: e.target.value })} />
                    <Input label="Estimated amount INR" value={caseForm.estimatedAmountInr} onChange={(e) => setCaseForm({ ...caseForm, estimatedAmountInr: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'case' || !caseForm.patientId.trim() || !caseForm.payerCode.trim()} onClick={() => void createCase()}>
                      Create case
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="checklists">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Document</TableHead>
                      <TableHead>Case</TableHead>
                      <TableHead>Mandatory</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {checklists.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No checklist items yet — add the first document below.</TableCell>
                      </TableRow>
                    ) : null}
                    {checklists.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.documentName}</TableCell>
                        <TableCell>{row.caseId ? row.caseId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.mandatory ? 'Yes' : 'No'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>
                          <Can anyOf="inscounter:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'VERIFIED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `check-${row.id}`}
                                  onClick={() => void act(`/insurance-counter/checklists/${row.id}/status`, `check-${row.id}`, { status: 'VERIFIED' }, 'PATCH')}
                                >
                                  Verify
                                </Button>
                              ) : null}
                              {row.status !== 'REJECTED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `check-${row.id}`}
                                  onClick={() => void act(`/insurance-counter/checklists/${row.id}/status`, `check-${row.id}`, { status: 'REJECTED' }, 'PATCH')}
                                >
                                  Reject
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

              <Can anyOf="inscounter:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add checklist item</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Checklist case ID" value={checklistForm.caseId} onChange={(e) => setChecklistForm({ ...checklistForm, caseId: e.target.value })} />
                    <Input label="Document name" value={checklistForm.documentName} onChange={(e) => setChecklistForm({ ...checklistForm, documentName: e.target.value })} />
                    <Select label="Mandatory" value={checklistForm.mandatory} onChange={(e) => setChecklistForm({ ...checklistForm, mandatory: e.target.value })}>
                      <option value="true">Yes</option>
                      <option value="false">No</option>
                    </Select>
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'checklist' || !checklistForm.documentName.trim()} onClick={() => void createChecklist()}>
                      Add checklist item
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="preauths">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Reference</TableHead>
                      <TableHead>Case</TableHead>
                      <TableHead>Requested (INR)</TableHead>
                      <TableHead>Approved (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {preauths.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No preauth requests yet — create the first preauth below.</TableCell>
                      </TableRow>
                    ) : null}
                    {preauths.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.referenceNo ?? row.id.slice(0, 8)}</TableCell>
                        <TableCell>{row.caseId ? row.caseId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.requestedAmountInr}</TableCell>
                        <TableCell>{row.approvedAmountInr ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>
                          <Can anyOf="inscounter:manage:approval">
                            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                              {row.status === 'DRAFT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `preauth-${row.id}`}
                                  onClick={() => void act(`/insurance-counter/preauths/${row.id}/status`, `preauth-${row.id}`, { status: 'SUBMITTED' }, 'PATCH')}
                                >
                                  Submit
                                </Button>
                              ) : null}
                              {row.status === 'SUBMITTED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `preauth-${row.id}`}
                                    onClick={() =>
                                      void act(`/insurance-counter/preauths/${row.id}/status`, `preauth-${row.id}`, { status: 'APPROVED', approvedAmountInr: row.requestedAmountInr }, 'PATCH')
                                    }
                                  >
                                    Approve
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `preauth-${row.id}`}
                                    onClick={() => void act(`/insurance-counter/preauths/${row.id}/status`, `preauth-${row.id}`, { status: 'PARTIAL' }, 'PATCH')}
                                  >
                                    Partial
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `preauth-${row.id}`}
                                    onClick={() => void act(`/insurance-counter/preauths/${row.id}/status`, `preauth-${row.id}`, { status: 'REJECTED' }, 'PATCH')}
                                  >
                                    Reject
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

              <Can anyOf="inscounter:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New preauth</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Preauth case ID" value={preauthForm.caseId} onChange={(e) => setPreauthForm({ ...preauthForm, caseId: e.target.value })} />
                    <PatientField
                      apiFetch={apiFetch}
                      label="Preauth patient"
                      value={preauthForm.patientId}
                      onChange={(patientId) => setPreauthForm((f) => ({ ...f, patientId }))}
                    />
                    <Input label="Preauth reference" value={preauthForm.referenceNo} onChange={(e) => setPreauthForm({ ...preauthForm, referenceNo: e.target.value })} />
                    <Input label="Requested amount INR" value={preauthForm.requestedAmountInr} onChange={(e) => setPreauthForm({ ...preauthForm, requestedAmountInr: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'preauth' || !preauthForm.requestedAmountInr} onClick={() => void createPreauth()}>
                      Create preauth
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="claims">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Claim no</TableHead>
                      <TableHead>Case</TableHead>
                      <TableHead>Claimed (INR)</TableHead>
                      <TableHead>Settled (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {claims.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No claims submitted yet — create the first claim below.</TableCell>
                      </TableRow>
                    ) : null}
                    {claims.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.claimNo ?? row.id.slice(0, 8)}</TableCell>
                        <TableCell>{row.caseId ? row.caseId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.claimedInr}</TableCell>
                        <TableCell>{row.settledInr ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>
                          <Can anyOf="inscounter:manage:approval">
                            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                              {row.status === 'DRAFT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `claim-${row.id}`}
                                  onClick={() => void act(`/insurance-counter/claims/${row.id}/status`, `claim-${row.id}`, { status: 'SUBMITTED' }, 'PATCH')}
                                >
                                  Submit
                                </Button>
                              ) : null}
                              {row.status === 'SUBMITTED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `claim-${row.id}`}
                                    onClick={() => void act(`/insurance-counter/claims/${row.id}/status`, `claim-${row.id}`, { status: 'QUERY' }, 'PATCH')}
                                  >
                                    Query
                                  </Button>
                                  <Button
                                    size="sm"
                                    disabled={busy === `claim-${row.id}`}
                                    onClick={() => void act(`/insurance-counter/claims/${row.id}/status`, `claim-${row.id}`, { status: 'APPROVED' }, 'PATCH')}
                                  >
                                    Approve
                                  </Button>
                                </>
                              ) : null}
                              {['SUBMITTED', 'QUERY', 'APPROVED'].includes(row.status) ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `claim-${row.id}`}
                                    onClick={() =>
                                      void act(`/insurance-counter/claims/${row.id}/status`, `claim-${row.id}`, { status: 'SETTLED', settledInr: row.claimedInr }, 'PATCH')
                                    }
                                  >
                                    Settle
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `claim-${row.id}`}
                                    onClick={() => void act(`/insurance-counter/claims/${row.id}/status`, `claim-${row.id}`, { status: 'REJECTED' }, 'PATCH')}
                                  >
                                    Reject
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

              <Can anyOf="inscounter:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New claim</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Claim case ID" value={claimForm.caseId} onChange={(e) => setClaimForm({ ...claimForm, caseId: e.target.value })} />
                    <Input label="Claim preauth ID" value={claimForm.preauthId} onChange={(e) => setClaimForm({ ...claimForm, preauthId: e.target.value })} />
                    <Input label="Claim number" value={claimForm.claimNo} onChange={(e) => setClaimForm({ ...claimForm, claimNo: e.target.value })} />
                    <Input label="Claimed amount INR" value={claimForm.claimedInr} onChange={(e) => setClaimForm({ ...claimForm, claimedInr: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'claim' || !claimForm.claimedInr} onClick={() => void createClaim()}>
                      Create claim
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="denials">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Claim</TableHead>
                      <TableHead>Denial code</TableHead>
                      <TableHead>Reason</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {denials.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No denials recorded yet — record the first denial below.</TableCell>
                      </TableRow>
                    ) : null}
                    {denials.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.claimId ? row.claimId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.denialCode ?? '-'}</TableCell>
                        <TableCell>{row.reason ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>
                          <Can anyOf="inscounter:manage:approval">
                            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                              {row.status === 'OPEN' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `denial-${row.id}`}
                                  onClick={() => void act(`/insurance-counter/denials/${row.id}/status`, `denial-${row.id}`, { status: 'APPEALED' }, 'PATCH')}
                                >
                                  Appeal
                                </Button>
                              ) : null}
                              {['OPEN', 'APPEALED'].includes(row.status) ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `denial-${row.id}`}
                                    onClick={() => void act(`/insurance-counter/denials/${row.id}/status`, `denial-${row.id}`, { status: 'RESOLVED' }, 'PATCH')}
                                  >
                                    Resolve
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `denial-${row.id}`}
                                    onClick={() => void act(`/insurance-counter/denials/${row.id}/status`, `denial-${row.id}`, { status: 'UPHELD' }, 'PATCH')}
                                  >
                                    Uphold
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

              <Can anyOf="inscounter:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record denial</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Denial claim ID" value={denialForm.claimId} onChange={(e) => setDenialForm({ ...denialForm, claimId: e.target.value })} />
                    <Input label="Denial code" value={denialForm.denialCode} onChange={(e) => setDenialForm({ ...denialForm, denialCode: e.target.value })} />
                    <Input label="Denial reason" value={denialForm.reason} onChange={(e) => setDenialForm({ ...denialForm, reason: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'denial' || !denialForm.denialCode.trim()} onClick={() => void createDenial()}>
                      Create denial
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="settlements">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Reference</TableHead>
                      <TableHead>Claim</TableHead>
                      <TableHead>Settled (INR)</TableHead>
                      <TableHead>TDS (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {settlements.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No settlements recorded yet — record the first settlement below.</TableCell>
                      </TableRow>
                    ) : null}
                    {settlements.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.settlementRef ?? row.id.slice(0, 8)}</TableCell>
                        <TableCell>{row.claimId ? row.claimId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.settledInr}</TableCell>
                        <TableCell>{row.tdsInr}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>
                          <Can anyOf="inscounter:manage:approval">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `settlement-${row.id}`}
                                  onClick={() => void act(`/insurance-counter/settlements/${row.id}/status`, `settlement-${row.id}`, { status: 'PARTIAL' }, 'PATCH')}
                                >
                                  Partial
                                </Button>
                              ) : null}
                              {row.status !== 'SETTLED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `settlement-${row.id}`}
                                  onClick={() => void act(`/insurance-counter/settlements/${row.id}/status`, `settlement-${row.id}`, { status: 'SETTLED' }, 'PATCH')}
                                >
                                  Mark settled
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

              <Can anyOf="inscounter:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record settlement</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Settlement claim ID" value={settlementForm.claimId} onChange={(e) => setSettlementForm({ ...settlementForm, claimId: e.target.value })} />
                    <Input label="Settlement reference" value={settlementForm.settlementRef} onChange={(e) => setSettlementForm({ ...settlementForm, settlementRef: e.target.value })} />
                    <Input label="Settlement amount INR" value={settlementForm.settledInr} onChange={(e) => setSettlementForm({ ...settlementForm, settledInr: e.target.value })} />
                    <Input label="TDS amount INR" value={settlementForm.tdsInr} onChange={(e) => setSettlementForm({ ...settlementForm, tdsInr: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'settlement' || !settlementForm.settledInr} onClick={() => void createSettlement()}>
                      Create settlement
                    </Button>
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
