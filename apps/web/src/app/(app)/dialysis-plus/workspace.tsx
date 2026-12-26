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

const WATER_TEST_TYPES = ['TOC', 'BACTERIAL', 'ENDOTOXIN', 'CHLORINE'];
const ISOLATION_TYPES = ['HBSAG', 'HCV', 'HIV', 'NONE'];
const ACCESS_TYPES = ['AV_FISTULA', 'AV_GRAFT', 'CVC', 'PD_CATHETER'];
const PD_EXCHANGE_TYPES = ['CAPD', 'APD'];

interface PmndpClaim {
  id: string;
  patientId: string;
  sessionDate: string;
  packageCode: string | null;
  amountInr: number;
  status: string;
  submittedAt: string | null;
  settledAt: string | null;
}

interface DialyzerReuse {
  id: string;
  patientId: string | null;
  dialyzerCode: string;
  reuseNo: number;
  status: string;
  lastUsedAt: string | null;
}

interface WaterQuality {
  id: string;
  location: string;
  testType: string;
  result: string | null;
  status: string;
  testedAt: string | null;
}

interface HepatitisIsolation {
  id: string;
  patientId: string;
  machineCode: string;
  isolationType: string;
  status: string;
}

interface VascularAccess {
  id: string;
  patientId: string;
  accessType: string;
  site: string | null;
  status: string;
}

interface AnemiaProtocol {
  id: string;
  patientId: string;
  hemoglobinGdl: number;
  esaDose: string | null;
  ironStatus: string | null;
  status: string;
}

interface PeritonealDialysis {
  id: string;
  patientId: string;
  exchangeType: string;
  cyclesPerDay: number;
  status: string;
}

interface HomeVisit {
  id: string;
  patientId: string;
  visitDate: string;
  status: string;
  notes: string | null;
}

interface Summary {
  pmndpDraft: number;
  pmndpSubmitted: number;
  pmndpSettled: number;
  reuseInUse: number;
  waterFail: number;
  isolationActive: number;
  accessFunctional: number;
  anemiaPlanned: number;
  pdActive: number;
  homeVisitsPlanned: number;
}

const emptyPmndpForm = { patientId: '', sessionDate: '', packageCode: '', amountInr: '' };
const emptyReuseForm = { patientId: '', dialyzerCode: '', reuseNo: '1' };
const emptyWaterForm = { location: '', testType: 'TOC', result: '', status: 'PASS' };
const emptyIsolationForm = { patientId: '', machineCode: '', isolationType: 'HBSAG' };
const emptyAccessForm = { patientId: '', accessType: 'AV_FISTULA', site: '' };
const emptyAnemiaForm = { patientId: '', hemoglobinGdl: '', esaDose: '', ironStatus: '' };
const emptyPdForm = { patientId: '', exchangeType: 'CAPD', cyclesPerDay: '4' };
const emptyVisitForm = { patientId: '', visitDate: '', notes: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['SUBMITTED', 'APPROVED', 'SETTLED', 'REPROCESSED', 'PASS', 'ACTIVE', 'FUNCTIONAL', 'ADMINISTERED', 'REVIEWED', 'COMPLETED'].includes(upper)) {
    return 'success';
  }
  if (['REJECTED', 'DISCARDED', 'FAIL', 'FAILED', 'STOPPED', 'MISSED', 'RELEASED'].includes(upper)) return 'critical';
  if (['DRAFT', 'WARN', 'PLANNED', 'STENOSIS', 'PAUSED'].includes(upper)) return 'warning';
  if (['IN_USE'].includes(upper)) return 'information';
  return 'neutral';
}

export function DialysisPlusWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('pmndp');
  const [claims, setClaims] = useState<PmndpClaim[]>([]);
  const [reuse, setReuse] = useState<DialyzerReuse[]>([]);
  const [water, setWater] = useState<WaterQuality[]>([]);
  const [isolation, setIsolation] = useState<HepatitisIsolation[]>([]);
  const [access, setAccess] = useState<VascularAccess[]>([]);
  const [anemia, setAnemia] = useState<AnemiaProtocol[]>([]);
  const [pd, setPd] = useState<PeritonealDialysis[]>([]);
  const [visits, setVisits] = useState<HomeVisit[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [pmndpForm, setPmndpForm] = useState(emptyPmndpForm);
  const [reuseForm, setReuseForm] = useState(emptyReuseForm);
  const [waterForm, setWaterForm] = useState(emptyWaterForm);
  const [isolationForm, setIsolationForm] = useState(emptyIsolationForm);
  const [accessForm, setAccessForm] = useState(emptyAccessForm);
  const [anemiaForm, setAnemiaForm] = useState(emptyAnemiaForm);
  const [pdForm, setPdForm] = useState(emptyPdForm);
  const [visitForm, setVisitForm] = useState(emptyVisitForm);

  const load = useCallback(async () => {
    try {
      const [cl, re, wa, iso, ac, an, p, vi, sum] = await Promise.all([
        apiFetch<PmndpClaim[]>('/dialysis-plus/pmndp-claims').catch(() => [] as PmndpClaim[]),
        apiFetch<DialyzerReuse[]>('/dialysis-plus/dialyzer-reuse').catch(() => [] as DialyzerReuse[]),
        apiFetch<WaterQuality[]>('/dialysis-plus/water-quality').catch(() => [] as WaterQuality[]),
        apiFetch<HepatitisIsolation[]>('/dialysis-plus/hepatitis-isolation').catch(() => [] as HepatitisIsolation[]),
        apiFetch<VascularAccess[]>('/dialysis-plus/vascular-access').catch(() => [] as VascularAccess[]),
        apiFetch<AnemiaProtocol[]>('/dialysis-plus/anemia').catch(() => [] as AnemiaProtocol[]),
        apiFetch<PeritonealDialysis[]>('/dialysis-plus/peritoneal').catch(() => [] as PeritonealDialysis[]),
        apiFetch<HomeVisit[]>('/dialysis-plus/home-visits').catch(() => [] as HomeVisit[]),
        apiFetch<Summary>('/dialysis-plus/summary').catch(() => null),
      ]);
      setClaims(Array.isArray(cl) ? cl : []);
      setReuse(Array.isArray(re) ? re : []);
      setWater(Array.isArray(wa) ? wa : []);
      setIsolation(Array.isArray(iso) ? iso : []);
      setAccess(Array.isArray(ac) ? ac : []);
      setAnemia(Array.isArray(an) ? an : []);
      setPd(Array.isArray(p) ? p : []);
      setVisits(Array.isArray(vi) ? vi : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load Dialysis Plus workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['dialysisplus'], load);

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

  async function createClaim() {
    const ok = await act('/dialysis-plus/pmndp-claims', 'pmndp', {
      patientId: pmndpForm.patientId,
      sessionDate: pmndpForm.sessionDate,
      packageCode: pmndpForm.packageCode || null,
      amountInr: Number(pmndpForm.amountInr),
    });
    if (ok) {
      setPmndpForm(emptyPmndpForm);
      setNotice('PMNDP claim created.');
    }
  }

  async function createReuse() {
    const ok = await act('/dialysis-plus/dialyzer-reuse', 'reuse', {
      patientId: reuseForm.patientId || null,
      dialyzerCode: reuseForm.dialyzerCode,
      reuseNo: Number(reuseForm.reuseNo),
    });
    if (ok) {
      setReuseForm(emptyReuseForm);
      setNotice('Dialyzer reuse recorded.');
    }
  }

  async function createWater() {
    const ok = await act('/dialysis-plus/water-quality', 'water', {
      location: waterForm.location,
      testType: waterForm.testType,
      result: waterForm.result || null,
      status: waterForm.status,
    });
    if (ok) {
      setWaterForm(emptyWaterForm);
      setNotice('Water quality log saved.');
    }
  }

  async function createIsolation() {
    const ok = await act('/dialysis-plus/hepatitis-isolation', 'isolation', {
      patientId: isolationForm.patientId,
      machineCode: isolationForm.machineCode,
      isolationType: isolationForm.isolationType,
    });
    if (ok) {
      setIsolationForm(emptyIsolationForm);
      setNotice('Isolation assignment saved.');
    }
  }

  async function createAccess() {
    const ok = await act('/dialysis-plus/vascular-access', 'access', {
      patientId: accessForm.patientId,
      accessType: accessForm.accessType,
      site: accessForm.site || null,
    });
    if (ok) {
      setAccessForm(emptyAccessForm);
      setNotice('Vascular access saved.');
    }
  }

  async function createAnemia() {
    const ok = await act('/dialysis-plus/anemia', 'anemia', {
      patientId: anemiaForm.patientId,
      hemoglobinGdl: Number(anemiaForm.hemoglobinGdl),
      esaDose: anemiaForm.esaDose || null,
      ironStatus: anemiaForm.ironStatus || null,
    });
    if (ok) {
      setAnemiaForm(emptyAnemiaForm);
      setNotice('Anemia protocol saved.');
    }
  }

  async function createPd() {
    const ok = await act('/dialysis-plus/peritoneal', 'pd', {
      patientId: pdForm.patientId,
      exchangeType: pdForm.exchangeType,
      cyclesPerDay: Number(pdForm.cyclesPerDay),
    });
    if (ok) {
      setPdForm(emptyPdForm);
      setNotice('Peritoneal dialysis saved.');
    }
  }

  async function createVisit() {
    const ok = await act('/dialysis-plus/home-visits', 'visit', {
      patientId: visitForm.patientId,
      visitDate: visitForm.visitDate,
      notes: visitForm.notes || null,
    });
    if (ok) {
      setVisitForm(emptyVisitForm);
      setNotice('Home visit scheduled.');
    }
  }

  const cards = summary
    ? [
        { label: 'PMNDP draft', value: String(summary.pmndpDraft ?? 0) },
        { label: 'PMNDP submitted', value: String(summary.pmndpSubmitted ?? 0) },
        { label: 'PMNDP settled', value: String(summary.pmndpSettled ?? 0) },
        { label: 'Dialyzers in use', value: String(summary.reuseInUse ?? 0) },
        { label: 'Water failures', value: String(summary.waterFail ?? 0) },
        { label: 'Active isolation', value: String(summary.isolationActive ?? 0) },
        { label: 'Functional access', value: String(summary.accessFunctional ?? 0) },
        { label: 'Anemia planned', value: String(summary.anemiaPlanned ?? 0) },
        { label: 'Active PD', value: String(summary.pdActive ?? 0) },
        { label: 'Home visits planned', value: String(summary.homeVisitsPlanned ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Dialysis Plus')}
        description="PMNDP claims, dialyzer reuse, water quality, hepatitis isolation, vascular access, anemia, peritoneal dialysis and home visits."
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
            <TabsTrigger value="pmndp">PMNDP claims</TabsTrigger>
            <TabsTrigger value="reuse">Dialyzer reuse</TabsTrigger>
            <TabsTrigger value="water">Water quality</TabsTrigger>
            <TabsTrigger value="isolation">Hepatitis isolation</TabsTrigger>
            <TabsTrigger value="access">Vascular access</TabsTrigger>
            <TabsTrigger value="anemia">Anemia</TabsTrigger>
            <TabsTrigger value="peritoneal">Peritoneal</TabsTrigger>
            <TabsTrigger value="visits">Home visits</TabsTrigger>
          </TabsList>

          <TabsContent value="pmndp">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Session date</TableHead>
                      <TableHead>Package</TableHead>
                      <TableHead>Amount (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Submitted at</TableHead>
                      <TableHead>Settled at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {claims.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No PMNDP claims recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {claims.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.sessionDate}</TableCell>
                        <TableCell>{row.packageCode ?? '-'}</TableCell>
                        <TableCell>{row.amountInr}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.submittedAt ?? '-'}</TableCell>
                        <TableCell>{row.settledAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="dialysisplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `pmndp-${row.id}`}
                                  onClick={() => void act(`/dialysis-plus/pmndp-claims/${row.id}/status`, `pmndp-${row.id}`, { status: 'SUBMITTED' }, 'PATCH')}
                                >
                                  Submit
                                </Button>
                              ) : null}
                              {row.status === 'SUBMITTED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `pmndp-${row.id}`}
                                    onClick={() => void act(`/dialysis-plus/pmndp-claims/${row.id}/status`, `pmndp-${row.id}`, { status: 'APPROVED' }, 'PATCH')}
                                  >
                                    Approve
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `pmndp-${row.id}`}
                                    onClick={() => void act(`/dialysis-plus/pmndp-claims/${row.id}/status`, `pmndp-${row.id}`, { status: 'REJECTED' }, 'PATCH')}
                                  >
                                    Reject
                                  </Button>
                                </>
                              ) : null}
                              {row.status === 'APPROVED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `pmndp-${row.id}`}
                                  onClick={() => void act(`/dialysis-plus/pmndp-claims/${row.id}/status`, `pmndp-${row.id}`, { status: 'SETTLED' }, 'PATCH')}
                                >
                                  Settle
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

              <Can anyOf="dialysisplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New PMNDP claim</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="PMNDP patient ID" value={pmndpForm.patientId} onChange={(e) => setPmndpForm({ ...pmndpForm, patientId: e.target.value })} />
                      <Input
                        label="Session date"
                        type="date"
                        value={pmndpForm.sessionDate}
                        onChange={(e) => setPmndpForm({ ...pmndpForm, sessionDate: e.target.value })}
                      />
                      <Input label="Package code" value={pmndpForm.packageCode} onChange={(e) => setPmndpForm({ ...pmndpForm, packageCode: e.target.value })} />
                      <Input label="Amount (INR)" value={pmndpForm.amountInr} onChange={(e) => setPmndpForm({ ...pmndpForm, amountInr: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'pmndp' || !pmndpForm.patientId.trim() || !pmndpForm.sessionDate || !pmndpForm.amountInr.trim()}
                        onClick={() => void createClaim()}
                      >
                        Create PMNDP claim
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="reuse">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Dialyzer code</TableHead>
                      <TableHead>Reuse no</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Last used at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {reuse.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No dialyzer reuse records.</TableCell>
                      </TableRow>
                    ) : null}
                    {reuse.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.dialyzerCode}</TableCell>
                        <TableCell>{row.reuseNo}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.lastUsedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="dialysisplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'IN_USE' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `reuse-${row.id}`}
                                  onClick={() => void act(`/dialysis-plus/dialyzer-reuse/${row.id}/status`, `reuse-${row.id}`, { status: 'REPROCESSED' }, 'PATCH')}
                                >
                                  Mark reprocessed
                                </Button>
                              ) : null}
                              {row.status !== 'DISCARDED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `reuse-${row.id}`}
                                  onClick={() => void act(`/dialysis-plus/dialyzer-reuse/${row.id}/status`, `reuse-${row.id}`, { status: 'DISCARDED' }, 'PATCH')}
                                >
                                  Discard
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

              <Can anyOf="dialysisplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record dialyzer reuse</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Reuse patient ID" value={reuseForm.patientId} onChange={(e) => setReuseForm({ ...reuseForm, patientId: e.target.value })} />
                    <Input label="Dialyzer code" value={reuseForm.dialyzerCode} onChange={(e) => setReuseForm({ ...reuseForm, dialyzerCode: e.target.value })} />
                    <Input label="Reuse number" value={reuseForm.reuseNo} onChange={(e) => setReuseForm({ ...reuseForm, reuseNo: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'reuse' || !reuseForm.dialyzerCode.trim() || !reuseForm.reuseNo.trim()}
                      onClick={() => void createReuse()}
                    >
                      Record reuse
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="water">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Location</TableHead>
                      <TableHead>Test type</TableHead>
                      <TableHead>Result</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Tested at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {water.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No water quality logs.</TableCell>
                      </TableRow>
                    ) : null}
                    {water.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.location}</TableCell>
                        <TableCell>{row.testType}</TableCell>
                        <TableCell>{row.result ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.testedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="dialysisplus:manage:water">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'PASS' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `water-${row.id}`}
                                  onClick={() => void act(`/dialysis-plus/water-quality/${row.id}/status`, `water-${row.id}`, { status: 'PASS' }, 'PATCH')}
                                >
                                  Mark pass
                                </Button>
                              ) : null}
                              {row.status !== 'FAIL' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `water-${row.id}`}
                                  onClick={() => void act(`/dialysis-plus/water-quality/${row.id}/status`, `water-${row.id}`, { status: 'FAIL' }, 'PATCH')}
                                >
                                  Mark fail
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

              <Can anyOf="dialysisplus:manage:water">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Log water quality test</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Water location" value={waterForm.location} onChange={(e) => setWaterForm({ ...waterForm, location: e.target.value })} />
                      <Select label="Test type" value={waterForm.testType} onChange={(e) => setWaterForm({ ...waterForm, testType: e.target.value })}>
                        {WATER_TEST_TYPES.map((type) => (
                          <option key={type} value={type}>
                            {type}
                          </option>
                        ))}
                      </Select>
                      <Input label="Water result" value={waterForm.result} onChange={(e) => setWaterForm({ ...waterForm, result: e.target.value })} />
                      <Select label="Water status" value={waterForm.status} onChange={(e) => setWaterForm({ ...waterForm, status: e.target.value })}>
                        {['PASS', 'WARN', 'FAIL'].map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button disabled={busy === 'water' || !waterForm.location.trim()} onClick={() => void createWater()}>
                        Log water test
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="isolation">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Machine</TableHead>
                      <TableHead>Isolation type</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {isolation.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No hepatitis isolation assignments.</TableCell>
                      </TableRow>
                    ) : null}
                    {isolation.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.machineCode}</TableCell>
                        <TableCell>{row.isolationType}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="dialysisplus:write:case">
                            {row.status === 'ACTIVE' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `iso-${row.id}`}
                                onClick={() => void act(`/dialysis-plus/hepatitis-isolation/${row.id}/status`, `iso-${row.id}`, { status: 'RELEASED' }, 'PATCH')}
                              >
                                Release
                              </Button>
                            ) : (
                              <Button
                                size="sm"
                                disabled={busy === `iso-${row.id}`}
                                onClick={() => void act(`/dialysis-plus/hepatitis-isolation/${row.id}/status`, `iso-${row.id}`, { status: 'ACTIVE' }, 'PATCH')}
                              >
                                Reassign
                              </Button>
                            )}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="dialysisplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Assign isolation</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Isolation patient ID" value={isolationForm.patientId} onChange={(e) => setIsolationForm({ ...isolationForm, patientId: e.target.value })} />
                    <Input label="Machine code" value={isolationForm.machineCode} onChange={(e) => setIsolationForm({ ...isolationForm, machineCode: e.target.value })} />
                    <Select label="Isolation type" value={isolationForm.isolationType} onChange={(e) => setIsolationForm({ ...isolationForm, isolationType: e.target.value })}>
                      {ISOLATION_TYPES.map((type) => (
                        <option key={type} value={type}>
                          {type}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'isolation' || !isolationForm.patientId.trim() || !isolationForm.machineCode.trim()}
                      onClick={() => void createIsolation()}
                    >
                      Assign isolation
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="access">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Access type</TableHead>
                      <TableHead>Site</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {access.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No vascular access records.</TableCell>
                      </TableRow>
                    ) : null}
                    {access.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.accessType}</TableCell>
                        <TableCell>{row.site ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="dialysisplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'STENOSIS' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `access-${row.id}`}
                                  onClick={() => void act(`/dialysis-plus/vascular-access/${row.id}/status`, `access-${row.id}`, { status: 'STENOSIS' }, 'PATCH')}
                                >
                                  Mark stenosis
                                </Button>
                              ) : null}
                              {row.status !== 'FAILED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `access-${row.id}`}
                                  onClick={() => void act(`/dialysis-plus/vascular-access/${row.id}/status`, `access-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                >
                                  Mark failed
                                </Button>
                              ) : null}
                              {row.status !== 'FUNCTIONAL' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `access-${row.id}`}
                                  onClick={() => void act(`/dialysis-plus/vascular-access/${row.id}/status`, `access-${row.id}`, { status: 'FUNCTIONAL' }, 'PATCH')}
                                >
                                  Mark functional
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

              <Can anyOf="dialysisplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record vascular access</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Access patient ID" value={accessForm.patientId} onChange={(e) => setAccessForm({ ...accessForm, patientId: e.target.value })} />
                    <Select label="Access type" value={accessForm.accessType} onChange={(e) => setAccessForm({ ...accessForm, accessType: e.target.value })}>
                      {ACCESS_TYPES.map((type) => (
                        <option key={type} value={type}>
                          {type}
                        </option>
                      ))}
                    </Select>
                    <Input label="Access site" value={accessForm.site} onChange={(e) => setAccessForm({ ...accessForm, site: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'access' || !accessForm.patientId.trim()} onClick={() => void createAccess()}>
                      Save vascular access
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="anemia">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Hemoglobin (g/dL)</TableHead>
                      <TableHead>ESA dose</TableHead>
                      <TableHead>Iron status</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {anemia.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No anemia protocols.</TableCell>
                      </TableRow>
                    ) : null}
                    {anemia.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.hemoglobinGdl}</TableCell>
                        <TableCell>{row.esaDose ?? '-'}</TableCell>
                        <TableCell>{row.ironStatus ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="dialysisplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PLANNED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `anemia-${row.id}`}
                                  onClick={() => void act(`/dialysis-plus/anemia/${row.id}/status`, `anemia-${row.id}`, { status: 'ADMINISTERED' }, 'PATCH')}
                                >
                                  Mark administered
                                </Button>
                              ) : null}
                              {row.status === 'ADMINISTERED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `anemia-${row.id}`}
                                  onClick={() => void act(`/dialysis-plus/anemia/${row.id}/status`, `anemia-${row.id}`, { status: 'REVIEWED' }, 'PATCH')}
                                >
                                  Mark reviewed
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

              <Can anyOf="dialysisplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New anemia protocol</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Anemia patient ID" value={anemiaForm.patientId} onChange={(e) => setAnemiaForm({ ...anemiaForm, patientId: e.target.value })} />
                    <Input label="Hemoglobin (g/dL)" value={anemiaForm.hemoglobinGdl} onChange={(e) => setAnemiaForm({ ...anemiaForm, hemoglobinGdl: e.target.value })} />
                    <Input label="ESA dose" value={anemiaForm.esaDose} onChange={(e) => setAnemiaForm({ ...anemiaForm, esaDose: e.target.value })} />
                    <Input label="Iron status" value={anemiaForm.ironStatus} onChange={(e) => setAnemiaForm({ ...anemiaForm, ironStatus: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'anemia' || !anemiaForm.patientId.trim() || !anemiaForm.hemoglobinGdl.trim()}
                      onClick={() => void createAnemia()}
                    >
                      Save anemia protocol
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="peritoneal">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Exchange type</TableHead>
                      <TableHead>Cycles per day</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {pd.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No peritoneal dialysis records.</TableCell>
                      </TableRow>
                    ) : null}
                    {pd.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.exchangeType}</TableCell>
                        <TableCell>{row.cyclesPerDay}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="dialysisplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'ACTIVE' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `pd-${row.id}`}
                                  onClick={() => void act(`/dialysis-plus/peritoneal/${row.id}/status`, `pd-${row.id}`, { status: 'PAUSED' }, 'PATCH')}
                                >
                                  Pause
                                </Button>
                              ) : null}
                              {row.status === 'PAUSED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `pd-${row.id}`}
                                  onClick={() => void act(`/dialysis-plus/peritoneal/${row.id}/status`, `pd-${row.id}`, { status: 'ACTIVE' }, 'PATCH')}
                                >
                                  Resume
                                </Button>
                              ) : null}
                              {row.status !== 'STOPPED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `pd-${row.id}`}
                                  onClick={() => void act(`/dialysis-plus/peritoneal/${row.id}/status`, `pd-${row.id}`, { status: 'STOPPED' }, 'PATCH')}
                                >
                                  Stop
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

              <Can anyOf="dialysisplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New peritoneal dialysis</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="PD patient ID" value={pdForm.patientId} onChange={(e) => setPdForm({ ...pdForm, patientId: e.target.value })} />
                    <Select label="Exchange type" value={pdForm.exchangeType} onChange={(e) => setPdForm({ ...pdForm, exchangeType: e.target.value })}>
                      {PD_EXCHANGE_TYPES.map((type) => (
                        <option key={type} value={type}>
                          {type}
                        </option>
                      ))}
                    </Select>
                    <Input label="Cycles per day" value={pdForm.cyclesPerDay} onChange={(e) => setPdForm({ ...pdForm, cyclesPerDay: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'pd' || !pdForm.patientId.trim() || !pdForm.cyclesPerDay.trim()}
                      onClick={() => void createPd()}
                    >
                      Save peritoneal dialysis
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="visits">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Visit date</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Notes</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {visits.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No home dialysis visits.</TableCell>
                      </TableRow>
                    ) : null}
                    {visits.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.visitDate}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.notes ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="dialysisplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PLANNED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `visit-${row.id}`}
                                    onClick={() => void act(`/dialysis-plus/home-visits/${row.id}/status`, `visit-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                  >
                                    Complete
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `visit-${row.id}`}
                                    onClick={() => void act(`/dialysis-plus/home-visits/${row.id}/status`, `visit-${row.id}`, { status: 'MISSED' }, 'PATCH')}
                                  >
                                    Mark missed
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

              <Can anyOf="dialysisplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Schedule home visit</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Visit patient ID" value={visitForm.patientId} onChange={(e) => setVisitForm({ ...visitForm, patientId: e.target.value })} />
                      <Input
                        label="Visit date"
                        type="date"
                        value={visitForm.visitDate}
                        onChange={(e) => setVisitForm({ ...visitForm, visitDate: e.target.value })}
                      />
                    </div>
                    <Textarea
                      aria-label="Visit notes"
                      rows={2}
                      value={visitForm.notes}
                      onChange={(e) => setVisitForm({ ...visitForm, notes: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'visit' || !visitForm.patientId.trim() || !visitForm.visitDate}
                        onClick={() => void createVisit()}
                      >
                        Schedule visit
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
