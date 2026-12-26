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

const VECTOR_DISEASES = ['MALARIA', 'DENGUE', 'CHIKUNGUNYA', 'SCRUB_TYPHUS', 'LEPTOSPIROSIS'];
const HIV_RESULTS = ['REACTIVE', 'NON_REACTIVE'];
const AEFI_SEVERITIES = ['MILD', 'MODERATE', 'SEVERE'];
const RABIES_CATEGORIES = ['CATEGORY_I', 'CATEGORY_II', 'CATEGORY_III'];

interface HivRecord {
  id: string;
  patientId: string | null;
  testType: string;
  result: string;
  linkageStatus: string | null;
  status: string;
  testedAt: string | null;
}

interface VectorCase {
  id: string;
  patientId: string | null;
  disease: string;
  confirmation: string | null;
  status: string;
  reportedToIdsp: boolean;
}

interface RabiesCase {
  id: string;
  patientId: string | null;
  exposureCategory: string;
  asvGiven: boolean;
  arvGiven: boolean;
  status: string;
}

interface HepatitisCase {
  id: string;
  patientId: string | null;
  hepatitisType: string;
  status: string;
}

interface StiCase {
  id: string;
  patientId: string | null;
  syndrome: string;
  status: string;
}

interface AefiRecord {
  id: string;
  patientId: string | null;
  vaccineCode: string;
  reaction: string | null;
  severity: string;
  status: string;
  reviewedBy: string | null;
  reviewedAt: string | null;
}

interface NppcdScreening {
  id: string;
  patientId: string | null;
  hearingScreening: string | null;
  status: string;
}

interface RareDiseaseCase {
  id: string;
  patientId: string | null;
  diseaseName: string;
  status: string;
}

interface HwcVisit {
  id: string;
  patientId: string | null;
  hwcCode: string;
  services: string | null;
  visitDate: string;
  status: string;
}

interface NikshaySubmission {
  id: string;
  patientId: string | null;
  nikshayRef: string | null;
  period: string;
  status: string;
  submittedAt: string | null;
}

interface TelemanasFollowup {
  id: string;
  patientId: string | null;
  contactDate: string;
  outcome: string | null;
  status: string;
}

interface OutbreakAlert {
  id: string;
  disease: string;
  location: string | null;
  casesCount: number;
  status: string;
  reportedAt: string | null;
}

interface Summary {
  hivReactive: number;
  hivLinkedToCare: number;
  vectorConfirmed: number;
  vectorReportedIdsp: number;
  rabiesTreating: number;
  hepatitisConfirmed: number;
  stiFollowUp: number;
  aefiOpen: number;
  nppcdReferred: number;
  rareEnrolled: number;
  hwcCompleted: number;
  nikshayPending: number;
  telemanasPlanned: number;
  openOutbreakAlerts: number;
}

const emptyHiv = { patientId: '', testType: '', result: 'REACTIVE' };
const emptyVector = { patientId: '', disease: 'MALARIA', confirmation: '' };
const emptyRabies = { patientId: '', exposureCategory: 'CATEGORY_II', asvGiven: true, arvGiven: false };
const emptyHepatitis = { patientId: '', hepatitisType: 'B' };
const emptySti = { patientId: '', syndrome: '' };
const emptyAefi = { patientId: '', vaccineCode: '', severity: 'MILD', reaction: '' };
const emptyNppcd = { patientId: '', hearingScreening: '' };
const emptyRare = { patientId: '', diseaseName: '' };
const emptyHwc = { patientId: '', hwcCode: '', visitDate: '', services: '' };
const emptyNikshay = { patientId: '', period: '', nikshayRef: '' };
const emptyTelemanas = { patientId: '', contactDate: '', outcome: '' };
const emptyOutbreak = { disease: '', location: '', casesCount: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['LINKED_TO_CARE', 'NON_REACTIVE', 'TREATED', 'COMPLETED', 'CLOSED', 'ACCEPTED', 'CONTAINED', 'REPORTED'].includes(upper)) {
    return 'success';
  }
  if (['REJECTED', 'LOST'].includes(upper)) return 'critical';
  if (['PENDING', 'SUSPECTED', 'TESTED', 'PLANNED', 'OPEN', 'UNDER_REVIEW', 'SCREENED', 'ENROLLED', 'FOLLOW_UP', 'CONTACTED', 'CONFIRMED', 'TREATING', 'REACTIVE'].includes(upper)) {
    return 'warning';
  }
  if (['REFERRED'].includes(upper)) return 'information';
  return 'neutral';
}

const shortId = (id: string | null) => (id ? id.slice(0, 8) : '-');

export function ProgramsPlusWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('hiv');
  const [hiv, setHiv] = useState<HivRecord[]>([]);
  const [vector, setVector] = useState<VectorCase[]>([]);
  const [rabies, setRabies] = useState<RabiesCase[]>([]);
  const [hepatitis, setHepatitis] = useState<HepatitisCase[]>([]);
  const [sti, setSti] = useState<StiCase[]>([]);
  const [aefi, setAefi] = useState<AefiRecord[]>([]);
  const [nppcd, setNppcd] = useState<NppcdScreening[]>([]);
  const [rare, setRare] = useState<RareDiseaseCase[]>([]);
  const [hwc, setHwc] = useState<HwcVisit[]>([]);
  const [nikshay, setNikshay] = useState<NikshaySubmission[]>([]);
  const [telemanas, setTelemanas] = useState<TelemanasFollowup[]>([]);
  const [outbreaks, setOutbreaks] = useState<OutbreakAlert[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [hivForm, setHivForm] = useState(emptyHiv);
  const [vectorForm, setVectorForm] = useState(emptyVector);
  const [rabiesForm, setRabiesForm] = useState(emptyRabies);
  const [hepatitisForm, setHepatitisForm] = useState(emptyHepatitis);
  const [stiForm, setStiForm] = useState(emptySti);
  const [aefiForm, setAefiForm] = useState(emptyAefi);
  const [nppcdForm, setNppcdForm] = useState(emptyNppcd);
  const [rareForm, setRareForm] = useState(emptyRare);
  const [hwcForm, setHwcForm] = useState(emptyHwc);
  const [nikshayForm, setNikshayForm] = useState(emptyNikshay);
  const [telemanasForm, setTelemanasForm] = useState(emptyTelemanas);
  const [outbreakForm, setOutbreakForm] = useState(emptyOutbreak);

  const load = useCallback(async () => {
    try {
      const [hi, ve, ra, he, st, ae, np, rd, hw, ni, te, ou, su] = await Promise.all([
        apiFetch<HivRecord[]>('/programs-plus/hiv-ictc').catch(() => [] as HivRecord[]),
        apiFetch<VectorCase[]>('/programs-plus/vector-borne').catch(() => [] as VectorCase[]),
        apiFetch<RabiesCase[]>('/programs-plus/rabies').catch(() => [] as RabiesCase[]),
        apiFetch<HepatitisCase[]>('/programs-plus/hepatitis').catch(() => [] as HepatitisCase[]),
        apiFetch<StiCase[]>('/programs-plus/sti').catch(() => [] as StiCase[]),
        apiFetch<AefiRecord[]>('/programs-plus/aefi').catch(() => [] as AefiRecord[]),
        apiFetch<NppcdScreening[]>('/programs-plus/nppcd').catch(() => [] as NppcdScreening[]),
        apiFetch<RareDiseaseCase[]>('/programs-plus/rare-disease').catch(() => [] as RareDiseaseCase[]),
        apiFetch<HwcVisit[]>('/programs-plus/hwc-visits').catch(() => [] as HwcVisit[]),
        apiFetch<NikshaySubmission[]>('/programs-plus/nikshay').catch(() => [] as NikshaySubmission[]),
        apiFetch<TelemanasFollowup[]>('/programs-plus/telemanas-followup').catch(() => [] as TelemanasFollowup[]),
        apiFetch<OutbreakAlert[]>('/programs-plus/outbreak-alerts').catch(() => [] as OutbreakAlert[]),
        apiFetch<Summary>('/programs-plus/summary').catch(() => null),
      ]);
      setHiv(Array.isArray(hi) ? hi : []);
      setVector(Array.isArray(ve) ? ve : []);
      setRabies(Array.isArray(ra) ? ra : []);
      setHepatitis(Array.isArray(he) ? he : []);
      setSti(Array.isArray(st) ? st : []);
      setAefi(Array.isArray(ae) ? ae : []);
      setNppcd(Array.isArray(np) ? np : []);
      setRare(Array.isArray(rd) ? rd : []);
      setHwc(Array.isArray(hw) ? hw : []);
      setNikshay(Array.isArray(ni) ? ni : []);
      setTelemanas(Array.isArray(te) ? te : []);
      setOutbreaks(Array.isArray(ou) ? ou : []);
      setSummary(su);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load national health programs workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['programsplus'], load);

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

  async function create(path: string, key: string, body: Record<string, unknown>, reset: () => void, message: string) {
    const ok = await act(path, key, body);
    if (ok) {
      reset();
      setNotice(message);
    }
  }

  const patchStatus = (path: string, key: string, status: string, extra: Record<string, unknown> = {}) =>
    act(path, key, { status, ...extra }, 'PATCH');

  const cards = summary
    ? [
        { label: 'HIV reactive', value: String(summary.hivReactive ?? 0) },
        { label: 'Vector confirmed', value: String(summary.vectorConfirmed ?? 0) },
        { label: 'Rabies treating', value: String(summary.rabiesTreating ?? 0) },
        { label: 'Hepatitis confirmed', value: String(summary.hepatitisConfirmed ?? 0) },
        { label: 'AEFI open', value: String(summary.aefiOpen ?? 0) },
        { label: 'Nikshay pending', value: String(summary.nikshayPending ?? 0) },
        { label: 'Open outbreak alerts', value: String(summary.openOutbreakAlerts ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('National Health Programs Plus')}
        description="HIV/ICTC, vector-borne diseases, rabies, hepatitis, STI, AEFI, NPPCD, rare disease, HWC visits, Nikshay, Tele-MANAS and outbreak alerts."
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
            <TabsTrigger value="hiv">HIV/ICTC</TabsTrigger>
            <TabsTrigger value="vector">Vector-borne</TabsTrigger>
            <TabsTrigger value="rabies">Rabies</TabsTrigger>
            <TabsTrigger value="hepatitis">Hepatitis</TabsTrigger>
            <TabsTrigger value="sti">STI</TabsTrigger>
            <TabsTrigger value="aefi">AEFI</TabsTrigger>
            <TabsTrigger value="nppcd">NPPCD</TabsTrigger>
            <TabsTrigger value="rare">Rare disease</TabsTrigger>
            <TabsTrigger value="hwc">HWC visits</TabsTrigger>
            <TabsTrigger value="nikshay">Nikshay</TabsTrigger>
            <TabsTrigger value="telemanas">Tele-MANAS follow-up</TabsTrigger>
            <TabsTrigger value="outbreak">Outbreak alerts</TabsTrigger>
          </TabsList>

          <TabsContent value="hiv">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Test type</TableHead>
                      <TableHead>Result</TableHead>
                      <TableHead>Linkage</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Tested at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {hiv.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No HIV/ICTC tests recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {hiv.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{row.testType}</TableCell>
                        <TableCell>{row.result}</TableCell>
                        <TableCell>{row.linkageStatus ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.testedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="programsplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'LINKED_TO_CARE' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `hiv-${row.id}`}
                                  onClick={() => void patchStatus(`/programs-plus/hiv-ictc/${row.id}/status`, `hiv-${row.id}`, 'LINKED_TO_CARE', { linkageStatus: 'LINKED' })}
                                >
                                  Link to care
                                </Button>
                              ) : null}
                              {row.status === 'TESTED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `hiv-${row.id}`}
                                  onClick={() => void patchStatus(`/programs-plus/hiv-ictc/${row.id}/status`, `hiv-${row.id}`, 'NON_REACTIVE')}
                                >
                                  Mark non-reactive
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

              <Can anyOf="programsplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record HIV/ICTC test</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="HIV patient ID" value={hivForm.patientId} onChange={(e) => setHivForm({ ...hivForm, patientId: e.target.value })} />
                    <Input label="HIV test type" value={hivForm.testType} onChange={(e) => setHivForm({ ...hivForm, testType: e.target.value })} />
                    <Select label="HIV result" value={hivForm.result} onChange={(e) => setHivForm({ ...hivForm, result: e.target.value })}>
                      {HIV_RESULTS.map((r) => (
                        <option key={r} value={r}>
                          {r}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'hiv' || !hivForm.testType.trim()}
                      onClick={() =>
                        void create(
                          '/programs-plus/hiv-ictc',
                          'hiv',
                          { patientId: hivForm.patientId || null, testType: hivForm.testType, result: hivForm.result },
                          () => setHivForm(emptyHiv),
                          'HIV/ICTC test recorded.',
                        )
                      }
                    >
                      Record HIV test
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="vector">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Disease</TableHead>
                      <TableHead>Confirmation</TableHead>
                      <TableHead>IDSP</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {vector.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No vector-borne cases recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {vector.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{row.disease}</TableCell>
                        <TableCell>{row.confirmation ?? '-'}</TableCell>
                        <TableCell>{row.reportedToIdsp ? 'Reported' : 'No'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="programsplus:manage:reporting">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'SUSPECTED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `vec-${row.id}`}
                                  onClick={() => void patchStatus(`/programs-plus/vector-borne/${row.id}/status`, `vec-${row.id}`, 'CONFIRMED')}
                                >
                                  Confirm
                                </Button>
                              ) : null}
                              {row.status === 'CONFIRMED' && !row.reportedToIdsp ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `vec-${row.id}`}
                                  onClick={() => void patchStatus(`/programs-plus/vector-borne/${row.id}/status`, `vec-${row.id}`, 'CONFIRMED', { reportedToIdsp: true })}
                                >
                                  Report to IDSP
                                </Button>
                              ) : null}
                              {row.status === 'CONFIRMED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `vec-${row.id}`}
                                  onClick={() => void patchStatus(`/programs-plus/vector-borne/${row.id}/status`, `vec-${row.id}`, 'TREATED')}
                                >
                                  Mark treated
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

              <Can anyOf="programsplus:manage:reporting">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record vector-borne case</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Vector patient ID" value={vectorForm.patientId} onChange={(e) => setVectorForm({ ...vectorForm, patientId: e.target.value })} />
                    <Select label="Vector disease" value={vectorForm.disease} onChange={(e) => setVectorForm({ ...vectorForm, disease: e.target.value })}>
                      {VECTOR_DISEASES.map((d) => (
                        <option key={d} value={d}>
                          {d}
                        </option>
                      ))}
                    </Select>
                    <Input label="Vector confirmation" value={vectorForm.confirmation} onChange={(e) => setVectorForm({ ...vectorForm, confirmation: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'vector'}
                      onClick={() =>
                        void create(
                          '/programs-plus/vector-borne',
                          'vector',
                          { patientId: vectorForm.patientId || null, disease: vectorForm.disease, confirmation: vectorForm.confirmation || null },
                          () => setVectorForm(emptyVector),
                          'Vector-borne case recorded.',
                        )
                      }
                    >
                      Record vector case
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="rabies">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Exposure category</TableHead>
                      <TableHead>ASV</TableHead>
                      <TableHead>ARV</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {rabies.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No rabies cases recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {rabies.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{row.exposureCategory}</TableCell>
                        <TableCell>{row.asvGiven ? 'Yes' : 'No'}</TableCell>
                        <TableCell>{row.arvGiven ? 'Yes' : 'No'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="programsplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'TREATING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `rab-${row.id}`}
                                    onClick={() => void patchStatus(`/programs-plus/rabies/${row.id}/status`, `rab-${row.id}`, 'COMPLETED')}
                                  >
                                    Complete
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `rab-${row.id}`}
                                    onClick={() => void patchStatus(`/programs-plus/rabies/${row.id}/status`, `rab-${row.id}`, 'REFERRED')}
                                  >
                                    Refer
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

              <Can anyOf="programsplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record rabies case</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Rabies patient ID" value={rabiesForm.patientId} onChange={(e) => setRabiesForm({ ...rabiesForm, patientId: e.target.value })} />
                    <Select label="Rabies exposure category" value={rabiesForm.exposureCategory} onChange={(e) => setRabiesForm({ ...rabiesForm, exposureCategory: e.target.value })}>
                      {RABIES_CATEGORIES.map((c) => (
                        <option key={c} value={c}>
                          {c}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ display: 'flex', gap: 16, margin: '10px 0' }}>
                    <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                      <input type="checkbox" checked={rabiesForm.asvGiven} onChange={(e) => setRabiesForm({ ...rabiesForm, asvGiven: e.target.checked })} />
                      ASV given
                    </label>
                    <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                      <input type="checkbox" checked={rabiesForm.arvGiven} onChange={(e) => setRabiesForm({ ...rabiesForm, arvGiven: e.target.checked })} />
                      ARV given
                    </label>
                  </div>
                  <Button
                    disabled={busy === 'rabies'}
                    onClick={() =>
                      void create(
                        '/programs-plus/rabies',
                        'rabies',
                        { patientId: rabiesForm.patientId || null, exposureCategory: rabiesForm.exposureCategory, asvGiven: rabiesForm.asvGiven, arvGiven: rabiesForm.arvGiven },
                        () => setRabiesForm(emptyRabies),
                        'Rabies case recorded.',
                      )
                    }
                  >
                    Record rabies case
                  </Button>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="hepatitis">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Hepatitis type</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {hepatitis.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No hepatitis cases recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {hepatitis.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{row.hepatitisType}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="programsplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'CONFIRMED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `hep-${row.id}`}
                                  onClick={() => void patchStatus(`/programs-plus/hepatitis/${row.id}/status`, `hep-${row.id}`, 'TREATED')}
                                >
                                  Mark treated
                                </Button>
                              ) : null}
                              {row.status !== 'CLOSED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `hep-${row.id}`}
                                  onClick={() => void patchStatus(`/programs-plus/hepatitis/${row.id}/status`, `hep-${row.id}`, 'CLOSED')}
                                >
                                  Close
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

              <Can anyOf="programsplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record hepatitis case</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Hepatitis patient ID" value={hepatitisForm.patientId} onChange={(e) => setHepatitisForm({ ...hepatitisForm, patientId: e.target.value })} />
                    <Input label="Hepatitis type" value={hepatitisForm.hepatitisType} onChange={(e) => setHepatitisForm({ ...hepatitisForm, hepatitisType: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'hepatitis' || !hepatitisForm.hepatitisType.trim()}
                      onClick={() =>
                        void create(
                          '/programs-plus/hepatitis',
                          'hepatitis',
                          { patientId: hepatitisForm.patientId || null, hepatitisType: hepatitisForm.hepatitisType },
                          () => setHepatitisForm(emptyHepatitis),
                          'Hepatitis case recorded.',
                        )
                      }
                    >
                      Record hepatitis case
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="sti">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Syndrome</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {sti.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No STI cases recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {sti.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{row.syndrome}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="programsplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'TREATED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `sti-${row.id}`}
                                  onClick={() => void patchStatus(`/programs-plus/sti/${row.id}/status`, `sti-${row.id}`, 'FOLLOW_UP')}
                                >
                                  Follow up
                                </Button>
                              ) : null}
                              {row.status !== 'CLOSED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `sti-${row.id}`}
                                  onClick={() => void patchStatus(`/programs-plus/sti/${row.id}/status`, `sti-${row.id}`, 'CLOSED')}
                                >
                                  Close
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

              <Can anyOf="programsplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record STI case</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="STI patient ID" value={stiForm.patientId} onChange={(e) => setStiForm({ ...stiForm, patientId: e.target.value })} />
                    <Input label="STI syndrome" value={stiForm.syndrome} onChange={(e) => setStiForm({ ...stiForm, syndrome: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'sti' || !stiForm.syndrome.trim()}
                      onClick={() =>
                        void create(
                          '/programs-plus/sti',
                          'sti',
                          { patientId: stiForm.patientId || null, syndrome: stiForm.syndrome },
                          () => setStiForm(emptySti),
                          'STI case recorded.',
                        )
                      }
                    >
                      Record STI case
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="aefi">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Vaccine</TableHead>
                      <TableHead>Severity</TableHead>
                      <TableHead>Reaction</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {aefi.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No AEFI records reported.</TableCell>
                      </TableRow>
                    ) : null}
                    {aefi.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{row.vaccineCode}</TableCell>
                        <TableCell>{row.severity}</TableCell>
                        <TableCell>{row.reaction ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="programsplus:manage:reporting">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'REPORTED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `aefi-${row.id}`}
                                  onClick={() => void patchStatus(`/programs-plus/aefi/${row.id}/status`, `aefi-${row.id}`, 'UNDER_REVIEW')}
                                >
                                  Review
                                </Button>
                              ) : null}
                              {row.status !== 'CLOSED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `aefi-${row.id}`}
                                  onClick={() => void patchStatus(`/programs-plus/aefi/${row.id}/status`, `aefi-${row.id}`, 'CLOSED')}
                                >
                                  Close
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

              <Can anyOf="programsplus:manage:reporting">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Report AEFI</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="AEFI patient ID" value={aefiForm.patientId} onChange={(e) => setAefiForm({ ...aefiForm, patientId: e.target.value })} />
                    <Input label="AEFI vaccine code" value={aefiForm.vaccineCode} onChange={(e) => setAefiForm({ ...aefiForm, vaccineCode: e.target.value })} />
                    <Select label="AEFI severity" value={aefiForm.severity} onChange={(e) => setAefiForm({ ...aefiForm, severity: e.target.value })}>
                      {AEFI_SEVERITIES.map((s) => (
                        <option key={s} value={s}>
                          {s}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ margin: '10px 0' }}>
                    <Textarea aria-label="AEFI reaction" rows={2} value={aefiForm.reaction} onChange={(e) => setAefiForm({ ...aefiForm, reaction: e.target.value })} />
                  </div>
                  <Button
                    disabled={busy === 'aefi' || !aefiForm.vaccineCode.trim()}
                    onClick={() =>
                      void create(
                        '/programs-plus/aefi',
                        'aefi',
                        { patientId: aefiForm.patientId || null, vaccineCode: aefiForm.vaccineCode, severity: aefiForm.severity, reaction: aefiForm.reaction || null },
                        () => setAefiForm(emptyAefi),
                        'AEFI reported.',
                      )
                    }
                  >
                    Report AEFI
                  </Button>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="nppcd">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Hearing screening</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {nppcd.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No NPPCD screenings recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {nppcd.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{row.hearingScreening ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="programsplus:write:case">
                            {row.status === 'SCREENED' ? (
                              <Button
                                size="sm"
                                disabled={busy === `nppcd-${row.id}`}
                                onClick={() => void patchStatus(`/programs-plus/nppcd/${row.id}/status`, `nppcd-${row.id}`, 'REFERRED')}
                              >
                                Refer
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="programsplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record NPPCD screening</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="NPPCD patient ID" value={nppcdForm.patientId} onChange={(e) => setNppcdForm({ ...nppcdForm, patientId: e.target.value })} />
                    <Input label="Hearing screening" value={nppcdForm.hearingScreening} onChange={(e) => setNppcdForm({ ...nppcdForm, hearingScreening: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'nppcd'}
                      onClick={() =>
                        void create(
                          '/programs-plus/nppcd',
                          'nppcd',
                          { patientId: nppcdForm.patientId || null, hearingScreening: nppcdForm.hearingScreening || null },
                          () => setNppcdForm(emptyNppcd),
                          'NPPCD screening recorded.',
                        )
                      }
                    >
                      Record NPPCD screening
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="rare">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Disease</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {rare.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No rare disease cases enrolled.</TableCell>
                      </TableRow>
                    ) : null}
                    {rare.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{row.diseaseName}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="programsplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'ENROLLED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `rare-${row.id}`}
                                  onClick={() => void patchStatus(`/programs-plus/rare-disease/${row.id}/status`, `rare-${row.id}`, 'FOLLOW_UP')}
                                >
                                  Follow up
                                </Button>
                              ) : null}
                              {row.status !== 'CLOSED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `rare-${row.id}`}
                                  onClick={() => void patchStatus(`/programs-plus/rare-disease/${row.id}/status`, `rare-${row.id}`, 'CLOSED')}
                                >
                                  Close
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

              <Can anyOf="programsplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Enroll rare disease case</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Rare disease patient ID" value={rareForm.patientId} onChange={(e) => setRareForm({ ...rareForm, patientId: e.target.value })} />
                    <Input label="Rare disease name" value={rareForm.diseaseName} onChange={(e) => setRareForm({ ...rareForm, diseaseName: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'rare' || !rareForm.diseaseName.trim()}
                      onClick={() =>
                        void create(
                          '/programs-plus/rare-disease',
                          'rare',
                          { patientId: rareForm.patientId || null, diseaseName: rareForm.diseaseName },
                          () => setRareForm(emptyRare),
                          'Rare disease case enrolled.',
                        )
                      }
                    >
                      Enroll rare disease case
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="hwc">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>HWC code</TableHead>
                      <TableHead>Visit date</TableHead>
                      <TableHead>Services</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {hwc.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No HWC visits recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {hwc.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{row.hwcCode}</TableCell>
                        <TableCell>{row.visitDate}</TableCell>
                        <TableCell>{row.services ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="programsplus:write:case">
                            {row.status === 'COMPLETED' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `hwc-${row.id}`}
                                onClick={() => void patchStatus(`/programs-plus/hwc-visits/${row.id}/status`, `hwc-${row.id}`, 'REFERRED')}
                              >
                                Refer
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="programsplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record HWC visit</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="HWC patient ID" value={hwcForm.patientId} onChange={(e) => setHwcForm({ ...hwcForm, patientId: e.target.value })} />
                    <Input label="HWC code" value={hwcForm.hwcCode} onChange={(e) => setHwcForm({ ...hwcForm, hwcCode: e.target.value })} />
                    <Input label="HWC visit date" type="date" value={hwcForm.visitDate} onChange={(e) => setHwcForm({ ...hwcForm, visitDate: e.target.value })} />
                    <Input label="HWC services" value={hwcForm.services} onChange={(e) => setHwcForm({ ...hwcForm, services: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'hwc' || !hwcForm.hwcCode.trim() || !hwcForm.visitDate}
                      onClick={() =>
                        void create(
                          '/programs-plus/hwc-visits',
                          'hwc',
                          { patientId: hwcForm.patientId || null, hwcCode: hwcForm.hwcCode, visitDate: hwcForm.visitDate, services: hwcForm.services || null },
                          () => setHwcForm(emptyHwc),
                          'HWC visit recorded.',
                        )
                      }
                    >
                      Record HWC visit
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="nikshay">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Period</TableHead>
                      <TableHead>Nikshay ref</TableHead>
                      <TableHead>Submitted at</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {nikshay.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No Nikshay submissions recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {nikshay.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{row.period}</TableCell>
                        <TableCell>{row.nikshayRef ?? '-'}</TableCell>
                        <TableCell>{row.submittedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="programsplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `nik-${row.id}`}
                                  onClick={() => void patchStatus(`/programs-plus/nikshay/${row.id}/status`, `nik-${row.id}`, 'SUBMITTED')}
                                >
                                  Submit
                                </Button>
                              ) : null}
                              {row.status === 'SUBMITTED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `nik-${row.id}`}
                                  onClick={() => void patchStatus(`/programs-plus/nikshay/${row.id}/status`, `nik-${row.id}`, 'ACCEPTED')}
                                >
                                  Mark accepted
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

              <Can anyOf="programsplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create Nikshay submission</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Nikshay patient ID" value={nikshayForm.patientId} onChange={(e) => setNikshayForm({ ...nikshayForm, patientId: e.target.value })} />
                    <Input label="Nikshay period" value={nikshayForm.period} onChange={(e) => setNikshayForm({ ...nikshayForm, period: e.target.value })} />
                    <Input label="Nikshay reference" value={nikshayForm.nikshayRef} onChange={(e) => setNikshayForm({ ...nikshayForm, nikshayRef: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'nikshay' || !nikshayForm.period.trim()}
                      onClick={() =>
                        void create(
                          '/programs-plus/nikshay',
                          'nikshay',
                          { patientId: nikshayForm.patientId || null, period: nikshayForm.period, nikshayRef: nikshayForm.nikshayRef || null },
                          () => setNikshayForm(emptyNikshay),
                          'Nikshay submission created.',
                        )
                      }
                    >
                      Create Nikshay submission
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="telemanas">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Contact date</TableHead>
                      <TableHead>Outcome</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {telemanas.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No Tele-MANAS follow-ups planned.</TableCell>
                      </TableRow>
                    ) : null}
                    {telemanas.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{row.contactDate}</TableCell>
                        <TableCell>{row.outcome ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="programsplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PLANNED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `tel-${row.id}`}
                                  onClick={() => void patchStatus(`/programs-plus/telemanas-followup/${row.id}/status`, `tel-${row.id}`, 'CONTACTED')}
                                >
                                  Mark contacted
                                </Button>
                              ) : null}
                              {['PLANNED', 'CONTACTED'].includes(row.status) ? (
                                <>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `tel-${row.id}`}
                                    onClick={() => void patchStatus(`/programs-plus/telemanas-followup/${row.id}/status`, `tel-${row.id}`, 'COMPLETED')}
                                  >
                                    Complete
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `tel-${row.id}`}
                                    onClick={() => void patchStatus(`/programs-plus/telemanas-followup/${row.id}/status`, `tel-${row.id}`, 'LOST')}
                                  >
                                    Mark lost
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

              <Can anyOf="programsplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Plan Tele-MANAS follow-up</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Tele-MANAS patient ID" value={telemanasForm.patientId} onChange={(e) => setTelemanasForm({ ...telemanasForm, patientId: e.target.value })} />
                    <Input label="Tele-MANAS contact date" type="date" value={telemanasForm.contactDate} onChange={(e) => setTelemanasForm({ ...telemanasForm, contactDate: e.target.value })} />
                    <Input label="Tele-MANAS outcome" value={telemanasForm.outcome} onChange={(e) => setTelemanasForm({ ...telemanasForm, outcome: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'telemanas' || !telemanasForm.contactDate}
                      onClick={() =>
                        void create(
                          '/programs-plus/telemanas-followup',
                          'telemanas',
                          { patientId: telemanasForm.patientId || null, contactDate: telemanasForm.contactDate, outcome: telemanasForm.outcome || null },
                          () => setTelemanasForm(emptyTelemanas),
                          'Tele-MANAS follow-up planned.',
                        )
                      }
                    >
                      Plan Tele-MANAS follow-up
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="outbreak">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Disease</TableHead>
                      <TableHead>Location</TableHead>
                      <TableHead>Cases</TableHead>
                      <TableHead>Reported at</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {outbreaks.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No outbreak alerts recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {outbreaks.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.disease}</TableCell>
                        <TableCell>{row.location ?? '-'}</TableCell>
                        <TableCell>{row.casesCount}</TableCell>
                        <TableCell>{row.reportedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="programsplus:manage:reporting">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'OPEN' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `out-${row.id}`}
                                  onClick={() => void patchStatus(`/programs-plus/outbreak-alerts/${row.id}/status`, `out-${row.id}`, 'CONTAINED')}
                                >
                                  Contain
                                </Button>
                              ) : null}
                              {row.status !== 'CLOSED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `out-${row.id}`}
                                  onClick={() => void patchStatus(`/programs-plus/outbreak-alerts/${row.id}/status`, `out-${row.id}`, 'CLOSED')}
                                >
                                  Close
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

              <Can anyOf="programsplus:manage:reporting">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Open outbreak alert</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Outbreak disease" value={outbreakForm.disease} onChange={(e) => setOutbreakForm({ ...outbreakForm, disease: e.target.value })} />
                    <Input label="Outbreak location" value={outbreakForm.location} onChange={(e) => setOutbreakForm({ ...outbreakForm, location: e.target.value })} />
                    <Input label="Outbreak cases" value={outbreakForm.casesCount} onChange={(e) => setOutbreakForm({ ...outbreakForm, casesCount: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'outbreak' || !outbreakForm.disease.trim() || !outbreakForm.casesCount.trim()}
                      onClick={() =>
                        void create(
                          '/programs-plus/outbreak-alerts',
                          'outbreak',
                          { disease: outbreakForm.disease, location: outbreakForm.location || null, casesCount: Number(outbreakForm.casesCount) },
                          () => setOutbreakForm(emptyOutbreak),
                          'Outbreak alert opened.',
                        )
                      }
                    >
                      Open outbreak alert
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
