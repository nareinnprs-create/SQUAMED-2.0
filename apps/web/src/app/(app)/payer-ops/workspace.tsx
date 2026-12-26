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
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const PAYER_TYPES = ['PMJAY', 'STATE', 'CGHS', 'ESIC', 'ECHS', 'RAILWAYS', 'DEFENCE', 'CORPORATE', 'TPA', 'INTERNATIONAL'];

interface Scheme {
  id: string;
  payerCode: string;
  payerName: string;
  payerType: string;
  empanelmentNo: string | null;
  active: boolean;
}

interface SchemePackage {
  id: string;
  payerSchemeId: string | null;
  packageCode: string;
  packageName: string;
  ceilingAmountInr: number | null;
  packageRateInr: number | null;
  preauthRequired: boolean;
  active: boolean;
}

interface Preauth {
  id: string;
  patientId: string;
  payerSchemeId: string | null;
  packageId: string | null;
  diagnosis: string | null;
  estimatedCostInr: number;
  status: string;
  referenceNo: string | null;
  submittedAt: string | null;
  approvedAmountInr: number | null;
}

interface Claim {
  id: string;
  patientId: string;
  payerSchemeId: string | null;
  preauthId: string | null;
  claimNo: string | null;
  claimedAmountInr: number;
  status: string;
  submittedAt: string | null;
  settledAmountInr: number | null;
}

interface Denial {
  id: string;
  claimId: string | null;
  denialCode: string;
  denialReason: string | null;
  deniedAmountInr: number;
  status: string;
  appealNotes: string | null;
  resolvedAt: string | null;
}

interface Settlement {
  id: string;
  claimId: string | null;
  settlementRef: string | null;
  settledAmountInr: number;
  tdsInr: number;
  status: string;
  settledAt: string | null;
}

interface PriceEstimate {
  id: string;
  patientId: string | null;
  packageId: string | null;
  estimateAmountInr: number;
  validUntil: string | null;
  status: string;
  notes: string | null;
}

interface Summary {
  activeSchemes: number;
  activePackages: number;
  submittedPreauths: number;
  openClaims: number;
  openDenials: number;
  pendingSettlements: number;
  issuedEstimates: number;
}

const emptySchemeForm = { payerCode: '', payerName: '', payerType: 'PMJAY', empanelmentNo: '' };
const emptyPackageForm = {
  payerSchemeId: '',
  packageCode: '',
  packageName: '',
  ceilingAmountInr: '',
  packageRateInr: '',
  preauthRequired: true,
};
const emptyPreauthForm = { patientId: '', payerSchemeId: '', packageId: '', diagnosis: '', estimatedCostInr: '' };
const emptyClaimForm = { patientId: '', payerSchemeId: '', preauthId: '', claimNo: '', claimedAmountInr: '' };
const emptyDenialForm = { claimId: '', denialCode: '', denialReason: '', deniedAmountInr: '' };
const emptySettlementForm = { claimId: '', settlementRef: '', settledAmountInr: '', tdsInr: '' };
const emptyEstimateForm = { patientId: '', packageId: '', estimateAmountInr: '', validUntil: '', notes: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['APPROVED', 'SETTLED', 'RESOLVED', 'ACCEPTED', 'ACTIVE'].includes(upper)) return 'success';
  if (['REJECTED', 'UPHELD', 'EXPIRED'].includes(upper)) return 'critical';
  if (['DRAFT', 'SUBMITTED', 'OPEN', 'PENDING', 'ISSUED'].includes(upper)) return 'warning';
  if (['PARTIAL', 'QUERY', 'APPEALED'].includes(upper)) return 'information';
  return 'neutral';
}

export function PayerOpsWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('schemes');
  const [schemes, setSchemes] = useState<Scheme[]>([]);
  const [packages, setPackages] = useState<SchemePackage[]>([]);
  const [preauths, setPreauths] = useState<Preauth[]>([]);
  const [claims, setClaims] = useState<Claim[]>([]);
  const [denials, setDenials] = useState<Denial[]>([]);
  const [settlements, setSettlements] = useState<Settlement[]>([]);
  const [estimates, setEstimates] = useState<PriceEstimate[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [schemeForm, setSchemeForm] = useState(emptySchemeForm);
  const [packageForm, setPackageForm] = useState(emptyPackageForm);
  const [preauthForm, setPreauthForm] = useState(emptyPreauthForm);
  const [claimForm, setClaimForm] = useState(emptyClaimForm);
  const [denialForm, setDenialForm] = useState(emptyDenialForm);
  const [settlementForm, setSettlementForm] = useState(emptySettlementForm);
  const [estimateForm, setEstimateForm] = useState(emptyEstimateForm);

  const load = useCallback(async () => {
    try {
      const [sc, pk, pa, cl, dn, st, pe, sum] = await Promise.all([
        apiFetch<Scheme[]>('/payer-ops/schemes').catch(() => [] as Scheme[]),
        apiFetch<SchemePackage[]>('/payer-ops/packages').catch(() => [] as SchemePackage[]),
        apiFetch<Preauth[]>('/payer-ops/preauths').catch(() => [] as Preauth[]),
        apiFetch<Claim[]>('/payer-ops/claims').catch(() => [] as Claim[]),
        apiFetch<Denial[]>('/payer-ops/denials').catch(() => [] as Denial[]),
        apiFetch<Settlement[]>('/payer-ops/settlements').catch(() => [] as Settlement[]),
        apiFetch<PriceEstimate[]>('/payer-ops/price-estimates').catch(() => [] as PriceEstimate[]),
        apiFetch<Summary>('/payer-ops/summary').catch(() => null),
      ]);
      setSchemes(Array.isArray(sc) ? sc : []);
      setPackages(Array.isArray(pk) ? pk : []);
      setPreauths(Array.isArray(pa) ? pa : []);
      setClaims(Array.isArray(cl) ? cl : []);
      setDenials(Array.isArray(dn) ? dn : []);
      setSettlements(Array.isArray(st) ? st : []);
      setEstimates(Array.isArray(pe) ? pe : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load payer operations workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['payerops'], load);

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

  async function createScheme() {
    const ok = await act('/payer-ops/schemes', 'scheme', {
      payerCode: schemeForm.payerCode,
      payerName: schemeForm.payerName,
      payerType: schemeForm.payerType,
      empanelmentNo: schemeForm.empanelmentNo || null,
    });
    if (ok) {
      setSchemeForm(emptySchemeForm);
      setNotice('Payer scheme created.');
    }
  }

  async function createPackage() {
    const ok = await act('/payer-ops/packages', 'package', {
      payerSchemeId: packageForm.payerSchemeId || null,
      packageCode: packageForm.packageCode,
      packageName: packageForm.packageName,
      ceilingAmountInr: packageForm.ceilingAmountInr ? Number(packageForm.ceilingAmountInr) : null,
      packageRateInr: packageForm.packageRateInr ? Number(packageForm.packageRateInr) : null,
      preauthRequired: packageForm.preauthRequired,
    });
    if (ok) {
      setPackageForm(emptyPackageForm);
      setNotice('Scheme package created.');
    }
  }

  async function createPreauth() {
    const ok = await act('/payer-ops/preauths', 'preauth', {
      patientId: preauthForm.patientId,
      payerSchemeId: preauthForm.payerSchemeId || null,
      packageId: preauthForm.packageId || null,
      diagnosis: preauthForm.diagnosis || null,
      estimatedCostInr: Number(preauthForm.estimatedCostInr),
    });
    if (ok) {
      setPreauthForm(emptyPreauthForm);
      setNotice('Preauth request created.');
    }
  }

  async function createClaim() {
    const ok = await act('/payer-ops/claims', 'claim', {
      patientId: claimForm.patientId,
      payerSchemeId: claimForm.payerSchemeId || null,
      preauthId: claimForm.preauthId || null,
      claimNo: claimForm.claimNo || null,
      claimedAmountInr: Number(claimForm.claimedAmountInr),
    });
    if (ok) {
      setClaimForm(emptyClaimForm);
      setNotice('Claim created.');
    }
  }

  async function createDenial() {
    const ok = await act('/payer-ops/denials', 'denial', {
      claimId: denialForm.claimId || null,
      denialCode: denialForm.denialCode,
      denialReason: denialForm.denialReason || null,
      deniedAmountInr: Number(denialForm.deniedAmountInr),
    });
    if (ok) {
      setDenialForm(emptyDenialForm);
      setNotice('Denial recorded.');
    }
  }

  async function createSettlement() {
    const ok = await act('/payer-ops/settlements', 'settlement', {
      claimId: settlementForm.claimId || null,
      settlementRef: settlementForm.settlementRef || null,
      settledAmountInr: Number(settlementForm.settledAmountInr),
      tdsInr: settlementForm.tdsInr ? Number(settlementForm.tdsInr) : 0,
    });
    if (ok) {
      setSettlementForm(emptySettlementForm);
      setNotice('Settlement recorded.');
    }
  }

  async function createEstimate() {
    const ok = await act('/payer-ops/price-estimates', 'estimate', {
      patientId: estimateForm.patientId || null,
      packageId: estimateForm.packageId || null,
      estimateAmountInr: Number(estimateForm.estimateAmountInr),
      validUntil: estimateForm.validUntil || null,
      notes: estimateForm.notes || null,
    });
    if (ok) {
      setEstimateForm(emptyEstimateForm);
      setNotice('Price estimate issued.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active schemes', value: String(summary.activeSchemes ?? 0) },
        { label: 'Active packages', value: String(summary.activePackages ?? 0) },
        { label: 'Submitted preauths', value: String(summary.submittedPreauths ?? 0) },
        { label: 'Open claims', value: String(summary.openClaims ?? 0) },
        { label: 'Open denials', value: String(summary.openDenials ?? 0) },
        { label: 'Pending settlements', value: String(summary.pendingSettlements ?? 0) },
        { label: 'Issued estimates', value: String(summary.issuedEstimates ?? 0) },
      ]
    : [];

  const grid = { display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 } as const;

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Payer, Scheme & Price Operations')}
        description="Indian payer schemes, scheme packages, preauth, claims, denials, settlements and price estimates."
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
            <TabsTrigger value="schemes">Schemes</TabsTrigger>
            <TabsTrigger value="packages">Packages</TabsTrigger>
            <TabsTrigger value="preauth">Preauth</TabsTrigger>
            <TabsTrigger value="claims">Claims</TabsTrigger>
            <TabsTrigger value="denials">Denials</TabsTrigger>
            <TabsTrigger value="settlements">Settlements</TabsTrigger>
            <TabsTrigger value="estimates">Price estimates</TabsTrigger>
          </TabsList>

          <TabsContent value="schemes">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Payer</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Empanelment no</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {schemes.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No payer schemes configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {schemes.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.payerCode}</TableCell>
                        <TableCell>{row.payerName}</TableCell>
                        <TableCell>{row.payerType}</TableCell>
                        <TableCell>{row.empanelmentNo ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={row.active ? 'success' : 'neutral'}>{row.active ? 'ACTIVE' : 'INACTIVE'}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="payerops:manage:scheme">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `scheme-${row.id}`}
                              onClick={() =>
                                void act(`/payer-ops/schemes/${row.id}/status`, `scheme-${row.id}`, { active: !row.active }, 'PATCH')
                              }
                            >
                              {row.active ? 'Deactivate' : 'Activate'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="payerops:manage:scheme">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New payer scheme</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={grid}>
                      <Input label="Payer code" value={schemeForm.payerCode} onChange={(e) => setSchemeForm({ ...schemeForm, payerCode: e.target.value })} />
                      <Input label="Payer name" value={schemeForm.payerName} onChange={(e) => setSchemeForm({ ...schemeForm, payerName: e.target.value })} />
                      <Select label="Payer type" value={schemeForm.payerType} onChange={(e) => setSchemeForm({ ...schemeForm, payerType: e.target.value })}>
                        {PAYER_TYPES.map((p) => (
                          <option key={p} value={p}>
                            {p}
                          </option>
                        ))}
                      </Select>
                      <Input label="Empanelment no" value={schemeForm.empanelmentNo} onChange={(e) => setSchemeForm({ ...schemeForm, empanelmentNo: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'scheme' || !schemeForm.payerCode.trim() || !schemeForm.payerName.trim()}
                        onClick={() => void createScheme()}
                      >
                        Create payer scheme
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="packages">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Package</TableHead>
                      <TableHead>Ceiling (INR)</TableHead>
                      <TableHead>Rate (INR)</TableHead>
                      <TableHead>Preauth</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {packages.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No scheme packages configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {packages.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.packageCode}</TableCell>
                        <TableCell>{row.packageName}</TableCell>
                        <TableCell>{row.ceilingAmountInr ?? '-'}</TableCell>
                        <TableCell>{row.packageRateInr ?? '-'}</TableCell>
                        <TableCell>{row.preauthRequired ? 'Required' : 'Not required'}</TableCell>
                        <TableCell>
                          <Badge variant={row.active ? 'success' : 'neutral'}>{row.active ? 'ACTIVE' : 'INACTIVE'}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="payerops:manage:scheme">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `package-${row.id}`}
                              onClick={() =>
                                void act(`/payer-ops/packages/${row.id}/status`, `package-${row.id}`, { active: !row.active }, 'PATCH')
                              }
                            >
                              {row.active ? 'Deactivate' : 'Activate'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="payerops:manage:scheme">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New scheme package</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={grid}>
                      <Input label="Package payer scheme ID" value={packageForm.payerSchemeId} onChange={(e) => setPackageForm({ ...packageForm, payerSchemeId: e.target.value })} />
                      <Input label="Package code" value={packageForm.packageCode} onChange={(e) => setPackageForm({ ...packageForm, packageCode: e.target.value })} />
                      <Input label="Package name" value={packageForm.packageName} onChange={(e) => setPackageForm({ ...packageForm, packageName: e.target.value })} />
                      <Input label="Ceiling amount (INR)" value={packageForm.ceilingAmountInr} onChange={(e) => setPackageForm({ ...packageForm, ceilingAmountInr: e.target.value })} />
                      <Input label="Package rate (INR)" value={packageForm.packageRateInr} onChange={(e) => setPackageForm({ ...packageForm, packageRateInr: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'package' || !packageForm.packageCode.trim() || !packageForm.packageName.trim()}
                        onClick={() => void createPackage()}
                      >
                        Create package
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="preauth">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Diagnosis</TableHead>
                      <TableHead>Estimated (INR)</TableHead>
                      <TableHead>Reference</TableHead>
                      <TableHead>Approved (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {preauths.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No preauth requests.</TableCell>
                      </TableRow>
                    ) : null}
                    {preauths.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.diagnosis ?? '-'}</TableCell>
                        <TableCell>{row.estimatedCostInr}</TableCell>
                        <TableCell>{row.referenceNo ?? '-'}</TableCell>
                        <TableCell>{row.approvedAmountInr ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="payerops:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `preauth-${row.id}`}
                                  onClick={() => void act(`/payer-ops/preauths/${row.id}/status`, `preauth-${row.id}`, { status: 'SUBMITTED' }, 'PATCH')}
                                >
                                  Submit
                                </Button>
                              ) : null}
                              {row.status === 'SUBMITTED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `preauth-${row.id}`}
                                    onClick={() => void act(`/payer-ops/preauths/${row.id}/status`, `preauth-${row.id}`, { status: 'APPROVED' }, 'PATCH')}
                                  >
                                    Approve
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `preauth-${row.id}`}
                                    onClick={() => void act(`/payer-ops/preauths/${row.id}/status`, `preauth-${row.id}`, { status: 'REJECTED' }, 'PATCH')}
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

              <Can anyOf="payerops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New preauth request</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={grid}>
                      <Input label="Preauth patient ID" value={preauthForm.patientId} onChange={(e) => setPreauthForm({ ...preauthForm, patientId: e.target.value })} />
                      <Input label="Preauth payer scheme ID" value={preauthForm.payerSchemeId} onChange={(e) => setPreauthForm({ ...preauthForm, payerSchemeId: e.target.value })} />
                      <Input label="Preauth package ID" value={preauthForm.packageId} onChange={(e) => setPreauthForm({ ...preauthForm, packageId: e.target.value })} />
                      <Input label="Preauth diagnosis" value={preauthForm.diagnosis} onChange={(e) => setPreauthForm({ ...preauthForm, diagnosis: e.target.value })} />
                      <Input label="Estimated cost (INR)" value={preauthForm.estimatedCostInr} onChange={(e) => setPreauthForm({ ...preauthForm, estimatedCostInr: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'preauth' || !preauthForm.patientId.trim() || !preauthForm.estimatedCostInr.trim()}
                        onClick={() => void createPreauth()}
                      >
                        Create preauth request
                      </Button>
                    </div>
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
                      <TableHead>Patient</TableHead>
                      <TableHead>Claimed (INR)</TableHead>
                      <TableHead>Settled (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {claims.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No claims submitted.</TableCell>
                      </TableRow>
                    ) : null}
                    {claims.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.claimNo ?? '-'}</TableCell>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.claimedAmountInr}</TableCell>
                        <TableCell>{row.settledAmountInr ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="payerops:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `claim-${row.id}`}
                                  onClick={() => void act(`/payer-ops/claims/${row.id}/status`, `claim-${row.id}`, { status: 'SUBMITTED' }, 'PATCH')}
                                >
                                  Submit
                                </Button>
                              ) : null}
                              {['SUBMITTED', 'QUERY', 'APPROVED', 'PARTIAL'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `claim-${row.id}`}
                                  onClick={() => void act(`/payer-ops/claims/${row.id}/status`, `claim-${row.id}`, { status: 'SETTLED' }, 'PATCH')}
                                >
                                  Mark settled
                                </Button>
                              ) : null}
                              {['SUBMITTED', 'QUERY'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `claim-${row.id}`}
                                  onClick={() => void act(`/payer-ops/claims/${row.id}/status`, `claim-${row.id}`, { status: 'REJECTED' }, 'PATCH')}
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

              <Can anyOf="payerops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New claim</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={grid}>
                      <Input label="Claim patient ID" value={claimForm.patientId} onChange={(e) => setClaimForm({ ...claimForm, patientId: e.target.value })} />
                      <Input label="Claim payer scheme ID" value={claimForm.payerSchemeId} onChange={(e) => setClaimForm({ ...claimForm, payerSchemeId: e.target.value })} />
                      <Input label="Claim preauth ID" value={claimForm.preauthId} onChange={(e) => setClaimForm({ ...claimForm, preauthId: e.target.value })} />
                      <Input label="Claim number" value={claimForm.claimNo} onChange={(e) => setClaimForm({ ...claimForm, claimNo: e.target.value })} />
                      <Input label="Claimed amount (INR)" value={claimForm.claimedAmountInr} onChange={(e) => setClaimForm({ ...claimForm, claimedAmountInr: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'claim' || !claimForm.patientId.trim() || !claimForm.claimedAmountInr.trim()}
                        onClick={() => void createClaim()}
                      >
                        Create claim
                      </Button>
                    </div>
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
                      <TableHead>Denial code</TableHead>
                      <TableHead>Reason</TableHead>
                      <TableHead>Denied (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {denials.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No denials recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {denials.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.denialCode}</TableCell>
                        <TableCell>{row.denialReason ?? '-'}</TableCell>
                        <TableCell>{row.deniedAmountInr}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="payerops:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {['OPEN', 'APPEALED'].includes(row.status) ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `denial-${row.id}`}
                                    onClick={() => void act(`/payer-ops/denials/${row.id}/status`, `denial-${row.id}`, { status: 'RESOLVED' }, 'PATCH')}
                                  >
                                    Resolve
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `denial-${row.id}`}
                                    onClick={() => void act(`/payer-ops/denials/${row.id}/status`, `denial-${row.id}`, { status: 'UPHELD' }, 'PATCH')}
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

              <Can anyOf="payerops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record denial</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={grid}>
                      <Input label="Denial claim ID" value={denialForm.claimId} onChange={(e) => setDenialForm({ ...denialForm, claimId: e.target.value })} />
                      <Input label="Denial code" value={denialForm.denialCode} onChange={(e) => setDenialForm({ ...denialForm, denialCode: e.target.value })} />
                      <Input label="Denial reason" value={denialForm.denialReason} onChange={(e) => setDenialForm({ ...denialForm, denialReason: e.target.value })} />
                      <Input label="Denied amount (INR)" value={denialForm.deniedAmountInr} onChange={(e) => setDenialForm({ ...denialForm, deniedAmountInr: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'denial' || !denialForm.denialCode.trim() || !denialForm.deniedAmountInr.trim()}
                        onClick={() => void createDenial()}
                      >
                        Record denial
                      </Button>
                    </div>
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
                      <TableHead>Settlement ref</TableHead>
                      <TableHead>Settled (INR)</TableHead>
                      <TableHead>TDS (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Settled at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {settlements.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No settlements recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {settlements.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.settlementRef ?? '-'}</TableCell>
                        <TableCell>{row.settledAmountInr}</TableCell>
                        <TableCell>{row.tdsInr}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.settledAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="payerops:write:case">
                            {row.status !== 'SETTLED' ? (
                              <Button
                                size="sm"
                                disabled={busy === `settlement-${row.id}`}
                                onClick={() => void act(`/payer-ops/settlements/${row.id}/status`, `settlement-${row.id}`, { status: 'SETTLED' }, 'PATCH')}
                              >
                                Mark settled
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="payerops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New settlement</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={grid}>
                      <Input label="Settlement claim ID" value={settlementForm.claimId} onChange={(e) => setSettlementForm({ ...settlementForm, claimId: e.target.value })} />
                      <Input label="Settlement reference" value={settlementForm.settlementRef} onChange={(e) => setSettlementForm({ ...settlementForm, settlementRef: e.target.value })} />
                      <Input label="Settled amount (INR)" value={settlementForm.settledAmountInr} onChange={(e) => setSettlementForm({ ...settlementForm, settledAmountInr: e.target.value })} />
                      <Input label="TDS (INR)" value={settlementForm.tdsInr} onChange={(e) => setSettlementForm({ ...settlementForm, tdsInr: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'settlement' || !settlementForm.settledAmountInr.trim()}
                        onClick={() => void createSettlement()}
                      >
                        Create settlement
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="estimates">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Estimate (INR)</TableHead>
                      <TableHead>Valid until</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {estimates.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No price estimates issued.</TableCell>
                      </TableRow>
                    ) : null}
                    {estimates.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.estimateAmountInr}</TableCell>
                        <TableCell>{row.validUntil ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="payerops:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'ISSUED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `estimate-${row.id}`}
                                    onClick={() => void act(`/payer-ops/price-estimates/${row.id}/status`, `estimate-${row.id}`, { status: 'ACCEPTED' }, 'PATCH')}
                                  >
                                    Mark accepted
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `estimate-${row.id}`}
                                    onClick={() => void act(`/payer-ops/price-estimates/${row.id}/status`, `estimate-${row.id}`, { status: 'EXPIRED' }, 'PATCH')}
                                  >
                                    Mark expired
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

              <Can anyOf="payerops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New price estimate</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={grid}>
                      <Input label="Estimate patient ID" value={estimateForm.patientId} onChange={(e) => setEstimateForm({ ...estimateForm, patientId: e.target.value })} />
                      <Input label="Estimate package ID" value={estimateForm.packageId} onChange={(e) => setEstimateForm({ ...estimateForm, packageId: e.target.value })} />
                      <Input label="Estimate amount (INR)" value={estimateForm.estimateAmountInr} onChange={(e) => setEstimateForm({ ...estimateForm, estimateAmountInr: e.target.value })} />
                      <Input label="Valid until" type="date" value={estimateForm.validUntil} onChange={(e) => setEstimateForm({ ...estimateForm, validUntil: e.target.value })} />
                      <Input label="Estimate notes" value={estimateForm.notes} onChange={(e) => setEstimateForm({ ...estimateForm, notes: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'estimate' || !estimateForm.estimateAmountInr.trim()}
                        onClick={() => void createEstimate()}
                      >
                        Issue price estimate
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
