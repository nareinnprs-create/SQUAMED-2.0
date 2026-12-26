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

const REFERRAL_PRIORITIES = ['ROUTINE', 'URGENT', 'STAT'];
const VISIT_STATUSES = ['COMPLETED', 'FOLLOW_UP', 'REFERRED'];

interface Clinic {
  id: string;
  code: string;
  name: string;
  department: string;
  headDoctor: string | null;
  room: string | null;
  scheduleSummary: string | null;
  active: boolean;
}

interface Referral {
  id: string;
  patientId: string;
  fromDepartment: string | null;
  toSpecialty: string;
  reason: string | null;
  priority: string;
  status: string;
  referredAt: string | null;
  acceptedAt: string | null;
}

interface Protocol {
  id: string;
  specialtyCode: string;
  protocolCode: string;
  title: string;
  version: string;
  summary: string | null;
  status: string;
  approvedAt: string | null;
}

interface Visit {
  id: string;
  patientId: string;
  specialtyCode: string;
  visitDate: string;
  chiefComplaint: string | null;
  assessment: string | null;
  plan: string | null;
  followUpDate: string | null;
  status: string;
}

interface CarePlan {
  id: string;
  patientId: string;
  conditionName: string;
  goals: string | null;
  medications: string | null;
  monitoringPlan: string | null;
  nextReviewDate: string | null;
  status: string;
}

interface RegistryEntry {
  id: string;
  patientId: string;
  registryCode: string;
  specialtyCode: string | null;
  enrollmentDate: string;
  dataSummary: string | null;
  status: string;
}

interface Summary {
  activeClinics: number;
  pendingReferrals: number;
  activeProtocols: number;
  completedVisits: number;
  activeCarePlans: number;
  enrolledRegistries: number;
}

const emptyClinicForm = {
  code: '',
  name: '',
  department: '',
  headDoctor: '',
  room: '',
  scheduleSummary: '',
};
const emptyReferralForm = {
  patientId: '',
  fromDepartment: '',
  toSpecialty: '',
  reason: '',
  priority: 'ROUTINE',
};
const emptyProtocolForm = {
  specialtyCode: '',
  protocolCode: '',
  title: '',
  version: '1.0',
  summary: '',
};
const emptyVisitForm = {
  patientId: '',
  specialtyCode: '',
  visitDate: '',
  chiefComplaint: '',
  assessment: '',
  plan: '',
  followUpDate: '',
  status: 'COMPLETED',
};
const emptyCarePlanForm = {
  patientId: '',
  conditionName: '',
  goals: '',
  medications: '',
  monitoringPlan: '',
  nextReviewDate: '',
};
const emptyRegistryForm = {
  patientId: '',
  registryCode: '',
  specialtyCode: '',
  enrollmentDate: '',
  dataSummary: '',
};

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACCEPTED', 'ACTIVE', 'COMPLETED', 'ENROLLED'].includes(upper)) return 'success';
  if (['CANCELLED', 'RETIRED', 'CLOSED'].includes(upper)) return 'critical';
  if (['REFERRED', 'DRAFT', 'ON_HOLD'].includes(upper)) return 'warning';
  if (['SCHEDULED', 'FOLLOW_UP'].includes(upper)) return 'information';
  return 'neutral';
}

export function SpecialtyOpsWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('clinics');
  const [clinics, setClinics] = useState<Clinic[]>([]);
  const [referrals, setReferrals] = useState<Referral[]>([]);
  const [protocols, setProtocols] = useState<Protocol[]>([]);
  const [visits, setVisits] = useState<Visit[]>([]);
  const [carePlans, setCarePlans] = useState<CarePlan[]>([]);
  const [registry, setRegistry] = useState<RegistryEntry[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [clinicForm, setClinicForm] = useState(emptyClinicForm);
  const [referralForm, setReferralForm] = useState(emptyReferralForm);
  const [protocolForm, setProtocolForm] = useState(emptyProtocolForm);
  const [visitForm, setVisitForm] = useState(emptyVisitForm);
  const [carePlanForm, setCarePlanForm] = useState(emptyCarePlanForm);
  const [registryForm, setRegistryForm] = useState(emptyRegistryForm);

  const load = useCallback(async () => {
    try {
      const [cl, ref, prot, vis, cp, reg, sum] = await Promise.all([
        apiFetch<Clinic[]>('/specialty-ops/clinics').catch(() => [] as Clinic[]),
        apiFetch<Referral[]>('/specialty-ops/referrals').catch(() => [] as Referral[]),
        apiFetch<Protocol[]>('/specialty-ops/protocols').catch(() => [] as Protocol[]),
        apiFetch<Visit[]>('/specialty-ops/visits').catch(() => [] as Visit[]),
        apiFetch<CarePlan[]>('/specialty-ops/care-plans').catch(() => [] as CarePlan[]),
        apiFetch<RegistryEntry[]>('/specialty-ops/registry').catch(() => [] as RegistryEntry[]),
        apiFetch<Summary>('/specialty-ops/summary').catch(() => null),
      ]);
      setClinics(Array.isArray(cl) ? cl : []);
      setReferrals(Array.isArray(ref) ? ref : []);
      setProtocols(Array.isArray(prot) ? prot : []);
      setVisits(Array.isArray(vis) ? vis : []);
      setCarePlans(Array.isArray(cp) ? cp : []);
      setRegistry(Array.isArray(reg) ? reg : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load specialty clinics workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['specialtyops'], load);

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

  async function createClinic() {
    const ok = await act('/specialty-ops/clinics', 'clinic', {
      code: clinicForm.code,
      name: clinicForm.name,
      department: clinicForm.department,
      headDoctor: clinicForm.headDoctor || null,
      room: clinicForm.room || null,
      scheduleSummary: clinicForm.scheduleSummary || null,
    });
    if (ok) {
      setClinicForm(emptyClinicForm);
      setNotice('Clinic created.');
    }
  }

  async function createReferral() {
    const ok = await act('/specialty-ops/referrals', 'referral', {
      patientId: referralForm.patientId,
      fromDepartment: referralForm.fromDepartment || null,
      toSpecialty: referralForm.toSpecialty,
      reason: referralForm.reason || null,
      priority: referralForm.priority,
    });
    if (ok) {
      setReferralForm(emptyReferralForm);
      setNotice('Referral created.');
    }
  }

  async function createProtocol() {
    const ok = await act('/specialty-ops/protocols', 'protocol', {
      specialtyCode: protocolForm.specialtyCode,
      protocolCode: protocolForm.protocolCode,
      title: protocolForm.title,
      version: protocolForm.version,
      summary: protocolForm.summary || null,
    });
    if (ok) {
      setProtocolForm(emptyProtocolForm);
      setNotice('Protocol created.');
    }
  }

  async function createVisit() {
    const ok = await act('/specialty-ops/visits', 'visit', {
      patientId: visitForm.patientId,
      specialtyCode: visitForm.specialtyCode,
      visitDate: visitForm.visitDate,
      chiefComplaint: visitForm.chiefComplaint || null,
      assessment: visitForm.assessment || null,
      plan: visitForm.plan || null,
      followUpDate: visitForm.followUpDate || null,
      status: visitForm.status,
    });
    if (ok) {
      setVisitForm(emptyVisitForm);
      setNotice('Visit recorded.');
    }
  }

  async function createCarePlan() {
    const ok = await act('/specialty-ops/care-plans', 'care-plan', {
      patientId: carePlanForm.patientId,
      conditionName: carePlanForm.conditionName,
      goals: carePlanForm.goals || null,
      medications: carePlanForm.medications || null,
      monitoringPlan: carePlanForm.monitoringPlan || null,
      nextReviewDate: carePlanForm.nextReviewDate || null,
    });
    if (ok) {
      setCarePlanForm(emptyCarePlanForm);
      setNotice('Care plan created.');
    }
  }

  async function createRegistryEntry() {
    const ok = await act('/specialty-ops/registry', 'registry', {
      patientId: registryForm.patientId,
      registryCode: registryForm.registryCode,
      specialtyCode: registryForm.specialtyCode || null,
      enrollmentDate: registryForm.enrollmentDate || null,
      dataSummary: registryForm.dataSummary || null,
    });
    if (ok) {
      setRegistryForm(emptyRegistryForm);
      setNotice('Registry entry created.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active clinics', value: String(summary.activeClinics ?? 0) },
        { label: 'Pending referrals', value: String(summary.pendingReferrals ?? 0) },
        { label: 'Active protocols', value: String(summary.activeProtocols ?? 0) },
        { label: 'Completed visits', value: String(summary.completedVisits ?? 0) },
        { label: 'Active care plans', value: String(summary.activeCarePlans ?? 0) },
        { label: 'Enrolled registries', value: String(summary.enrolledRegistries ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Specialty Clinics & Chronic Care')}
        description="Specialty clinics, referrals, clinical protocols, visits, chronic care plans and patient registries."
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
            <TabsTrigger value="clinics">Clinics</TabsTrigger>
            <TabsTrigger value="referrals">Referrals</TabsTrigger>
            <TabsTrigger value="protocols">Protocols</TabsTrigger>
            <TabsTrigger value="visits">Visits</TabsTrigger>
            <TabsTrigger value="care-plans">Care plans</TabsTrigger>
            <TabsTrigger value="registries">Registries</TabsTrigger>
          </TabsList>

          <TabsContent value="clinics">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Department</TableHead>
                      <TableHead>Head doctor</TableHead>
                      <TableHead>Room</TableHead>
                      <TableHead>Schedule</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {clinics.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No specialty clinics configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {clinics.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.code}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.department}</TableCell>
                        <TableCell>{row.headDoctor ?? '-'}</TableCell>
                        <TableCell>{row.room ?? '-'}</TableCell>
                        <TableCell>{row.scheduleSummary ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={row.active ? 'success' : 'critical'}>{row.active ? 'ACTIVE' : 'INACTIVE'}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="specialtyops:write:case">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `clinic-${row.id}`}
                              onClick={() =>
                                void act(`/specialty-ops/clinics/${row.id}/status`, `clinic-${row.id}`, { active: !row.active }, 'PATCH')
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

              <Can anyOf="specialtyops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New specialty clinic</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Clinic code" value={clinicForm.code} onChange={(e) => setClinicForm({ ...clinicForm, code: e.target.value })} />
                      <Input label="Clinic name" value={clinicForm.name} onChange={(e) => setClinicForm({ ...clinicForm, name: e.target.value })} />
                      <Input label="Clinic department" value={clinicForm.department} onChange={(e) => setClinicForm({ ...clinicForm, department: e.target.value })} />
                      <Input label="Head doctor" value={clinicForm.headDoctor} onChange={(e) => setClinicForm({ ...clinicForm, headDoctor: e.target.value })} />
                      <Input label="Room" value={clinicForm.room} onChange={(e) => setClinicForm({ ...clinicForm, room: e.target.value })} />
                      <Input
                        label="Schedule summary"
                        value={clinicForm.scheduleSummary}
                        onChange={(e) => setClinicForm({ ...clinicForm, scheduleSummary: e.target.value })}
                      />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'clinic' || !clinicForm.code.trim() || !clinicForm.name.trim() || !clinicForm.department.trim()}
                        onClick={() => void createClinic()}
                      >
                        Create clinic
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="referrals">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>From</TableHead>
                      <TableHead>To specialty</TableHead>
                      <TableHead>Priority</TableHead>
                      <TableHead>Reason</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {referrals.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No referrals recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {referrals.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.fromDepartment ?? '-'}</TableCell>
                        <TableCell>{row.toSpecialty}</TableCell>
                        <TableCell>{row.priority}</TableCell>
                        <TableCell>{row.reason ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="specialtyops:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'REFERRED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `ref-${row.id}`}
                                  onClick={() => void act(`/specialty-ops/referrals/${row.id}/status`, `ref-${row.id}`, { status: 'ACCEPTED' }, 'PATCH')}
                                >
                                  Accept
                                </Button>
                              ) : null}
                              {row.status === 'ACCEPTED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `ref-${row.id}`}
                                  onClick={() => void act(`/specialty-ops/referrals/${row.id}/status`, `ref-${row.id}`, { status: 'SCHEDULED' }, 'PATCH')}
                                >
                                  Schedule
                                </Button>
                              ) : null}
                              {['REFERRED', 'ACCEPTED', 'SCHEDULED'].includes(row.status) ? (
                                <>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `ref-${row.id}`}
                                    onClick={() => void act(`/specialty-ops/referrals/${row.id}/status`, `ref-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                  >
                                    Complete
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `ref-${row.id}`}
                                    onClick={() => void act(`/specialty-ops/referrals/${row.id}/status`, `ref-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
                                  >
                                    Cancel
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

              <Can anyOf="specialtyops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New referral</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Referral patient ID" value={referralForm.patientId} onChange={(e) => setReferralForm({ ...referralForm, patientId: e.target.value })} />
                      <Input label="From department" value={referralForm.fromDepartment} onChange={(e) => setReferralForm({ ...referralForm, fromDepartment: e.target.value })} />
                      <Input label="To specialty" value={referralForm.toSpecialty} onChange={(e) => setReferralForm({ ...referralForm, toSpecialty: e.target.value })} />
                      <Select label="Referral priority" value={referralForm.priority} onChange={(e) => setReferralForm({ ...referralForm, priority: e.target.value })}>
                        {REFERRAL_PRIORITIES.map((p) => (
                          <option key={p} value={p}>
                            {p}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <Textarea
                      aria-label="Referral reason"
                      rows={2}
                      value={referralForm.reason}
                      onChange={(e) => setReferralForm({ ...referralForm, reason: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'referral' || !referralForm.patientId.trim() || !referralForm.toSpecialty.trim()}
                        onClick={() => void createReferral()}
                      >
                        Create referral
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="protocols">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Specialty</TableHead>
                      <TableHead>Protocol code</TableHead>
                      <TableHead>Title</TableHead>
                      <TableHead>Version</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {protocols.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No protocols recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {protocols.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.specialtyCode}</TableCell>
                        <TableCell>{row.protocolCode}</TableCell>
                        <TableCell>{row.title}</TableCell>
                        <TableCell>{row.version}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="specialtyops:manage:protocol">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `prot-${row.id}`}
                                  onClick={() => void act(`/specialty-ops/protocols/${row.id}/status`, `prot-${row.id}`, { status: 'ACTIVE' }, 'PATCH')}
                                >
                                  Activate
                                </Button>
                              ) : null}
                              {row.status !== 'RETIRED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `prot-${row.id}`}
                                  onClick={() => void act(`/specialty-ops/protocols/${row.id}/status`, `prot-${row.id}`, { status: 'RETIRED' }, 'PATCH')}
                                >
                                  Retire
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

              <Can anyOf="specialtyops:manage:protocol">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New protocol</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Protocol specialty" value={protocolForm.specialtyCode} onChange={(e) => setProtocolForm({ ...protocolForm, specialtyCode: e.target.value })} />
                      <Input label="Protocol code" value={protocolForm.protocolCode} onChange={(e) => setProtocolForm({ ...protocolForm, protocolCode: e.target.value })} />
                      <Input label="Protocol title" value={protocolForm.title} onChange={(e) => setProtocolForm({ ...protocolForm, title: e.target.value })} />
                      <Input label="Protocol version" value={protocolForm.version} onChange={(e) => setProtocolForm({ ...protocolForm, version: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Protocol summary"
                      rows={2}
                      value={protocolForm.summary}
                      onChange={(e) => setProtocolForm({ ...protocolForm, summary: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={
                          busy === 'protocol' ||
                          !protocolForm.specialtyCode.trim() ||
                          !protocolForm.protocolCode.trim() ||
                          !protocolForm.title.trim() ||
                          !protocolForm.version.trim()
                        }
                        onClick={() => void createProtocol()}
                      >
                        Create protocol
                      </Button>
                    </div>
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
                      <TableHead>Specialty</TableHead>
                      <TableHead>Visit date</TableHead>
                      <TableHead>Chief complaint</TableHead>
                      <TableHead>Follow-up</TableHead>
                      <TableHead>Status</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {visits.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No specialty visits recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {visits.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.specialtyCode}</TableCell>
                        <TableCell>{row.visitDate}</TableCell>
                        <TableCell>{row.chiefComplaint ?? '-'}</TableCell>
                        <TableCell>{row.followUpDate ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="specialtyops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record visit</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Visit patient ID" value={visitForm.patientId} onChange={(e) => setVisitForm({ ...visitForm, patientId: e.target.value })} />
                      <Input label="Visit specialty" value={visitForm.specialtyCode} onChange={(e) => setVisitForm({ ...visitForm, specialtyCode: e.target.value })} />
                      <Input
                        label="Visit date"
                        type="date"
                        value={visitForm.visitDate}
                        onChange={(e) => setVisitForm({ ...visitForm, visitDate: e.target.value })}
                      />
                      <Input
                        label="Follow-up date"
                        type="date"
                        value={visitForm.followUpDate}
                        onChange={(e) => setVisitForm({ ...visitForm, followUpDate: e.target.value })}
                      />
                      <Select label="Visit status" value={visitForm.status} onChange={(e) => setVisitForm({ ...visitForm, status: e.target.value })}>
                        {VISIT_STATUSES.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <Textarea
                      aria-label="Chief complaint"
                      rows={2}
                      value={visitForm.chiefComplaint}
                      onChange={(e) => setVisitForm({ ...visitForm, chiefComplaint: e.target.value })}
                    />
                    <Textarea
                      aria-label="Assessment"
                      rows={2}
                      value={visitForm.assessment}
                      onChange={(e) => setVisitForm({ ...visitForm, assessment: e.target.value })}
                    />
                    <Textarea
                      aria-label="Plan"
                      rows={2}
                      value={visitForm.plan}
                      onChange={(e) => setVisitForm({ ...visitForm, plan: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'visit' || !visitForm.patientId.trim() || !visitForm.specialtyCode.trim() || !visitForm.visitDate}
                        onClick={() => void createVisit()}
                      >
                        Record visit
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="care-plans">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Condition</TableHead>
                      <TableHead>Goals</TableHead>
                      <TableHead>Next review</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {carePlans.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No chronic care plans recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {carePlans.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.conditionName}</TableCell>
                        <TableCell>{row.goals ?? '-'}</TableCell>
                        <TableCell>{row.nextReviewDate ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="specialtyops:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'ACTIVE' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `cp-${row.id}`}
                                  onClick={() => void act(`/specialty-ops/care-plans/${row.id}/status`, `cp-${row.id}`, { status: 'ON_HOLD' }, 'PATCH')}
                                >
                                  Hold
                                </Button>
                              ) : null}
                              {row.status === 'ON_HOLD' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `cp-${row.id}`}
                                  onClick={() => void act(`/specialty-ops/care-plans/${row.id}/status`, `cp-${row.id}`, { status: 'ACTIVE' }, 'PATCH')}
                                >
                                  Resume
                                </Button>
                              ) : null}
                              {row.status !== 'CLOSED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `cp-${row.id}`}
                                  onClick={() => void act(`/specialty-ops/care-plans/${row.id}/status`, `cp-${row.id}`, { status: 'CLOSED' }, 'PATCH')}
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

              <Can anyOf="specialtyops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New chronic care plan</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Care plan patient ID" value={carePlanForm.patientId} onChange={(e) => setCarePlanForm({ ...carePlanForm, patientId: e.target.value })} />
                      <Input label="Condition name" value={carePlanForm.conditionName} onChange={(e) => setCarePlanForm({ ...carePlanForm, conditionName: e.target.value })} />
                      <Input
                        label="Next review date"
                        type="date"
                        value={carePlanForm.nextReviewDate}
                        onChange={(e) => setCarePlanForm({ ...carePlanForm, nextReviewDate: e.target.value })}
                      />
                    </div>
                    <Textarea
                      aria-label="Care plan goals"
                      rows={2}
                      value={carePlanForm.goals}
                      onChange={(e) => setCarePlanForm({ ...carePlanForm, goals: e.target.value })}
                    />
                    <Textarea
                      aria-label="Care plan medications"
                      rows={2}
                      value={carePlanForm.medications}
                      onChange={(e) => setCarePlanForm({ ...carePlanForm, medications: e.target.value })}
                    />
                    <Textarea
                      aria-label="Monitoring plan"
                      rows={2}
                      value={carePlanForm.monitoringPlan}
                      onChange={(e) => setCarePlanForm({ ...carePlanForm, monitoringPlan: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'care-plan' || !carePlanForm.patientId.trim() || !carePlanForm.conditionName.trim()}
                        onClick={() => void createCarePlan()}
                      >
                        Create care plan
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="registries">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Registry</TableHead>
                      <TableHead>Specialty</TableHead>
                      <TableHead>Enrolled</TableHead>
                      <TableHead>Summary</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {registry.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No registry entries recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {registry.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.registryCode}</TableCell>
                        <TableCell>{row.specialtyCode ?? '-'}</TableCell>
                        <TableCell>{row.enrollmentDate}</TableCell>
                        <TableCell>{row.dataSummary ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="specialtyops:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'ENROLLED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `reg-${row.id}`}
                                  onClick={() => void act(`/specialty-ops/registry/${row.id}/status`, `reg-${row.id}`, { status: 'FOLLOW_UP' }, 'PATCH')}
                                >
                                  Follow up
                                </Button>
                              ) : null}
                              {row.status !== 'CLOSED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `reg-${row.id}`}
                                  onClick={() => void act(`/specialty-ops/registry/${row.id}/status`, `reg-${row.id}`, { status: 'CLOSED' }, 'PATCH')}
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

              <Can anyOf="specialtyops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New registry entry</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Registry patient ID" value={registryForm.patientId} onChange={(e) => setRegistryForm({ ...registryForm, patientId: e.target.value })} />
                      <Input label="Registry code" value={registryForm.registryCode} onChange={(e) => setRegistryForm({ ...registryForm, registryCode: e.target.value })} />
                      <Input label="Registry specialty" value={registryForm.specialtyCode} onChange={(e) => setRegistryForm({ ...registryForm, specialtyCode: e.target.value })} />
                      <Input
                        label="Enrollment date"
                        type="date"
                        value={registryForm.enrollmentDate}
                        onChange={(e) => setRegistryForm({ ...registryForm, enrollmentDate: e.target.value })}
                      />
                    </div>
                    <Textarea
                      aria-label="Registry data summary"
                      rows={2}
                      value={registryForm.dataSummary}
                      onChange={(e) => setRegistryForm({ ...registryForm, dataSummary: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'registry' || !registryForm.patientId.trim() || !registryForm.registryCode.trim()}
                        onClick={() => void createRegistryEntry()}
                      >
                        Enroll patient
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
