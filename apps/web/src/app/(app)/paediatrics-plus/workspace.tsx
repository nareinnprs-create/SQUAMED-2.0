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

const PICU_LEVELS = ['PICU', 'HDU', 'NICU'];
const MALNUTRITION_GRADES = ['SAM', 'MAM'];
const VITAMIN_A_TYPES = ['VITAMIN_A', 'ALBENDAZOLE'];

interface PicuAdmission {
  id: string;
  patientId: string | null;
  weightKg: number | null;
  picuLevel: string;
  status: string;
  admittedAt: string | null;
  dischargedAt: string | null;
}

interface ImnciCase {
  id: string;
  patientId: string;
  ageMonths: number;
  dangerSigns: string | null;
  classification: string | null;
  treatment: string | null;
  status: string;
  assessedAt: string | null;
}

interface MalnutritionCase {
  id: string;
  patientId: string;
  weightForHeight: string | null;
  grade: string;
  appetiteTest: string | null;
  status: string;
}

interface OrsZincRecord {
  id: string;
  patientId: string;
  dehydration: string | null;
  orsGiven: boolean;
  zincGiven: boolean;
  status: string;
  recordedAt: string | null;
}

interface VitaminARecord {
  id: string;
  patientId: string;
  doseType: string;
  dose: string | null;
  status: string;
  administeredAt: string | null;
}

interface UipSchedule {
  id: string;
  patientId: string;
  vaccineCode: string;
  dueDate: string;
  status: string;
  administeredAt: string | null;
}

interface AefiReport {
  id: string;
  patientId: string;
  vaccineCode: string;
  reaction: string | null;
  severity: string;
  status: string;
  reviewedBy: string | null;
  reviewedAt: string | null;
}

interface GrowthMeasurement {
  id: string;
  patientId: string;
  ageMonths: number;
  weightKg: number;
  heightCm: number | null;
  muacCm: number | null;
  status: string;
  recordedAt: string | null;
}

interface DoseOrder {
  id: string;
  patientId: string;
  drugName: string;
  weightKg: number;
  calculatedDose: string | null;
  maxDose: string | null;
  status: string;
  checkedBy: string | null;
  checkedAt: string | null;
}

interface SchoolScreening {
  id: string;
  patientId: string | null;
  schoolName: string | null;
  screeningType: string;
  result: string | null;
  status: string;
  screenedAt: string | null;
}

interface Summary {
  activePicu: number;
  referredImnci: number;
  enrolledMalnutrition: number;
  orsZincGiven: number;
  vitaminADue: number;
  uipDue: number;
  openAefi: number;
  growthRecorded: number;
  doseOrdersChecked: number;
  schoolReferred: number;
}

const emptyPicuForm = { patientId: '', weightKg: '', picuLevel: 'PICU' };
const emptyImnciForm = { patientId: '', ageMonths: '', dangerSigns: '', classification: '', treatment: '' };
const emptyMalnutritionForm = { patientId: '', weightForHeight: '', grade: 'SAM', appetiteTest: '' };
const emptyOrsForm = { patientId: '', dehydration: '', orsGiven: true, zincGiven: true };
const emptyVitaminAForm = { patientId: '', doseType: 'VITAMIN_A', dose: '' };
const emptyUipForm = { patientId: '', vaccineCode: '', dueDate: '' };
const emptyAefiForm = { patientId: '', vaccineCode: '', reaction: '', severity: 'MILD' };
const emptyGrowthForm = { patientId: '', ageMonths: '', weightKg: '', heightCm: '', muacCm: '' };
const emptyDoseForm = { patientId: '', drugName: '', weightKg: '', calculatedDose: '', maxDose: '', checkedBy: '' };
const emptySchoolForm = { patientId: '', schoolName: '', screeningType: '', result: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ADMITTED', 'COMPLETED', 'ENROLLED', 'GIVEN', 'ADMINISTERED', 'CHECKED', 'RECORDED', 'SCREENED', 'CLOSED', 'DISCHARGED'].includes(upper)) {
    return 'success';
  }
  if (['TRANSFERRED', 'REFERRED', 'MISSED', 'OVERRIDDEN'].includes(upper)) return 'critical';
  if (['DUE', 'FOLLOW_UP', 'REPORTED', 'UNDER_REVIEW'].includes(upper)) return 'warning';
  if (['REVIEWED'].includes(upper)) return 'information';
  return 'neutral';
}

export function PaedPlusWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('picu');
  const [picu, setPicu] = useState<PicuAdmission[]>([]);
  const [imnci, setImnci] = useState<ImnciCase[]>([]);
  const [malnutrition, setMalnutrition] = useState<MalnutritionCase[]>([]);
  const [orsZinc, setOrsZinc] = useState<OrsZincRecord[]>([]);
  const [vitaminA, setVitaminA] = useState<VitaminARecord[]>([]);
  const [uip, setUip] = useState<UipSchedule[]>([]);
  const [aefi, setAefi] = useState<AefiReport[]>([]);
  const [growth, setGrowth] = useState<GrowthMeasurement[]>([]);
  const [doseOrders, setDoseOrders] = useState<DoseOrder[]>([]);
  const [school, setSchool] = useState<SchoolScreening[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [overrideBy, setOverrideBy] = useState('');

  const [picuForm, setPicuForm] = useState(emptyPicuForm);
  const [imnciForm, setImnciForm] = useState(emptyImnciForm);
  const [malnutritionForm, setMalnutritionForm] = useState(emptyMalnutritionForm);
  const [orsForm, setOrsForm] = useState(emptyOrsForm);
  const [vitaminAForm, setVitaminAForm] = useState(emptyVitaminAForm);
  const [uipForm, setUipForm] = useState(emptyUipForm);
  const [aefiForm, setAefiForm] = useState(emptyAefiForm);
  const [growthForm, setGrowthForm] = useState(emptyGrowthForm);
  const [doseForm, setDoseForm] = useState(emptyDoseForm);
  const [schoolForm, setSchoolForm] = useState(emptySchoolForm);

  const load = useCallback(async () => {
    try {
      const [pi, im, ma, or, vi, ui, ae, gr, do_, sc, sum] = await Promise.all([
        apiFetch<PicuAdmission[]>('/paediatrics-plus/picu').catch(() => [] as PicuAdmission[]),
        apiFetch<ImnciCase[]>('/paediatrics-plus/imnci').catch(() => [] as ImnciCase[]),
        apiFetch<MalnutritionCase[]>('/paediatrics-plus/malnutrition').catch(() => [] as MalnutritionCase[]),
        apiFetch<OrsZincRecord[]>('/paediatrics-plus/ors-zinc').catch(() => [] as OrsZincRecord[]),
        apiFetch<VitaminARecord[]>('/paediatrics-plus/vitamin-a').catch(() => [] as VitaminARecord[]),
        apiFetch<UipSchedule[]>('/paediatrics-plus/uip').catch(() => [] as UipSchedule[]),
        apiFetch<AefiReport[]>('/paediatrics-plus/aefi').catch(() => [] as AefiReport[]),
        apiFetch<GrowthMeasurement[]>('/paediatrics-plus/growth').catch(() => [] as GrowthMeasurement[]),
        apiFetch<DoseOrder[]>('/paediatrics-plus/dose-orders').catch(() => [] as DoseOrder[]),
        apiFetch<SchoolScreening[]>('/paediatrics-plus/school-screening').catch(() => [] as SchoolScreening[]),
        apiFetch<Summary>('/paediatrics-plus/summary').catch(() => null),
      ]);
      setPicu(Array.isArray(pi) ? pi : []);
      setImnci(Array.isArray(im) ? im : []);
      setMalnutrition(Array.isArray(ma) ? ma : []);
      setOrsZinc(Array.isArray(or) ? or : []);
      setVitaminA(Array.isArray(vi) ? vi : []);
      setUip(Array.isArray(ui) ? ui : []);
      setAefi(Array.isArray(ae) ? ae : []);
      setGrowth(Array.isArray(gr) ? gr : []);
      setDoseOrders(Array.isArray(do_) ? do_ : []);
      setSchool(Array.isArray(sc) ? sc : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load paediatrics plus workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['paedplus'], load);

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

  async function createPicu() {
    const ok = await act('/paediatrics-plus/picu', 'picu', {
      patientId: picuForm.patientId || null,
      weightKg: picuForm.weightKg ? Number(picuForm.weightKg) : null,
      picuLevel: picuForm.picuLevel,
    });
    if (ok) {
      setPicuForm(emptyPicuForm);
      setNotice('PICU admission saved.');
    }
  }

  async function createImnci() {
    const ok = await act('/paediatrics-plus/imnci', 'imnci', {
      patientId: imnciForm.patientId,
      ageMonths: Number(imnciForm.ageMonths),
      dangerSigns: imnciForm.dangerSigns || null,
      classification: imnciForm.classification || null,
      treatment: imnciForm.treatment || null,
    });
    if (ok) {
      setImnciForm(emptyImnciForm);
      setNotice('IMNCI case saved.');
    }
  }

  async function createMalnutrition() {
    const ok = await act('/paediatrics-plus/malnutrition', 'malnutrition', {
      patientId: malnutritionForm.patientId,
      weightForHeight: malnutritionForm.weightForHeight || null,
      grade: malnutritionForm.grade,
      appetiteTest: malnutritionForm.appetiteTest || null,
    });
    if (ok) {
      setMalnutritionForm(emptyMalnutritionForm);
      setNotice('SAM/MAM case enrolled.');
    }
  }

  async function createOrsZinc() {
    const ok = await act('/paediatrics-plus/ors-zinc', 'ors', {
      patientId: orsForm.patientId,
      dehydration: orsForm.dehydration || null,
      orsGiven: orsForm.orsGiven,
      zincGiven: orsForm.zincGiven,
    });
    if (ok) {
      setOrsForm(emptyOrsForm);
      setNotice('ORS-zinc record saved.');
    }
  }

  async function createVitaminA() {
    const ok = await act('/paediatrics-plus/vitamin-a', 'vita', {
      patientId: vitaminAForm.patientId,
      doseType: vitaminAForm.doseType,
      dose: vitaminAForm.dose || null,
    });
    if (ok) {
      setVitaminAForm(emptyVitaminAForm);
      setNotice('Vitamin A/deworming dose scheduled.');
    }
  }

  async function createUip() {
    const ok = await act('/paediatrics-plus/uip', 'uip', {
      patientId: uipForm.patientId,
      vaccineCode: uipForm.vaccineCode,
      dueDate: uipForm.dueDate,
    });
    if (ok) {
      setUipForm(emptyUipForm);
      setNotice('UIP dose scheduled.');
    }
  }

  async function createAefi() {
    const ok = await act('/paediatrics-plus/aefi', 'aefi', {
      patientId: aefiForm.patientId,
      vaccineCode: aefiForm.vaccineCode,
      reaction: aefiForm.reaction || null,
      severity: aefiForm.severity,
    });
    if (ok) {
      setAefiForm(emptyAefiForm);
      setNotice('AEFI report submitted.');
    }
  }

  async function createGrowth() {
    const ok = await act('/paediatrics-plus/growth', 'growth', {
      patientId: growthForm.patientId,
      ageMonths: Number(growthForm.ageMonths),
      weightKg: Number(growthForm.weightKg),
      heightCm: growthForm.heightCm ? Number(growthForm.heightCm) : null,
      muacCm: growthForm.muacCm ? Number(growthForm.muacCm) : null,
    });
    if (ok) {
      setGrowthForm(emptyGrowthForm);
      setNotice('Growth measurement recorded.');
    }
  }

  async function createDoseOrder() {
    const ok = await act('/paediatrics-plus/dose-orders', 'dose', {
      patientId: doseForm.patientId,
      drugName: doseForm.drugName,
      weightKg: Number(doseForm.weightKg),
      calculatedDose: doseForm.calculatedDose || null,
      maxDose: doseForm.maxDose || null,
      checkedBy: doseForm.checkedBy || null,
    });
    if (ok) {
      setDoseForm(emptyDoseForm);
      setNotice('Paediatric dose order checked.');
    }
  }

  async function createSchoolScreening() {
    const ok = await act('/paediatrics-plus/school-screening', 'school', {
      patientId: schoolForm.patientId || null,
      schoolName: schoolForm.schoolName || null,
      screeningType: schoolForm.screeningType,
      result: schoolForm.result || null,
    });
    if (ok) {
      setSchoolForm(emptySchoolForm);
      setNotice('School screening recorded.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active PICU', value: String(summary.activePicu ?? 0) },
        { label: 'Referred IMNCI', value: String(summary.referredImnci ?? 0) },
        { label: 'Enrolled SAM/MAM', value: String(summary.enrolledMalnutrition ?? 0) },
        { label: 'ORS-zinc given', value: String(summary.orsZincGiven ?? 0) },
        { label: 'Vitamin A due', value: String(summary.vitaminADue ?? 0) },
        { label: 'UIP due', value: String(summary.uipDue ?? 0) },
        { label: 'Open AEFI', value: String(summary.openAefi ?? 0) },
        { label: 'Growth recorded', value: String(summary.growthRecorded ?? 0) },
        { label: 'Dose orders checked', value: String(summary.doseOrdersChecked ?? 0) },
        { label: 'School referred', value: String(summary.schoolReferred ?? 0) },
      ]
    : [];

  const patch = (base: string, id: string, body: Record<string, unknown>) =>
    act(`${base}/${id}/status`, `${base}-${id}`, body, 'PATCH');

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Paediatrics Plus')}
        description="PICU, IMNCI, SAM/MAM, ORS-zinc, Vitamin A/deworming, UIP immunization, AEFI, growth, paediatric dose checks and school health screening."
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
            <TabsTrigger value="picu">PICU</TabsTrigger>
            <TabsTrigger value="imnci">IMNCI</TabsTrigger>
            <TabsTrigger value="malnutrition">SAM-MAM</TabsTrigger>
            <TabsTrigger value="ors-zinc">ORS-zinc</TabsTrigger>
            <TabsTrigger value="vitamin-a">Vitamin A</TabsTrigger>
            <TabsTrigger value="uip">UIP</TabsTrigger>
            <TabsTrigger value="aefi">AEFI</TabsTrigger>
            <TabsTrigger value="growth">Growth</TabsTrigger>
            <TabsTrigger value="dose-orders">Dose orders</TabsTrigger>
            <TabsTrigger value="school">School screening</TabsTrigger>
          </TabsList>

          <TabsContent value="picu">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Level</TableHead>
                      <TableHead>Weight (kg)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Admitted at</TableHead>
                      <TableHead>Discharged at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {picu.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No PICU admissions recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {picu.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.picuLevel}</TableCell>
                        <TableCell>{row.weightKg ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.admittedAt ?? '-'}</TableCell>
                        <TableCell>{row.dischargedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="paedplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'ADMITTED' ? (
                                <>
                                  <Button size="sm" disabled={busy === `picu-${row.id}`} onClick={() => void patch('/paediatrics-plus/picu', row.id, { status: 'DISCHARGED' })}>
                                    Discharge
                                  </Button>
                                  <Button size="sm" variant="outline" disabled={busy === `picu-${row.id}`} onClick={() => void patch('/paediatrics-plus/picu', row.id, { status: 'TRANSFERRED' })}>
                                    Transfer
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

              <Can anyOf="paedplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Admit to PICU</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="PICU patient ID" value={picuForm.patientId} onChange={(e) => setPicuForm({ ...picuForm, patientId: e.target.value })} />
                      <Input label="PICU weight kg" value={picuForm.weightKg} onChange={(e) => setPicuForm({ ...picuForm, weightKg: e.target.value })} />
                      <Select label="PICU level" value={picuForm.picuLevel} onChange={(e) => setPicuForm({ ...picuForm, picuLevel: e.target.value })}>
                        {PICU_LEVELS.map((l) => (
                          <option key={l} value={l}>
                            {l}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button disabled={busy === 'picu' || !picuForm.patientId.trim()} onClick={() => void createPicu()}>
                        Admit patient
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="imnci">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Age (months)</TableHead>
                      <TableHead>Danger signs</TableHead>
                      <TableHead>Classification</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {imnci.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No IMNCI cases recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {imnci.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.ageMonths}</TableCell>
                        <TableCell>{row.dangerSigns ?? '-'}</TableCell>
                        <TableCell>{row.classification ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="paedplus:write:case">
                            {row.status === 'COMPLETED' ? (
                              <Button size="sm" disabled={busy === `/paediatrics-plus/imnci-${row.id}`} onClick={() => void patch('/paediatrics-plus/imnci', row.id, { status: 'REFERRED' })}>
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

              <Can anyOf="paedplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record IMNCI assessment</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="IMNCI patient ID" value={imnciForm.patientId} onChange={(e) => setImnciForm({ ...imnciForm, patientId: e.target.value })} />
                      <Input label="IMNCI age months" value={imnciForm.ageMonths} onChange={(e) => setImnciForm({ ...imnciForm, ageMonths: e.target.value })} />
                      <Input label="IMNCI classification" value={imnciForm.classification} onChange={(e) => setImnciForm({ ...imnciForm, classification: e.target.value })} />
                    </div>
                    <Input label="IMNCI danger signs" value={imnciForm.dangerSigns} onChange={(e) => setImnciForm({ ...imnciForm, dangerSigns: e.target.value })} />
                    <Textarea aria-label="IMNCI treatment" rows={2} value={imnciForm.treatment} onChange={(e) => setImnciForm({ ...imnciForm, treatment: e.target.value })} />
                    <div>
                      <Button
                        disabled={busy === 'imnci' || !imnciForm.patientId.trim() || !imnciForm.ageMonths.trim()}
                        onClick={() => void createImnci()}
                      >
                        Save IMNCI case
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="malnutrition">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Grade</TableHead>
                      <TableHead>Weight for height</TableHead>
                      <TableHead>Appetite test</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {malnutrition.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No SAM/MAM cases recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {malnutrition.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.grade}</TableCell>
                        <TableCell>{row.weightForHeight ?? '-'}</TableCell>
                        <TableCell>{row.appetiteTest ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="paedplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'ENROLLED' ? (
                                <Button size="sm" variant="outline" disabled={busy === `/paediatrics-plus/malnutrition-${row.id}`} onClick={() => void patch('/paediatrics-plus/malnutrition', row.id, { status: 'FOLLOW_UP' })}>
                                  Follow-up
                                </Button>
                              ) : null}
                              {['ENROLLED', 'FOLLOW_UP'].includes(row.status) ? (
                                <Button size="sm" disabled={busy === `/paediatrics-plus/malnutrition-${row.id}`} onClick={() => void patch('/paediatrics-plus/malnutrition', row.id, { status: 'DISCHARGED' })}>
                                  Discharge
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

              <Can anyOf="paedplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Enroll SAM/MAM case</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="SAM/MAM patient ID" value={malnutritionForm.patientId} onChange={(e) => setMalnutritionForm({ ...malnutritionForm, patientId: e.target.value })} />
                    <Select label="SAM/MAM grade" value={malnutritionForm.grade} onChange={(e) => setMalnutritionForm({ ...malnutritionForm, grade: e.target.value })}>
                      {MALNUTRITION_GRADES.map((g) => (
                        <option key={g} value={g}>
                          {g}
                        </option>
                      ))}
                    </Select>
                    <Input label="Weight for height" value={malnutritionForm.weightForHeight} onChange={(e) => setMalnutritionForm({ ...malnutritionForm, weightForHeight: e.target.value })} />
                    <Input label="Appetite test" value={malnutritionForm.appetiteTest} onChange={(e) => setMalnutritionForm({ ...malnutritionForm, appetiteTest: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'malnutrition' || !malnutritionForm.patientId.trim()} onClick={() => void createMalnutrition()}>
                      Enroll case
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="ors-zinc">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Dehydration</TableHead>
                      <TableHead>ORS given</TableHead>
                      <TableHead>Zinc given</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {orsZinc.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No ORS-zinc records.</TableCell>
                      </TableRow>
                    ) : null}
                    {orsZinc.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.dehydration ?? '-'}</TableCell>
                        <TableCell>{row.orsGiven ? 'Yes' : 'No'}</TableCell>
                        <TableCell>{row.zincGiven ? 'Yes' : 'No'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="paedplus:write:case">
                            {row.status === 'GIVEN' ? (
                              <Button size="sm" variant="outline" disabled={busy === `/paediatrics-plus/ors-zinc-${row.id}`} onClick={() => void patch('/paediatrics-plus/ors-zinc', row.id, { status: 'REFERRED' })}>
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

              <Can anyOf="paedplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record ORS-zinc</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="ORS patient ID" value={orsForm.patientId} onChange={(e) => setOrsForm({ ...orsForm, patientId: e.target.value })} />
                    <Input label="Dehydration" value={orsForm.dehydration} onChange={(e) => setOrsForm({ ...orsForm, dehydration: e.target.value })} />
                  </div>
                  <div style={{ display: 'flex', gap: 16, flexWrap: 'wrap', margin: '10px 0' }}>
                    <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                      <input type="checkbox" checked={orsForm.orsGiven} onChange={(e) => setOrsForm({ ...orsForm, orsGiven: e.target.checked })} />
                      ORS given
                    </label>
                    <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                      <input type="checkbox" checked={orsForm.zincGiven} onChange={(e) => setOrsForm({ ...orsForm, zincGiven: e.target.checked })} />
                      Zinc given
                    </label>
                  </div>
                  <Button disabled={busy === 'ors' || !orsForm.patientId.trim()} onClick={() => void createOrsZinc()}>
                    Save ORS-zinc
                  </Button>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="vitamin-a">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Dose type</TableHead>
                      <TableHead>Dose</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Administered at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {vitaminA.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No vitamin A/deworming doses.</TableCell>
                      </TableRow>
                    ) : null}
                    {vitaminA.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.doseType}</TableCell>
                        <TableCell>{row.dose ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.administeredAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="paedplus:write:case">
                            {row.status === 'DUE' ? (
                              <Button size="sm" disabled={busy === `/paediatrics-plus/vitamin-a-${row.id}`} onClick={() => void patch('/paediatrics-plus/vitamin-a', row.id, { status: 'ADMINISTERED' })}>
                                Administer
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="paedplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Schedule vitamin A/deworming</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Vitamin A patient ID" value={vitaminAForm.patientId} onChange={(e) => setVitaminAForm({ ...vitaminAForm, patientId: e.target.value })} />
                    <Select label="Dose type" value={vitaminAForm.doseType} onChange={(e) => setVitaminAForm({ ...vitaminAForm, doseType: e.target.value })}>
                      {VITAMIN_A_TYPES.map((d) => (
                        <option key={d} value={d}>
                          {d}
                        </option>
                      ))}
                    </Select>
                    <Input label="Vitamin A dose" value={vitaminAForm.dose} onChange={(e) => setVitaminAForm({ ...vitaminAForm, dose: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'vita' || !vitaminAForm.patientId.trim()} onClick={() => void createVitaminA()}>
                      Schedule dose
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="uip">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Vaccine</TableHead>
                      <TableHead>Due date</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Administered at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {uip.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No UIP immunizations scheduled.</TableCell>
                      </TableRow>
                    ) : null}
                    {uip.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.vaccineCode}</TableCell>
                        <TableCell>{row.dueDate}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.administeredAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="paedplus:manage:uip">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DUE' ? (
                                <>
                                  <Button size="sm" disabled={busy === `/paediatrics-plus/uip-${row.id}`} onClick={() => void patch('/paediatrics-plus/uip', row.id, { status: 'ADMINISTERED' })}>
                                    Administer
                                  </Button>
                                  <Button size="sm" variant="outline" disabled={busy === `/paediatrics-plus/uip-${row.id}`} onClick={() => void patch('/paediatrics-plus/uip', row.id, { status: 'MISSED' })}>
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

              <Can anyOf="paedplus:manage:uip">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Schedule UIP vaccine</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="UIP patient ID" value={uipForm.patientId} onChange={(e) => setUipForm({ ...uipForm, patientId: e.target.value })} />
                    <Input label="Vaccine code" value={uipForm.vaccineCode} onChange={(e) => setUipForm({ ...uipForm, vaccineCode: e.target.value })} />
                    <Input label="UIP due date" type="date" value={uipForm.dueDate} onChange={(e) => setUipForm({ ...uipForm, dueDate: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'uip' || !uipForm.patientId.trim() || !uipForm.vaccineCode.trim() || !uipForm.dueDate} onClick={() => void createUip()}>
                      Schedule vaccine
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
                      <TableHead>Reaction</TableHead>
                      <TableHead>Severity</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Reviewed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {aefi.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No AEFI reports.</TableCell>
                      </TableRow>
                    ) : null}
                    {aefi.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.vaccineCode}</TableCell>
                        <TableCell>{row.reaction ?? '-'}</TableCell>
                        <TableCell>{row.severity}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.reviewedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="paedplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'REPORTED' ? (
                                <Button size="sm" variant="outline" disabled={busy === `/paediatrics-plus/aefi-${row.id}`} onClick={() => void patch('/paediatrics-plus/aefi', row.id, { status: 'UNDER_REVIEW' })}>
                                  Review
                                </Button>
                              ) : null}
                              {['REPORTED', 'UNDER_REVIEW'].includes(row.status) ? (
                                <Button size="sm" disabled={busy === `/paediatrics-plus/aefi-${row.id}`} onClick={() => void patch('/paediatrics-plus/aefi', row.id, { status: 'CLOSED' })}>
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

              <Can anyOf="paedplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Report AEFI</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="AEFI patient ID" value={aefiForm.patientId} onChange={(e) => setAefiForm({ ...aefiForm, patientId: e.target.value })} />
                      <Input label="AEFI vaccine code" value={aefiForm.vaccineCode} onChange={(e) => setAefiForm({ ...aefiForm, vaccineCode: e.target.value })} />
                      <Input label="AEFI severity" value={aefiForm.severity} onChange={(e) => setAefiForm({ ...aefiForm, severity: e.target.value })} />
                    </div>
                    <Input label="AEFI reaction" value={aefiForm.reaction} onChange={(e) => setAefiForm({ ...aefiForm, reaction: e.target.value })} />
                    <div>
                      <Button
                        disabled={busy === 'aefi' || !aefiForm.patientId.trim() || !aefiForm.vaccineCode.trim() || !aefiForm.severity.trim()}
                        onClick={() => void createAefi()}
                      >
                        Report AEFI
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="growth">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Age (months)</TableHead>
                      <TableHead>Weight (kg)</TableHead>
                      <TableHead>Height (cm)</TableHead>
                      <TableHead>MUAC (cm)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {growth.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No growth measurements recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {growth.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.ageMonths}</TableCell>
                        <TableCell>{row.weightKg}</TableCell>
                        <TableCell>{row.heightCm ?? '-'}</TableCell>
                        <TableCell>{row.muacCm ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="paedplus:write:case">
                            {row.status === 'RECORDED' ? (
                              <Button size="sm" disabled={busy === `/paediatrics-plus/growth-${row.id}`} onClick={() => void patch('/paediatrics-plus/growth', row.id, { status: 'REVIEWED' })}>
                                Review
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="paedplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record growth</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Growth patient ID" value={growthForm.patientId} onChange={(e) => setGrowthForm({ ...growthForm, patientId: e.target.value })} />
                    <Input label="Growth age months" value={growthForm.ageMonths} onChange={(e) => setGrowthForm({ ...growthForm, ageMonths: e.target.value })} />
                    <Input label="Growth weight kg" value={growthForm.weightKg} onChange={(e) => setGrowthForm({ ...growthForm, weightKg: e.target.value })} />
                    <Input label="Growth height cm" value={growthForm.heightCm} onChange={(e) => setGrowthForm({ ...growthForm, heightCm: e.target.value })} />
                    <Input label="Growth MUAC cm" value={growthForm.muacCm} onChange={(e) => setGrowthForm({ ...growthForm, muacCm: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'growth' || !growthForm.patientId.trim() || !growthForm.ageMonths.trim() || !growthForm.weightKg.trim()}
                      onClick={() => void createGrowth()}
                    >
                      Record growth
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="dose-orders">
            <Stack gap={16}>
              <ContentPanel>
                <Input label="Dose override checker ID" value={overrideBy} onChange={(e) => setOverrideBy(e.target.value)} />
              </ContentPanel>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Drug</TableHead>
                      <TableHead>Weight (kg)</TableHead>
                      <TableHead>Calculated dose</TableHead>
                      <TableHead>Max dose</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {doseOrders.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No paediatric dose orders.</TableCell>
                      </TableRow>
                    ) : null}
                    {doseOrders.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.drugName}</TableCell>
                        <TableCell>{row.weightKg}</TableCell>
                        <TableCell>{row.calculatedDose ?? '-'}</TableCell>
                        <TableCell>{row.maxDose ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="paedplus:write:case">
                            {row.status === 'CHECKED' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `/paediatrics-plus/dose-orders-${row.id}` || !overrideBy.trim()}
                                onClick={() => void patch('/paediatrics-plus/dose-orders', row.id, { status: 'OVERRIDDEN', checkedBy: overrideBy.trim() })}
                              >
                                Override
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="paedplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Check paediatric dose</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Dose patient ID" value={doseForm.patientId} onChange={(e) => setDoseForm({ ...doseForm, patientId: e.target.value })} />
                      <Input label="Dose drug name" value={doseForm.drugName} onChange={(e) => setDoseForm({ ...doseForm, drugName: e.target.value })} />
                      <Input label="Dose weight kg" value={doseForm.weightKg} onChange={(e) => setDoseForm({ ...doseForm, weightKg: e.target.value })} />
                      <Input label="Calculated dose" value={doseForm.calculatedDose} onChange={(e) => setDoseForm({ ...doseForm, calculatedDose: e.target.value })} />
                      <Input label="Maximum dose" value={doseForm.maxDose} onChange={(e) => setDoseForm({ ...doseForm, maxDose: e.target.value })} />
                      <Input label="Checked by" value={doseForm.checkedBy} onChange={(e) => setDoseForm({ ...doseForm, checkedBy: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'dose' || !doseForm.patientId.trim() || !doseForm.drugName.trim() || !doseForm.weightKg.trim()}
                        onClick={() => void createDoseOrder()}
                      >
                        Save dose check
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="school">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>School</TableHead>
                      <TableHead>Screening type</TableHead>
                      <TableHead>Result</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Screened at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {school.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No school health screenings.</TableCell>
                      </TableRow>
                    ) : null}
                    {school.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.schoolName ?? '-'}</TableCell>
                        <TableCell>{row.screeningType}</TableCell>
                        <TableCell>{row.result ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.screenedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="paedplus:write:case">
                            {row.status === 'SCREENED' ? (
                              <Button size="sm" variant="outline" disabled={busy === `/paediatrics-plus/school-screening-${row.id}`} onClick={() => void patch('/paediatrics-plus/school-screening', row.id, { status: 'REFERRED' })}>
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

              <Can anyOf="paedplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record school screening</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="School screening patient ID" value={schoolForm.patientId} onChange={(e) => setSchoolForm({ ...schoolForm, patientId: e.target.value })} />
                    <Input label="School name" value={schoolForm.schoolName} onChange={(e) => setSchoolForm({ ...schoolForm, schoolName: e.target.value })} />
                    <Input label="Screening type" value={schoolForm.screeningType} onChange={(e) => setSchoolForm({ ...schoolForm, screeningType: e.target.value })} />
                    <Input label="Screening result" value={schoolForm.result} onChange={(e) => setSchoolForm({ ...schoolForm, result: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'school' || !schoolForm.screeningType.trim()} onClick={() => void createSchoolScreening()}>
                      Save screening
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
